package com.ghostar.autofish.mixin;

import com.ghostar.autofish.core.FishingController;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 上钩检测：监听服务器发来的声音包，浮漂水花声
 * （FISHING_BOBBER_SPLASH）出现时通知状态机，由它按距离确认是不是自己的浮漂。
 */
@Mixin(ClientPacketListener.class)
public class SoundMixin {

    @Inject(method = "handleSoundEvent", at = @At("HEAD"))
    private void ghostarAutofish$onSound(ClientboundSoundPacket packet, CallbackInfo ci) {
        if (FishingController.INSTANCE.isEnabled()
                && packet.getSound().value() == SoundEvents.FISHING_BOBBER_SPLASH) {
            FishingController.INSTANCE.onSplash(packet.getX(), packet.getY(), packet.getZ());
        }
    }
}
