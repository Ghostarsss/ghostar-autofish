package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Donut 自动售卖流程（设置里开启后，背包满时代替存箱）：
 * <ol>
 *   <li>在聊天框自动发送 {@code /sell}（命令可在配置里改）；</li>
 *   <li>等售卖界面打开，把背包里的钓鱼产物逐件 shift 放入；</li>
 *   <li>点击售卖界面右下角的售卖格子（容器区最后一格）；</li>
 *   <li>等界面关闭/自行关闭，确认背包腾出空位后交回状态机继续钓鱼。</li>
 * </ol>
 * 保护规则：鱼竿永不卖；带受保护附魔的物品（如经验修补书）不卖；
 * 非钓鱼产物（食物、工具、装备等）不卖。
 * 界面打不开或卖完仍没空位时报失败，由状态机停机提示，不死循环重试。
 */
public final class DonutSellHandler {

    public enum Result {RUNNING, DONE, FAILED_NO_GUI, FAILED_STILL_FULL}

    private enum Phase {SEND_COMMAND, WAIT_GUI, MOVE_ITEMS, CLICK_SELL, WAIT_RESULT}

    private Phase phase = Phase.SEND_COMMAND;
    private int timer;
    private int moveIndex;
    private int chestSize;

    public void start() {
        phase = Phase.SEND_COMMAND;
        timer = 5;
        moveIndex = 0;
        chestSize = 0;
    }

    public Result tick(Minecraft client) {
        return switch (phase) {
            case SEND_COMMAND -> sendCommand(client);
            case WAIT_GUI -> waitGui(client);
            case MOVE_ITEMS -> moveItems(client);
            case CLICK_SELL -> clickSell(client);
            case WAIT_RESULT -> waitResult(client);
        };
    }

    private Result sendCommand(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        client.player.connection.sendCommand(AutoFishConfig.INSTANCE.sellCommand);
        phase = Phase.WAIT_GUI;
        timer = 100;
        return Result.RUNNING;
    }

    private Result waitGui(Minecraft client) {
        if (client.gui.screen() instanceof AbstractContainerScreen
                && client.player.containerMenu != client.player.inventoryMenu) {
            chestSize = client.player.containerMenu.slots.size() - 36;
            if (chestSize >= 9) {
                phase = Phase.MOVE_ITEMS;
                timer = 10;
                moveIndex = 0;
                return Result.RUNNING;
            }
        }
        if (--timer <= 0) {
            return Result.FAILED_NO_GUI;
        }
        return Result.RUNNING;
    }

    private Result moveItems(Minecraft client) {
        if (!(client.gui.screen() instanceof AbstractContainerScreen)) {
            return Result.FAILED_NO_GUI;
        }
        if (timer > 0) {
            timer--;
            return Result.RUNNING;
        }
        int containerId = client.player.containerMenu.containerId;
        while (moveIndex < 36) {
            int slotId = chestSize + moveIndex++;
            ItemStack stack = client.player.containerMenu.getSlot(slotId).getItem();
            if (!stack.isEmpty() && isSellable(stack)) {
                client.gameMode.handleContainerInput(
                        containerId, slotId, 0, ContainerInput.QUICK_MOVE, client.player);
                timer = 3;
                return Result.RUNNING;
            }
        }
        phase = Phase.CLICK_SELL;
        timer = 5;
        return Result.RUNNING;
    }

    private Result clickSell(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        if (client.gui.screen() instanceof AbstractContainerScreen) {
            // 右下角售卖格子 = 容器区最后一格
            int sellSlot = chestSize - 1;
            client.gameMode.handleContainerInput(
                    client.player.containerMenu.containerId,
                    sellSlot, 0, ContainerInput.PICKUP, client.player);
        }
        phase = Phase.WAIT_RESULT;
        timer = 40;
        return Result.RUNNING;
    }

    private Result waitResult(Minecraft client) {
        boolean guiClosed = !(client.gui.screen() instanceof AbstractContainerScreen);
        if (!guiClosed && --timer > 0) {
            return Result.RUNNING;
        }
        if (!guiClosed) {
            client.player.closeContainer();
        }
        // 卖完必须腾出空位，否则说明售卖没生效，停机让玩家检查，而不是循环开 /sell
        if (InventoryUtil.freeSlots(client) <= 1 && hasSellable(client)) {
            return Result.FAILED_STILL_FULL;
        }
        return Result.DONE;
    }

    private boolean hasSellable(Minecraft client) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (!stack.isEmpty() && isSellable(stack)) {
                return true;
            }
        }
        return false;
    }

    static boolean isSellable(ItemStack stack) {
        return LootCatalog.isLoot(stack.getItem())
                && stack.getItem() != Items.FISHING_ROD
                && !ItemFilter.isProtected(stack);
    }
}
