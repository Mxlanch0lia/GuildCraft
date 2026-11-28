package dev.guildcraft.guild;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public final class GuildMember {
    private final UUID uuid;
    private String name;
    private GuildRank rank;
    private long joinedAt;
    private long contribution;

    public GuildMember(UUID uuid, String name, GuildRank rank, long joinedAt) {
        this.uuid = uuid;
        this.name = name;
        this.rank = rank;
        this.joinedAt = joinedAt;
    }

    public UUID uuid() {
        return uuid;
    }

    public String name() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public GuildRank rank() {
        return rank;
    }

    public void setRank(GuildRank rank) {
        this.rank = rank;
    }

    public long joinedAt() {
        return joinedAt;
    }

    public long contribution() {
        return contribution;
    }

    public void addContribution(long amount) {
        this.contribution = Math.max(0L, this.contribution + amount);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("uuid", uuid);
        tag.putString("name", name);
        tag.putString("rank", rank.name());
        tag.putLong("joinedAt", joinedAt);
        tag.putLong("contribution", contribution);
        return tag;
    }

    public static GuildMember load(CompoundTag tag) {
        UUID uuid = tag.getUUID("uuid");
        GuildMember member = new GuildMember(
                uuid,
                tag.getString("name"),
                GuildRank.byName(tag.getString("rank")),
                tag.getLong("joinedAt"));
        member.contribution = Math.max(0L, tag.getLong("contribution"));
        return member;
    }
}
