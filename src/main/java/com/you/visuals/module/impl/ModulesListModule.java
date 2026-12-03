package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** Список включённых модулей справа: самые длинные названия сверху. */
public class ModulesListModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Bool gradient = add(new Setting.Bool("Переход цвета по списку", true));
    public final Setting.Num offX = add(new Setting.Num("Отступ справа", 6, 0, 300, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ сверху", 6, 0, 300, 1));

    public ModulesListModule() {
        super("Список модулей", false, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        List<Module> on = new ArrayList<>();
        for (Module m : ModuleManager.all()) {
            if (m != this && m.canToggle() && m.isEnabled()) on.add(m);
        }
        on.sort(Comparator.comparingInt((Module m) -> -RenderUtil.textWidth(m.getName())));

        int y = (int) offY.value;
        int right = g.guiWidth() - (int) offX.value;
        int n = on.size();
        for (int i = 0; i < n; i++) {
            Module m = on.get(i);
            int w = RenderUtil.textWidth(m.getName()) + 12;
            int col = gradient.value
                    ? RenderUtil.lerp(color.argb(), 0xFFFFFFFF, i / (float) Math.max(1, n) * 0.6f)
                    : color.argb();
            RenderUtil.roundRect(g, right - w, y, right, y + 14, 0xB0121214);
            g.fill(right - 2, y + 2, right, y + 12, col); // полоска справа
            RenderUtil.text(g, m.getName(), right - w + 5, y + 3, col);
            y += 16;
        }
    }
}
