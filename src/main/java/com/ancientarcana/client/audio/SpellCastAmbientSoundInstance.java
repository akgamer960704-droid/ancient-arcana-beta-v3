package com.ancientarcana.client.audio;

import com.ancientarcana.registry.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/**
 * Low-volume atmospheric background music (spell_cast_bg.ogg) played during Ancient spell casting.
 * Capped softly at 0.26F so the voice chant and spell effects stay crystal clear on top.
 */
public class SpellCastAmbientSoundInstance extends AbstractTickableSoundInstance {
    private static final float TARGET_VOLUME = 0.26F;
    private static final float FADE_IN_STEP = 0.015F;
    private static final float FADE_OUT_STEP = 0.025F;

    private final Entity caster;
    private boolean fadingOut = false;

    public SpellCastAmbientSoundInstance(Entity caster) {
        super(ModSounds.SPELL_CAST_AMBIENT.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.caster = caster;
        this.looping = false;
        this.delay = 0;
        this.volume = 0.01F;
        this.pitch = 1.0F;
        this.x = caster.getX();
        this.y = caster.getY() + 1.2D;
        this.z = caster.getZ();
        this.attenuation = Attenuation.LINEAR;
    }

    @Override
    public void tick() {
        if (this.caster == null || this.caster.isRemoved() || !this.caster.isAlive()) {
            this.fadingOut = true;
        } else {
            this.x = this.caster.getX();
            this.y = this.caster.getY() + 1.2D;
            this.z = this.caster.getZ();
        }

        if (this.fadingOut) {
            this.volume = Math.max(0.0F, this.volume - FADE_OUT_STEP);
            if (this.volume <= 0.005F) {
                this.stop();
            }
        } else if (this.volume < TARGET_VOLUME) {
            this.volume = Math.min(TARGET_VOLUME, this.volume + FADE_IN_STEP);
        }
    }

    public void beginFadeOut() {
        this.fadingOut = true;
    }

    public void forceStop() {
        this.stop();
    }
}
