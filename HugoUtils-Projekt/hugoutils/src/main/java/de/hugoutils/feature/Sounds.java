package de.hugoutils.feature;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Plays UI sounds; accepts both a SoundEvent and a Holder of one, whichever the game version uses. */
final class Sounds {
    private Sounds() {
    }

    static void pling(float volume) {
        play(SoundEvents.NOTE_BLOCK_PLING, 1.0f, volume);
    }

    static void bass(float volume) {
        play(SoundEvents.NOTE_BLOCK_BASS, 1.0f, volume);
    }

    private static void play(Object sound, float pitch, float volume) {
        SoundEvent event = sound instanceof Holder<?> holder ? (SoundEvent) holder.value() : (SoundEvent) sound;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
}
