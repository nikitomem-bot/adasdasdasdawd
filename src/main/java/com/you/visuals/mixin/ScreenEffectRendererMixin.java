package com.you.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.FireModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Сдвигает и масштабирует огонь на экране. Берём аргумент PoseStack метода renderFire
 * и меняем его на месте. require = 0: если метод в игре называется иначе, ничего не ломается.
 * Обработчик static, чтобы подходить и к статическому, и к обычному методу.
 */
@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectRendererMixin {

    @ModifyVariable(method = "renderFire", at = @At("HEAD"), argsOnly = true, require = 0)
    private static PoseStack visuals$fire(PoseStack poseStack) {
        FireModule fire = ModuleManager.fire();
        if (fire != null && fire.isEnabled()) {
            fire.apply(poseStack);
        }
        return poseStack;
    }
}
