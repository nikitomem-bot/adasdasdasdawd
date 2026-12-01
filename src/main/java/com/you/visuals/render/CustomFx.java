
package com.you.visuals.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Lightweight custom geometric particles. These are rendered as tiny 3D wire
 * diamonds/cubes in the world instead of spawning vanilla Minecraft particles.
 */
public final class CustomFx {
    private static final List<Particle> PARTICLES = new ArrayList<>();

    private CustomFx() {}

    private static final class Particle {
        double x, y, z, vx, vy, vz;
        float size;
        int color;
        int age;
        int lifetime;

        Particle(double x, double y, double z, double vx, double vy, double vz,
                 float size, int color, int lifetime) {
            this.x=x; this.y=y; this.z=z;
            this.vx=vx; this.vy=vy; this.vz=vz;
            this.size=size; this.color=color; this.lifetime=lifetime;
        }
    }

    public static void burst(double x, double y, double z, int color, int amount, float scale) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (int i=0; i<amount; i++) {
            double a = r.nextDouble(Math.PI * 2.0);
            double speed = 0.025 + r.nextDouble() * 0.105;
            double vx = Math.cos(a) * speed;
            double vz = Math.sin(a) * speed;
            double vy = (r.nextDouble() - 0.25) * 0.11;
            PARTICLES.add(new Particle(
                    x + (r.nextDouble()-0.5)*0.65,
                    y + r.nextDouble()*1.5,
                    z + (r.nextDouble()-0.5)*0.65,
                    vx, vy, vz, scale*(0.65f+r.nextFloat()*0.8f),
                    color, 18+r.nextInt(19)));
        }
    }

    public static void ring(double x, double y, double z, double radius,
                            int color, int amount, float scale, double phase) {
        for (int i=0; i<amount; i++) {
            double a = phase + (Math.PI*2.0*i/amount);
            double bob = Math.sin(phase*1.7 + i*0.9)*0.18;
            PARTICLES.add(new Particle(
                    x + Math.cos(a)*radius, y + 0.65 + bob, z + Math.sin(a)*radius,
                    Math.cos(a)*0.012, 0.012 + bob*0.025, Math.sin(a)*0.012,
                    scale, color, 14));
        }
    }

    public static void tick() {
        Iterator<Particle> it = PARTICLES.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.age++;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vx *= 0.965;
            p.vy = p.vy*0.965 - 0.0015;
            p.vz *= 0.965;
            if (p.age >= p.lifetime) it.remove();
        }
        if (PARTICLES.size() > 1800) {
            PARTICLES.subList(0, PARTICLES.size()-1800).clear();
        }
    }

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || PARTICLES.isEmpty() || context.consumers() == null) return;

        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        PoseStack pose = context.matrices();
        VertexConsumer lines = context.consumers().getBuffer(RenderTypes.lines());
        pose.pushPose();
        try {
            for (Particle p : PARTICLES) {
                float life = 1.0f - (float)p.age/(float)p.lifetime;
                int alpha = Math.max(0, Math.min(255, Math.round(235.0f*life)));
                int argb = (alpha << 24) | (p.color & 0xFFFFFF);
                double x = p.x-camera.x;
                double y = p.y-camera.y;
                double z = p.z-camera.z;
                double s = p.size * (0.55 + 0.45*life);

                // Three nested wire shapes make each spark read as a crisp,
                // custom 3D shard rather than a flat vanilla particle sprite.
                renderWire(lines, pose, x, y, z, s, argb);
                renderWire(lines, pose, x, y, z, s*0.42, argb);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void renderWire(VertexConsumer lines, PoseStack pose,
                                   double x, double y, double z, double s, int argb) {
        AABB cube = new AABB(x-s, y-s, z-s, x+s, y+s, z+s);
        ShapeRenderer.renderShape(pose, lines, Shapes.create(cube),
                0.0, 0.0, 0.0, argb, 1.35f);
    }
}
