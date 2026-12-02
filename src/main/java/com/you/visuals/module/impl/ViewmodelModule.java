package com.you.visuals.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Положение рук и предмета (меча) от первого лица + плавность взмаха.
 * Применяется миксином ItemInHandRendererMixin.
 */
public class ViewmodelModule extends Module {

    public final Setting.Num posX = add(new Setting.Num("Сдвиг X", 0, -1, 1, 0.05));
    public final Setting.Num posY = add(new Setting.Num("Сдвиг Y", 0, -1, 1, 0.05));
    public final Setting.Num posZ = add(new Setting.Num("Сдвиг Z", 0, -1, 1, 0.05));
    public final Setting.Num scale = add(new Setting.Num("Размер", 1, 0.3, 1.5, 0.05));
    public final Setting.Num rotX = add(new Setting.Num("Поворот X", 0, -90, 90, 1));
    public final Setting.Num rotY = add(new Setting.Num("Поворот Y", 0, -90, 90, 1));
    public final Setting.Num rotZ = add(new Setting.Num("Поворот Z", 0, -90, 90, 1));
    public final Setting.Bool mirror = add(new Setting.Bool("Зеркалить для левой руки", true));
    public final Setting.Num swingSmooth = add(new Setting.Num("Плавность взмаха", 0, 0, 1, 0.05));

    public ViewmodelModule() {
        super("Руки и меч", false, "Руки");
        add(new Setting.Button("Пресет: низко, наклон", () -> preset(0.12, -0.20, -0.15, 0.9, 10, -15, 20)));
        add(new Setting.Button("Пресет: как в 1.8", () -> preset(0.05, -0.10, 0, 0.85, 0, 0, 0)));
        add(new Setting.Button("Сбросить", () -> preset(0, 0, 0, 1, 0, 0, 0)));
    }

    private void preset(double x, double y, double z, double sc, double rx, double ry, double rz) {
        posX.set(x); posY.set(y); posZ.set(z); scale.set(sc);
        rotX.set(rx); rotY.set(ry); rotZ.set(rz);
    }

    /**
     * Меняет матрицу рендера руки.
     * side = 1 для правой руки, -1 для левой (если включено зеркало).
     */
    public void apply(PoseStack poseStack, float side) {
        float s = mirror.value ? side : 1f;
        poseStack.translate(posX.f() * s, posY.f(), posZ.f());
        poseStack.mulPose(Axis.XP.rotationDegrees(rotX.f()));
        poseStack.mulPose(Axis.YP.rotationDegrees(rotY.f() * s));
        poseStack.mulPose(Axis.ZP.rotationDegrees(rotZ.f() * s));
        float sc = scale.f();
        poseStack.scale(sc, sc, sc);
    }

    /** Смягчает ход взмаха: смесь линейного прогресса и «сглаженного» (smoothstep). */
    public float smoothSwing(float p) {
        float k = swingSmooth.f();
        if (k <= 0f) return p;
        float eased = p * p * (3f - 2f * p);
        return p + (eased - p) * k;
    }
}
