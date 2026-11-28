package dev.guildcraft.sound;

import dev.guildcraft.GuildCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, GuildCraft.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> UI_OPEN = register("open");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_CLOSE = register("close");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_CLICK = register("click");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_HOVER = register("hover");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_SUCCESS = register("success");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_ERROR = register("error");

    private ModSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(GuildCraft.MODID, name)));
    }
}
