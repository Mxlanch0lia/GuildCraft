package dev.guildcraft.guild;

import dev.guildcraft.GuildCraft;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class GuildAvatars {
    public static final String DEFAULT_ID = "sword";

    public record Emblem(String id) {
        public ResourceLocation texture() {
            return ResourceLocation.fromNamespaceAndPath(
                    GuildCraft.MODID, "textures/guild/emblem/" + id + ".png");
        }

        public Component displayName() {
            return Component.translatable("guildcraft.emblem." + id);
        }
    }

    private static final List<Emblem> EMBLEMS = List.of(
            new Emblem("sword"),
            new Emblem("shield"),
            new Emblem("axe"),
            new Emblem("bow"),
            new Emblem("trident"),
            new Emblem("crown"),
            new Emblem("skull"),
            new Emblem("flame"),
            new Emblem("gem"),
            new Emblem("star"),
            new Emblem("leaf"),
            new Emblem("anchor")
    );

    private GuildAvatars() {
    }

    public static List<Emblem> all() {
        return EMBLEMS;
    }

    public static boolean isValid(String id) {
        return byId(id).isPresent();
    }

    public static Optional<Emblem> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String key = id.toLowerCase(Locale.ROOT);
        return EMBLEMS.stream().filter(emblem -> emblem.id().equals(key)).findFirst();
    }

    public static String normalize(String id) {
        return byId(id).map(Emblem::id).orElse(DEFAULT_ID);
    }

    public static ResourceLocation texture(String id) {
        return byId(id).orElse(EMBLEMS.get(0)).texture();
    }
}
