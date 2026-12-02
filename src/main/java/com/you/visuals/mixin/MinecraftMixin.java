package com.you.visuals.mixin;

import com.you.visuals.gui.VisualsTitleScreen;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.MainMenuModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Подменяет обычное главное меню на своё. Срабатывает только для настоящего TitleScreen
 * (проверка по классу), поэтому наш экран не подменяется повторно.
 */
@Mixin(Minecraft.class)
public class MinecraftMixin {

    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen visuals$titleScreen(Screen screen) {
        MainMenuModule cfg = ModuleManager.mainMenu();
        if (cfg != null && cfg.enabledScreen.value
                && screen != null && screen.getClass() == TitleScreen.class) {
            return new VisualsTitleScreen();
        }
        return screen;
    }
}
