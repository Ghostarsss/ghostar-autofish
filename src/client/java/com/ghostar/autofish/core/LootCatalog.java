package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.Items;

/**
 * 钓鱼产物目录：原版钓鱼能钓到的全部 21 种物品，以及附魔过滤的附魔表。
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
            Items.TRIPWIRE_HOOK,
            Items.POTION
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

    /** 默认丢弃的 11 种垃圾（水瓶是钓鱼垃圾，只认装水的瓶子）。 */
    public static final Set<Item> DEFAULT_JUNK = Set.of(
            Items.LILY_PAD, Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS,
            Items.ROTTEN_FLESH, Items.STICK, Items.STRING, Items.BONE,
            Items.INK_SAC, Items.TRIPWIRE_HOOK, Items.POTION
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

    /** 是不是水瓶：药水物品里只有装水的才算钓鱼垃圾，其他药水永不扔不卖不存。 */
    public static boolean isWaterBottle(ItemStack stack) {
        if (stack.getItem() != Items.POTION) {
            return false;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }

    /** 按整组物品判定是不是钓鱼产物（水瓶要验内容，其他药水不算）。 */
    public static boolean isLootStack(ItemStack stack) {
        return stack.getItem() == Items.POTION
                ? isWaterBottle(stack)
                : isLoot(stack.getItem());
    }

    /** 物品中英名（界面语言独立于游戏语言，所以自带一份）。 */
    private static final Map<Item, String[]> ITEM_NAMES = Map.ofEntries(
            Map.entry(Items.ENCHANTED_BOOK, new String[]{"Enchanted Book", "附魔书"}),
            Map.entry(Items.BOW, new String[]{"Bow", "弓"}),
            Map.entry(Items.FISHING_ROD, new String[]{"Fishing Rod", "钓鱼竿"}),
            Map.entry(Items.NAME_TAG, new String[]{"Name Tag", "命名牌"}),
            Map.entry(Items.SADDLE, new String[]{"Saddle", "鞍"}),
            Map.entry(Items.NAUTILUS_SHELL, new String[]{"Nautilus Shell", "鹦鹉螺壳"}),
            Map.entry(Items.COD, new String[]{"Raw Cod", "鳕鱼"}),
            Map.entry(Items.SALMON, new String[]{"Raw Salmon", "鲑鱼"}),
            Map.entry(Items.PUFFERFISH, new String[]{"Pufferfish", "河豚"}),
            Map.entry(Items.TROPICAL_FISH, new String[]{"Tropical Fish", "热带鱼"}),
            Map.entry(Items.LILY_PAD, new String[]{"Lily Pad", "睡莲"}),
            Map.entry(Items.BOWL, new String[]{"Bowl", "碗"}),
            Map.entry(Items.LEATHER, new String[]{"Leather", "皮革"}),
            Map.entry(Items.LEATHER_BOOTS, new String[]{"Leather Boots", "皮革靴子"}),
            Map.entry(Items.ROTTEN_FLESH, new String[]{"Rotten Flesh", "腐肉"}),
            Map.entry(Items.STICK, new String[]{"Stick", "木棍"}),
            Map.entry(Items.STRING, new String[]{"String", "线"}),
            Map.entry(Items.BONE, new String[]{"Bone", "骨头"}),
            Map.entry(Items.INK_SAC, new String[]{"Ink Sac", "墨囊"}),
            Map.entry(Items.TRIPWIRE_HOOK, new String[]{"Tripwire Hook", "绊线钩"}),
            Map.entry(Items.POTION, new String[]{"Water Bottle", "水瓶"})
    );

    /** 附魔中英名，key 为注册表 id 路径。 */
    private static final Map<String, String[]> ENCHANT_NAMES = Map.ofEntries(
            Map.entry("mending", new String[]{"Mending", "经验修补"}),
            Map.entry("unbreaking", new String[]{"Unbreaking", "耐久"}),
            Map.entry("luck_of_the_sea", new String[]{"Luck of the Sea", "海之眷顾"}),
            Map.entry("lure", new String[]{"Lure", "饵钓"}),
            Map.entry("protection", new String[]{"Protection", "保护"}),
            Map.entry("fire_protection", new String[]{"Fire Protection", "火焰保护"}),
            Map.entry("blast_protection", new String[]{"Blast Protection", "爆炸保护"}),
            Map.entry("projectile_protection", new String[]{"Projectile Protection", "弹射物保护"}),
            Map.entry("feather_falling", new String[]{"Feather Falling", "摔落缓冲"}),
            Map.entry("respiration", new String[]{"Respiration", "水下呼吸"}),
            Map.entry("aqua_affinity", new String[]{"Aqua Affinity", "水下速掘"}),
            Map.entry("thorns", new String[]{"Thorns", "荆棘"}),
            Map.entry("depth_strider", new String[]{"Depth Strider", "深海探索者"}),
            Map.entry("sharpness", new String[]{"Sharpness", "锋利"}),
            Map.entry("smite", new String[]{"Smite", "亡灵杀手"}),
            Map.entry("bane_of_arthropods", new String[]{"Bane of Arthropods", "节肢杀手"}),
            Map.entry("knockback", new String[]{"Knockback", "击退"}),
            Map.entry("fire_aspect", new String[]{"Fire Aspect", "火焰附加"}),
            Map.entry("looting", new String[]{"Looting", "抢夺"}),
            Map.entry("sweeping_edge", new String[]{"Sweeping Edge", "横扫之刃"}),
            Map.entry("efficiency", new String[]{"Efficiency", "效率"}),
            Map.entry("silk_touch", new String[]{"Silk Touch", "精准采集"}),
            Map.entry("fortune", new String[]{"Fortune", "时运"}),
            Map.entry("power", new String[]{"Power", "力量"}),
            Map.entry("punch", new String[]{"Punch", "冲击"}),
            Map.entry("flame", new String[]{"Flame", "火矢"}),
            Map.entry("infinity", new String[]{"Infinity", "无限"}),
            Map.entry("channeling", new String[]{"Channeling", "引雷"}),
            Map.entry("impaling", new String[]{"Impaling", "穿刺"}),
            Map.entry("loyalty", new String[]{"Loyalty", "忠诚"}),
            Map.entry("riptide", new String[]{"Riptide", "激流"}),
            Map.entry("multishot", new String[]{"Multishot", "多重射击"}),
            Map.entry("piercing", new String[]{"Piercing", "穿透"}),
            Map.entry("quick_charge", new String[]{"Quick Charge", "快速装填"}),
            Map.entry("soul_speed", new String[]{"Soul Speed", "灵魂疾行"}),
            Map.entry("swift_sneak", new String[]{"Swift Sneak", "迅捷潜行"}),
            Map.entry("density", new String[]{"Density", "致密"}),
            Map.entry("breach", new String[]{"Breach", "破甲"}),
            Map.entry("wind_burst", new String[]{"Wind Burst", "风爆"})
    );

    public static Component displayName(Item item) {
        String[] names = ITEM_NAMES.get(item);
        if (names == null) {
            return Component.translatable(item.getDescriptionId());
        }
        return Component.literal(names[AutoFishConfig.INSTANCE.isChinese() ? 1 : 0]);
    }

    public static Component enchantDisplayName(String id) {
        String[] names = ENCHANT_NAMES.get(id);
        if (names == null) {
            return Component.translatable("enchantment.minecraft." + id);
        }
        return Component.literal(names[AutoFishConfig.INSTANCE.isChinese() ? 1 : 0]);
    }

    /** 搜索匹配：中英名和 id 任一包含关键词即命中，两种语言都能搜。 */
    public static boolean itemMatches(Item item, String searchLower) {
        String[] names = ITEM_NAMES.getOrDefault(item, new String[]{"", ""});
        return names[0].toLowerCase().contains(searchLower)
                || names[1].contains(searchLower)
                || item.getDescriptionId().contains(searchLower);
    }

    public static boolean enchantMatches(String id, String searchLower) {
        String[] names = ENCHANT_NAMES.getOrDefault(id, new String[]{"", ""});
        return names[0].toLowerCase().contains(searchLower)
                || names[1].contains(searchLower)
                || id.contains(searchLower);
    }

    private LootCatalog() {
    }
}
