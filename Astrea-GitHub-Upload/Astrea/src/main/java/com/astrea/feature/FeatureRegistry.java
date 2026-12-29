package com.astrea.feature;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Register a feature here and it appears in the menu, search, commands and config. */
public class FeatureRegistry {
    private final Map<String, Feature> features = new LinkedHashMap<String, Feature>();

    public <T extends Feature> T register(T feature) {
        if (features.put(feature.id, feature) != null) {
            throw new IllegalStateException("Duplicate feature id " + feature.id);
        }
        return feature;
    }

    public Feature get(String id) {
        return features.get(id);
    }

    public Collection<Feature> all() {
        return features.values();
    }

    public List<Feature> in(Category category) {
        List<Feature> out = new ArrayList<Feature>();
        for (Feature f : features.values()) {
            if (f.category == category) {
                out.add(f);
            }
        }
        return out;
    }

    public List<Feature> search(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Feature> out = new ArrayList<Feature>();
        for (Feature f : features.values()) {
            StringBuilder text = new StringBuilder(f.name).append(' ').append(f.description)
                    .append(' ').append(f.category.title);
            for (Setting s : f.settings()) {
                text.append(' ').append(s.name);
            }
            if (!q.isEmpty() && text.toString().toLowerCase(Locale.ROOT).contains(q)) {
                out.add(f);
            }
        }
        return out;
    }

    public int enabledCount() {
        int count = 0;
        for (Feature f : features.values()) {
            if (f.toggleable && f.enabled()) {
                count++;
            }
        }
        return count;
    }
}
