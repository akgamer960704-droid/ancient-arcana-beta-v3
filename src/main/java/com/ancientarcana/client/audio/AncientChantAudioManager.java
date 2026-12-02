package com.ancientarcana.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AncientChantAudioManager {
    private static final Map<Integer, EntityChantSoundInstance> ACTIVE_CHANTS = new ConcurrentHashMap<>();
    private static final Map<Integer, SpellCastAmbientSoundInstance> ACTIVE_CAST_BG = new ConcurrentHashMap<>();
    private static ForgemasterAmbientSoundInstance activeForgeMusic = null;

    /**
     * Plays a voice chant or spell-name clip on the entity.
     * When startAmbientBg is true, also fades in spell_cast_bg.ogg gently behind the chant (0.26F max volume).
     * When startAmbientBg is false, preserves any already-playing cast ambient music until stopForEntity is called.
     */
    public static void playForEntity(int entityId, ResourceLocation soundId, float volume, boolean startAmbientBg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity == null) {
            return;
        }
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(soundId);
        if (sound == null) {
            return;
        }

        // Stop only previous voice line on this entity (keep ambient music alive if transitioning chant -> spell name)
        EntityChantSoundInstance previousVoice = ACTIVE_CHANTS.remove(entityId);
        if (previousVoice != null) {
            previousVoice.forceStop();
            mc.getSoundManager().stop(previousVoice);
        }

        EntityChantSoundInstance voiceInst = new EntityChantSoundInstance(sound, entity, volume);
        ACTIVE_CHANTS.put(entityId, voiceInst);
        mc.getSoundManager().play(voiceInst);

        if (startAmbientBg) {
            startCastAmbientForEntity(entityId);
        }
    }

    public static void playForEntity(int entityId, ResourceLocation soundId, float volume) {
        playForEntity(entityId, soundId, volume, false);
    }

    public static void startCastAmbientForEntity(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(entityId);
        if (entity == null) {
            return;
        }
        SpellCastAmbientSoundInstance existing = ACTIVE_CAST_BG.get(entityId);
        if (existing != null && mc.getSoundManager().isActive(existing)) {
            return;
        }
        if (existing != null) {
            existing.forceStop();
            mc.getSoundManager().stop(existing);
        }
        mc.getMusicManager().stopPlaying();
        SpellCastAmbientSoundInstance bgInst = new SpellCastAmbientSoundInstance(entity);
        ACTIVE_CAST_BG.put(entityId, bgInst);
        mc.getSoundManager().play(bgInst);
    }

    public static void stopForEntity(int entityId) {
        SoundManager sm = Minecraft.getInstance().getSoundManager();
        EntityChantSoundInstance previousVoice = ACTIVE_CHANTS.remove(entityId);
        if (previousVoice != null) {
            previousVoice.forceStop();
            sm.stop(previousVoice);
        }
        SpellCastAmbientSoundInstance previousBg = ACTIVE_CAST_BG.remove(entityId);
        if (previousBg != null) {
            previousBg.beginFadeOut();
        }
    }

    public static void syncForgemasterMusic(boolean active) {
        Minecraft mc = Minecraft.getInstance();
        SoundManager soundManager = mc.getSoundManager();
        if (active) {
            if (activeForgeMusic == null || !soundManager.isActive(activeForgeMusic)) {
                mc.getMusicManager().stopPlaying();
                activeForgeMusic = new ForgemasterAmbientSoundInstance();
                soundManager.play(activeForgeMusic);
            }
        } else if (activeForgeMusic != null) {
            activeForgeMusic.beginFadeOut();
            activeForgeMusic = null;
        }
    }

    public static void stopAll() {
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();
        for (EntityChantSoundInstance inst : ACTIVE_CHANTS.values()) {
            inst.forceStop();
            soundManager.stop(inst);
        }
        ACTIVE_CHANTS.clear();
        for (SpellCastAmbientSoundInstance bg : ACTIVE_CAST_BG.values()) {
            bg.forceStop();
            soundManager.stop(bg);
        }
        ACTIVE_CAST_BG.clear();
        if (activeForgeMusic != null) {
            soundManager.stop(activeForgeMusic);
            activeForgeMusic = null;
        }
    }
}
