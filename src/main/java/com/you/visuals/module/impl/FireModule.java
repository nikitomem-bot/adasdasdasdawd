package com.you.visuals.module.impl;

import com.mojang.blaze3d.vertex.PoseStack;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;

/** Положение и размер огня на экране, когда ты горишь. Применяет ScreenEffectRendererMixin. */
public class FireModule extends Module {

    public final Setting.Num offX = add(new Setting.Num("Сдвиг X", 0, -0.6, 0.6, 0.05));
    public final Setting.Num offY = add(new Setting.Num("Сдвиг Y (вниз -)", -0.2, -0.8, 0.6, 0.05));
    public final Setting.Num scale = add(new Setting.Num("Размер", 1, 0.3, 1.6, 0.05));

    public FireModule() {
        super("Огонь", false, "Руки");
    }

    public void apply(PoseStack poseStack) {
        poseStack.translate(offX.f(), offY.f(), 0f);
        float s = scale.f();
        poseStack.scale(s, s, s);
    }
}
