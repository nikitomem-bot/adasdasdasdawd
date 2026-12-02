package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * 3D-эффекты вокруг цели боя (рисуются своим рендером, не частицами):
 * кольца-сканеры, круг на земле, свечение тела, волна при ударе.
 * Рисование делает WorldFx. Эффекты скрываются за стенами и блоками.
 */
public class Effects3DModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 100, 10, 100, 5));
    public final Setting.Num brightness = add(new Setting.Num("Яркость", 0.9, 0.3, 1, 0.1));
    public final Setting.Num radius = add(new Setting.Num("Размер", 1, 0.6, 1.8, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость", 3, 1, 8, 1));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));
    public final Setting.Bool scanner = add(new Setting.Bool("Кольца-сканеры по телу", true));
    public final Setting.Bool ground = add(new Setting.Bool("Круг на земле", true));
    public final Setting.Bool shell = add(new Setting.Bool("Свечение тела", true));
    public final Setting.Bool halo = add(new Setting.Bool("Нимб над головой", true));
    public final Setting.Bool shockwave = add(new Setting.Bool("Волна при ударе", true));

    public Effects3DModule() {
        super("3D эффекты", true, "Эффекты");
    }
}
