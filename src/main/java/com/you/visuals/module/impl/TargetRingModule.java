package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.module.TargetTracker;
import com.you.visuals.render.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.LivingEntity;

/** Вращающееся кольцо (или спираль) из частиц вокруг цели. Обычные частицы мира. */
public class TargetRingModule extends Module {

    public final Setting.Mode kind = add(new Setting.Mode("Вид частиц", 0, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Num radius = add(new Setting.Num("Радиус", 0.9, 0.4, 2, 0.1));
    public final Setting.Num points = add(new Setting.Num("Точек в кольце", 8, 3, 24, 1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 12, 1));
    public final Setting.Bool spiral = add(new Setting.Bool("Спираль вверх-вниз", true));
    public final Setting.Num size = add(new Setting.Num("Размер пыли", 0.8, 0.5, 2, 0.1));

    private double angle;
    private double phase;

    public TargetRingModule() {
        super("Кольцо цели", false);
    }

    @Override
    public void onTick(Minecraft mc) {
        LivingEntity t = TargetTracker.get(3);
        if (t == null || mc.level == null) return;

        angle += speed.value * 0.05;
        phase += 0.12;
        ParticleOptions p = Fx.make(kind.index, color.rgb, size.f());
        int n = (int) points.value;
        double h = t.getBbHeight();
        for (int i = 0; i < n; i++) {
            double a = angle + i * (2 * Math.PI / n);
            double x = t.getX() + Math.cos(a) * radius.value;
            double z = t.getZ() + Math.sin(a) * radius.value;
            double y = t.getY() + 0.1;
            if (spiral.value) {
                y += (Math.sin(phase + i * 0.8) * 0.5 + 0.5) * h;
            }
            mc.level.addParticle(p, x, y, z, 0, 0, 0);
        }
    }
}
