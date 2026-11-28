package dev.guildcraft.event;

import dev.guildcraft.GuildCraft;
import dev.guildcraft.guild.Guild;
import dev.guildcraft.guild.GuildManager;
import dev.guildcraft.guild.GuildMember;
import dev.guildcraft.network.GuildNetwork;
import dev.guildcraft.network.ServerPayloadHandler;
import dev.guildcraft.util.GuildNotifications;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

@EventBusSubscriber(modid = GuildCraft.MODID)
public final class GuildEvents {
    private static final Map<UUID, Long> FRIENDLY_FIRE_NOTICE = new ConcurrentHashMap<>();

    private GuildEvents() {
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer victim)) {
            return;
        }

        Entity attackerEntity = event.getSource().getEntity();
        if (!(attackerEntity instanceof Player)) {
            attackerEntity = event.getSource().getDirectEntity();
        }
        if (attackerEntity instanceof ServerPlayer attacker && !attacker.getUUID().equals(victim.getUUID())) {
            GuildManager manager = GuildManager.get(victim.getServer());
            Optional<Guild> victimGuild = manager.byPlayer(victim.getUUID());
            Optional<Guild> attackerGuild = manager.byPlayer(attacker.getUUID());
            if (victimGuild.isPresent()
                    && attackerGuild.isPresent()
                    && victimGuild.get().id().equals(attackerGuild.get().id())
                    && !victimGuild.get().friendlyFire()) {
                event.setCanceled(true);
                long now = System.currentTimeMillis();
                long last = FRIENDLY_FIRE_NOTICE.getOrDefault(attacker.getUUID(), 0L);
                if (now - last > 1500L) {
                    FRIENDLY_FIRE_NOTICE.put(attacker.getUUID(), now);
                    attacker.displayClientMessage(
                            Component.translatable("guildcraft.msg.friendly_fire_blocked"), true);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim.getUUID().equals(killer.getUUID())) {
            return;
        }
        GuildManager manager = GuildManager.get(killer.getServer());
        Optional<Guild> guildOpt = manager.byPlayer(killer.getUUID());
        if (guildOpt.isEmpty()) {
            return;
        }
        if (victim instanceof Player || victim instanceof Monster
                || victim instanceof EnderDragon || victim instanceof WitherBoss) {
            manager.awardKill(killer, guildOpt.get());
        }
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Guild guild = GuildManager.get(player.getServer()).byPlayer(player.getUUID()).orElse(null);
        if (guild != null) {
            event.setDisplayName(formatName(player, guild));
        }
    }

    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Guild guild = GuildManager.get(player.getServer()).byPlayer(player.getUUID()).orElse(null);
        if (guild != null) {
            event.setDisplayname(formatName(player, guild));
        }
    }

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        Optional<Guild> guildOpt = GuildManager.get(player.getServer()).byPlayer(player.getUUID());
        if (guildOpt.isEmpty()) {
            return;
        }
        Guild guild = guildOpt.get();
        event.setCanceled(true);
        Component message = GuildNotifications.formatGlobalChat(
                player, guild, Component.literal(event.getRawText()));
        player.getServer().getPlayerList().broadcastSystemMessage(message, false);
        GuildCraft.LOGGER.info("[{}] {}: {}", guild.tag(), player.getGameProfile().getName(), event.getRawText());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        GuildManager manager = GuildManager.get(player.getServer());
        manager.updatePlayerName(player);
        GuildNetwork.refreshTab(player);

        Optional<Guild> guildOpt = manager.byPlayer(player.getUUID());
        if (guildOpt.isPresent()) {
            GuildNotifications.welcome(player, guildOpt.get());
        } else {
            GuildNotifications.pendingInvites(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FRIENDLY_FIRE_NOTICE.remove(player.getUUID());
            ServerPayloadHandler.reset(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        FRIENDLY_FIRE_NOTICE.clear();
        ServerPayloadHandler.clearAll();
    }

    private static Component formatName(ServerPlayer player, Guild guild) {
        Style tagStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()))
                .withBold(true);
        Style nameStyle = Style.EMPTY
                .withColor(TextColor.fromRgb(guild.color()));
        MutableComponent result = Component.literal("[" + guild.tag() + "] ").withStyle(tagStyle);
        if (guild.isLeader(player.getUUID())) {
            result.append(Component.literal("* ").withStyle(ChatFormatting.GOLD));
        }
        result.append(Component.literal(player.getGameProfile().getName()).withStyle(nameStyle));
        return result;
    }
}

