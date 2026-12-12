package com.ghostar.autofish.screen;

import com.ghostar.autofish.config.AutoFishConfig;
import com.ghostar.autofish.core.Texts;
import com.ghostar.autofish.core.LootCatalog;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 主菜单（B 键）：21 种钓鱼产物逐个设置保留/不保留与提醒，
 * 弓/钓鱼竿在 Donut 开启时多一个「拍卖上架」状态；
 * 附魔书/鱼竿/弓可进附魔保留等级页；右上角进设置与统计。
 * 所有改动立即保存到配置文件。
 */
public class FilterScreen extends Screen {

    private record ItemPos(Item item, int x, int y) {
    }

    private static final int ITEMS_PER_PAGE = 12;

    private final Screen parent;
    private final List<ItemPos> itemPositions = new ArrayList<>();
    private EditBox searchField;
    private int page;

    public FilterScreen(Screen parent) {
        super(Texts.t("ghostar-autofish.screen.filter"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        searchField = new EditBox(font, width / 2 - 100, 25, 200, 15,
                Texts.t("ghostar-autofish.screen.search"));
        searchField.setResponder(s -> refreshWidgets());
        refreshWidgets();
    }

    private void refreshWidgets() {
        clearWidgets();
        itemPositions.clear();
        addRenderableWidget(searchField);
        setFocused(searchField);
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.screen.settings"),
                        button -> minecraft.gui.setScreen(new SettingsScreen(this)))
                .bounds(width / 2 + 110, 23, 60, 20).build());
        addRenderableWidget(Button.builder(
                        Texts.t("ghostar-autofish.screen.stats"),
                        button -> minecraft.gui.setScreen(new StatsScreen(this)))
                .bounds(width / 2 + 175, 23, 50, 20).build());

        AutoFishConfig config = AutoFishConfig.INSTANCE;
        String search = searchField.getValue().toLowerCase();
        List<Item> filtered = LootCatalog.ALL_LOOT.stream()
                .filter(item -> LootCatalog.itemMatches(item, search))
                .toList();
        int maxPages = Math.max(1, (int) Math.ceil(filtered.size() / (double) ITEMS_PER_PAGE));
        page = Math.min(page, maxPages - 1);

        int x = width / 2 - 210;
        int y = 50;
        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, filtered.size());
        for (int i = start; i < end; i++) {
            Item item = filtered.get(i);
            Component name = LootCatalog.displayName(item);
            addRenderableWidget(Button.builder(keepLabel(name, config, item),
                            button -> {
                                cycleFilterState(config, item);
                                config.save();
                                button.setMessage(keepLabel(name, config, item));
                            })
                    .bounds(x, y, 140, 20).build());
            addRenderableWidget(Button.builder(pingLabel(config.pingItems.contains(item)),
                            button -> {
                                if (!config.pingItems.remove(item)) {
                                    config.pingItems.add(item);
                                }
                                config.save();
                                button.setMessage(pingLabel(config.pingItems.contains(item)));
                            })
                    .bounds(x + 145, y, 40, 20).build());
            if (item == Items.ENCHANTED_BOOK || item == Items.FISHING_ROD || item == Items.BOW) {
                addRenderableWidget(Button.builder(
                                Texts.t("ghostar-autofish.filter.level"),
                                button -> minecraft.gui.setScreen(new EnchantFilterScreen(this, item)))
                        .bounds(x + 190, y, 30, 20).build());
            }
            itemPositions.add(new ItemPos(item, x + 4, y + 2));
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
                        Texts.t("ghostar-autofish.screen.back"),
                        button -> minecraft.gui.setScreen(parent))
                .bounds(width / 2 - 100, height - 25, 200, 20).build());
    }

    private static Component keepLabel(Component name, AutoFishConfig config, Item item) {
        if (config.auctionItems.contains(item)) {
            return Texts.t("ghostar-autofish.filter.auction", name);
        }
        return Texts.t(
                config.junkItems.contains(item)
                        ? "ghostar-autofish.filter.drop" : "ghostar-autofish.filter.keep",
                name);
    }

    /**
     * 过滤状态循环：保留 -> 不保留 -> 拍卖上架 -> 保留。
     * 拍卖上架只有弓/钓鱼竿、且设置里开启了 Donut 时才能选；
     * Donut 没开时只在保留/不保留之间切换。
     */
    private static void cycleFilterState(AutoFishConfig config, Item item) {
        boolean auctionable = config.donutSell
                && (item == Items.BOW || item == Items.FISHING_ROD);
        if (config.auctionItems.remove(item)) {
            // 拍卖上架 -> 保留
        } else if (config.junkItems.remove(item)) {
            // 不保留 -> 拍卖上架（可上架时）或保留
            if (auctionable) {
                config.auctionItems.add(item);
            }
        } else {
            // 保留 -> 不保留
            config.junkItems.add(item);
        }
    }

    private static Component pingLabel(boolean ping) {
        return Texts.t(
                ping ? "ghostar-autofish.filter.ping" : "ghostar-autofish.filter.mute");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, -872415232);
        super.extractRenderState(context, mouseX, mouseY, delta);
        for (ItemPos pos : itemPositions) {
            context.item(new ItemStack(pos.item()), pos.x(), pos.y());
        }
        context.centeredText(font, Texts.t("ghostar-autofish.screen.filter"), width / 2, 10, -1);
        context.centeredText(font,
                Texts.t("ghostar-autofish.screen.page", page + 1),
                width / 2, height - 40, -1);
    }
}
