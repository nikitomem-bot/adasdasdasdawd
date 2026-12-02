package com.you.visuals.mixin;

import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.SkyModule;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Подменяет цвет купола неба. В 1.21.11 метод renderSkyDisc принимает один int (ARGB).
 * require = 0: если метод в игре окажется другим, игра не упадёт, небо просто останется обычным.
 */
@Mixin(SkyRenderer.class)
public class SkyRendererMixin {

    @ModifyVariable(method = "renderSkyDisc", at = @At("HEAD"), argsOnly = true, require = 0)
    private int visuals$skyColor(int original) {
        SkyModule sky = ModuleManager.sky();
        return (sky != null && sky.isEnabled()) ? sky.skyArgb() : original;
    }
}
