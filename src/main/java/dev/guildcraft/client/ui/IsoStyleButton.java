package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildSounds;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * The control behaviour of the IsoMap minimap: a slight grow on hover, a short flash on press, dimming when inactive,
 * and a soft hover sound. Subclasses only paint.
 */
public abstract class IsoStyleButton extends Button {
    private static final float HOVER_GROW = 0.04F;
    private static final float HOVER_RATE = 22.0F;
    private static final float PRESS_RATE = 7.0F;

    private float hoverAmount;
    private float pressAmount;
    private boolean wasHovered;
    private long lastFrame;

    protected IsoStyleButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    public void onPress() {
        pressAmount = 1.0F;
        GuildSounds.click();
        super.onPress();
    }

    /** Only GuildCraft's own click plays; the vanilla button click would sound on top of it. */
    @Override
    public void playDownSound(net.minecraft.client.sounds.SoundManager soundManager) {
    }

    @Override
    protected final void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = isHovered() && active;
        if (hovered && !wasHovered) {
            GuildSounds.hover();
        }
        wasHovered = hovered;

        long now = System.nanoTime();
        float dt = lastFrame == 0L ? 0.0F : Math.min(0.1F, (now - lastFrame) / 1.0e9F);
        lastFrame = now;
        hoverAmount += ((hovered || (isFocused() && active) ? 1.0F : 0.0F) - hoverAmount)
                * (1.0F - (float) Math.exp(-dt * HOVER_RATE));
        pressAmount *= (float) Math.exp(-dt * PRESS_RATE);

        var pose = graphics.pose();
        pose.pushPose();
        float scale = 1.0F + HOVER_GROW * hoverAmount;
        float cx = getX() + width / 2.0F;
        float cy = getY() + height / 2.0F;
        pose.translate(cx, cy, 0.0F);
        pose.scale(scale, scale, 1.0F);
        pose.translate(-cx, -cy, 0.0F);
        paint(graphics, hoverAmount, pressAmount);
        pose.popPose();
    }

    protected abstract void paint(GuiGraphics graphics, float hover, float press);

    /** Fades a colour for the inactive state. */
    protected int dim(int color) {
        return active ? color : GuildTheme.withAlpha(color, GuildTheme.DISABLED_ALPHA);
    }

    /** Background and border every control shares, with hover brightening and the press flash. */
    protected void paintBox(GuiGraphics graphics, float hover, float press, int border) {
        int fill = dim(GuildTheme.mix(GuildTheme.SURFACE, GuildTheme.SURFACE_HOVER, hover));
        GuildTheme.frame(graphics, getX(), getY(), width, height, fill, dim(border));
        if (press > 0.01F) {
            graphics.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1,
                    GuildTheme.withAlpha(GuildTheme.FLASH, press));
        }
    }

    protected int border(float hover) {
        return GuildTheme.mix(GuildTheme.BORDER, GuildTheme.BORDER_HOVER, hover);
    }
}
