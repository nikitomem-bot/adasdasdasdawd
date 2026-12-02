package com.you.visuals.module;

import com.you.visuals.module.impl.BoxesModule;
import com.you.visuals.module.impl.CombatAuraModule;
import com.you.visuals.module.impl.CpsModule;
import com.you.visuals.module.impl.CrosshairModule;
import com.you.visuals.module.impl.DeathEffectsModule;
import com.you.visuals.module.impl.DamageNumbersModule;
import com.you.visuals.module.impl.ConfigsModule;
import com.you.visuals.module.impl.CpsModule;
import com.you.visuals.module.impl.CrosshairModule;
import com.you.visuals.module.impl.DeathEffectsModule;
import com.you.visuals.module.impl.DamageNumbersModule;
import com.you.visuals.module.impl.HitMarkerModule;
import com.you.visuals.module.impl.KeystrokesModule;
import com.you.visuals.module.impl.OrbitFxModule;
import com.you.visuals.module.impl.Effects3DModule;
import com.you.visuals.module.impl.EffectsHudModule;
import com.you.visuals.module.impl.FireModule;
import com.you.visuals.module.impl.HealthHudModule;
import com.you.visuals.module.impl.HitBubbleModule;
import com.you.visuals.module.impl.HitColorModule;
import com.you.visuals.module.impl.HitMarkerModule;
import com.you.visuals.module.impl.KeystrokesModule;
import com.you.visuals.module.impl.OrbitFxModule;
import com.you.visuals.module.impl.HitSoundsModule;
import com.you.visuals.module.impl.InfoHudModule;
import com.you.visuals.module.impl.InterfaceModule;
import com.you.visuals.module.impl.JumpCirclesModule;
import com.you.visuals.module.impl.ResourcePacksModule;
import com.you.visuals.module.impl.SkyModule;
import com.you.visuals.module.impl.TargetHudModule;
import com.you.visuals.module.impl.TrailModule;
import com.you.visuals.module.impl.ViewmodelModule;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Хранит все модули, рисует их HUD и отдаёт доступ к ним меню и миксинам. */
public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();
    private static ViewmodelModule viewmodel;
    private static InterfaceModule ui;
    private static Effects3DModule fx;
    private static SkyModule sky;
    private static BoxesModule boxes;
    private static FireModule fire;
    private static CrosshairModule crosshair;
    private static OrbitFxModule orbit;
    private static DeathEffectsModule death;
    private static CrosshairModule crosshair;
    private static JumpCirclesModule jump;
    private static TrailModule trail;
    private static HitColorModule hitColor;
    private static HitBubbleModule hitBubble;

    private ModuleManager() { }

    public static void init() {
        viewmodel = new ViewmodelModule();
        ui = new InterfaceModule();
        fx = new Effects3DModule();
        sky = new SkyModule();
        boxes = new BoxesModule();
        fire = new FireModule();
        crosshair = new CrosshairModule();
        orbit = new OrbitFxModule();
        death = new DeathEffectsModule();
        crosshair = new CrosshairModule();
        jump = new JumpCirclesModule();
        trail = new TrailModule();
        hitColor = new HitColorModule();
        hitBubble = new HitBubbleModule();
        MODULES.add(viewmodel);
        MODULES.add(fire);
        MODULES.add(new HealthHudModule());
        MODULES.add(new TargetHudModule());
        MODULES.add(new EffectsHudModule());
        MODULES.add(new InfoHudModule());
        MODULES.add(new KeystrokesModule());
        MODULES.add(new CpsModule());
        MODULES.add(crosshair);
        MODULES.add(new HitMarkerModule());
        MODULES.add(new DamageNumbersModule());
        MODULES.add(new KeystrokesModule());
        MODULES.add(new CpsModule());
        MODULES.add(crosshair);
        MODULES.add(new HitSoundsModule());
        MODULES.add(fx);
        MODULES.add(boxes);
        MODULES.add(orbit);
        MODULES.add(death);
        MODULES.add(jump);
        MODULES.add(trail);
        MODULES.add(hitColor);
        MODULES.add(hitBubble);
        MODULES.add(new HitMarkerModule());
        MODULES.add(new DamageNumbersModule());
        MODULES.add(new CombatAuraModule());
        MODULES.add(sky);
        MODULES.add(new ConfigsModule());
        MODULES.add(new ResourcePacksModule());
        MODULES.add(ui);
    }

    public static List<Module> all() { return MODULES; }

    public static ViewmodelModule viewmodel() { return viewmodel; }

    /** 3D-эффекты боя. */
    public static Effects3DModule fx() { return fx; }

    public static JumpCirclesModule jump() { return jump; }
    public static TrailModule trail() { return trail; }
    public static HitColorModule hitColor() { return hitColor; }
    public static HitBubbleModule hitBubble() { return hitBubble; }

    public static FireModule fire() { return fire; }
    public static CrosshairModule crosshair() { return crosshair; }
    public static OrbitFxModule orbit() { return orbit; }
    public static DeathEffectsModule death() { return death; }
    public static CrosshairModule crosshair() { return crosshair; }

    /** Боксы вокруг существ. */
    public static BoxesModule boxes() { return boxes; }

    /** Свой цвет неба. */
    public static SkyModule sky() { return sky; }

    /** Разделы меню в порядке появления модулей. */
    public static java.util.Set<String> categories() {
        java.util.Set<String> set = new LinkedHashSet<>();
        for (Module m : MODULES) set.add(m.getCategory());
        return set;
    }

    /** Настройки внешнего вида меню. */
    public static InterfaceModule ui() { return ui; }

    /** Каждый клиентский тик: обновляем цель и даём модулям поработать. */
    public static void tick(Minecraft mc) {
        TargetTracker.tick(mc);
        ClickTracker.tick(mc);
        CombatState.tick(mc);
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
