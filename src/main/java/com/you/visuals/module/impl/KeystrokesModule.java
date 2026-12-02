package com.you.visuals.module.impl;

import com.you.visuals.module.ClickTracker;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Клавиши WASD, пробел и кнопки мыши на экране, с плавной подсветкой и CPS. */
public class KeystrokesModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет нажатия", 0xA855F7));
    public final Setting.Bool mouse = add(new Setting.Bool("Показывать мышь и CPS", true));
    public final Setting.Num size = add(new Setting.Num("Размер клавиши", 22, 16, 30, 2));
    public final Setting.Num offX = add(new Setting.Num("Отступ слева", 10, 0, 500, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ снизу", 90, 0, 400, 1));

    // Плавная подсветка: 0 отпущена, 1 нажата. Порядок: W A S D пробел ЛКМ ПКМ
    private final float[] glow = new float[7];
    private long last = System.nanoTime();

    public KeystrokesModule() {
        super("Keystrokes", false, "Бой");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;

        boolean[] down = {
                mc.options.keyUp.isDown(), mc.options.keyLeft.isDown(), mc.options.keyDown.isDown(),
                mc.options.keyRight.isDown(), mc.options.keyJump.isDown(),
                mc.options.keyAttack.isDown(), mc.options.keyUse.isDown()
        };
        for (int i = 0; i < glow.length; i++) {
            glow[i] += ((down[i] ? 1f : 0f) - glow[i]) * Math.min(1f, dt * 18f);
        }

        int s = (int) size.value;
        int gap = 3;
        int x0 = (int) offX.value;
        int totalH = s * 3 + gap * 3 + (mouse.value ? s + gap : 0);
        int y0 = g.guiHeight() - (int) offY.value - totalH;

        key(g, "W", x0 + s + gap, y0, s, s, glow[0]);
        key(g, "A", x0, y0 + s + gap, s, s, glow[1]);
        key(g, "S", x0 + s + gap, y0 + s + gap, s, s, glow[2]);
        key(g, "D", x0 + (s + gap) * 2, y0 + s + gap, s, s, glow[3]);
        key(g, "_", x0, y0 + (s + gap) * 2, s * 3 + gap * 2, s - 6, glow[4]);
        if (mouse.value) {
            int my = y0 + (s + gap) * 2 + s - 6 + gap;
            int w = (s * 3 + gap * 2 - gap) / 2;
            key(g, "ЛКМ " + ClickTracker.leftCps(), x0, my, w, s, glow[5]);
            key(g, "ПКМ " + ClickTracker.rightCps(), x0 + w + gap, my, w, s, glow[6]);
        }
    }

    private void key(GuiGraphics g, String label, int x, int y, int w, int h, float t) {
        int base = 0xB0121214;
        int on = RenderUtil.withAlpha(color.argb(), 0.9f);
        RenderUtil.roundRect(g, x, y, x + w, y + h, RenderUtil.lerp(base, on, t));
        int tw = RenderUtil.textWidth(label);
        RenderUtil.text(g, label, x + (w - tw) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }
}
