package dev.guildcraft.client;

import dev.guildcraft.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class GuildSounds {
    private static long lastClickAt;

    private GuildSounds() {
    }

    // The sounds and levels of the IsoMap minimap at its default volume, so both mods sound like one.
    private static long lastHoverAt;

    public static void open() {
        play(ModSounds.UI_OPEN.get(), 0.6F, 1.0F);
    }

    public static void close() {
        play(ModSounds.UI_CLOSE.get(), 0.6F, 1.0F);
    }

    public static void click() {
        long now = System.currentTimeMillis();
        if (now - lastClickAt < 40L) {
            return;
        }
        lastClickAt = now;
        play(ModSounds.UI_CLICK.get(), 0.54F, 1.0F);
    }

    /** Pointing at a control. Rate-limited, so sweeping over a row of buttons is not a rattle. */
    public static void hover() {
        long now = System.currentTimeMillis();
        if (now - lastHoverAt < 90L) {
            return;
        }
        lastHoverAt = now;
        play(ModSounds.UI_HOVER.get(), 0.27F, 1.0F);
    }

    public static void success() {
        play(ModSounds.UI_SUCCESS.get(), 0.6F, 1.0F);
    }

    public static void error() {
        play(ModSounds.UI_ERROR.get(), 0.6F, 1.0F);
    }

    private static void play(SoundEvent event, float volume, float pitch) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getSoundManager() != null) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
        }
    }
}
