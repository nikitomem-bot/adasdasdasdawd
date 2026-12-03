package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Орбитальные эффекты вокруг цели боя: наклонные вращающиеся кольца (как гироскоп),
 * изогнутые лезвия-дуги и парящие звёздочки. Рисует WorldFx в 3D с тестом глубины:
 * за стенами и блоками их не видно.
 */
public class OrbitFxModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Bool gyro = add(new Setting.Bool("Кольца-гироскоп", true));
    public final Setting.Bool wings = add(new Setting.Bool("Крылья", true));
    public final Setting.Bool bodyRing = add(new Setting.Bool("Кольцо вокруг тела", true));
    public final Setting.Bool blades = add(new Setting.Bool("Лезвия-дуги", true));
    public final Setting.Bool stars = add(new Setting.Bool("Звёздочки", true));
    public final Setting.Num radius = add(new Setting.Num("Радиус", 1.0, 0.6, 2.5, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 10, 1));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 80, 10, 100, 5));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));

    public OrbitFxModule() {
        super("Орбитальные эффекты", false, "Эффекты");
    }
}
