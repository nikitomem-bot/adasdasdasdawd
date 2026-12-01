
package com.you.visuals.render;

/** Presets for the custom geometric effect renderer (not vanilla particles). */
public final class Fx {
    private Fx() { }
    public static final String[] KINDS = {
        "Неоновые осколки", "Гео-кубы", "Зелёные искры", "Красный импульс", "Кристаллы"
    };
    public static int tint(int kindIndex, int rgb) {
        return switch (kindIndex) {
            case 1 -> 0x42E6D0;
            case 2 -> 0x55F28A;
            case 3 -> 0xF04455;
            case 4 -> 0xB58CFF;
            default -> rgb;
        };
    }
}
