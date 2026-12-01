package com.you.visuals.module;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

/** Базовый класс визуального модуля: имя, включён/выключен, список настроек. */
public abstract class Module {

    private final String name;
    private boolean enabled;
    private final List<Setting> settings = new ArrayList<>();

    protected Module(String name, boolean enabledByDefault) {
        this.name = name;
        this.enabled = enabledByDefault;
    }

    /** Добавляет настройку и возвращает её же, чтобы сохранить в поле. */
    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public String getName() { return name; }
    public boolean isEnabled() { return enabled; }
    public void toggle() { if (canToggle()) enabled = !enabled; }

    /** Можно ли включать/выключать модуль (у настроек меню нельзя). */
    public boolean canToggle() { return true; }
    public List<Setting> getSettings() { return settings; }

    /** Вызывается каждый клиентский тик, пока модуль включён. */
    public void onTick(Minecraft mc) { }

    /** Рисование на HUD. Переопределяется в модулях, которым это нужно. */
    public void renderHud(GuiGraphics g) { }

    /** World-space rendering hook. */
    public void renderWorld(WorldRenderContext context) { }
}
