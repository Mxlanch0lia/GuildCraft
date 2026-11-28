package dev.guildcraft.network;

import dev.guildcraft.GuildCraft;
import java.util.Locale;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record GuildActionPayload(Action action, CompoundTag data) implements CustomPacketPayload {
    public static final Type<GuildActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuildCraft.MODID, "action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildActionPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public GuildActionPayload decode(RegistryFriendlyByteBuf buf) {
                    CompoundTag tag = buf.readNbt();
                    if (tag == null) {
                        return simple(Action.REQUEST_SYNC);
                    }
                    return new GuildActionPayload(Action.byName(tag.getString("action")), tag);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, GuildActionPayload payload) {
                    CompoundTag tag = payload.data.copy();
                    tag.putString("action", payload.action.name());
                    buf.writeNbt(tag);
                }
            };

    public GuildActionPayload {
        data = data.copy();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public String text(String key) {
        return data.getString(key);
    }

    public int number(String key) {
        return data.getInt(key);
    }

    public boolean flag(String key) {
        return data.getBoolean(key);
    }

    @Nullable
    public UUID target() {
        return data.hasUUID("target") ? data.getUUID("target") : null;
    }

    public static GuildActionPayload simple(Action action) {
        return new GuildActionPayload(action, new CompoundTag());
    }

    public static GuildActionPayload create(String name, String tag, String description, int color, String avatar) {
        CompoundTag data = new CompoundTag();
        data.putString("name", name);
        data.putString("tag", tag);
        data.putString("description", description);
        data.putInt("color", color);
        data.putString("avatar", avatar);
        return new GuildActionPayload(Action.CREATE, data);
    }

    public static GuildActionPayload saveSettings(String name, String tag, String description, String motd,
                                                  int color, String avatar, boolean open, boolean friendlyFire) {
        CompoundTag data = new CompoundTag();
        data.putString("name", name);
        data.putString("tag", tag);
        data.putString("description", description);
        data.putString("motd", motd);
        data.putInt("color", color);
        data.putString("avatar", avatar);
        data.putBoolean("open", open);
        data.putBoolean("friendlyFire", friendlyFire);
        return new GuildActionPayload(Action.SAVE_SETTINGS, data);
    }

    public static GuildActionPayload invite(String playerName) {
        CompoundTag data = new CompoundTag();
        data.putString("player", playerName);
        return new GuildActionPayload(Action.INVITE, data);
    }

    public static GuildActionPayload target(Action action, UUID target) {
        CompoundTag data = new CompoundTag();
        data.putUUID("target", target);
        return new GuildActionPayload(action, data);
    }

    public enum Action {
        REQUEST_SYNC,
        CREATE,
        SAVE_SETTINGS,
        INVITE,
        ACCEPT_INVITE,
        DECLINE_INVITE,
        JOIN_PUBLIC,
        KICK,
        PROMOTE,
        DEMOTE,
        TRANSFER,
        LEAVE,
        DISBAND;

        public static Action byName(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ROOT));
            } catch (Exception ignored) {
                return REQUEST_SYNC;
            }
        }
    }
}
