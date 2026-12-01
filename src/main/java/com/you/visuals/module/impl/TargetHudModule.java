package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** Target HUD: окошко с ником и здоровьем цели, на которую смотришь. */
public class TargetHudModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Num offX = add(new Setting.Num("Сдвиг от центра X", 30, -300, 300, 1));
    public final Setting.Num offY = add(new Setting.Num("Сдвиг от центра Y", 30, -200, 200, 1));
    public final Setting.Num holdSec = add(new Setting.Num("Держать после взгляда (сек)", 3, 0, 10, 1));

    private LivingEntity target;
    private long lastSeen;

    public TargetHudModule() {
        super("Target HUD", true);
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Цель = существо под прицелом; запоминаем на несколько секунд
        if (mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            target = le;
            lastSeen = System.currentTimeMillis();
        }
        if (target == null || !target.isAlive()
                || System.currentTimeMillis() - lastSeen > holdSec.value * 1000) {
            target = null;
            return;
        }

        int w = 120;
        int x = g.guiWidth() / 2 + (int) offX.value;
        int y = g.guiHeight() / 2 + (int) offY.value;

        RenderUtil.roundRect(g, x, y, x + w, y + 34, 0xC0121214);
        RenderUtil.text(g, target.getName().getString(), x + 6, y + 6, 0xFFFFFFFF);
        float hp = target.getHealth();
        float max = Math.max(1f, target.getMaxHealth());
        RenderUtil.bar(g, x + 6, y + 18, w - 12, 5, hp / max, color.argb());
        RenderUtil.text(g, String.format("%.1f / %.0f", hp, max), x + 6, y + 25, 0xFFB0B0B8);
    }
}
