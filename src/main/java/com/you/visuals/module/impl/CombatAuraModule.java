package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.Fx;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;

/**
 * Аура боя: как только ты начинаешь бить существо, вокруг него закручивается
 * спираль из частиц и летят звёзды, а при каждом попадании вспыхивает всплеск.
 * Эффект держится несколько секунд после последнего удара.
 * Это обычные частицы мира: сквозь стены и блоки их не видно.
 */
public class CombatAuraModule extends Module {

    public final Setting.Mode kind = add(new Setting.Mode("Вид частиц", 0, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));
    public final Setting.Num radius = add(new Setting.Num("Радиус спирали", 0.8, 0.4, 2, 0.1));
    public final Setting.Num density = add(new Setting.Num("Плотность спирали", 10, 4, 30, 1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 12, 1));
    public final Setting.Bool stars = add(new Setting.Bool("Звёзды вокруг", true));
    public final Setting.Bool burst = add(new Setting.Bool("Всплеск при попадании", true));
    public final Setting.Num size = add(new Setting.Num("Размер пыли", 1, 0.5, 2, 0.1));

    private LivingEntity target;
    private long until;
    private boolean wasAttackDown;
    private int prevHurt;
    private int ticks;

    public CombatAuraModule() {
        super("Аура боя", true);
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            target = null;
            return;
        }

        // 1. Начало боя: нажал атаку, пока смотришь на существо
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasAttackDown
                && mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            start(le);
        }
        wasAttackDown = down;

        if (target == null) return;
        long now = System.currentTimeMillis();
        if (!target.isAlive() || now > until) {
            target = null;
            return;
        }

        // 2. Попадание: цель получила урон, продлеваем бой и делаем всплеск
        if (target.hurtTime > prevHurt && target.hurtTime > 0) {
            until = now + (long) (hold.value * 1000);
            if (burst.value) doBurst(mc);
        }
        prevHurt = target.hurtTime;

        // 3. Спираль и звёзды вокруг цели
        ticks++;
        doSpiral(mc);
        if (stars.value && ticks % 2 == 0) doStars(mc);
    }

    private void start(LivingEntity le) {
        target = le;
        prevHurt = le.hurtTime;
        until = System.currentTimeMillis() + (long) (hold.value * 1000);
    }

    private ParticleOptions main() {
        return Fx.make(kind.index, color.rgb, size.f());
    }

    /** Две спиральные нити, закрученные вокруг тела. */
    private void doSpiral(Minecraft mc) {
        ParticleOptions p = main();
        double h = target.getBbHeight();
        double r = radius.value * Math.max(0.6, target.getBbWidth() / 0.6);
        int n = (int) density.value;
        double base = ticks * speed.value * 0.04;
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < n; i++) {
                double frac = i / (double) n;
                double a = base + frac * Math.PI * 3 + strand * Math.PI;
                double x = target.getX() + Math.cos(a) * r;
                double z = target.getZ() + Math.sin(a) * r;
                double y = target.getY() + frac * h;
                mc.level.addParticle(p, x, y, z, 0, 0.01, 0);
            }
        }
    }

    /** Звёзды, медленно летящие вверх вокруг цели. */
    private void doStars(Minecraft mc) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        double w = target.getBbWidth();
        for (int i = 0; i < 2; i++) {
            double x = target.getX() + (rnd.nextDouble() - 0.5) * w * 2.2;
            double y = target.getY() + rnd.nextDouble() * target.getBbHeight();
            double z = target.getZ() + (rnd.nextDouble() - 0.5) * w * 2.2;
            mc.level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0, 0.03, 0);
        }
    }

    /** Всплеск при попадании. */
    private void doBurst(Minecraft mc) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        ParticleOptions p = main();
        double w = target.getBbWidth();
        for (int i = 0; i < 25; i++) {
            double x = target.getX() + (rnd.nextDouble() - 0.5) * w * 1.4;
            double y = target.getY() + rnd.nextDouble() * target.getBbHeight();
            double z = target.getZ() + (rnd.nextDouble() - 0.5) * w * 1.4;
            mc.level.addParticle(p, x, y, z,
                    (rnd.nextDouble() - 0.5) * 0.3, rnd.nextDouble() * 0.2, (rnd.nextDouble() - 0.5) * 0.3);
        }
    }
}
