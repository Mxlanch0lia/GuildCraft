package dev.guildcraft.client.ui;

import dev.guildcraft.guild.GuildAvatars;
import dev.guildcraft.guild.GuildColors;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;

/**
 * The visual language of the IsoMap minimap, so both mods look like one: a few colours, flat hard-edged rectangles,
 * thin translucent borders. No gradients, shadows or textures. The guild colour takes the place IsoMap gives its blue
 * accent: active tabs, primary actions, small highlights.
 */
public final class GuildTheme {
    public static final int WIDTH = 420;
    public static final int HEIGHT = 232;

    // The IsoMap palette.
    public static final int PANEL = 0xD0101215;
    public static final int SURFACE = 0x16FFFFFF;
    public static final int SURFACE_HOVER = 0x30FFFFFF;
    public static final int BORDER = 0x55FFFFFF;
    public static final int BORDER_HOVER = 0xA0FFFFFF;
    public static final int TEXT = 0xFFE9EBEE;
    public static final int MUTED = 0xFFA3A8B0;
    public static final int DIM = 0xFF6E747D;
    public static final int ACCENT = 0xFF6FB1FF;
    public static final int SUCCESS = 0xFF6FD39A;
    public static final int DANGER = 0xFFE5655C;
    public static final int GOLD = 0xFFFF8A73;
    public static final int FLASH = 0x60FFFFFF;
    public static final int BACKDROP = 0x70000000;
    public static final float DISABLED_ALPHA = 0.42F;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private GuildTheme() {
    }

    /** Multiplies the colour's alpha channel by {@code factor}. */
    public static int withAlpha(int argb, float factor) {
        int alpha = (int) (((argb >>> 24) & 0xFF) * Math.max(0.0F, Math.min(1.0F, factor)));
        return (alpha << 24) | (argb & 0xFFFFFF);
    }

    public static int mix(int from, int to, float t) {
        float k = Math.max(0.0F, Math.min(1.0F, t));
        int a = Math.round((from >>> 24) + ((to >>> 24) - (from >>> 24)) * k);
        int r = Math.round(((from >> 16) & 0xFF) + (((to >> 16) & 0xFF) - ((from >> 16) & 0xFF)) * k);
        int g = Math.round(((from >> 8) & 0xFF) + (((to >> 8) & 0xFF) - ((from >> 8) & 0xFF)) * k);
        int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /**
     * The guild colour made readable on the dark panel: very dark guild colours are lifted, so text and underlines in
     * that colour never disappear.
     */
    public static int accentText(int accent) {
        int rgb = accent & 0xFFFFFF;
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float luminance = (0.2126F * r + 0.7152F * g + 0.0722F * b) / 255.0F;
        return luminance < 0.35F ? mix(0xFF000000 | rgb, 0xFFFFFFFF, 0.45F) : 0xFF000000 | rgb;
    }

    /** The dim layer behind every screen, fading in with the panel. */
    public static void backdrop(GuiGraphics graphics, int width, int height, int accent) {
        backdrop(graphics, width, height, accent, 1.0F);
    }

    public static void backdrop(GuiGraphics graphics, int width, int height, int accent, float fade) {
        graphics.fill(0, 0, width, height, withAlpha(BACKDROP, fade));
    }

    /** A flat rectangle with a thin border: the base of every box, as in IsoMap. */
    public static void frame(GuiGraphics graphics, int x, int y, int width, int height, int fill, int border) {
        graphics.fill(x, y, x + width, y + height, fill);
        graphics.renderOutline(x, y, width, height, border);
    }

    /** The main window. A thin line under the header separates title and content. */
    public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int accent) {
        frame(graphics, x, y, width, height, PANEL, BORDER);
        graphics.fill(x + 1, y + 34, x + width - 1, y + 35, SURFACE_HOVER);
    }

    /** The window title: one line, centred in the header. */
    public static void title(GuiGraphics graphics, Font font, Component text, int panelX, int panelY, int width, int color) {
        graphics.drawString(font, text, panelX + (width - font.width(text)) / 2, panelY + 13, color, false);
    }

    /** An inner box: sidebar, cards, the list area. */
    public static void card(GuiGraphics graphics, int x, int y, int width, int height) {
        frame(graphics, x, y, width, height, SURFACE, withAlpha(BORDER, 0.6F));
    }

    /** A list row; brighter while the mouse is over it. */
    public static void row(GuiGraphics graphics, int x, int y, int width, int height, boolean hovered) {
        frame(graphics, x, y, width, height, hovered ? SURFACE_HOVER : SURFACE,
                hovered ? BORDER : withAlpha(BORDER, 0.5F));
    }

    public static void divider(GuiGraphics graphics, int x, int y, int width) {
        graphics.fill(x, y, x + width, y + 1, SURFACE_HOVER);
    }

    /** A section heading as in IsoMap's settings: accent text with a faint line under it. */
    public static void sectionTitle(GuiGraphics graphics, Font font, Component text, int x, int y, int accent) {
        graphics.drawString(font, text, x, y, accentText(accent), false);
        graphics.fill(x, y + 10, x + Math.max(40, font.width(text)), y + 11, SURFACE_HOVER);
    }

    public static void emblem(GuiGraphics graphics, String avatar, int x, int y, int size, int accent, boolean framed) {
        if (framed) {
            graphics.renderOutline(x - 2, y - 2, size + 4, size + 4, accentText(accent));
        }
        frame(graphics, x, y, size, size, SURFACE, BORDER);
        graphics.blit(GuildAvatars.texture(avatar), x, y, size, size,
                0.0F, 0.0F, 16, 16, 16, 16);
    }

    public static void head(GuiGraphics graphics, UUID uuid, int x, int y, int size) {
        ResourceLocation skin = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            Player player = minecraft.level.getPlayerByUUID(uuid);
            if (player instanceof AbstractClientPlayer clientPlayer) {
                skin = clientPlayer.getSkin().texture();
            }
        }
        if (skin == null) {
            skin = DefaultPlayerSkin.get(uuid).texture();
        }
        graphics.renderOutline(x - 1, y - 1, size + 2, size + 2, BORDER);
        PlayerFaceRenderer.draw(graphics, skin, x, y, size);
    }

    /** A thin progress bar in the accent colour, like IsoMap's sliders. */
    public static void xpBar(GuiGraphics graphics, int x, int y, int width, int height,
                            float progress, int accent) {
        graphics.fill(x, y, x + width, y + height, SURFACE);
        int filled = Math.round(width * Math.max(0.0F, Math.min(1.0F, progress)));
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + height, accentText(accent));
        }
    }

    public static void pill(GuiGraphics graphics, Font font, Component text, int x, int y, int accent) {
        int width = font.width(text) + 10;
        frame(graphics, x, y, width, 11, SURFACE, accentText(accent));
        graphics.drawString(font, text, x + 5, y + 2, TEXT, false);
    }

    public static void statBox(GuiGraphics graphics, Font font, int x, int y, int width,
                               Component label, Component value, int accent) {
        card(graphics, x, y, width, 24);
        graphics.drawString(font, label, x + 6, y + 3, MUTED, false);
        graphics.drawString(font, value, x + 6, y + 13, TEXT, false);
    }

    /** A short message box, as IsoMap shows hints: dark plate, thin border, coloured text. */
    public static void toast(GuiGraphics graphics, int x, int y, int width, int height, boolean success) {
        frame(graphics, x, y, width, height, PANEL, success ? BORDER : DANGER);
    }

    public static int drawWrapped(GuiGraphics graphics, Font font, Component text, int x, int y,
                                  int maxWidth, int maxLines, int color) {
        List<FormattedCharSequence> lines = font.split(text, maxWidth);
        int count = Math.min(maxLines, lines.size());
        for (int i = 0; i < count; i++) {
            graphics.drawString(font, lines.get(i), x, y + i * 10, color, false);
        }
        return count;
    }

    public static String compact(long value) {
        if (value >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0D);
        }
        if (value >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fk", value / 1_000.0D);
        }
        return Long.toString(value);
    }

    public static String date(long epochMillis) {
        if (epochMillis <= 0L) {
            return "-";
        }
        return DATE.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()));
    }

    public static int textColorOn(int background) {
        return GuildColors.contrastText(background);
    }

    public static int brighten(int color, float factor) {
        return GuildColors.brighten(color, factor);
    }
}
