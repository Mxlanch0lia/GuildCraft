package dev.guildcraft.client;

import dev.guildcraft.network.GuildResultPayload;
import dev.guildcraft.network.GuildSyncPayload;import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;

public final class GuildClientData {
    private static GuildSyncPayload data = GuildSyncPayload.empty();
    private static boolean synced;
    private static long version;
    @Nullable
    private static Toast toast;

    private GuildClientData() {
    }

    public static void update(GuildSyncPayload payload) {
        data = payload;
        synced = true;
        version++;
    }

    public static GuildSyncPayload data() {
        return data;
    }

    @Nullable
    public static GuildSyncPayload.GuildView guild() {
        return data.guild();
    }

    public static boolean inGuild() {
        return data.guild() != null;
    }

    public static List<GuildSyncPayload.MemberView> members() {
        return data.members();
    }

    public static List<GuildSyncPayload.InviteView> invites() {
        return data.invites();
    }

    public static List<GuildSyncPayload.GuildSummary> publicGuilds() {
        return data.publicGuilds();
    }

    public static boolean hasSynced() {
        return synced;
    }

    public static long version() {
        return version;
    }

    public static void reset() {
        data = GuildSyncPayload.empty();
        synced = false;
        toast = null;
    }

    public static void setToast(GuildResultPayload payload) {
        Component message = Component.translatable(payload.key(),
                (Object[]) payload.args().toArray());
        toast = new Toast(message, payload.success(), System.currentTimeMillis() + 4500L);
        if (payload.success()) {
            GuildSounds.success();
        } else {
            GuildSounds.error();
        }
    }

    @Nullable
    public static Toast toast() {
        if (toast == null) {
            return null;
        }
        if (System.currentTimeMillis() > toast.expiresAt()) {
            toast = null;
            return null;
        }
        return toast;
    }

    public record Toast(Component message, boolean success, long expiresAt) {
    }
}

