package com.you.visuals.module;

import com.you.visuals.module.impl.CombatAuraModule;
import com.you.visuals.module.impl.BoxVisualsModule;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import com.you.visuals.module.impl.HealthHudModule;
import com.you.visuals.module.impl.HitEffectsModule;
import com.you.visuals.module.impl.InterfaceModule;
import com.you.visuals.module.impl.TargetHudModule;
import com.you.visuals.module.impl.TargetRingModule;
import com.you.visuals.module.impl.ViewmodelModule;
import com.you.visuals.render.CustomFx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Хранит все модули, рисует их HUD и отдаёт доступ к ним меню и миксинам. */
public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();
    private static ViewmodelModule viewmodel;
    private static InterfaceModule ui;
    private static BoxVisualsModule boxes;

    private ModuleManager() { }

    public static void init() {
        viewmodel = new ViewmodelModule();
        ui = new InterfaceModule();
        MODULES.add(viewmodel);
        MODULES.add(new HealthHudModule());
        MODULES.add(new TargetHudModule());
        MODULES.add(new CombatAuraModule());
        MODULES.add(new HitEffectsModule());
        MODULES.add(new TargetRingModule());
        boxes = new BoxVisualsModule();
        MODULES.add(boxes);
        MODULES.add(ui);
    }

    public static List<Module> all() { return MODULES; }

    public static ViewmodelModule viewmodel() { return viewmodel; }

    /** Настройки внешнего вида меню. */
    public static InterfaceModule ui() { return ui; }

    public static BoxVisualsModule boxes() { return boxes; }

    /** Каждый клиентский тик: обновляем цель и даём модулям поработать. */
    public static void tick(Minecraft mc) {
        TargetTracker.tick(mc);
        CustomFx.tick();
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                m.onTick(mc);
            }
        }
    }

    /** Вызывается каждый кадр HUD: рисуем все включённые модули. */
    public static void renderWorld(WorldRenderContext context) {
        CustomFx.render(context);
        for (Module m : MODULES) {
            if (m.isEnabled()) m.renderWorld(context);
        }
    }

    public static void renderHud(GuiGraphics g) {
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                m.renderHud(g);
            }
        }
    }
}
