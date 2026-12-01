package com.you.visuals.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/**
 * Положение рук и предмета (меча) от первого лица.
 * Сдвиг, масштаб и поворот. Применяется миксином ItemInHandRendererMixin.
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

    public ViewmodelModule() {
        super("Руки и меч", false);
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
}
