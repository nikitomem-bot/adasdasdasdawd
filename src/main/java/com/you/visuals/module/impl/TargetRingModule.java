
package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.module.TargetTracker;
import com.you.visuals.render.CustomFx;
import com.you.visuals.render.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Orbiting geometric shards around the selected target. */
public class TargetRingModule extends Module {
    public final Setting.Mode kind = add(new Setting.Mode("Стиль эффекта", 2, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55E88A));
    public final Setting.Num radius = add(new Setting.Num("Радиус", 0.9, 0.4, 2, 0.1));
    public final Setting.Num points = add(new Setting.Num("Осколков", 10, 3, 24, 1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 12, 1));
    public final Setting.Bool spiral = add(new Setting.Bool("Спираль вверх-вниз", true));
    public final Setting.Num size = add(new Setting.Num("Размер осколков", 0.10, 0.04, 0.2, 0.01));

    private double angle;
    private double phase;

    public TargetRingModule() { super("Кольцо цели", false); }

    @Override
    public void onTick(Minecraft mc) {
        LivingEntity target = TargetTracker.get(3);
        if (target == null || mc.level == null) return;
        angle += speed.value * 0.05;
        phase += 0.12;
        int n = (int)points.value;
        int tint = Fx.tint(kind.index, color.rgb);
        for (int i=0; i<n; i++) {
            double a = angle + i*(Math.PI*2.0/n);
            double y = target.getY() + 0.65;
            if (spiral.value) y += (Math.sin(phase+i*0.8)*0.5+0.5)*target.getBbHeight()*0.75;
            CustomFx.ring(target.getX(), y, target.getZ(), radius.value,
                    tint, 1, size.f(), a);
        }
    }
}
