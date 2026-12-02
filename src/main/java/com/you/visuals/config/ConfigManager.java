package com.you.visuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.you.visuals.module.Module;
import com.you.visuals.module.ModuleManager;
import com.you.visuals.module.Setting;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Конфиги: сохраняет и загружает настройки всех модулей в файлы JSON.
 * Папка: .minecraft/config/visualsmod/. Конфиг «default» грузится при старте
 * и сохраняется автоматически при закрытии меню.
 */
public final class ConfigManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() { }

    /** Папка с конфигами (создаётся при необходимости). */
    public static Path dir() {
        Path d = FabricLoader.getInstance().getConfigDir().resolve("visualsmod");
        try {
            Files.createDirectories(d);
        } catch (IOException ignored) { }
        return d;
    }

    /** Оставляем в имени только безопасные символы. */
    public static String clean(String name) {
        String n = name.replaceAll("[^A-Za-z0-9_-]", "_");
        return n.isEmpty() ? "default" : n;
    }

    /** Список имён конфигов (без .json). */
    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir())) {
            s.forEach(p -> {
                String f = p.getFileName().toString();
                if (f.endsWith(".json")) out.add(f.substring(0, f.length() - 5));
            });
        } catch (IOException ignored) { }
        Collections.sort(out);
        return out;
    }

    /** Сохраняет все настройки в файл. Возвращает true при успехе. */
    public static boolean save(String name) {
        JsonObject root = new JsonObject();
        for (Module m : ModuleManager.all()) {
            if (!m.persistent()) continue;
            JsonObject mo = new JsonObject();
            if (m.canToggle()) mo.addProperty("enabled", m.isEnabled());
            JsonObject so = new JsonObject();
            for (Setting s : m.getSettings()) {
                if (s instanceof Setting.Bool b) so.addProperty(s.name, b.value);
                else if (s instanceof Setting.Num n) so.addProperty(s.name, n.value);
                else if (s instanceof Setting.Color c) so.addProperty(s.name, c.rgb);
                else if (s instanceof Setting.Mode md) so.addProperty(s.name, md.index);
            }
            mo.add("settings", so);
            root.add(m.getName(), mo);
        }
        Path file = dir().resolve(clean(name) + ".json");
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(root, w);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** Загружает настройки из файла. Незнакомые поля пропускаются. */
    public static boolean load(String name) {
        Path file = dir().resolve(clean(name) + ".json");
        if (!Files.exists(file)) return false;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(r);
            if (!parsed.isJsonObject()) return false;
            JsonObject root = parsed.getAsJsonObject();
            for (Module m : ModuleManager.all()) {
                if (!m.persistent() || !root.has(m.getName())) continue;
                JsonObject mo = root.getAsJsonObject(m.getName());
                if (mo.has("enabled")) m.setEnabled(mo.get("enabled").getAsBoolean());
                if (!mo.has("settings")) continue;
                JsonObject so = mo.getAsJsonObject("settings");
                for (Setting s : m.getSettings()) {
                    if (!so.has(s.name)) continue;
                    JsonElement v = so.get(s.name);
                    if (s instanceof Setting.Bool b) b.value = v.getAsBoolean();
                    else if (s instanceof Setting.Num n) n.set(v.getAsDouble());
                    else if (s instanceof Setting.Color c) c.rgb = v.getAsInt();
                    else if (s instanceof Setting.Mode md) {
                        int i = v.getAsInt();
                        if (i >= 0 && i < md.options.length) md.index = i;
                    }
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean delete(String name) {
        try {
            return Files.deleteIfExists(dir().resolve(clean(name) + ".json"));
        } catch (IOException e) {
            return false;
        }
    }
}
