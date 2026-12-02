package com.you.visuals.module.impl;

import com.you.visuals.config.ConfigManager;
import com.you.visuals.module.Module;
import com.you.visuals.module.Setting;
import java.util.ArrayList;
import java.util.List;

/** Раздел «Конфиги»: сохранить, загрузить, создать новый и удалить конфиг прямо из меню. */
public class ConfigsModule extends Module {

    private final Setting.Mode chosen = add(new Setting.Mode("Конфиг", 0, "default"));
    private final Setting.Button status = add(new Setting.Button("Готово", () -> { }));

    public ConfigsModule() {
        super("Конфиги", true, "Конфиги");
        add(new Setting.Button("Сохранить в выбранный", this::saveChosen));
        add(new Setting.Button("Сохранить как новый", this::saveNew));
        add(new Setting.Button("Загрузить выбранный", this::loadChosen));
        add(new Setting.Button("Удалить выбранный", this::deleteChosen));
        add(new Setting.Button("Обновить список", this::refresh));
        refresh();
        status.name = "Папка: config/visualsmod";
    }

    @Override
    public boolean canToggle() {
        return false;
    }

    @Override
    public boolean persistent() {
        return false;
    }

    private String name() {
        return chosen.current();
    }

    /** Перечитывает папку с конфигами и обновляет список выбора. */
    private void refresh() {
        List<String> names = new ArrayList<>(ConfigManager.list());
        if (names.isEmpty()) names.add("default");
        String keep = chosen.options.length > 0 ? chosen.current() : "default";
        chosen.options = names.toArray(new String[0]);
        chosen.index = Math.max(0, names.indexOf(keep));
    }

    private void saveChosen() {
        status.name = ConfigManager.save(name()) ? "Сохранено: " + name() : "Ошибка сохранения";
        refresh();
    }

    private void saveNew() {
        int n = 1;
        while (ConfigManager.list().contains("config" + n)) n++;
        String nm = "config" + n;
        status.name = ConfigManager.save(nm) ? "Создан: " + nm : "Ошибка сохранения";
        refresh();
        chosen.index = java.util.Arrays.asList(chosen.options).indexOf(nm);
        if (chosen.index < 0) chosen.index = 0;
    }

    private void loadChosen() {
        status.name = ConfigManager.load(name()) ? "Загружено: " + name() : "Файл не найден";
    }

    private void deleteChosen() {
        status.name = ConfigManager.delete(name()) ? "Удалено: " + name() : "Нечего удалять";
        refresh();
    }
}
