package com.you.visuals.gui;

import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.MainMenuModule;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Своё главное меню: анимированный фон и кнопки в выбранном месте экрана.
 * Заменяет обычное меню игры (подмена в MinecraftMixin). Настройки: вкладка «Меню» → «Главное меню».
 */
public class VisualsTitleScreen extends Screen {

    /** Кнопка: подпись, действие и область на экране. */
    private static final class Btn {
        final String label;
        final Runnable action;
        int x, y, w, h;

        Btn(String label, Runnable action) {
            this.label = label;
            this.action = action;
        }

        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Btn> buttons = new ArrayList<>();
    private final Map<Btn, Float> hover = new HashMap<>();
    private final long start = System.nanoTime();
    private long lastNanos = System.nanoTime();

    // Звёзды для фона «Звёздное небо»: x, y (доли экрана), размер, скорость, фаза
    private final float[][] stars = new float[110][5];

    public VisualsTitleScreen() {
        super(Component.literal("Wastes Visuals"));
        Random r = new Random(42);
        for (float[] s : stars) {
            s[0] = r.nextFloat();
            s[1] = r.nextFloat();
            s[2] = 1 + r.nextInt(2);
            s[3] = 0.2f + r.nextFloat();
            s[4] = r.nextFloat() * 6.28f;
        }
        Minecraft mc = Minecraft.getInstance();
        buttons.add(new Btn("Одиночная игра", () -> mc.setScreen(new SelectWorldScreen(this))));
        buttons.add(new Btn("Мультиплеер", () -> mc.setScreen(new JoinMultiplayerScreen(this))));
        buttons.add(new Btn("Настройки", () -> mc.setScreen(new OptionsScreen(this, mc.options))));
        buttons.add(new Btn("Меню Wastes", () -> mc.setScreen(new ClickGui())));
        buttons.add(new Btn("Выход", mc::stop));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false; // из главного меню по Esc не выходим
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Btn b : buttons) {
                if (b.contains(event.x(), event.y())) {
                    b.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    // ---------- Рисование ----------

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        MainMenuModule cfg = ModuleManager.mainMenu();
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        float speed = cfg != null ? (float) cfg.speed.value : 1f;
        float time = (now - start) / 1_000_000_000f * speed;
        int accent = 0xFF000000 | (cfg != null ? cfg.color.rgb : 0xA855F7);
        int bg = cfg != null ? cfg.background.index : 0;
        int layout = cfg != null ? cfg.layout.index : 0;

        drawBackground(g, accent, time, bg);
        layoutButtons(layout);
        drawLogo(g, accent, layout);
        drawButtons(g, accent, mx, my, dt);

        // Приветствие и подпись
        String hi = "Привет, " + Minecraft.getInstance().getUser().getName() + "!";
        RenderUtil.text(g, hi, (width - RenderUtil.textWidth(hi)) / 2, 8, RenderUtil.withAlpha(0xFFFFFFFF, 0.85f));
        RenderUtil.text(g, "Wastes Visuals", 8, height - 14, RenderUtil.withAlpha(0xFFFFFFFF, 0.45f));
    }

    private void drawBackground(GuiGraphics g, int accent, float time, int mode) {
        g.fillGradient(0, 0, width, height, RenderUtil.lerp(0xFF05050A, accent, 0.16f), 0xFF030306);
        switch (mode) {
            case 1 -> drawStars(g, accent, time);
            case 2 -> drawGrid(g, accent, time);
            default -> drawBlobs(g, accent, time);
        }
    }

    /** Мягкие светящиеся пятна, плавно плывущие по экрану. */
    private void drawBlobs(GuiGraphics g, int accent, float time) {
        int[] cols = {accent, RenderUtil.lerp(accent, 0xFFFFFFFF, 0.35f), RenderUtil.lerp(accent, 0xFF3B82F6, 0.6f)};
        for (int i = 0; i < 3; i++) {
            float cx = width * (0.5f + 0.38f * (float) Math.sin(time * 0.3 + i * 2.1));
            float cy = height * (0.5f + 0.32f * (float) Math.cos(time * 0.23 + i * 1.7));
            glow(g, (int) cx, (int) cy, height * 0.5f, cols[i]);
        }
    }

    /** Круглое свечение из нескольких слоёв полупрозрачных строк. */
    private void glow(GuiGraphics g, int cx, int cy, float r, int color) {
        for (int layer = 0; layer < 4; layer++) {
            float rr = r * (1f - layer * 0.22f);
            int c = RenderUtil.withAlpha(color, 0.05f);
            for (float dy = -rr; dy < rr; dy += 3f) {
                float hw = (float) Math.sqrt(Math.max(0, rr * rr - dy * dy));
                g.fill((int) (cx - hw), (int) (cy + dy), (int) (cx + hw), (int) (cy + dy + 3), c);
            }
        }
    }

    private void drawStars(GuiGraphics g, int accent, float time) {
        g.fillGradient(0, (int) (height * 0.55f), width, height, 0x00000000, RenderUtil.withAlpha(accent, 0.28f));
        for (float[] s : stars) {
            float x = ((s[0] * width + time * 6f * s[3]) % width + width) % width;
            float y = s[1] * height;
            float tw = 0.45f + 0.55f * (float) Math.sin(time * 1.5 + s[4]);
            int c = RenderUtil.withAlpha(0xFFFFFFFF, Math.max(0.1f, tw));
            int sz = (int) s[2];
            g.fill((int) x, (int) y, (int) x + sz, (int) y + sz, c);
        }
    }

    private void drawGrid(GuiGraphics g, int accent, float time) {
        int line = RenderUtil.withAlpha(accent, 0.16f);
        for (int x = 0; x < width; x += 48) g.fill(x, 0, x + 1, height, line);
        float off = (time * 18f) % 48f;
        for (float y = off; y < height; y += 48f) g.fill(0, (int) y, width, (int) y + 1, line);
        g.fillGradient(0, (int) (height * 0.6f), width, height, 0x00000000, RenderUtil.withAlpha(accent, 0.22f));
    }

    private void drawLogo(GuiGraphics g, int accent, int layout) {
        String logo = "W A S T E S   V I S U A L S";
        int lw = RenderUtil.textWidth(logo);
        int bx = buttons.get(0).x;
        int by = buttons.get(0).y;
        int lx, ly;
        if (layout == 3) { // ряд снизу: логотип по центру выше
            lx = (width - lw) / 2;
            ly = height / 2 - 30;
        } else {
            lx = bx;
            ly = by - 34;
        }
        // «Жирный» текст: рисуем со сдвигом и подсветкой
        RenderUtil.text(g, logo, lx + 1, ly + 1, RenderUtil.withAlpha(accent, 0.5f));
        RenderUtil.text(g, logo, lx, ly, 0xFFFFFFFF);
        g.fill(lx, ly + 12, lx + lw, ly + 14, accent);
    }

    /** Расставляет кнопки по выбранному расположению. */
    private void layoutButtons(int layout) {
        int n = buttons.size();
        if (layout == 3) { // в ряд снизу
            int w = 112, h = 24, gap = 8;
            int total = n * w + (n - 1) * gap;
            int x = (width - total) / 2;
            int y = height - 70;
            for (Btn b : buttons) {
                b.x = x; b.y = y; b.w = w; b.h = h;
                x += w + gap;
            }
            return;
        }
        int w = 170, h = 24, gap = 8;
        int total = n * h + (n - 1) * gap;
        int y = (height - total) / 2 + 20;
        int x = switch (layout) {
            case 1 -> (width - w) / 2;
            case 2 -> width - w - 60;
            default -> 60;
        };
        for (Btn b : buttons) {
            b.x = x; b.y = y; b.w = w; b.h = h;
            y += h + gap;
        }
    }

    private void drawButtons(GuiGraphics g, int accent, int mx, int my, float dt) {
        for (Btn b : buttons) {
            boolean hov = b.contains(mx, my);
            float cur = hover.getOrDefault(b, 0f);
            cur += ((hov ? 1f : 0f) - cur) * Math.min(1f, dt * 14f);
            hover.put(b, cur);

            int base = 0xB0101014;
            int over = RenderUtil.withAlpha(accent, 0.55f);
            RenderUtil.roundRect(g, b.x, b.y, b.x + b.w, b.y + b.h, RenderUtil.lerp(base, over, cur));
            // Полоска акцента слева выезжает при наведении
            int bar = 2 + Math.round(cur * 3);
            g.fill(b.x, b.y + 3, b.x + bar, b.y + b.h - 3, accent);
            int tw = RenderUtil.textWidth(b.label);
            RenderUtil.text(g, b.label, b.x + (b.w - tw) / 2, b.y + (b.h - 8) / 2, 0xFFFFFFFF);
        }
    }
}
