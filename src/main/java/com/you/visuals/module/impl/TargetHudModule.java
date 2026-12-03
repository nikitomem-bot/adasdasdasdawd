package com.you.visuals.module.impl;

import com.you.visuals.module.HitEstimator;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.module.TargetTracker;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** Target HUD: окошко с ником и здоровьем цели, на которую смотришь. */
public class TargetHudModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xE0383E));
    public final Setting.Num offX = add(new Setting.Num("Сдвиг от центра X", 30, -300, 300, 1));
    public final Setting.Num offY = add(new Setting.Num("Сдвиг от центра Y", 30, -200, 200, 1));
    public final Setting.Bool showHits = add(new Setting.Bool("Ударов до смерти", true));
    public final Setting.Num holdSec = add(new Setting.Num("Держать после взгляда (сек)", 3, 0, 10, 1));

    public TargetHudModule() {
        super("Target HUD", true, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        LivingEntity target = TargetTracker.get(holdSec.value);
        if (target == null) return;

        int w = 120;
        int x = g.guiWidth() / 2 + (int) offX.value;
        int y = g.guiHeight() / 2 + (int) offY.value;

        int cardH = showHits.value ? 46 : 34;
        RenderUtil.roundRect(g, x, y, x + w, y + cardH, 0xC0121214);
        RenderUtil.text(g, target.getName().getString(), x + 6, y + 6, 0xFFFFFFFF);
        String dist = String.format("%.1f m", mc.player.distanceTo(target));
        RenderUtil.text(g, dist, x + w - 6 - RenderUtil.textWidth(dist), y + 6, 0xFFB0B0B8);
        float hp = target.getHealth();
        float max = Math.max(1f, target.getMaxHealth());
        RenderUtil.bar(g, x + 6, y + 18, w - 12, 5, hp / max, color.argb());
        RenderUtil.text(g, String.format("%.1f / %.0f", hp, max), x + 6, y + 25, 0xFFB0B0B8);
        if (showHits.value) {
            int left = HitEstimator.remaining(mc, target);
            String info = left < 0 ? "ударов: ?" : "~" + left + " " + hitsWord(left) + " до смерти";
            int col = (left >= 0 && left <= 2) ? 0xFFF2D338 : 0xFFFFFFFF;
            RenderUtil.text(g, info, x + 6, y + 36, col);
        }
    }

    /** Склонение слова «удар»: 1 удар, 2 удара, 5 ударов. */
    private static String hitsWord(int n) {
        int m10 = n % 10, m100 = n % 100;
        if (m10 == 1 && m100 != 11) return "удар";
        if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) return "удара";
        return "ударов";
    }
}
