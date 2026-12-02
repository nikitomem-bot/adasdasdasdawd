package com.you.visuals.module.impl;

import com.you.visuals.module.ClickTracker;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Маленькая панель: клики в секунду (левая и правая кнопки). */
public class CpsModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xF2D338));
    public final Setting.Num offX = add(new Setting.Num("Отступ слева", 10, 0, 500, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ снизу", 60, 0, 400, 1));

    public CpsModule() {
        super("CPS", false, "Бой");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        if (Minecraft.getInstance().player == null) return;
        String text = "CPS " + ClickTracker.leftCps() + " | " + ClickTracker.rightCps();
        int w = RenderUtil.textWidth(text) + 16;
        int x = (int) offX.value;
        int y = g.guiHeight() - (int) offY.value - 18;
        RenderUtil.roundRect(g, x, y, x + w, y + 18, 0xC0121214);
        g.fill(x, y + 3, x + 2, y + 15, color.argb());
        RenderUtil.text(g, text, x + 8, y + 5, 0xFFFFFFFF);
    }
}
