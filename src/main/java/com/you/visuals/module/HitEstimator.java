package com.you.visuals.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Оценивает, сколько ударов осталось до смерти цели.
 * Урон одного удара берём из наблюдений (среднее по последним попаданиям),
 * а пока ударов не было, из атаки текущего оружия.
 */
public final class HitEstimator {

    private static LivingEntity target;
    private static float lastHp;
    private static final double[] SAMPLES = new double[4];
    private static int count;

    private HitEstimator() { }

    /** Каждый тик: следим за здоровьем цели под прицелом и запоминаем урон. */
    public static void tick(Minecraft mc) {
        LivingEntity t = TargetTracker.get(10);
        if (t == null) return;
        float hp = t.getHealth() + t.getAbsorptionAmount();
        if (t != target) {
            target = t;
            lastHp = hp;
            count = 0;
            return;
        }
        if (hp < lastHp - 0.05f) {
            double d = lastHp - hp;
            if (d < 60) { // отсекаем странные скачки
                SAMPLES[count % SAMPLES.length] = d;
                count++;
            }
        }
        lastHp = hp;
    }

    /** Примерное число ударов до смерти или -1, если оценить не получилось. */
    public static int remaining(Minecraft mc, LivingEntity t) {
        float hp = t.getHealth() + t.getAbsorptionAmount();
        if (hp <= 0) return 0;
        double dmg;
        if (t == target && count > 0) {
            int n = Math.min(count, SAMPLES.length);
            double sum = 0;
            for (int i = 0; i < n; i++) sum += SAMPLES[i];
            dmg = sum / n;
        } else {
            dmg = mc.player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        }
        if (dmg < 0.5) return -1;
        return (int) Math.ceil(hp / dmg);
    }
}
