package com.you.visuals.module.impl;

import com.you.visuals.mixin.ContainerScreenAccessor;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import com.you.visuals.render.RenderUtil;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/**
 * Помощник для FunTime. Ничего не делает за тебя, только показывает:
 *  1) где встанет трапка, пласт, а также зону явной пыли и дезориентации,
 *     когда такой предмет у тебя в руке (рисует WorldFx, за стенами не видно);
 *  2) в окнах аукциона подсвечивает самое выгодное предложение (цена за 1 штуку).
 * Размеры зон ниже стоят «по умолчанию», подгони их под сервер в настройках.
 */
public class FunTimeHelperModule extends Module {

    public final Setting.Bool zones = add(new Setting.Bool("Показывать зоны предметов", true));
    public final Setting.Num trapSize = add(new Setting.Num("Трапка: размер куба", 3, 1, 9, 1));
    public final Setting.Num plastWidth = add(new Setting.Num("Пласт: ширина", 5, 1, 15, 1));
    public final Setting.Num plastHeight = add(new Setting.Num("Пласт: высота", 5, 1, 15, 1));
    public final Setting.Num dustRadius = add(new Setting.Num("Явная пыль: радиус", 10, 3, 30, 1));
    public final Setting.Num disRadius = add(new Setting.Num("Дезориентация: радиус", 10, 3, 30, 1));
    public final Setting.Num fillAlpha = add(new Setting.Num("Прозрачность заливки зон %", 22, 5, 70, 1));
    public final Setting.Color trapColor = add(new Setting.Color("Цвет трапки", 0xF28C28));
    public final Setting.Color plastColor = add(new Setting.Color("Цвет пласта", 0x36C5D6));
    public final Setting.Color dustColor = add(new Setting.Color("Цвет явной пыли", 0xF2D338));
    public final Setting.Color disColor = add(new Setting.Color("Цвет дезориентации", 0xA855F7));
    public final Setting.Bool auction = add(new Setting.Bool("Аукцион: что выгоднее", true));

    private static final Pattern NUMBER = Pattern.compile("\\d[\\d\\s.,]*");

    public FunTimeHelperModule() {
        super("Помощник FunTime", false, "Бой");
    }

    /** Подключает показ подсказок в окнах (вызывается один раз при старте). */
    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> cs) {
                ScreenEvents.afterRender(screen).register((s, graphics, mx, my, delta) -> renderAuction(cs, graphics));
            }
        });
    }

    /** Какой предмет в руке: 0 нет, 1 трапка, 2 пласт, 3 явная пыль, 4 дезориентация. */
    public int heldKind(Minecraft mc) {
        if (mc.player == null) return 0;
        int k = kindOf(mc.player.getMainHandItem());
        return k != 0 ? k : kindOf(mc.player.getOffhandItem());
    }

    /** Что за предмет: 0 нет, 1 трапка, 2 пласт, 3 явная пыль, 4 дезориентация (по названию). */
    public static int kindOf(ItemStack st) {
        if (st.isEmpty()) return 0;
        String n = st.getHoverName().getString().toLowerCase(Locale.ROOT);
        if (n.contains("трапк")) return 1;
        if (n.contains("пласт")) return 2;
        if (n.contains("явн") && n.contains("пыл")) return 3;
        if (n.contains("дезориент")) return 4;
        return 0;
    }

    /** Короткая подпись над прицелом, пока предмет в руке (что за зона показана). */
    @Override
    public void renderHud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!zones.value || mc.player == null || mc.screen != null) return;
        String text = switch (heldKind(mc)) {
            case 1 -> "Трапка: куб " + (int) trapSize.value + "x" + (int) trapSize.value + "x" + (int) trapSize.value;
            case 2 -> "Пласт: " + (int) plastWidth.value + "x" + (int) plastHeight.value;
            case 3 -> "Явная пыль: радиус " + (int) dustRadius.value;
            case 4 -> "Дезориентация: радиус " + (int) disRadius.value;
            default -> null;
        };
        if (text == null) return;
        int w = RenderUtil.textWidth(text) + 14;
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() / 2 + 28;
        RenderUtil.roundRect(g, x, y, x + w, y + 16, 0xB0121214);
        RenderUtil.text(g, text, x + 7, y + 4, 0xFFFFFFFF);
    }

    // ---------- Аукцион ----------

    /** Цена товара из описания (строка со словом «цена» или знаком $), или -1. */
    private static long priceOf(ItemStack st) {
        ItemLore lore = st.get(DataComponents.LORE);
        if (lore == null) return -1;
        for (Component line : lore.lines()) {
            String t = line.getString();
            String low = t.toLowerCase(Locale.ROOT);
            if (!low.contains("цен") && !t.contains("$")) continue;
            Matcher m = NUMBER.matcher(t);
            if (m.find()) {
                String digits = m.group().replaceAll("[^0-9]", "");
                if (!digits.isEmpty() && digits.length() <= 12) return Long.parseLong(digits);
            }
        }
        return -1;
    }

    /** В окне аукциона рамкой отмечает самое дешёвое предложение каждого товара (по цене за штуку). */
    private static void renderAuction(AbstractContainerScreen<?> screen, GuiGraphics g) {
        FunTimeHelperModule ft = com.you.visuals.module.ModuleManager.funTime();
        Minecraft mc = Minecraft.getInstance();
        if (ft == null || !ft.isEnabled() || !ft.auction.value || mc.player == null) return;

        ContainerScreenAccessor acc = (ContainerScreenAccessor) screen;
        List<Slot> slots = screen.getMenu().slots;
        Map<String, Double> best = new HashMap<>();
        Map<String, Integer> groupSize = new HashMap<>();
        Map<String, String> bestLabel = new HashMap<>();

        // Проход 1: ищем минимальную цену за штуку для каждого товара
        for (Slot s : slots) {
            if (s.container == mc.player.getInventory()) continue;
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            long price = priceOf(st);
            if (price <= 0) continue;
            double unit = price / (double) Math.max(1, st.getCount());
            String key = st.getItem() + "|" + st.getHoverName().getString();
            groupSize.merge(key, 1, Integer::sum);
            if (!best.containsKey(key) || unit < best.get(key)) {
                best.put(key, unit);
                bestLabel.put(key, st.getHoverName().getString() + " x" + st.getCount());
            }
        }

        // Проход 2: рамки на слотах
        int lines = 0;
        for (Slot s : slots) {
            if (s.container == mc.player.getInventory()) continue;
            ItemStack st = s.getItem();
            if (st.isEmpty()) continue;
            long price = priceOf(st);
            if (price <= 0) continue;
            String key = st.getItem() + "|" + st.getHoverName().getString();
            if (groupSize.getOrDefault(key, 0) < 2) continue; // сравнивать не с чем
            double unit = price / (double) Math.max(1, st.getCount());
            double min = best.get(key);
            int x = acc.visuals$leftPos() + s.x, y = acc.visuals$topPos() + s.y;
            if (unit <= min + 1e-9) {
                g.fill(x - 1, y - 1, x + 17, y, 0xFF55C24A);
                g.fill(x - 1, y + 16, x + 17, y + 17, 0xFF55C24A);
                g.fill(x - 1, y, x, y + 16, 0xFF55C24A);
                g.fill(x + 16, y, x + 17, y + 16, 0xFF55C24A);
                if (lines < 3) {
                    String text = "Выгоднее: " + bestLabel.get(key) + " - " + Math.round(unit) + " за шт.";
                    RenderUtil.text(g, text, 8, 8 + lines * 11, 0xFF55C24A);
                    lines++;
                }
            } else if (unit <= min * 1.15) {
                g.fill(x - 1, y + 16, x + 17, y + 17, 0xFFF2D338); // почти так же выгодно: жёлтая полоска
            }
        }
    }
}
