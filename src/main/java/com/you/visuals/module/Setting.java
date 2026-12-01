package com.you.visuals.module;

/** Базовый класс настройки модуля: галочка, число (ползунок), цвет, кнопка. */
public abstract class Setting {

    public final String name;

    protected Setting(String name) {
        this.name = name;
    }

    /** Галочка вкл/выкл. */
    public static class Bool extends Setting {
        public boolean value;

        public Bool(String name, boolean value) {
            super(name);
            this.value = value;
        }
    }

    /** Число с ползунком: от min до max с шагом step. */
    public static class Num extends Setting {
        public double value;
        public final double min, max, step;

        public Num(String name, double value, double min, double max, double step) {
            super(name);
            this.value = value;
            this.min = min;
            this.max = max;
            this.step = step;
        }

        public float f() {
            return (float) value;
        }

        /** Ставит значение с учётом границ и шага. */
        public void set(double v) {
            v = Math.max(min, Math.min(max, v));
            value = Math.round(v / step) * step;
        }
    }

    /** Цвет, выбираемый из палитры (RGB без альфы). */
    public static class Color extends Setting {
        public static final int[] PALETTE = {
                0xE0383E, 0xF28C28, 0xF2D338, 0x55C24A,
                0x36C5D6, 0x3B82F6, 0xA855F7, 0xFFFFFF
        };
        /** Тёмные цвета для фона панели. */
        public static final int[] DARK = {
                0x121214, 0x0B0B0D, 0x14202B, 0x1E1428,
                0x142014, 0x2B1414, 0x24242A, 0x000000
        };

        public int rgb;
        public final int[] palette;

        public Color(String name, int rgb) {
            this(name, rgb, PALETTE);
        }

        public Color(String name, int rgb, int[] palette) {
            super(name);
            this.rgb = rgb;
            this.palette = palette;
        }

        /** Цвет с полной непрозрачностью для отрисовки. */
        public int argb() {
            return 0xFF000000 | rgb;
        }
    }

    /** Кнопка, выполняющая действие (например, пресет положения). */
    public static class Button extends Setting {
        public final Runnable action;

        public Button(String name, Runnable action) {
            super(name);
            this.action = action;
        }
    }

    /** Выбор одного варианта из списка (клик переключает на следующий). */
    public static class Mode extends Setting {
        public final String[] options;
        public int index;

        public Mode(String name, int index, String... options) {
            super(name);
            this.index = index;
            this.options = options;
        }

        public String current() {
            return options[index];
        }

        public void next() {
            index = (index + 1) % options.length;
        }
    }
}
