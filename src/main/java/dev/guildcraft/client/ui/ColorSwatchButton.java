package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class ColorSwatchButton extends IsoStyleButton {
    private final int color;
    private boolean selected;

    public ColorSwatchButton(int x, int y, int size, int color, OnPress onPress) {
        super(x, y, size, size, Component.empty(), onPress);
        this.color = color;
    }

    public int color() {
        return color;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void paint(GuiGraphics graphics, float hover, float press) {
        // As IsoMap's colour swatches: the colour itself, a white frame for the chosen one.
        graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), dim(0xFF000000 | color));
        int border = selected ? 0xFFFFFFFF : border(hover);
        graphics.renderOutline(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, dim(border));
        if (press > 0.01F) {
            graphics.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), GuildTheme.withAlpha(GuildTheme.FLASH, press));
        }
    }
}
