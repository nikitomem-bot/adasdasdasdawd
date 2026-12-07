package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

/** Пузырь: при ударе вокруг цели раздувается светящаяся сфера и растворяется. Рисует WorldFx. */
public class HitBubbleModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Стиль", 0, "Овал (как на видео)", "Сфера"));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0x3FB4FF));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 100, 10, 100, 5));
    public final Setting.Bool pixels = add(new Setting.Bool("Тёмные пиксельные осколки", true));
    public final Setting.Num grow = add(new Setting.Num("Насколько раздувается", 1.5, 0.5, 3, 0.1));
    public final Setting.Num duration = add(new Setting.Num("Длительность (сек)", 0.6, 0.3, 1.5, 0.1));

    // Где и когда появился последний пузырь
    public double cx, cy, cz, baseRadius, halfH, halfW;
    public long startMs;

    private int seenHits = CombatState.hits();

    public HitBubbleModule() {
        super("Hit Bubble", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        int now = CombatState.hits();
        if (now == seenHits) return;
        seenHits = now;
        LivingEntity t = CombatState.get(5);
        if (t == null) return;
        cx = t.getX();
        cy = t.getY() + t.getBbHeight() / 2.0;
        cz = t.getZ();
        baseRadius = Math.max(t.getBbWidth(), t.getBbHeight()) * 0.6;
        halfH = t.getBbHeight() / 2.0;
        halfW = t.getBbWidth();
        startMs = System.currentTimeMillis();
    }
}
