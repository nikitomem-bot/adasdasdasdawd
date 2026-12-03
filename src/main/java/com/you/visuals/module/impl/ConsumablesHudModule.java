package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Расходники: сколько яблок, жемчугов и тотемов осталось в инвентаре. */
public class ConsumablesHudModule extends Module {

    public final Setting.Bool hideEmpty = add(new Setting.Bool("Скрывать, если нет", false));
    public final Setting.Num offX = add(new Setting.Num("Отступ справа", 10, 0, 500, 1));
    public final Setting.Num offY = add(new Setting.Num("Отступ снизу", 90, 0, 400, 1));

    private static final Item[] ITEMS = {
            Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.ENDER_PEARL, Items.TOTEM_OF_UNDYING};
    private final ItemStack[] icons = new ItemStack[ITEMS.length];

    public ConsumablesHudModule() {
        super("Расходники", false, "HUD");
        for (int i = 0; i < ITEMS.length; i++) icons[i] = new ItemStack(ITEMS[i]);
    }

    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int x = g.guiWidth() - (int) offX.value - 46;
        int y = g.guiHeight() - (int) offY.value;
        for (int i = 0; i < ITEMS.length; i++) {
            int count = 0;
            var inv = mc.player.getInventory();
            for (int s = 0; s < inv.getContainerSize(); s++) {
                ItemStack st = inv.getItem(s);
                if (st.is(ITEMS[i])) count += st.getCount();
            }
            if (count == 0 && hideEmpty.value) continue;
            RenderUtil.roundRect(g, x - 2, y - 2, x + 46, y + 18, 0xA0121214);
            g.renderItem(icons[i], x, y);
            RenderUtil.text(g, "x" + count, x + 22, y + 4, count == 0 ? 0xFFE0383E : 0xFFFFFFFF);
            y -= 22;
        }
    }
}
