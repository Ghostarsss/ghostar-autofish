package com.ghostar.autofish.config;

import com.ghostar.autofish.core.LootCatalog;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * 全部配置的唯一入口：功能开关、垃圾/提醒过滤、附魔保留等级、Donut 售卖命令。
 * 存在 Fabric 配置目录 {@code config/ghostar-autofish.properties}，
 * 任何一项改动都立即落盘，重启游戏不丢失。
 */
public final class AutoFishConfig {

    public static final AutoFishConfig INSTANCE = new AutoFishConfig();

    // 功能开关
    public boolean humanDelay;
    public boolean antiAfk;
    public boolean autoEat;
    /** 鱼竿剩余耐久 <= 2 时换竿；没有备竿就停机，绝不把竿用到断。默认开。 */
    public boolean stopOnLowDurability = true;
    /** Donut 自动售卖：背包满时用 /sell 售卖代替找箱子存物。默认关。 */
    public boolean donutSell;
    /** 售卖命令（不带斜杠），默认 sell；可在配置文件里改。 */
    public String sellCommand = "sell";
    /** 浮漂超时看门狗秒数：超过没水花就收竿重抛；0 = 关闭。 */
    public int watchdogSeconds = 50;
    /** 界面语言：en = English（默认），zh = 中文。独立于游戏语言。 */
    public String language = "en";
    /** 产物目录版本：旧配置升级时给新增物品补默认设置用。 */
    public int lootVersion = 1;
    /** 拍卖上架压价（k）：参考价不到 1m 时按 拍卖价 - 这个数 上架。默认 3k。 */
    public int auctionUndercutK = 3;
    /** 参考价到 m 级别时的压价（0.1m 为单位）：默认 1 = 0.1m。 */
    public int auctionUndercutTenthsM = 1;

    public boolean isChinese() {
        return "zh".equals(language);
    }

    // 过滤
    public final Set<Item> junkItems = new HashSet<>();
    public final Set<Item> pingItems = new HashSet<>();
    /** 设为「拍卖上架」的物品（仅弓/钓鱼竿，Donut 开启时才生效）。 */
    public final Set<Item> auctionItems = new HashSet<>();
    /** 附魔 id 路径 -> 保留的最低等级，-1 = 不保留。 */
    public final Map<String, Integer> enchantKeep = new LinkedHashMap<>();

    private final Map<String, Item> idToItem = new HashMap<>();

    private AutoFishConfig() {
        for (Item item : LootCatalog.ALL_LOOT) {
            idToItem.put(item.getDescriptionId(), item);
        }
        junkItems.addAll(LootCatalog.DEFAULT_JUNK);
        for (LootCatalog.EnchantDef def : LootCatalog.ENCHANTS) {
            enchantKeep.put(def.id(), def.defaultKeepLevel());
        }
    }

    private Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("ghostar-autofish.properties");
    }

    public void load() {
        Path path = file();
        if (!Files.exists(path)) {
            save();
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            System.err.println("[GhostarAutoFish] Failed to load config: " + e.getMessage());
            return;
        }
        humanDelay = bool(props, "human_delay", humanDelay);
        antiAfk = bool(props, "anti_afk", antiAfk);
        autoEat = bool(props, "auto_eat", autoEat);
        stopOnLowDurability = bool(props, "stop_on_low_durability", stopOnLowDurability);
        donutSell = bool(props, "donut_sell", donutSell);
        language = "zh".equals(props.getProperty("language", "en")) ? "zh" : "en";
        sellCommand = props.getProperty("sell_command", sellCommand).replace("/", "").trim();
        if (sellCommand.isEmpty()) {
            sellCommand = "sell";
        }
        try {
            watchdogSeconds = Math.max(0, Integer.parseInt(props.getProperty("watchdog_seconds", "50")));
        } catch (NumberFormatException ignored) {
            watchdogSeconds = 50;
        }
        readItems(props.getProperty("junk_items"), junkItems);
        try {
            lootVersion = Integer.parseInt(props.getProperty("loot_version", "0"));
        } catch (NumberFormatException ignored) {
            lootVersion = 0;
        }
        if (lootVersion < 1) {
            // 1.0.4 新增水瓶：旧配置默认设为不保留，用户之后改了会保存下来
            junkItems.add(Items.POTION);
            lootVersion = 1;
        }
        readItems(props.getProperty("ping_items"), pingItems);
        readItems(props.getProperty("auction_items"), auctionItems);
        try {
            auctionUndercutK = Math.max(0, Integer.parseInt(
                    props.getProperty("auction_undercut_k", "3")));
        } catch (NumberFormatException ignored) {
            auctionUndercutK = 3;
        }
        try {
            auctionUndercutTenthsM = Math.max(0, Integer.parseInt(
                    props.getProperty("auction_undercut_m_tenths", "1")));
        } catch (NumberFormatException ignored) {
            auctionUndercutTenthsM = 1;
        }
        for (String key : props.stringPropertyNames()) {
            if (key.startsWith("enchant.")) {
                try {
                    enchantKeep.put(key.substring("enchant.".length()),
                            Integer.parseInt(props.getProperty(key)));
                } catch (NumberFormatException ignored) {
                    // 坏值跳过，保留默认
                }
            }
        }
    }

    public void save() {
        Properties props = new Properties();
        props.setProperty("human_delay", Boolean.toString(humanDelay));
        props.setProperty("anti_afk", Boolean.toString(antiAfk));
        props.setProperty("auto_eat", Boolean.toString(autoEat));
        props.setProperty("stop_on_low_durability", Boolean.toString(stopOnLowDurability));
        props.setProperty("donut_sell", Boolean.toString(donutSell));
        props.setProperty("language", language);
        props.setProperty("loot_version", Integer.toString(lootVersion));
        props.setProperty("sell_command", sellCommand);
        props.setProperty("watchdog_seconds", Integer.toString(watchdogSeconds));
        props.setProperty("junk_items", joinItems(junkItems));
        props.setProperty("ping_items", joinItems(pingItems));
        props.setProperty("auction_items", joinItems(auctionItems));
        props.setProperty("auction_undercut_k", Integer.toString(auctionUndercutK));
        props.setProperty("auction_undercut_m_tenths", Integer.toString(auctionUndercutTenthsM));
        enchantKeep.forEach((id, level) -> props.setProperty("enchant." + id, level.toString()));
        try {
            Files.createDirectories(file().getParent());
            try (OutputStream out = Files.newOutputStream(file())) {
                props.store(out, "Ghostar AutoFish settings");
            }
        } catch (IOException e) {
            System.err.println("[GhostarAutoFish] Failed to save config: " + e.getMessage());
        }
    }

    private static boolean bool(Properties props, String key, boolean fallback) {
        String value = props.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value);
    }

    private void readItems(String raw, Set<Item> target) {
        if (raw == null) {
            return;
        }
        target.clear();
        for (String id : raw.split(",")) {
            Item item = idToItem.get(id.trim());
            if (item != null) {
                target.add(item);
            }
        }
    }

    private static String joinItems(Set<Item> items) {
        StringBuilder sb = new StringBuilder();
        for (Item item : items) {
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append(item.getDescriptionId());
        }
        return sb.toString();
    }
}
