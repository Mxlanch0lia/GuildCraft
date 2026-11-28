package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class GlyphButton extends IsoStyleButton {
    private final String glyph;
    private final int accent;
    private final boolean danger;
    private final Component tooltip;

    public GlyphButton(int x, int y, int width, int height, String glyph, OnPress onPress,
                       int accent, Component tooltip) {
        this(x, y, width, height, glyph, onPress, accent, tooltip, false);
    }

    public GlyphButton(int x, int y, int width, int height, String glyph, OnPress onPress,
                       int accent, Component tooltip, boolean danger) {
        super(x, y, width, height, Component.literal(glyph), onPress);
        this.glyph = glyph;
        this.accent = accent;
        this.tooltip = tooltip;
        this.danger = danger;
    }

    public Component tooltip() {
        return tooltip;
    }

    @Override
    protected void paint(GuiGraphics graphics, float hover, float press) {
        Font font = Minecraft.getInstance().font;
        int border = danger ? GuildTheme.mix(GuildTheme.withAlpha(GuildTheme.DANGER, 0.6F), GuildTheme.DANGER, hover)
                : border(hover);
        paintBox(graphics, hover, press, border);
        int color = danger ? GuildTheme.DANGER : GuildTheme.TEXT;
        graphics.drawString(font, glyph, getX() + (getWidth() - font.width(glyph)) / 2,
                getY() + (getHeight() - 8) / 2, dim(color), false);
    }
}
