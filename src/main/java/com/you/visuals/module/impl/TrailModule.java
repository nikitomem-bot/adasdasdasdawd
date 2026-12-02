package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Светящийся след за игроком: лента по земле и тонкая «стена» за спиной. Рисует WorldFx. */
public class TrailModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0xA855F7));
    public final Setting.Bool rainbow = add(new Setting.Bool("Радуга", false));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 100, 10, 100, 5));
    public final Setting.Num length = add(new Setting.Num("Длина следа", 20, 6, 40, 2));
    public final Setting.Num width = add(new Setting.Num("Ширина", 0.25, 0.1, 0.6, 0.05));
    public final Setting.Num height = add(new Setting.Num("Высота", 0.2, 0.05, 0.8, 0.05));

    /** Точки следа: x, y, z (от старых к новым). */
    public final List<double[]> points = new ArrayList<>();

    public TrailModule() {
        super("След", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) {
            points.clear();
            return;
        }
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        if (points.isEmpty()) {
            points.add(new double[]{x, y, z});
        } else {
            double[] last = points.get(points.size() - 1);
            double dx = x - last[0], dy = y - last[1], dz = z - last[2];
            if (dx * dx + dy * dy + dz * dz > 0.01) {
                points.add(new double[]{x, y, z});
            } else if (points.size() > 1) {
                points.remove(0); // стоим на месте: след постепенно тает
            }
        }
        while (points.size() > (int) length.value) {
            points.remove(0);
        }
    }
}
