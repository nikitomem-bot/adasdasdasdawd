package com.you.visuals.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 3D entity boxes. RenderType.lines uses the normal depth-tested world pipeline. */
public final class BoxVisualsModule extends Module {
    public final Setting.Bool players = add(new Setting.Bool("Игроки", true));
    public final Setting.Bool mobs = add(new Setting.Bool("Мобы", false));
    public final Setting.Num range = add(new Setting.Num("Дистанция", 48, 8, 128, 1));
    public final Setting.Color color = add(new Setting.Color("Цвет боксов", 0xE0383E));
    public final Setting.Num opacity = add(new Setting.Num("Прозрачность", 1.0, 0.1, 1.0, 0.05));

    public BoxVisualsModule() {
        super("3D боксы", false);
    }

    public void renderWorld(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (!isEnabled() || mc.level == null || mc.player == null || context.consumers() == null) return;

        Vec3 camera = context.camera().position();
        double maxDistanceSq = range.value * range.value;
        int rgb = color.rgb;
        float red = ((rgb >> 16) & 255) / 255.0f;
        float green = ((rgb >> 8) & 255) / 255.0f;
        float blue = (rgb & 255) / 255.0f;
        float alpha = (float) opacity.value;

        PoseStack matrices = context.matrices();
        VertexConsumer lines = context.consumers().getBuffer(RenderType.lines());
        matrices.pushPose();
        try {
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity living) || entity == mc.player || !living.isAlive()) continue;
                if (entity instanceof Player && !players.value) continue;
                if (!(entity instanceof Player) && !mobs.value) continue;
                if (mc.player.distanceToSqr(entity) > maxDistanceSq) continue;

                // Move the world-space AABB into camera-relative coordinates.
                AABB box = entity.getBoundingBox().move(-camera.x, -camera.y, -camera.z);
                LevelRenderer.renderLineBox(matrices, lines, box, red, green, blue, alpha);
            }
        } finally {
            matrices.popPose();
        }
    }
}
