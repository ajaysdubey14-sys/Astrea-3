package com.astrea.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.regex.Pattern;

/** One saved option. Invalid values from disk or typing are ignored. */
public abstract class Setting {
    public final String id;
    public final String name;
    public final String description;
    public String section = "";

    protected Setting(String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public Setting inSection(String value) {
        this.section = value == null ? "" : value;
        return this;
    }

    public abstract JsonElement write();

    public abstract void read(JsonElement json);

    public abstract void reset();

    public static class Toggle extends Setting {
        private final boolean fallback;
        public boolean value;

        public Toggle(String id, String name, String description, boolean fallback) {
            super(id, name, description);
            this.fallback = fallback;
            this.value = fallback;
        }

        public JsonElement write() {
            return new JsonPrimitive(value);
        }

        public void read(JsonElement json) {
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isBoolean()) {
                value = json.getAsBoolean();
            }
        }

        public void reset() {
            value = fallback;
        }
    }

    public static class Slider extends Setting {
        public final double min;
        public final double max;
        public final double step;
        private final double fallback;
        private double value;

        public Slider(String id, String name, String description, double min, double max, double step, double fallback) {
            super(id, name, description);
            this.min = min;
            this.max = max;
            this.step = step;
            this.fallback = fallback;
            this.value = fallback;
        }

        public double get() {
            return value;
        }

        public void set(double v) {
            if (Double.isNaN(v)) {
                return;
            }
            double snapped = min + Math.round((v - min) / step) * step;
            value = Math.max(min, Math.min(max, Math.round(snapped * 1000) / 1000.0));
        }

        public JsonElement write() {
            return new JsonPrimitive(value);
        }

        public void read(JsonElement json) {
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isNumber()) {
                set(json.getAsDouble());
            }
        }

        public void reset() {
            value = fallback;
        }
    }

    public static class Text extends Setting {
        private final String fallback;
        public String value;

        public Text(String id, String name, String description, String fallback) {
            super(id, name, description);
            this.fallback = fallback;
            this.value = fallback;
        }

        public JsonElement write() {
            return new JsonPrimitive(value);
        }

        public void read(JsonElement json) {
            if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
                value = json.getAsString();
            }
        }

        public void reset() {
            value = fallback;
        }
    }

    /** RGB colour kept as six hex digits. */
    public static class Color extends Text {
        private static final Pattern HEX = Pattern.compile("[0-9A-Fa-f]{6}");

        public Color(String id, String name, String description, String fallback) {
            super(id, name, description, fallback);
        }

        @Override
        public void read(JsonElement json) {
            if (json.isJsonPrimitive() && HEX.matcher(json.getAsString()).matches()) {
                value = json.getAsString();
            }
        }

        public int rgb() {
            return HEX.matcher(value).matches() ? Integer.parseInt(value, 16) : 0xFFFFFF;
        }
    }

    public static class Choice extends Setting {
        public final String[] options;
        private final int fallback;
        public int index;

        public Choice(String id, String name, String description, int fallback, String... options) {
            super(id, name, description);
            this.options = options;
            this.fallback = fallback;
            this.index = fallback;
        }

        public String get() {
            return options[index];
        }

        public void next() {
            index = (index + 1) % options.length;
        }

        public JsonElement write() {
            return new JsonPrimitive(get());
        }

        public void read(JsonElement json) {
            for (int i = 0; json.isJsonPrimitive() && i < options.length; i++) {
                if (options[i].equals(json.getAsString())) {
                    index = i;
                }
            }
        }

        public void reset() {
            index = fallback;
        }
    }
}
