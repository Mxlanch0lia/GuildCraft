package dev.guildcraft.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Settings of this client only, editable from the mod list (Mods → GuildCraft → Config). */
public final class ClientConfig {
    public static final ModConfigSpec SPEC;

    /** true: players under their guild's heading; false: one alphabetical list, like vanilla. */
    public static final ModConfigSpec.BooleanValue GROUP_TAB_BY_GUILD;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("tab");
        GROUP_TAB_BY_GUILD = builder
                .comment("Show players under their guild in the player list (Tab). Off: one alphabetical list.")
                .translation("guildcraft.configuration.groupTabByGuild")
                .define("groupByGuild", true);
        builder.pop();
        SPEC = builder.build();
    }

    private ClientConfig() {
    }
}
