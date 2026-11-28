package dev.guildcraft.network;

import dev.guildcraft.GuildCraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record OpenGuildScreenPayload() implements CustomPacketPayload {
    public static final Type<OpenGuildScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuildCraft.MODID, "open_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuildScreenPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenGuildScreenPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
