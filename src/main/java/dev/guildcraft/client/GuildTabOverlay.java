package dev.guildcraft.client;

import dev.guildcraft.GuildCraft;
import dev.guildcraft.client.ui.GuildTheme;
import dev.guildcraft.network.GuildSyncPayload.GuildSummary;
import dev.guildcraft.network.GuildSyncPayload.GuildView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Replaces the vanilla player list. Two layouts, chosen in the client config: players grouped under their guild
 * ("Name [TAG]" and its members below), or one plain alphabetical list like vanilla's.
 * The guild of every player comes from the tab name the server sends: "[TAG] " in the guild colour.
 */
@EventBusSubscriber(modid = GuildCraft.MODID, value = Dist.CLIENT)
public final class GuildTabOverlay {
    private static final Pattern TAG = Pattern.compile("\\[([^\\]]{1,16})\\] ");
    private static final int ROW_HEIGHT = 10;
    private static final int HEADER_HEIGHT = 13;
    private static final int GROUP_GAP = 4;
    private static final int MAX_COLUMN_HEIGHT = 210;
    private static final int COLUMN_WIDTH = 190;
    private static final int PADDING = 8;
    private static final int TITLE_HEIGHT = 20;
    private static final int FOOTER_HEIGHT = 14;

    private GuildTabOverlay() {
    }

    /** One row of the list: a guild heading or a player. */
    private record Line(@Nullable PlayerInfo player, @Nullable String heading, int color, boolean leader, boolean gapBefore) {
        int height() {
            return (gapBefore ? GROUP_GAP : 0) + (heading != null ? HEADER_HEIGHT : ROW_HEIGHT);
        }
    }

    /** What the tab name says about a player's guild. */
    private record Membership(String tag, int color, boolean leader) {
    }

    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (!event.getName().equals(VanillaGuiLayers.TAB_LIST)) {
            return;
        }
        event.setCanceled(true);

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui
                || minecraft.screen != null
                || minecraft.player == null
                || minecraft.getConnection() == null
                || !minecraft.options.keyPlayerList.isDown()) {
            return;
        }

        try {
            render(event.getGuiGraphics(), minecraft);
        } catch (Exception exception) {
            GuildCraft.LOGGER.error("Failed to render GuildCraft tab list", exception);
        }
    }

    @Nullable
    private static Membership membership(PlayerInfo info) {
        Component name = info.getTabListDisplayName();
        if (name == null || !(name.getContents() instanceof PlainTextContents text)) {
            return null;
        }
        Matcher matcher = TAG.matcher(text.text());
        if (!matcher.matches()) {
            return null;
        }
        TextColor color = name.getStyle().getColor();
        boolean leader = name.getSiblings().stream()
                .anyMatch(part -> part.getContents() instanceof PlainTextContents p && p.text().equals("* "));
        return new Membership(matcher.group(1), color == null ? GuildTheme.ACCENT : 0xFF000000 | color.getValue(), leader);
    }

    private static List<Line> groupedLines(List<PlayerInfo> players, UUID self) {
        Map<String, String> guildNames = new HashMap<>();
        for (GuildSummary summary : GuildClientData.publicGuilds()) {
            guildNames.put(summary.tag(), summary.name());
        }
        GuildView own = GuildClientData.guild();
        if (own != null) {
            guildNames.put(own.tag(), own.name());
        }

        Map<String, List<PlayerInfo>> groups = new HashMap<>();
        Map<String, Membership> firstSeen = new HashMap<>();
        Map<UUID, Membership> byPlayer = new HashMap<>();
        List<PlayerInfo> loners = new ArrayList<>();
        String selfTag = null;
        for (PlayerInfo info : players) {
            Membership membership = membership(info);
            if (membership == null) {
                loners.add(info);
                continue;
            }
            byPlayer.put(info.getProfile().getId(), membership);
            groups.computeIfAbsent(membership.tag(), key -> new ArrayList<>()).add(info);
            firstSeen.putIfAbsent(membership.tag(), membership);
            if (info.getProfile().getId().equals(self)) {
                selfTag = membership.tag();
            }
        }

        // Your own guild first, then the others by name.
        String ownTag = selfTag;
        List<String> order = new ArrayList<>(groups.keySet());
        order.sort(Comparator.comparing((String tag) -> !tag.equals(ownTag))
                .thenComparing(tag -> guildNames.getOrDefault(tag, tag), String.CASE_INSENSITIVE_ORDER));

        List<Line> lines = new ArrayList<>();
        for (String tag : order) {
            Membership guild = firstSeen.get(tag);
            String name = guildNames.get(tag);
            String heading = name == null ? "[" + tag + "]" : name + " [" + tag + "]";
            lines.add(new Line(null, heading, guild.color(), false, !lines.isEmpty()));
            List<PlayerInfo> members = groups.get(tag);
            members.sort(Comparator.comparing((PlayerInfo info) -> !byPlayer.get(info.getProfile().getId()).leader())
                    .thenComparing(info -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
            for (PlayerInfo info : members) {
                lines.add(new Line(info, null, GuildTheme.TEXT, byPlayer.get(info.getProfile().getId()).leader(), false));
            }
        }
        if (!loners.isEmpty()) {
            if (!lines.isEmpty()) {
                lines.add(new Line(null, Component.translatable("guildcraft.tab.no_guild").getString(),
                        GuildTheme.MUTED, false, true));
            }
            loners.sort(Comparator.comparing(info -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
            for (PlayerInfo info : loners) {
                lines.add(new Line(info, null, GuildTheme.TEXT, false, false));
            }
        }
        return lines;
    }

    private static List<Line> alphabeticalLines(List<PlayerInfo> players) {
        List<PlayerInfo> sorted = new ArrayList<>(players);
        sorted.sort(Comparator.comparing(info -> info.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        List<Line> lines = new ArrayList<>();
        for (PlayerInfo info : sorted) {
            lines.add(new Line(info, null, GuildTheme.TEXT, false, false));
        }
        return lines;
    }

    private static void render(GuiGraphics graphics, Minecraft minecraft) {
        List<PlayerInfo> players = new ArrayList<>(minecraft.getConnection().getListedOnlinePlayers());
        if (players.isEmpty()) {
            return;
        }
        UUID self = minecraft.player.getUUID();
        List<Line> lines = ClientConfig.GROUP_TAB_BY_GUILD.get() ? groupedLines(players, self) : alphabeticalLines(players);

        // Fill columns top to bottom; a column never starts with a gap or ends on a lone heading.
        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int maxColumns = Math.max(1, Math.min(3, (screenWidth - 2 * PADDING - 8) / (COLUMN_WIDTH + PADDING)));
        Map<Integer, List<Line>> columns = new LinkedHashMap<>();
        int column = 0;
        int used = 0;
        int shown = 0;
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            int height = used == 0 ? line.height() - (line.gapBefore() ? GROUP_GAP : 0) : line.height();
            boolean lonelyHeading = line.heading() != null && used + height + ROW_HEIGHT > MAX_COLUMN_HEIGHT;
            if (used > 0 && (used + height > MAX_COLUMN_HEIGHT || lonelyHeading)) {
                if (column + 1 >= maxColumns) {
                    break;
                }
                column++;
                used = 0;
                height = line.height() - (line.gapBefore() ? GROUP_GAP : 0);
            }
            columns.computeIfAbsent(column, key -> new ArrayList<>()).add(line);
            used += height;
            if (line.player() != null) {
                shown++;
            }
        }
        int tallest = 0;
        for (List<Line> list : columns.values()) {
            int height = 0;
            for (int i = 0; i < list.size(); i++) {
                height += i == 0 ? list.get(i).height() - (list.get(i).gapBefore() ? GROUP_GAP : 0) : list.get(i).height();
            }
            tallest = Math.max(tallest, height);
        }

        Font font = minecraft.font;
        int columnCount = columns.size();
        int panelWidth = columnCount * COLUMN_WIDTH + (columnCount - 1) * PADDING + 2 * PADDING;
        int panelHeight = TITLE_HEIGHT + 4 + tallest + 4 + FOOTER_HEIGHT;
        int x = (screenWidth - panelWidth) / 2;
        int y = 6;
        GuildTheme.frame(graphics, x, y, panelWidth, panelHeight, GuildTheme.PANEL, GuildTheme.BORDER);
        graphics.fill(x + 1, y + TITLE_HEIGHT, x + panelWidth - 1, y + TITLE_HEIGHT + 1, GuildTheme.SURFACE_HOVER);
        Component title = Component.translatable("guildcraft.tab.subtitle", players.size());
        graphics.drawString(font, title, x + (panelWidth - font.width(title)) / 2, y + 6, GuildTheme.TEXT, false);

        int top = y + TITLE_HEIGHT + 4;
        for (Map.Entry<Integer, List<Line>> entry : columns.entrySet()) {
            int left = x + PADDING + entry.getKey() * (COLUMN_WIDTH + PADDING);
            int rowY = top;
            List<Line> list = entry.getValue();
            for (int i = 0; i < list.size(); i++) {
                Line line = list.get(i);
                if (i > 0 && line.gapBefore()) {
                    rowY += GROUP_GAP;
                }
                if (line.heading() != null) {
                    String heading = font.plainSubstrByWidth(line.heading(), COLUMN_WIDTH);
                    graphics.drawString(font, heading, left, rowY + 1, GuildTheme.accentText(line.color()), false);
                    graphics.fill(left, rowY + 10, left + COLUMN_WIDTH, rowY + 11, GuildTheme.SURFACE_HOVER);
                    rowY += HEADER_HEIGHT;
                } else {
                    drawPlayer(graphics, minecraft, line, left, rowY, self);
                    rowY += ROW_HEIGHT;
                }
            }
        }

        int footerY = y + panelHeight - 11;
        Component hint = Component.translatable(GuildClientData.inGuild() ? "guildcraft.tab.hint" : "guildcraft.tab.hint_create");
        graphics.drawString(font, hint, x + PADDING, footerY, GuildTheme.DIM, false);
        int hidden = players.size() - shown;
        if (hidden > 0) {
            Component more = Component.translatable("guildcraft.tab.more", hidden);
            graphics.drawString(font, more, x + panelWidth - PADDING - font.width(more), footerY, GuildTheme.MUTED, false);
        }
    }

    private static void drawPlayer(GuiGraphics graphics, Minecraft minecraft, Line line, int left, int rowY, UUID self) {
        PlayerInfo info = line.player();
        UUID uuid = info.getProfile().getId();
        boolean spectator = info.getGameMode() == GameType.SPECTATOR;
        if (uuid.equals(self)) {
            graphics.fill(left - 4, rowY - 1, left - 2, rowY + 9, GuildTheme.ACCENT);
        }
        GuildTheme.head(graphics, uuid, left, rowY, 8);
        int nameX = left + 12;
        if (line.leader()) {
            graphics.drawString(minecraft.font, "*", nameX, rowY, GuildTheme.GOLD, false);
            nameX += 6;
        }
        String name = minecraft.font.plainSubstrByWidth(info.getProfile().getName(), COLUMN_WIDTH - 70);
        graphics.drawString(minecraft.font, name, nameX, rowY, spectator ? GuildTheme.DIM : line.color(), false);
        drawPing(graphics, minecraft, left + COLUMN_WIDTH - 40, rowY + 1, info.getLatency());
    }

    private static void drawPing(GuiGraphics graphics, Minecraft minecraft, int x, int y, int latency) {
        int level;
        int color;
        if (latency < 0) {
            level = 0;
            color = GuildTheme.DIM;
        } else if (latency <= 50) {
            level = 5;
            color = GuildTheme.SUCCESS;
        } else if (latency <= 100) {
            level = 4;
            color = GuildTheme.SUCCESS;
        } else if (latency <= 150) {
            level = 3;
            color = GuildTheme.GOLD;
        } else if (latency <= 250) {
            level = 2;
            color = GuildTheme.GOLD;
        } else {
            level = 1;
            color = GuildTheme.DANGER;
        }

        for (int i = 0; i < 5; i++) {
            int barHeight = 2 + i;
            int barX = x + i * 2;
            int barTop = y + 7 - barHeight;
            graphics.fill(barX, barTop, barX + 1, y + 7, GuildTheme.SURFACE_HOVER);
            if (i < level) {
                graphics.fill(barX, barTop, barX + 1, y + 7, color);
            }
        }

        String text = latency < 0 ? "?" : Math.min(latency, 999) + "ms";
        graphics.drawString(minecraft.font, text, x + 12, y, GuildTheme.DIM, false);
    }
}
