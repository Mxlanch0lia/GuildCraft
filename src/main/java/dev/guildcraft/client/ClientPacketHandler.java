package dev.guildcraft.client;

import dev.guildcraft.client.ui.GuildCreateScreen;
import dev.guildcraft.client.ui.GuildScreen;
import dev.guildcraft.client.ui.GuildSettingsScreen;
import dev.guildcraft.network.GuildResultPayload;
import dev.guildcraft.network.GuildSyncPayload;
import net.minecraft.client.Minecraft;

public final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    public static void handleSync(GuildSyncPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        GuildClientData.update(payload);

        if (minecraft.screen instanceof GuildScreen screen) {
            screen.onDataChanged();
        } else if (minecraft.screen instanceof GuildCreateScreen && payload.guild() != null) {
            minecraft.setScreen(new GuildScreen());
        } else if (minecraft.screen instanceof GuildSettingsScreen
                && (payload.guild() == null || payload.guild().selfRank() != dev.guildcraft.guild.GuildRank.LEADER)) {
            minecraft.setScreen(new GuildScreen());
        }
    }

    public static void handleResult(GuildResultPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        GuildClientData.setToast(payload);

        if (payload.success() && payload.action().equals("CREATE")
                && minecraft.screen instanceof GuildCreateScreen
                && GuildClientData.guild() != null) {
            minecraft.setScreen(new GuildScreen());
        }
        if (payload.success() && (payload.action().equals("LEAVE") || payload.action().equals("DISBAND"))
                && minecraft.screen instanceof GuildSettingsScreen) {
            minecraft.setScreen(new GuildScreen());
        }
    }

    public static void handleOpen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof GuildScreen)) {
            minecraft.setScreen(new GuildScreen());
        }
    }
}
