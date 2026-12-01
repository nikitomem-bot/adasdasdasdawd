package com.you.visuals.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Запоминает цель: существо под прицелом. Общая для Target HUD, кольца и эффектов. */
public final class TargetTracker {

    private static LivingEntity target;
    private static long lastSeen;

    private TargetTracker() { }

    /** Обновляется каждый тик. */
    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            target = null;
            return;
        }
        if (mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            target = le;
            lastSeen = System.currentTimeMillis();
        }
    }

    /** Текущая цель или null, если не смотрели на неё дольше holdSec секунд. */
    public static LivingEntity get(double holdSec) {
        if (target == null) return null;
        if (!target.isAlive()) {
            target = null;
            return null;
        }
        if (System.currentTimeMillis() - lastSeen > holdSec * 1000) return null;
        return target;
    }
}
