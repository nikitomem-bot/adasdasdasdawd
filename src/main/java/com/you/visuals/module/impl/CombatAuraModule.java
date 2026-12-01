
package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.CustomFx;
import com.you.visuals.render.Fx;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Combat aura made from custom geometric shards, not vanilla particle sprites. */
public class CombatAuraModule extends Module {
    public final Setting.Mode kind = add(new Setting.Mode("Стиль эффекта", 2, Fx.KINDS));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));
    public final Setting.Num radius = add(new Setting.Num("Радиус спирали", 0.8, 0.4, 2, 0.1));
    public final Setting.Num density = add(new Setting.Num("Плотность спирали", 10, 4, 30, 1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 12, 1));
    public final Setting.Bool stars = add(new Setting.Bool("Осколки вокруг", true));
    public final Setting.Bool burst = add(new Setting.Bool("Всплеск при попадании", true));
    public final Setting.Num size = add(new Setting.Num("Размер осколков", 0.10, 0.04, 0.2, 0.01));

    private LivingEntity target;
    private long until;
    private boolean wasAttackDown;
    private int prevHurt;
    private int ticks;

    public CombatAuraModule() { super("Аура боя", true); }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            target = null;
            return;
        }
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasAttackDown
                && mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            start(le);
        }
        wasAttackDown = down;
        if (target == null) return;
        if (!target.isAlive() || System.currentTimeMillis() > until) {
            target = null;
            return;
        }
        if (target.hurtTime > prevHurt && target.hurtTime > 0) {
            until = System.currentTimeMillis() + (long)(hold.value*1000);
            if (burst.value) CustomFx.burst(target.getX(), target.getY(), target.getZ(),
                    Fx.tint(kind.index, color.rgb), 28, size.f()*1.25f);
        }
        prevHurt = target.hurtTime;
        ticks++;
        doSpiral();
        if (stars.value && ticks % 2 == 0) doShards();
    }

    private void start(LivingEntity entity) {
        target=entity;
        prevHurt=entity.hurtTime;
        until=System.currentTimeMillis()+(long)(hold.value*1000);
        ticks=0;
    }

    private void doSpiral() {
        double h=target.getBbHeight();
        double r=radius.value*Math.max(0.6,target.getBbWidth()/0.6);
        int n=(int)density.value;
        double base=ticks*speed.value*0.04;
        int tint=Fx.tint(kind.index,color.rgb);
        for (int strand=0; strand<2; strand++) {
            for (int i=0; i<n; i++) {
                double frac=i/(double)n;
                double a=base+frac*Math.PI*3+strand*Math.PI;
                double x=target.getX()+Math.cos(a)*r;
                double z=target.getZ()+Math.sin(a)*r;
                double y=target.getY()+frac*h;
                CustomFx.ring(x,y,z,0.015,tint,1,size.f(),a);
            }
        }
    }

    private void doShards() {
        double w=target.getBbWidth();
        for (int i=0;i<2;i++) {
            double a=ticks*0.37+i*Math.PI;
            double x=target.getX()+Math.cos(a)*w*0.9;
            double y=target.getY()+0.3+((ticks+i*7)%12)/12.0*target.getBbHeight();
            double z=target.getZ()+Math.sin(a)*w*0.9;
            CustomFx.burst(x,y,z,Fx.tint(kind.index,color.rgb),2,size.f());
        }
    }
}
