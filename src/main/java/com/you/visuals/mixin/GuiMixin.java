package com.you.visuals.mixin;

import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.CrosshairModule;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Прячет обычный прицел, когда включён «Свой прицел» с галочкой скрытия.
 * require = 0: если метод в игре называется иначе, ничего не ломается.
 */
@Mixin(Gui.class)
public class GuiMixin {

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
    private void visuals$hideVanillaCrosshair(CallbackInfo ci) {
        CrosshairModule c = ModuleManager.crosshair();
        if (c != null && c.isEnabled() && c.hideVanilla.value) {
            ci.cancel();
        }
    }
}
