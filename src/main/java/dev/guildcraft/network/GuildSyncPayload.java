package dev.guildcraft.network;

import dev.guildcraft.GuildCraft;
import dev.guildcraft.guild.GuildRank;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record GuildSyncPayload(@Nullable GuildView guild,
                               List<MemberView> members,
                               List<InviteView> invites,
                               List<GuildSummary> publicGuilds) implements CustomPacketPayload {
    public static final Type<GuildSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(GuildCraft.MODID, "sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuildSyncPayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public GuildSyncPayload decode(RegistryFriendlyByteBuf buf) {
                    CompoundTag tag = buf.readNbt();
                    return tag == null ? empty() : fromTag(tag);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, GuildSyncPayload payload) {
                    buf.writeNbt(payload.toTag());
                }
            };

    public GuildSyncPayload {
        members = List.copyOf(members);
        invites = List.copyOf(invites);
        publicGuilds = List.copyOf(publicGuilds);
    }

    public static GuildSyncPayload empty() {
        return new GuildSyncPayload(null, List.of(), List.of(), List.of());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public CompoundTag toTag() {
        CompoundTag root = new CompoundTag();
        if (guild != null) {
            root.put("guild", guild.toTag());
        }

        ListTag memberList = new ListTag();
        for (MemberView member : members) {
            memberList.add(member.toTag());
        }
        root.put("members", memberList);

        ListTag inviteList = new ListTag();
        for (InviteView invite : invites) {
            inviteList.add(invite.toTag());
        }
        root.put("invites", inviteList);

        ListTag publicList = new ListTag();
        for (GuildSummary summary : publicGuilds) {
            publicList.add(summary.toTag());
        }
        root.put("publicGuilds", publicList);
        return root;
    }

    public static GuildSyncPayload fromTag(CompoundTag root) {
        GuildView guild = root.contains("guild", Tag.TAG_COMPOUND) ? GuildView.fromTag(root.getCompound("guild")) : null;
        List<MemberView> members = new ArrayList<>();
        ListTag memberList = root.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < memberList.size(); i++) {
            members.add(MemberView.fromTag(memberList.getCompound(i)));
        }
        List<InviteView> invites = new ArrayList<>();
        ListTag inviteList = root.getList("invites", Tag.TAG_COMPOUND);
        for (int i = 0; i < inviteList.size(); i++) {
            invites.add(InviteView.fromTag(inviteList.getCompound(i)));
        }
        List<GuildSummary> publicGuilds = new ArrayList<>();
        ListTag publicList = root.getList("publicGuilds", Tag.TAG_COMPOUND);
        for (int i = 0; i < publicList.size(); i++) {
            publicGuilds.add(GuildSummary.fromTag(publicList.getCompound(i)));
        }
        return new GuildSyncPayload(guild, members, invites, publicGuilds);
    }

    public record GuildView(UUID id, String name, String tag, String description, String motd,
                            String avatar, int color, boolean open, boolean friendlyFire,
                            UUID leader, GuildRank selfRank, int memberCount, int maxMembers,
                            long createdAt, long kills) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.putString("name", name);
            tag.putString("tag", this.tag);
            tag.putString("description", description);
            tag.putString("motd", motd);
            tag.putString("avatar", avatar);
            tag.putInt("color", color);
            tag.putBoolean("open", open);
            tag.putBoolean("friendlyFire", friendlyFire);
            tag.putUUID("leader", leader);
            tag.putString("selfRank", selfRank.name());
            tag.putInt("memberCount", memberCount);
            tag.putInt("maxMembers", maxMembers);
            tag.putLong("createdAt", createdAt);
            tag.putLong("kills", kills);
            return tag;
        }

        public static GuildView fromTag(CompoundTag tag) {
            return new GuildView(
                    tag.getUUID("id"),
                    tag.getString("name"),
                    tag.getString("tag"),
                    tag.getString("description"),
                    tag.getString("motd"),
                    tag.getString("avatar"),
                    tag.getInt("color"),
                    tag.getBoolean("open"),
                    tag.getBoolean("friendlyFire"),
                    tag.getUUID("leader"),
                    GuildRank.byName(tag.getString("selfRank")),
                    tag.getInt("memberCount"),
                    tag.getInt("maxMembers"),
                    tag.getLong("createdAt"),
                    tag.getLong("kills"));
        }
    }

    public record MemberView(UUID uuid, String name, GuildRank rank, boolean online,
                             long contribution, long joinedAt) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("uuid", uuid);
            tag.putString("name", name);
            tag.putString("rank", rank.name());
            tag.putBoolean("online", online);
            tag.putLong("contribution", contribution);
            tag.putLong("joinedAt", joinedAt);
            return tag;
        }

        public static MemberView fromTag(CompoundTag tag) {
            return new MemberView(
                    tag.getUUID("uuid"),
                    tag.getString("name"),
                    GuildRank.byName(tag.getString("rank")),
                    tag.getBoolean("online"),
                    tag.getLong("contribution"),
                    tag.getLong("joinedAt"));
        }
    }

    public record InviteView(UUID guildId, String guildName, String guildTag, String avatar,
                             int color, String invitedBy, long expiresAt) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("guildId", guildId);
            tag.putString("guildName", guildName);
            tag.putString("guildTag", guildTag);
            tag.putString("avatar", avatar);
            tag.putInt("color", color);
            tag.putString("invitedBy", invitedBy);
            tag.putLong("expiresAt", expiresAt);
            return tag;
        }

        public static InviteView fromTag(CompoundTag tag) {
            return new InviteView(
                    tag.getUUID("guildId"),
                    tag.getString("guildName"),
                    tag.getString("guildTag"),
                    tag.getString("avatar"),
                    tag.getInt("color"),
                    tag.getString("invitedBy"),
                    tag.getLong("expiresAt"));
        }
    }

    public record GuildSummary(UUID id, String name, String tag, String description, String avatar,
                               int color, int members, int maxMembers, boolean open) {
        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putUUID("id", id);
            tag.putString("name", name);
            tag.putString("tag", this.tag);
            tag.putString("description", description);
            tag.putString("avatar", avatar);
            tag.putInt("color", color);
            tag.putInt("members", members);
            tag.putInt("maxMembers", maxMembers);
            tag.putBoolean("open", open);
            return tag;
        }

        public static GuildSummary fromTag(CompoundTag tag) {
            return new GuildSummary(
                    tag.getUUID("id"),
                    tag.getString("name"),
                    tag.getString("tag"),
                    tag.getString("description"),
                    tag.getString("avatar"),
                    tag.getInt("color"),
                    tag.getInt("members"),
                    tag.getInt("maxMembers"),
                    tag.getBoolean("open"));
        }
    }
}
