package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Водяной знак: капсула сверху по центру с названием, ником, FPS и временем. */
public class WatermarkModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Bool nick = add(new Setting.Bool("Ник", true));
    public final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    public final Setting.Bool clock = add(new Setting.Bool("Время", true));
    public final Setting.Num offY = add(new Setting.Num("Отступ сверху", 6, 0, 200, 1));

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm");
    private long windowStart = System.nanoTime();
    private int frames;
    private int shownFps;

    public WatermarkModule() {
        super("Водяной знак", false, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        frames++;
        long now = System.nanoTime();
        if (now - windowStart >= 1_000_000_000L) {
            shownFps = frames;
            frames = 0;
            windowStart = now;
        }
        StringBuilder sb = new StringBuilder("Wastes Visuals");
        if (nick.value) sb.append("  |  ").append(mc.getUser().getName());
        if (fps.value) sb.append("  |  ").append(shownFps).append(" fps");
        if (clock.value) sb.append("  |  ").append(LocalTime.now().format(FMT));
        String text = sb.toString();
        int w = RenderUtil.textWidth(text) + 20;
        int x = (g.guiWidth() - w) / 2;
        int y = (int) offY.value;
        RenderUtil.roundRect(g, x, y, x + w, y + 18, 0xC0121214);
        g.fill(x + 8, y + 16, x + w - 8, y + 17, color.argb()); // тонкая линия акцента снизу
        RenderUtil.text(g, text, x + 10, y + 5, 0xFFFFFFFF);
    }
}
