package com.you.visuals.module;

import com.you.visuals.module.impl.BoxesModule;
import com.you.visuals.module.impl.WatermarkModule;
import com.you.visuals.module.impl.NotificationsModule;
import com.you.visuals.module.impl.ModulesListModule;
import com.you.visuals.module.impl.HatModule;
import com.you.visuals.module.impl.ConsumablesHudModule;
import com.you.visuals.module.impl.BlockHighlightModule;
import com.you.visuals.module.impl.ArmorHudModule;
import com.you.visuals.module.impl.AccessoriesModule;
import com.you.visuals.module.impl.AmbientParticlesModule;
import com.you.visuals.module.impl.ConfigsModule;
import com.you.visuals.module.impl.CpsModule;
import com.you.visuals.module.impl.CrosshairModule;
import com.you.visuals.module.impl.DamageNumbersModule;
import com.you.visuals.module.impl.DeathEffectsModule;
import com.you.visuals.module.impl.Effects3DModule;
import com.you.visuals.module.impl.EffectsHudModule;
import com.you.visuals.module.impl.TargetHighlightModule;
import com.you.visuals.module.impl.FunTimeHelperModule;
import com.you.visuals.module.impl.FireModule;
import com.you.visuals.module.impl.HealthHudModule;
import com.you.visuals.module.impl.HitBubbleModule;
import com.you.visuals.module.impl.HitColorModule;
import com.you.visuals.module.impl.HitMarkerModule;
import com.you.visuals.module.impl.HitParticlesModule;
import com.you.visuals.module.impl.HitSoundsModule;
import com.you.visuals.module.impl.InfoHudModule;
import com.you.visuals.module.impl.InterfaceModule;
import com.you.visuals.module.impl.JumpCirclesModule;
import com.you.visuals.module.impl.KeystrokesModule;
import com.you.visuals.module.impl.MainMenuModule;
import com.you.visuals.module.impl.OrbitFxModule;
import com.you.visuals.module.impl.ResourcePacksModule;
import com.you.visuals.module.impl.SkyModule;
import com.you.visuals.module.impl.StyleModule;
import com.you.visuals.module.impl.SymbolsModule;
import com.you.visuals.module.impl.TargetEspModule;
import com.you.visuals.module.impl.TargetHudModule;
import com.you.visuals.module.impl.TrailModule;
import com.you.visuals.module.impl.ViewmodelModule;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Хранит все модули, рисует их HUD и отдаёт доступ к ним меню, рендеру и миксинам. */
public final class ModuleManager {

    private static final List<Module> MODULES = new ArrayList<>();

    // Модули, к которым нужен прямой доступ из рендера и миксинов
    private static ViewmodelModule viewmodel;
    private static FireModule fire;
    private static Effects3DModule fx;
    private static BoxesModule boxes;
    private static OrbitFxModule orbit;
    private static DeathEffectsModule death;
    private static JumpCirclesModule jump;
    private static TrailModule trail;
    private static HitColorModule hitColor;
    private static HitBubbleModule hitBubble;
    private static CrosshairModule crosshair;
    private static SkyModule sky;
    private static BlockHighlightModule blockHl;
    private static HatModule hat;
    private static AccessoriesModule accessories;
    private static TargetEspModule targetEsp;
    private static HitParticlesModule hitParticles;
    private static TargetHighlightModule highlight;
    private static FunTimeHelperModule funTime;
    private static InterfaceModule ui;
    private static MainMenuModule mainMenu;
    private static StyleModule style;

    private ModuleManager() { }

    /** Создаёт все модули. Порядок здесь задаёт порядок разделов и списков в меню. */
    public static void init() {
        viewmodel = new ViewmodelModule();
        fire = new FireModule();
        fx = new Effects3DModule();
        boxes = new BoxesModule();
        orbit = new OrbitFxModule();
        death = new DeathEffectsModule();
        jump = new JumpCirclesModule();
        trail = new TrailModule();
        hitColor = new HitColorModule();
        hitBubble = new HitBubbleModule();
        crosshair = new CrosshairModule();
        sky = new SkyModule();
        blockHl = new BlockHighlightModule();
        hat = new HatModule();
        accessories = new AccessoriesModule();
        targetEsp = new TargetEspModule();
        hitParticles = new HitParticlesModule();
        highlight = new TargetHighlightModule();
        funTime = new FunTimeHelperModule();
        ui = new InterfaceModule();
        mainMenu = new MainMenuModule();
        style = new StyleModule();

        // Руки
        MODULES.add(viewmodel);
        MODULES.add(fire);
        // HUD
        MODULES.add(new HealthHudModule());
        MODULES.add(new TargetHudModule());
        MODULES.add(new EffectsHudModule());
        MODULES.add(new InfoHudModule());
        MODULES.add(new WatermarkModule());
        MODULES.add(new ModulesListModule());
        MODULES.add(new ArmorHudModule());
        MODULES.add(new ConsumablesHudModule());
        MODULES.add(new NotificationsModule());
        // Бой
        MODULES.add(new KeystrokesModule());
        MODULES.add(new CpsModule());
        MODULES.add(crosshair);
        MODULES.add(new HitMarkerModule());
        MODULES.add(new DamageNumbersModule());
        MODULES.add(funTime);
        // Эффекты
        MODULES.add(style);
        MODULES.add(fx);
        MODULES.add(boxes);
        MODULES.add(orbit);
        MODULES.add(death);
        MODULES.add(jump);
        MODULES.add(trail);
        MODULES.add(hitColor);
        MODULES.add(targetEsp);
        MODULES.add(highlight);
        MODULES.add(hitParticles);
        MODULES.add(hitBubble);
        MODULES.add(new SymbolsModule());
        MODULES.add(new HitSoundsModule());
        // Мир
        MODULES.add(sky);
        MODULES.add(blockHl);
        MODULES.add(hat);
        MODULES.add(accessories);
        MODULES.add(new AmbientParticlesModule());
        // Конфиги, ресурсы, меню
        MODULES.add(new ConfigsModule());
        MODULES.add(new ResourcePacksModule());
        MODULES.add(ui);
        MODULES.add(mainMenu);
    }

    public static List<Module> all() { return MODULES; }

    public static ViewmodelModule viewmodel() { return viewmodel; }
    public static FireModule fire() { return fire; }
    public static Effects3DModule fx() { return fx; }
    public static BoxesModule boxes() { return boxes; }
    public static OrbitFxModule orbit() { return orbit; }
    public static DeathEffectsModule death() { return death; }
    public static JumpCirclesModule jump() { return jump; }
    public static TrailModule trail() { return trail; }
    public static HitColorModule hitColor() { return hitColor; }
    public static HitBubbleModule hitBubble() { return hitBubble; }
    public static CrosshairModule crosshair() { return crosshair; }
    public static SkyModule sky() { return sky; }
    public static BlockHighlightModule blockHl() { return blockHl; }
    public static HatModule hat() { return hat; }
    public static AccessoriesModule accessories() { return accessories; }
    public static TargetEspModule targetEsp() { return targetEsp; }
    public static HitParticlesModule hitParticles() { return hitParticles; }
    public static TargetHighlightModule highlight() { return highlight; }
    public static FunTimeHelperModule funTime() { return funTime; }

    public static MainMenuModule mainMenu() { return mainMenu; }

    /** true, если выбрана старая версия визуалов. */
    public static boolean oldStyle() { return style != null && style.old(); }

    /** Настройки внешнего вида меню. */
    public static InterfaceModule ui() { return ui; }

    /** Разделы меню в порядке появления модулей. */
    public static Set<String> categories() {
        Set<String> set = new LinkedHashSet<>();
        for (Module m : MODULES) set.add(m.getCategory());
        return set;
    }

    /** Каждый клиентский тик: обновляем цель и даём модулям поработать. */
    public static void tick(Minecraft mc) {
        TargetTracker.tick(mc);
        ClickTracker.tick(mc);
        CombatState.tick(mc);
        HitEstimator.tick(mc);
        if (ui != null) RenderUtil.radius = (int) ui.corner.value;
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
