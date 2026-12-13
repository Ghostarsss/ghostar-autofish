package com.ghostar.autofish.core;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** 背包/鱼竿/食物的共用小工具，供钓鱼状态机与存箱、售卖流程复用。 */
public final class InventoryUtil {

    public static int freeSlots(Minecraft client) {
        int free = 0;
        for (int i = 0; i < 36; i++) {
            if (client.player.getInventory().getItem(i).isEmpty()) {
                free++;
            }
        }
        return free;
    }

    public static int remainingDurability(ItemStack stack) {
        int max = stack.getMaxDamage();
        return max <= 0 ? Integer.MAX_VALUE : max - stack.getDamageValue();
    }

    /**
     * 鱼竿附魔评分：海之眷顾、饵钓、经验修补同等重要，每级同分；
     * 耐久（Unbreaking）附魔和消失诅咒不加分也不扣分。
     */
    public static int rodScore(ItemStack stack) {
        java.util.Map<String, Integer> enchants = ItemFilter.enchantsOf(stack);
        return (enchants.getOrDefault("luck_of_the_sea", 0)
                + enchants.getOrDefault("lure", 0)
                + enchants.getOrDefault("mending", 0)) * 10;
    }

    /** a 是不是比 b 更好：先比附魔分，同分比剩余耐久。 */
    public static boolean isBetterRod(ItemStack a, ItemStack b) {
        if (b.isEmpty() || b.getItem() != Items.FISHING_ROD) {
            return true;
        }
        int scoreA = rodScore(a);
        int scoreB = rodScore(b);
        return scoreA != scoreB ? scoreA > scoreB
                : remainingDurability(a) > remainingDurability(b);
    }

    /**
     * 找附魔最好的可用鱼竿的背包下标（0–35），没有返回 -1。
     * 这根就是「当前正在用的竿」：每次抛竿/换回鱼竿都选它。
     * requireHealthy 为真时只接受剩余耐久 > 2 的竿。
     */
    public static int findRodSlot(Minecraft client, boolean requireHealthy) {
        return findRodSlot(client, requireHealthy, ItemStack.EMPTY);
    }

    /** 同上，但排除指定那根竿（同附魔同耐久视为同一根），上架失败换回原竿时用。 */
    public static int findRodSlot(Minecraft client, boolean requireHealthy,
                                  ItemStack exclude) {
        int best = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = client.player.getInventory().getItem(i);
            if (stack.getItem() != Items.FISHING_ROD
                    || (requireHealthy && remainingDurability(stack) <= 2)
                    || (!exclude.isEmpty()
                            && stack.getDamageValue() == exclude.getDamageValue()
                            && ItemFilter.enchantsOf(stack)
                                    .equals(ItemFilter.enchantsOf(exclude)))) {
                continue;
            }
            if (best == -1 || isBetterRod(stack,
                    client.player.getInventory().getItem(best))) {
                best = i;
            }
        }
        return best;
    }

    /** 快捷栏里第一个食物的下标，没有返回 -1。 */
    public static int findFoodSlot(Minecraft client) {
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getItem(i).has(DataComponents.FOOD)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 把背包下标处的物品装备到主手：快捷栏直接选中，
     * 背包区则与当前选中格交换。返回是否发生了交换（需要等一拍再操作）。
     */
    public static boolean equipSlot(Minecraft client, int slot) {
        // 换位会触发槽位变化，先抑制“新获得”检测，别把换竿当钓获物
        ItemFilter.suppressGainedTicks = 5;
        if (slot < 9) {
            client.player.getInventory().setSelectedSlot(slot);
            return false;
        }
        client.gameMode.handleContainerInput(
                client.player.inventoryMenu.containerId,
                slot,
                client.player.getInventory().getSelectedSlot(),
                ContainerInput.SWAP,
                client.player);
        return true;
    }

    private InventoryUtil() {
    }
}
