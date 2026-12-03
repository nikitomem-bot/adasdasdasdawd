package com.you.visuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

/**
 * Приветствие, чтобы сразу видеть, что мод загрузился:
 * 1) надпись «Привет, ник» в главном меню;
 * 2) сообщение в чате при входе в мир.
 */
public final class Greeting {

    private static Level lastLevel;

    private Greeting() { }

    private static String nick() {
        return Minecraft.getInstance().getUser().getName();
    }

    public static void init() {
        // 1. Надпись в главном меню (поверх экрана)
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) {
                ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                    String text = "Привет, " + nick() + "! Wastes Visuals загружен";
                    int w = client.font.width(text);
                    graphics.drawString(client.font, text, (s.width - w) / 2, 8, 0xFF55C24A);
                });
            }
        });

        // 2. Сообщение в чате один раз при входе в каждый мир
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) {
                lastLevel = null;
                return;
            }
            if (client.level != lastLevel) {
                lastLevel = client.level;
                client.player.displayClientMessage(Component.literal(
                        "[Wastes] Привет, " + nick() + "! Мод загружен. Меню: правый Shift"), false);
            }
        });
    }
}
