package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Компактная панель: FPS, координаты и реальное время. */
public class InfoHudModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Bool fps = add(new Setting.Bool("FPS", true));
    public final Setting.Bool coords = add(new Setting.Bool("Координаты", true));
    public final Setting.Bool clock = add(new Setting.Bool("Время", true));
    public final Setting.Num offX = add(new Setting.Num("Отступ слева", 10, 0, 400, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ сверху", 10, 0, 300, 1));

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private long windowStart = System.nanoTime();
    private int frames;
    private int shownFps;

    public InfoHudModule() {
        super("Инфо-панель", true, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Считаем FPS сами: кадры за последнюю секунду
        frames++;
        long now = System.nanoTime();
        if (now - windowStart >= 1_000_000_000L) {
            shownFps = frames;
            frames = 0;
            windowStart = now;
        }

        List<String> lines = new ArrayList<>();
        if (fps.value) lines.add("FPS " + shownFps);
        if (coords.value) {
            lines.add(String.format("XYZ %d %d %d", mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ()));
        }
        if (clock.value) lines.add(LocalTime.now().format(FMT));
        if (lines.isEmpty()) return;

        int w = 0;
        for (String l : lines) w = Math.max(w, RenderUtil.textWidth(l));
        int x = (int) offX.value;
        int y = (int) offY.value;
        int h = lines.size() * 12 + 8;

        RenderUtil.roundRect(g, x, y, x + w + 16, y + h, 0xC0121214);
        g.fill(x, y + 3, x + 2, y + h - 3, color.argb());
        int ty = y + 5;
        for (String l : lines) {
            RenderUtil.text(g, l, x + 8, ty, 0xFFFFFFFF);
            ty += 12;
        }
    }
}
