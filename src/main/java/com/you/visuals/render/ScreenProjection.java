package com.you.visuals.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Перевод точек мира в координаты экрана (вид от первого лица). Для чисел урона и подобного. */
public final class ScreenProjection {

    private final Vec3 eye;
    private final double fx, fy, fz, rx, ry, rz, ux, uy, uz;
    private final double tanHalf, aspect;
    private final int sw, sh;

    public ScreenProjection(Minecraft mc, float pt, int sw, int sh) {
        this.sw = sw;
        this.sh = sh;
        this.eye = mc.player.getEyePosition(pt);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        double pitch = Math.toRadians(mc.player.getViewXRot(pt));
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

    /** false, если точка позади камеры. Результат кладёт в out[0] (x) и out[1] (y). */
    public boolean project(double x, double y, double z, double[] out) {
        double dx = x - eye.x, dy = y - eye.y, dz = z - eye.z;
        double cz = dx * fx + dy * fy + dz * fz;
        if (cz < 0.05) return false;
        double cx = dx * rx + dy * ry + dz * rz;
        double cy = dx * ux + dy * uy + dz * uz;
        out[0] = (cx / (cz * tanHalf * aspect) * 0.5 + 0.5) * sw;
        out[1] = (0.5 - cy / (cz * tanHalf) * 0.5) * sh;
        return true;
    }
}
