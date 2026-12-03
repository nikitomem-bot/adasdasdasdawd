package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Уведомления: короткая плашка справа внизу, когда модуль включили или выключили. */
public class NotificationsModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Num seconds = add(new Setting.Num("Время показа (сек)", 2, 1, 5, 1));

    private final Map<Module, Boolean> states = new HashMap<>();
    /** Плашка: текст, время появления, включён ли модуль. */
    private final List<Object[]> notes = new ArrayList<>();

    public NotificationsModule() {
        super("Уведомления", false, "HUD");
    }

    @Override
    public void onTick(Minecraft mc) {
        long now = System.currentTimeMillis();
        for (Module m : ModuleManager.all()) {
            if (m == this || !m.canToggle()) continue;
            Boolean prev = states.put(m, m.isEnabled());
            if (prev != null && prev != m.isEnabled()) {
                notes.add(new Object[]{m.getName(), now, m.isEnabled()});
            }
        }
        notes.removeIf(n -> now - (long) n[1] > seconds.value * 1000 + 400);
    }

    @Override
    public void renderHud(GuiGraphics g) {
        long now = System.currentTimeMillis();
        int y = g.guiHeight() - 60;
        for (int i = notes.size() - 1; i >= 0; i--) {
            Object[] n = notes.get(i);
            long age = now - (long) n[1];
            float in = Math.min(1f, age / 250f);                          // выезд
            float out = Math.min(1f, (float) ((seconds.value * 1000 + 400 - age) / 300.0)); // уход
            float k = Math.max(0f, Math.min(in, out));
            String text = n[0] + (((boolean) n[2]) ? ": включён" : ": выключен");
            int w = RenderUtil.textWidth(text) + 18;
            int x = g.guiWidth() - 8 - Math.round(w * k);
            RenderUtil.roundRect(g, x, y, x + w, y + 18, RenderUtil.withAlpha(0xFF121214, 0.85f * k));
            g.fill(x + 4, y + 4, x + 6, y + 14, (boolean) n[2] ? color.argb() : 0xFFE0383E);
            RenderUtil.text(g, text, x + 10, y + 5, RenderUtil.withAlpha(0xFFFFFFFF, k));
            y -= 22;
        }
    }
}
