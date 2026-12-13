package com.ghostar.autofish.core;

import com.ghostar.autofish.config.AutoFishConfig;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * mod 自带的中英双语文案。界面语言由设置里的 language 决定（默认英文），
 * 独立于游戏语言：游戏是中文、mod 设英文，界面就是英文，反之亦然。
 * lang/*.json 仍保留给按键设置里的按键名使用。
 */
public final class Texts {

    private static final Map<String, String> EN = Map.ofEntries(
            Map.entry("ghostar-autofish.filter.auction", "%s: AH Sell"),
            Map.entry("ghostar-autofish.settings.auction_undercut", "AH undercut: %sk"),
            Map.entry("ghostar-autofish.settings.auction_undercut_m", "AH undercut (m): %sm"),
            Map.entry("ghostar-autofish.auction.listing", "Listing %s on AH: /ah sell %s"),
            Map.entry("ghostar-autofish.auction.opening", "Opening AH to price %s..."),
            Map.entry("ghostar-autofish.auction.no_gui", "AH GUI did not open, skipping listing"),
            Map.entry("ghostar-autofish.auction.not_found", "No %s with equal-or-better enchantments on AH, skipping listing"),
            Map.entry("ghostar-autofish.enchant.drop", "%s: DROP"),
            Map.entry("ghostar-autofish.enchant.keep", "%s: KEEP"),
            Map.entry("ghostar-autofish.enchant.min_level", "%s (keep at lvl %s+)"),
            Map.entry("ghostar-autofish.filter.drop", "   %s: DROP"),
            Map.entry("ghostar-autofish.filter.keep", "   %s: KEEP"),
            Map.entry("ghostar-autofish.filter.level", "Lvl"),
            Map.entry("ghostar-autofish.filter.mute", "MUTE"),
            Map.entry("ghostar-autofish.filter.ping", "PING"),
            Map.entry("ghostar-autofish.ping.caught", "§6🔔 Caught: §f%s"),
            Map.entry("ghostar-autofish.rod.swapped", "§eAutoFish: rod swapped"),
            Map.entry("ghostar-autofish.screen.back", "Back"),
            Map.entry("ghostar-autofish.screen.enchant", "Enchantment Keep Levels"),
            Map.entry("ghostar-autofish.screen.filter", "AutoFish · Item Filter"),
            Map.entry("ghostar-autofish.screen.page", "Page %s"),
            Map.entry("ghostar-autofish.screen.search", "Search..."),
            Map.entry("ghostar-autofish.screen.settings", "Settings"),
            Map.entry("ghostar-autofish.screen.stats", "Stats"),
            Map.entry("ghostar-autofish.settings.anti_afk", "Anti-AFK"),
            Map.entry("ghostar-autofish.settings.auto_eat", "Auto Eat"),
            Map.entry("ghostar-autofish.settings.donut_sell", "Donut Auto Sell (/sell)"),
            Map.entry("ghostar-autofish.settings.human_delay", "Human Delay"),
            Map.entry("ghostar-autofish.settings.off", ": OFF"),
            Map.entry("ghostar-autofish.settings.on", ": ON"),
            Map.entry("ghostar-autofish.settings.stop_low_durability", "Swap/Stop on Low Rod Durability"),
            Map.entry("ghostar-autofish.settings.watchdog", "Bobber Watchdog: %ss"),
            Map.entry("ghostar-autofish.settings.watchdog_off", "Bobber Watchdog: OFF"),
            Map.entry("ghostar-autofish.state.off", "§eAutoFish: §cOFF"),
            Map.entry("ghostar-autofish.state.on", "§eAutoFish: §aON"),
            Map.entry("ghostar-autofish.stats.casts", "§dCasts: §f%s"),
            Map.entry("ghostar-autofish.stats.fish", "§bFish Caught: §f%s"),
            Map.entry("ghostar-autofish.stats.hook_rate", "§cHook Success Rate: §f%s"),
            Map.entry("ghostar-autofish.stats.hooks", "§dSuccessful Hooks: §f%s"),
            Map.entry("ghostar-autofish.stats.junk", "§7Junk: §f%s"),
            Map.entry("ghostar-autofish.stats.reset", "Reset Stats"),
            Map.entry("ghostar-autofish.stats.treasure", "§6Treasure: §f%s"),
            Map.entry("ghostar-autofish.stats.treasure_rate", "§6Treasure Rate: §f%s"),
            Map.entry("ghostar-autofish.stats.uptime", "§eAFK Fishing: §f%s"),
            Map.entry("ghostar-autofish.stats.xp", "§aXP Earned (Est): §f%s"),
            Map.entry("ghostar-autofish.stop.cannot_open_chest", "§cAutoFish stopped: could not open the chest (server lag?)"),
            Map.entry("ghostar-autofish.stop.low_health", "§cAutoFish: disconnected due to low health!"),
            Map.entry("ghostar-autofish.stop.no_chest", "§cAutoFish stopped: inventory full and no chest nearby!"),
            Map.entry("ghostar-autofish.stop.no_rod", "§cAutoFish stopped: no usable fishing rod in inventory!"),
            Map.entry("ghostar-autofish.stop.sell_no_gui", "§cAutoFish stopped: the /sell GUI did not open!"),
            Map.entry("ghostar-autofish.stop.sell_still_full", "§cAutoFish stopped: non-keep items sold but inventory still full (full of kept items), please clear it!"),
            Map.entry("ghostar-autofish.watchdog.recast", "§eAutoFish: bobber timed out, recasting"),
            Map.entry("ghostar-autofish.stop.still_full", "§cAutoFish stopped: inventory still full after depositing, please clear it or use another chest!"),
            Map.entry("ghostar-autofish.settings.language", "Language: English")
    );

    private static final Map<String, String> ZH = Map.ofEntries(
            Map.entry("ghostar-autofish.filter.auction", "%s：拍卖上架"),
            Map.entry("ghostar-autofish.settings.auction_undercut", "拍卖压价：%sk"),
            Map.entry("ghostar-autofish.settings.auction_undercut_m", "拍卖压价(m级)：%sm"),
            Map.entry("ghostar-autofish.auction.listing", "拍卖上架 %s：/ah sell %s"),
            Map.entry("ghostar-autofish.auction.opening", "正在打开拍卖行给 %s 查价…"),
            Map.entry("ghostar-autofish.auction.no_gui", "拍卖行界面没打开，跳过上架"),
            Map.entry("ghostar-autofish.auction.not_found", "拍卖行没找到附魔不比咱们差的 %s，跳过上架"),
            Map.entry("ghostar-autofish.enchant.drop", "%s：不保留"),
            Map.entry("ghostar-autofish.enchant.keep", "%s：保留"),
            Map.entry("ghostar-autofish.enchant.min_level", "%s（最低 %s 级保留）"),
            Map.entry("ghostar-autofish.filter.drop", "   %s：不保留"),
            Map.entry("ghostar-autofish.filter.keep", "   %s：保留"),
            Map.entry("ghostar-autofish.filter.level", "等级"),
            Map.entry("ghostar-autofish.filter.mute", "静音"),
            Map.entry("ghostar-autofish.filter.ping", "提醒"),
            Map.entry("ghostar-autofish.ping.caught", "§6🔔 钓到：§f%s"),
            Map.entry("ghostar-autofish.rod.swapped", "§e自动钓鱼：已换鱼竿"),
            Map.entry("ghostar-autofish.screen.back", "返回"),
            Map.entry("ghostar-autofish.screen.enchant", "附魔保留等级"),
            Map.entry("ghostar-autofish.screen.filter", "自动钓鱼 · 物品过滤"),
            Map.entry("ghostar-autofish.screen.page", "第 %s 页"),
            Map.entry("ghostar-autofish.screen.search", "搜索…"),
            Map.entry("ghostar-autofish.screen.settings", "设置"),
            Map.entry("ghostar-autofish.screen.stats", "统计"),
            Map.entry("ghostar-autofish.settings.anti_afk", "Anti-AFK 防挂机"),
            Map.entry("ghostar-autofish.settings.auto_eat", "自动吃东西"),
            Map.entry("ghostar-autofish.settings.donut_sell", "Donut 自动售卖（/sell）"),
            Map.entry("ghostar-autofish.settings.human_delay", "真人延迟"),
            Map.entry("ghostar-autofish.settings.off", "：关"),
            Map.entry("ghostar-autofish.settings.on", "：开"),
            Map.entry("ghostar-autofish.settings.stop_low_durability", "鱼竿快坏时换竿/停机"),
            Map.entry("ghostar-autofish.settings.watchdog", "浮漂看门狗：%s 秒"),
            Map.entry("ghostar-autofish.settings.watchdog_off", "浮漂看门狗：关"),
            Map.entry("ghostar-autofish.state.off", "§e自动钓鱼：§c关"),
            Map.entry("ghostar-autofish.state.on", "§e自动钓鱼：§a开"),
            Map.entry("ghostar-autofish.stats.casts", "§d抛竿次数：§f%s"),
            Map.entry("ghostar-autofish.stats.fish", "§b钓到的鱼：§f%s"),
            Map.entry("ghostar-autofish.stats.hook_rate", "§c上钩成功率：§f%s"),
            Map.entry("ghostar-autofish.stats.hooks", "§d成功收竿：§f%s"),
            Map.entry("ghostar-autofish.stats.junk", "§7垃圾：§f%s"),
            Map.entry("ghostar-autofish.stats.reset", "重置统计"),
            Map.entry("ghostar-autofish.stats.treasure", "§6宝藏：§f%s"),
            Map.entry("ghostar-autofish.stats.treasure_rate", "§6宝藏率：§f%s"),
            Map.entry("ghostar-autofish.stats.uptime", "§e挂机钓鱼时长：§f%s"),
            Map.entry("ghostar-autofish.stats.xp", "§a经验（估算）：§f%s"),
            Map.entry("ghostar-autofish.stop.cannot_open_chest", "§c自动钓鱼已停止：打不开箱子（服务器延迟？）"),
            Map.entry("ghostar-autofish.stop.low_health", "§c自动钓鱼：血量过低，已断开连接！"),
            Map.entry("ghostar-autofish.stop.no_chest", "§c自动钓鱼已停止：背包已满，附近没有箱子！"),
            Map.entry("ghostar-autofish.stop.no_rod", "§c自动钓鱼已停止：背包里没有可用鱼竿！"),
            Map.entry("ghostar-autofish.stop.sell_no_gui", "§c自动钓鱼已停止：/sell 界面没有打开！"),
            Map.entry("ghostar-autofish.stop.sell_still_full", "§c自动钓鱼已停止：不保留物品已卖完但背包仍满（被保留物品占满），请清理背包！"),
            Map.entry("ghostar-autofish.watchdog.recast", "§e自动钓鱼：浮漂超时，收竿重抛"),
            Map.entry("ghostar-autofish.stop.still_full", "§c自动钓鱼已停止：存完背包仍满，请清理背包或换个箱子！"),
            Map.entry("ghostar-autofish.settings.language", "语言：中文")
    );

    /** 按当前界面语言取文案，%s 依次用 args 填充（Component 参数取其文本）。 */
    public static MutableComponent t(String key, Object... args) {
        Map<String, String> table = AutoFishConfig.INSTANCE.isChinese() ? ZH : EN;
        String text = table.getOrDefault(key, EN.getOrDefault(key, key));
        for (Object arg : args) {
            String value = arg instanceof Component component
                    ? component.getString()
                    : String.valueOf(arg);
            text = text.replaceFirst("%s", java.util.regex.Matcher.quoteReplacement(value));
        }
        return Component.literal(text);
    }

    private Texts() {
    }
}
