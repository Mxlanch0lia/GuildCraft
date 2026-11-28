package dev.guildcraft.network;

import dev.guildcraft.guild.ActionResult;
import dev.guildcraft.guild.GuildManager;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

public final class ServerPayloadHandler {
    private static final int MAX_ACTIONS_PER_SECOND = 3;
    private static final long ACTION_WINDOW_MS = 1000L;
    private static final Map<UUID, ArrayDeque<Long>> ACTION_TIMES = new HashMap<>();
    private static final Map<UUID, Long> RATE_LIMIT_NOTICE = new HashMap<>();

    private ServerPayloadHandler() {
    }

    public static void reset(UUID playerId) {
        ACTION_TIMES.remove(playerId);
        RATE_LIMIT_NOTICE.remove(playerId);
    }

    public static void clearAll() {
        ACTION_TIMES.clear();
        RATE_LIMIT_NOTICE.clear();
    }

    public static void handle(ServerPlayer player, GuildActionPayload payload) {
        GuildActionPayload.Action action = payload.action();
        if (!allowAction(player.getUUID())) {
            long now = System.currentTimeMillis();
            Long last = RATE_LIMIT_NOTICE.get(player.getUUID());
            if (last == null || now - last >= ACTION_WINDOW_MS) {
                RATE_LIMIT_NOTICE.put(player.getUUID(), now);
                GuildNetwork.sendResult(player, ActionResult.error("guildcraft.error.too_fast"), action.name());
            }
            return;
        }

        try {
            GuildManager manager = GuildManager.get(player.getServer());

            if (action == GuildActionPayload.Action.REQUEST_SYNC) {
                GuildNetwork.sendSync(player);
                return;
            }

            ActionResult result = switch (action) {
                case CREATE -> manager.create(
                        player,
                        payload.text("name"),
                        payload.text("tag"),
                        payload.number("color"),
                        payload.text("avatar"),
                        payload.text("description"));
                case SAVE_SETTINGS -> manager.saveSettings(
                        player,
                        payload.text("name"),
                        payload.text("tag"),
                        payload.text("description"),
                        payload.text("motd"),
                        payload.number("color"),
                        payload.text("avatar"),
                        payload.flag("open"),
                        payload.flag("friendlyFire"));
                case INVITE -> manager.invite(player, payload.text("player"));
                case ACCEPT_INVITE -> withTarget(payload, id -> manager.accept(player, id));
                case DECLINE_INVITE -> withTarget(payload, id -> manager.decline(player, id));
                case JOIN_PUBLIC -> withTarget(payload, id -> manager.joinPublic(player, id));
                case KICK -> withTarget(payload, id -> manager.kick(player, id));
                case PROMOTE -> withTarget(payload, id -> manager.promote(player, id));
                case DEMOTE -> withTarget(payload, id -> manager.demote(player, id));
                case TRANSFER -> withTarget(payload, id -> manager.transfer(player, id));
                case LEAVE -> manager.leave(player);
                case DISBAND -> manager.disband(player, false);
                case REQUEST_SYNC -> ActionResult.ok("guildcraft.success.synced");
            };

            GuildNetwork.sendResult(player, result, action.name());
        } catch (Exception exception) {
            dev.guildcraft.GuildCraft.LOGGER.error("Failed to handle guild action {} for {}",
                    payload.action(), player.getGameProfile().getName(), exception);
            GuildNetwork.sendResult(player, ActionResult.error("guildcraft.error.generic"), payload.action().name());
        }
    }

    private static boolean allowAction(UUID playerId) {
        long now = System.currentTimeMillis();
        ArrayDeque<Long> times = ACTION_TIMES.computeIfAbsent(playerId, ignored -> new ArrayDeque<>());
        while (!times.isEmpty() && now - times.peekFirst() >= ACTION_WINDOW_MS) {
            times.pollFirst();
        }
        if (times.size() >= MAX_ACTIONS_PER_SECOND) {
            return false;
        }
        times.addLast(now);
        return true;
    }

    private static ActionResult withTarget(GuildActionPayload payload, java.util.function.Function<UUID, ActionResult> action) {
        UUID target = payload.target();
        if (target == null) {
            return ActionResult.error("guildcraft.error.generic");
        }
        return action.apply(target);
    }
}
