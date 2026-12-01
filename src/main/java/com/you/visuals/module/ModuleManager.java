package com.you.visuals.module;

import com.you.visuals.module.impl.CombatAuraModule;
import com.you.visuals.module.impl.HealthHudModule;
import com.you.visuals.module.impl.HitEffectsModule;
import com.you.visuals.module.impl.InterfaceModule;
import com.you.visuals.module.impl.TargetHudModule;
import com.you.visuals.module.impl.TargetRingModule;
import com.you.visuals.module.impl.ViewmodelModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Хранит все модули, рисует их HUD и отдаёт доступ к ним меню и миксинам. */
public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();
    private static ViewmodelModule viewmodel;
    private static InterfaceModule ui;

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
        MODULES.add(ui);
    }

    public static List<Module> all() { return MODULES; }

    public static ViewmodelModule viewmodel() { return viewmodel; }

    /** Настройки внешнего вида меню. */
    public static InterfaceModule ui() { return ui; }

    /** Каждый клиентский тик: обновляем цель и даём модулям поработать. */
    public static void tick(Minecraft mc) {
        TargetTracker.tick(mc);
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                m.onTick(mc);
            }
        }
    }

    /** Вызывается каждый кадр HUD: рисуем все включённые модули. */
    public static void renderHud(GuiGraphics g) {
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                m.renderHud(g);
            }
        }
    }
}
