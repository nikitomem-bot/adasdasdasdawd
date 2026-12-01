package com.you.visuals.gui;

import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Меню настроек (открывается правым Shift, закрывается Esc).
 * Слева список модулей (галочка = вкл/выкл), справа настройки выбранного.
 * Мышь читаем напрямую каждый кадр, так меньше зависимостей от версии игры.
 */
public class ClickGui extends Screen {

    private static final int W = 380, H = 240;
    private static final int ACCENT = 0xFFE0383E;
    private static final int PANEL = 0xF0121214;
    private static final int CARD = 0xFF1B1B1F;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFF9A9AA2;

    private Module selected = ModuleManager.all().get(0);
    private boolean wasDown;
    private Setting.Num dragging;

    public ClickGui() {
        super(Component.literal("Visuals"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        boolean down = Minecraft.getInstance().mouseHandler.isLeftPressed();
        boolean click = down && !wasDown;
        wasDown = down;
        if (!down) dragging = null;

        int px = (width - W) / 2;
        int py = (height - H) / 2;

        g.fill(0, 0, width, height, 0x70000000);
        RenderUtil.roundRect(g, px, py, px + W, py + H, PANEL);
        RenderUtil.text(g, "Visuals", px + 10, py + 8, TEXT);
        RenderUtil.text(g, "Esc - закрыть", px + W - 80, py + 8, MUTED);
        g.fill(px, py + 22, px + W, py + 24, ACCENT);

        // --- Левая колонка: модули ---
        int ly = py + 32;
        for (Module m : ModuleManager.all()) {
            boolean sel = m == selected;
            RenderUtil.roundRect(g, px + 8, ly, px + 122, ly + 20, sel ? 0xFF2A2A30 : CARD);
            drawCheck(g, px + 13, ly + 5, m.isEnabled());
            RenderUtil.text(g, m.getName(), px + 32, ly + 6, TEXT);
            if (click && inside(mx, my, px + 8, ly, px + 122, ly + 20)) {
                if (mx < px + 30) m.toggle();
                else selected = m;
            }
            ly += 24;
        }

        // --- Правая часть: настройки выбранного модуля ---
        int sx = px + 134;
        int sw = W - 134 - 10;
        RenderUtil.text(g, selected.getName(), sx, py + 30, ACCENT);
        int sy = py + 46;
        for (Setting s : selected.getSettings()) {
            if (s instanceof Setting.Bool b) {
                drawCheck(g, sx, sy + 2, b.value);
                RenderUtil.text(g, b.name, sx + 20, sy + 4, TEXT);
                if (click && inside(mx, my, sx, sy, sx + sw, sy + 16)) b.value = !b.value;
                sy += 22;
            } else if (s instanceof Setting.Num n) {
                RenderUtil.text(g, n.name, sx, sy, TEXT);
                String v = n.step >= 1 ? String.valueOf((int) n.value) : String.format("%.2f", n.value);
                RenderUtil.text(g, v, sx + sw - RenderUtil.textWidth(v), sy, MUTED);
                int ty = sy + 12;
                if (click && inside(mx, my, sx, ty - 3, sx + sw, ty + 9)) dragging = n;
                if (dragging == n) n.set(n.min + (mx - sx) / (double) sw * (n.max - n.min));
                float ratio = (float) ((n.value - n.min) / (n.max - n.min));
                RenderUtil.bar(g, sx, ty, sw, 4, ratio, ACCENT);
                g.fill(sx + Math.round(sw * ratio) - 2, ty - 2, sx + Math.round(sw * ratio) + 2, ty + 6, TEXT);
                sy += 28;
            } else if (s instanceof Setting.Color c) {
                RenderUtil.text(g, c.name, sx, sy, TEXT);
                int cx = sx;
                for (int rgb : Setting.Color.PALETTE) {
                    g.fill(cx, sy + 12, cx + 16, sy + 28, 0xFF000000 | rgb);
                    if (rgb == c.rgb) {
                        g.fill(cx, sy + 29, cx + 16, sy + 31, TEXT);
                    }
                    if (click && inside(mx, my, cx, sy + 12, cx + 16, sy + 28)) c.rgb = rgb;
                    cx += 20;
                }
                sy += 38;
            }
        }
    }

    /** Квадратик-галочка. */
    private void drawCheck(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 12, y + 12, on ? ACCENT : 0xFF3A3A40);
        if (on) RenderUtil.text(g, "x", x + 3, y + 2, TEXT);
    }

    private static boolean inside(int mx, int my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }
}
