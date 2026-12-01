
package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.module.TargetTracker;
import com.you.visuals.render.CustomFx;
import com.you.visuals.render.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Custom geometric hit burst around the selected target. */
public class HitEffectsModule extends Module {
    public final Setting.Mode kind = add(new Setting.Mode("Стиль эффекта", 0, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Num count = add(new Setting.Num("Количество", 24, 5, 80, 5));
    public final Setting.Num size = add(new Setting.Num("Размер осколков", 0.11, 0.05, 0.25, 0.01));

    private LivingEntity last;
    private int prevHurt;

    public HitEffectsModule() { super("Эффекты ударов", false); }

    @Override
    public void onTick(Minecraft mc) {
        LivingEntity target = TargetTracker.get(3);
        if (target == null || mc.level == null) {
            last = null;
            prevHurt = 0;
            return;
        }
        if (target != last) {
            last = target;
            prevHurt = target.hurtTime;
        }
        if (target.hurtTime > prevHurt && target.hurtTime > 0) {
            int tint = Fx.tint(kind.index, color.rgb);
            CustomFx.burst(target.getX(), target.getY(), target.getZ(),
                    tint, (int)count.value, size.f());
        }
        prevHurt = target.hurtTime;
    }
}
