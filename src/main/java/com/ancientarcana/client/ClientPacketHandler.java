package com.ancientarcana.client;

import com.ancientarcana.client.audio.AncientChantAudioManager;
import com.ancientarcana.client.camera.AncientCinematicCamera;
import com.ancientarcana.data.VoiceProfile;
import com.ancientarcana.network.packet.SyncCinematicCameraPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class ClientPacketHandler {

    public static void handleSyncVoice(VoiceProfile profile) {
        ClientAncientState.setVoiceProfile(profile);
    }

    public static void handleRitualLock(boolean locked, double x, double y, double z) {
        ClientAncientState.setRitualLocked(locked, x, y, z);
        if (locked) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        }
    }

    public static void handleChantAudio(int entityId, ResourceLocation soundId, float volume, boolean stopOnly, boolean startAmbientBg) {
        if (stopOnly) {
            AncientChantAudioManager.stopForEntity(entityId);
        } else {
            AncientChantAudioManager.playForEntity(entityId, soundId, volume, startAmbientBg);
        }
    }

    public static void handleSyncForgeState(
            boolean active,
            boolean readyToClaim,
            int ticksRemaining,
            int totalTicks,
            String label,
            @Nullable ResourceLocation firstIcon,
            @Nullable ResourceLocation secondIcon) {
        ClientAncientState.updateForgeState(active, readyToClaim, ticksRemaining, totalTicks, label, firstIcon, secondIcon);
        AncientChantAudioManager.syncForgemasterMusic(active && !readyToClaim && ticksRemaining > 0);
    }

    public static void handleCinematicCamera(int action, int targetEntityId, int durationTicks) {
        if (action == SyncCinematicCameraPacket.ACTION_START) {
            AncientCinematicCamera.start(targetEntityId, durationTicks);
        } else if (action == SyncCinematicCameraPacket.ACTION_IMPACT) {
            AncientCinematicCamera.triggerImpact();
        } else {
            AncientCinematicCamera.stop();
        }
    }
}
