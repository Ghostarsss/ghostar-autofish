package com.ghostar.autofish.screen;

import com.ghostar.autofish.core.Texts;

import com.ghostar.autofish.core.Stats;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 统计页：本次运行时长、抛竿/上钩、鱼/宝藏/垃圾、经验估算、成功率与宝藏率，可重置。 */
public class StatsScreen extends Screen {

    private final Screen parent;

    public StatsScreen(Screen parent) {
        super(Texts.t("ghostar-autofish.screen.stats"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.stats.reset"),
                        button -> Stats.reset())
                .bounds(width / 2 - 100, height - 55, 200, 20).build());
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.screen.back"),
                        button -> minecraft.gui.setScreen(parent))
                .bounds(width / 2 - 100, height - 30, 200, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, -872415232);
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, Texts.t("ghostar-autofish.screen.stats"), width / 2, 10, -1);
        int y = 40;
        y = line(context, y, "ghostar-autofish.stats.uptime", Stats.uptime());
        y = line(context, y, "ghostar-autofish.stats.casts", Stats.casts);
        y = line(context, y, "ghostar-autofish.stats.hooks", Stats.hooks);
        y = line(context, y, "ghostar-autofish.stats.fish", Stats.fish);
        y = line(context, y, "ghostar-autofish.stats.treasure", Stats.treasure);
        y = line(context, y, "ghostar-autofish.stats.junk", Stats.junk);
        y = line(context, y, "ghostar-autofish.stats.xp", Stats.xpEstimate);
        y = line(context, y, "ghostar-autofish.stats.hook_rate", Stats.hookRate());
        line(context, y, "ghostar-autofish.stats.treasure_rate", Stats.treasureRate());
    }

    private int line(GuiGraphicsExtractor context, int y, String key, Object value) {
        context.centeredText(font, Texts.t(key, value), width / 2, y, -1);
        return y + 18;
    }
}
