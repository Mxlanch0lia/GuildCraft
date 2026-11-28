package dev.guildcraft.guild;

import dev.guildcraft.Config;
import dev.guildcraft.GuildCraft;
import dev.guildcraft.network.GuildNetwork;
import dev.guildcraft.util.GuildNotifications;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

public final class GuildManager extends SavedData {
    public static final String DATA_NAME = "guildcraft_guilds";
    private static final Pattern NAME_PATTERN = Pattern.compile("^[\\p{L}\\p{N} _'-]{3,10}$");
    private static final Pattern TAG_PATTERN = Pattern.compile("^[A-Za-z0-9]{2,5}$");
    private static final int MAX_DESCRIPTION = 120;
    private static final int MAX_MOTD = 80;
    private static final int MAX_INVITES = 30;

    private final Map<UUID, Guild> guilds = new HashMap<>();
    private final Map<UUID, UUID> playerIndex = new HashMap<>();

    public static GuildManager get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(GuildManager::new, GuildManager::load),
                DATA_NAME);
    }

    public static GuildManager load(CompoundTag tag, HolderLookup.Provider registries) {
        GuildManager manager = new GuildManager();
        ListTag guildList = tag.getList("guilds", Tag.TAG_COMPOUND);
        for (int i = 0; i < guildList.size(); i++) {
            Guild guild = Guild.load(guildList.getCompound(i));
            manager.guilds.put(guild.id(), guild);
        }
        manager.reindex();
        return manager;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag guildList = new ListTag();
        for (Guild guild : guilds.values()) {
            guildList.add(guild.save());
        }
        tag.put("guilds", guildList);
        tag.putInt("dataVersion", 1);
        return tag;
    }

    private void reindex() {
        playerIndex.clear();
        for (Guild guild : guilds.values()) {
            for (GuildMember member : guild.members()) {
                playerIndex.put(member.uuid(), guild.id());
            }
        }
    }

    public List<Guild> all() {
        List<Guild> list = new ArrayList<>(guilds.values());
        list.sort(Comparator
                .comparingLong(Guild::kills).reversed()
                .thenComparing(Comparator.comparingInt(Guild::memberCount).reversed())
                .thenComparing(Guild::name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public Optional<Guild> byId(UUID id) {
        return Optional.ofNullable(guilds.get(id));
    }

    public Optional<Guild> byPlayer(UUID playerId) {
        UUID guildId = playerIndex.get(playerId);
        return guildId == null ? Optional.empty() : byId(guildId);
    }

    public Optional<Guild> byNameOrTag(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        String trimmed = query.trim();
        for (Guild guild : guilds.values()) {
            if (guild.tag().equalsIgnoreCase(trimmed) || guild.name().equalsIgnoreCase(trimmed)) {
                return Optional.of(guild);
            }
        }
        return Optional.empty();
    }

    public List<ServerPlayer> onlineMembers(MinecraftServer server, Guild guild) {
        List<ServerPlayer> result = new ArrayList<>();
        for (GuildMember member : guild.members()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member.uuid());
            if (online != null) {
                result.add(online);
            }
        }
        return result;
    }

    public ActionResult create(ServerPlayer creator, String rawName, String rawTag, int color,
                               String rawAvatar, String rawDescription) {
        if (byPlayer(creator.getUUID()).isPresent()) {
            return ActionResult.error("guildcraft.error.already_in_guild");
        }

        String name = clean(rawName);
        String tag = clean(rawTag).toUpperCase(Locale.ROOT);
        String description = clean(rawDescription);
        if (!NAME_PATTERN.matcher(name).matches()) {
            return ActionResult.error("guildcraft.error.name_invalid", 3, 10);
        }
        if (!TAG_PATTERN.matcher(tag).matches()) {
            return ActionResult.error("guildcraft.error.tag_invalid", 2, 5);
        }
        if (description.length() > MAX_DESCRIPTION) {
            return ActionResult.error("guildcraft.error.description_too_long", MAX_DESCRIPTION);
        }
        if (nameTaken(name, null)) {
            return ActionResult.error("guildcraft.error.name_taken", name);
        }
        if (tagTaken(tag, null)) {
            return ActionResult.error("guildcraft.error.tag_taken", tag);
        }
        int rgb = GuildColors.normalize(color);
        if (!GuildColors.isAllowed(rgb)) {
            return ActionResult.error("guildcraft.error.color_invalid");
        }
        if (!GuildAvatars.isValid(rawAvatar)) {
            return ActionResult.error("guildcraft.error.avatar_invalid");
        }

        long now = System.currentTimeMillis();
        Guild guild = new Guild(
                UUID.randomUUID(),
                name,
                tag,
                rgb,
                GuildAvatars.normalize(rawAvatar),
                description,
                false,
                false,
                now);
        guild.addMember(creator.getUUID(), creator.getGameProfile().getName(), GuildRank.LEADER, now);
        guilds.put(guild.id(), guild);
        playerIndex.put(creator.getUUID(), guild.id());
        removeInvitesTo(creator.getUUID());
        setDirty();

        GuildNetwork.syncAll(guild);
        GuildNetwork.refreshTab(creator);
        return ActionResult.ok("guildcraft.success.created", name);
    }

    public ActionResult saveSettings(ServerPlayer actor, String rawName, String rawTag,
                                     String rawDescription, String rawMotd, int color,
                                     String rawAvatar, boolean open, boolean friendlyFire) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!guild.isLeader(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.no_permission");
        }

        String name = clean(rawName);
        String tag = clean(rawTag).toUpperCase(Locale.ROOT);
        String description = clean(rawDescription);
        String motd = clean(rawMotd);
        if (!NAME_PATTERN.matcher(name).matches()) {
            return ActionResult.error("guildcraft.error.name_invalid", 3, 10);
        }
        if (!TAG_PATTERN.matcher(tag).matches()) {
            return ActionResult.error("guildcraft.error.tag_invalid", 2, 5);
        }
        if (description.length() > MAX_DESCRIPTION) {
            return ActionResult.error("guildcraft.error.description_too_long", MAX_DESCRIPTION);
        }
        if (motd.length() > MAX_MOTD) {
            return ActionResult.error("guildcraft.error.motd_too_long", MAX_MOTD);
        }
        if (nameTaken(name, guild.id())) {
            return ActionResult.error("guildcraft.error.name_taken", name);
        }
        if (tagTaken(tag, guild.id())) {
            return ActionResult.error("guildcraft.error.tag_taken", tag);
        }
        int rgb = GuildColors.normalize(color);
        if (!GuildColors.isAllowed(rgb)) {
            return ActionResult.error("guildcraft.error.color_invalid");
        }
        if (!GuildAvatars.isValid(rawAvatar)) {
            return ActionResult.error("guildcraft.error.avatar_invalid");
        }

        guild.name(name);
        guild.tag(tag);
        guild.description(description);
        guild.motd(motd);
        guild.color(rgb);
        guild.avatar(GuildAvatars.normalize(rawAvatar));
        guild.open(open);
        guild.friendlyFire(friendlyFire);
        setDirty();

        GuildNetwork.syncAll(guild);
        GuildNetwork.refreshTabs(actor.getServer(), guild);
        return ActionResult.ok("guildcraft.success.settings_saved");
    }

    public ActionResult invite(ServerPlayer actor, String targetName) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!guild.rankOf(actor.getUUID()).atLeast(GuildRank.OFFICER)) {
            return ActionResult.error("guildcraft.error.no_permission");
        }
        if (guild.memberCount() >= guild.maxMembers()) {
            return ActionResult.error("guildcraft.error.guild_full", guild.maxMembers());
        }

        String name = clean(targetName);
        ServerPlayer target = actor.getServer().getPlayerList().getPlayerByName(name);
        if (target == null) {
            return ActionResult.error("guildcraft.error.player_not_found", name);
        }
        if (target.getUUID().equals(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.cannot_invite_self");
        }
        if (byPlayer(target.getUUID()).isPresent()) {
            return ActionResult.error("guildcraft.error.already_in_guild");
        }

        long now = System.currentTimeMillis();
        guild.removeExpiredInvites(now);
        if (guild.hasValidInvite(target.getUUID(), now)) {
            return ActionResult.error("guildcraft.error.already_invited", target.getGameProfile().getName());
        }
        if (guild.invites().size() >= MAX_INVITES) {
            return ActionResult.error("guildcraft.error.too_many_invites");
        }

        long expiresAt = now + Config.INVITE_EXPIRE_MINUTES.get() * 60_000L;
        guild.addInvite(target.getUUID(), expiresAt, actor.getGameProfile().getName());
        setDirty();
        GuildNotifications.invite(target, guild);
        GuildNetwork.sendSync(target);
        return ActionResult.ok("guildcraft.success.invited", target.getGameProfile().getName());
    }

    public ActionResult accept(ServerPlayer player, UUID guildId) {
        if (byPlayer(player.getUUID()).isPresent()) {
            return ActionResult.error("guildcraft.error.already_in_guild");
        }
        Optional<Guild> guildOpt = byId(guildId);
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.guild_not_found");
        }
        Guild guild = guildOpt.get();
        long now = System.currentTimeMillis();
        if (!guild.hasValidInvite(player.getUUID(), now)) {
            return ActionResult.error("guildcraft.error.invite_not_found");
        }
        if (guild.memberCount() >= guild.maxMembers()) {
            return ActionResult.error("guildcraft.error.guild_full", guild.maxMembers());
        }

        guild.addMember(player.getUUID(), player.getGameProfile().getName(), GuildRank.MEMBER, now);
        playerIndex.put(player.getUUID(), guild.id());
        removeInvitesTo(player.getUUID());
        guild.removeInvite(player.getUUID());
        setDirty();

        broadcast(player.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_joined", player.getGameProfile().getName()));
        GuildNotifications.welcome(player, guild);
        GuildNetwork.refreshTab(player);
        GuildNetwork.syncAll(guild);
        GuildNetwork.sendSync(player);
        return ActionResult.ok("guildcraft.success.joined", guild.name());
    }

    public ActionResult decline(ServerPlayer player, UUID guildId) {
        Optional<Guild> guildOpt = byId(guildId);
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.guild_not_found");
        }
        Guild guild = guildOpt.get();
        if (guild.invite(player.getUUID()).isEmpty()) {
            return ActionResult.error("guildcraft.error.invite_not_found");
        }
        guild.removeInvite(player.getUUID());
        setDirty();
        GuildNetwork.sendSync(player);
        return ActionResult.ok("guildcraft.success.declined", guild.name());
    }

    public ActionResult joinPublic(ServerPlayer player, UUID guildId) {
        if (byPlayer(player.getUUID()).isPresent()) {
            return ActionResult.error("guildcraft.error.already_in_guild");
        }
        Optional<Guild> guildOpt = byId(guildId);
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.guild_not_found");
        }
        Guild guild = guildOpt.get();
        if (!guild.open()) {
            return ActionResult.error("guildcraft.error.guild_closed");
        }
        if (guild.memberCount() >= guild.maxMembers()) {
            return ActionResult.error("guildcraft.error.guild_full", guild.maxMembers());
        }

        long now = System.currentTimeMillis();
        guild.addMember(player.getUUID(), player.getGameProfile().getName(), GuildRank.MEMBER, now);
        playerIndex.put(player.getUUID(), guild.id());
        removeInvitesTo(player.getUUID());
        setDirty();

        broadcast(player.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_joined", player.getGameProfile().getName()));
        GuildNotifications.welcome(player, guild);
        GuildNetwork.refreshTab(player);
        GuildNetwork.syncAll(guild);
        GuildNetwork.sendSync(player);
        return ActionResult.ok("guildcraft.success.joined", guild.name());
    }

    public ActionResult leave(ServerPlayer player) {
        Optional<Guild> guildOpt = byPlayer(player.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        boolean leader = guild.isLeader(player.getUUID());
        if (leader && guild.memberCount() > 1) {
            return ActionResult.error("guildcraft.error.leader_cannot_leave");
        }

        if (guild.memberCount() <= 1) {
            disbandInternal(player.getServer(), guild);
            GuildNetwork.refreshTab(player);
            GuildNetwork.sendSync(player);
            return ActionResult.ok("guildcraft.success.left", guild.name());
        }

        guild.removeMember(player.getUUID());
        playerIndex.remove(player.getUUID());
        setDirty();
        broadcast(player.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_left", player.getGameProfile().getName()));
        GuildNetwork.refreshTab(player);
        GuildNetwork.syncAll(guild);
        GuildNetwork.sendSync(player);
        return ActionResult.ok("guildcraft.success.left", guild.name());
    }

    public ActionResult kick(ServerPlayer actor, UUID targetId) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        GuildRank actorRank = guild.rankOf(actor.getUUID());
        if (!actorRank.atLeast(GuildRank.OFFICER)) {
            return ActionResult.error("guildcraft.error.no_permission");
        }
        if (targetId.equals(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.cannot_kick_self");
        }
        Optional<GuildMember> targetOpt = guild.member(targetId);
        if (targetOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.target_not_member");
        }
        GuildMember target = targetOpt.get();
        if (guild.isLeader(targetId)) {
            return ActionResult.error("guildcraft.error.cannot_kick_leader");
        }
        if (!actorRank.atLeast(target.rank()) || (actorRank == GuildRank.OFFICER && target.rank() == GuildRank.OFFICER)) {
            return ActionResult.error("guildcraft.error.rank_too_low");
        }

        guild.removeMember(targetId);
        playerIndex.remove(targetId);
        setDirty();

        ServerPlayer online = actor.getServer().getPlayerList().getPlayer(targetId);
        if (online != null) {
            online.sendSystemMessage(Component.translatable("guildcraft.msg.you_were_kicked", guild.name()));
            GuildNetwork.refreshTab(online);
            GuildNetwork.sendSync(online);
        }
        broadcast(actor.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_kicked", target.name(), actor.getGameProfile().getName()));
        GuildNetwork.syncAll(guild);
        return ActionResult.ok("guildcraft.success.kicked", target.name());
    }

    public ActionResult promote(ServerPlayer actor, UUID targetId) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!guild.isLeader(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.not_leader");
        }
        Optional<GuildMember> targetOpt = guild.member(targetId);
        if (targetOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.target_not_member");
        }
        GuildMember target = targetOpt.get();
        if (target.rank() != GuildRank.MEMBER) {
            return ActionResult.error("guildcraft.error.cannot_promote");
        }
        target.setRank(GuildRank.OFFICER);
        setDirty();
        broadcast(actor.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_promoted", target.name(), actor.getGameProfile().getName()));
        GuildNetwork.syncAll(guild);
        return ActionResult.ok("guildcraft.success.promoted", target.name());
    }

    public ActionResult demote(ServerPlayer actor, UUID targetId) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!guild.isLeader(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.not_leader");
        }
        Optional<GuildMember> targetOpt = guild.member(targetId);
        if (targetOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.target_not_member");
        }
        GuildMember target = targetOpt.get();
        if (target.rank() != GuildRank.OFFICER) {
            return ActionResult.error("guildcraft.error.cannot_demote");
        }
        target.setRank(GuildRank.MEMBER);
        setDirty();
        broadcast(actor.getServer(), guild, Component.translatable(
                "guildcraft.msg.member_demoted", target.name(), actor.getGameProfile().getName()));
        GuildNetwork.syncAll(guild);
        return ActionResult.ok("guildcraft.success.demoted", target.name());
    }

    public ActionResult transfer(ServerPlayer actor, UUID targetId) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!guild.isLeader(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.not_leader");
        }
        if (targetId.equals(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.cannot_transfer");
        }
        Optional<GuildMember> targetOpt = guild.member(targetId);
        if (targetOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.target_not_member");
        }
        GuildMember target = targetOpt.get();
        guild.member(actor.getUUID()).ifPresent(member -> member.setRank(GuildRank.OFFICER));
        target.setRank(GuildRank.LEADER);
        guild.leader(targetId);
        setDirty();
        broadcast(actor.getServer(), guild, Component.translatable(
                "guildcraft.msg.leader_transferred", target.name(), actor.getGameProfile().getName()));
        GuildNetwork.refreshTabs(actor.getServer(), guild);
        GuildNetwork.syncAll(guild);
        return ActionResult.ok("guildcraft.success.transferred", target.name());
    }

    public ActionResult disband(ServerPlayer actor, boolean admin) {
        Optional<Guild> guildOpt = byPlayer(actor.getUUID());
        if (guildOpt.isEmpty()) {
            return ActionResult.error("guildcraft.error.not_in_guild");
        }
        Guild guild = guildOpt.get();
        if (!admin && !guild.isLeader(actor.getUUID())) {
            return ActionResult.error("guildcraft.error.not_leader");
        }
        String name = guild.name();
        disbandInternal(actor.getServer(), guild);
        GuildNetwork.refreshTab(actor);
        GuildNetwork.sendSync(actor);
        return ActionResult.ok("guildcraft.success.disbanded", name);
    }

    public ActionResult adminDisband(Guild guild) {
        String name = guild.name();
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return ActionResult.error("guildcraft.error.generic");
        }
        disbandInternal(server, guild);
        return ActionResult.ok("guildcraft.success.disbanded", name);
    }

    public void awardKill(ServerPlayer killer, Guild guild) {
        guild.addKill();
        guild.member(killer.getUUID()).ifPresent(member -> member.addContribution(1));
        setDirty();
    }

    public void updatePlayerName(ServerPlayer player) {
        byPlayer(player.getUUID()).ifPresent(guild -> {
            guild.member(player.getUUID()).ifPresent(member -> {
                if (!member.name().equals(player.getGameProfile().getName())) {
                    member.setName(player.getGameProfile().getName());
                    setDirty();
                }
            });
        });
    }

    public void reindexOnLoad() {
        reindex();
    }

    private void disbandInternal(MinecraftServer server, Guild guild) {
        GuildCraft.LOGGER.info("Guild {} [{}] was disbanded", guild.name(), guild.tag());
        List<ServerPlayer> online = onlineMembers(server, guild);
        for (GuildMember member : guild.members()) {
            playerIndex.remove(member.uuid());
        }
        guilds.remove(guild.id());
        setDirty();

        Component message = Component.translatable("guildcraft.msg.guild_disbanded", guild.name());
        for (ServerPlayer player : online) {
            player.sendSystemMessage(message);
            GuildNetwork.refreshTab(player);
            GuildNetwork.sendSync(player);
        }
    }

    private void removeInvitesTo(UUID playerId) {
        for (Guild guild : guilds.values()) {
            if (guild.invites().containsKey(playerId)) {
                guild.removeInvite(playerId);
            }
        }
    }

    private boolean nameTaken(String name, @Nullable UUID exceptGuild) {
        return guilds.values().stream()
                .anyMatch(guild -> !guild.id().equals(exceptGuild) && guild.name().equalsIgnoreCase(name));
    }

    private boolean tagTaken(String tag, @Nullable UUID exceptGuild) {
        return guilds.values().stream()
                .anyMatch(guild -> !guild.id().equals(exceptGuild) && guild.tag().equalsIgnoreCase(tag));
    }

    public static String clean(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\u00a7", "").replaceAll("\\p{Cntrl}", "").trim();
    }

    private static void broadcast(MinecraftServer server, Guild guild, Component message) {
        for (GuildMember member : guild.members()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member.uuid());
            if (online != null) {
                online.sendSystemMessage(message);
            }
        }
    }
}
