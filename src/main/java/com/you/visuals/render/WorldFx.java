package com.you.visuals.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.you.visuals.VisualsClient;
import com.you.visuals.module.CombatState;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.BoxesModule;
import com.you.visuals.module.impl.Effects3DModule;
import com.you.visuals.module.impl.HitBubbleModule;
import com.you.visuals.module.impl.HitColorModule;
import com.you.visuals.module.impl.JumpCirclesModule;
import com.you.visuals.module.impl.TrailModule;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/**
 * Собственный 3D-рендер эффектов в мире (как в клиентах), по схеме из документации Fabric 1.21.11.
 * Конвейер БЕЗ отключения теста глубины: эффекты прячутся за стенами и блоками.
 * Фаза «extraction»: набираем вершины в buffer. Фаза «drawing»: загружаем и рисуем.
 */
public final class WorldFx {

    private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(VisualsClient.MOD_ID, "pipeline/fx_filled"))
                    .build());

    private static final ByteBufferBuilder ALLOCATOR = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f();
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

    private static BufferBuilder buffer;
    private static MappableRingBuffer vertexBuffer;

    private WorldFx() { }

    public static void init() {
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(WorldFx::onRender);
    }

    // ================== Сцена ==================

    private static void onRender(WorldRenderContext context) {
        Effects3DModule m = ModuleManager.fx();
        BoxesModule bx = ModuleManager.boxes();
        JumpCirclesModule jc = ModuleManager.jump();
        TrailModule tr = ModuleManager.trail();
        HitColorModule hc = ModuleManager.hitColor();
        HitBubbleModule hb = ModuleManager.hitBubble();
        boolean combat = m != null && m.isEnabled();
        boolean boxes = bx != null && bx.isEnabled();
        boolean jump = jc != null && jc.isEnabled();
        boolean trail = tr != null && tr.isEnabled();
        boolean hitCol = hc != null && hc.isEnabled();
        boolean bubble = hb != null && hb.isEnabled();
        if (!combat && !boxes && !jump && !trail && !hitCol && !bubble) return;

        Minecraft mc = Minecraft.getInstance();
        if (boxes) drawBoxes(context, bx, mc);
        if (combat) drawCombat(context, m, mc);
        if (jump) drawJumpCircles(context, jc);
        if (trail) drawTrail(context, tr);
        if (hitCol) drawHitColor(context, hc, mc);
        if (bubble) drawBubble(context, hb);
        if (buffer == null) return; // ничего не набрали
        drawBuffer(mc);
    }

    /** Эффекты боя вокруг цели. */
    private static void drawCombat(WorldRenderContext context, Effects3DModule m, Minecraft mc) {
        LivingEntity t = CombatState.get(m.hold.value);
        if (t == null) return;

        long now = System.currentTimeMillis();

        // Плавное появление и затухание
        double holdMs = m.hold.value * 1000;
        float fadeIn = (float) Math.min(1.0, (now - CombatState.startMs()) / 250.0);
        float fadeOut = (float) Math.min(1.0, (holdMs - (now - CombatState.lastActivityMs())) / 500.0);
        float k = Math.max(0f, Math.min(fadeIn, fadeOut)) * m.brightness.f() * (float) (m.opacity.value / 100.0);
        if (k <= 0.01f) return;

        PoseStack matrices = context.matrices();
        Vec3 cam = context.worldState().cameraRenderState.pos;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = t.getPosition(partial);

        // Координаты считаем относительно камеры (точнее на больших расстояниях)
        float ox = (float) (pos.x - cam.x);
        float oy = (float) (pos.y - cam.y);
        float oz = (float) (pos.z - cam.z);

        float w = t.getBbWidth();
        float h = t.getBbHeight();
        float R = (float) (m.radius.value * Math.max(0.7, w / 0.6));
        double time = now / 1000.0;
        float sp = (float) m.speed.value;
        float cr = ((m.color.rgb >> 16) & 0xFF) / 255f;
        float cg = ((m.color.rgb >> 8) & 0xFF) / 255f;
        float cb = (m.color.rgb & 0xFF) / 255f;
        Matrix4fc mat = matrices.last().pose();

        // Свечение тела: полупрозрачная «оболочка» с пульсацией
        if (m.shell.value) {
            float a = (0.10f + 0.05f * (float) Math.sin(time * 3)) * k;
            wall(mat, ox, oz, oy, oy + h, w * 0.8f, 28, cr, cg, cb, a);
            wall(mat, ox, oz, oy, oy + h, w * 0.95f, 28, cr, cg, cb, a * 0.5f);
        }

        // Круг на земле: заливка + сплошное и пунктирное вращающееся кольца
        if (m.ground.value) {
            disk(mat, ox, oy + 0.02f, oz, R, 36, cr, cg, cb, (0.10f + 0.04f * (float) Math.sin(time * 4)) * k);
            ring(mat, ox, oy + 0.03f, oz, R, 0.05f, 0.03f, 48, 0, false, cr, cg, cb, 0.9f * k);
            ring(mat, ox, oy + 0.03f, oz, R + 0.3f, 0.07f, 0.03f, 48, -time * sp * 0.5, true, cr, cg, cb, 0.8f * k);
        }

        // Кольца-сканеры бегают вверх-вниз по телу, за ними шлейф
        if (m.scanner.value) {
            for (int i = 0; i < 7; i++) {
                double tt = time - i * 0.07;
                float fy = (float) (Math.sin(tt * sp * 1.2) * 0.5 + 0.5) * h;
                float a = (0.95f - i * 0.13f) * k;
                if (a > 0.02f) {
                    ring(mat, ox, oy + fy, oz, w * 0.95f, 0.07f, 0.03f, 40, tt * sp, false, cr, cg, cb, a);
                }
            }
        }

        // Нимб: вращающееся кольцо над головой цели
        if (m.halo.value) {
            ring(mat, ox, oy + h + 0.25f, oz, w * 0.6f, 0.05f, 0.025f, 32, time * sp, false, cr, cg, cb, 0.95f * k);
        }

        // Волна при ударе: расширяющееся кольцо
        if (m.shockwave.value) {
            float age = (now - CombatState.lastHitMs()) / 1000f;
            if (age >= 0f && age < 0.6f) {
                float rr = R + age * 2.5f;
                float a = (1f - age / 0.6f) * Math.max(0.5f, k);
                ring(mat, ox, oy + 0.04f, oz, rr, 0.12f, 0.05f, 56, 0, false, 1f, 1f, 1f, a);
            }
        }

    }

    // ================== Jump Circles, След, Hit Color, Hit Bubble ==================

    private static float[] rgb(int c) {
        return new float[]{((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f};
    }

    /** HSV в RGB (h от 0 до 1) для радужного следа. */
    private static float[] hsv(float h) {
        h = h - (float) Math.floor(h);
        int i = (int) (h * 6);
        float f = h * 6 - i, q = 1 - f, t = f;
        return switch (i % 6) {
            case 0 -> new float[]{1, t, 0};
            case 1 -> new float[]{q, 1, 0};
            case 2 -> new float[]{0, 1, t};
            case 3 -> new float[]{0, q, 1};
            case 4 -> new float[]{t, 0, 1};
            default -> new float[]{1, 0, q};
        };
    }

    /** Кольца, расходящиеся по земле от места прыжка. */
    private static void drawJumpCircles(WorldRenderContext context, JumpCirclesModule jc) {
        if (jc.circles.isEmpty()) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float[] c = rgb(jc.color.rgb);
        long now = System.currentTimeMillis();
        double dur = jc.duration.value * 1000;
        for (double[] circle : jc.circles) {
            float t = (float) ((now - circle[3]) / dur);
            if (t < 0f || t > 1f) continue;
            float ox = (float) (circle[0] - cam.x);
            float oy = (float) (circle[1] - cam.y) + 0.03f;
            float oz = (float) (circle[2] - cam.z);
            float radius = (float) jc.size.value * (0.2f + 0.8f * t);
            float a = (1f - t) * 0.9f * (float) (jc.opacity.value / 100.0);
            disk(mat, ox, oy, oz, radius, 36, c[0], c[1], c[2], a * 0.18f);
            ring(mat, ox, oy, oz, radius, 0.07f, 0.03f, 48, 0, false, c[0], c[1], c[2], a);
            ring(mat, ox, oy, oz, radius * 0.7f, 0.04f, 0.02f, 40, 0, false, 1f, 1f, 1f, a * 0.7f);
        }
    }

    /** След за игроком: лента по земле и вертикальная полоса, новая часть ярче. */
    private static void drawTrail(WorldRenderContext context, TrailModule tr) {
        List<double[]> pts = tr.points;
        int n = pts.size();
        if (n < 2) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float w = (float) tr.width.value / 2f;
        float h = (float) tr.height.value;
        double time = System.currentTimeMillis() / 1000.0;
        for (int i = 1; i < n; i++) {
            double[] p0 = pts.get(i - 1), p1 = pts.get(i);
            float f = i / (float) (n - 1);
            float[] c = tr.rainbow.value ? hsv((float) (time * 0.3 + f * 0.6)) : rgb(tr.color.rgb);
            float a = f * 0.85f * (float) (tr.opacity.value / 100.0);
            float x0 = (float) (p0[0] - cam.x), y0 = (float) (p0[1] - cam.y) + 0.04f, z0 = (float) (p0[2] - cam.z);
            float x1 = (float) (p1[0] - cam.x), y1 = (float) (p1[1] - cam.y) + 0.04f, z1 = (float) (p1[2] - cam.z);
            float dx = x1 - x0, dz = z1 - z0;
            float len = (float) Math.sqrt(dx * dx + dz * dz);
            if (len < 1e-4f) continue;
            float px = -dz / len * w, pz = dx / len * w; // перпендикуляр
            // лента по земле
            quad(mat, x0 - px, y0, z0 - pz, x0 + px, y0, z0 + pz, x1 + px, y1, z1 + pz, x1 - px, y1, z1 - pz,
                    c[0], c[1], c[2], a);
            // вертикальная полоса
            quad(mat, x0, y0, z0, x1, y1, z1, x1, y1 + h, z1, x0, y0 + h, z0, c[0], c[1], c[2], a * 0.6f);
        }
    }

    /** Цветная вспышка поверх тела цели в момент удара. */
    private static void drawHitColor(WorldRenderContext context, HitColorModule hc, Minecraft mc) {
        LivingEntity t = CombatState.get(5);
        if (t == null || t.hurtTime <= 0) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = t.getPosition(partial);
        float hw = t.getBbWidth() / 2f + 0.04f;
        float x1 = (float) (pos.x - cam.x) - hw, x2 = x1 + hw * 2;
        float y1 = (float) (pos.y - cam.y) - 0.02f, y2 = y1 + t.getBbHeight() + 0.06f;
        float z1 = (float) (pos.z - cam.z) - hw, z2 = z1 + hw * 2;
        float[] c = rgb(hc.color.rgb);
        float a = Math.min(1f, t.hurtTime / 10f) * (float) (hc.intensity.value / 100.0);
        solidBox(mat, x1, y1, z1, x2, y2, z2, c[0], c[1], c[2], a);
    }

    /** Пузырь: сфера из колец раздувается и растворяется. */
    private static void drawBubble(WorldRenderContext context, HitBubbleModule hb) {
        if (hb.startMs == 0) return;
        float t = (float) ((System.currentTimeMillis() - hb.startMs) / (hb.duration.value * 1000));
        if (t < 0f || t > 1f) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float cx = (float) (hb.cx - cam.x), cy = (float) (hb.cy - cam.y), cz = (float) (hb.cz - cam.z);
        float radius = (float) (hb.baseRadius * (1.0 + hb.grow.value * t));
        float[] c = rgb(hb.color.rgb);
        float a = (1f - t) * 0.9f * (float) (hb.opacity.value / 100.0);
        int lat = 8;
        for (int i = 1; i < lat; i++) {
            double phi = -Math.PI / 2 + Math.PI * i / lat;
            float yy = cy + radius * (float) Math.sin(phi);
            float rr = radius * (float) Math.cos(phi);
            ring(mat, cx, yy, cz, Math.max(0.05f, rr), 0.04f, 0.03f, 32, 0, false, c[0], c[1], c[2], a);
        }
    }

    // ================== Боксы ==================

    /** Боксы вокруг существ: заливка + обводка + линия взгляда. */
    private static void drawBoxes(WorldRenderContext context, BoxesModule bx, Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        PoseStack matrices = context.matrices();
        Vec3 cam = context.worldState().cameraRenderState.pos;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Matrix4fc mat = matrices.last().pose();
        double maxSq = bx.range.value * bx.range.value;
        LivingEntity combatTarget = CombatState.get(5);

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || le.isInvisible()) continue;
            boolean ok = switch (bx.who.index) {
                case 0 -> le instanceof Player;
                case 1 -> true;
                default -> le == combatTarget;
            };
            if (!ok || le.distanceToSqr(mc.player) > maxSq) continue;

            Vec3 pos = le.getPosition(partial);
            float hw = le.getBbWidth() / 2f;
            float h = le.getBbHeight();
            float x1 = (float) (pos.x - cam.x) - hw, x2 = x1 + hw * 2;
            float y1 = (float) (pos.y - cam.y), y2 = y1 + h;
            float z1 = (float) (pos.z - cam.z) - hw, z2 = z1 + hw * 2;

            float r = ((bx.color.rgb >> 16) & 0xFF) / 255f;
            float g = ((bx.color.rgb >> 8) & 0xFF) / 255f;
            float b = (bx.color.rgb & 0xFF) / 255f;
            if (bx.hitRed.value && le.hurtTime > 0) {
                float k = Math.min(1f, le.hurtTime / 6f);
                r = r + (1f - r) * k;
                g = g * (1f - k);
                b = b * (1f - k);
            }

            if (bx.fill.value) {
                solidBox(mat, x1, y1, z1, x2, y2, z2, r, g, b, (float) (bx.fillAlpha.value / 100.0));
            }
            if (bx.outline.value) {
                edges(mat, x1, y1, z1, x2, y2, z2, (float) bx.thick.value, r, g, b, (float) (bx.outlineAlpha.value / 100.0));
            }
            if (bx.eyeLine.value) {
                // красная полоска на уровне глаз и линия, куда смотрит существо
                float ey = y1 + le.getEyeHeight();
                float t = (float) bx.thick.value * 0.6f;
                solidBox(mat, x1, ey - t, z1, x2, ey + t, z2, 1f, 0.15f, 0.15f, 0.9f);
                Vec3 look = le.getViewVector(partial);
                float cx = (x1 + x2) / 2f, cz = (z1 + z2) / 2f;
                ribbon(mat, cx, ey, cz, cx + (float) look.x * 1.5f, ey + (float) look.y * 1.5f,
                        cz + (float) look.z * 1.5f, t * 1.5f, 0.3f, 0.5f, 1f, 0.95f);
            }
        }
    }

    /** Закрашенный параллелепипед (6 граней). */
    private static void solidBox(Matrix4fc m, float x1, float y1, float z1, float x2, float y2, float z2,
                                 float r, float g, float b, float a) {
        quad(m, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a); // низ
        quad(m, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2, r, g, b, a); // верх
        quad(m, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1, r, g, b, a); // север
        quad(m, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, a); // юг
        quad(m, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a); // запад
        quad(m, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1, r, g, b, a); // восток
    }

    /** 12 рёбер бокса: тонкие параллелепипеды толщиной t. */
    private static void edges(Matrix4fc m, float x1, float y1, float z1, float x2, float y2, float z2,
                              float t, float r, float g, float b, float a) {
        float[] xs = {x1, x2}, ys = {y1, y2}, zs = {z1, z2};
        for (float x : xs) {
            for (float z : zs) {
                solidBox(m, x - t, y1 - t, z - t, x + t, y2 + t, z + t, r, g, b, a); // вертикальные
            }
        }
        for (float y : ys) {
            for (float z : zs) {
                solidBox(m, x1 - t, y - t, z - t, x2 + t, y + t, z + t, r, g, b, a); // вдоль X
            }
            for (float x : xs) {
                solidBox(m, x - t, y - t, z1 - t, x + t, y + t, z2 + t, r, g, b, a); // вдоль Z
            }
        }
    }

    /** Лента-линия из точки в точку: два перекрещенных четырёхугольника. */
    private static void ribbon(Matrix4fc m, float x1, float y1, float z1, float x2, float y2, float z2,
                               float w, float r, float g, float b, float a) {
        quad(m, x1, y1 - w, z1, x2, y2 - w, z2, x2, y2 + w, z2, x1, y1 + w, z1, r, g, b, a);
        quad(m, x1 - w, y1, z1, x2 - w, y2, z2, x2 + w, y2, z2, x1 + w, y1, z1, r, g, b, a);
        quad(m, x1, y1, z1 - w, x2, y2, z2 - w, x2, y2, z2 + w, x1, y1, z1 + w, r, g, b, a);
    }

    // ================== Геометрия ==================

    private static void vert(Matrix4fc m, float x, float y, float z, float r, float g, float b, float a) {
        buffer.addVertex(m, x, y, z).setColor(r, g, b, a);
    }

    /** Четырёхугольник, видимый с обеих сторон (рисуем его дважды с разным порядком вершин). */
    private static void quad(Matrix4fc m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float r, float g, float b, float a) {
        if (buffer == null) {
            buffer = new BufferBuilder(ALLOCATOR, PIPELINE.getVertexFormatMode(), PIPELINE.getVertexFormat());
        }
        vert(m, x1, y1, z1, r, g, b, a);
        vert(m, x2, y2, z2, r, g, b, a);
        vert(m, x3, y3, z3, r, g, b, a);
        vert(m, x4, y4, z4, r, g, b, a);
        vert(m, x4, y4, z4, r, g, b, a);
        vert(m, x3, y3, z3, r, g, b, a);
        vert(m, x2, y2, z2, r, g, b, a);
        vert(m, x1, y1, z1, r, g, b, a);
    }

    /** Кольцо: плоская часть (annulus) + тонкая боковая стенка, чтобы было видно и сбоку. */
    private static void ring(Matrix4fc m, float cx, float y, float cz, float radius, float thick, float wallH,
                             int segs, double phase, boolean dashed, float r, float g, float b, float a) {
        float rin = Math.max(0.01f, radius - thick);
        double step = Math.PI * 2 / segs;
        for (int i = 0; i < segs; i++) {
            if (dashed && (i % 4) == 3) continue;
            double a0 = phase + i * step;
            double a1 = a0 + step * (dashed ? 0.9 : 1.0);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            // плоская часть
            quad(m,
                    cx + c0 * rin, y, cz + s0 * rin, cx + c0 * radius, y, cz + s0 * radius,
                    cx + c1 * radius, y, cz + s1 * radius, cx + c1 * rin, y, cz + s1 * rin,
                    r, g, b, a);
            // боковая стенка
            quad(m,
                    cx + c0 * radius, y, cz + s0 * radius, cx + c1 * radius, y, cz + s1 * radius,
                    cx + c1 * radius, y + wallH, cz + s1 * radius, cx + c0 * radius, y + wallH, cz + s0 * radius,
                    r, g, b, a);
        }
    }

    /** Заливка круга (веер из четырёхугольников). */
    private static void disk(Matrix4fc m, float cx, float y, float cz, float radius, int segs,
                             float r, float g, float b, float a) {
        double step = Math.PI * 2 / segs;
        for (int i = 0; i < segs; i++) {
            double a0 = i * step, a1 = a0 + step;
            quad(m,
                    cx, y, cz,
                    cx + (float) Math.cos(a0) * radius, y, cz + (float) Math.sin(a0) * radius,
                    cx + (float) Math.cos(a1) * radius, y, cz + (float) Math.sin(a1) * radius,
                    cx, y, cz,
                    r, g, b, a);
        }
    }

    /** Цилиндрическая стенка от y0 до y1. */
    private static void wall(Matrix4fc m, float cx, float cz, float y0, float y1, float radius, int segs,
                             float r, float g, float b, float a) {
        double step = Math.PI * 2 / segs;
        for (int i = 0; i < segs; i++) {
            double a0 = i * step, a1 = a0 + step;
            float x0 = cx + (float) Math.cos(a0) * radius, z0 = cz + (float) Math.sin(a0) * radius;
            float x1 = cx + (float) Math.cos(a1) * radius, z1 = cz + (float) Math.sin(a1) * radius;
            quad(m, x0, y0, z0, x1, y0, z1, x1, y1, z1, x0, y1, z0, r, g, b, a);
        }
    }

    // ================== Фаза drawing (по документации Fabric) ==================

    private static void drawBuffer(Minecraft client) {
        MeshData builtBuffer = buffer.buildOrThrow();
        MeshData.DrawState drawParameters = builtBuffer.drawState();
        VertexFormat format = drawParameters.format();

        GpuBuffer vertices = upload(drawParameters, format, builtBuffer);
        draw(client, builtBuffer, drawParameters, vertices);

        vertexBuffer.rotate();
        buffer = null;
    }

    private static GpuBuffer upload(MeshData.DrawState drawParameters, VertexFormat format, MeshData builtBuffer) {
        int vertexBufferSize = drawParameters.vertexCount() * format.getVertexSize();

        if (vertexBuffer == null || vertexBuffer.size() < vertexBufferSize) {
            if (vertexBuffer != null) {
                vertexBuffer.close();
            }
            vertexBuffer = new MappableRingBuffer(() -> VisualsClient.MOD_ID + " fx vertex buffer",
                    GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_MAP_WRITE, vertexBufferSize);
        }

        CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
        try (GpuBuffer.MappedView mappedView = commandEncoder.mapBuffer(
                vertexBuffer.currentBuffer().slice(0, builtBuffer.vertexBuffer().remaining()), false, true)) {
            MemoryUtil.memCopy(builtBuffer.vertexBuffer(), mappedView.data());
        }
        return vertexBuffer.currentBuffer();
    }

    private static void draw(Minecraft client, MeshData builtBuffer, MeshData.DrawState drawParameters, GpuBuffer vertices) {
        GpuBuffer indices;
        VertexFormat.IndexType indexType;

        if (PIPELINE.getVertexFormatMode() == VertexFormat.Mode.QUADS) {
            // Сортируем полупрозрачные квады
            builtBuffer.sortQuads(ALLOCATOR, RenderSystem.getProjectionType().vertexSorting());
            indices = PIPELINE.getVertexFormat().uploadImmediateIndexBuffer(builtBuffer.indexBuffer());
            indexType = builtBuffer.drawState().indexType();
        } else {
            RenderSystem.AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(PIPELINE.getVertexFormatMode());
            indices = shapeIndexBuffer.getBuffer(drawParameters.indexCount());
            indexType = shapeIndexBuffer.type();
        }

        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);
        try (RenderPass renderPass = RenderSystem.getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> VisualsClient.MOD_ID + " fx render pass",
                        client.getMainRenderTarget().getColorTextureView(), OptionalInt.empty(),
                        client.getMainRenderTarget().getDepthTextureView(), OptionalDouble.empty())) {
            renderPass.setPipeline(PIPELINE);
            RenderSystem.bindDefaultUniforms(renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setVertexBuffer(0, vertices);
            renderPass.setIndexBuffer(indices, indexType);
            renderPass.drawIndexed(0, 0, drawParameters.indexCount(), 1);
        }

        builtBuffer.close();
    }
}
