package dev.guildcraft.guild;

import dev.guildcraft.Config;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class Guild {
    private final UUID id;
    private String name;
    private String tag;
    private String description;
    private String motd;
    private String avatar;
    private int color;
    private boolean open;
    private boolean friendlyFire;
    private UUID leader;
    private long createdAt;
    private long kills;
    private final Map<UUID, GuildMember> members = new LinkedHashMap<>();
    private final Map<UUID, GuildInvite> invites = new LinkedHashMap<>();

    public Guild(UUID id, String name, String tag, int color, String avatar, String description,
                 boolean open, boolean friendlyFire, long createdAt) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.color = color;
        this.avatar = avatar;
        this.description = description;
        this.motd = "";
        this.open = open;
        this.friendlyFire = friendlyFire;
        this.createdAt = createdAt;
    }

    private Guild(UUID id) {
        this.id = id;
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public void name(String name) {
        this.name = name;
    }

    public String tag() {
        return tag;
    }

    public void tag(String tag) {
        this.tag = tag;
    }

    public String description() {
        return description;
    }

    public void description(String description) {
        this.description = description;
    }

    public String motd() {
        return motd;
    }

    public void motd(String motd) {
        this.motd = motd;
    }

    public String avatar() {
        return avatar;
    }

    public void avatar(String avatar) {
        this.avatar = avatar;
    }

    public int color() {
        return color;
    }

    public void color(int color) {
        this.color = color;
    }

    public boolean open() {
        return open;
    }

    public void open(boolean open) {
        this.open = open;
    }

    public boolean friendlyFire() {
        return friendlyFire;
    }

    public void friendlyFire(boolean friendlyFire) {
        this.friendlyFire = friendlyFire;
    }

    public UUID leader() {
        return leader;
    }

    public void leader(UUID leader) {
        this.leader = leader;
    }

    public long createdAt() {
        return createdAt;
    }

    public long kills() {
        return kills;
    }

    public void addKill() {
        this.kills++;
    }

    public int maxMembers() {
        return Config.MAX_MEMBERS_BASE.get();
    }

    public Collection<GuildMember> members() {
        return members.values();
    }

    public List<GuildMember> sortedMembers() {
        List<GuildMember> list = new ArrayList<>(members.values());
        list.sort((a, b) -> {
            if (a.rank() != b.rank()) {
                return Integer.compare(b.rank().weight(), a.rank().weight());
            }
            int byContribution = Long.compare(b.contribution(), a.contribution());
            if (byContribution != 0) {
                return byContribution;
            }
            return a.name().compareToIgnoreCase(b.name());
        });
        return list;
    }

    public Optional<GuildMember> member(UUID uuid) {
        return Optional.ofNullable(members.get(uuid));
    }

    public GuildMember memberOrThrow(UUID uuid) {
        GuildMember member = members.get(uuid);
        if (member == null) {
            throw new IllegalStateException("Player " + uuid + " is not in guild " + name);
        }
        return member;
    }

    public boolean isMember(UUID uuid) {
        return members.containsKey(uuid);
    }

    public GuildRank rankOf(UUID uuid) {
        GuildMember member = members.get(uuid);
        return member == null ? GuildRank.MEMBER : member.rank();
    }

    public boolean isLeader(UUID uuid) {
        return uuid.equals(leader);
    }

    public void addMember(UUID uuid, String name, GuildRank rank, long now) {
        members.put(uuid, new GuildMember(uuid, name, rank, now));
        if (rank == GuildRank.LEADER) {
            leader = uuid;
        }
        invites.remove(uuid);
    }

    public void removeMember(UUID uuid) {
        members.remove(uuid);
        invites.remove(uuid);
    }

    public int memberCount() {
        return members.size();
    }

    public Map<UUID, GuildInvite> invites() {
        return invites;
    }

    public Optional<GuildInvite> invite(UUID uuid) {
        return Optional.ofNullable(invites.get(uuid));
    }

    public boolean hasValidInvite(UUID uuid, long now) {
        GuildInvite invite = invites.get(uuid);
        return invite != null && !invite.isExpired(now);
    }

    public void addInvite(UUID uuid, long expiresAt, String invitedBy) {
        invites.put(uuid, new GuildInvite(uuid, expiresAt, invitedBy));
    }

    public void removeInvite(UUID uuid) {
        invites.remove(uuid);
    }

    public int removeExpiredInvites(long now) {
        int before = invites.size();
        invites.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
        return before - invites.size();
    }

    public CompoundTag save() {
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
        if (leader != null) {
            tag.putUUID("leader", leader);
        }
        tag.putLong("createdAt", createdAt);
        tag.putLong("kills", kills);

        ListTag memberList = new ListTag();
        for (GuildMember member : members.values()) {
            memberList.add(member.save());
        }
        tag.put("members", memberList);

        ListTag inviteList = new ListTag();
        for (GuildInvite invite : invites.values()) {
            inviteList.add(invite.save());
        }
        tag.put("invites", inviteList);
        return tag;
    }

    public static Guild load(CompoundTag tag) {
        Guild guild = new Guild(tag.getUUID("id"));
        guild.name = tag.getString("name");
        guild.tag = tag.getString("tag");
        guild.description = tag.getString("description");
        guild.motd = tag.getString("motd");
        guild.avatar = tag.getString("avatar");
        guild.color = tag.getInt("color");
        guild.open = tag.getBoolean("open");
        guild.friendlyFire = tag.getBoolean("friendlyFire");
        guild.leader = tag.getUUID("leader");
        guild.createdAt = tag.getLong("createdAt");
        guild.kills = Math.max(0L, tag.getLong("kills"));

        ListTag memberList = tag.getList("members", Tag.TAG_COMPOUND);
        for (int i = 0; i < memberList.size(); i++) {
            CompoundTag memberTag = memberList.getCompound(i);
            GuildMember member = GuildMember.load(memberTag);
            guild.members.put(member.uuid(), member);
        }

        ListTag inviteList = tag.getList("invites", Tag.TAG_COMPOUND);
        for (int i = 0; i < inviteList.size(); i++) {
            GuildInvite invite = GuildInvite.load(inviteList.getCompound(i));
            guild.invites.put(invite.target(), invite);
        }

        if (guild.avatar == null || guild.avatar.isBlank()) {
            guild.avatar = GuildAvatars.DEFAULT_ID;
        }
        if (guild.leader == null) {
            guild.members.values().stream()
                    .filter(member -> member.rank() == GuildRank.LEADER)
                    .findFirst()
                    .ifPresent(member -> guild.leader = member.uuid());
        }
        return guild;
    }
}


