package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Аура боя: собственная отрисовка эффектов на цели (не частицы Minecraft).
 * Начинается, когда ты бьёшь существо: светящееся гало вокруг тела, вращающиеся
 * кольца на земле с «хвостом», искры при попадании и вспышка.
 *
 * Как это рисуется: точки цели в мире переводятся в координаты экрана и рисуются
 * поверх кадра. Рисуем только когда цель в прямой видимости (hasLineOfSight),
 * поэтому за стенами и блоками эффект НЕ показывается.
 */
public class CombatAuraModule extends Module {

    public final Setting.Color color = add(new Setting.Color("Цвет", 0x55C24A));
    public final Setting.Bool glow = add(new Setting.Bool("Свечение вокруг тела", true));
    public final Setting.Bool rings = add(new Setting.Bool("Кольца на земле", true));
    public final Setting.Bool sparks = add(new Setting.Bool("Искры при ударе", true));
    public final Setting.Num intensity = add(new Setting.Num("Яркость свечения", 60, 20, 100, 10));
    public final Setting.Num ringRadius = add(new Setting.Num("Радиус кольца", 1.0, 0.5, 2, 0.1));
    public final Setting.Num speed = add(new Setting.Num("Скорость вращения", 4, 1, 10, 1));
    public final Setting.Num sparkCount = add(new Setting.Num("Количество искр", 24, 8, 60, 4));
    public final Setting.Num hold = add(new Setting.Num("Держать после удара (сек)", 4, 1, 10, 1));

    /** Искра в мировых координатах. */
    private static final class Spark {
        double x, y, z, vx, vy, vz;
        int life, maxLife;
    }

    private final List<Spark> sparkList = new ArrayList<>();
    private LivingEntity target;
    private long until;
    private boolean wasAttackDown;
    private int prevHurt;
    private float hitFlash;
    private long lastTickNanos = System.nanoTime();
    private long lastRenderNanos = System.nanoTime();
    private double angle;
    private double pulse;

    public CombatAuraModule() {
        super("Аура 2D (запасная)", false, "Эффекты");
    }

    // ---------- Логика (каждый тик) ----------

    @Override
    public void onTick(Minecraft mc) {
        lastTickNanos = System.nanoTime();
        if (mc.player == null || mc.level == null) {
            target = null;
            sparkList.clear();
            return;
        }

        // Начало боя: нажал атаку, глядя на существо
        boolean down = mc.options.keyAttack.isDown();
        if (down && !wasAttackDown
                && mc.crosshairPickEntity instanceof LivingEntity le && le != mc.player) {
            target = le;
            prevHurt = le.hurtTime;
            until = System.currentTimeMillis() + (long) (hold.value * 1000);
        }
        wasAttackDown = down;

        // Двигаем искры
        for (Iterator<Spark> it = sparkList.iterator(); it.hasNext(); ) {
            Spark s = it.next();
            s.x += s.vx; s.y += s.vy; s.z += s.vz;
            s.vx *= 0.93; s.vz *= 0.93; s.vy = s.vy * 0.93 - 0.012;
            if (--s.life <= 0) it.remove();
        }

        if (target == null) return;
        long now = System.currentTimeMillis();
        if (!target.isAlive() || now > until) {
            target = null;
            return;
        }

        // Попадание: продлеваем бой, вспышка и искры
        if (target.hurtTime > prevHurt && target.hurtTime > 0) {
            until = now + (long) (hold.value * 1000);
            hitFlash = 1f;
            if (sparks.value) spawnSparks();
        }
        prevHurt = target.hurtTime;
    }

    private void spawnSparks() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i = 0; i < (int) sparkCount.value; i++) {
            Spark s = new Spark();
            s.x = target.getX() + (r.nextDouble() - 0.5) * 0.5;
            s.y = target.getY() + r.nextDouble() * target.getBbHeight();
            s.z = target.getZ() + (r.nextDouble() - 0.5) * 0.5;
            s.vx = (r.nextDouble() - 0.5) * 0.35;
            s.vy = r.nextDouble() * 0.25 + 0.05;
            s.vz = (r.nextDouble() - 0.5) * 0.35;
            s.maxLife = 14 + r.nextInt(14);
            s.life = s.maxLife;
            sparkList.add(s);
        }
    }

    // ---------- Рисование (каждый кадр) ----------

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        long nowN = System.nanoTime();
        float dt = Math.min(0.1f, (nowN - lastRenderNanos) / 1_000_000_000f);
        lastRenderNanos = nowN;

        if (mc.player == null || target == null) return;
        if (!mc.options.getCameraType().isFirstPerson()) return;
        // Главное условие: за стеной эффект не рисуем
        if (!mc.player.hasLineOfSight(target)) return;

        float pt = Math.min(1f, (nowN - lastTickNanos) / 50_000_000f);
        float fade = Math.min(1f, Math.max(0f, (until - System.currentTimeMillis()) / 500f));

        angle += speed.value * dt * 1.2;
        pulse += dt * 3.0;
        hitFlash = Math.max(0f, hitFlash - dt * 3f);

        Camera cam = new Camera(mc, pt, g.guiWidth(), g.guiHeight());
        double tx = Mth.lerp(pt, target.xo, target.getX());
        double ty = Mth.lerp(pt, target.yo, target.getY());
        double tz = Mth.lerp(pt, target.zo, target.getZ());
        int rgb = color.rgb;

        if (glow.value) drawGlow(g, cam, tx, ty, tz, rgb, fade);
        if (rings.value) drawRings(g, cam, tx, ty, tz, rgb, fade);
        if (sparks.value) drawSparks(g, cam, rgb, fade);
    }

    /** Мягкое светящееся гало вокруг тела цели, слегка пульсирует; при ударе вспыхивает. */
    private void drawGlow(GuiGraphics g, Camera cam, double tx, double ty, double tz, int rgb, float fade) {
        double w = target.getBbWidth() / 2.0;
        double h = target.getBbHeight();
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        double[] out = new double[2];
        for (int i = 0; i < 8; i++) {
            double x = tx + ((i & 1) == 0 ? -w : w);
            double y = ty + ((i & 2) == 0 ? 0 : h);
            double z = tz + ((i & 4) == 0 ? -w : w);
            if (!cam.project(x, y, z, out)) return;
            minX = Math.min(minX, out[0]); maxX = Math.max(maxX, out[0]);
            minY = Math.min(minY, out[1]); maxY = Math.max(maxY, out[1]);
        }
        float base = (float) (intensity.value / 100.0) * 0.07f;
        float k = base * fade * (1f + hitFlash * 1.5f) * (1f + 0.15f * (float) Math.sin(pulse));
        int layers = 8;
        for (int i = layers; i >= 1; i--) {
            int grow = i * 3;
            int c = RenderUtil.withAlpha(0xFF000000 | rgb, Math.min(1f, k));
            RenderUtil.roundRect(g, (int) minX - grow, (int) minY - grow,
                    (int) maxX + grow, (int) maxY + grow, c);
        }
    }

    /** Два вращающихся кольца у ног: яркая «голова» и затухающий хвост. */
    private void drawRings(GuiGraphics g, Camera cam, double tx, double ty, double tz, int rgb, float fade) {
        double[] out = new double[2];
        double r1 = ringRadius.value;
        int n1 = 48;
        for (int i = 0; i < n1; i++) {
            double a = angle + i * (2 * Math.PI / n1);
            float tail = 1f - i / (float) n1;
            if (cam.project(tx + Math.cos(a) * r1, ty + 0.03, tz + Math.sin(a) * r1, out)) {
                dot(g, out[0], out[1], 1 + Math.round(tail * 2), rgb, tail * fade);
            }
        }
        double r2 = r1 * 1.35;
        int n2 = 36;
        for (int i = 0; i < n2; i++) {
            if (i % 3 == 2) continue; // пунктир
            double a = -angle * 0.7 + i * (2 * Math.PI / n2);
            if (cam.project(tx + Math.cos(a) * r2, ty + 0.03, tz + Math.sin(a) * r2, out)) {
                dot(g, out[0], out[1], 1, rgb, 0.7f * fade);
            }
        }
        // Вертикальное «кольцо-вихрь» вокруг тела
        double h = target.getBbHeight();
        for (int i = 0; i < 20; i++) {
            double a = angle * 1.6 + i * 0.5;
            double frac = (i / 20.0 + pulse * 0.08) % 1.0;
            double r = r1 * 0.7;
            if (cam.project(tx + Math.cos(a) * r, ty + frac * h, tz + Math.sin(a) * r, out)) {
                dot(g, out[0], out[1], 1, rgb, (1f - (float) frac) * 0.9f * fade);
            }
        }
    }

    private void drawSparks(GuiGraphics g, Camera cam, int rgb, float fade) {
        double[] out = new double[2];
        for (Spark s : sparkList) {
            if (cam.project(s.x, s.y, s.z, out)) {
                float a = s.life / (float) s.maxLife;
                dot(g, out[0], out[1], 1 + (a > 0.5f ? 1 : 0), 0xFFFFFF, a * fade);
                dot(g, out[0], out[1], 2, rgb, a * 0.6f * fade);
            }
        }
    }

    /** Светящаяся точка: яркое ядро и бледное гало вокруг. */
    private static void dot(GuiGraphics g, double x, double y, int s, int rgb, float alpha) {
        int ix = (int) x, iy = (int) y;
        int halo = RenderUtil.withAlpha(0xFF000000 | rgb, alpha * 0.25f);
        int core = RenderUtil.withAlpha(0xFF000000 | rgb, alpha);
        g.fill(ix - s - 2, iy - s - 2, ix + s + 2, iy + s + 2, halo);
        g.fill(ix - s, iy - s, ix + s, iy + s, core);
    }

    /** Перевод точек мира в координаты экрана (от первого лица). */
    private static final class Camera {
        private final Vec3 eye;
        private final double fx, fy, fz, rx, ry, rz, ux, uy, uz;
        private final double tanHalf, aspect;
        private final int sw, sh;

        Camera(Minecraft mc, float pt, int sw, int sh) {
            this.sw = sw;
            this.sh = sh;
            this.eye = mc.player.getEyePosition(pt);
            double yaw = Math.toRadians(mc.player.getViewYRot(pt));
            double pitch = Math.toRadians(mc.player.getViewXRot(pt));
            // Направление взгляда, вправо и вверх
            fx = -Math.sin(yaw) * Math.cos(pitch);
            fy = -Math.sin(pitch);
            fz = Math.cos(yaw) * Math.cos(pitch);
            rx = -Math.cos(yaw);
            ry = 0;
            rz = -Math.sin(yaw);
            ux = ry * fz - rz * fy;
            uy = rz * fx - rx * fz;
            uz = rx * fy - ry * fx;
            this.tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
            this.aspect = sw / (double) sh;
        }

        /** Возвращает false, если точка позади камеры. Результат в out[0], out[1]. */
        boolean project(double x, double y, double z, double[] out) {
            double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
            double cz = dx * fx + dy * fy + dz * fz;
            if (cz < 0.05) return false;
            double cx = dx * rx + dy * ry + dz * rz;
            double cy = dx * ux + dy * uy + dz * uz;
            double ndcX = cx / (cz * tanHalf * aspect);
            double ndcY = cy / (cz * tanHalf);
            out[0] = (ndcX * 0.5 + 0.5) * sw;
            out[1] = (0.5 - ndcY * 0.5) * sh;
            return true;
        }
    }
}
