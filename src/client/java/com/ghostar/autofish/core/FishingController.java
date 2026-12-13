package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import java.util.ArrayDeque;
import java.util.Queue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

/**
 * 钓鱼状态机：抛竿 -> 等水花 -> 收竿 -> 重抛 的主循环，
 * 以及自动吃、Anti-AFK、背包满存箱/Donut 售卖、低血量保护的调度。
 *
 * 相比旧版的修复：
 * - 开启后自动抛第一竿，不用手动抛；
 * - 浮漂超时看门狗，卡住自动收竿重抛；
 * - 任何停机路径（手动关、无竿、低耐久、存箱/售卖失败、低血量）
 *   都统一走 setEnabled 恢复 pauseOnLostFocus 并松开按键；
 * - 存箱/售卖失败停机提示，不反复重试死循环。
 */
public final class FishingController {

    public static final FishingController INSTANCE = new FishingController();

    private enum State {OFF, CAST_WAIT, FISHING, REEL_WAIT, EATING, DEPOSITING, SELLING, AUCTIONING}

    private State state = State.OFF;
    private int timer;
    private int watchdogTicks;
    private int afkTimer;
    private int invCheckTimer;
    private int hotbarCheckTimer;
    private int hotbarCloseTimer;
    /**
     * 抛竿后的宽限期（tick）：浮漂实体要等服务器同步到客户端，
     * player.fishing 才会非空。宽限期内浮漂为空不算消失，
     * 否则延迟高时会误判、反复抛竿又收竿。
     */
    private int bobberGraceTicks;
    /** 刚收过竿、正在等旧浮漂从客户端消失；消失前不抛新竿。 */
    private boolean awaitingBobberGone;
    private int awaitingBobberTicks;
    private boolean savedPauseOnLostFocus = true;

    private final DepositHandler depositHandler = new DepositHandler();
    private final DonutSellHandler sellHandler = new DonutSellHandler();
    private final AuctionHandler auctionHandler = new AuctionHandler();
    /** 待上架拍卖行的钓获（弓/钓鱼竿），钓到后立刻处理，不等背包满。 */
    private final Queue<ItemStack> auctionQueue = new ArrayDeque<>();

    public void queueAuction(ItemStack caught) {
        // 去重：换主手/换回鱼竿造成的槽位变化也会触发“新获得”，
        // 同一件（同物品、同耐久、同附魔）只排一次队。
        if (sameItem(auctionHandler.targetSnapshot(), caught)) {
            return;
        }
        for (ItemStack queued : auctionQueue) {
            if (sameItem(queued, caught)) {
                return;
            }
        }
        auctionQueue.add(caught);
    }

    private static boolean sameItem(ItemStack a, ItemStack b) {
        return !a.isEmpty() && !b.isEmpty()
                && a.getItem() == b.getItem()
                && a.getDamageValue() == b.getDamageValue()
                && ItemFilter.enchantsOf(a).equals(ItemFilter.enchantsOf(b));
    }

    public boolean isEnabled() {
        return state != State.OFF;
    }

    /** 唯一开关入口：所有启停都经过这里，保证副作用成对恢复。 */
    public void setEnabled(Minecraft client, boolean enable) {
        if (enable == isEnabled()) {
            return;
        }
        if (enable) {
            savedPauseOnLostFocus = client.options.pauseOnLostFocus;
            client.options.pauseOnLostFocus = false;
            state = State.CAST_WAIT;
            timer = 10;
            watchdogTicks = 0;
            afkTimer = 0;
            invCheckTimer = 0;
            bobberGraceTicks = 0;
            awaitingBobberGone = false;
            awaitingBobberTicks = 0;
            auctionQueue.clear();
            queueMainHandAuction(client);
        } else {
            state = State.OFF;
            client.options.pauseOnLostFocus = savedPauseOnLostFocus;
            client.options.keyUse.setDown(false);
        }
        if (client.player != null) {
            client.player.sendOverlayMessage(Texts.t(
                    enable ? "ghostar-autofish.state.on" : "ghostar-autofish.state.off"));
        }
    }

    /**
     * 按 V 开启时主手就是待上架物品的情况：Donut 开 + 弓设为拍卖上架，
     * 直接走拍卖上架逻辑，上架完换回鱼竿继续钓鱼。
     * 主手钓鱼竿是正在用的竿，永远不上架；没设拍卖上架的物品一律不动。
     */
    private void queueMainHandAuction(Minecraft client) {
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        if (!config.donutSell || client.player == null) {
            return;
        }
        ItemStack main = client.player.getMainHandItem();
        if (!config.auctionItems.contains(main.getItem())) {
            return;
        }
        if (main.getItem() == Items.BOW) {
            queueAuction(main.copy());
        }
        // 主手是钓鱼竿时不排队：那是正在用的竿，绝不能卖。
    }

    private void stopWithMessage(Minecraft client, String key) {
        setEnabled(client, false);
        if (client.player != null) {
            client.player.sendOverlayMessage(Texts.t(key));
        }
    }

    /** 声音 Mixin 回调：自己浮漂附近出现水花声。 */
    public void onSplash(double x, double y, double z) {
        Minecraft client = Minecraft.getInstance();
        if (state != State.FISHING || client.player == null || client.player.fishing == null) {
            return;
        }
        if (client.player.fishing.distanceToSqr(x, y, z) >= 4.0) {
            return;
        }
        if (AutoFishConfig.INSTANCE.humanDelay) {
            state = State.REEL_WAIT;
            timer = 5 + (int) (Math.random() * 10);
        } else {
            reelIn(client, true);
        }
    }

    public void tick(Minecraft client) {
        if (!isEnabled() || client.player == null) {
            return;
        }
        Stats.enabledTicks++;

        if (client.player.getHealth() < 6.0F) {
            setEnabled(client, false);
            client.player.connection.getConnection().disconnect(
                    Texts.t("ghostar-autofish.stop.low_health"));
            return;
        }

        AutoFishConfig config = AutoFishConfig.INSTANCE;
        if (config.antiAfk && state != State.DEPOSITING && state != State.SELLING
                && state != State.AUCTIONING) {
            if (++afkTimer > 1200) {
                afkTimer = 0;
                client.player.setYRot(client.player.getYRot() + (Math.random() > 0.5 ? 5 : -5));
                if (client.player.onGround()) {
                    client.player.jumpFromGround();
                }
            }
        }

        // 物品栏必须留一格空格给钓上来的上架物品，否则它进背包区、
        // 拍卖行界面打不开。物品栏满时把非上架物品移入背包腾格子。
        if (config.donutSell && state != State.AUCTIONING
                && state != State.DEPOSITING && state != State.SELLING
                && state != State.EATING) {
            if (hotbarCloseTimer > 0 && --hotbarCloseTimer == 0
                    && client.gui.screen() instanceof InventoryScreen) {
                client.gui.setScreen(null);
            }
            if (++hotbarCheckTimer >= 20) {
                hotbarCheckTimer = 0;
                ensureHotbarFreeSlot(client, config);
            }
        }

        // 拍卖上架优先：钓到设为上架的弓/竿就立刻处理，不等背包满、不先重抛
        if (!auctionQueue.isEmpty()
                && state != State.AUCTIONING && state != State.DEPOSITING
                && state != State.SELLING && state != State.EATING) {
            if (client.player.fishing != null) {
                reelIn(client, false);
            }
            auctionHandler.start(auctionQueue.poll());
            state = State.AUCTIONING;
        }

        switch (state) {
            case CAST_WAIT -> {
                if (tryStartEating(client)) {
                    return;
                }
                if (--timer <= 0) {
                    tryCast(client);
                }
            }
            case FISHING -> tickFishing(client);
            case REEL_WAIT -> {
                if (--timer <= 0) {
                    if (client.player.fishing != null) {
                        reelIn(client, true);
                    } else {
                        state = State.CAST_WAIT;
                        timer = 5;
                    }
                }
            }
            case EATING -> tickEating(client);
            case DEPOSITING -> {
                DepositHandler.Result result = depositHandler.tick(client);
                if (result == DepositHandler.Result.DONE) {
                    if (InventoryUtil.freeSlots(client) <= 1) {
                        // 存完仍满（箱子满了/背包全是存不进去的东西）：停机，不循环开箱
                        stopWithMessage(client, "ghostar-autofish.stop.still_full");
                    } else {
                        state = State.CAST_WAIT;
                        timer = 15;
                    }
                } else if (result == DepositHandler.Result.FAILED_NO_CHEST) {
                    stopWithMessage(client, "ghostar-autofish.stop.no_chest");
                } else if (result == DepositHandler.Result.FAILED_CANNOT_OPEN) {
                    stopWithMessage(client, "ghostar-autofish.stop.cannot_open_chest");
                }
            }
            case SELLING -> {
                DonutSellHandler.Result result = sellHandler.tick(client);
                if (result == DonutSellHandler.Result.DONE) {
                    state = State.CAST_WAIT;
                    timer = 15;
                } else if (result == DonutSellHandler.Result.FAILED_NO_GUI) {
                    stopWithMessage(client, "ghostar-autofish.stop.sell_no_gui");
                } else if (result == DonutSellHandler.Result.FAILED_STILL_FULL) {
                    stopWithMessage(client, "ghostar-autofish.stop.sell_still_full");
                }
            }
            case AUCTIONING -> {
                if (auctionHandler.tick(client) == AuctionHandler.Result.DONE) {
                    state = State.CAST_WAIT;
                    timer = 15;
                }
            }
            case OFF -> {
                // 不会走到这里
            }
        }
    }

    private void tickFishing(Minecraft client) {
        if (client.player.fishing == null) {
            if (bobberGraceTicks > 0) {
                // 刚抛竿，浮漂可能还没同步到客户端，先等它出现，别误判重抛
                bobberGraceTicks--;
                return;
            }
            // 浮漂真没了（竿断了/被手动收了）：回到抛竿流程重新找竿
            state = State.CAST_WAIT;
            timer = 10;
            return;
        }
        bobberGraceTicks = 0;
        if (tryStartEating(client)) {
            return;
        }
        if (++invCheckTimer >= 100) {
            invCheckTimer = 0;
            if (InventoryUtil.freeSlots(client) <= 1) {
                startInventoryFull(client);
                return;
            }
        }
        int watchdog = AutoFishConfig.INSTANCE.watchdogSeconds;
        if (watchdog > 0 && ++watchdogTicks > watchdog * 20) {
            client.player.sendOverlayMessage(
                    Texts.t("ghostar-autofish.watchdog.recast"));
            reelIn(client, false);
        }
    }

    /**
     * 保证物品栏至少有一格空格：满时把一件非上架物品（不是鱼竿、
     * 不是设为拍卖上架的物品、不是主手）移入背包区的空格子。
     */
    private void ensureHotbarFreeSlot(Minecraft client, AutoFishConfig config) {
        int selected = client.player.getInventory().getSelectedSlot();
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getItem(i).isEmpty()) {
                return;
            }
        }
        int backpackEmpty = -1;
        for (int i = 9; i < 36; i++) {
            if (client.player.getInventory().getItem(i).isEmpty()) {
                backpackEmpty = i;
                break;
            }
        }
        if (backpackEmpty == -1) {
            return;
        }
        for (int i = 0; i < 9; i++) {
            if (i == selected) continue;
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.getItem() == Items.FISHING_ROD
                    || config.auctionItems.contains(stack.getItem())) {
                continue;
            }
            if (!(client.gui.screen() instanceof InventoryScreen)) {
                client.gui.setScreen(new InventoryScreen(client.player));
            }
            ItemFilter.suppressGainedTicks = 5;
            client.gameMode.handleContainerInput(
                    client.player.inventoryMenu.containerId,
                    backpackEmpty, i, ContainerInput.SWAP, client.player);
            hotbarCloseTimer = 5;
            return;
        }
    }

    private void tryCast(Minecraft client) {
        if (client.player.fishing != null) {
            if (awaitingBobberGone && awaitingBobberTicks < 60) {
                // 刚收竿，旧浮漂还没从客户端消失：等它没了再抛，
                // 否则这次 useItem 会变成把浮漂收回来，来回抛收。
                awaitingBobberTicks += 5;
                timer = 5;
                return;
            }
            // 浮漂还在（手动抛的，或收竿没生效）：接着钓，不重复抛
            awaitingBobberGone = false;
            state = State.FISHING;
            watchdogTicks = 0;
            bobberGraceTicks = 0;
            return;
        }
        awaitingBobberGone = false;
        if (InventoryUtil.freeSlots(client) <= 1) {
            startInventoryFull(client);
            return;
        }
        if (!ensureRod(client)) {
            return;
        }
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        Stats.casts++;
        state = State.FISHING;
        watchdogTicks = 0;
        bobberGraceTicks = 40;
    }

    /**
     * 确保主手是可用鱼竿。返回 true 表示可以立刻抛竿；
     * false 表示已安排换竿等待或已停机。
     */
    private boolean ensureRod(Minecraft client) {
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        ItemStack main = client.player.getMainHandItem();
        boolean mainIsRod = main.getItem() == Items.FISHING_ROD;
        // 每次抛竿都确认主手是附魔最好的竿：上架流程把垃圾竿换到主手后
        // 没换回来、或钓到更好的竿，都在这里纠正，绝不用垃圾竿钓鱼。
        ItemStack exclude = auctionHandler.lastTargetSnapshot();
        int slot = InventoryUtil.findRodSlot(client, config.stopOnLowDurability,
                exclude.getItem() == Items.FISHING_ROD ? exclude : ItemStack.EMPTY);
        if (slot == -1) {
            slot = InventoryUtil.findRodSlot(client, config.stopOnLowDurability);
        }
        if (mainIsRod && slot == client.player.getInventory().getSelectedSlot()) {
            return true;
        }
        if (slot == -1 || (mainIsRod && slot == client.player.getInventory().getSelectedSlot())) {
            stopWithMessage(client, "ghostar-autofish.stop.no_rod");
            return false;
        }
        boolean swapped = InventoryUtil.equipSlot(client, slot);
        client.player.sendOverlayMessage(
                Texts.t("ghostar-autofish.rod.swapped"));
        state = State.CAST_WAIT;
        timer = swapped ? 10 : 2;
        return false;
    }

    /** 标记刚收过竿：旧浮漂消失前不抛新竿。 */
    private void markReeled() {
        awaitingBobberGone = true;
        awaitingBobberTicks = 0;
        bobberGraceTicks = 0;
    }

    private void reelIn(Minecraft client, boolean hooked) {
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
        client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        markReeled();
        if (hooked) {
            Stats.hooks++;
            ItemFilter.lootWindowTicks = 40;
        }
        state = State.CAST_WAIT;
        timer = AutoFishConfig.INSTANCE.humanDelay ? 15 + (int) (Math.random() * 10) : 15;
    }

    private void startInventoryFull(Minecraft client) {
        if (client.player.fishing != null) {
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            markReeled();
        }
        if (AutoFishConfig.INSTANCE.donutSell) {
            sellHandler.start();
            state = State.SELLING;
        } else {
            depositHandler.start(client);
            state = State.DEPOSITING;
        }
    }

    private boolean tryStartEating(Minecraft client) {
        if (!AutoFishConfig.INSTANCE.autoEat
                || client.player.getFoodData().getFoodLevel() >= 14) {
            return false;
        }
        int foodSlot = InventoryUtil.findFoodSlot(client);
        if (foodSlot == -1) {
            return false;
        }
        if (client.player.fishing != null) {
            client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            client.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            markReeled();
        }
        client.player.getInventory().setSelectedSlot(foodSlot);
        client.options.keyUse.setDown(true);
        state = State.EATING;
        timer = 40;
        return true;
    }

    private void tickEating(Minecraft client) {
        if (--timer > 0) {
            return;
        }
        client.options.keyUse.setDown(false);
        int rodSlot = InventoryUtil.findRodSlot(client, AutoFishConfig.INSTANCE.stopOnLowDurability);
        if (rodSlot != -1) {
            InventoryUtil.equipSlot(client, rodSlot);
        }
        state = State.CAST_WAIT;
        timer = 10;
    }

    private FishingController() {
    }
}
