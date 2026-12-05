package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/**
 * Свои частицы при ударе: «Искры» (быстрые светящиеся штрихи) и «Шары» (плавающие огоньки).
 * Частицы живут в этом модуле, рисует их WorldFx в 3D с тестом глубины.
 */
public class HitParticlesModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Вид", 0, "Искры", "Шары", "Звёзды"));
    public final Setting.Color color = add(new Setting.Color("Цвет 1", 0x4D9BFF));
    public final Setting.Color color2 = add(new Setting.Color("Цвет 2", 0xA855F7));
    public final Setting.Num count = add(new Setting.Num("Количество", 24, 8, 80, 4));
    public final Setting.Num size = add(new Setting.Num("Размер", 1, 0.5, 2.5, 0.1));

    /** Частица: x, y, z, vx, vy, vz, жизнь, макс. жизнь, цвет (0 или 1). Список читает WorldFx. */
    public final List<double[]> list = new ArrayList<>();
    private int seenHits = CombatState.hits();

    public HitParticlesModule() {
        super("Частицы ударов", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        // Двигаем и старим частицы
        for (var it = list.iterator(); it.hasNext(); ) {
            double[] p = it.next();
            p[0] += p[3];
            p[1] += p[4];
            p[2] += p[5];
            p[3] *= 0.94;
            p[5] *= 0.94;
            p[4] = p[4] * 0.95 - (style.index == 0 ? 0.012 : -0.002); // искры падают, шары всплывают
            if (--p[6] <= 0) it.remove();
        }

        int h = CombatState.hits();
        if (h == seenHits) return;
        seenHits = h;
        LivingEntity t = CombatState.get(5);
        double x, y, z;
        if (t != null) {
            x = t.getX();
            y = t.getY() + t.getBbHeight() * 0.6;
            z = t.getZ();
        } else if (CombatState.lastWasKill()) {
            x = CombatState.killX();
            y = CombatState.killY();
            z = CombatState.killZ();
        } else {
            return;
        }
        spawn(x, y, z);
    }

    private void spawn(double x, double y, double z) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        boolean sparks = style.index == 0;
        int n = (int) count.value;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double up = r.nextDouble() - 0.35;
            double sp = sparks ? 0.12 + r.nextDouble() * 0.22 : 0.02 + r.nextDouble() * 0.05;
            double vx = Math.cos(a) * sp * (1 - Math.abs(up) * 0.4);
            double vz = Math.sin(a) * sp * (1 - Math.abs(up) * 0.4);
            double vy = up * sp + (sparks ? 0.05 : 0.02);
            int life = sparks ? 14 + r.nextInt(14) : 28 + r.nextInt(30);
            list.add(new double[]{x, y, z, vx, vy, vz, life, life, r.nextBoolean() ? 0 : 1});
        }
    }
}
