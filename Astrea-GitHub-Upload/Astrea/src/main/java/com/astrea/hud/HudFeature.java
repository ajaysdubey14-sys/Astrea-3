package com.astrea.hud;

import com.astrea.feature.Category;
import com.astrea.feature.Feature;
import com.astrea.feature.Setting;

import java.util.List;

/** A movable text panel. Position is a fraction of the screen, so it survives resolution changes. */
public class HudFeature extends Feature {
    public interface Content {
        /** preview is true in the HUD editor. Return an empty list to hide. */
        List<String> lines(boolean preview);
    }

    public final Content content;
    public final Setting.Slider x;
    public final Setting.Slider y;
    public final Setting.Slider scale;
    public final Setting.Color textColor;
    public final Setting.Color background;
    public final Setting.Slider opacity;
    public final Setting.Toggle border;
    public final Setting.Toggle shadow;
    public final Setting.Choice align;

    public HudFeature(String id, String name, String description, Category category, boolean on,
                      double defaultX, double defaultY, Content content) {
        super(id, name, description, category, true, on);
        this.content = content;
        x = add(new Setting.Slider("x", "Position X", "Horizontal position", 0, 1, 0.001, defaultX));
        y = add(new Setting.Slider("y", "Position Y", "Vertical position", 0, 1, 0.001, defaultY));
        scale = add(new Setting.Slider("scale", "Scale", "Size of the panel", 0.5, 3, 0.1, 1));
        textColor = add(new Setting.Color("textColor", "Text colour", "Hex RGB", "FFFFFF"));
        background = add(new Setting.Color("background", "Background", "Hex RGB", "111019"));
        opacity = add(new Setting.Slider("opacity", "Background opacity", "0 hides it", 0, 1, 0.05, 0.7));
        border = add(new Setting.Toggle("border", "Border", "Purple outline", false));
        shadow = add(new Setting.Toggle("shadow", "Text shadow", "Shadow behind text", true));
        align = add(new Setting.Choice("align", "Alignment", "Text alignment", 0, "Left", "Center", "Right"));
    }

    public int left(int screenWidth, int width) {
        return clamp((int) Math.round(x.get() * screenWidth), screenWidth - width);
    }

    public int top(int screenHeight, int height) {
        return clamp((int) Math.round(y.get() * screenHeight), screenHeight - height);
    }

    public void moveTo(int px, int py, int screenWidth, int screenHeight, int width, int height) {
        x.set(clamp(px, screenWidth - width) / (double) screenWidth);
        y.set(clamp(py, screenHeight - height) / (double) screenHeight);
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, Math.max(0, max)));
    }
}
