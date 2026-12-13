package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * 背包监视器：每 tick 对比 36 格快照，负责
 * 1) 钓获分类统计（收竿后 2 秒窗口内新增的钓鱼产物）；
 * 2) PING 提醒（拿到设定物品时响声 + 提示）；
 * 3) 不保留物品处理：Donut 售卖关时整组扔出；开时不扔，攒着背包满统一卖掉。
 *    两种模式都受附魔保护规则约束，保留物品永不扔、永不卖。
 *
 * 附魔判定直接读数据组件里的附魔注册表 id 与等级，不看 tooltip 文本，
 * 因此中文、英文等任何语言客户端都准确。
 */
public final class ItemFilter {

    private static final Map<Integer, ItemStack> LAST = new HashMap<>();
    /** 收竿后统计窗口（tick），由 FishingController 在收竿时打开。 */
    public static int lootWindowTicks;

    /** 换竿/换主手后抑制“新获得”检测的 tick 数，避免把换位当成钓获物。 */
    public static int suppressGainedTicks;

    public static void tick(Minecraft client, boolean autoFishEnabled) {
        if (client.player == null) {
            return;
        }
        if (lootWindowTicks > 0) {
            lootWindowTicks--;
        }
        boolean suppressGained = suppressGainedTicks > 0;
        if (suppressGained) {
            suppressGainedTicks--;
        }
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        int containerId = client.player.containerMenu.containerId;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            ItemStack last = LAST.get(i);
            if (!stack.isEmpty()) {
                boolean gained = last == null || last.isEmpty()
                        || stack.getItem() != last.getItem()
                        || stack.getCount() > last.getCount();
                if (gained && !suppressGained) {
                    onGained(client, stack, i, autoFishEnabled);
                }
                // 不保留物品的处理分两种模式：
                // Donut 售卖关：直接整组扔出；
                // Donut 售卖开：不扔，攒在背包里，背包满时统一 /sell 卖掉。
                // 另外只在没开容器界面时丢弃：存箱界面打开时槽位编号属于容器，
                // 这时丢弃会误点容器格子。
                if (autoFishEnabled
                        && !config.donutSell
                        && client.player.containerMenu == client.player.inventoryMenu
                        && config.junkItems.contains(stack.getItem())
                        && LootCatalog.isLootStack(stack)
                        && !isProtected(stack)) {
                    int slotId = i < 9 ? i + 36 : i;
                    client.gameMode.handleContainerInput(
                            containerId, slotId, 1, ContainerInput.THROW, client.player);
                }
            }
            LAST.put(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
    }

    private static void onGained(Minecraft client, ItemStack stack, int slot, boolean autoFishEnabled) {
        Item item = stack.getItem();
        if (lootWindowTicks > 0 && LootCatalog.isLoot(item)) {
            if (LootCatalog.TREASURE.contains(item)) {
                Stats.treasure++;
            } else if (LootCatalog.FISH.contains(item)) {
                Stats.fish++;
            } else {
                Stats.junk++;
            }
            Stats.xpEstimate += 1 + (int) (Math.random() * 6);
        }
        // 拍卖上架：Donut 开 + 该物品设为拍卖上架 + 刚钓上来，立刻排队执行，
        // 不用等背包满。钓到的钓鱼竿无论几个附魔都卖，唯一不卖的是当前
        // 正在用的那根（附魔最好的竿）：钓到的竿比正在用的更好时，它成为
        // 新的当前竿不卖，被换下来的旧竿改为上架。
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        // 主手槽位的变化是换竿造成的，不是钓获物，绝不排队上架。
        // 不再依赖收竿后的短窗口：钓获物飞进背包可能超过 2 秒（延迟/背包满
        // 时更久），只要自动钓鱼开着、没开容器界面，新进背包的弓/竿都排队。
        if (autoFishEnabled && config.donutSell
                && client.player.containerMenu == client.player.inventoryMenu
                && slot != client.player.getInventory().getSelectedSlot()
                && config.auctionItems.contains(item)
                && (item == Items.BOW || item == Items.FISHING_ROD)) {
            ItemStack main = client.player.getMainHandItem();
            if (item == Items.FISHING_ROD
                    && InventoryUtil.remainingDurability(stack) > 2
                    && InventoryUtil.isBetterRod(stack, main)) {
                if (main.getItem() == Items.FISHING_ROD) {
                    FishingController.INSTANCE.queueAuction(main.copy());
                }
                // 钓到的这根是新的当前竿，下次抛竿自动换上，不上架
            } else {
                FishingController.INSTANCE.queueAuction(stack.copy());
            }
        }
        if (config.pingItems.contains(item)) {
            client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 1.0F);
            client.player.sendOverlayMessage(Texts.t("ghostar-autofish.ping.caught",
                    LootCatalog.displayName(item)));
        }
    }

    /** 物品的附魔表：注册表 id 路径 -> 等级（含储存附魔）。 */
    public static Map<String, Integer> enchantsOf(ItemStack stack) {
        Map<String, Integer> result = new LinkedHashMap<>();
        collectEnchants(stack.get(DataComponents.ENCHANTMENTS), result);
        collectEnchants(stack.get(DataComponents.STORED_ENCHANTMENTS), result);
        return result;
    }

    private static void collectEnchants(ItemEnchantments enchants, Map<String, Integer> out) {
        if (enchants == null || enchants.isEmpty()) {
            return;
        }
        for (var entry : enchants.entrySet()) {
            entry.getKey().unwrapKey().ifPresent(key ->
                    out.put(key.identifier().getPath(), entry.getIntValue()));
        }
    }

    /**
     * 附魔保护：物品带任意达到“保留最低等级”的附魔时受保护，
     * 不会被当垃圾丢弃，也不会被 Donut 自动售卖卖掉。
     * 默认保护经验修补、耐久 III。
     */
    public static boolean isProtected(ItemStack stack) {
        return hasKeptEnchant(stack.get(DataComponents.ENCHANTMENTS))
                || hasKeptEnchant(stack.get(DataComponents.STORED_ENCHANTMENTS));
    }

    private static boolean hasKeptEnchant(ItemEnchantments enchants) {
        if (enchants == null || enchants.isEmpty()) {
            return false;
        }
        for (var entry : enchants.entrySet()) {
            String id = entry.getKey().unwrapKey()
                    .map(key -> key.identifier().getPath())
                    .orElse("");
            int keepLevel = AutoFishConfig.INSTANCE.enchantKeep.getOrDefault(id, -1);
            if (keepLevel != -1 && entry.getIntValue() >= keepLevel) {
                return true;
            }
        }
        return false;
    }

    private ItemFilter() {
    }
}
