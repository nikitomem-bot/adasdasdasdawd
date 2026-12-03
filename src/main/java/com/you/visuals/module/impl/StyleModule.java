package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Версия оформления 3D-эффектов: новая (с улучшениями) или старая (как было раньше). */
public class StyleModule extends Module {

    public final Setting.Mode version = add(new Setting.Mode("Версия визуалов", 0, "Новая", "Старая"));

    public StyleModule() {
        super("Стиль эффектов", true, "Эффекты");
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    public boolean old() {
        return version.index == 1;
    }
}
