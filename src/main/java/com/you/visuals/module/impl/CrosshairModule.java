package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;

/** Свой прицел: плюс, крест, точка или круг. Может краситься, когда смотришь на существо. */
public class CrosshairModule extends Module {

    public final Setting.Mode style = add(new Setting.Mode("Форма", 0, "Плюс", "Крест", "Точка", "Круг"));
    public final Setting.Color color = add(new Setting.Color("Цвет", 0xFFFFFF));
    public final Setting.Bool onTarget = add(new Setting.Bool("Другой цвет на цели", true));
    public final Setting.Color targetColor = add(new Setting.Color("Цвет на цели", 0xE0383E));
    public final Setting.Num size = add(new Setting.Num("Длина", 6, 2, 20, 1));
    public final Setting.Num gap = add(new Setting.Num("Зазор в центре", 3, 0, 12, 1));
    public final Setting.Num thick = add(new Setting.Num("Толщина", 2, 1, 4, 1));
    public final Setting.Bool outline = add(new Setting.Bool("Чёрная обводка", true));
    public final Setting.Bool hideVanilla = add(new Setting.Bool("Скрыть обычный прицел", true));

    public CrosshairModule() {
        super("Прицел", false, "Бой");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        int col = color.argb();
        if (onTarget.value && mc.crosshairPickEntity instanceof LivingEntity) col = targetColor.argb();

        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        int t = (int) thick.value;
        int gp = (int) gap.value;
        int len = (int) size.value;
        if (outline.value) draw(g, cx, cy, t + 2, gp - 1, len + 2, 0xFF000000);
        draw(g, cx, cy, t, gp, len, col);
    }

    private void draw(GuiGraphics g, int cx, int cy, int t, int gp, int len, int col) {
        int h = t / 2;
        switch (style.index) {
            case 0 -> { // плюс с зазором
                g.fill(cx - gp - len, cy - h, cx - gp, cy - h + t, col);
                g.fill(cx + gp, cy - h, cx + gp + len, cy - h + t, col);
                g.fill(cx - h, cy - gp - len, cx - h + t, cy - gp, col);
                g.fill(cx - h, cy + gp, cx - h + t, cy + gp + len, col);
            }
            case 1 -> { // крест X
                for (int i = 0; i < len; i++) {
                    int d = gp + i;
                    g.fill(cx - d - h, cy - d - h, cx - d - h + t, cy - d - h + t, col);
                    g.fill(cx + d - h, cy - d - h, cx + d - h + t, cy - d - h + t, col);
                    g.fill(cx - d - h, cy + d - h, cx - d - h + t, cy + d - h + t, col);
                    g.fill(cx + d - h, cy + d - h, cx + d - h + t, cy + d - h + t, col);
                }
            }
            case 2 -> g.fill(cx - t, cy - t, cx + t, cy + t, col); // точка
            default -> { // круг
                int r = gp + len;
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI * 2 / 40;
                    int x = cx + (int) Math.round(Math.cos(a) * r);
                    int y = cy + (int) Math.round(Math.sin(a) * r);
                    g.fill(x - h, y - h, x - h + t, y - h + t, col);
                }
            }
        }
    }
}
