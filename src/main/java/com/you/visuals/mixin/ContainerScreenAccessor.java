package com.you.visuals.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Даёт доступ к позиции окна инвентаря на экране (нужна, чтобы рисовать рамки на слотах). */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {

    @Accessor("leftPos")
    int visuals$leftPos();

    @Accessor("topPos")
    int visuals$topPos();
}
