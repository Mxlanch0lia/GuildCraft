package dev.guildcraft.client.ui;

import dev.guildcraft.guild.GuildColors;
import dev.guildcraft.client.GuildSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class GuildButton extends IsoStyleButton {
    private int accent;
    private boolean primary;
    private final boolean danger;

    public GuildButton(int x, int y, int width, int height, Component message,
                       OnPress onPress, int accent, boolean primary) {
        this(x, y, width, height, message, onPress, accent, primary, false);
    }

    public GuildButton(int x, int y, int width, int height, Component message,
                       OnPress onPress, int accent, boolean primary, boolean danger) {
        super(x, y, width, height, message, onPress);
        this.accent = accent;
        this.primary = primary;
        this.danger = danger;
    }

    public void setAccent(int accent) {
        this.accent = accent;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    @Override
    protected void paint(GuiGraphics graphics, float hover, float press) {
        Font font = Minecraft.getInstance().font;
        int accentText = GuildTheme.accentText(accent);
        int border = danger ? GuildTheme.mix(GuildTheme.withAlpha(GuildTheme.DANGER, 0.6F), GuildTheme.DANGER, hover)
                : primary ? GuildTheme.mix(GuildTheme.withAlpha(accentText, 0.7F), accentText, hover) : border(hover);
        paintBox(graphics, hover, press, border);
        if (primary) {
            // IsoMap's mark for the active choice: an accent underline and accent text.
            graphics.fill(getX(), getY() + getHeight() - 2, getX() + getWidth(), getY() + getHeight(), dim(accentText));
        }
        int textColor = danger ? GuildTheme.DANGER : primary ? accentText : GuildTheme.TEXT;
        String text = font.plainSubstrByWidth(getMessage().getString(), getWidth() - 4);
        graphics.drawString(font, text, getX() + (getWidth() - font.width(text)) / 2,
                getY() + (getHeight() - 8) / 2, dim(textColor), false);
    }
}
