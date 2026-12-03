package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.Projector;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/**
 * Символы вокруг цели: оранжевые крестики, доллары или звёздочки медленно плывут вокруг
 * цели боя, плюс голубые блёстки. Рисуются поверх кадра по координатам мира и только
 * когда цель в прямой видимости: за стенами их не видно.
 */
public class SymbolsModule extends Module {

    public final Setting.Mode symbol = add(new Setting.Mode("Символ", 1, "Доллар $", "Крестик x", "Звёздочка *", "Плюс +"));
    public final Setting.Color color = add(new Setting.Color("Цвет символов", 0xF28C28));
    public final Setting.Bool sparkles = add(new Setting.Bool("Голубые блёстки", true));
    public final Setting.Num count = add(new Setting.Num("Количество", 14, 4, 30, 2));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));

    /** Символ: x, y, z, vx, vy, vz, жизнь в тиках, максимум жизни, тип (0 символ, 1 блёстка). */
    private final List<double[]> items = new ArrayList<>();
    private long lastTickNanos = System.nanoTime();

    public SymbolsModule() {
        super("Символы вокруг цели", false, "Эффекты");
    }

    private String glyph() {
        return switch (symbol.index) {
            case 0 -> "$";
            case 2 -> "*";
            case 3 -> "+";
            default -> "x";
        };
    }

    @Override
    public void onTick(Minecraft mc) {
        lastTickNanos = System.nanoTime();
        // Двигаем и стареем
        for (var it = items.iterator(); it.hasNext(); ) {
            double[] s = it.next();
            s[0] += s[3];
            s[1] += s[4];
            s[2] += s[5];
            s[3] *= 0.97;
            s[5] *= 0.97;
            if (--s[6] <= 0) it.remove();
        }

        LivingEntity t = CombatState.get(hold.value);
        if (t == null || mc.level == null) return;

        // Подкидываем новые, пока их меньше нужного количества
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int max = (int) count.value;
        int symbolsNow = 0;
        for (double[] s : items) if (s[8] == 0) symbolsNow++;
        if (symbolsNow < max) spawn(t, r, 0);
        if (sparkles.value && items.size() < max * 2) spawn(t, r, 1);
    }

    private void spawn(LivingEntity t, ThreadLocalRandom r, int type) {
        double ang = r.nextDouble() * Math.PI * 2;
        double rad = 0.5 + r.nextDouble() * 0.7;
        double x = t.getX() + Math.cos(ang) * rad;
        double y = t.getY() + r.nextDouble() * t.getBbHeight();
        double z = t.getZ() + Math.sin(ang) * rad;
        double drift = 0.012;
        int life = 28 + r.nextInt(24);
        items.add(new double[]{x, y, z,
                (r.nextDouble() - 0.5) * drift * 2, 0.008 + r.nextDouble() * 0.014, (r.nextDouble() - 0.5) * drift * 2,
                life, life, type});
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || items.isEmpty()) return;
        if (!mc.options.getCameraType().isFirstPerson()) return;
        LivingEntity t = CombatState.get(hold.value);
        if (t != null && !mc.player.hasLineOfSight(t)) return; // за стеной не показываем

        float pt = Math.min(1f, (System.nanoTime() - lastTickNanos) / 50_000_000f);
        Projector p = new Projector(mc, pt, g.guiWidth(), g.guiHeight());
        double[] out = new double[2];
        String glyph = glyph();
        int gw = RenderUtil.textWidth(glyph);
        for (double[] s : items) {
            if (!p.project(s[0], s[1], s[2], out)) continue;
            float life = (float) (s[6] / s[7]);
            float a = Math.min(1f, life * 2.5f) * Math.min(1f, (1f - life) * 8f + 0.2f);
            int x = (int) out[0], y = (int) out[1];
            if (s[8] == 0) {
                int col = RenderUtil.withAlpha(color.argb(), a);
                int shadow = RenderUtil.withAlpha(0xFF000000, a * 0.6f);
                // «жирный» символ: четыре смещённых копии
                RenderUtil.text(g, glyph, x - gw / 2 + 1, y + 1, shadow);
                RenderUtil.text(g, glyph, x - gw / 2, y, col);
                RenderUtil.text(g, glyph, x - gw / 2 + 1, y, col);
                RenderUtil.text(g, glyph, x - gw / 2, y + 1, col);
                RenderUtil.text(g, glyph, x - gw / 2 + 1, y + 1, col);
            } else {
                // голубая блёстка: плюс из пикселей
                int c = RenderUtil.withAlpha(0xFF9FE8FF, a);
                g.fill(x - 2, y, x + 3, y + 1, c);
                g.fill(x, y - 2, x + 1, y + 3, c);
            }
        }
    }
}
