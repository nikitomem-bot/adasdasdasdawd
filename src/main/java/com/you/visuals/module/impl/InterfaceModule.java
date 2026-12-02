package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Внешний вид меню: цвета, прозрачность, затемнение, скорость анимаций. */
public class InterfaceModule extends Module {

    public final Setting.Color accent = add(new Setting.Color("Цвет меню (акцент)", 0xE0383E));
    public final Setting.Color panel = add(new Setting.Color("Цвет панели", 0x121214, Setting.Color.DARK));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность панели %", 94, 40, 100, 2));
    public final Setting.Num dim = add(new Setting.Num("Затемнение фона %", 44, 0, 80, 4));
    public final Setting.Num animSpeed = add(new Setting.Num("Скорость анимаций", 1, 0.5, 3, 0.25));

    public InterfaceModule() {
        super("Вид меню", true, "Меню");
    }

    @Override
    public boolean canToggle() {
        return false;
    }
}
