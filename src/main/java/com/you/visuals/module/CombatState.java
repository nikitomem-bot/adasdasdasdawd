package com.you.visuals.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/**
 * Состояние боя: с кем дерёмся и когда был последний удар.
 * Бой начинается, когда игрок нажимает атаку, глядя на существо.
 */
public final class CombatState {

    private static LivingEntity target;
    private static long lastActivity;
    private static long startMs;
    private static long lastHitMs;
    private static boolean wasDown;
    private static int prevHurt;
    private static int hits;
    private static boolean kill;

    private CombatState() { }

    /** Вызывается каждый тик. */
    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            target = null;
            return;
        }
        long now = System.currentTimeMillis();

        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasDown
                && mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            if (le != target || now - lastActivity > 5000) {
                startMs = now;
            }
            target = le;
            prevHurt = le.hurtTime;
            lastActivity = now;
        }
        wasDown = down;

        if (target != null) {
            if (!target.isAlive()) {
                // Цель умерла сразу после нашего удара: считаем это добивающим попаданием
                if (now - lastActivity < 1500) {
                    lastHitMs = now;
                    hits++;
                    kill = true;
                }
                target = null;
                return;
            }
            // hurtTime подскакивает в момент получения урона
            if (target.hurtTime > prevHurt && target.hurtTime > 0) {
                lastHitMs = now;
                hits++;
                kill = false;
                lastActivity = now;
            }
            prevHurt = target.hurtTime;
        }
    }

    /** Цель боя или null, если с последнего удара прошло больше holdSec секунд. */
    public static LivingEntity get(double holdSec) {
        if (target == null) return null;
        if (System.currentTimeMillis() - lastActivity > holdSec * 1000) return null;
        return target;
    }

    public static long lastActivityMs() { return lastActivity; }
    public static long startMs() { return startMs; }
    public static long lastHitMs() { return lastHitMs; }

    /** Сколько попаданий по цели было за всё время (счётчик растёт с каждым ударом). */
    public static int hits() { return hits; }

    /** Последнее попадание убило цель? */
    public static boolean lastWasKill() { return kill; }
}
