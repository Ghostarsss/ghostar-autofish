package com.ghostar.autofish.core;

import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * 钓鱼产物目录：原版钓鱼能钓到的全部 20 种物品，以及附魔过滤的附魔表。
 * 所有过滤、存箱、售卖、统计逻辑都以这里为唯一数据源。
 */
public final class LootCatalog {

    /** 全部钓鱼产物（宝藏 + 鱼 + 垃圾），顺序即过滤界面的默认顺序。 */
    public static final List<Item> ALL_LOOT = List.of(
            Items.ENCHANTED_BOOK,
            Items.BOW,
            Items.FISHING_ROD,
            Items.NAME_TAG,
            Items.SADDLE,
            Items.NAUTILUS_SHELL,
            Items.COD,
            Items.SALMON,
            Items.PUFFERFISH,
            Items.TROPICAL_FISH,
            Items.LILY_PAD,
            Items.BOWL,
            Items.LEATHER,
            Items.LEATHER_BOOTS,
            Items.ROTTEN_FLESH,
            Items.STICK,
            Items.STRING,
            Items.BONE,
            Items.INK_SAC,
            Items.TRIPWIRE_HOOK
    );

    /** 宝藏类（统计与保护判定用）。 */
    public static final Set<Item> TREASURE = Set.of(
            Items.ENCHANTED_BOOK, Items.BOW, Items.FISHING_ROD,
            Items.NAME_TAG, Items.SADDLE, Items.NAUTILUS_SHELL
    );

    /** 鱼类。 */
    public static final Set<Item> FISH = Set.of(
            Items.COD, Items.SALMON, Items.PUFFERFISH, Items.TROPICAL_FISH
    );

    /** 默认丢弃的 10 种垃圾。 */
    public static final Set<Item> DEFAULT_JUNK = Set.of(
            Items.LILY_PAD, Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS,
            Items.ROTTEN_FLESH, Items.STICK, Items.STRING, Items.BONE,
            Items.INK_SAC, Items.TRIPWIRE_HOOK
    );

    /** 附魔过滤里可配置的附魔：注册表 id 路径、最高等级、默认保留等级（-1 = 不保留）。 */
    public record EnchantDef(String id, int maxLevel, int defaultKeepLevel) {
    }

    public static final List<EnchantDef> ENCHANTS = List.of(
            new EnchantDef("mending", 1, 1),
            new EnchantDef("unbreaking", 3, 3),
            new EnchantDef("luck_of_the_sea", 3, -1),
            new EnchantDef("lure", 3, -1),
            new EnchantDef("protection", 4, -1),
            new EnchantDef("fire_protection", 4, -1),
            new EnchantDef("blast_protection", 4, -1),
            new EnchantDef("projectile_protection", 4, -1),
            new EnchantDef("feather_falling", 4, -1),
            new EnchantDef("respiration", 3, -1),
            new EnchantDef("aqua_affinity", 1, -1),
            new EnchantDef("thorns", 3, -1),
            new EnchantDef("depth_strider", 3, -1),
            new EnchantDef("sharpness", 5, -1),
            new EnchantDef("smite", 5, -1),
            new EnchantDef("bane_of_arthropods", 5, -1),
            new EnchantDef("knockback", 2, -1),
            new EnchantDef("fire_aspect", 2, -1),
            new EnchantDef("looting", 3, -1),
            new EnchantDef("sweeping_edge", 3, -1),
            new EnchantDef("efficiency", 5, -1),
            new EnchantDef("silk_touch", 1, -1),
            new EnchantDef("fortune", 3, -1),
            new EnchantDef("power", 5, -1),
            new EnchantDef("punch", 2, -1),
            new EnchantDef("flame", 1, -1),
            new EnchantDef("infinity", 1, -1),
            new EnchantDef("channeling", 1, -1),
            new EnchantDef("impaling", 5, -1),
            new EnchantDef("loyalty", 3, -1),
            new EnchantDef("riptide", 3, -1),
            new EnchantDef("multishot", 1, -1),
            new EnchantDef("piercing", 4, -1),
            new EnchantDef("quick_charge", 3, -1),
            new EnchantDef("soul_speed", 3, -1),
            new EnchantDef("swift_sneak", 3, -1),
            new EnchantDef("density", 5, -1),
            new EnchantDef("breach", 4, -1),
            new EnchantDef("wind_burst", 3, -1)
    );

    /** 某个物品在附魔过滤页里相关的附魔（附魔书显示全部）。 */
    public static List<EnchantDef> enchantsFor(Item item) {
        if (item == Items.FISHING_ROD) {
            return ENCHANTS.stream()
                    .filter(e -> e.id().equals("mending") || e.id().equals("unbreaking")
                            || e.id().equals("luck_of_the_sea") || e.id().equals("lure"))
                    .toList();
        }
        if (item == Items.BOW) {
            return ENCHANTS.stream()
                    .filter(e -> e.id().equals("mending") || e.id().equals("unbreaking")
                            || e.id().equals("power") || e.id().equals("punch")
                            || e.id().equals("flame") || e.id().equals("infinity"))
                    .toList();
        }
        return ENCHANTS;
    }

    public static boolean isLoot(Item item) {
        return ALL_LOOT.contains(item);
    }

    private LootCatalog() {
    }
}
