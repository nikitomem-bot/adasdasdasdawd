package com.you.visuals.gui;

import com.you.visuals.config.ConfigManager;
import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import com.you.visuals.module.impl.InterfaceModule;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Меню настроек (правый Shift открывает, Esc закрывает).
 * Слева список модулей, справа настройки выбранного в две колонки.
 * Есть плавные анимации: появление, наведение, галочки, ползунки.
 * Цвета и прозрачность берутся из модуля «Вид меню».
 */
public class ClickGui extends Screen {

    private static final int W = 440, H = 280;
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
    private final Map<Object, Float> anims = new HashMap<>();
    // Помним, где ты был, пока игра открыта: раздел и модуль
    private static Module lastSelected;
    private static String lastCategory;

    private Module selected = ModuleManager.all().get(0);
    private String category = selected.getCategory();
    private Hit dragging;
    private float openT = 0f;
    private long lastNanos = System.nanoTime();
    private float dt;
    private float speed = 1f;

    public ClickGui() {
        super(Component.literal("Wastes Visuals"));
        // Возвращаемся в тот раздел и к тому модулю, где закрыли меню
        if (lastSelected != null && ModuleManager.all().contains(lastSelected)) {
            selected = lastSelected;
            category = lastSelected.getCategory();
        }
        if (lastCategory != null && ModuleManager.categories().contains(lastCategory)) {
            category = lastCategory;
            if (!selected.getCategory().equals(category)) {
                for (Module m : ModuleManager.all()) {
                    if (m.getCategory().equals(category)) {
                        selected = m;
                        break;
                    }
                }
            }
        }
    }

    /** При закрытии меню автоматически сохраняем текущие настройки в конфиг default. */
    @Override
    public void removed() {
        super.removed();
        lastSelected = selected;
        lastCategory = category;
        ConfigManager.save("default");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------- Ввод мыши ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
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

    // ---------- Анимации ----------

    /** Плавно приближает сохранённое значение к target (скорость зависит от настройки). */
    private float anim(Object key, float target) {
        float cur = anims.getOrDefault(key, target);
        cur += (target - cur) * Math.min(1f, dt * speed * 14f);
        anims.put(key, cur);
        return cur;
    }

    private static boolean inside(int mx, int my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx < x2 && my >= y1 && my < y2;
    }

    // ---------- Рисование ----------

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        hits.clear();
        InterfaceModule ui = ModuleManager.ui();
        RenderUtil.radius = (int) ui.corner.value;

        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        speed = ui.animSpeed.f();

        // Анимация появления: плавное проявление и всплытие снизу
        openT = Math.min(1f, openT + dt * speed * 4f);
        float e = 1f - (1f - openT) * (1f - openT) * (1f - openT);
        int yOff = Math.round((1f - e) * 14f);

        int accent = ui.accentArgb();
        int panelRgb = ui.panelArgb();
        int panelCol = RenderUtil.withAlpha(panelRgb, (float) (ui.opacity.value / 100.0) * e);
        int card = RenderUtil.withAlpha(RenderUtil.lerp(panelRgb, 0xFFFFFFFF, 0.07f), e);
        int cardHover = RenderUtil.withAlpha(RenderUtil.lerp(panelRgb, 0xFFFFFFFF, 0.16f), e);
        int off = RenderUtil.withAlpha(RenderUtil.lerp(panelRgb, 0xFFFFFFFF, 0.25f), e);
        int text = RenderUtil.withAlpha(TEXT, e);
        int muted = RenderUtil.withAlpha(MUTED, e);

        int h = Math.min(H, height - 10);
        int px = (width - W) / 2;
        int py = (height - h) / 2 + yOff;

        // Затемнение фона
        g.fill(0, 0, width, height, RenderUtil.withAlpha(0xFF000000, (float) (ui.dim.value / 100.0) * e));

        // Панель
        RenderUtil.roundRect(g, px, py, px + W, py + h, panelCol);
        RenderUtil.text(g, "Wastes Visuals", px + 10, py + 8, text);
        String hint = "Esc - закрыть";
        RenderUtil.text(g, hint, px + W - 10 - RenderUtil.textWidth(hint), py + 8, muted);
        if (ui.headerLine.value) g.fill(px, py + 22, px + W, py + 24, RenderUtil.withAlpha(accent, e));

        // --- Вкладки-разделы ---
        int tx = px + 10;
        for (String cat : ModuleManager.categories()) {
            int tw = RenderUtil.textWidth(cat) + 16;
            boolean selC = cat.equals(category);
            boolean hovC = inside(mx, my, tx, py + 28, tx + tw, py + 46);
            float cv = anim("tab#" + cat, selC ? 1f : (hovC ? 0.5f : 0f));
            RenderUtil.roundRect(g, tx, py + 28, tx + tw, py + 46, RenderUtil.lerp(card, cardHover, cv));
            RenderUtil.text(g, cat, tx + 8, py + 33, text);
            if (selC) g.fill(tx + 4, py + 45, tx + tw - 4, py + 47, RenderUtil.withAlpha(accent, e));
            final String c = cat;
            hits.add(new Hit(tx, py + 28, tx + tw, py + 46, () -> selectCategory(c), null, 0, 0));
            tx += tw + 4;
        }

        // --- Левая колонка: модули выбранного раздела ---
        // Если в разделе много модулей, строки списка делаем компактнее, чтобы всё влезло
        int count = 0;
        for (Module mm : ModuleManager.all()) if (mm.getCategory().equals(category)) count++;
        int step = Math.max(15, Math.min(24, (h - 62) / Math.max(1, count)));
        int itemH = step - 4;
        int ly = py + 54;
        for (Module m : ModuleManager.all()) {
            if (!m.getCategory().equals(category)) continue;
            boolean sel = m == selected;
            boolean hov = inside(mx, my, px + 8, ly, px + 122, ly + itemH);
            float hv = anim(m, sel ? 1f : (hov ? 0.6f : 0f));
            int bg = RenderUtil.lerp(card, cardHover, hv);
            RenderUtil.roundRect(g, px + 8, ly, px + 122, ly + itemH, bg);
            if (sel) g.fill(px + 8, ly + 2, px + 10, ly + itemH - 2, RenderUtil.withAlpha(accent, e));

            int nameX = px + 16;
            if (m.canToggle()) {
                drawCheck(g, px + 15, ly + (itemH - 12) / 2, anim(m.getName() + "#on", m.isEnabled() ? 1f : 0f), accent, off, text, e);
                nameX = px + 34;
            }
            RenderUtil.text(g, m.getName(), nameX, ly + (itemH - 8) / 2, text);
            hits.add(new Hit(px + 8, ly, px + 122, ly + itemH, () -> selected = m, null, 0, 0));
            if (m.canToggle()) {
                hits.add(new Hit(px + 8, ly, px + 32, ly + itemH, m::toggle, null, 0, 0));
            }
            ly += step;
        }

        // --- Правая часть: настройки выбранного модуля, две колонки ---
        int areaX = px + 134;
        int colW = (W - 134 - 10 - 10) / 2;
        int startY = py + 68;
        int bottom = py + h - 10;
        RenderUtil.text(g, selected.getName(), areaX, py + 52, RenderUtil.withAlpha(accent, e));

        int col = 0;
        int sy = startY;
        for (Setting s : selected.getSettings()) {
            int rowH = rowHeight(s);
            if (sy + rowH > bottom && col == 0) {
                col = 1;
                sy = startY;
            }
            int sx = areaX + col * (colW + 10);

            if (s instanceof Setting.Bool b) {
                drawCheck(g, sx, sy + 2, anim(b, b.value ? 1f : 0f), accent, off, text, e);
                RenderUtil.text(g, b.name, sx + 18, sy + 4, text);
                hits.add(new Hit(sx, sy, sx + colW, sy + 18, () -> b.value = !b.value, null, 0, 0));
            } else if (s instanceof Setting.Num n) {
                RenderUtil.text(g, n.name, sx, sy, text);
                String v = n.step >= 1 ? String.valueOf((int) n.value) : String.format("%.2f", n.value);
                RenderUtil.text(g, v, sx + colW - RenderUtil.textWidth(v), sy + 10, muted);
                int ty = sy + 14;
                float target = (float) ((n.value - n.min) / (n.max - n.min));
                float ratio = anim(n, target);
                int trackW = colW - 34;
                RenderUtil.bar(g, sx, ty, trackW, 4, ratio, RenderUtil.withAlpha(accent, e));
                int hx = sx + Math.round(trackW * ratio);
                g.fill(hx - 2, ty - 3, hx + 2, ty + 7, text);
                hits.add(new Hit(sx - 3, ty - 8, sx + trackW + 3, ty + 12, null, n, sx, trackW));
            } else if (s instanceof Setting.Color c) {
                RenderUtil.text(g, c.name, sx, sy, text);
                int cx = sx;
                for (int rgb : c.palette) {
                    boolean chosen = rgb == c.rgb;
                    float sel = anim(c.name + rgb, chosen ? 1f : 0f);
                    int size = 12 + Math.round(sel * 2f);
                    g.fill(cx, sy + 12, cx + size, sy + 12 + size, RenderUtil.withAlpha(0xFF000000 | rgb, e));
                    if (chosen) g.fill(cx, sy + 12 + size + 1, cx + size, sy + 12 + size + 3, text);
                    final int pick = rgb;
                    hits.add(new Hit(cx, sy + 12, cx + 14, sy + 28, () -> c.rgb = pick, null, 0, 0));
                    cx += 16;
                }
            } else if (s instanceof Setting.Mode mode) {
                boolean hov = inside(mx, my, sx, sy, sx + colW, sy + 18);
                float hv = anim(mode, hov ? 1f : 0f);
                RenderUtil.roundRect(g, sx, sy, sx + colW, sy + 18, RenderUtil.lerp(card, cardHover, hv));
                String label = mode.name + ": " + mode.current();
                int tw = RenderUtil.textWidth(label);
                RenderUtil.text(g, label, sx + Math.max(4, (colW - tw) / 2), sy + 5, text);
                hits.add(new Hit(sx, sy, sx + colW, sy + 18, mode::next, null, 0, 0));
            } else if (s instanceof Setting.Button btn) {
                boolean hov = inside(mx, my, sx, sy, sx + colW, sy + 18);
                float hv = anim(btn, hov ? 1f : 0f);
                RenderUtil.roundRect(g, sx, sy, sx + colW, sy + 18,
                        RenderUtil.lerp(card, RenderUtil.withAlpha(accent, e), hv * 0.85f));
                int tw = RenderUtil.textWidth(btn.name);
                RenderUtil.text(g, btn.name, sx + (colW - tw) / 2, sy + 5, text);
                hits.add(new Hit(sx, sy, sx + colW, sy + 18, btn.action, null, 0, 0));
            }
            sy += rowH;
        }
    }

    private void selectCategory(String c) {
        category = c;
        for (Module m : ModuleManager.all()) {
            if (m.getCategory().equals(c)) {
                selected = m;
                break;
            }
        }
    }

    private static int rowHeight(Setting s) {
        if (s instanceof Setting.Num) return 30;
        if (s instanceof Setting.Color) return 38;
        if (s instanceof Setting.Button || s instanceof Setting.Mode) return 24;
        return 22;
    }

    /** Квадратик-галочка с плавной сменой цвета (t от 0 до 1). */
    private void drawCheck(GuiGraphics g, int x, int y, float t, int accent, int off, int text, float e) {
        int col = RenderUtil.lerp(off, RenderUtil.withAlpha(accent, e), t);
        g.fill(x, y, x + 12, y + 12, col);
        if (t > 0.5f) RenderUtil.text(g, "x", x + 3, y + 2, text);
    }
}
