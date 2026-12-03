package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

/** Кольцо, расходящееся по земле от места, где ты прыгнул. Рисует WorldFx. */
public class JumpCirclesModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0x36C5D6));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность %", 100, 10, 100, 5));
    public final Setting.Num size = add(new Setting.Num("Размер", 2.6, 0.8, 4.5, 0.1));
    public final Setting.Num duration = add(new Setting.Num("Длительность (сек)", 0.8, 0.4, 2, 0.1));

    /** Каждое кольцо: x, y, z и время старта в миллисекундах. */
    public final List<double[]> circles = new ArrayList<>();

    private double lastY;
    private double lastDy;
    private boolean init;

    public JumpCirclesModule() {
        super("Jump Circles", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.player == null) return;
        double y = mc.player.getY();
        if (!init) {
            lastY = y;
            init = true;
        }
        double dy = y - lastY;
        // Прыжок: за один тик резко вверх на ~0.42 (ступенька даёт больше, вода исключена)
        if (dy > 0.35 && dy < 0.55 && lastDy < 0.1 && !mc.player.isInWater()) {
            circles.add(new double[]{mc.player.getX(), lastY, mc.player.getZ(), System.currentTimeMillis()});
        }
        lastDy = dy;
        lastY = y;

        long now = System.currentTimeMillis();
        circles.removeIf(c -> now - c[3] > duration.value * 1000 + 200);
    }
}
