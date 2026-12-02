package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** Свой HUD: полоска здоровья и брони в углу экрана. */
public class HealthHudModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Num offX = add(new Setting.Num("Отступ слева", 10, 0, 400, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ снизу", 50, 0, 300, 1));
    public final Setting.Bool showArmor = add(new Setting.Bool("Показывать броню", true));

    public HealthHudModule() {
        super("HUD здоровья", true, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;

        int w = 110;
        int x = (int) offX.value;
        int y = g.guiHeight() - (int) offY.value;
        boolean armor = showArmor.value && p.getArmorValue() > 0;
        int h = armor ? 34 : 20;

        RenderUtil.roundRect(g, x - 4, y - 4, x + w + 4, y + h, 0xC0121214);
        float hp = p.getHealth();
        float max = Math.max(1f, p.getMaxHealth());
        RenderUtil.text(g, String.format("HP %.1f / %.0f", hp, max), x, y, 0xFFFFFFFF);
        RenderUtil.bar(g, x, y + 11, w, 5, hp / max, color.argb());
        if (armor) {
            RenderUtil.bar(g, x, y + 21, w, 5, p.getArmorValue() / 20f, 0xFF8FA3B8);
            RenderUtil.text(g, "Броня " + p.getArmorValue(), x, y + 27, 0xFFB0B0B8);
        }
    }
}
