package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;

/** Свой список эффектов зелий: название, уровень, время и полоска остатка. */
public class EffectsHudModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0x3B82F6));
    public final Setting.Num offX = add(new Setting.Num("Отступ справа", 10, 0, 300, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ сверху", 40, 0, 300, 1));

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    /** Самая большая длительность эффекта, что мы видели (для полоски). */
    private final Map<String, Integer> maxSeen = new HashMap<>();

    public EffectsHudModule() {
        super("Эффекты зелий", true, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        int w = 120;
        int x = g.guiWidth() - (int) offX.value - w;
        int y = (int) offY.value;

        for (MobEffectInstance inst : mc.player.getActiveEffects()) {
            String id = inst.getDescriptionId();
            int dur = inst.getDuration();
            int max = Math.max(maxSeen.getOrDefault(id, 0), dur);
            maxSeen.put(id, max);

            String name = Component.translatable(id).getString();
            int lvl = inst.getAmplifier() + 1;
            String level = lvl < ROMAN.length ? ROMAN[lvl] : String.valueOf(lvl);
            String time = dur < 0 ? "inf" : String.format("%02d:%02d", dur / 20 / 60, dur / 20 % 60);

            RenderUtil.roundRect(g, x, y, x + w, y + 26, 0xC0121214);
            RenderUtil.text(g, name + " " + level, x + 6, y + 5, 0xFFFFFFFF);
            RenderUtil.text(g, time, x + w - 6 - RenderUtil.textWidth(time), y + 5, 0xFFB0B0B8);
            float ratio = dur < 0 ? 1f : dur / (float) Math.max(1, max);
            RenderUtil.bar(g, x + 6, y + 18, w - 12, 3, ratio, color.argb());
            y += 30;
        }
    }
}
