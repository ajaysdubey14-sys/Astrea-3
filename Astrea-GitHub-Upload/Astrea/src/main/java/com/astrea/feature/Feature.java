package com.astrea.feature;

import java.util.ArrayList;
import java.util.List;

public class Feature {
    public final String id;
    public final String name;
    public final String description;
    public final Category category;
    public final boolean toggleable;
    private final boolean enabledByDefault;
    private boolean enabled;
    private final List<Setting> settings = new ArrayList<Setting>();

    public Feature(String id, String name, String description, Category category,
                   boolean toggleable, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.toggleable = toggleable;
        this.enabledByDefault = enabledByDefault;
        this.enabled = enabledByDefault;
    }

    public <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> settings() {
        return settings;
    }

    public boolean enabled() {
        return !toggleable || enabled;
    }

    public void setEnabled(boolean value) {
        enabled = value;
    }

    public void reset() {
        enabled = enabledByDefault;
        for (Setting setting : settings) {
            setting.reset();
        }
    }
}
