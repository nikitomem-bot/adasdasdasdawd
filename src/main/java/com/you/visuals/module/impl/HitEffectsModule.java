package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.module.TargetTracker;
import com.you.visuals.render.Fx;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;

/** Красивая вспышка частиц на цели в момент удара (цель = на кого смотришь). */
public class HitEffectsModule extends Module {

    public final Setting.Mode kind = add(new Setting.Mode("Вид частиц", 0, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Num count = add(new Setting.Num("Количество", 20, 5, 80, 5));
    public final Setting.Num size = add(new Setting.Num("Размер пыли", 1, 0.5, 2, 0.1));

    private LivingEntity last;
    private int prevHurt;

    public HitEffectsModule() {
        super("Эффекты ударов", false);
    }

    @Override
    public void onTick(Minecraft mc) {
        LivingEntity t = TargetTracker.get(3);
        if (t == null || mc.level == null) {
            last = null;
            prevHurt = 0;
            return;
        }
        if (t != last) {
            last = t;
            prevHurt = t.hurtTime;
        }
        // hurtTime подскакивает в момент получения урона
        if (t.hurtTime > prevHurt && t.hurtTime > 0) {
            burst(mc, t);
        }
        prevHurt = t.hurtTime;
    }

    private void burst(Minecraft mc, LivingEntity t) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        ParticleOptions p = Fx.make(kind.index, color.rgb, size.f());
        double w = t.getBbWidth();
        double h = t.getBbHeight();
        for (int i = 0; i < (int) count.value; i++) {
            double x = t.getX() + (r.nextDouble() - 0.5) * w * 1.4;
            double y = t.getY() + r.nextDouble() * h;
            double z = t.getZ() + (r.nextDouble() - 0.5) * w * 1.4;
            mc.level.addParticle(p, x, y, z,
                    (r.nextDouble() - 0.5) * 0.25, r.nextDouble() * 0.2, (r.nextDouble() - 0.5) * 0.25);
        }
    }
}
