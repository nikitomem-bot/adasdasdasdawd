package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Эффект цели боя в трёх режимах: «Призраки» (светящиеся кометы кружат вокруг цели),
 * «Кольца» (кольцо ходит вверх-вниз по телу) и «Осколки стекла» (кристаллы вокруг цели).
 * Рисует WorldFx в 3D с тестом глубины: за стенами и блоками эффект НЕ виден.
 */
public class TargetEspModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Режим", 0, "Призраки", "Кольца", "Осколки стекла"));
    public final Setting.Color color = add(new Setting.Color("Цвет 1", 0x4D9BFF));
    public final Setting.Color color2 = add(new Setting.Color("Цвет 2", 0xA855F7));
    public final Setting.Num size = add(new Setting.Num("Размер", 1, 0.6, 2, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость", 4, 1, 10, 1));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 90, 10, 100, 5));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));

    public TargetEspModule() {
        super("Эффект цели", false, "Эффекты");
    }
}
