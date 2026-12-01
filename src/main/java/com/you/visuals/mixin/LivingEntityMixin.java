package com.you.visuals.mixin;

import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.ViewmodelModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Прогресс взмаха игрока (0..1) берётся из getAttackAnim.
 * Пропускаем его через сглаживание, и взмах становится плавнее (настройка «Плавность взмаха»).
 */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {

    @Inject(method = "getAttackAnim", at = @At("RETURN"), cancellable = true)
    private void visuals$smoothSwing(float partialTick, CallbackInfoReturnable<Float> cir) {
        ViewmodelModule vm = ModuleManager.viewmodel();
        if (vm != null && vm.isEnabled() && (Object) this == Minecraft.getInstance().player) {
            cir.setReturnValue(vm.smoothSwing(cir.getReturnValue()));
        }
    }
}
