package dev.guildcraft.network;

import dev.guildcraft.GuildCraft;
import dev.guildcraft.guild.ActionResult;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record GuildResultPayload(boolean success, String key, List<String> args,
                                 String action) implements CustomPacketPayload {
    public static final Type<GuildResultPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuildCraft.MODID, "result"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildResultPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public GuildResultPayload decode(RegistryFriendlyByteBuf buf) {
                    CompoundTag tag = buf.readNbt();
                    if (tag == null) {
                        return new GuildResultPayload(false, "guildcraft.error.generic", List.of(), "UNKNOWN");
                    }
                    List<String> args = new ArrayList<>();
                    ListTag list = tag.getList("args", Tag.TAG_STRING);
                    for (int i = 0; i < list.size(); i++) {
                        args.add(list.getString(i));
                    }
                    return new GuildResultPayload(
                            tag.getBoolean("success"),
                            tag.getString("key"),
                            args,
                            tag.getString("action"));
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, GuildResultPayload payload) {
                    CompoundTag tag = new CompoundTag();
                    tag.putBoolean("success", payload.success);
                    tag.putString("key", payload.key);
                    tag.putString("action", payload.action);
                    ListTag args = new ListTag();
                    for (String arg : payload.args) {
                        args.add(net.minecraft.nbt.StringTag.valueOf(arg));
                    }
                    tag.put("args", args);
                    buf.writeNbt(tag);
                }
            };

    public GuildResultPayload {
        args = List.copyOf(args);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static GuildResultPayload from(ActionResult result, String action) {
        List<String> args = new ArrayList<>();
        for (Object arg : result.args()) {
            args.add(String.valueOf(arg));
        }
        return new GuildResultPayload(result.success(), result.key(), args, action);
    }
}
