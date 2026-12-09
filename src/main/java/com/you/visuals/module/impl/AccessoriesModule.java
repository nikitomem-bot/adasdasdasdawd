package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Аксессуары на твоём персонаже: нимб, корона, крылья и хвост.
 * Видны только тебе (в виде от третьего лица на F5). Рисует WorldFx в 3D с тестом глубины.
 */
public class AccessoriesModule extends Module {

    public final Setting.Bool halo = add(new Setting.Bool("Нимб", true));
    public final Setting.Bool crown = add(new Setting.Bool("Корона", false));
    public final Setting.Bool wings = add(new Setting.Bool("Крылья", true));
    public final Setting.Mode wingStyle = add(new Setting.Mode("Стиль крыльев", 0, "Ангельские", "Драконьи", "Кристальные"));
    public final Setting.Bool tail = add(new Setting.Bool("Хвост", false));
    public final Setting.Color color = add(new Setting.Color("Цвет 1", 0xF2D338));
    public final Setting.Color color2 = add(new Setting.Color("Цвет 2", 0xA855F7));
    public final Setting.Num size = add(new Setting.Num("Размер", 1, 0.6, 1.8, 0.1));
    public final Setting.Num flap = add(new Setting.Num("Скорость взмаха", 2, 0.5, 6, 0.5));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 90, 20, 100, 5));
    public final Setting.Bool firstPerson = add(new Setting.Bool("Показывать от первого лица", false));

    public AccessoriesModule() {
        super("Аксессуары", false, "Мир");
    }
}
