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
import com.you.visuals.module.impl.DeathEffectsModule;
import com.you.visuals.module.impl.Effects3DModule;
import com.you.visuals.module.impl.OrbitFxModule;
import com.you.visuals.module.impl.HitBubbleModule;
import com.you.visuals.module.impl.HitColorModule;
import com.you.visuals.module.impl.JumpCirclesModule;
import com.you.visuals.module.impl.TrailModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.you.visuals.module.impl.AccessoriesModule;
import com.you.visuals.module.impl.BlockHighlightModule;
import com.you.visuals.module.impl.HatModule;
import com.you.visuals.module.impl.HitParticlesModule;
import com.you.visuals.module.impl.TargetEspModule;
import com.you.visuals.module.impl.FunTimeHelperModule;
import com.you.visuals.module.impl.TargetHighlightModule;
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
        OrbitFxModule ob = ModuleManager.orbit();
        DeathEffectsModule dm = ModuleManager.death();
        boolean orbit = ob != null && ob.isEnabled();
        boolean death = dm != null && dm.isEnabled() && dm.shell.value && dm.startMs != 0;
        boolean drone = dm != null && dm.isEnabled() && dm.droneActive;
        BlockHighlightModule bh = ModuleManager.blockHl();
        HatModule ht = ModuleManager.hat();
        boolean blockHl = bh != null && bh.isEnabled();
        boolean hat = ht != null && ht.isEnabled();
        TargetEspModule te = ModuleManager.targetEsp();
        HitParticlesModule hpm = ModuleManager.hitParticles();
        boolean espOn = te != null && te.isEnabled();
        boolean partOn = hpm != null && hpm.isEnabled() && !hpm.list.isEmpty();
        TargetHighlightModule thm = ModuleManager.highlight();
        FunTimeHelperModule ftm = ModuleManager.funTime();
        boolean highOn = thm != null && thm.isEnabled();
        boolean ftOn = ftm != null && ftm.isEnabled();
        AccessoriesModule acm = ModuleManager.accessories();
        boolean accOn = acm != null && acm.isEnabled();
        if (!combat && !boxes && !jump && !trail && !hitCol && !bubble && !orbit && !death && !drone && !blockHl && !hat && !espOn && !partOn && !highOn && !ftOn && !accOn) return;

        Minecraft mc = Minecraft.getInstance();
        if (boxes) drawBoxes(context, bx, mc);
        if (combat) drawCombat(context, m, mc);
        if (jump) drawJumpCircles(context, jc);
        if (trail) drawTrail(context, tr);
        if (hitCol) drawHitColor(context, hc, mc);
        if (bubble) drawBubble(context, hb);
        if (orbit) drawOrbit(context, ob, mc);
        if (death) drawDeath(context, dm);
        if (drone) drawDrone(context, dm);
        if (blockHl) drawBlockHighlight(context, bh, mc);
        if (hat) drawHats(context, ht, mc);
        if (espOn) drawTargetEsp(context, te, mc);
        if (partOn) drawHitParticles(context, hpm, mc);
        if (highOn) drawTargetHighlight(context, thm, mc);
        if (ftOn) drawFunTime(context, ftm, mc);
        if (accOn) drawAccessories(context, acm, mc);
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

    /** Полупрозрачные «крылья-веер» по бокам цели, лениво машут. */
    private static void drawWings(Matrix4fc m, float cx, float cy, float cz, float viewYaw, float time,
                                  float[] c, float op) {
        // «вправо» относительно взгляда игрока: так крылья всегда видны по бокам цели
        float sx = (float) -Math.cos(viewYaw), sz = (float) -Math.sin(viewYaw);
        int n = 9;
        for (int side = -1; side <= 1; side += 2) {
            float flap = (float) Math.sin(time * 1.4f + (side > 0 ? 0f : 0.6f)) * 0.18f;
            float rx = cx + sx * side * 0.28f, ry = cy + 0.25f, rz = cz + sz * side * 0.28f;
            float[] px = new float[n + 1], py = new float[n + 1], pz = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                float phi = -0.45f + i * (1.5f / n) + flap;
                float len = 1.1f * (0.65f + 0.35f * (float) Math.cos(i * 0.9f));
                px[i] = rx + sx * side * (0.35f + len * (float) Math.cos(phi));
                py[i] = ry + len * (float) Math.sin(phi) * 1.1f;
                pz[i] = rz + sz * side * (0.35f + len * (float) Math.cos(phi));
            }
            for (int i = 0; i < n; i++) {
                float a = op * (0.10f + 0.12f * i / n);
                quad(m, rx, ry, rz, px[i], py[i], pz[i], px[i + 1], py[i + 1], pz[i + 1], rx, ry, rz,
                        c[0] * 0.6f + 0.35f, c[1] * 0.6f + 0.35f, c[2] * 0.6f + 0.4f, a);
            }
        }
    }

    // ================== Шахед ==================

    /** Перевод точек модели дрона из локальных координат в мир (с поворотом и масштабом). */
    private static final class DroneXf {
        final float ox, oy, oz, cyaw, syaw, cp, sp, scale;

        DroneXf(float ox, float oy, float oz, double yaw, double pitch, float scale) {
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            this.cyaw = (float) Math.cos(yaw);
            this.syaw = (float) Math.sin(yaw);
            this.cp = (float) Math.cos(pitch);
            this.sp = (float) Math.sin(pitch);
            this.scale = scale;
        }

        /** Локально: вперёд +X, вверх +Y, вправо +Z. */
        void p(float lx, float ly, float lz, float[] o) {
            lx *= scale;
            ly *= scale;
            lz *= scale;
            float x1 = lx * cp - ly * sp;
            float y1 = lx * sp + ly * cp;
            o[0] = ox + x1 * cyaw + lz * syaw;
            o[1] = oy + y1;
            o[2] = oz - x1 * syaw + lz * cyaw;
        }
    }

    /** Четырёхугольник в локальных координатах дрона (12 чисел: 4 точки по x, y, z). */
    private static void lq(Matrix4fc m, DroneXf xf, float r, float g, float b, float[] c) {
        float[] p0 = new float[3], p1 = new float[3], p2 = new float[3], p3 = new float[3];
        xf.p(c[0], c[1], c[2], p0);
        xf.p(c[3], c[4], c[5], p1);
        xf.p(c[6], c[7], c[8], p2);
        xf.p(c[9], c[10], c[11], p3);
        quad(m, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], p2[0], p2[1], p2[2], p3[0], p3[1], p3[2], r, g, b, 1f);
    }

    /** Параллелепипед в локальных координатах дрона. */
    private static void lbox(Matrix4fc m, DroneXf xf, float x1, float y1, float z1, float x2, float y2, float z2,
                             float r, float g, float b) {
        lq(m, xf, r, g, b, new float[]{x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2});
        lq(m, xf, r, g, b, new float[]{x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2});
        lq(m, xf, r, g, b, new float[]{x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1});
        lq(m, xf, r, g, b, new float[]{x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2});
        lq(m, xf, r, g, b, new float[]{x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1});
        lq(m, xf, r, g, b, new float[]{x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1});
    }

    /** Шахед: дрон с дельтовидным крылом, летит к точке смерти и взрывается (взрыв делает модуль). */
    private static void drawDrone(WorldRenderContext context, DeathEffectsModule dm) {
        double t = (System.currentTimeMillis() - dm.droneStart) / dm.flightMs;
        if (t < 0 || t >= 1) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        double[] pos = new double[3];
        dm.dronePos(t, pos);

        // Направление полёта задаёт поворот модели
        double dx = dm.ex - dm.sx, dy = dm.ey - dm.sy, dz = dm.ez - dm.sz;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        double yaw = Math.atan2(-dz, dx);
        double pitch = Math.atan2(dy, horiz);
        DroneXf xf = new DroneXf((float) (pos[0] - cam.x), (float) (pos[1] - cam.y), (float) (pos[2] - cam.z),
                yaw, pitch, (float) dm.droneSize.value);

        // Фюзеляж и нос
        lbox(mat, xf, -1.0f, -0.11f, -0.11f, 1.1f, 0.11f, 0.11f, 0.86f, 0.86f, 0.82f);
        lbox(mat, xf, 1.1f, -0.07f, -0.07f, 1.5f, 0.07f, 0.07f, 0.95f, 0.45f, 0.15f);
        // Дельта-крыло (сверху и снизу, чтобы было видно с любой стороны)
        for (float y : new float[]{0.025f, -0.025f}) {
            lq(mat, xf, 0.78f, 0.78f, 0.74f, new float[]{1.0f, y, 0f, -1.1f, y, -1.1f, -1.1f, y, 1.1f, -1.1f, y, 1.1f});
        }
        // Вертикальные шайбы на концах крыла
        for (float z : new float[]{-1.05f, 1.05f}) {
            lq(mat, xf, 0.7f, 0.7f, 0.66f, new float[]{-0.6f, 0.02f, z, -1.2f, 0.02f, z, -1.2f, 0.5f, z, -1.0f, 0.5f, z});
        }
        // Двигатель и вращающийся винт
        lbox(mat, xf, -1.18f, -0.14f, -0.14f, -1.0f, 0.14f, 0.14f, 0.3f, 0.3f, 0.3f);
        float spin = (System.currentTimeMillis() % 100000L) / 40f;
        for (int k = 0; k < 2; k++) {
            float a = spin + k * 1.5708f;
            float uy = (float) Math.cos(a) * 0.5f, uz = (float) Math.sin(a) * 0.5f;
            float vy = -(float) Math.sin(a) * 0.05f, vz = (float) Math.cos(a) * 0.05f;
            lq(mat, xf, 0.15f, 0.15f, 0.15f, new float[]{
                    -1.22f, -uy - vy, -uz - vz, -1.22f, uy - vy, uz - vz,
                    -1.22f, uy + vy, uz + vz, -1.22f, -uy + vy, -uz + vz});
        }
        // Свечение на носу: красный огонёк
        float[] n = new float[3];
        xf.p(1.55f, 0f, 0f, n);
        ring(mat, n[0], n[1], n[2], 0.18f, 0.08f, 0.08f, 12, 0, false, 1f, 0.3f, 0.1f, 0.8f);
    }

    // ================== Эффект цели и частицы ударов ==================

    /** Эффект цели боя: призраки, кольца или осколки стекла. */
    private static void drawTargetEsp(WorldRenderContext context, TargetEspModule te, Minecraft mc) {
        LivingEntity t = CombatState.get(te.hold.value);
        if (t == null || mc.level == null) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = t.getPosition(partial);
        float ox = (float) (pos.x - cam.x), oy = (float) (pos.y - cam.y), oz = (float) (pos.z - cam.z);

        long now = System.currentTimeMillis();
        float remain = (float) (te.hold.value * 1000 - (now - CombatState.lastActivityMs()));
        float op = (float) (te.opacity.value / 100.0) * Math.max(0f, Math.min(1f, remain / 500f));
        if (op <= 0.01f) return;

        float time = (now % 100000L) / 1000f * (float) te.speed.value;
        float height = t.getBbHeight();
        float radius = (Math.max(0.5f, t.getBbWidth()) * 0.9f + 0.35f) * (float) te.size.value;
        float[] c1 = rgb(te.color.rgb), c2 = rgb(te.color2.rgb);
        switch (te.style.index) {
            case 1 -> espRings(mat, ox, oy, oz, height, radius, time, c1, c2, op);
            case 2 -> espShards(mat, ox, oy, oz, height, radius, time, c1, c2, op);
            default -> espGhosts(mat, ox, oy, oz, height, radius, time, c1, c2, op);
        }
    }

    /** Мягко светящийся шар: яркое ядро и несколько слоёв свечения из колец. */
    private static void orb(Matrix4fc m, float x, float y, float z, float r, float[] c, float a) {
        float s = r * 0.55f;
        solidBox(m, x - s, y - s, z - s, x + s, y + s, z + s, 1f, 1f, 1f, Math.min(1f, a));
        float[] radii = {r, r * 1.7f, r * 2.6f};
        float[] alphas = {0.35f, 0.16f, 0.07f};
        for (int layer = 0; layer < 3; layer++) {
            float bigR = radii[layer];
            for (int i = 1; i < 4; i++) {
                double phi = -Math.PI / 2 + Math.PI * i / 4;
                float yy = y + bigR * (float) Math.sin(phi);
                float rr = Math.max(0.01f, bigR * (float) Math.cos(phi));
                float hw = Math.min(bigR * 0.5f, rr * 0.9f);
                ring(m, x, yy, z, rr, hw, bigR * 0.5f, 12, 0, false, c[0], c[1], c[2], a * alphas[layer]);
            }
        }
    }

    /** Мерцающая четырёхлучевая звёздочка: длинный вертикальный луч и короткие горизонтальные. */
    private static void sparkle(Matrix4fc m, float x, float y, float z, float s, float[] c, float a) {
        ribbon(m, x, y - s * 1.7f, z, x, y + s * 1.7f, z, s * 0.14f, c[0], c[1], c[2], a);
        ribbon(m, x - s, y, z, x + s, y, z, s * 0.14f, 1f, 1f, 1f, a);
        ribbon(m, x, y, z - s, x, y, z + s, s * 0.14f, 1f, 1f, 1f, a);
    }

    private static float pseudo(int i) {
        return ((i * 37) % 10) / 10f;
    }

    /** Мелкие мерцающие блёстки, медленно поднимающиеся вокруг цели. */
    private static void espSparkles(Matrix4fc m, float ox, float oy, float oz, float h, float r, float time,
                                    float[] c1, float[] c2, float op) {
        for (int i = 0; i < 12; i++) {
            float ang = time * 0.4f + i * 0.53f;
            float rad = r * (0.55f + 0.5f * pseudo(i));
            float y = oy + h * ((time * 0.15f + i * 0.083f) % 1f);
            float tw = (float) Math.sin(time * 3f + i * 1.9f);
            float a = 0.35f + 0.65f * tw * tw;
            sparkle(m, ox + (float) Math.cos(ang) * rad, y, oz + (float) Math.sin(ang) * rad, 0.035f,
                    i % 2 == 0 ? c1 : c2, op * a);
        }
    }

    /** Лист-комета: хвост из сегментов, ширина по профилю «капли» (круглая голова, острый кончик). */
    private static void comet(Matrix4fc m, float[] px, float[] py, float[] pz, float maxW,
                              float r, float g, float b, float a) {
        int n = px.length;
        for (int k = 1; k < n; k++) {
            float f = k / (float) (n - 1);
            float prof = f < 0.15f ? 0.6f + 0.4f * (f / 0.15f) : (1f - f) / 0.85f;
            ribbon(m, px[k - 1], py[k - 1], pz[k - 1], px[k], py[k], pz[k], maxW * prof,
                    r, g, b, a * (1f - f * 0.6f));
        }
    }

    /**
     * Призраки: быстрые «листья-кометы» кружат вокруг цели. У каждой три слоя свечения:
     * широкий цветной ореол, средний и белая сердцевина. Рядом плавают мелкие огоньки.
     */
    private static void espGhosts(Matrix4fc m, float ox, float oy, float oz, float h, float r, float time,
                                  float[] c1, float[] c2, float op) {
        int tail = 14;
        for (int g = 0; g < 3; g++) {
            float[] col = g % 2 == 0 ? c1 : c2;
            float[] px = new float[tail], py = new float[tail], pz = new float[tail];
            for (int k = 0; k < tail; k++) {
                float tk = time * 1.5f - k * 0.05f;
                float ang = tk * 1.9f + g * 2.1f;
                float rad = r * (0.8f + 0.25f * (float) Math.sin(tk * 0.8f + g * 1.3f));
                px[k] = ox + (float) Math.cos(ang) * rad;
                pz[k] = oz + (float) Math.sin(ang) * rad;
                py[k] = oy + h * (0.5f + 0.5f * (float) Math.sin(tk * 1.25f + g * 1.9f));
            }
            comet(m, px, py, pz, 0.075f, col[0], col[1], col[2], op * 0.25f);
            comet(m, px, py, pz, 0.042f, col[0] * 0.5f + 0.5f, col[1] * 0.5f + 0.5f, col[2] * 0.5f + 0.5f, op * 0.6f);
            comet(m, px, py, pz, 0.018f, 1f, 1f, 1f, op * 0.95f);
            orb(m, px[0], py[0], pz[0], 0.06f * Math.max(0.8f, r), col, op);
        }
        // Мелкие огоньки: поднимаются по кругу, мерцают
        for (int i = 0; i < 14; i++) {
            float ang = time * 0.9f + i * 0.39f;
            float rad = r * (0.55f + 0.65f * pseudo(i + 2));
            float y = oy + h * ((time * 0.07f + i * 0.071f) % 1f);
            float fl = 0.6f + 0.4f * (float) Math.sin(time * 3f + i);
            float[] col = i % 3 == 0 ? new float[]{1f, 1f, 1f} : (i % 3 == 1 ? c1 : c2);
            orb(m, ox + (float) Math.cos(ang) * rad, y, oz + (float) Math.sin(ang) * rad,
                    0.022f + 0.018f * pseudo(i), col, op * fl);
        }
        espSparkles(m, ox, oy, oz, h, r, time, c1, c2, op);
    }

    /**
     * Кольца: толстое светящееся кольцо с градиентом (фиолетовый край, синее тело, белая нить)
     * плавно ходит по телу вверх-вниз; внутри лёгкая подсветка, вокруг бегут огоньки.
     */
    private static void espRings(Matrix4fc m, float ox, float oy, float oz, float h, float r, float time,
                                 float[] c1, float[] c2, float op) {
        float rr = r * 0.85f;
        float y1 = oy + h * (0.55f + 0.38f * (float) Math.sin(time * 0.6f));
        float y2 = oy + h * (0.55f + 0.38f * (float) Math.sin(time * 0.6f - 0.7f));
        disk(m, ox, y1, oz, rr, 40, c1[0], c1[1], c1[2], op * 0.07f);
        ring(m, ox, y1, oz, rr, 0.34f, 0.03f, 56, 0, false, c2[0], c2[1], c2[2], op * 0.09f);
        ring(m, ox, y1, oz, rr, 0.21f, 0.03f, 56, 0, false, c2[0], c2[1], c2[2], op * 0.2f);
        ring(m, ox, y1, oz, rr, 0.12f, 0.035f, 56, 0, false, c1[0], c1[1], c1[2], op * 0.45f);
        ring(m, ox, y1, oz, rr, 0.055f, 0.03f, 56, 0, false,
                c1[0] * 0.5f + 0.5f, c1[1] * 0.5f + 0.5f, c1[2] * 0.5f + 0.5f, op * 0.85f);
        ring(m, ox, y1, oz, rr, 0.02f, 0.025f, 56, 0, false, 1f, 1f, 1f, op * 0.95f);
        ring(m, ox, y2, oz, rr * 0.92f, 0.08f, 0.02f, 48, 0, false, c2[0], c2[1], c2[2], op * 0.3f); // бледный след
        for (int i = 0; i < 10; i++) {
            float ang = time * 1.3f + i * 0.628f;
            float[] col = i % 2 == 0 ? c1 : c2;
            float y = y1 + (float) Math.sin(time * 2.2f + i * 1.3f) * 0.16f;
            orb(m, ox + (float) Math.cos(ang) * rr * 1.08f, y, oz + (float) Math.sin(ang) * rr * 1.08f,
                    0.03f, col, op * 0.9f);
        }
        espSparkles(m, ox, oy, oz, h, r, time, c1, c2, op);
    }

    /**
     * Осколки стекла: семь тонких высоких кристаллов вокруг цели со светлой сердцевиной и бликом
     * на вершине. В начале боя «вырастают» из земли, при каждом ударе слегка вытягиваются.
     */
    private static void espShards(Matrix4fc m, float ox, float oy, float oz, float h, float r, float time,
                                  float[] c1, float[] c2, float op) {
        long now = System.currentTimeMillis();
        float grow = Math.min(1f, (now - CombatState.startMs()) / 450f);
        grow = 1f - (1f - grow) * (1f - grow) * (1f - grow);
        float pulse = 1f + 0.25f * Math.max(0f, 1f - (now - CombatState.lastHitMs()) / 250f);
        int n = 7;
        for (int i = 0; i < n; i++) {
            float ang = i * (float) (Math.PI * 2 / n) + time * 0.18f;
            float rad = r * (0.8f + 0.18f * (float) Math.sin(time * 0.9f + i * 1.4f));
            float bx = ox + (float) Math.cos(ang) * rad;
            float bz = oz + (float) Math.sin(ang) * rad;
            float by = oy + 0.05f + 0.06f * (float) Math.sin(time * 1.1f + i * 1.7f);
            float tilt = 0.32f + 0.12f * ((i * 3) % 4) / 3f;
            float dx = (float) Math.cos(ang) * tilt, dy = 1f, dz = (float) Math.sin(ang) * tilt;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= len; dy /= len; dz /= len;
            float L = h * (0.55f + 0.4f * (((i * 5) % 7) / 6f)) * grow * pulse;
            float[] col = i % 2 == 0 ? c2 : c1;
            crystal(m, bx, by, bz, dx, dy, dz, L, 0.052f, col[0], col[1], col[2], op * 0.6f);
            crystal(m, bx, by, bz, dx, dy, dz, L * 0.85f, 0.022f, col[0] * 0.4f + 0.6f, col[1] * 0.4f + 0.6f,
                    col[2] * 0.4f + 0.6f, op * 0.8f);
            sparkle(m, bx + dx * L, by + dy * L, bz + dz * L, 0.05f, col, op * 0.8f * grow);
        }
        for (int i = 0; i < 10; i++) {
            float ang = time * 0.5f + i * 0.63f;
            float rad = r * (0.5f + 0.7f * pseudo(i + 5));
            float y = oy + h * ((time * 0.06f + i * 0.1f) % 1f);
            float fl = 0.5f + 0.5f * (float) Math.sin(time * 3f + i * 2f);
            orb(m, ox + (float) Math.cos(ang) * rad, y, oz + (float) Math.sin(ang) * rad,
                    0.028f, i % 2 == 0 ? c1 : c2, op * fl);
        }
    }

    /** Кристалл: шестигранная призма с острым верхом и коротким острым низом, грани разной яркости. */
    private static void crystal(Matrix4fc m, float bx, float by, float bz, float dx, float dy, float dz,
                                float len, float w, float r, float g, float b, float a) {
        float hx = 1f, hy = 0f, hz = 0f;
        float ux = dy * hz - dz * hy, uy = dz * hx - dx * hz, uz = dx * hy - dy * hx;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        int n = 6;
        float[][] top = new float[n][3], bot = new float[n][3];
        for (int k = 0; k < n; k++) {
            float ca = (float) Math.cos(k * Math.PI * 2 / n), sa = (float) Math.sin(k * Math.PI * 2 / n);
            float ox = (ux * ca + vx * sa) * w, oy = (uy * ca + vy * sa) * w, oz = (uz * ca + vz * sa) * w;
            top[k][0] = bx + dx * len * 0.72f + ox;
            top[k][1] = by + dy * len * 0.72f + oy;
            top[k][2] = bz + dz * len * 0.72f + oz;
            bot[k][0] = bx + ox;
            bot[k][1] = by + oy;
            bot[k][2] = bz + oz;
        }
        float tx = bx + dx * len, ty = by + dy * len, tz = bz + dz * len;
        float ex = bx - dx * len * 0.18f, ey = by - dy * len * 0.18f, ez = bz - dz * len * 0.18f;
        for (int k = 0; k < n; k++) {
            int k2 = (k + 1) % n;
            float shade = 0.7f + 0.3f * (k % 2);
            float[] t0 = top[k], t1 = top[k2], b0 = bot[k], b1 = bot[k2];
            quad(m, tx, ty, tz, t0[0], t0[1], t0[2], t1[0], t1[1], t1[2], tx, ty, tz, r * shade, g * shade, b * shade, a);
            quad(m, t0[0], t0[1], t0[2], b0[0], b0[1], b0[2], b1[0], b1[1], b1[2], t1[0], t1[1], t1[2],
                    r * shade, g * shade, b * shade, a * 0.8f);
            quad(m, ex, ey, ez, b0[0], b0[1], b0[2], b1[0], b1[1], b1[2], ex, ey, ez,
                    r * shade * 0.8f, g * shade * 0.8f, b * shade * 0.8f, a);
            // светлое ребро от плеча к вершине
            ribbon(m, t0[0], t0[1], t0[2], tx, ty, tz, 0.004f, 1f, 1f, 1f, a * 0.7f);
        }
    }

    /** Частицы ударов: искры (штрихи с огоньком), шары или звёздочки. */
    private static void drawHitParticles(WorldRenderContext context, HitParticlesModule hp, Minecraft mc) {
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float[] c1 = rgb(hp.color.rgb), c2 = rgb(hp.color2.rgb);
        float size = (float) hp.size.value;
        long ms = System.currentTimeMillis();
        for (double[] p : hp.list) {
            float f = (float) (p[6] / p[7]);
            float a = Math.min(1f, f * 2f);
            float x = (float) (p[0] + p[3] * partial - cam.x);
            float y = (float) (p[1] + p[4] * partial - cam.y);
            float z = (float) (p[2] + p[5] * partial - cam.z);
            float[] col = p[8] == 0 ? c1 : c2;
            switch (hp.style.index) {
                case 0 -> {
                    float vx = (float) p[3], vy = (float) p[4], vz = (float) p[5];
                    ribbon(mat, x - vx * 4f, y - vy * 4f, z - vz * 4f, x, y, z, 0.014f * size,
                            col[0], col[1], col[2], a * 0.9f);
                    star(mat, x, y, z, 0.03f * size, 1f, 1f, 1f, a);
                }
                case 1 -> {
                    float s = 0.04f * size;
                    solidBox(mat, x - s * 2.4f, y - s * 2.4f, z - s * 2.4f, x + s * 2.4f, y + s * 2.4f, z + s * 2.4f,
                            col[0], col[1], col[2], a * 0.22f);
                    solidBox(mat, x - s, y - s, z - s, x + s, y + s, z + s, 1f, 1f, 1f, a);
                }
                default -> {
                    float tw = (float) Math.sin(ms / 70.0 + p[0] * 40);
                    sparkle(mat, x, y, z, 0.06f * size, col, a * (0.55f + 0.45f * tw * tw));
                }
            }
        }
    }

    // ================== Аксессуары на персонаже ==================

    /** Нимб, корона, крылья и хвост на твоём персонаже (виден от третьего лица). */
    private static void drawAccessories(WorldRenderContext context, AccessoriesModule ac, Minecraft mc) {
        if (mc.player == null) return;
        boolean first = mc.options.getCameraType().isFirstPerson();
        if (first && !ac.firstPerson.value) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 p = mc.player.getPosition(partial);
        float ox = (float) (p.x - cam.x), oy = (float) (p.y - cam.y), oz = (float) (p.z - cam.z);
        // Куда повёрнуто тело: вперёд (f) и вправо (r) в горизонтальной плоскости
        float bodyDeg = mc.player.yBodyRotO + (mc.player.yBodyRot - mc.player.yBodyRotO) * partial;
        float yaw = (float) Math.toRadians(bodyDeg);
        float fx = (float) -Math.sin(yaw), fz = (float) Math.cos(yaw);
        float rx = (float) -Math.cos(yaw), rz = (float) -Math.sin(yaw);
        float h = mc.player.getBbHeight();
        float size = (float) ac.size.value;
        float op = (float) (ac.opacity.value / 100.0);
        float time = (System.currentTimeMillis() % 100000L) / 1000f * (float) ac.flap.value;
        float[] c1 = rgb(ac.color.rgb), c2 = rgb(ac.color2.rgb);

        if (ac.halo.value) accHalo(mat, ox, oy + h + 0.2f * size, oz, size, c1, op);
        if (ac.crown.value) accCrown(mat, ox, oy + h - 0.04f, oz, size, c1, c2, op);
        if (ac.wings.value) {
            float back = mc.player.isCrouching() ? 0.18f : 0f; // при приседании крылья чуть отходят назад
            float wy = oy + h * 0.72f;
            switch (ac.wingStyle.index) {
                case 1 -> accDragonWings(mat, ox - fx * back, wy, oz - fz * back, fx, fz, rx, rz, size, time, c1, c2, op);
                case 2 -> accCrystalWings(mat, ox - fx * back, wy, oz - fz * back, fx, fz, rx, rz, size, time, c1, c2, op);
                default -> accAngelWings(mat, ox - fx * back, wy, oz - fz * back, fx, fz, rx, rz, size, time, c1, c2, op);
            }
        }
        if (ac.tail.value) accTail(mat, ox, oy + h * 0.45f, oz, fx, fz, rx, rz, size, time, c1, c2, op);
    }

    /** Нимб: светящееся кольцо над головой. */
    private static void accHalo(Matrix4fc m, float x, float y, float z, float size, float[] c, float op) {
        float r = 0.3f * size;
        ring(m, x, y, z, r, 0.12f, 0.03f, 40, 0, false, c[0], c[1], c[2], op * 0.18f);
        ring(m, x, y, z, r, 0.06f, 0.03f, 40, 0, false, c[0], c[1], c[2], op * 0.6f);
        ring(m, x, y, z, r, 0.025f, 0.025f, 40, 0, false, 1f, 1f, 0.9f, op);
    }

    /** Корона: ободок и восемь зубцов с камнями на кончиках. */
    private static void accCrown(Matrix4fc m, float x, float y, float z, float size, float[] c, float[] gem, float op) {
        float r = 0.25f * size;
        int n = 8;
        ring(m, x, y + 0.01f, z, r, 0.035f, 0.035f, 32, 0, false, c[0], c[1], c[2], op);
        for (int i = 0; i < n; i++) {
            float a0 = (float) (i * Math.PI * 2 / n), a1 = (float) ((i + 1) * Math.PI * 2 / n);
            float am = (a0 + a1) / 2f;
            float hh = (i % 2 == 0 ? 0.26f : 0.17f) * size;
            float tx = x + (float) Math.cos(am) * r, tz = z + (float) Math.sin(am) * r;
            quad(m, x + (float) Math.cos(a0) * r, y, z + (float) Math.sin(a0) * r,
                    x + (float) Math.cos(a1) * r, y, z + (float) Math.sin(a1) * r,
                    tx, y + hh, tz, tx, y + hh, tz, c[0], c[1], c[2], op);
            if (i % 2 == 0) star(m, tx, y + hh + 0.02f, tz, 0.045f * size, gem[0], gem[1], gem[2], op);
        }
    }

    /** Ангельские крылья: веер перьев с мягким свечением, машут. */
    private static void accAngelWings(Matrix4fc m, float ox, float oy, float oz, float fx, float fz, float rx, float rz,
                                      float size, float time, float[] c1, float[] c2, float op) {
        float[] col = {c1[0] * 0.35f + 0.65f, c1[1] * 0.35f + 0.65f, c1[2] * 0.35f + 0.65f}; // светлее основного цвета
        float flap = (float) Math.sin(time * 2.2f) * 0.2f;
        for (int side = -1; side <= 1; side += 2) {
            float x0 = ox - fx * 0.14f + rx * side * 0.1f, y0 = oy, z0 = oz - fz * 0.14f + rz * side * 0.1f;
            for (int i = 0; i < 8; i++) {
                float a = 1.2f - i * 0.24f + flap * (1f - i * 0.07f);
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float dx = (rx * side * 0.85f - fx * 0.35f) * ca, dy = sa, dz = (rz * side * 0.85f - fz * 0.35f) * ca;
                float len = size * (0.55f + 0.65f * (float) Math.sin(Math.PI * (i + 1) / 9.0));
                float tx = x0 + dx * len, ty = y0 + dy * len, tz = z0 + dz * len;
                float px = -dz, pz = dx; // перпендикуляр в горизонтальной плоскости
                float pl = (float) Math.sqrt(px * px + pz * pz);
                if (pl < 1e-4f) continue;
                float wd = 0.095f * size / pl;
                float mx = x0 + dx * len * 0.45f, my = y0 + dy * len * 0.45f, mz = z0 + dz * len * 0.45f;
                // мягкий ореол и само перо
                quad(m, x0, y0, z0, mx + px * wd * 1.7f, my, mz + pz * wd * 1.7f, tx, ty, tz,
                        mx - px * wd * 1.7f, my, mz - pz * wd * 1.7f, c2[0], c2[1], c2[2], op * 0.18f);
                quad(m, x0, y0, z0, mx + px * wd, my, mz + pz * wd, tx, ty, tz,
                        mx - px * wd, my, mz - pz * wd, col[0], col[1], col[2], op * 0.92f);
                star(m, tx, ty, tz, 0.035f * size, 1f, 1f, 1f, op * 0.8f);
            }
        }
    }

    /** Драконьи крылья: кости и перепонки между пальцами. */
    private static void accDragonWings(Matrix4fc m, float ox, float oy, float oz, float fx, float fz, float rx, float rz,
                                       float size, float time, float[] c1, float[] c2, float op) {
        float flap = (float) Math.sin(time * 1.8f) * 0.28f;
        for (int side = -1; side <= 1; side += 2) {
            float x0 = ox - fx * 0.14f + rx * side * 0.08f, y0 = oy, z0 = oz - fz * 0.14f + rz * side * 0.08f;
            // Плечо, локоть, запястье
            float ex = x0 + (rx * side * 0.45f - fx * 0.15f) * size, ey = y0 + (0.5f + flap * 0.5f) * size;
            float ez = z0 + (rz * side * 0.45f - fz * 0.15f) * size;
            float wx = ex + rx * side * 0.55f * size, wy = ey + (0.12f + flap * 0.4f) * size;
            float wz = ez + rz * side * 0.55f * size;
            ribbon(m, x0, y0, z0, ex, ey, ez, 0.03f * size, c1[0], c1[1], c1[2], op);
            ribbon(m, ex, ey, ez, wx, wy, wz, 0.025f * size, c1[0], c1[1], c1[2], op);
            int fingers = 4;
            float[] tx = new float[fingers], ty = new float[fingers], tz = new float[fingers];
            for (int k = 0; k < fingers; k++) {
                float b = 0.55f - k * 0.38f + flap;
                float cb = (float) Math.cos(b), sb = (float) Math.sin(b);
                float len = (1.05f - k * 0.12f) * size;
                tx[k] = wx + (rx * side * 0.9f - fx * 0.3f) * cb * len;
                ty[k] = wy + sb * len;
                tz[k] = wz + (rz * side * 0.9f - fz * 0.3f) * cb * len;
                ribbon(m, wx, wy, wz, tx[k], ty[k], tz[k], 0.018f * size, c1[0], c1[1], c1[2], op);
            }
            // Перепонки: между пальцами и вдоль тела
            float lx = x0, ly = y0 - 0.25f * size, lz = z0;
            for (int k = 0; k < fingers - 1; k++) {
                quad(m, wx, wy, wz, tx[k], ty[k], tz[k], tx[k + 1], ty[k + 1], tz[k + 1], wx, wy, wz,
                        c2[0], c2[1], c2[2], op * 0.6f);
            }
            quad(m, lx, ly, lz, wx, wy, wz, tx[fingers - 1], ty[fingers - 1], tz[fingers - 1], lx, ly, lz,
                    c2[0], c2[1], c2[2], op * 0.5f);
            quad(m, x0, y0, z0, ex, ey, ez, wx, wy, wz, x0, y0, z0, c2[0], c2[1], c2[2], op * 0.45f);
        }
    }

    /** Кристальные крылья: веер светящихся кристаллов. */
    private static void accCrystalWings(Matrix4fc m, float ox, float oy, float oz, float fx, float fz, float rx, float rz,
                                        float size, float time, float[] c1, float[] c2, float op) {
        float flap = (float) Math.sin(time * 1.6f) * 0.15f;
        for (int side = -1; side <= 1; side += 2) {
            float x0 = ox - fx * 0.14f + rx * side * 0.1f, y0 = oy, z0 = oz - fz * 0.14f + rz * side * 0.1f;
            for (int i = 0; i < 7; i++) {
                float a = 1.1f - i * 0.28f + flap;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float dx = (rx * side * 0.8f - fx * 0.4f) * ca, dy = sa, dz = (rz * side * 0.8f - fz * 0.4f) * ca;
                float dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= dl; dy /= dl; dz /= dl;
                float len = size * (0.5f + 0.5f * (float) Math.sin(Math.PI * (i + 1) / 8.0));
                float[] col = i % 2 == 0 ? c1 : c2;
                crystal(m, x0, y0, z0, dx, dy, dz, len, 0.05f * size, col[0], col[1], col[2], op * 0.75f);
                crystal(m, x0, y0, z0, dx, dy, dz, len * 0.85f, 0.022f * size, col[0] * 0.4f + 0.6f,
                        col[1] * 0.4f + 0.6f, col[2] * 0.4f + 0.6f, op * 0.9f);
            }
        }
    }

    /** Хвост: цепочка сегментов, плавно виляет. */
    private static void accTail(Matrix4fc m, float ox, float oy, float oz, float fx, float fz, float rx, float rz,
                                float size, float time, float[] c1, float[] c2, float op) {
        int n = 12;
        float px = ox - fx * 0.12f, py = oy, pz = oz - fz * 0.12f;
        for (int k = 1; k <= n; k++) {
            float wag = (float) Math.sin(time * 2.5f - k * 0.45f) * 0.045f * k * size;
            float nx = ox - fx * (0.12f + 0.085f * k) * size + rx * wag;
            float ny = oy - 0.012f * k * size + (float) Math.sin(time * 1.7f - k * 0.3f) * 0.01f * k;
            float nz = oz - fz * (0.12f + 0.085f * k) * size + rz * wag;
            float f = 1f - k / (float) (n + 2);
            ribbon(m, px, py, pz, nx, ny, nz, 0.05f * size * f + 0.008f, c1[0], c1[1], c1[2], op * 0.95f);
            px = nx; py = ny; pz = nz;
        }
        star(m, px, py, pz, 0.07f * size, c2[0], c2[1], c2[2], op);
    }

    // ================== Подсветка блока и шляпа ==================

    /** Заливка и контур блока под прицелом (по форме блока). */
    private static void drawBlockHighlight(WorldRenderContext context, BlockHighlightModule bh, Minecraft mc) {
        if (mc.level == null || !(mc.hitResult instanceof BlockHitResult bhr)
                || bhr.getType() != HitResult.Type.BLOCK) return;
        BlockPos bp = bhr.getBlockPos();
        VoxelShape shape = mc.level.getBlockState(bp).getShape(mc.level, bp);
        if (shape.isEmpty()) return;
        AABB bb = shape.bounds();
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float grow = 0.004f;
        float x1 = (float) (bp.getX() + bb.minX - cam.x) - grow, x2 = (float) (bp.getX() + bb.maxX - cam.x) + grow;
        float y1 = (float) (bp.getY() + bb.minY - cam.y) - grow, y2 = (float) (bp.getY() + bb.maxY - cam.y) + grow;
        float z1 = (float) (bp.getZ() + bb.minZ - cam.z) - grow, z2 = (float) (bp.getZ() + bb.maxZ - cam.z) + grow;
        float[] c = rgb(bh.color.rgb);
        float pulse = bh.pulse.value ? 0.75f + 0.25f * (float) Math.sin(System.currentTimeMillis() / 300.0) : 1f;
        if (bh.fill.value) {
            solidBox(mat, x1, y1, z1, x2, y2, z2, c[0], c[1], c[2], (float) (bh.fillAlpha.value / 100.0) * pulse);
        }
        if (bh.outline.value) {
            edges(mat, x1, y1, z1, x2, y2, z2, 0.012f, c[0], c[1], c[2], (float) (bh.outlineAlpha.value / 100.0));
        }
    }

    /** Конусные шляпы над головами: вращающийся конус из треугольников и дно. */
    private static void drawHats(WorldRenderContext context, HatModule ht, Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        LivingEntity combat = CombatState.get(5);
        double time = (System.currentTimeMillis() % 100000L) / 1000.0 * ht.speed.value;
        float[] base = rgb(ht.color.rgb);
        float size = (float) ht.size.value;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || le == mc.player || le.isInvisible()) continue;
            boolean ok = ht.who.index == 0 ? le == combat : le instanceof Player;
            if (!ok || le.distanceToSqr(mc.player) > 1024) continue;

            Vec3 pos = le.getPosition(partial);
            float x = (float) (pos.x - cam.x);
            float y = (float) (pos.y - cam.y) + le.getBbHeight() + 0.02f;
            float z = (float) (pos.z - cam.z);
            float R = 0.5f * size, H = 0.42f * size;
            int n = 28;
            float step = (float) (Math.PI * 2 / n);
            for (int i = 0; i < n; i++) {
                float a0 = (float) time + i * step, a1 = a0 + step;
                float[] col = ht.rainbow.value ? hsv(i / (float) n + (float) time * 0.08f)
                        : new float[]{base[0] * (i % 2 == 0 ? 1f : 0.8f), base[1] * (i % 2 == 0 ? 1f : 0.8f),
                                base[2] * (i % 2 == 0 ? 1f : 0.8f)};
                quad(mat, x, y + H, z,
                        x + (float) Math.cos(a0) * R, y, z + (float) Math.sin(a0) * R,
                        x + (float) Math.cos(a1) * R, y, z + (float) Math.sin(a1) * R,
                        x, y + H, z, col[0], col[1], col[2], 0.95f);
            }
            disk(mat, x, y, z, R, 28, base[0] * 0.6f, base[1] * 0.6f, base[2] * 0.6f, 0.9f);
        }
    }

    // ================== Овалы, подсветка цели, помощник FunTime ==================

    /** Базис «лицом к камере»: right и up (вверх всегда мировой). d = направление камера → точка. */
    private static float[][] billboard(float cx, float cy, float cz) {
        float dx = cx, dz = cz;
        float hl = (float) Math.sqrt(dx * dx + dz * dz);
        float[] r = hl < 1e-4f ? new float[]{1f, 0f, 0f} : new float[]{dz / hl, 0f, -dx / hl};
        return new float[][]{r, new float[]{0f, 1f, 0f}};
    }

    /** Линия со свечением: три слоя разной ширины и прозрачности. */
    private static void glowLine(Matrix4fc m, float ax, float ay, float az, float bx, float by, float bz,
                                 float w, float[] c, float a) {
        ribbon(m, ax, ay, az, bx, by, bz, w * 3.2f, c[0], c[1], c[2], a * 0.12f);
        ribbon(m, ax, ay, az, bx, by, bz, w * 1.8f, c[0], c[1], c[2], a * 0.35f);
        ribbon(m, ax, ay, az, bx, by, bz, w, c[0] * 0.4f + 0.6f, c[1] * 0.4f + 0.6f, c[2] * 0.4f + 0.6f, a * 0.95f);
    }

    /** Светящееся кольцо-овал, повёрнутое к камере. */
    private static void glowOval(Matrix4fc m, float cx, float cy, float cz, float rx, float ry, float[] c, float a) {
        float[][] bb = billboard(cx, cy, cz);
        float[] r = bb[0], u = bb[1];
        int n = 48;
        float px = 0, py = 0, pz = 0;
        for (int i = 0; i <= n; i++) {
            float th = (float) (i * Math.PI * 2 / n);
            float x = cx + r[0] * rx * (float) Math.cos(th) + u[0] * ry * (float) Math.sin(th);
            float y = cy + r[1] * rx * (float) Math.cos(th) + u[1] * ry * (float) Math.sin(th);
            float z = cz + r[2] * rx * (float) Math.cos(th) + u[2] * ry * (float) Math.sin(th);
            if (i > 0) {
                glowLine(m, px, py, pz, x, y, z, 0.022f, c, a);
                ribbon(m, px, py, pz, x, y, z, 0.007f, 1f, 1f, 1f, a * 0.9f); // белая нить
            }
            px = x; py = y; pz = z;
        }
    }

    /** Точка в плоскости «лицом к камере»: центр + right*x + up*y. */
    private static void bpt(float[][] bb, float cx, float cy, float cz, float x, float y, float[] out) {
        out[0] = cx + bb[0][0] * x + bb[1][0] * y;
        out[1] = cy + bb[0][1] * x + bb[1][1] * y;
        out[2] = cz + bb[0][2] * x + bb[1][2] * y;
    }

    /** Угловые скобки: четыре уголка вокруг центра, повёрнутые на rot. */
    private static void brackets(Matrix4fc m, float[][] bb, float cx, float cy, float cz, float s, float arm,
                                 float rot, float[] c, float a) {
        float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot);
        float[] p0 = new float[3], p1 = new float[3], p2 = new float[3];
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float x0 = sx * s, y0 = sy * s;
                float x1 = x0 - sx * arm, y1 = y0;       // горизонтальное плечо
                float x2 = x0, y2 = y0 - sy * arm;       // вертикальное плечо
                bpt(bb, cx, cy, cz, x0 * cs - y0 * sn, x0 * sn + y0 * cs, p0);
                bpt(bb, cx, cy, cz, x1 * cs - y1 * sn, x1 * sn + y1 * cs, p1);
                bpt(bb, cx, cy, cz, x2 * cs - y2 * sn, x2 * sn + y2 * cs, p2);
                glowLine(m, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], 0.02f, c, a);
                glowLine(m, p0[0], p0[1], p0[2], p2[0], p2[1], p2[2], 0.02f, c, a);
            }
        }
    }

    /** Ромб (плоский): четыре стороны с лёгким свечением. */
    private static void diamond(Matrix4fc m, float[][] bb, float cx, float cy, float cz, float rx, float ry,
                                float rot, float[] c, float a, float thin) {
        float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot);
        float[][] v = {{0, ry}, {rx, 0}, {0, -ry}, {-rx, 0}};
        float[] p = new float[3], q = new float[3];
        for (int i = 0; i < 4; i++) {
            float[] a0 = v[i], a1 = v[(i + 1) % 4];
            bpt(bb, cx, cy, cz, a0[0] * cs - a0[1] * sn, a0[0] * sn + a0[1] * cs, p);
            bpt(bb, cx, cy, cz, a1[0] * cs - a1[1] * sn, a1[0] * sn + a1[1] * cs, q);
            if (thin > 0f) {
                glowLine(m, p[0], p[1], p[2], q[0], q[1], q[2], thin, c, a);
            }
        }
        // заливка ромба двумя треугольниками
        float[] t = new float[3], r2 = new float[3], b2 = new float[3], l2 = new float[3];
        bpt(bb, cx, cy, cz, -sn * ry, cs * ry, t);
        bpt(bb, cx, cy, cz, cs * rx, sn * rx, r2);
        bpt(bb, cx, cy, cz, sn * ry, -cs * ry, b2);
        bpt(bb, cx, cy, cz, -cs * rx, -sn * rx, l2);
        quad(m, t[0], t[1], t[2], r2[0], r2[1], r2[2], b2[0], b2[1], b2[2], l2[0], l2[1], l2[2],
                c[0], c[1], c[2], a * (thin > 0f ? 0.1f : 0.85f));
    }

    /** Подсветка цели: рамка, ромб, полумесяцы или парящие алмазы. */
    private static void drawTargetHighlight(WorldRenderContext context, TargetHighlightModule th, Minecraft mc) {
        LivingEntity t = CombatState.get(th.hold.value);
        if (t == null || mc.level == null) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = t.getPosition(partial);
        float h = t.getBbHeight();
        float cx = (float) (pos.x - cam.x), cy = (float) (pos.y - cam.y) + h * 0.55f, cz = (float) (pos.z - cam.z);

        long now = System.currentTimeMillis();
        float remain = (float) (th.hold.value * 1000 - (now - CombatState.lastActivityMs()));
        float op = (float) (th.opacity.value / 100.0) * Math.max(0f, Math.min(1f, remain / 500f));
        float camDist = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        op *= Math.max(0f, Math.min(1f, (camDist - 0.8f) / 1.5f));
        if (op <= 0.01f) return;

        float time = (now % 100000L) / 1000f * (float) th.speed.value;
        float[] c1 = rgb(th.color.rgb), c2 = rgb(th.color2.rgb);
        float size = (float) th.size.value;
        float[][] bb = billboard(cx, cy, cz);
        float s = h * 0.3f * size * (1f + 0.04f * (float) Math.sin(time * 3f));

        switch (th.style.index) {
            case 1 -> { // ромб с уголками, медленно вращается
                float rot = (float) Math.PI / 4 + time * 0.25f;
                diamond(mat, bb, cx, cy, cz, s * 1.15f, s * 1.15f, rot, c1, op * 0.5f, 0.012f);
                brackets(mat, bb, cx, cy, cz, s * 0.82f, s * 0.5f, rot, c1, op);
            }
            case 2 -> { // два светящихся полумесяца по бокам
                for (int side = -1; side <= 1; side += 2) {
                    float flap = 1f + 0.08f * (float) Math.sin(time * 1.6f + (side > 0 ? 0f : 1f));
                    float[] p = new float[3], q = new float[3];
                    int n = 16;
                    for (int i = 0; i < n; i++) {
                        float f0 = -1.25f + 2.5f * i / n, f1 = -1.25f + 2.5f * (i + 1) / n;
                        float x0 = side * (s * 0.55f + s * 0.55f * (float) Math.cos(f0)) * flap, y0 = s * 1.15f * (float) Math.sin(f0);
                        float x1 = side * (s * 0.55f + s * 0.55f * (float) Math.cos(f1)) * flap, y1 = s * 1.15f * (float) Math.sin(f1);
                        bpt(bb, cx, cy, cz, x0, y0, p);
                        bpt(bb, cx, cy, cz, x1, y1, q);
                        float prof = (float) Math.cos((f0 + f1) * 0.5f * 0.8f);
                        glowLine(mat, p[0], p[1], p[2], q[0], q[1], q[2], 0.05f * Math.max(0.15f, prof), c1, op);
                    }
                }
            }
            case 3 -> { // парящие алмазы
                float[] col;
                for (int i = 0; i < 14; i++) {
                    float ang = time * 0.7f + i * 0.45f;
                    float rad = s * (1.1f + 0.9f * pseudo(i + 1));
                    float y = cy - h * 0.55f + h * ((time * 0.06f + i * 0.071f) % 1f);
                    float x = cx + (float) Math.cos(ang) * rad;
                    float z = cz + (float) Math.sin(ang) * rad;
                    col = i % 3 == 0 ? new float[]{1f, 1f, 1f} : (i % 2 == 0 ? c1 : c2);
                    float sz = 0.05f + 0.05f * pseudo(i);
                    float[][] b2 = billboard(x, y, z);
                    diamond(mat, b2, x, y, z, sz * 1.9f, sz * 2.6f, time * 2f + i, col, op * 0.22f, 0f);
                    diamond(mat, b2, x, y, z, sz, sz * 1.4f, time * 2f + i, new float[]{col[0] * 0.4f + 0.6f,
                            col[1] * 0.4f + 0.6f, col[2] * 0.4f + 0.6f}, op, 0f);
                }
            }
            default -> { // рамка: четыре угла вокруг торса
                brackets(mat, bb, cx, cy, cz, s, s * 0.5f, 0f, c1, op);
            }
        }
    }

    /** Зоны предметов FunTime: показываем, куда встанет трапка и пласт и какую область накроют пыль и дезориентация. */
    private static void drawFunTime(WorldRenderContext context, FunTimeHelperModule ft, Minecraft mc) {
        if (mc.player == null || mc.level == null || !ft.zones.value) return;
        int kind = ft.kindOf(mc.player.getMainHandItem());
        if (kind == 0) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float fa = (float) (ft.fillAlpha.value / 100.0);
        float pulse = 0.8f + 0.2f * (float) Math.sin(System.currentTimeMillis() / 250.0);

        if (kind >= 3) {
            // Пыль и дезориентация действуют вокруг тебя: кольцо на земле и прозрачная «стена»
            Vec3 p = mc.player.getPosition(partial);
            float ox = (float) (p.x - cam.x), oy = (float) (p.y - cam.y) + 0.03f, oz = (float) (p.z - cam.z);
            float rad = (float) (kind == 3 ? ft.dustRadius.value : ft.disRadius.value);
            float[] c = rgb(kind == 3 ? ft.dustColor.rgb : ft.disColor.rgb);
            disk(mat, ox, oy, oz, rad, 64, c[0], c[1], c[2], fa * 0.6f * pulse);
            ring(mat, ox, oy, oz, rad, 0.18f, 0.03f, 72, 0, false, c[0], c[1], c[2], 0.25f);
            ring(mat, ox, oy, oz, rad, 0.06f, 0.03f, 72, 0, false, c[0], c[1], c[2], 0.95f);
            int seg = 48;
            for (int i = 0; i < seg; i++) {
                float a0 = (float) (i * Math.PI * 2 / seg), a1 = (float) ((i + 1) * Math.PI * 2 / seg);
                quad(mat, ox + (float) Math.cos(a0) * rad, oy, oz + (float) Math.sin(a0) * rad,
                        ox + (float) Math.cos(a1) * rad, oy, oz + (float) Math.sin(a1) * rad,
                        ox + (float) Math.cos(a1) * rad, oy + 2.5f, oz + (float) Math.sin(a1) * rad,
                        ox + (float) Math.cos(a0) * rad, oy + 2.5f, oz + (float) Math.sin(a0) * rad,
                        c[0], c[1], c[2], fa * 0.5f);
            }
            return;
        }

        // Трапка и пласт ставятся туда, куда смотришь: нужна точка на блоке
        if (!(mc.hitResult instanceof BlockHitResult bhr) || bhr.getType() != HitResult.Type.BLOCK) return;
        BlockPos place = bhr.getBlockPos().relative(bhr.getDirection());
        float x1, x2, y1, y2, z1, z2;
        float[] c;
        if (kind == 1) { // трапка: куб вокруг точки
            int size = (int) ft.trapSize.value;
            int half = (size - 1) / 2;
            x1 = place.getX() - half; x2 = x1 + size;
            z1 = place.getZ() - half; z2 = z1 + size;
            y1 = place.getY(); y2 = y1 + size;
            c = rgb(ft.trapColor.rgb);
        } else { // пласт: стена шириной W и высотой H поперёк взгляда
            int w = (int) ft.plastWidth.value, hh = (int) ft.plastHeight.value;
            boolean alongZ = mc.player.getDirection().getAxis() == net.minecraft.core.Direction.Axis.X;
            if (alongZ) {
                x1 = place.getX(); x2 = x1 + 1;
                z1 = place.getZ() - w / 2; z2 = z1 + w;
            } else {
                z1 = place.getZ(); z2 = z1 + 1;
                x1 = place.getX() - w / 2; x2 = x1 + w;
            }
            y1 = place.getY(); y2 = y1 + hh;
            c = rgb(ft.plastColor.rgb);
        }
        float g = 0.004f;
        float rx1 = (float) (x1 - cam.x) - g, rx2 = (float) (x2 - cam.x) + g;
        float ry1 = (float) (y1 - cam.y) - g, ry2 = (float) (y2 - cam.y) + g;
        float rz1 = (float) (z1 - cam.z) - g, rz2 = (float) (z2 - cam.z) + g;
        solidBox(mat, rx1, ry1, rz1, rx2, ry2, rz2, c[0], c[1], c[2], fa * pulse);
        edges(mat, rx1, ry1, rz1, rx2, ry2, rz2, 0.018f, c[0], c[1], c[2], 0.95f);
    }

    // ================== Орбитальные эффекты и эффект смерти ==================

    /** Поворачивает точку: сначала вокруг оси X на tx, затем вокруг оси Z на tz. Результат в out. */
    private static void rot(float tx, float tz, float x, float y, float z, float[] out) {
        float cx = (float) Math.cos(tx), sx = (float) Math.sin(tx);
        float cz = (float) Math.cos(tz), sz = (float) Math.sin(tz);
        float y1 = y * cx - z * sx, z1 = y * sx + z * cx;
        out[0] = x * cz - y1 * sz;
        out[1] = x * sz + y1 * cz;
        out[2] = z1;
    }

    /** Наклонное кольцо произвольной ориентации: тонкая трубка из двух лент. */
    private static void tiltRing(Matrix4fc m, float cx, float cy, float cz, float radius, float tx, float tz,
                                 float spin, int segs, float w, float r, float g, float b, float a) {
        tiltRingY(m, cx, cy, cz, radius, tx, tz, 0f, spin, segs, w, r, g, b, a);
    }

    /** Поворот вектора вокруг вертикальной оси на yaw. */
    private static void yawRot(float yaw, float[] v) {
        float c = (float) Math.cos(yaw), sn = (float) Math.sin(yaw);
        float x = v[0] * c + v[2] * sn;
        float z = -v[0] * sn + v[2] * c;
        v[0] = x;
        v[2] = z;
    }

    /** То же кольцо, но после наклона ещё и вращается вокруг вертикальной оси (yaw). */
    private static void tiltRingY(Matrix4fc m, float cx, float cy, float cz, float radius, float tx, float tz,
                                  float yaw, float spin, int segs, float w, float r, float g, float b, float a) {
        float[] p0 = new float[3], p1 = new float[3], n = new float[3];
        rot(tx, tz, 0f, 1f, 0f, n); // нормаль к плоскости кольца
        yawRot(yaw, n);
        float step = (float) (Math.PI * 2 / segs);
        for (int i = 0; i < segs; i++) {
            float a0 = spin + i * step, a1 = a0 + step;
            rot(tx, tz, (float) Math.cos(a0) * radius, 0f, (float) Math.sin(a0) * radius, p0);
            rot(tx, tz, (float) Math.cos(a1) * radius, 0f, (float) Math.sin(a1) * radius, p1);
            yawRot(yaw, p0);
            yawRot(yaw, p1);
            float fade = 0.3f + 0.7f * (i / (float) segs); // «хвост»: яркость растёт по кругу
            float aa = a * fade;
            float rx0 = p0[0] / radius * w, ry0 = p0[1] / radius * w, rz0 = p0[2] / radius * w;
            float rx1 = p1[0] / radius * w, ry1 = p1[1] / radius * w, rz1 = p1[2] / radius * w;
            // лента вдоль нормали
            quad(m, cx + p0[0] - n[0] * w, cy + p0[1] - n[1] * w, cz + p0[2] - n[2] * w,
                    cx + p1[0] - n[0] * w, cy + p1[1] - n[1] * w, cz + p1[2] - n[2] * w,
                    cx + p1[0] + n[0] * w, cy + p1[1] + n[1] * w, cz + p1[2] + n[2] * w,
                    cx + p0[0] + n[0] * w, cy + p0[1] + n[1] * w, cz + p0[2] + n[2] * w, r, g, b, aa);
            // лента вдоль радиуса (видна, когда смотришь вдоль оси кольца)
            quad(m, cx + p0[0] - rx0, cy + p0[1] - ry0, cz + p0[2] - rz0,
                    cx + p1[0] - rx1, cy + p1[1] - ry1, cz + p1[2] - rz1,
                    cx + p1[0] + rx1, cy + p1[1] + ry1, cz + p1[2] + rz1,
                    cx + p0[0] + rx0, cy + p0[1] + ry0, cz + p0[2] + rz0, r, g, b, aa);
        }
    }

    /** Лезвие-дуга: плоская дуга шириной (rOut - rIn), конец дуги ярче, начало прозрачное. */
    private static void arcBlade(Matrix4fc m, float cx, float cy, float cz, float rIn, float rOut, float tx, float tz,
                                 float start, float length, int segs, float r, float g, float b, float a) {
        float[] in0 = new float[3], out0 = new float[3], in1 = new float[3], out1 = new float[3];
        float step = length / segs;
        for (int i = 0; i < segs; i++) {
            float a0 = start + i * step, a1 = a0 + step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            rot(tx, tz, c0 * rIn, 0f, s0 * rIn, in0);
            rot(tx, tz, c0 * rOut, 0f, s0 * rOut, out0);
            rot(tx, tz, c1 * rIn, 0f, s1 * rIn, in1);
            rot(tx, tz, c1 * rOut, 0f, s1 * rOut, out1);
            float f = (i + 1f) / segs;
            float aa = a * f * f;
            quad(m, cx + in0[0], cy + in0[1], cz + in0[2], cx + out0[0], cy + out0[1], cz + out0[2],
                    cx + out1[0], cy + out1[1], cz + out1[2], cx + in1[0], cy + in1[1], cz + in1[2], r, g, b, aa);
        }
    }

    /** Звёздочка из трёх коротких осей: видна с любого угла. */
    private static void star(Matrix4fc m, float x, float y, float z, float s, float r, float g, float b, float a) {
        float w = s * 0.18f;
        ribbon(m, x - s, y, z, x + s, y, z, w, r, g, b, a);
        ribbon(m, x, y - s, z, x, y + s, z, w, r, g, b, a);
        ribbon(m, x, y, z - s, x, y, z + s, w, r, g, b, a);
    }

    private static void drawOrbit(WorldRenderContext context, OrbitFxModule ob, Minecraft mc) {
        LivingEntity t = CombatState.get(ob.hold.value);
        if (t == null || mc.level == null) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 pos = t.getPosition(partial);
        float cx = (float) (pos.x - cam.x);
        float cy = (float) (pos.y - cam.y) + t.getBbHeight() / 2f;
        float cz = (float) (pos.z - cam.z);

        long now = System.currentTimeMillis();
        float remain = (float) (ob.hold.value * 1000 - (now - CombatState.lastActivityMs()));
        float fade = Math.max(0f, Math.min(1f, remain / 500f));
        float op = (float) (ob.opacity.value / 100.0) * fade;
        if (op <= 0.01f) return;

        float time = (now % 100000L) / 1000f * (float) ob.speed.value;
        float base = Math.max(0.6f, t.getBbWidth() * 1.2f) * (float) ob.radius.value;
        float[] c = rgb(ob.color.rgb);

        if (ob.gyro.value) {
            tiltRing(mat, cx, cy, cz, base, time * 0.9f, 0.5f, time * 1.4f, 40, 0.035f, c[0], c[1], c[2], 0.95f * op);
            tiltRing(mat, cx, cy, cz, base * 0.85f, 1.2f, time * 0.7f + 1f, -time * 1.1f, 40, 0.03f, c[0], c[1], c[2], 0.85f * op);
            tiltRing(mat, cx, cy, cz, base * 1.15f, time * 0.5f + 2f, 1.9f, time * 0.9f, 44, 0.03f, 1f, 1f, 1f, 0.6f * op);
        }
        // Если камера слишком близко к цели, плавно гасим большие эффекты, чтобы не закрывали экран
        float camDist = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        op *= Math.max(0f, Math.min(1f, (camDist - 1.2f) / 2f));
        if (op <= 0.01f) return;
        boolean oldStyle = ModuleManager.oldStyle();
        if (!oldStyle && ob.wings.value) {
            drawWings(mat, cx, cy, cz, (float) Math.toRadians(mc.player.getViewYRot(partial)), time, c, op);
        }
        if (!oldStyle && ob.bodyRing.value) {
            // белое светящееся кольцо вокруг торса, вращается вокруг вертикальной оси
            tiltRingY(mat, cx, cy + 0.1f, cz, 0.65f * (float) ob.radius.value, 1.5708f, 0f, time * 0.9f, 0f, 44,
                    0.03f, 0.85f, 1f, 1f, 0.95f * op);
            tiltRingY(mat, cx, cy + 0.1f, cz, 0.72f * (float) ob.radius.value, 1.5708f, 0f, time * 0.9f + 1.0f, 0f, 44,
                    0.05f, c[0], c[1], c[2], 0.45f * op);
        }
        if (ob.blades.value) {
            arcBlade(mat, cx, cy, cz, base * 0.95f, base * 1.3f, 0.4f, time * 0.3f, time * 1.8f, 1.9f, 20, c[0], c[1], c[2], 0.55f * op);
            arcBlade(mat, cx, cy, cz, base * 0.9f, base * 1.2f, -0.5f + time * 0.2f, 0.8f, -time * 1.5f + 3f, 1.7f, 20, c[0], c[1], c[2], 0.45f * op);
        }
        if (ob.stars.value) {
            float h = t.getBbHeight();
            for (int i = 0; i < 10; i++) {
                float ang = time * 0.8f + i * 0.63f;
                float rr = base * (0.7f + 0.5f * (float) Math.sin(i * 1.7 + time * 0.5));
                float sx = cx + (float) Math.cos(ang) * rr;
                float sz = cz + (float) Math.sin(ang) * rr;
                float sy = cy + (float) Math.sin(time * 1.1f + i) * h * 0.5f;
                boolean warm = i % 2 == 0;
                star(mat, sx, sy, sz, 0.07f, warm ? 1f : c[0], warm ? 0.65f : c[1], warm ? 0.2f : c[2], 0.95f * op);
            }
        }
    }

    /** Взрыв при смерти: раздувающаяся оболочка из колец, вспышка и волна по земле. */
    private static void drawDeath(WorldRenderContext context, DeathEffectsModule dm) {
        float t = (float) ((System.currentTimeMillis() - dm.startMs) / 1400.0);
        if (t < 0f || t > 1f) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float cx = (float) (dm.cx - cam.x), cy = (float) (dm.cy - cam.y), cz = (float) (dm.cz - cam.z);
        float[] c = rgb(dm.color.rgb);
        float op = (float) (dm.opacity.value / 100.0);
        float pw = (float) dm.power.value;
        float eased = 1f - (1f - t) * (1f - t);
        float a = (1f - t) * op;

        // Оболочка: сфера из колец
        float radius = 0.4f + eased * 2.2f * pw;
        int lat = 9;
        for (int i = 1; i < lat; i++) {
            double phi = -Math.PI / 2 + Math.PI * i / lat;
            float yy = cy + radius * (float) Math.sin(phi);
            float rr = radius * (float) Math.cos(phi);
            ring(mat, cx, yy, cz, Math.max(0.05f, rr), 0.05f, 0.04f, 36, 0, false, c[0], c[1], c[2], a * 0.8f);
        }
        // Яркая вспышка в центре в первые мгновения
        if (t < 0.25f) {
            float fl = (1f - t / 0.25f) * op;
            ring(mat, cx, cy, cz, 0.3f + eased * 1.2f, 0.25f, 0.25f, 24, 0, false, 1f, 0.9f, 0.6f, fl * 0.7f);
        }
        // Волна по земле
        float groundY = cy - (float) 0.9;
        disk(mat, cx, groundY, cz, radius * 1.3f, 40, c[0], c[1], c[2], a * 0.15f);
        ring(mat, cx, groundY, cz, radius * 1.3f, 0.12f, 0.05f, 48, 0, false, 1f, 0.8f, 0.4f, a);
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

    /** Кольца от места прыжка. Новая версия: «пружина» из трёх колец с мягким свечением; старая: одно кольцо. */
    private static void drawJumpCircles(WorldRenderContext context, JumpCirclesModule jc) {
        if (jc.circles.isEmpty()) return;
        Vec3 cam = context.worldState().cameraRenderState.pos;
        Matrix4fc mat = context.matrices().last().pose();
        float[] c = rgb(jc.color.rgb);
        long now = System.currentTimeMillis();
        double dur = jc.duration.value * 1000;
        float op = (float) (jc.opacity.value / 100.0);
        boolean old = ModuleManager.oldStyle();
        for (double[] circle : jc.circles) {
            float t = (float) ((now - circle[3]) / dur);
            if (t < 0f || t > 1f) continue;
            float ox = (float) (circle[0] - cam.x);
            float oy = (float) (circle[1] - cam.y) + 0.03f;
            float oz = (float) (circle[2] - cam.z);

            if (old) {
                // Старый вид: одно кольцо и внутреннее белое
                float radius = (float) jc.size.value * (0.2f + 0.8f * t);
                float a = (1f - t) * 0.9f * op;
                disk(mat, ox, oy, oz, radius, 36, c[0], c[1], c[2], a * 0.18f);
                ring(mat, ox, oy, oz, radius, 0.07f, 0.03f, 48, 0, false, c[0], c[1], c[2], a);
                ring(mat, ox, oy, oz, radius * 0.7f, 0.04f, 0.02f, 40, 0, false, 1f, 1f, 1f, a * 0.7f);
                continue;
            }

            // Новый вид: три кольца-пружина, каждое стартует чуть позже, расходится и поднимается
            for (int k = 0; k < 3; k++) {
                float tk = t - k * 0.09f;
                if (tk < 0f || tk > 1f) continue;
                float radius = (float) jc.size.value * (0.22f + 0.78f * tk);
                float y = oy + tk * 0.45f + k * 0.10f;
                float a = (1f - tk) * 0.9f * op;
                if (k == 0) disk(mat, ox, oy, oz, radius, 36, c[0], c[1], c[2], a * 0.10f);
                ring(mat, ox, y, oz, radius, 0.30f, 0.03f, 48, 0, false, c[0], c[1], c[2], a * 0.12f);
                ring(mat, ox, y, oz, radius, 0.17f, 0.03f, 48, 0, false, c[0], c[1], c[2], a * 0.25f);
                ring(mat, ox, y, oz, radius, 0.07f, 0.03f, 48, 0, false, c[0], c[1], c[2], a);
                ring(mat, ox, y, oz, radius * 0.62f, 0.04f, 0.02f, 40, 0, false, 1f, 1f, 1f, a * 0.6f);
            }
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
        if (hb.style.index == 0) {
            // Овал как на видео: светящееся кольцо-овал, повёрнутое к камере, чуть раздувается и гаснет
            float[] col = rgb(hb.color.rgb);
            float fade = (float) Math.pow(1f - t, 1.4) * (float) (hb.opacity.value / 100.0);
            for (int k = 0; k < 2; k++) {
                float tk = t - k * 0.12f;
                if (tk < 0f) continue;
                float sc = (0.9f - k * 0.14f) + 0.28f * (1f - (1f - tk) * (1f - tk));
                float rx = (float) (hb.halfW * 0.5 + 0.35) * sc * 1.15f;
                float ry = (float) hb.halfH * 1.05f * sc;
                glowOval(mat, cx, cy, cz, rx, ry, col, fade * (k == 0 ? 1f : 0.55f));
            }
            return;
        }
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
