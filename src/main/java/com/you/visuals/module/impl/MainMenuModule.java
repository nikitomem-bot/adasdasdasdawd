package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Настройки своего главного меню: фон, расположение кнопок, цвет и скорость анимации. */
public class MainMenuModule extends Module {

    public final Setting.Bool enabledScreen = add(new Setting.Bool("Свой экран главного меню", true));
    public final Setting.Mode layout = add(new Setting.Mode("Кнопки", 0, "Слева", "По центру", "Справа", "Снизу в ряд"));
    public final Setting.Mode background = add(new Setting.Mode("Фон", 0, "Свечения", "Звёздное небо", "Сетка"));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Num speed = add(new Setting.Num("Скорость анимации", 1, 0.5, 3, 0.25));

    public MainMenuModule() {
        super("Главное меню", true, "Меню");
    }

    @Override
    public boolean canToggle() {
        return false;
    }
}
