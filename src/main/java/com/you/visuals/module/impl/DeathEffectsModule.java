package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Эффект смерти: когда цель, по которой ты бил, умирает, на её месте вспыхивает эффект.
 * Стили: «Взрыв», «Души», «Салют» и «Шахед»: дрон влетает в точку смерти и взрывается.
 * Это только картинка у тебя на экране: блоки и существа не страдают.
 * 3D-оболочку взрыва и модель дрона рисует WorldFx.
 */
public class DeathEffectsModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Стиль", 0, "Взрыв", "Души", "Салют", "Шахед"));
    public final Setting.Color color = add(new Setting.Color("Цвет оболочки", 0xF28C28));
    public final Setting.Num power = add(new Setting.Num("Мощность", 1.5, 0.5, 3, 0.5));
    public final Setting.Num droneSize = add(new Setting.Num("Размер шахеда", 1.5, 0.8, 3, 0.1));
    public final Setting.Num flight = add(new Setting.Num("Время полёта шахеда (сек)", 1.4, 0.8, 3, 0.1));
    public final Setting.Bool sounds = add(new Setting.Bool("Звуки шахеда и взрыва", true));
    public final Setting.Num volume = add(new Setting.Num("Громкость звуков", 0.8, 0.1, 1, 0.1));
    public final Setting.Bool shell = add(new Setting.Bool("3D оболочка и волна", true));
    public final Setting.Bool particles = add(new Setting.Bool("Частицы Minecraft", true));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 70, 10, 100, 5));

    // Взрыв: где и когда (читает WorldFx)
    public double cx, cy, cz;
    public long startMs;

    // Шахед: точки полёта и время (читает WorldFx)
    public boolean droneActive;
    public double sx, sy, sz, ex, ey, ez;
    public long droneStart;
    public double flightMs;

    private int seenKills = CombatState.kills();
    private int whineTick;

    public DeathEffectsModule() {
        super("Эффекты смерти", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        long now = System.currentTimeMillis();

        // Цель умерла после наших ударов
        int k = CombatState.kills();
        if (k != seenKills) {
            seenKills = k;
            double x = CombatState.killX(), y = CombatState.killY(), z = CombatState.killZ();
            if (style.index == 3) startDrone(mc, x, y, z, now);
            else explode(mc, x, y, z, style.index, power.value);
        }

        // Шахед летит: дымный след, а в конце взрыв
        if (droneActive) {
            double t = (now - droneStart) / flightMs;
            if (t >= 1.0) {
                droneActive = false;
                explode(mc, ex, ey, ez, 0, power.value * 1.4);
            } else {
                trail(mc, t);
                // «Вой» двигателя: чем ближе к цели, тем выше тон
                if (++whineTick % 4 == 0) play(mc, SoundEvents.PHANTOM_SWOOP, (float) (0.6 + t * 0.9));
            }
        }
    }

    /** Положение шахеда в момент t (0..1): разгоняется к цели. */
    public void dronePos(double t, double[] out) {
        double e = Math.pow(Math.max(0, Math.min(1, t)), 1.7);
        out[0] = sx + (ex - sx) * e;
        out[1] = sy + (ey - sy) * e;
        out[2] = sz + (ez - sz) * e;
    }

    /** Запускает шахед: он прилетает сбоку и сверху, чтобы его было видно. */
    private void startDrone(Minecraft mc, double x, double y, double z, long now) {
        double dx = x - mc.player.getX(), dz = z - mc.player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01) {
            dx = 1;
            dz = 0;
            len = 1;
        }
        dx /= len;
        dz /= len;
        double side = ThreadLocalRandom.current().nextBoolean() ? 1 : -1;
        sx = x + (-dz) * side * 30 + dx * 12;
        sy = y + 15;
        sz = z + dx * side * 30 + dz * 12;
        ex = x;
        ey = y;
        ez = z;
        droneStart = now;
        flightMs = flight.value * 1000;
        droneActive = true;
        whineTick = 0;
        play(mc, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6f);
    }

    /** Дым и огонь из хвоста дрона. */
    private void trail(Minecraft mc, double t) {
        if (!particles.value) return;
        double[] p = new double[3];
        dronePos(t, p);
        double dx = ex - sx, dy = ey - sy, dz = ez - sz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double bx = p[0] - dx / len * 1.4 * droneSize.value;
        double by = p[1] - dy / len * 1.4 * droneSize.value;
        double bz = p[2] - dz / len * 1.4 * droneSize.value;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < 3; i++) {
            mc.level.addParticle(ParticleTypes.SMOKE, bx, by, bz,
                    (r.nextDouble() - 0.5) * 0.04, (r.nextDouble() - 0.5) * 0.04, (r.nextDouble() - 0.5) * 0.04);
        }
        mc.level.addParticle(ParticleTypes.FLAME, bx, by, bz, 0, 0, 0);
    }

    /** Эффект на месте смерти: оболочка (WorldFx) и частицы. */
    private void explode(Minecraft mc, double x, double y, double z, int st, double p) {
        cx = x;
        cy = y;
        cz = z;
        startMs = System.currentTimeMillis();
        if (st == 0) {
            play(mc, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.5f);
            play(mc, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.8f);
        }
        if (!particles.value) return;

        ThreadLocalRandom r = ThreadLocalRandom.current();
        switch (st) {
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

    /** Выпускает n частиц из центра в случайных направлениях. */
    private void burst(Minecraft mc, ParticleOptions type, int n, double speed, double lift, ThreadLocalRandom r) {
        for (int i = 0; i < n; i++) {
            double vx = (r.nextDouble() - 0.5) * 2 * speed;
            double vy = r.nextDouble() * speed + lift;
            double vz = (r.nextDouble() - 0.5) * 2 * speed;
            mc.level.addParticle(type, cx, cy, cz, vx, vy, vz);
        }
    }

    /** Играет звук у тебя в ушах (если звуки включены). */
    private void play(Minecraft mc, SoundEvent sound, float pitch) {
        if (!sounds.value) return;
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, (float) volume.value));
    }
}
