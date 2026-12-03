package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Вращающаяся конусная шляпа над головой цели или игроков. Рисует WorldFx в 3D. */
public class HatModule extends Module {

    public final Setting.Mode who = add(new Setting.Mode("Кому", 0, "Цель боя", "Все игроки"));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0xF2D338));
    public final Setting.Bool rainbow = add(new Setting.Bool("Радуга", false));
    public final Setting.Num size = add(new Setting.Num("Размер", 1, 0.5, 2, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 3, 1, 10, 1));

    public HatModule() {
        super("Шляпа", false, "Мир");
    }
}
