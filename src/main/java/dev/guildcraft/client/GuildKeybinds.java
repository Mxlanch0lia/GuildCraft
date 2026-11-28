package dev.guildcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.guildcraft.GuildCraft;
import dev.guildcraft.client.ui.GuildScreen;
import dev.guildcraft.network.GuildActionPayload;
import dev.guildcraft.network.GuildNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class GuildKeybinds {
    public static final KeyMapping OPEN_GUILD = new KeyMapping(
            "key.guildcraft.open",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.categories.guildcraft");

    private GuildKeybinds() {
    }

    @EventBusSubscriber(modid = GuildCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_GUILD);
        }
    }

    @EventBusSubscriber(modid = GuildCraft.MODID, value = Dist.CLIENT)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void clientTick(ClientTickEvent.Post event) {
            Minecraft minecraft = Minecraft.getInstance();
            while (OPEN_GUILD.consumeClick()) {
                if (minecraft.screen == null && minecraft.player != null) {
                    GuildNetwork.sendToServer(GuildActionPayload.simple(
                            GuildActionPayload.Action.REQUEST_SYNC));
                    minecraft.setScreen(new GuildScreen());
                }
            }
        }
    }
}
