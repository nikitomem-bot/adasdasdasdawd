package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Цветная вспышка на цели в момент удара (поверх тела, плавно затухает). Рисует WorldFx. */
public class HitColorModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Num intensity = add(new Setting.Num("Прозрачность %", 45, 10, 90, 5));

    public HitColorModule() {
        super("Hit Color", false, "Эффекты");
    }
}
