package com.you.visuals.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Помощники для 2D-отрисовки: прямоугольники, текст, полоска, работа с цветом. */
public final class RenderUtil {

    private RenderUtil() { }

    /** Прямоугольник со срезанными углами (имитация скругления). Цвет ARGB. */
    public static void roundRect(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1 + 2, y1, x2 - 2, y2, color);
        g.fill(x1, y1 + 2, x2, y2 - 2, color);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, color);
    }

    /** Прямоугольник по левому верхнему углу и размеру. */
    public static void rect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    /** Текст стандартным шрифтом игры. */
    public static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, s, x, y, color);
    }

    public static int textWidth(String s) {
        return Minecraft.getInstance().font.width(s);
    }

    /** Полоска: фон + заливка на долю ratio (0..1). */
    public static void bar(GuiGraphics g, int x, int y, int w, int h, float ratio, int color) {
        ratio = Math.max(0f, Math.min(1f, ratio));
        g.fill(x, y, x + w, y + h, 0xFF2A2A2E);
        g.fill(x, y, x + Math.round(w * ratio), y + h, color);
    }

    /** Умножает прозрачность цвета ARGB на mul (0..1). */
    public static int withAlpha(int argb, float mul) {
        mul = Math.max(0f, Math.min(1f, mul));
        int a = (int) (((argb >>> 24) & 0xFF) * mul);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    /** Плавный переход между двумя цветами ARGB, t от 0 до 1. */
    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
        int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
        int gr = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
        int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (gr << 8) | b;
    }
}
