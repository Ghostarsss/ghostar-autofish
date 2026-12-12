package com.ghostar.autofish.screen;

import com.ghostar.autofish.config.AutoFishConfig;
import com.ghostar.autofish.core.Texts;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 设置页：真人延迟、Anti-AFK、自动吃、低耐久停机、Donut 自动售卖、
 * 界面语言（中/英切换，默认英文）、拍卖压价、浮漂看门狗秒数。
 * 每一项改动立即保存，重启不丢失。
 */
public class SettingsScreen extends Screen {

    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Texts.t("ghostar-autofish.screen.settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        int x = width / 2 - 100;
        int y = 30;
        y = addToggle(x, y, "ghostar-autofish.settings.human_delay",
                () -> config.humanDelay, v -> config.humanDelay = v);
        y = addToggle(x, y, "ghostar-autofish.settings.anti_afk",
                () -> config.antiAfk, v -> config.antiAfk = v);
        y = addToggle(x, y, "ghostar-autofish.settings.auto_eat",
                () -> config.autoEat, v -> config.autoEat = v);
        y = addToggle(x, y, "ghostar-autofish.settings.stop_low_durability",
                () -> config.stopOnLowDurability, v -> config.stopOnLowDurability = v);
        y = addToggle(x, y, "ghostar-autofish.settings.donut_sell",
                () -> config.donutSell, v -> config.donutSell = v);
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.settings.language"), button -> {
                            config.language = config.isChinese() ? "en" : "zh";
                            config.save();
                            // 重建界面，让所有文案立刻换成新语言
                            minecraft.gui.setScreen(new SettingsScreen(parent));
                        })
                .bounds(x, y, 200, 20).build());
        y += 25;
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.settings.auction_undercut",
                                config.auctionUndercutK), button -> {
                            config.auctionUndercutK = switch (config.auctionUndercutK) {
                                case 0 -> 1;
                                case 1 -> 2;
                                case 2 -> 3;
                                case 3 -> 5;
                                case 5 -> 10;
                                case 10 -> 20;
                                default -> 0;
                            };
                            config.save();
                            button.setMessage(Texts.t(
                                    "ghostar-autofish.settings.auction_undercut",
                                    config.auctionUndercutK));
                        })
                .bounds(x, y, 200, 20).build());
        y += 25;
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.settings.auction_undercut_m",
                                undercutMLabel(config)), button -> {
                            config.auctionUndercutTenthsM = switch (config.auctionUndercutTenthsM) {
                                case 0 -> 1;
                                case 1 -> 2;
                                case 2 -> 3;
                                case 3 -> 5;
                                case 5 -> 10;
                                default -> 0;
                            };
                            config.save();
                            button.setMessage(Texts.t(
                                    "ghostar-autofish.settings.auction_undercut_m",
                                    undercutMLabel(config)));
                        })
                .bounds(x, y, 200, 20).build());
        y += 25;
        addRenderableWidget(Button.builder(watchdogLabel(config), button -> {
                    config.watchdogSeconds = switch (config.watchdogSeconds) {
                        case 30 -> 50;
                        case 50 -> 90;
                        case 90 -> 0;
                        default -> 30;
                    };
                    config.save();
                    button.setMessage(watchdogLabel(config));
                })
                .bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.screen.back"),
                        button -> minecraft.gui.setScreen(parent))
                .bounds(width / 2 - 100, height - 30, 200, 20).build());
    }

    private int addToggle(int x, int y, String key, BooleanSupplier getter, Consumer<Boolean> setter) {
        addRenderableWidget(Button.builder(toggleLabel(key, getter.getAsBoolean()), button -> {
                    setter.accept(!getter.getAsBoolean());
                    AutoFishConfig.INSTANCE.save();
                    button.setMessage(toggleLabel(key, getter.getAsBoolean()));
                })
                .bounds(x, y, 200, 20).build());
        return y + 25;
    }

    private static Component toggleLabel(String key, boolean on) {
        return Texts.t(key).append(Texts.t(
                on ? "ghostar-autofish.settings.on" : "ghostar-autofish.settings.off"));
    }

    private static String undercutMLabel(AutoFishConfig config) {
        int tenths = config.auctionUndercutTenthsM;
        return tenths % 10 == 0
                ? Integer.toString(tenths / 10)
                : (tenths / 10) + "." + (tenths % 10);
    }

    private static Component watchdogLabel(AutoFishConfig config) {
        return config.watchdogSeconds == 0
                ? Texts.t("ghostar-autofish.settings.watchdog_off")
                : Texts.t("ghostar-autofish.settings.watchdog", config.watchdogSeconds);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, -872415232);
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, Texts.t("ghostar-autofish.screen.settings"), width / 2, 10, -1);
    }
}
