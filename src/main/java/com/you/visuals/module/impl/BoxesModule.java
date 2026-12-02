package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Боксы вокруг существ: свой цвет, обводка и заливка (аналог Hitbox Customizer).
 * Рисует WorldFx в 3D с тестом глубины: за стенами и блоками боксов НЕ видно.
 * Это только оформление: реальные хитбоксы и дальность атаки не меняются.
 */
public class BoxesModule extends Module {

    public final Setting.Mode who = add(new Setting.Mode("Кого рисовать", 0, "Игроки", "Игроки и мобы", "Только цель боя"));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Bool fill = add(new Setting.Bool("Заливка", true));
    public final Setting.Num fillAlpha = add(new Setting.Num("Прозрачность заливки %", 22, 5, 70, 1));
    public final Setting.Bool outline = add(new Setting.Bool("Обводка", true));
    public final Setting.Num outlineAlpha = add(new Setting.Num("Прозрачность обводки %", 95, 10, 100, 5));
    public final Setting.Num thick = add(new Setting.Num("Толщина линий", 0.02, 0.01, 0.06, 0.01));
    public final Setting.Bool eyeLine = add(new Setting.Bool("Линия взгляда", true));
    public final Setting.Bool hitRed = add(new Setting.Bool("Красный при уроне", true));
    public final Setting.Num range = add(new Setting.Num("Дальность", 32, 8, 64, 4));

    public BoxesModule() {
        super("Боксы", false, "Эффекты");
    }
}
