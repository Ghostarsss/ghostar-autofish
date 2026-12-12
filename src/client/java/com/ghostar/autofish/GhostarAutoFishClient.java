package com.ghostar.autofish;

import com.ghostar.autofish.config.AutoFishConfig;
import com.ghostar.autofish.core.FishingController;
import com.ghostar.autofish.core.ItemFilter;
import com.ghostar.autofish.screen.FilterScreen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/**
 * Ghostar AutoFish 入口：注册按键（默认 V 开关、B 菜单，均可在按键设置重绑），
 * 每 tick 驱动钓鱼状态机与背包过滤。
 */
public class GhostarAutoFishClient implements ClientModInitializer {

    public static KeyMapping toggleKey;
    public static KeyMapping menuKey;

    @Override
    public void onInitializeClient() {
        AutoFishConfig.INSTANCE.load();

        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ghostar-autofish.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_V,
                KeyMapping.Category.MISC));
        menuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ghostar-autofish.menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_B,
                KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                FishingController.INSTANCE.setEnabled(
                        client, !FishingController.INSTANCE.isEnabled());
            }
            if (menuKey.consumeClick() && client.gui.screen() == null) {
                client.gui.setScreen(new FilterScreen(null));
            }
            if (client.player != null) {
                ItemFilter.tick(client, FishingController.INSTANCE.isEnabled());
                FishingController.INSTANCE.tick(client);
            }
        });
    }
}
