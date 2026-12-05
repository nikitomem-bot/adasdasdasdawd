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
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Конфиги: сохраняет и загружает настройки всех модулей в файлы JSON.
 * Папка: .minecraft/config/visualsmod/. Конфиг «default» грузится при старте
 * и сохраняется автоматически при закрытии меню.
 * Готовые конфиги blue, red и green создаются при первом запуске.
 */
public final class ConfigManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Эти модули включаются в готовых цветных конфигах. */
    private static final Set<String> PRESET_ON = Set.of(
            "3D эффекты", "Орбитальные эффекты", "Jump Circles", "След", "Hit Color",
            "Hit Bubble", "Хит-маркер", "Эффекты смерти", "Небо", "Символы вокруг цели", "Эффект цели", "Частицы ударов");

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

    // ---------- Снимок настроек <-> JSON ----------

    /** Текущие настройки всех модулей в виде JSON. */
    private static JsonObject snapshot() {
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
        return root;
    }

    /** Применяет настройки из JSON. Незнакомые поля пропускаются. */
    private static void apply(JsonObject root) {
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
    }

    private static boolean write(String name, JsonObject root) {
        Path file = dir().resolve(clean(name) + ".json");
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(root, w);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    // ---------- Сохранить / загрузить / удалить ----------

    public static boolean save(String name) {
        return write(name, snapshot());
    }

    public static boolean load(String name) {
        Path file = dir().resolve(clean(name) + ".json");
        if (!Files.exists(file)) return false;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(r);
            if (!parsed.isJsonObject()) return false;
            apply(parsed.getAsJsonObject());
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

    // ---------- Готовые цветные конфиги ----------

    /** Создаёт конфиги blue, red и green, если их ещё нет. Текущие настройки не трогает. */
    public static void ensurePresets() {
        makePreset("blue", 0x36C5D6, 0x0B1620, 0, 0);
        makePreset("red", 0xE0383E, 0x120C0E, 0, 0);
        makePreset("green", 0x55C24A, 0x0B120B, 0, 0);
        // «pulse»: как на видео: розовые эффекты, голубое небо, оранжевые символы
        makePreset("pulse", 0xFF5C8A, 0x12090F, 0x14C8E6, 0xF28C28);
        // Конфиги «как на видео с Target ESP»: только эффект цели и частицы ударов, синий и фиолетовый
        makeTargetPreset("ghosts", 0, 1);
        makeTargetPreset("rings", 1, 1);
        makeTargetPreset("shards", 2, 1);
        // «client»: только изящные эффекты как на видео, без остальных
        makeCleanPreset("client");
    }

    /** sky и symbols = 0 значит «такой же цвет, как main». */
    private static void makePreset(String name, int main, int panel, int sky, int symbols) {
        if (Files.exists(dir().resolve(clean(name) + ".json"))) return;
        JsonObject backup = snapshot(); // запоминаем, что было
        try {
            for (Module m : ModuleManager.all()) {
                if (!m.persistent()) continue;
                // Включаем набор эффектов, остальное оставляем как есть
                if (m.canToggle() && PRESET_ON.contains(m.getName())) m.setEnabled(true);
                for (Setting s : m.getSettings()) {
                    if (s instanceof Setting.Color c) {
                        if (c.palette == Setting.Color.DARK) c.rgb = panel;
                        else if (sky != 0 && c.name.equals("Цвет неба")) c.rgb = sky;
                        else if (symbols != 0 && c.name.equals("Цвет символов")) c.rgb = symbols;
                        else c.rgb = main;
                    } else if (s instanceof Setting.Mode md && md.name.equals("Тема")) {
                        md.index = 0; // тема «Свои цвета», чтобы работали цвета выше
                    }
                }
            }
            write(name, snapshot());
        } finally {
            apply(backup); // возвращаем прежние настройки
        }
    }

    /** Чистый конфиг: оставляем «Эффект цели» и «Частицы ударов» (синий и фиолетовый), остальные эффекты выключаем. */
    private static void makeCleanPreset(String name) {
        if (Files.exists(dir().resolve(clean(name) + ".json"))) return;
        JsonObject backup = snapshot();
        try {
            for (Module m : ModuleManager.all()) {
                if (!m.persistent() || !m.canToggle()) continue;
                String n = m.getName();
                boolean keep = n.equals("Эффект цели") || n.equals("Частицы ударов") || n.equals("Хит-маркер");
                String cat = m.getCategory();
                if (cat.equals("Эффекты") || cat.equals("Мир")) m.setEnabled(keep);
                if (n.equals("Эффект цели") || n.equals("Частицы ударов")) {
                    for (Setting s : m.getSettings()) {
                        if (s instanceof Setting.Color c) {
                            c.rgb = c.name.equals("Цвет 2") ? 0xA855F7 : 0x4D9BFF;
                        } else if (s instanceof Setting.Mode md && md.name.equals("Вид")) {
                            md.index = 2; // звёздочки
                        }
                    }
                }
            }
            write(name, snapshot());
        } finally {
            apply(backup);
        }
    }

    /** Выключает тяжёлые эффекты, включает «Эффект цели» нужного режима и «Частицы ударов». */
    private static void makeTargetPreset(String name, int espMode, int particleStyle) {
        if (Files.exists(dir().resolve(clean(name) + ".json"))) return;
        JsonObject backup = snapshot();
        try {
            for (Module m : ModuleManager.all()) {
                if (!m.persistent()) continue;
                boolean target = m.getName().equals("Эффект цели") || m.getName().equals("Частицы ударов");
                if (m.canToggle() && m.getCategory().equals("Эффекты")) m.setEnabled(target);
                if (!target) continue;
                for (Setting s : m.getSettings()) {
                    if (s instanceof Setting.Mode md && md.name.equals("Режим")) md.index = espMode;
                    if (s instanceof Setting.Mode md && md.name.equals("Вид")) md.index = particleStyle;
                    if (s instanceof Setting.Color c && c.name.equals("Цвет 1")) c.rgb = 0x4D9BFF;
                    if (s instanceof Setting.Color c && c.name.equals("Цвет 2")) c.rgb = 0xA855F7;
                }
            }
            write(name, snapshot());
        } finally {
            apply(backup);
        }
    }
}
