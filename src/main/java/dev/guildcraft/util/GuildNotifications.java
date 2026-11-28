package dev.guildcraft.util;

import dev.guildcraft.guild.Guild;
import dev.guildcraft.guild.GuildInvite;
import dev.guildcraft.guild.GuildManager;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;

public final class GuildNotifications {
    private GuildNotifications() {
    }

    public static void invite(ServerPlayer target, Guild guild) {
        Style acceptStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(0x58D68D))
                .withBold(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild accept " + guild.tag()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("guildcraft.chat.accept_hover")));
        Style declineStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(0xE05B5B))
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild decline " + guild.tag()))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                        Component.translatable("guildcraft.chat.decline_hover")));
        Style tagStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()))
                .withBold(true);

        MutableComponent message = Component.translatable(
                        "guildcraft.msg.invite_received",
                        Component.literal("[" + guild.tag() + "]").withStyle(tagStyle),
                        guild.name(),
                        guild.memberCount(),
                        guild.maxMembers())
                .append(Component.literal("  "))
                .append(Component.translatable("guildcraft.chat.accept").withStyle(acceptStyle))
                .append(Component.literal("  "))
                .append(Component.translatable("guildcraft.chat.decline").withStyle(declineStyle));
        target.sendSystemMessage(message);
    }

    public static void welcome(ServerPlayer player, Guild guild) {
        Style tagStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()))
                .withBold(true);
        player.sendSystemMessage(Component.translatable(
                "guildcraft.msg.welcome",
                Component.literal("[" + guild.tag() + "]").withStyle(tagStyle),
                guild.name()));
        if (!guild.motd().isBlank()) {
            player.sendSystemMessage(Component.translatable("guildcraft.msg.motd", guild.motd())
                    .withStyle(ChatFormatting.GRAY));
        }
        player.sendSystemMessage(menuHint());
    }

    public static void pendingInvites(ServerPlayer player) {
        GuildManager manager = GuildManager.get(player.getServer());
        if (manager.byPlayer(player.getUUID()).isPresent()) {
            return;
        }
        long now = System.currentTimeMillis();
        int sent = 0;
        for (Guild guild : manager.all()) {
            GuildInvite invite = guild.invites().get(player.getUUID());
            if (invite != null && !invite.isExpired(now)) {
                invite(player, guild);
                sent++;
                if (sent >= 5) {
                    break;
                }
            }
        }
    }

    public static MutableComponent menuHint() {
        return Component.translatable("guildcraft.msg.open_menu_hint")
                .withStyle(style -> style
                        .withColor(TextColor.fromRgb(0x8FA7C8))
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild menu"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                Component.translatable("guildcraft.msg.open_menu_hover"))));
    }

    public static Component formatGuildChat(ServerPlayer sender, Guild guild, Component message) {
        Style tagStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()))
                .withBold(true);
        Style nameStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(0xE8EDF5));
        return Component.literal("[" + guild.tag() + "] ")
                .withStyle(tagStyle)
                .append(Component.literal(sender.getGameProfile().getName()).withStyle(nameStyle))
                .append(Component.literal(" > ").withStyle(ChatFormatting.DARK_GRAY))
                .append(message.copy().withStyle(ChatFormatting.WHITE));
    }

    public static Component formatGlobalChat(ServerPlayer sender, Guild guild, Component message) {
        Style tagStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()))
                .withBold(true);
        Style nameStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()));
        return Component.literal("[" + guild.tag() + "] ")
                .withStyle(tagStyle)
                .append(Component.literal(sender.getGameProfile().getName()).withStyle(nameStyle))
                .append(Component.literal(" > ").withStyle(ChatFormatting.DARK_GRAY))
                .append(message.copy().withStyle(ChatFormatting.WHITE));
    }

    public static Optional<Guild> guildOf(ServerPlayer player) {
        return GuildManager.get(player.getServer()).byPlayer(player.getUUID());
    }
}
