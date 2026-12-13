package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * Donut 拍卖行自动上架（弓/钓鱼竿设为「拍卖上架」且 Donut 开启时，
 * 钓到后立刻执行，不用等背包满）：
 * <ol>
 *   <li>把钓到的物品换到主手，发送 {@code /ah bow} 或 {@code /ah fishing_rod}；</li>
 *   <li>在拍卖行界面按顺序找附魔不比咱们差的商品：咱们有的附魔它全有且等级
 *       不低（可以多出别的附魔、等级更高），第一个这样的就按它的价；
 *       不看耐久、不看消失诅咒；
 *       本页没有就点右下角格子翻下一页；<b>绝不左击商品本身</b>（那会买下来）；</li>
 *   <li>读商品 lore 最后一行的拍卖价（$ 开头），关闭界面，再次确认主手
 *       就是要卖的物品后发送 {@code /ah sell <拍卖价 - 压价>}；</li>
 *   <li>无论成功失败都把钓鱼竿换回主手，交回状态机继续钓鱼。</li>
 * </ol>
 * 没找到附魔不比咱们差的商品、界面打不开、价格读不到时直接跳过上架，继续钓鱼。
 */
public final class AuctionHandler {

    public enum Result {RUNNING, DONE}

    private enum Phase {
        WAIT_CLOSE, WAIT_EQUIP, EQUIP, SEND_AH, WAIT_GUI, SCAN_PAGE, WAIT_PAGE, CLOSE_GUI, SEND_SELL, RESTORE_ROD
    }

    private static final int MAX_PAGES = 30;
    private static final Pattern PRICE_PATTERN =
            Pattern.compile("\\$\\s*([0-9][0-9,]*\\.?[0-9]*)\\s*([kKmMbB]?)");

    private Phase phase = Phase.WAIT_CLOSE;
    private int timer;
    private ItemStack target = ItemStack.EMPTY;
    private Map<String, Integer> targetEnchants = Map.of();
    private int chestSize;
    private int page;
    private int ahRetries;
    private String pageSignature = "";
    private long sellPriceDollars = -1;

    /** 当前正在上架的目标（去重用），没有时为空。 */
    public ItemStack targetSnapshot() {
        return target;
    }

    private ItemStack lastTarget = ItemStack.EMPTY;

    /** 最近一次上架目标：抛竿选竿时排除它，绝不拿要卖的垃圾竿钓鱼。 */
    public ItemStack lastTargetSnapshot() {
        return lastTarget;
    }

    private ItemStack previousRod = ItemStack.EMPTY;

    public void start(ItemStack caught, ItemStack rodInUse) {
        target = caught.copy();
        lastTarget = caught.copy();
        previousRod = rodInUse.copy();
        targetEnchants = comparableEnchants(caught);
        // 顺序（Ghostar 实测要求）：钓到要卖的物品先停抛竿，等 0.5 秒，
        // 关闭 E 界面，等 0.5 秒，换主手，等 0.5 秒，开始售卖操作
        phase = Phase.WAIT_CLOSE;
        timer = 10;
        chestSize = 0;
        page = 0;
        ahRetries = 0;
        pageSignature = "";
        sellPriceDollars = -1;
    }

    public Result tick(Minecraft client) {
        return switch (phase) {
            case WAIT_CLOSE -> waitClose(client);
            case WAIT_EQUIP -> waitEquip(client);
            case EQUIP -> equip(client);
            case SEND_AH -> sendAh(client);
            case WAIT_GUI -> waitGui(client);
            case SCAN_PAGE -> scanPage(client);
            case WAIT_PAGE -> waitPage(client);
            case CLOSE_GUI -> closeGui(client);
            case SEND_SELL -> sendSell(client);
            case RESTORE_ROD -> restoreRod(client);
        };
    }

    /**
     * 等 0.5 秒后处理界面，再等 0.5 秒换主手。
     * 实测区别：物品在物品栏时切格子就能卖；物品在背包区时必须在
     * 背包界面打开的状态下交换到主手，关着界面直接交换会被服务器吞掉、
     * 后面的 /ah 也打不开。所以背包区的物品先确保背包界面打开，
     * 交换完再关界面发命令；物品栏的物品直接关界面切格子。
     */
    private Result waitClose(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        int slot = targetSlot(client);
        if (slot >= 9) {
            if (!(client.gui.screen() instanceof InventoryScreen)) {
                client.gui.setScreen(new InventoryScreen(client.player));
            }
        } else if (client.gui.screen() != null) {
            client.gui.setScreen(null);
        }
        phase = Phase.WAIT_EQUIP;
        timer = 10;
        return Result.RUNNING;
    }

    /** 目标物品所在的背包下标（0-35），主手就是目标时返回选中格，找不到 -1。 */
    private int targetSlot(Minecraft client) {
        int selected = client.player.getInventory().getSelectedSlot();
        if (target.getItem() != Items.FISHING_ROD
                && isTarget(client.player.getMainHandItem())) {
            return selected;
        }
        for (int i = 0; i < 36; i++) {
            if (i != selected
                    && isTarget(client.player.getInventory().getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    private Result waitEquip(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        phase = Phase.EQUIP;
        timer = 0;
        return Result.RUNNING;
    }

    /** 把目标物品换到主手；找不到（已被处理掉）就放弃本次上架。 */
    private Result equip(Minecraft client) {
        if (!ensureInMainHand(client)) {
            target = ItemStack.EMPTY;
            return Result.DONE;
        }
        phase = Phase.SEND_AH;
        // 换主手后等 0.5 秒开始售卖操作
        timer = 10;
        return Result.RUNNING;
    }

    private Result sendAh(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        if (client.gui.screen() != null) {
            client.gui.setScreen(null);
            timer = 10;
            return Result.RUNNING;
        }
        String query = target.getItem() == Items.BOW ? "bow" : "fishing_rod";
        client.player.sendOverlayMessage(Texts.t(
                "ghostar-autofish.auction.opening",
                LootCatalog.displayName(target.getItem())));
        // 用无人值守命令发送：普通 sendCommand 在关界面/换主手后发的命令
        // 实测会被吞、拍卖行打不开；sendUnattendedCommand 是客户端给
        // 非聊天框场景准备的发送方式
        client.player.connection.sendUnattendedCommand("ah " + query, null);
        phase = Phase.WAIT_GUI;
        // 等 10 秒拍卖行界面，还没开就重发一次再等 10 秒
        timer = 200;
        return Result.RUNNING;
    }

    private Result waitGui(Minecraft client) {
        if (guiOpen(client)) {
            chestSize = client.player.containerMenu.slots.size() - 36;
            if (chestSize >= 9) {
                phase = Phase.SCAN_PAGE;
                timer = 15;
                return Result.RUNNING;
            }
        }
        if (--timer <= 0) {
            if (ahRetries < 1) {
                ahRetries++;
                phase = Phase.SEND_AH;
                timer = 10;
                return Result.RUNNING;
            }
            // 两次都打不开：跳过上架，继续钓鱼
            client.player.sendOverlayMessage(
                    Texts.t("ghostar-autofish.auction.no_gui"));
            return finish(client);
        }
        return Result.RUNNING;
    }

    /**
     * 扫描当前页：只读不点。找到同附魔商品就读价；没找到点右下角翻页。
     */
    private Result scanPage(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        if (!guiOpen(client)) {
            return finish(client);
        }
        chestSize = client.player.containerMenu.slots.size() - 36;
        for (int slot = 0; slot < chestSize; slot++) {
            ItemStack stack = client.player.containerMenu.getSlot(slot).getItem();
            if (stack.isEmpty() || stack.getItem() != target.getItem()) {
                continue;
            }
            if (!atLeastAsGood(comparableEnchants(stack), targetEnchants)) {
                continue;
            }
            long price = parsePrice(stack);
            if (price > 0) {
                // 参考价到 m 级别就按 m 压价（默认 0.1m），不到 m 按 k 压价（默认 3k）
                AutoFishConfig config = AutoFishConfig.INSTANCE;
                sellPriceDollars = price >= 1_000_000L
                        ? price - config.auctionUndercutTenthsM * 100_000L
                        : price - config.auctionUndercutK * 1000L;
                phase = Phase.CLOSE_GUI;
                timer = 5;
                return Result.RUNNING;
            }
        }
        // 本页没有：点右下角格子翻下一页（只点翻页格，绝不点商品）
        if (page >= MAX_PAGES) {
            return notFound(client);
        }
        pageSignature = signature(client);
        client.gameMode.handleContainerInput(
                client.player.containerMenu.containerId,
                chestSize - 1, 0, ContainerInput.PICKUP, client.player);
        page++;
        phase = Phase.WAIT_PAGE;
        timer = 40;
        return Result.RUNNING;
    }

    private Result waitPage(Minecraft client) {
        if (!guiOpen(client)) {
            return finish(client);
        }
        if (--timer > 0) {
            return Result.RUNNING;
        }
        if (signature(client).equals(pageSignature)) {
            // 翻页后内容没变：已经是最后一页，没找到附魔不比咱们差的商品
            return notFound(client);
        }
        phase = Phase.SCAN_PAGE;
        timer = 5;
        return Result.RUNNING;
    }

    private Result closeGui(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        if (guiOpen(client)) {
            client.player.closeContainer();
        }
        phase = Phase.SEND_SELL;
        timer = 10;
        return Result.RUNNING;
    }

    private Result sendSell(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        // 上架前最后确认：主手必须就是要卖的那件，卖错比不卖严重
        if (sellPriceDollars > 0 && ensureInMainHand(client)
                && isTarget(client.player.getMainHandItem())) {
            String amount = formatAmount(sellPriceDollars);
            client.player.sendOverlayMessage(Texts.t(
                    "ghostar-autofish.auction.listing",
                    LootCatalog.displayName(target.getItem()), amount));
            client.player.connection.sendUnattendedCommand("ah sell " + amount, null);
        }
        phase = Phase.RESTORE_ROD;
        timer = 20;
        return Result.RUNNING;
    }

    /** 把钓鱼竿换回主手（上架成功时目标已不在背包；失败时换回原竿继续钓）。 */
    private Result restoreRod(Minecraft client) {
        if (--timer > 0) {
            return Result.RUNNING;
        }
        return finish(client);
    }

    private Result notFound(Minecraft client) {
        client.player.sendOverlayMessage(Texts.t(
                "ghostar-autofish.auction.not_found",
                LootCatalog.displayName(target.getItem())));
        return finish(client);
    }

    private Result finish(Minecraft client) {
        if (guiOpen(client)) {
            client.player.closeContainer();
        }
        // 卖完换回刚才钓鱼的那根竿；找不到再选附魔最好的（排除要卖的竿）
        int rodSlot = -1;
        if (!previousRod.isEmpty()) {
            for (int i = 0; i < 36; i++) {
                ItemStack stack = client.player.getInventory().getItem(i);
                if (stack.getItem() == Items.FISHING_ROD
                        && stack.getDamageValue() == previousRod.getDamageValue()
                        && ItemFilter.enchantsOf(stack)
                                .equals(ItemFilter.enchantsOf(previousRod))) {
                    rodSlot = i;
                    break;
                }
            }
        }
        if (rodSlot == -1) {
            ItemStack exclude = target.getItem() == Items.FISHING_ROD
                    ? target : ItemStack.EMPTY;
            rodSlot = InventoryUtil.findRodSlot(
                    client, AutoFishConfig.INSTANCE.stopOnLowDurability, exclude);
            if (rodSlot == -1) {
                rodSlot = InventoryUtil.findRodSlot(client, false, exclude);
            }
        }
        if (rodSlot != -1) {
            InventoryUtil.equipSlot(client, rodSlot);
        }
        target = ItemStack.EMPTY;
        return Result.DONE;
    }

    private boolean guiOpen(Minecraft client) {
        return client.gui.screen() instanceof AbstractContainerScreen
                && client.player.containerMenu != client.player.inventoryMenu;
    }

    /**
     * 目标物品在不在主手；不在就从背包里找出来换上。
     * 目标是钓鱼竿时只认背包里钓到的那根，绝不把主手正在用的竿当成目标
     * （哪怕附魔和耐久一模一样）；背包里找不到就放弃本次上架。
     */
    private boolean ensureInMainHand(Minecraft client) {
        int selected = client.player.getInventory().getSelectedSlot();
        if (target.getItem() != Items.FISHING_ROD
                && isTarget(client.player.getMainHandItem())) {
            return true;
        }
        if (target.getItem() == Items.FISHING_ROD
                && isTarget(client.player.getMainHandItem())) {
            // 目标是被更好竿换下来的旧竿，还在主手：先把附魔最好的
            // 其他竿换上主手（它成为当前竿），旧竿进背包后再找它上架。
            int best = -1;
            for (int i = 0; i < 36; i++) {
                if (i == selected) {
                    continue;
                }
                ItemStack stack = client.player.getInventory().getItem(i);
                if (stack.getItem() == Items.FISHING_ROD && !isTarget(stack)
                        && InventoryUtil.remainingDurability(stack) > 2
                        && (best == -1 || InventoryUtil.isBetterRod(stack,
                                client.player.getInventory().getItem(best)))) {
                    best = i;
                }
            }
            if (best == -1) {
                return false;
            }
            InventoryUtil.equipSlot(client, best);
            selected = client.player.getInventory().getSelectedSlot();
        }
        for (int i = 0; i < 36; i++) {
            if (i == selected) {
                continue;
            }
            if (isTarget(client.player.getInventory().getItem(i))) {
                InventoryUtil.equipSlot(client, i);
                return true;
            }
        }
        return false;
    }

    /** 是不是目标那件：同物品、同附魔、同耐久（耐久用来区分同附魔的多件）。 */
    private boolean isTarget(ItemStack stack) {
        return !stack.isEmpty()
                && stack.getItem() == target.getItem()
                && stack.getDamageValue() == target.getDamageValue()
                && ItemFilter.enchantsOf(stack).equals(ItemFilter.enchantsOf(target));
    }

    /**
     * 商品附魔是不是不比咱们的差：咱们有的每种附魔，商品都有且等级不低。
     * 商品可以多出别的附魔或等级更高（比咱们的好也算，按它的价上架）；
     * 缺一种或有一种等级更低就不算，继续往下找。
     */
    private static boolean atLeastAsGood(Map<String, Integer> candidate,
                                         Map<String, Integer> ours) {
        for (Map.Entry<String, Integer> entry : ours.entrySet()) {
            if (candidate.getOrDefault(entry.getKey(), 0) < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /** 可比较的附魔表：去掉消失诅咒（不看它）。 */
    private static Map<String, Integer> comparableEnchants(ItemStack stack) {
        Map<String, Integer> enchants = new HashMap<>(ItemFilter.enchantsOf(stack));
        enchants.remove("vanishing_curse");
        return enchants;
    }

    /** 读商品 lore 最后一行的拍卖价（$ 开头，支持 k/m/b 后缀），读不到返回 -1。 */
    private static long parsePrice(ItemStack stack) {
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore == null || lore.lines().isEmpty()) {
            return -1;
        }
        String lastLine = lore.lines().get(lore.lines().size() - 1).getString();
        Matcher matcher = PRICE_PATTERN.matcher(lastLine);
        if (!matcher.find()) {
            return -1;
        }
        try {
            double value = Double.parseDouble(matcher.group(1).replace(",", ""));
            long multiplier = switch (matcher.group(2).toLowerCase()) {
                case "k" -> 1_000L;
                case "m" -> 1_000_000L;
                case "b" -> 1_000_000_000L;
                default -> 1L;
            };
            return Math.round(value * multiplier);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 上架金额写法：到百万必须写 m 且向下取整到 0.1m（如 1234k 写成 1.2m，
     * 不能写 1234k）；不到百万整千写成 43k，其余写完整数字。
     */
    private static String formatAmount(long dollars) {
        if (dollars >= 1_000_000L) {
            long tenths = dollars / 100_000L;
            return tenths % 10 == 0
                    ? (tenths / 10) + "m"
                    : (tenths / 10) + "." + (tenths % 10) + "m";
        }
        return dollars % 1000 == 0 ? (dollars / 1000) + "k" : Long.toString(dollars);
    }

    /** 当前页内容指纹，用来判断翻页后内容变没变。 */
    private String signature(Minecraft client) {
        StringBuilder sb = new StringBuilder();
        int size = client.player.containerMenu.slots.size() - 36;
        for (int slot = 0; slot < size; slot++) {
            ItemStack stack = client.player.containerMenu.getSlot(slot).getItem();
            sb.append(stack.isEmpty() ? "-" : stack.getItem().getDescriptionId()
                    + comparableEnchants(stack) + parsePrice(stack)).append(';');
        }
        return sb.toString();
    }
}
