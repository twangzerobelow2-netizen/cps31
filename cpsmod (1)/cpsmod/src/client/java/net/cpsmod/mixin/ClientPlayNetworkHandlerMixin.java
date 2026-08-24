package net.cpsmod.mixin;

import net.cpsmod.PlayerCpsTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The server sends an EntityAnimationS2CPacket to nearby clients whenever an
 * entity swings its hand (i.e. attacks / left-clicks). Every other player's
 * client mirrors what your own MouseMixin does for you locally — this is the
 * closest observable signal for their click rate.
 *
 * Animation ids (stable part of the network protocol, not mapping-dependent):
 *   0 = swing main hand, 3 = swing off hand. Both count as a "click".
 */
@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {

    private static final int ANIM_SWING_MAIN_HAND = 0;
    private static final int ANIM_SWING_OFF_HAND = 3;

    @Inject(method = "onEntityAnimation", at = @At("HEAD"))
    private void cpsmod$onEntityAnimation(EntityAnimationS2CPacket packet, CallbackInfo ci) {
        int animationId = packet.getAnimationId();
        if (animationId != ANIM_SWING_MAIN_HAND && animationId != ANIM_SWING_OFF_HAND) {
            return;
        }

        World world = MinecraftClient.getInstance().world;
        if (world == null) {
            return;
        }

        Entity entity = packet.getEntity(world);
        if (!(entity instanceof PlayerEntity player)) {
            return;
        }

        // Don't double-count yourself; your own clicks are already tracked by MouseMixin.
        if (player == MinecraftClient.getInstance().player) {
            return;
        }

        PlayerCpsTracker.INSTANCE.onSwing(player.getUuid());
    }
}
