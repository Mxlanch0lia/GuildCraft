package dev.guildcraft.network;

import dev.guildcraft.GuildCraft;
import dev.guildcraft.guild.ActionResult;
import dev.guildcraft.guild.Guild;
import dev.guildcraft.guild.GuildManager;
import dev.guildcraft.guild.GuildMember;
import dev.guildcraft.guild.GuildRank;
import dev.guildcraft.guild.GuildInvite;
import dev.guildcraft.network.GuildSyncPayload.GuildSummary;
import dev.guildcraft.network.GuildSyncPayload.GuildView;
import dev.guildcraft.network.GuildSyncPayload.InviteView;
import dev.guildcraft.network.GuildSyncPayload.MemberView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = GuildCraft.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class GuildNetwork {
    private GuildNetwork() {
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToClient(GuildSyncPayload.TYPE, GuildSyncPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(() -> dev.guildcraft.client.ClientPacketHandler.handleSync(payload));
                    }
                });
        registrar.playToClient(GuildResultPayload.TYPE, GuildResultPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(() -> dev.guildcraft.client.ClientPacketHandler.handleResult(payload));
                    }
                });
        registrar.playToClient(OpenGuildScreenPayload.TYPE, OpenGuildScreenPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (FMLEnvironment.dist == Dist.CLIENT) {
                        context.enqueueWork(dev.guildcraft.client.ClientPacketHandler::handleOpen);
                    }
                });
        registrar.playToServer(GuildActionPayload.TYPE, GuildActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ServerPayloadHandler.handle(player, payload);
                    }
                }));
    }

    public static void sendToServer(GuildActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    public static void sendSync(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        GuildManager manager = GuildManager.get(server);
        PacketDistributor.sendToPlayer(player, buildSync(player, manager));
    }

    public static void syncAll(Guild guild) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        GuildManager manager = GuildManager.get(server);
        for (GuildMember member : guild.members()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member.uuid());
            if (online != null) {
                PacketDistributor.sendToPlayer(online, buildSync(online, manager));
            }
        }
    }

    public static void refreshTab(ServerPlayer player) {
        player.refreshTabListName();
    }

    public static void refreshTabs(MinecraftServer server, Guild guild) {
        for (ServerPlayer player : onlineMembers(server, guild)) {
            refreshTab(player);
        }
    }

    public static void sendResult(ServerPlayer player, ActionResult result, String action) {
        PacketDistributor.sendToPlayer(player, GuildResultPayload.from(result, action));
    }

    public static void openMenu(ServerPlayer player) {
        sendSync(player);
        PacketDistributor.sendToPlayer(player, new OpenGuildScreenPayload());
    }

    public static GuildSyncPayload buildSync(ServerPlayer player, GuildManager manager) {
        Optional<Guild> guildOpt = manager.byPlayer(player.getUUID());
        GuildView view = guildOpt.map(guild -> toView(guild, player)).orElse(null);

        List<MemberView> members = new ArrayList<>();
        if (guildOpt.isPresent()) {
            Guild guild = guildOpt.get();
            for (GuildMember member : guild.sortedMembers()) {
                members.add(new MemberView(
                        member.uuid(),
                        member.name(),
                        member.rank(),
                        player.getServer() != null
                                && player.getServer().getPlayerList().getPlayer(member.uuid()) != null,
                        member.contribution(),
                        member.joinedAt()));
            }
        }

        long now = System.currentTimeMillis();
        List<InviteView> invites = new ArrayList<>();
        for (Guild guild : manager.all()) {
            GuildInvite invite = guild.invites().get(player.getUUID());
            if (invite != null && !invite.isExpired(now)) {
                invites.add(new InviteView(
                        guild.id(),
                        guild.name(),
                        guild.tag(),
                        guild.avatar(),
                        guild.color(),
                        invite.invitedBy(),
                        invite.expiresAt()));
            }
        }

        List<GuildSummary> publicGuilds = new ArrayList<>();
        for (Guild guild : manager.all()) {
            if (publicGuilds.size() >= 100) {
                break;
            }
            publicGuilds.add(new GuildSummary(
                    guild.id(),
                    guild.name(),
                    guild.tag(),
                    guild.description(),
                    guild.avatar(),
                    guild.color(),
                    guild.memberCount(),
                    guild.maxMembers(),
                    guild.open()));
        }

        return new GuildSyncPayload(view, members, invites, publicGuilds);
    }

    private static GuildView toView(Guild guild, ServerPlayer player) {
        return new GuildView(
                guild.id(),
                guild.name(),
                guild.tag(),
                guild.description(),
                guild.motd(),
                guild.avatar(),
                guild.color(),
                guild.open(),
                guild.friendlyFire(),
                guild.leader(),
                guild.rankOf(player.getUUID()),
                guild.memberCount(),
                guild.maxMembers(),
                guild.createdAt(),
                guild.kills());
    }

    private static List<ServerPlayer> onlineMembers(MinecraftServer server, Guild guild) {
        List<ServerPlayer> result = new ArrayList<>();
        for (GuildMember member : guild.members()) {
            ServerPlayer online = server.getPlayerList().getPlayer(member.uuid());
            if (online != null) {
                result.add(online);
            }
        }
        return result;
    }
}
