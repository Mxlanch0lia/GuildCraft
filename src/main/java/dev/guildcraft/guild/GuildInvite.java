package dev.guildcraft.guild;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;

public record GuildInvite(UUID target, long expiresAt, String invitedBy) {
    public boolean isExpired(long now) {
        return now >= expiresAt;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("target", target);
        tag.putLong("expiresAt", expiresAt);
        tag.putString("invitedBy", invitedBy);
        return tag;
    }

    public static GuildInvite load(CompoundTag tag) {
        return new GuildInvite(
                tag.getUUID("target"),
                tag.getLong("expiresAt"),
                tag.getString("invitedBy"));
    }
}
