package dev.guildcraft.guild;

import java.util.Locale;

public enum GuildRank {
    MEMBER(0),
    OFFICER(1),
    LEADER(2);

    private final int weight;

    GuildRank(int weight) {
        this.weight = weight;
    }

    public int weight() {
        return weight;
    }

    public boolean atLeast(GuildRank other) {
        return weight >= other.weight;
    }

    public String translationKey() {
        return "guildcraft.rank." + name().toLowerCase(Locale.ROOT);
    }

    public static GuildRank byName(String name) {
        if (name == null) {
            return MEMBER;
        }
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return MEMBER;
        }
    }
}
