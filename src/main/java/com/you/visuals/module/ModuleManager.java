package com.you.visuals.module;

import com.you.visuals.module.impl.HealthHudModule;
import com.you.visuals.module.impl.TargetHudModule;
import com.you.visuals.module.impl.ViewmodelModule;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** Хранит все модули, рисует их HUD и отдаёт доступ к ним меню и миксинам. */
public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();
    private static ViewmodelModule viewmodel;

    private ModuleManager() { }

    public static void init() {
        viewmodel = new ViewmodelModule();
        MODULES.add(viewmodel);
        MODULES.add(new HealthHudModule());
        MODULES.add(new TargetHudModule());
    }

    public static List<Module> all() { return MODULES; }

    public static ViewmodelModule viewmodel() { return viewmodel; }

    /** Вызывается каждый кадр HUD: рисуем все включённые модули. */
    public static void renderHud(GuiGraphics g) {
        for (Module m : MODULES) {
            if (m.isEnabled()) {
                m.renderHud(g);
            }
        }
    }
}
