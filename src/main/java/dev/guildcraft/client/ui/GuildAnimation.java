package dev.guildcraft.client.ui;

import net.minecraft.client.gui.GuiGraphics;

/** The screen opening of the IsoMap minimap: a quick fade with a short slide up. */
public final class GuildAnimation {
    public static final long OPEN_DURATION_MS = 120L;
    private static final float SLIDE_PIXELS = 5.0F;

    private GuildAnimation() {
    }

    public static float progress(long openedAt) {
        if (openedAt <= 0L) {
            return 1.0F;
        }
        float t = Math.min(1.0F, (System.currentTimeMillis() - openedAt) / (float) OPEN_DURATION_MS);
        return 1.0F - (1.0F - t) * (1.0F - t);
    }

    public static void push(GuiGraphics graphics, float progress, int centerX, int centerY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, (1.0F - progress) * SLIDE_PIXELS, 0.0F);
    }

    public static void pop(GuiGraphics graphics) {
        graphics.pose().popPose();
    }
}
