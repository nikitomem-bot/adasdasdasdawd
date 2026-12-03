package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Внешний вид меню: готовые темы как в читах, свои цвета, прозрачность, анимации. */
public class InterfaceModule extends Module {

    private static final String[] THEMES = {"Свои цвета", "Pulse", "Aura", "Neon", "Ocean", "Mono"};
    // Для тем 1..5: цвет акцента и цвет панели
    private static final int[] THEME_ACCENT = {0, 0xA855F7, 0xE0383E, 0x55C24A, 0x36C5D6, 0xFFFFFF};
    private static final int[] THEME_PANEL = {0, 0x101018, 0x120C0E, 0x0B120B, 0x0B1620, 0x0B0B0D};

    public final Setting.Mode theme = add(new Setting.Mode("Тема", 0, THEMES));
    public final Setting.Color accent = add(new Setting.Color("Цвет меню (акцент)", 0xE0383E));
    public final Setting.Color panel = add(new Setting.Color("Цвет панели", 0x121214, Setting.Color.DARK));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность панели %", 94, 40, 100, 2));
    public final Setting.Num dim = add(new Setting.Num("Затемнение фона %", 44, 0, 80, 4));
    public final Setting.Num animSpeed = add(new Setting.Num("Скорость анимаций", 1, 0.5, 3, 0.25));
    public final Setting.Num corner = add(new Setting.Num("Скругление углов", 6, 0, 12, 1));
    public final Setting.Bool headerLine = add(new Setting.Bool("Полоса акцента под заголовком", true));

    public InterfaceModule() {
        super("Вид меню", true, "Меню");
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    /** Итоговый цвет акцента (ARGB): из темы или свой. */
    public int accentArgb() {
        return 0xFF000000 | (theme.index > 0 ? THEME_ACCENT[theme.index] : accent.rgb);
    }

    /** Итоговый цвет панели (ARGB): из темы или свой. */
    public int panelArgb() {
        return 0xFF000000 | (theme.index > 0 ? THEME_PANEL[theme.index] : panel.rgb);
    }
}
