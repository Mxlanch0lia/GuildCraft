package dev.guildcraft.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.guildcraft.GuildCraft;
import dev.guildcraft.guild.ActionResult;
import dev.guildcraft.guild.Guild;
import dev.guildcraft.guild.GuildAvatars;
import dev.guildcraft.guild.GuildColors;
import dev.guildcraft.guild.GuildManager;
import dev.guildcraft.guild.GuildMember;
import dev.guildcraft.guild.GuildRank;
import dev.guildcraft.network.GuildNetwork;
import dev.guildcraft.util.GuildNotifications;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = GuildCraft.MODID)
public final class GuildCommands {
    private static final SimpleCommandExceptionType GUILD_NOT_FOUND =
            new SimpleCommandExceptionType(Component.translatable("guildcraft.error.guild_not_found"));
    private static final SimpleCommandExceptionType NOT_IN_GUILD =
            new SimpleCommandExceptionType(Component.translatable("guildcraft.error.not_in_guild"));
    private static final SimpleCommandExceptionType MEMBER_NOT_FOUND =
            new SimpleCommandExceptionType(Component.translatable("guildcraft.error.target_not_member"));

    private GuildCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(Commands.literal("guild")
                .then(Commands.literal("menu").executes(GuildCommands::menu))
                .then(Commands.literal("create")
                        .then(Commands.argument("name", StringArgumentType.string())
                                .then(Commands.argument("tag", StringArgumentType.word())
                                        .executes(GuildCommands::create))))
                .then(Commands.literal("invite")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(GuildCommands::suggestOnlinePlayers)
                                .executes(GuildCommands::invite)))
                .then(Commands.literal("accept")
                        .then(Commands.argument("guild", StringArgumentType.string())
                                .suggests(GuildCommands::suggestGuilds)
                                .executes(GuildCommands::accept)))
                .then(Commands.literal("decline")
                        .then(Commands.argument("guild", StringArgumentType.string())
                                .suggests(GuildCommands::suggestGuilds)
                                .executes(GuildCommands::decline)))
                .then(Commands.literal("leave").executes(GuildCommands::leave))
                .then(Commands.literal("disband").executes(GuildCommands::disband))
                .then(Commands.literal("kick")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(GuildCommands::suggestMembers)
                                .executes(GuildCommands::kick)))
                .then(Commands.literal("promote")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(GuildCommands::suggestMembers)
                                .executes(GuildCommands::promote)))
                .then(Commands.literal("demote")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(GuildCommands::suggestMembers)
                                .executes(GuildCommands::demote)))
                .then(Commands.literal("transfer")
                        .then(Commands.argument("player", StringArgumentType.word())
                                .suggests(GuildCommands::suggestMembers)
                                .executes(GuildCommands::transfer)))
                .then(Commands.literal("info").executes(GuildCommands::infoSelf)
                        .then(Commands.argument("guild", StringArgumentType.string())
                                .suggests(GuildCommands::suggestGuilds)
                                .executes(GuildCommands::infoOther)))
                .then(Commands.literal("list").executes(GuildCommands::list))
                .then(Commands.literal("top").executes(GuildCommands::top))
                .then(Commands.literal("invites").executes(GuildCommands::invites))
                .then(Commands.literal("who").executes(GuildCommands::who))
                .then(Commands.literal("chat")
                        .then(Commands.argument("message", StringArgumentType.greedyString())
                                .executes(GuildCommands::guildChat)))
                .then(Commands.literal("motd")
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(GuildCommands::motd)))
                .then(Commands.literal("desc")
                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                .executes(GuildCommands::description)))
                .then(Commands.literal("color")
                        .then(Commands.argument("hex", StringArgumentType.string())
                                .suggests(GuildCommands::suggestColors)
                                .executes(GuildCommands::color)))
                .then(Commands.literal("avatar")
                        .then(Commands.argument("avatar", StringArgumentType.word())
                                .suggests(GuildCommands::suggestAvatars)
                                .executes(GuildCommands::avatar)))
                .then(Commands.literal("open")
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(GuildCommands::open)))
                .then(Commands.literal("ff")
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(GuildCommands::friendlyFire)))
                .then(Commands.literal("rename")
                        .then(Commands.argument("name", StringArgumentType.string())
                                .then(Commands.argument("tag", StringArgumentType.word())
                                        .executes(GuildCommands::rename))))
                .then(Commands.literal("help").executes(GuildCommands::help))
                .then(Commands.literal("admin")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("disband")
                                .then(Commands.argument("guild", StringArgumentType.string())
                                        .suggests(GuildCommands::suggestGuilds)
                                        .executes(GuildCommands::adminDisband)))));

        dispatcher.register(Commands.literal("gc")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(GuildCommands::guildChat)));
    }

    private static int menu(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        GuildNetwork.openMenu(player(context));
        return 1;
    }

    private static int create(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        GuildManager manager = GuildManager.get(player.getServer());
        ActionResult result = manager.create(
                player,
                StringArgumentType.getString(context, "name"),
                StringArgumentType.getString(context, "tag"),
                GuildColors.DEFAULT_COLOR,
                GuildAvatars.DEFAULT_ID,
                "");
        return send(context, result);
    }

    private static int invite(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        ActionResult result = GuildManager.get(player.getServer()).invite(
                player, StringArgumentType.getString(context, "player"));
        return send(context, result);
    }

    private static int accept(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = resolveGuild(context, StringArgumentType.getString(context, "guild"));
        return send(context, GuildManager.get(player.getServer()).accept(player, guild.id()));
    }

    private static int decline(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = resolveGuild(context, StringArgumentType.getString(context, "guild"));
        return send(context, GuildManager.get(player.getServer()).decline(player, guild.id()));
    }

    private static int leave(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        return send(context, GuildManager.get(player.getServer()).leave(player));
    }

    private static int disband(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        return send(context, GuildManager.get(player.getServer()).disband(player, false));
    }

    private static int kick(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        GuildMember target = findMember(guild, StringArgumentType.getString(context, "player"));
        return send(context, GuildManager.get(player.getServer()).kick(player, target.uuid()));
    }

    private static int promote(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        GuildMember target = findMember(guild, StringArgumentType.getString(context, "player"));
        return send(context, GuildManager.get(player.getServer()).promote(player, target.uuid()));
    }

    private static int demote(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        GuildMember target = findMember(guild, StringArgumentType.getString(context, "player"));
        return send(context, GuildManager.get(player.getServer()).demote(player, target.uuid()));
    }

    private static int transfer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        GuildMember target = findMember(guild, StringArgumentType.getString(context, "player"));
        return send(context, GuildManager.get(player.getServer()).transfer(player, target.uuid()));
    }

    private static int infoSelf(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return sendInfo(context, guild);
    }

    private static int infoOther(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Guild guild = resolveGuild(context, StringArgumentType.getString(context, "guild"));
        return sendInfo(context, guild);
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        GuildManager manager = GuildManager.get(context.getSource().getServer());
        List<Guild> guilds = manager.all();
        if (guilds.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("guildcraft.cmd.list.empty"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("guildcraft.cmd.list.header")
                .withStyle(ChatFormatting.GOLD), false);
        int limit = Math.min(15, guilds.size());
        for (int i = 0; i < limit; i++) {
            Guild guild = guilds.get(i);
            Component line = Component.translatable(
                            "guildcraft.cmd.list.entry",
                            i + 1,
                            Component.literal("[" + guild.tag() + "]").withStyle(ChatFormatting.AQUA),
                            guild.name(),
                            guild.memberCount(),
                            guild.maxMembers())
                    .withStyle(style -> style
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/guild info " + guild.tag()))
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                                    Component.translatable("guildcraft.cmd.list.hover"))));
            context.getSource().sendSuccess(() -> line, false);
        }
        return limit;
    }

    private static int top(CommandContext<CommandSourceStack> context) {
        GuildManager manager = GuildManager.get(context.getSource().getServer());
        List<Guild> guilds = manager.all();
        if (guilds.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("guildcraft.cmd.list.empty"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("guildcraft.cmd.top.header")
                .withStyle(ChatFormatting.GOLD), false);
        int limit = Math.min(10, guilds.size());
        for (int i = 0; i < limit; i++) {
            Guild guild = guilds.get(i);
            Component line = Component.translatable(
                    "guildcraft.cmd.top.entry",
                    i + 1,
                    Component.literal("[" + guild.tag() + "]").withStyle(ChatFormatting.AQUA),
                    guild.name(),
                    guild.kills(),
                    guild.memberCount(),
                    guild.maxMembers());
            context.getSource().sendSuccess(() -> line, false);
        }
        return limit;
    }

    private static int invites(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        GuildManager manager = GuildManager.get(player.getServer());
        long now = System.currentTimeMillis();
        List<Component> lines = new ArrayList<>();
        for (Guild guild : manager.all()) {
            guild.invites().values().stream()
                    .filter(invite -> invite.target().equals(player.getUUID()) && !invite.isExpired(now))
                    .findFirst()
                    .ifPresent(invite -> lines.add(Component.translatable(
                                    "guildcraft.cmd.invites.entry",
                                    Component.literal("[" + guild.tag() + "]").withStyle(ChatFormatting.AQUA),
                                    guild.name(),
                                    invite.invitedBy())
                            .withStyle(style -> style.withClickEvent(new ClickEvent(
                                    ClickEvent.Action.RUN_COMMAND, "/guild accept " + guild.tag())))));
        }
        if (lines.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("guildcraft.cmd.invites.empty"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("guildcraft.cmd.invites.header")
                .withStyle(ChatFormatting.GOLD), false);
        for (Component line : lines) {
            context.getSource().sendSuccess(() -> line, false);
        }
        return lines.size();
    }

    private static int who(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        List<ServerPlayer> online = GuildManager.get(player.getServer()).onlineMembers(player.getServer(), guild);
        if (online.isEmpty()) {
            context.getSource().sendFailure(Component.translatable("guildcraft.cmd.who.empty"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("guildcraft.cmd.who.header", online.size())
                .withStyle(ChatFormatting.GOLD), false);
        for (ServerPlayer member : online) {
            GuildRank rank = guild.rankOf(member.getUUID());
            Component line = Component.translatable(
                    "guildcraft.cmd.who.entry",
                    member.getGameProfile().getName(),
                    Component.translatable(rank.translationKey()),
                    member.getHealth());
            context.getSource().sendSuccess(() -> line, false);
        }
        return online.size();
    }

    private static int guildChat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        GuildManager manager = GuildManager.get(player.getServer());
        Guild guild = requireGuild(manager, player);
        Component message = Component.literal(StringArgumentType.getString(context, "message"));
        Component formatted = GuildNotifications.formatGuildChat(player, guild, message);
        for (ServerPlayer online : manager.onlineMembers(player.getServer(), guild)) {
            online.sendSystemMessage(formatted);
        }
        GuildCraft.LOGGER.info("[GC][{}] {}: {}", guild.tag(), player.getGameProfile().getName(),
                StringArgumentType.getString(context, "message"));
        return 1;
    }

    private static int motd(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, guild.name(), guild.tag(), guild.description(),
                StringArgumentType.getString(context, "text"), guild.color(), guild.avatar(),
                guild.open(), guild.friendlyFire());
    }

    private static int description(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, guild.name(), guild.tag(),
                StringArgumentType.getString(context, "text"), guild.motd(), guild.color(),
                guild.avatar(), guild.open(), guild.friendlyFire());
    }

    private static int color(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        Integer parsed = parseColor(StringArgumentType.getString(context, "hex"));
        if (parsed == null) {
            context.getSource().sendFailure(Component.translatable("guildcraft.error.color_invalid"));
            return 0;
        }
        return save(context, guild, guild.name(), guild.tag(), guild.description(), guild.motd(),
                parsed, guild.avatar(), guild.open(), guild.friendlyFire());
    }

    private static int avatar(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, guild.name(), guild.tag(), guild.description(), guild.motd(),
                guild.color(), StringArgumentType.getString(context, "avatar"), guild.open(),
                guild.friendlyFire());
    }

    private static int open(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, guild.name(), guild.tag(), guild.description(), guild.motd(),
                guild.color(), guild.avatar(), BoolArgumentType.getBool(context, "value"),
                guild.friendlyFire());
    }

    private static int friendlyFire(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, guild.name(), guild.tag(), guild.description(), guild.motd(),
                guild.color(), guild.avatar(), guild.open(),
                BoolArgumentType.getBool(context, "value"));
    }

    private static int rename(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        Guild guild = requireGuild(GuildManager.get(player.getServer()), player);
        return save(context, guild, StringArgumentType.getString(context, "name"),
                StringArgumentType.getString(context, "tag"), guild.description(), guild.motd(),
                guild.color(), guild.avatar(), guild.open(), guild.friendlyFire());
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        context.getSource().sendSuccess(() -> Component.translatable("guildcraft.cmd.help.header")
                .withStyle(ChatFormatting.GOLD), false);
        String[] keys = {
                "menu", "create", "invite", "accept", "leave", "kick", "promote", "demote",
                "transfer", "info", "list", "top", "invites", "who", "chat",
                "motd", "desc", "color", "avatar", "open", "ff", "rename", "disband"
        };
        for (String key : keys) {
            Component line = Component.translatable("guildcraft.cmd.help." + key)
                    .withStyle(ChatFormatting.GRAY);
            context.getSource().sendSuccess(() -> line, false);
        }
        return keys.length;
    }

    private static int adminDisband(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Guild guild = resolveGuild(context, StringArgumentType.getString(context, "guild"));
        GuildManager manager = GuildManager.get(context.getSource().getServer());
        return send(context, manager.adminDisband(guild));
    }

    private static int save(CommandContext<CommandSourceStack> context, Guild guild, String name,
                            String tag, String description, String motd, int color, String avatar,
                            boolean open, boolean friendlyFire) throws CommandSyntaxException {
        ServerPlayer player = player(context);
        ActionResult result = GuildManager.get(player.getServer()).saveSettings(
                player, name, tag, description, motd, color, avatar, open, friendlyFire);
        return send(context, result);
    }

    private static int sendInfo(CommandContext<CommandSourceStack> context, Guild guild) {
        CommandSourceStack source = context.getSource();
        int online = (int) guild.members().stream()
                .filter(member -> source.getServer().getPlayerList().getPlayer(member.uuid()) != null)
                .count();
        GuildMember leader = guild.member(guild.leader()).orElse(null);
        String leaderName = leader == null ? "?" : leader.name();

        source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.header",
                        Component.literal("[" + guild.tag() + "]").withStyle(ChatFormatting.AQUA),
                        guild.name())
                .withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.level",
                online, guild.memberCount(), guild.maxMembers()), false);
        source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.stats",
                guild.kills(),
                Component.translatable(guild.open()
                        ? "guildcraft.cmd.info.open"
                        : "guildcraft.cmd.info.closed"),
                Component.translatable(guild.friendlyFire()
                        ? "guildcraft.cmd.info.ff_on"
                        : "guildcraft.cmd.info.ff_off")), false);
        source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.leader", leaderName), false);
        if (!guild.description().isBlank()) {
            source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.description",
                    guild.description()).withStyle(ChatFormatting.GRAY), false);
        }
        if (!guild.motd().isBlank()) {
            source.sendSuccess(() -> Component.translatable("guildcraft.cmd.info.motd",
                    guild.motd()).withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int send(CommandContext<CommandSourceStack> context, ActionResult result) {
        if (result.success()) {
            context.getSource().sendSuccess(
                    () -> Component.translatable(result.key(), result.args()), false);
            return 1;
        }
        context.getSource().sendFailure(Component.translatable(result.key(), result.args()));
        return 0;
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return context.getSource().getPlayerOrException();
    }

    private static Guild requireGuild(GuildManager manager, ServerPlayer player) throws CommandSyntaxException {
        return manager.byPlayer(player.getUUID()).orElseThrow(() -> NOT_IN_GUILD.create());
    }

    private static Guild resolveGuild(CommandContext<CommandSourceStack> context, String query)
            throws CommandSyntaxException {
        GuildManager manager = GuildManager.get(context.getSource().getServer());
        Optional<Guild> guild = Optional.empty();
        try {
            guild = manager.byId(UUID.fromString(query));
        } catch (IllegalArgumentException ignored) {
            // Not a UUID, try name or tag below.
        }
        if (guild.isEmpty()) {
            guild = manager.byNameOrTag(query);
        }
        return guild.orElseThrow(() -> GUILD_NOT_FOUND.create());
    }

    private static GuildMember findMember(Guild guild, String query) throws CommandSyntaxException {
        String needle = query.toLowerCase(Locale.ROOT);
        for (GuildMember member : guild.members()) {
            if (member.name().toLowerCase(Locale.ROOT).equals(needle)
                    || member.uuid().toString().equalsIgnoreCase(query)) {
                return member;
            }
        }
        throw MEMBER_NOT_FOUND.create();
    }

    private static Integer parseColor(String input) {
        String hex = input.startsWith("#") ? input.substring(1) : input;
        if (hex.length() != 6) {
            return null;
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static CompletableFuture<Suggestions> suggestGuilds(CommandContext<CommandSourceStack> context,
                                                                SuggestionsBuilder builder) {
        for (Guild guild : GuildManager.get(context.getSource().getServer()).all()) {
            builder.suggest(guild.tag());
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestOnlinePlayers(CommandContext<CommandSourceStack> context,
                                                                       SuggestionsBuilder builder) {
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            builder.suggest(player.getGameProfile().getName());
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestMembers(CommandContext<CommandSourceStack> context,
                                                                 SuggestionsBuilder builder) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player != null) {
            GuildManager manager = GuildManager.get(player.getServer());
            manager.byPlayer(player.getUUID()).ifPresent(guild -> {
                for (GuildMember member : guild.members()) {
                    builder.suggest(member.name());
                }
            });
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestAvatars(CommandContext<CommandSourceStack> context,
                                                                 SuggestionsBuilder builder) {
        for (GuildAvatars.Emblem emblem : GuildAvatars.all()) {
            builder.suggest(emblem.id());
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestColors(CommandContext<CommandSourceStack> context,
                                                                SuggestionsBuilder builder) {
        for (int color : GuildColors.PALETTE) {
            builder.suggest(GuildColors.toHex(color));
        }
        return builder.buildFuture();
    }
}
