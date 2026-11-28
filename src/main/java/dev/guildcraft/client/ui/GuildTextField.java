package dev.guildcraft.client.ui;

import dev.guildcraft.client.GuildSounds;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/**
 * Text input in the look of the IsoMap minimap: vanilla editing inside a flat frame. The inner edit box is unbordered,
 * which draws its text right at the widget's corner, so it sits inset and this class paints and takes clicks on the
 * larger outer box.
 */
public class GuildTextField extends EditBox {
    private static final int PADDING_X = 4;

    private final int paddingY;
    private final int outerHeight;
    private boolean wasHovered;
    private int accent = GuildTheme.ACCENT;

    public GuildTextField(Font font, int x, int y, int width, int height, Component narration) {
        super(font, x + PADDING_X, y + (height - 8) / 2, width - PADDING_X * 2, 9, narration);
        this.paddingY = (height - 8) / 2;
        this.outerHeight = height;
        setBordered(false);
        setTextShadow(false);
        setTextColor(GuildTheme.TEXT);
    }

    /** The colour of the focus frame; the guild colour where there is one. */
    public GuildTextField accent(int accent) {
        this.accent = accent;
        return this;
    }

    @Override
    public void setHint(Component hint) {
        super.setHint(hint.copy().withColor(GuildTheme.MUTED & 0xFFFFFF));
    }

    private boolean overOuter(double mouseX, double mouseY) {
        return visible && mouseX >= getX() - PADDING_X && mouseX < getX() + width + PADDING_X
                && mouseY >= getY() - paddingY && mouseY < getY() - paddingY + outerHeight;
    }

    @Override
    protected boolean clicked(double mouseX, double mouseY) {
        return active && overOuter(mouseX, mouseY);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return overOuter(mouseX, mouseY);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        boolean hovered = overOuter(mouseX, mouseY);
        if (hovered && !wasHovered) {
            GuildSounds.hover();
        }
        wasHovered = hovered;
        int border = isFocused() ? GuildTheme.accentText(accent) : hovered ? GuildTheme.BORDER_HOVER : GuildTheme.BORDER;
        GuildTheme.frame(graphics, getX() - PADDING_X, getY() - paddingY, width + PADDING_X * 2, outerHeight,
                hovered ? GuildTheme.SURFACE_HOVER : GuildTheme.SURFACE, border);
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
    }
}
