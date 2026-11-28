package dev.guildcraft;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue MAX_MEMBERS_BASE;
    public static final ModConfigSpec.IntValue INVITE_EXPIRE_MINUTES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Guild size").push("guilds");
        MAX_MEMBERS_BASE = builder
                .comment("Maximum number of members in a guild.")
                .defineInRange("maxMembersBase", 10, 2, 100);
        builder.pop();

        builder.comment("Invitations").push("interaction");
        INVITE_EXPIRE_MINUTES = builder
                .comment("Minutes before a guild invitation expires.")
                .defineInRange("inviteExpireMinutes", 5, 1, 1440);
        builder.pop();

        SPEC = builder.build();
    }

    private Config() {
    }
}
