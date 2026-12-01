package com.you.visuals.gui;

import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Меню настроек (открывается правым Shift, закрывается Esc).
 * Слева список модулей, справа настройки выбранного.
 * Кадр рисуется заново, а области для кликов запоминаются в списке hits;
 * клики и перетаскивание ловим штатными методами экрана.
 */
public class ClickGui extends Screen {

    private static final int W = 380, H = 240;
    private static final int ACCENT = 0xFFE0383E;
    private static final int PANEL = 0xF0121214;
    private static final int CARD = 0xFF1B1B1F;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFF9A9AA2;

    /** Кликабельная область: обычная (action) или ползунок (slider). */
    private static final class Hit {
        final int x1, y1, x2, y2;
        final Runnable action;
        final Setting.Num slider;
        final int trackX, trackW;

        Hit(int x1, int y1, int x2, int y2, Runnable action, Setting.Num slider, int trackX, int trackW) {
            this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
            this.action = action; this.slider = slider;
            this.trackX = trackX; this.trackW = trackW;
        }

        boolean contains(double x, double y) {
            return x >= x1 && x < x2 && y >= y1 && y < y2;
        }
    }

    private final List<Hit> hits = new ArrayList<>();
    private Module selected = ModuleManager.all().get(0);
    private Hit dragging;

    public ClickGui() {
        super(Component.literal("Visuals"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------- Ввод мыши ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            // Перебираем с конца, чтобы верхние области имели приоритет
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(event.x(), event.y())) {
                    if (h.slider != null) {
                        dragging = h;
                        updateSlider(h, event.x());
                    } else {
                        h.action.run();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            updateSlider(dragging, event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    private static void updateSlider(Hit h, double mouseX) {
        double t = (mouseX - h.trackX) / h.trackW;
        h.slider.set(h.slider.min + t * (h.slider.max - h.slider.min));
    }

    // ---------- Рисование ----------

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        hits.clear();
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
            hits.add(new Hit(px + 8, ly, px + 122, ly + 20, () -> selected = m, null, 0, 0));
            hits.add(new Hit(px + 8, ly, px + 30, ly + 20, m::toggle, null, 0, 0));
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
                hits.add(new Hit(sx, sy, sx + sw, sy + 18, () -> b.value = !b.value, null, 0, 0));
                sy += 22;
            } else if (s instanceof Setting.Num n) {
                RenderUtil.text(g, n.name, sx, sy, TEXT);
                String v = n.step >= 1 ? String.valueOf((int) n.value) : String.format("%.2f", n.value);
                RenderUtil.text(g, v, sx + sw - RenderUtil.textWidth(v), sy, MUTED);
                int ty = sy + 14;
                float ratio = (float) ((n.value - n.min) / (n.max - n.min));
                RenderUtil.bar(g, sx, ty, sw, 4, ratio, ACCENT);
                int hx = sx + Math.round(sw * ratio);
                g.fill(hx - 2, ty - 3, hx + 2, ty + 7, TEXT);
                // Область ползунка высокая, чтобы легко попадать
                hits.add(new Hit(sx - 4, ty - 8, sx + sw + 4, ty + 12, null, n, sx, sw));
                sy += 30;
            } else if (s instanceof Setting.Color c) {
                RenderUtil.text(g, c.name, sx, sy, TEXT);
                int cx = sx;
                for (int rgb : Setting.Color.PALETTE) {
                    g.fill(cx, sy + 12, cx + 16, sy + 28, 0xFF000000 | rgb);
                    if (rgb == c.rgb) g.fill(cx, sy + 29, cx + 16, sy + 31, TEXT);
                    final int chosen = rgb;
                    hits.add(new Hit(cx, sy + 12, cx + 16, sy + 28, () -> c.rgb = chosen, null, 0, 0));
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
}
