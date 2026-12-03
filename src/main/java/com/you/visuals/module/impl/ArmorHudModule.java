package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Броня на экране: предметы с полоской прочности и процентами. */
public class ArmorHudModule extends Module {

    public final Setting.Bool percent = add(new Setting.Bool("Проценты прочности", true));
    public final Setting.Num offX = add(new Setting.Num("Отступ слева", 10, 0, 500, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ снизу", 130, 0, 400, 1));

    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public ArmorHudModule() {
        super("Броня", false, "HUD");
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int x = (int) offX.value;
        int y = g.guiHeight() - (int) offY.value;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            RenderUtil.roundRect(g, x - 2, y - 2, x + (percent.value ? 52 : 20), y + 18, 0xA0121214);
            g.renderItem(stack, x, y);
            g.renderItemDecorations(mc.font, stack, x, y);
            if (percent.value && stack.getMaxDamage() > 0) {
                int left = (stack.getMaxDamage() - stack.getDamageValue()) * 100 / stack.getMaxDamage();
                int col = left < 25 ? 0xFFE0383E : left < 60 ? 0xFFF2D338 : 0xFF55C24A;
                RenderUtil.text(g, left + "%", x + 22, y + 4, col);
            }
            y += 22;
        }
    }
}
