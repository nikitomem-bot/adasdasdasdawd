package com.you.visuals.module.impl;

import com.you.visuals.module.CombatState;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Звук при каждом попадании по цели. Играет только у тебя, сервер об этом не знает. */
public class HitSoundsModule extends Module {

    public final Setting.Mode sound = add(new Setting.Mode("Звук", 0, "Опыт", "Крит", "Стрела", "Наковальня"));
    public final Setting.Num volume = add(new Setting.Num("Громкость", 0.8, 0.1, 1, 0.1));
    public final Setting.Num pitch = add(new Setting.Num("Высота тона", 1.2, 0.5, 2, 0.1));

    private int seenHits = CombatState.hits();

    public HitSoundsModule() {
        super("Hit Sounds", false, "Эффекты");
    }

    @Override
    public void onTick(Minecraft mc) {
        int now = CombatState.hits();
        if (now != seenHits) {
            seenHits = now;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(pick(), pitch.f(), volume.f()));
        }
    }

    private SoundEvent pick() {
        return switch (sound.index) {
            case 1 -> SoundEvents.PLAYER_ATTACK_CRIT;
            case 2 -> SoundEvents.ARROW_HIT_PLAYER;
            case 3 -> SoundEvents.ANVIL_LAND;
            default -> SoundEvents.EXPERIENCE_ORB_PICKUP;
        };
    }
}
