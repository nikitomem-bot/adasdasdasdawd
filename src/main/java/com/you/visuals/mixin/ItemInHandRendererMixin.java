package com.you.visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.ViewmodelModule;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Миксин в отрисовку предмета в руке от первого лица.
 * 1) Добавляем свой сдвиг/поворот/масштаб (модуль «Руки и меч»).
 * 2) Смягчаем ход взмаха.
 */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {

    @Inject(method = "applyItemArmTransform", at = @At("TAIL"))
    private void visuals$viewmodel(PoseStack poseStack, HumanoidArm arm, float equipProgress, CallbackInfo ci) {
        ViewmodelModule vm = ModuleManager.viewmodel();
        if (vm != null && vm.isEnabled()) {
            vm.apply(poseStack, arm == HumanoidArm.RIGHT ? 1f : -1f);
        }
    }

    // require = 0: если такого метода нет, игра не упадёт, просто взмах останется обычным
    @ModifyVariable(method = "applyItemArmAttackTransform", at = @At("HEAD"), argsOnly = true, require = 0)
    private float visuals$swing(float swingProgress) {
        ViewmodelModule vm = ModuleManager.viewmodel();
        return (vm != null && vm.isEnabled()) ? vm.smoothSwing(swingProgress) : swingProgress;
    }
}
