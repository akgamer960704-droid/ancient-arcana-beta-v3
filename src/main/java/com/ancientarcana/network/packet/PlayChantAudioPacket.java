package com.ancientarcana.network.packet;

import com.ancientarcana.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayChantAudioPacket {
    private final int entityId;
    private final ResourceLocation soundId;
    private final float volume;
    private final boolean stopOnly;
    private final boolean startAmbientBg;

    public PlayChantAudioPacket(int entityId, ResourceLocation soundId, float volume, boolean stopOnly, boolean startAmbientBg) {
        this.entityId = entityId;
        this.soundId = soundId;
        this.volume = volume;
        this.stopOnly = stopOnly;
        this.startAmbientBg = startAmbientBg;
    }

    public static PlayChantAudioPacket play(int entityId, ResourceLocation soundId, float volume) {
        return new PlayChantAudioPacket(entityId, soundId, volume, false, false);
    }

    public static PlayChantAudioPacket playWithAmbient(int entityId, ResourceLocation soundId, float volume) {
        return new PlayChantAudioPacket(entityId, soundId, volume, false, true);
    }

    public static PlayChantAudioPacket stop(int entityId) {
        return new PlayChantAudioPacket(entityId, new ResourceLocation("ancient_arcana", "none"), 0.0F, true, false);
    }

    public static void encode(PlayChantAudioPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeResourceLocation(msg.soundId);
        buf.writeFloat(msg.volume);
        buf.writeBoolean(msg.stopOnly);
        buf.writeBoolean(msg.startAmbientBg);
    }

    public static PlayChantAudioPacket decode(FriendlyByteBuf buf) {
        return new PlayChantAudioPacket(
                buf.readInt(),
                buf.readResourceLocation(),
                buf.readFloat(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    public static void handle(PlayChantAudioPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandler.handleChantAudio(msg.entityId, msg.soundId, msg.volume, msg.stopOnly, msg.startAmbientBg))
        );
        ctx.get().setPacketHandled(true);
    }
}
