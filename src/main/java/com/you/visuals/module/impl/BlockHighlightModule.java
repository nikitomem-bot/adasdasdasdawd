package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Подсветка блока, на который смотришь: заливка и контур. Рисует WorldFx (за стенами не видно). */
public class BlockHighlightModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0x36C5D6));
    public final Setting.Bool fill = add(new Setting.Bool("Заливка", true));
    public final Setting.Num fillAlpha = add(new Setting.Num("Прозрачность заливки %", 25, 5, 70, 1));
    public final Setting.Bool outline = add(new Setting.Bool("Контур", true));
    public final Setting.Num outlineAlpha = add(new Setting.Num("Прозрачность контура %", 95, 10, 100, 5));
    public final Setting.Bool pulse = add(new Setting.Bool("Пульсация", true));

    public BlockHighlightModule() {
        super("Подсветка блока", false, "Мир");
    }
}
