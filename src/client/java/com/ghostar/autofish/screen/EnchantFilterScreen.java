package com.ghostar.autofish.screen;

import com.ghostar.autofish.config.AutoFishConfig;
import com.ghostar.autofish.core.LootCatalog;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

/**
 * 附魔保留等级页：每个附魔设定“达到几级就保留”（点击循环：不保留 -> 1 -> … -> 最高级）。
 * 附魔名走原版翻译键 enchantment.minecraft.*，中文客户端显示中文。
 * 判定在 ItemFilter 里读注册表 id，与界面语言无关。
 */
public class EnchantFilterScreen extends Screen {

    private static final int ITEMS_PER_PAGE = 12;

    private final Screen parent;
    private final Item filterItem;
    private EditBox searchField;
    private int page;

    public EnchantFilterScreen(Screen parent, Item filterItem) {
        super(Component.translatable("ghostar-autofish.screen.enchant"));
        this.parent = parent;
        this.filterItem = filterItem;
    }

    @Override
    protected void init() {
        super.init();
        searchField = new EditBox(font, width / 2 - 100, 25, 200, 15,
                Component.translatable("ghostar-autofish.screen.search"));
        searchField.setResponder(s -> refreshWidgets());
        refreshWidgets();
    }

    private void refreshWidgets() {
        clearWidgets();
        addRenderableWidget(searchField);
        setFocused(searchField);
        AutoFishConfig config = AutoFishConfig.INSTANCE;
        String search = searchField.getValue().toLowerCase();
        List<LootCatalog.EnchantDef> filtered = LootCatalog.enchantsFor(filterItem).stream()
                .filter(def -> enchantName(def.id()).getString().toLowerCase().contains(search)
                        || def.id().contains(search))
                .toList();
        int maxPages = Math.max(1, (int) Math.ceil(filtered.size() / (double) ITEMS_PER_PAGE));
        page = Math.min(page, maxPages - 1);

        int x = width / 2 - 210;
        int y = 50;
        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, filtered.size());
        for (int i = start; i < end; i++) {
            LootCatalog.EnchantDef def = filtered.get(i);
            addRenderableWidget(Button.builder(label(def, config), button -> {
                        int next = config.enchantKeep.getOrDefault(def.id(), -1) + 1;
                        if (next == 0) {
                            next = 1;
                        }
                        if (next > def.maxLevel()) {
                            next = -1;
                        }
                        config.enchantKeep.put(def.id(), next);
                        config.save();
                        button.setMessage(label(def, config));
                    })
                    .bounds(x, y, 200, 20).build());
            y += 24;
            if (y >= 194) {
                y = 50;
                x += 225;
            }
        }

        addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            if (page > 0) {
                page--;
                refreshWidgets();
            }
        }).bounds(width / 2 - 40, height - 45, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            if (page < maxPages - 1) {
                page++;
                refreshWidgets();
            }
        }).bounds(width / 2 + 20, height - 45, 20, 20).build());
        addRenderableWidget(Button.builder(
                        Component.translatable("ghostar-autofish.screen.back"),
                        button -> minecraft.gui.setScreen(parent))
                .bounds(width / 2 - 100, height - 25, 200, 20).build());
    }

    private static Component enchantName(String id) {
        return Component.translatable("enchantment.minecraft." + id);
    }

    private static Component label(LootCatalog.EnchantDef def, AutoFishConfig config) {
        int level = config.enchantKeep.getOrDefault(def.id(), -1);
        if (level == -1) {
            return Component.translatable("ghostar-autofish.enchant.drop", enchantName(def.id()));
        }
        if (def.maxLevel() == 1) {
            return Component.translatable("ghostar-autofish.enchant.keep", enchantName(def.id()));
        }
        return Component.translatable("ghostar-autofish.enchant.min_level", enchantName(def.id()), level);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, -872415232);
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, title, width / 2, 10, -1);
        context.centeredText(font,
                Component.translatable("ghostar-autofish.screen.page", page + 1),
                width / 2, height - 40, -1);
    }
}
