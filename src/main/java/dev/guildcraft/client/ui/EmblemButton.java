package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildSounds;
import dev.guildcraft.guild.GuildAvatars;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

public class EmblemButton extends IsoStyleButton {
    private final GuildAvatars.Emblem emblem;
    private boolean selected;

    public EmblemButton(int x, int y, int size, GuildAvatars.Emblem emblem, OnPress onPress) {
        super(x, y, size, size, emblem.displayName(), onPress);
        this.emblem = emblem;
    }

    public String avatarId() {
        return emblem.id();
    }

    public Component tooltip() {
        return emblem.displayName();
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    public boolean selected() {
        return selected;
    }

    @Override
    protected void paint(GuiGraphics graphics, float hover, float press) {
        paintBox(graphics, hover, press, selected ? 0xFFFFFFFF : border(hover));
        if (selected) {
            graphics.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, GuildTheme.SURFACE_HOVER);
        }
        int offset = (getWidth() - 16) / 2;
        graphics.blit(emblem.texture(), getX() + offset, getY() + offset,
                0.0F, 0.0F, 16, 16, 16, 16);
    }
}
