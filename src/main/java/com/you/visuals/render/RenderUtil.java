package com.you.visuals.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Мелкие помощники для 2D-отрисовки: «скруглённый» прямоугольник, текст, полоска. */
public final class RenderUtil {

    private RenderUtil() { }

    /** Прямоугольник со срезанными углами (имитация скругления). Цвет ARGB. */
    public static void roundRect(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1 + 2, y1, x2 - 2, y2, color);
        g.fill(x1, y1 + 2, x2, y2 - 2, color);
        g.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, color);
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
}
