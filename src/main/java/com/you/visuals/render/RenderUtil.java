package com.you.visuals.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Помощники для 2D-отрисовки: прямоугольники, текст, полоска, работа с цветом. */
public final class RenderUtil {

    private RenderUtil() { }

    /** Радиус скругления в пикселях GUI (задаётся в «Вид меню» → «Скругление углов»). */
    public static int radius = 4;

    /**
     * Прямоугольник со скруглёнными углами. Края сглажены: крайний пиксель каждой строки
     * получает прозрачность по доле покрытия, поэтому углы выглядят плавными, а не ступеньками.
     * Цвет ARGB.
     */
    public static void roundRect(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        int w = x2 - x1, h = y2 - y1;
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x1, y1, x2, y2, color);
            return;
        }
        // Середина без скруглений
        g.fill(x1, y1 + r, x2, y2 - r, color);
        for (int i = 0; i < r; i++) {
            // Строка i сверху: расстояние до центра дуги по вертикали
            double dy = r - i - 0.5;
            double inset = r - Math.sqrt(Math.max(0, (double) r * r - dy * dy));
            int ix = (int) Math.floor(inset);
            float cover = 1f - (float) (inset - ix); // насколько закрашен крайний пиксель
            int edge = withAlpha(color, cover);
            // верхняя строка
            if (x2 - ix - 1 > x1 + ix + 1) {
                g.fill(x1 + ix + 1, y1 + i, x2 - ix - 1, y1 + i + 1, color);
                g.fill(x1 + ix + 1, y2 - i - 1, x2 - ix - 1, y2 - i, color);
            }
            g.fill(x1 + ix, y1 + i, x1 + ix + 1, y1 + i + 1, edge);
            g.fill(x2 - ix - 1, y1 + i, x2 - ix, y1 + i + 1, edge);
            g.fill(x1 + ix, y2 - i - 1, x1 + ix + 1, y2 - i, edge);
            g.fill(x2 - ix - 1, y2 - i - 1, x2 - ix, y2 - i, edge);
        }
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
