package dev.guildcraft;

import com.mojang.logging.LogUtils;
import dev.guildcraft.sound.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(GuildCraft.MODID)
public final class GuildCraft {
    public static final String MODID = "guildcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GuildCraft(IEventBus modEventBus, ModContainer modContainer) {
        ModSounds.SOUNDS.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("GuildCraft loaded - build a guild, watch each other's backs.");
    }
}
