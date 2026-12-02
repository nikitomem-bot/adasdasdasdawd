package com.you.visuals.module.impl;

import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

/**
 * Раздел «Ресурс-паки»: список паков из папки resourcepacks.
 * Клик включает или выключает пак, игра перезагружает ресурсы.
 */
public class ResourcePacksModule extends Module {

    private final Setting.Button refreshButton = new Setting.Button("Обновить список", this::refreshList);
    private final Setting.Button hint = new Setting.Button("Паки лежат в .minecraft/resourcepacks", () -> { });
    private final Map<String, Setting.Button> buttons = new HashMap<>();

    public ResourcePacksModule() {
        super("Ресурс-паки", true, "Ресурсы");
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    @Override
    public boolean persistent() {
        return false;
    }

    /** Список настроек строится каждый раз заново: паки могут появляться и исчезать. */
    @Override
    public List<Setting> getSettings() {
        List<Setting> out = new ArrayList<>();
        out.add(hint);
        out.add(refreshButton);
        Minecraft mc = Minecraft.getInstance();
        PackRepository repo = mc.getResourcePackRepository();
        if (repo == null) return out;
        Collection<String> selected = repo.getSelectedIds();
        for (String id : repo.getAvailableIds()) {
            Pack pack = repo.getPack(id);
            if (pack == null || pack.isRequired()) continue; // встроенные паки не трогаем
            Setting.Button b = buttons.computeIfAbsent(id, k -> new Setting.Button(k, () -> toggle(k)));
            String title = pack.getTitle().getString();
            if (title.length() > 20) title = title.substring(0, 20) + "..";
            b.name = (selected.contains(id) ? "[x] " : "[ ] ") + title;
            out.add(b);
        }
        return out;
    }

    private void refreshList() {
        Minecraft.getInstance().getResourcePackRepository().reload();
    }

    /** Включает или выключает пак и перезагружает ресурсы. */
    private void toggle(String id) {
        Minecraft mc = Minecraft.getInstance();
        PackRepository repo = mc.getResourcePackRepository();
        List<String> list = new ArrayList<>(repo.getSelectedIds());
        if (list.contains(id)) {
            list.remove(id);
        } else {
            list.add(id); // в конец: у такого пака самый высокий приоритет
        }
        repo.setSelected(list);
        mc.options.updateResourcePacks(repo);
        mc.reloadResourcePacks();
    }
}
