package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.Projector;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** Числа урона: при каждом ударе над целью всплывает число и поднимается вверх. */
public class DamageNumbersModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xF2D338));
    public final Setting.Num duration = add(new Setting.Num("Длительность (сек)", 1, 0.5, 2, 0.1));
    public final Setting.Num rise = add(new Setting.Num("Высота подъёма", 0.8, 0.3, 2, 0.1));

    /** Число урона: x, y, z, старт (мс), значение. */
    private final List<double[]> numbers = new ArrayList<>();
    private LivingEntity lastTarget;
    private float lastHp;
    private long lastTickNanos = System.nanoTime();

    public DamageNumbersModule() {
        super("Урон над целью", false, "Бой");
    }

    @Override
    public void onTick(Minecraft mc) {
        lastTickNanos = System.nanoTime();
        long now = System.currentTimeMillis();
        numbers.removeIf(n -> now - n[3] > duration.value * 1000);

        LivingEntity t = CombatState.get(5);
        if (t == null) {
            lastTarget = null;
            return;
        }
        float hp = t.getHealth();
        if (t != lastTarget) {
            lastTarget = t;
        } else if (hp < lastHp - 0.01f) {
            double dmg = lastHp - hp;
            double jitter = (Math.random() - 0.5) * 0.4;
            numbers.add(new double[]{t.getX() + jitter, t.getY() + t.getBbHeight() + 0.2, t.getZ() + jitter, now, dmg});
        }
        lastHp = hp;
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || numbers.isEmpty()) return;
        if (!mc.options.getCameraType().isFirstPerson()) return;

        float pt = Math.min(1f, (System.nanoTime() - lastTickNanos) / 50_000_000f);
        Projector p = new Projector(mc, pt, g.guiWidth(), g.guiHeight());
        long now = System.currentTimeMillis();
        double[] out = new double[2];
        for (double[] n : numbers) {
            float t = (float) ((now - n[3]) / (duration.value * 1000));
            if (t < 0f || t > 1f) continue;
            double y = n[1] + t * rise.value;
            if (!p.project(n[0], y, n[2], out)) continue;
            String s = String.format("%.1f", n[4]);
            int tw = RenderUtil.textWidth(s);
            int col = RenderUtil.withAlpha(color.argb(), 1f - t * t);
            RenderUtil.text(g, s, (int) out[0] - tw / 2, (int) out[1], col);
        }
    }
}
