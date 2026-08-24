package net.cpsmod.mixin;

import net.cpsmod.CpsTracker;
import net.minecraft.client.Mouse;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks the raw GLFW mouse-button callback so every physical click is
 * counted once, regardless of what screen (or no screen) is open.
 */
@Mixin(Mouse.class)
public class MouseMixin {

    @Inject(method = "onMouseButton", at = @At("HEAD"))
    private void cpsmod$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS) {
            return; // only count the press, not the release
        }

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            CpsTracker.INSTANCE.onLeftClick();
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            CpsTracker.INSTANCE.onRightClick();
        }
    }
}
