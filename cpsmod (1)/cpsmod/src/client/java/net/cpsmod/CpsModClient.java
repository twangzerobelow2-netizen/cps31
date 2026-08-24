package net.cpsmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CpsModClient implements ClientModInitializer {

    private static final int MARGIN_X = 6;
    private static final int MARGIN_Y = 6;
    private static final int LINE_HEIGHT = 10;

    // Colors (ARGB)
    private static final int COLOR_NORMAL = 0xFFFFFFFF;   // white
    private static final int COLOR_WARN = 0xFFFFFF55;     // yellow, approaching threshold
    private static final int COLOR_FLAGGED = 0xFFFF5555;  // red, at/over threshold
    private static final int SHADOW_BG = 0x80000000;      // translucent black backdrop

    @Override
    public void onInitializeClient() {
        // Refresh both rolling CPS windows once per tick.
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            CpsTracker.INSTANCE.update();
            PlayerCpsTracker.INSTANCE.update();
        });

        // Draw the HUD every frame, top-left corner.
        HudRenderCallback.EVENT.register(this::renderHud);
    }

    private void renderHud(DrawContext context, net.minecraft.client.render.RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden) {
            return;
        }

        CpsTracker tracker = CpsTracker.INSTANCE;
        int cps = tracker.getMaxCps();
        boolean flagged = tracker.isOverThreshold();

        String label = "CPS: " + cps;
        if (flagged) {
            label += "  \u26A0 FAST"; // warning triangle
        }

        int color;
        if (flagged) {
            color = COLOR_FLAGGED;
        } else if (cps >= CpsTracker.THRESHOLD - 5) {
            color = COLOR_WARN;
        } else {
            color = COLOR_NORMAL;
        }

        int textWidth = client.textRenderer.getWidth(label);

        // subtle backdrop so the text is legible over any background
        context.fill(MARGIN_X - 3, MARGIN_Y - 2, MARGIN_X + textWidth + 3, MARGIN_Y + LINE_HEIGHT, SHADOW_BG);

        context.drawTextWithShadow(client.textRenderer, label, MARGIN_X, MARGIN_Y, color);

        // Optional breakdown line: left vs right click CPS
        String breakdown = "L:" + tracker.getLeftCps() + " R:" + tracker.getRightCps();
        int breakdownWidth = client.textRenderer.getWidth(breakdown);
        context.fill(MARGIN_X - 3, MARGIN_Y + LINE_HEIGHT - 1, MARGIN_X + breakdownWidth + 3, MARGIN_Y + LINE_HEIGHT * 2 - 3, SHADOW_BG);
        context.drawTextWithShadow(client.textRenderer, breakdown, MARGIN_X, MARGIN_Y + LINE_HEIGHT, 0xFFAAAAAA);

        renderFlaggedPlayers(context, client);
    }

    /**
     * Lists any nearby player currently swinging at/above the CPS threshold,
     * based on the arm-swing packets seen for them. Only shows entries while
     * they're actually at or over the threshold; the line disappears the
     * moment their rolling CPS drops back down.
     */
    private void renderFlaggedPlayers(DrawContext context, MinecraftClient client) {
        if (client.world == null) {
            return;
        }

        List<String> flagged = new ArrayList<>();
        for (AbstractClientPlayerEntity player : client.world.getPlayers()) {
            if (player == client.player) {
                continue;
            }
            UUID id = player.getUuid();
            int cps = PlayerCpsTracker.INSTANCE.getCps(id);
            if (cps >= CpsTracker.THRESHOLD) {
                flagged.add(player.getGameProfile().getName() + ": " + cps + " CPS");
            }
        }

        if (flagged.isEmpty()) {
            return;
        }

        int y = MARGIN_Y + LINE_HEIGHT * 2 + 4;
        int titleWidth = client.textRenderer.getWidth("\u26A0 Fast clickers nearby:");
        context.fill(MARGIN_X - 3, y - 2, MARGIN_X + titleWidth + 3, y + LINE_HEIGHT, SHADOW_BG);
        context.drawTextWithShadow(client.textRenderer, "\u26A0 Fast clickers nearby:", MARGIN_X, y, COLOR_FLAGGED);
        y += LINE_HEIGHT;

        for (String line : flagged) {
            int width = client.textRenderer.getWidth(line);
            context.fill(MARGIN_X - 3, y - 2, MARGIN_X + width + 3, y + LINE_HEIGHT, SHADOW_BG);
            context.drawTextWithShadow(client.textRenderer, line, MARGIN_X, y, COLOR_FLAGGED);
            y += LINE_HEIGHT;
        }
    }
}
