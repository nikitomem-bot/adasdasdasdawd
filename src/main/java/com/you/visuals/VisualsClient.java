package com.you.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import com.you.visuals.config.ConfigManager;
import com.you.visuals.gui.ClickGui;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.impl.FunTimeHelperModule;
import com.you.visuals.render.WorldFx;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Главный класс мода (точка входа на клиенте).
 * Здесь: создаём модули, регистрируем клавишу меню (правый Shift) и HUD-слой.
 */
public class VisualsClient implements ClientModInitializer {

    public static final String MOD_ID = "visualsmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Клавиша открытия меню. Меняется в настройках управления игры. */
    public static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        // 1. Создаём все модули (HUD, Target HUD, Viewmodel)
        ModuleManager.init();
        Greeting.init();
        FunTimeHelperModule.init();
        ConfigManager.ensurePresets();   // готовые конфиги blue, red, green
        ConfigManager.load("default");   // подхватываем сохранённые настройки
        WorldFx.init();

        // 2. Клавиша меню: правый Shift по умолчанию
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.visualsmod.open_menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                category));

        // 3. Каждый тик проверяем нажатие клавиши и открываем меню
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ModuleManager.tick(client);
            while (openMenuKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new ClickGui());
                }
            }
        });

        // 4. HUD-слой: после хотбара рисуем включённые модули
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, tickCounter) -> ModuleManager.renderHud(graphics));

        // Прячем обычный прицел, если включён свой и выбрана галочка «Скрыть обычный прицел»
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, tickCounter) -> {
            var c = ModuleManager.crosshair();
            if (c != null && c.isEnabled() && c.hideVanilla.value) return;
            original.render(graphics, tickCounter);
        });

        LOGGER.info("Wastes Visuals загружен");
    }
}
