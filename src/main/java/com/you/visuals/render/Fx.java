package com.you.visuals.render;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

/** Выбор вида частиц по названию режима. Обычные частицы мира: за стенами их не видно. */
public final class Fx {

    private Fx() { }

    public static final String[] KINDS = {"Цветная пыль", "Звёзды", "Крит", "Огонь", "Искры"};

    public static ParticleOptions make(int kindIndex, int rgb, float size) {
        return switch (kindIndex) {
            case 1 -> ParticleTypes.HAPPY_VILLAGER;
            case 2 -> ParticleTypes.CRIT;
            case 3 -> ParticleTypes.FLAME;
            case 4 -> ParticleTypes.END_ROD;
            default -> new DustParticleOptions(0xFF000000 | rgb, size);
        };
    }
}
