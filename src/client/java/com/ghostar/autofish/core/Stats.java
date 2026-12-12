package com.ghostar.autofish.core;

/**
 * 本次运行的钓鱼统计（内存计数，统计页可一键重置）。
 * 口径：casts = 抛竿次数，hooks = 水花触发的成功收竿次数，
 * 成功率 = hooks / casts，宝藏率 = treasure / casts，互不混淆。
 */
public final class Stats {

    public static int casts;
    public static int hooks;
    public static int fish;
    public static int treasure;
    public static int junk;
    /** 经验估算：原版钓鱼每次 1–6 点，客户端拿不到精确值，按钓获次数估算并在界面标注“估算”。 */
    public static int xpEstimate;
    public static long enabledTicks;

    public static void reset() {
        casts = 0;
        hooks = 0;
        fish = 0;
        treasure = 0;
        junk = 0;
        xpEstimate = 0;
        enabledTicks = 0;
    }

    public static String uptime() {
        long totalSeconds = enabledTicks / 20;
        return String.format("%02d:%02d:%02d",
                totalSeconds / 3600, totalSeconds / 60 % 60, totalSeconds % 60);
    }

    public static String hookRate() {
        return casts == 0 ? "0%" : (hooks * 100 / casts) + "%";
    }

    public static String treasureRate() {
        return casts == 0 ? "0%" : (treasure * 100 / casts) + "%";
    }

    private Stats() {
    }
}
