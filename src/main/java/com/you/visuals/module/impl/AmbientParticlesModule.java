package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Окружающие частицы вокруг тебя: искры, снег или пепел. Только у тебя на экране. */
public class AmbientParticlesModule extends Module {

    public final Setting.Mode kind = add(new Setting.Mode("Вид", 0, "Искры", "Снег", "Пепел"));
    public final Setting.Num density = add(new Setting.Num("Плотность", 3, 1, 10, 1));
    public final Setting.Num radius = add(new Setting.Num("Радиус", 6, 3, 12, 1));

    public AmbientParticlesModule() {
        super("Окружающие частицы", false, "Мир");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        ParticleOptions p = switch (kind.index) {
            case 1 -> ParticleTypes.SNOWFLAKE;
            case 2 -> ParticleTypes.ASH;
            default -> ParticleTypes.END_ROD;
        };
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double rad = radius.value;
        for (int i = 0; i < (int) density.value; i++) {
            double x = mc.player.getX() + (r.nextDouble() - 0.5) * 2 * rad;
            double y = mc.player.getY() + r.nextDouble() * 4 - 0.5;
            double z = mc.player.getZ() + (r.nextDouble() - 0.5) * 2 * rad;
            mc.level.addParticle(p, x, y, z, (r.nextDouble() - 0.5) * 0.02, -0.01 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.02);
        }
    }
}
