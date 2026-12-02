package com.ancientarcana.client.camera;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Native opt-in cinematic camera controller (automatically toggles F1 HUD hide and restores it cleanly).
 * Activated ONLY by spells explicitly opted in via IAncientSpell.usesCinematicCamera() (starting with Disintegration).
 */
public class AncientCinematicCamera {
    private static boolean active = false;
    private static int targetEntityId = -1;
    private static int totalTicks = 640;
    private static int elapsedTicks = 0;
    private static boolean impactPhase = false;
    private static int impactTicks = 0;
    private static boolean savedHideGui = false;
    private static boolean savedHudStateValid = false;

    public static void start(int targetId, int durationTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (!savedHudStateValid) {
            savedHideGui = mc.options.hideGui;
            savedHudStateValid = true;
        }
        mc.options.hideGui = true; // Native F1 HUD hide
        active = true;
        targetEntityId = targetId;
        totalTicks = Math.max(20, durationTicks);
        elapsedTicks = 0;
        impactPhase = false;
        impactTicks = 0;
    }

    public static void triggerImpact() {
        if (!active) {
            return;
        }
        impactPhase = true;
        impactTicks = 0;
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (savedHudStateValid) {
            mc.options.hideGui = savedHideGui;
            savedHudStateValid = false;
        }
        active = false;
        targetEntityId = -1;
        elapsedTicks = 0;
        impactPhase = false;
        impactTicks = 0;
    }

    public static boolean isActive() {
        return active;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !mc.player.isAlive()) {
            stop();
            return;
        }
        if (impactPhase) {
            impactTicks++;
            if (impactTicks >= 64) { // 3.2s impact showcase finishes -> cleanly restore camera & HUD
                stop();
            }
        } else {
            elapsedTicks++;
            if (elapsedTicks > totalTicks + 80) {
                stop();
            }
        }
    }

    public record CameraTransform(Vec3 position, float yRot, float xRot) {}

    public static CameraTransform computeTransform(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Entity player = mc.player;
        if (player == null || mc.level == null) {
            return null;
        }
        Vec3 casterPos = player.getPosition(partialTick).add(0.0D, 1.4D, 0.0D);
        Entity target = targetEntityId >= 0 ? mc.level.getEntity(targetEntityId) : null;
        Vec3 focusPos = (target != null && !target.isRemoved())
                ? target.getPosition(partialTick).add(0.0D, target.getBbHeight() * 0.55D, 0.0D)
                : casterPos.add(player.getViewVector(partialTick).scale(7.0D));

        Vec3 camPos;
        Vec3 lookAt;

        if (impactPhase) {
            float t = Math.min(1.0F, (impactTicks + partialTick) / 62.0F);
            // Dramatic wide pull-back looking straight into the crimson-gold-white pillar collapse
            double angle = Math.atan2(casterPos.z - focusPos.z, casterPos.x - focusPos.x) + 0.55D + t * 0.45D;
            double radius = Mth.lerp(t, 8.8D, 12.2D);
            double height = Mth.lerp(t, 4.6D, 6.2D);
            double shake = (t < 0.25F) ? (Math.sin((impactTicks + partialTick) * 3.8D) * 0.24D * (1.0F - t * 4.0F)) : 0.0D;
            camPos = new Vec3(
                    focusPos.x + Math.cos(angle) * radius + shake,
                    focusPos.y + height + shake * 0.6D,
                    focusPos.z + Math.sin(angle) * radius
            );
            lookAt = focusPos.add(0.0D, 1.2D, 0.0D);
        } else {
            float progress = Math.min(1.0F, (elapsedTicks + partialTick) / (float) totalTicks);
            double baseAngle = Math.atan2(casterPos.z - focusPos.z, casterPos.x - focusPos.x);

            if (progress < 0.28F) {
                // Beat 1: Low-angle slow orbit framing caster + emerging 5x5 crimson-gold circle
                float p = progress / 0.28F;
                double ang = baseAngle - 0.65D + p * 0.95D;
                double radius = Mth.lerp(p, 5.2D, 6.8D);
                double height = Mth.lerp(p, 1.4D, 2.8D);
                camPos = new Vec3(
                        casterPos.x + Math.cos(ang) * radius,
                        casterPos.y + height - 0.4D,
                        casterPos.z + Math.sin(ang) * radius
                );
                lookAt = casterPos.lerp(focusPos, 0.35D + p * 0.35D);
            } else if (progress < 0.68F) {
                // Beat 2: Sweeping orbital climb around the 6 chain pillars trapping the target
                float p = (progress - 0.28F) / 0.40F;
                double ang = baseAngle + 0.30D + p * 2.15D;
                double radius = Mth.lerp(p, 7.2D, 8.6D);
                double height = Mth.lerp(p, 2.6D, 6.4D);
                camPos = new Vec3(
                        focusPos.x + Math.cos(ang) * radius,
                        focusPos.y + height,
                        focusPos.z + Math.sin(ang) * radius
                );
                lookAt = focusPos.add(0.0D, 1.6D, 0.0D);
            } else {
                // Beat 3: High dramatic convergence shot sweeping from the sky spire down toward the target
                float p = (progress - 0.68F) / 0.32F;
                double ang = baseAngle + 2.45D + p * 1.15D;
                double radius = Mth.lerp(p, 8.6D, 8.2D);
                double height = Mth.lerp(p, 6.4D, 9.8D);
                camPos = new Vec3(
                        focusPos.x + Math.cos(ang) * radius,
                        focusPos.y + height,
                        focusPos.z + Math.sin(ang) * radius
                );
                lookAt = focusPos.add(0.0D, Mth.lerp(p, 2.6D, 0.8D), 0.0D);
            }
        }

        Vec3 dir = lookAt.subtract(camPos).normalize();
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dir.y, Math.sqrt(dir.x * dir.x + dir.z * dir.z)) * (180.0D / Math.PI)));
        return new CameraTransform(camPos, yaw, pitch);
    }
}
