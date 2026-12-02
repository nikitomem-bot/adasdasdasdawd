package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/**
 * Хит-маркер: в центре экрана вспыхивает крестик каждый раз, когда ты попал по цели.
 * Если цель после удара умерла, маркер красный и крупнее.
 */
public class HitMarkerModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет попадания", 0xFFFFFF));
    public final Setting.Color killColor = add(new Setting.Color("Цвет убийства", 0xE0383E));
    public final Setting.Num size = add(new Setting.Num("Размер", 8, 4, 16, 1));
    public final Setting.Num gap = add(new Setting.Num("Зазор в центре", 4, 1, 10, 1));
    public final Setting.Num duration = add(new Setting.Num("Длительность (сек)", 0.35, 0.15, 1, 0.05));

    private int seenHits = CombatState.hits();
    private long hitMs;
    private boolean kill;
    private LivingEntity pending;

    public HitMarkerModule() {
        super("Хит-маркер", true, "Бой");
    }

    @Override
    public void onTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        int h = CombatState.hits();
        if (h != seenHits) {
            seenHits = h;
            hitMs = now;
            kill = false;
            pending = CombatState.get(5);
        }
        // Цель умерла вскоре после удара: показываем маркер убийства
        if (pending != null) {
            if (pending.isDeadOrDying()) {
                kill = true;
                hitMs = now;
                pending = null;
            } else if (now - hitMs > 1000) {
                pending = null;
            }
        }
    }

    @Override
    public void renderHud(GuiGraphics g) {
        if (hitMs == 0) return;
        float t = (float) ((System.currentTimeMillis() - hitMs) / (duration.value * 1000));
        if (t < 0f || t > 1f) return;

        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int len = (int) size.value + (kill ? 4 : 0);
        int gp = (int) gap.value + Math.round(t * 4f); // маркер слегка «разлетается»
        int c = RenderUtil.withAlpha(kill ? killColor.argb() : color.argb(), 1f - t);
        int shadow = RenderUtil.withAlpha(0xFF000000, (1f - t) * 0.8f);

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int i = 0; i < len; i++) {
                    int x = cx + sx * (gp + i);
                    int y = cy + sy * (gp + i);
                    g.fill(x - 1, y - 1, x + 3, y + 3, shadow);
                }
                for (int i = 0; i < len; i++) {
                    int x = cx + sx * (gp + i);
                    int y = cy + sy * (gp + i);
                    g.fill(x, y, x + 2, y + 2, c);
                }
            }
        }
    }
}
