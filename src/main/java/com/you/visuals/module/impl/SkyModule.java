package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Свой цвет неба (только у тебя на экране, сервер об этом не знает).
 * Цвет можно выбрать из палитры или включить плавную радугу.
 * Подмену цвета делает SkyRendererMixin.
 */
public class SkyModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет неба", 0xA855F7));
    public final Setting.Bool rainbow = add(new Setting.Bool("Радуга", false));
    public final Setting.Num rainbowSpeed = add(new Setting.Num("Скорость радуги", 3, 1, 10, 1));

    public SkyModule() {
        super("Небо", false, "Мир");
    }

    /** Итоговый цвет неба в формате ARGB. */
    public int skyArgb() {
        if (!rainbow.value) {
            return color.argb();
        }
        float hue = (System.currentTimeMillis() % 20000L) / 20000f * (float) rainbowSpeed.value;
        hue = hue - (float) Math.floor(hue);
        return 0xFF000000 | hsvToRgb(hue, 0.75f, 1f);
    }

    /** Перевод HSV в RGB (h, s, v от 0 до 1). */
    private static int hsvToRgb(float h, float s, float v) {
        float r = 0, g = 0, b = 0;
        int i = (int) (h * 6);
        float f = h * 6 - i;
        float p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }
}
