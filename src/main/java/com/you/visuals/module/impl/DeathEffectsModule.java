package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Эффект смерти: когда цель, по которой ты бил, умирает, на её месте вспыхивает взрыв
 * (огненный шар, дым, искры) или другой стиль. Это только картинка у тебя на экране:
 * блоки и существа не страдают. 3D-оболочку рисует WorldFx.
 */
public class DeathEffectsModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Стиль", 0, "Взрыв", "Души", "Салют"));
    public final Setting.Color color = add(new Setting.Color("Цвет оболочки", 0xF28C28));
    public final Setting.Num power = add(new Setting.Num("Мощность", 1.5, 0.5, 3, 0.5));
    public final Setting.Bool shell = add(new Setting.Bool("3D оболочка и волна", true));
    public final Setting.Bool particles = add(new Setting.Bool("Частицы Minecraft", true));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 70, 10, 100, 5));

    // Где и когда сработал эффект (читает WorldFx)
    public double cx, cy, cz;
    public long startMs;

    private int seenHits = CombatState.hits();
    private LivingEntity pending;
    private long pendingMs;

    public DeathEffectsModule() {
        super("Эффекты смерти", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        int h = CombatState.hits();
        if (h != seenHits) {
            seenHits = h;
            pending = CombatState.get(5);
            pendingMs = now;
        }
        if (pending == null || mc.level == null) return;
        if (pending.isDeadOrDying()) {
            trigger(mc, pending);
            pending = null;
        } else if (now - pendingMs > 4000) {
            pending = null;
        }
    }

    private void trigger(Minecraft mc, LivingEntity t) {
        cx = t.getX();
        cy = t.getY() + t.getBbHeight() / 2.0;
        cz = t.getZ();
        startMs = System.currentTimeMillis();
        if (!particles.value) return;

        ThreadLocalRandom r = ThreadLocalRandom.current();
        double p = power.value;
        switch (style.index) {
            case 1 -> { // души: голубой огонь и дым вверх
                burst(mc, ParticleTypes.SOUL_FIRE_FLAME, (int) (30 * p), 0.12 * p, 0.2, r);
                burst(mc, ParticleTypes.SOUL, (int) (14 * p), 0.04, 0.18, r);
                burst(mc, ParticleTypes.SMOKE, (int) (12 * p), 0.05, 0.1, r);
            }
            case 2 -> { // салют: искры во все стороны
                burst(mc, ParticleTypes.FIREWORK, (int) (40 * p), 0.25 * p, 0.05, r);
                burst(mc, ParticleTypes.END_ROD, (int) (25 * p), 0.18 * p, 0.05, r);
                burst(mc, ParticleTypes.CRIT, (int) (20 * p), 0.3 * p, 0.05, r);
            }
            default -> { // взрыв: огонь, дым, вспышка
                mc.level.addParticle(ParticleTypes.EXPLOSION_EMITTER, cx, cy, cz, 0, 0, 0);
                burst(mc, ParticleTypes.EXPLOSION, (int) (4 * p), 0.1, 0.05, r);
                burst(mc, ParticleTypes.FLAME, (int) (40 * p), 0.18 * p, 0.12, r);
                burst(mc, ParticleTypes.LARGE_SMOKE, (int) (25 * p), 0.1 * p, 0.14, r);
                burst(mc, ParticleTypes.LAVA, (int) (10 * p), 0.05, 0.05, r);
            }
        }
    }

    /** Выпускает n частиц из центра цели в случайных направлениях. */
    private void burst(Minecraft mc, ParticleOptions type, int n, double speed, double lift, ThreadLocalRandom r) {
        for (int i = 0; i < n; i++) {
            double vx = (r.nextDouble() - 0.5) * 2 * speed;
            double vy = r.nextDouble() * speed + lift;
            double vz = (r.nextDouble() - 0.5) * 2 * speed;
            mc.level.addParticle(type, cx, cy, cz, vx, vy, vz);
        }
    }
}
