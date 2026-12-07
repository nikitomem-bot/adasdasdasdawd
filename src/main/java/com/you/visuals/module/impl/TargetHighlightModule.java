package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Подсветка цели боя: светящаяся рамка, вращающийся ромб, полумесяцы по бокам
 * или парящие алмазы. Фигуры всегда повёрнуты лицом к камере. Рисует WorldFx в 3D
 * с тестом глубины: за стенами и блоками подсветка НЕ видна.
 */
public class TargetHighlightModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Режим", 0, "Рамка", "Ромб", "Полумесяцы", "Алмазы"));
    public final Setting.Color color = add(new Setting.Color("Цвет 1", 0x2FE6FF));
    public final Setting.Color color2 = add(new Setting.Color("Цвет 2", 0x3B82F6));
    public final Setting.Num size = add(new Setting.Num("Размер", 1, 0.6, 2, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость", 3, 1, 10, 1));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 95, 10, 100, 5));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));

    public TargetHighlightModule() {
        super("Подсветка цели", false, "Эффекты");
    }
}
