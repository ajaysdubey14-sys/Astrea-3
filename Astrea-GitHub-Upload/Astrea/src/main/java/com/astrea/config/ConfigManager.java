package com.astrea.config;

import com.astrea.feature.Feature;
import com.astrea.feature.FeatureRegistry;
import com.astrea.feature.Setting;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;

public class ConfigManager {
    private final File file;
    private final FeatureRegistry registry;
    private final Logger logger;
    private JsonObject stored = new JsonObject();
    private boolean dirty;

    public ConfigManager(File dir, FeatureRegistry registry, Logger logger) {
        this.file = new File(dir, "astrea.json");
        this.registry = registry;
        this.logger = logger;
    }

    public void load() {
        if (!file.exists()) {
            save();
            return;
        }
        try {
            String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            JsonObject root = new JsonParser().parse(text).getAsJsonObject();
            for (Feature f : registry.all()) {
                f.reset();
            }
            if (root.has("features")) {
                stored = root.getAsJsonObject("features");
                apply();
            } else {
                migratePhaseOne(root);
            }
            dirty = false;
        } catch (IOException | RuntimeException e) {
            logger.error("Could not read config; a copy was kept as astrea.json.broken", e);
            try {
                Files.copy(file.toPath(), new File(file.getPath() + ".broken").toPath(),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copy) {
                logger.error("Could not copy the broken config", copy);
            }
        }
    }

    private void apply() {
        for (Feature f : registry.all()) {
            JsonElement entry = stored.get(f.id);
            if (entry == null || !entry.isJsonObject()) {
                continue;
            }
            JsonObject object = entry.getAsJsonObject();
            try {
                if (object.has("enabled")) {
                    f.setEnabled(object.get("enabled").getAsBoolean());
                }
                for (Setting s : f.settings()) {
                    if (object.has(s.id)) {
                        s.read(object.get(s.id));
                    }
                }
            } catch (RuntimeException e) {
                logger.warn("Ignoring bad settings for " + f.id, e);
            }
        }
    }

    private void migratePhaseOne(JsonObject old) {
        Feature general = registry.get("general");
        if (general != null) {
            for (Setting s : general.settings()) {
                if (old.has(s.id)) {
                    s.read(old.get(s.id));
                }
            }
        }
        save();
    }

    public void markDirty() {
        dirty = true;
    }

    public void saveIfDirty() {
        if (dirty) {
            save();
        }
    }

    public void save() {
        for (Map.Entry<String, JsonElement> entry : snapshot().entrySet()) {
            stored.add(entry.getKey(), entry.getValue());
        }
        JsonObject root = new JsonObject();
        root.add("version", new JsonPrimitive(2));
        root.add("features", stored);
        File dir = file.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            logger.error("Could not create " + dir);
            return;
        }
        File temp = new File(file.getPath() + ".tmp");
        try {
            Files.write(temp.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(root)
                    .getBytes(StandardCharsets.UTF_8));
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (IOException e) {
            logger.error("Could not save config", e);
        }
    }

    private JsonObject snapshot() {
        JsonObject all = new JsonObject();
        for (Feature f : registry.all()) {
            JsonObject object = new JsonObject();
            if (f.toggleable) {
                object.add("enabled", new JsonPrimitive(f.enabled()));
            }
            for (Setting s : f.settings()) {
                object.add(s.id, s.write());
            }
            all.add(f.id, object);
        }
        return all;
    }
}
