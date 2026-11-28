package dev.guildcraft.guild;

import java.util.List;

public final class GuildColors {
    public static final List<Integer> PALETTE = List.of(
            0xFFE74C3C,
            0xFFE67E22,
            0xFFF1C40F,
            0xFF2ECC71,
            0xFF1ABC9C,
            0xFF3498DB,
            0xFF5B8DEF,
            0xFF9B59B6,
            0xFFE84393,
            0xFFFF8FB1,
            0xFF95A5A6,
            0xFFECF0F1,
            0xFF8E44AD,
            0xFF16A085,
            0xFFC0392B,
            0xFF34495E
    );

    public static final int DEFAULT_COLOR = 0xFF2ECC71;

    private GuildColors() {
    }

    public static int normalize(int color) {
        return 0xFF000000 | (color & 0xFFFFFF);
    }

    public static boolean isAllowed(int color) {
        int rgb = color & 0xFFFFFF;
        return luminance(rgb) >= 45;
    }

    public static double luminance(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
    }

    public static int contrastText(int rgb) {
        return luminance(normalize(rgb) & 0xFFFFFF) > 150 ? 0xFF10141C : 0xFFFFFFFF;
    }

    public static int brighten(int rgb, float factor) {
        int red = Math.min(255, (int) (((rgb >> 16) & 0xFF) * factor));
        int green = Math.min(255, (int) (((rgb >> 8) & 0xFF) * factor));
        int blue = Math.min(255, (int) ((rgb & 0xFF) * factor));
        return 0xFF000000 | (red << 16) | (green << 8) | blue;
    }

    public static int darken(int rgb, float factor) {
        return brighten(rgb, factor);
    }

    public static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0xFFFFFF);
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }
}
