package dev.guildcraft.api;

import java.util.OptionalInt;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.PlainTextContents;

/**
 * For other client mods, such as the IsoMap minimap: the guild colour of a player, without touching GuildCraft's
 * internals. Call it only on the client thread. Other mods find it by name, so GuildCraft stays optional for them;
 * keep the class name and the method signature stable.
 */
public final class GuildCraftClientApi {
    /** The tag the server puts in front of a guild member's tab name: "[TAG] ". */
    private static final Pattern TAG = Pattern.compile("\\[[^\\]]{1,16}\\] ");

    private GuildCraftClientApi() {
    }

    /**
     * The colour of the player's guild as 0xRRGGBB, or empty when the player is in no guild or not known here.
     * Works for every player in the tab list: the server colours each member's tab name with the guild colour.
     */
    public static OptionalInt guildColor(UUID player) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return OptionalInt.empty();
        }
        PlayerInfo info = connection.getPlayerInfo(player);
        Component name = info == null ? null : info.getTabListDisplayName();
        if (name == null || !(name.getContents() instanceof PlainTextContents text) || !TAG.matcher(text.text()).matches()) {
            return OptionalInt.empty();
        }
        TextColor colour = name.getStyle().getColor();
        return colour == null ? OptionalInt.empty() : OptionalInt.of(colour.getValue() & 0xFFFFFF);
    }
}
