package com.astrea.hud;

import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import com.astrea.feature.Feature;
import com.astrea.gui.AstreaGUI;
import com.astrea.gui.Theme;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Drag to move, scroll to scale, right click for settings, R resets the selection. */
public class HudEditor extends GuiScreen {
    private final Map<HudFeature, int[]> boxes = new LinkedHashMap<HudFeature, int[]>();
    private HudFeature selected;
    private boolean dragging;
    private int grabX;
    private int grabY;

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Theme.apply();
        drawRect(0, 0, width, height, 0x90111019);
        boxes.clear();
        for (Feature f : Features.REGISTRY.all()) {
            if (f instanceof HudFeature && f.enabled()) {
                int[] box = HudRenderer.draw((HudFeature) f, width, height, true);
                if (box != null) {
                    boxes.put((HudFeature) f, box);
                    outline(box, f == selected ? Theme.ACCENT : 0x60A5A1B5);
                }
            }
        }
        drawCenteredString(fontRendererObj, "Drag to move  |  Scroll to scale  |  Right click for settings",
                width / 2, height / 2 - 20, Theme.TEXT);
        drawCenteredString(fontRendererObj, selected == null ? "Nothing selected" : "Editing: " + selected.name
                + " (" + selected.scale.get() + "x)", width / 2, height / 2 - 8, Theme.HIGHLIGHT);
        button(width / 2 - 104, "Reset selected", mouseX, mouseY);
        button(width / 2 - 32, "Reset all", mouseX, mouseY);
        button(width / 2 + 40, "Done", mouseX, mouseY);
    }

    private void button(int x, String label, int mouseX, int mouseY) {
        int y = height / 2 + 8;
        boolean hover = mouseX >= x && mouseX < x + 68 && mouseY >= y && mouseY < y + 16;
        drawRect(x, y, x + 68, y + 16, hover ? Theme.ACCENT_DARK : Theme.PANEL);
        drawCenteredString(fontRendererObj, label, x + 34, y + 4, Theme.TEXT);
    }

    private void outline(int[] b, int color) {
        drawRect(b[0] - 1, b[1] - 1, b[0] + b[2] + 1, b[1], color);
        drawRect(b[0] - 1, b[1] + b[3], b[0] + b[2] + 1, b[1] + b[3] + 1, color);
        drawRect(b[0] - 1, b[1], b[0], b[1] + b[3], color);
        drawRect(b[0] + b[2], b[1], b[0] + b[2] + 1, b[1] + b[3], color);
    }

    private void resetPlacement(HudFeature hud) {
        hud.x.reset();
        hud.y.reset();
        hud.scale.reset();
        AstreaCore.get().config().markDirty();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        int y = height / 2 + 8;
        if (button == 0 && mouseY >= y && mouseY < y + 16) {
            int x = mouseX - (width / 2 - 104);
            if (x >= 0 && x < 68 && selected != null) {
                resetPlacement(selected);
                return;
            } else if (x >= 72 && x < 140) {
                for (Feature f : Features.REGISTRY.all()) {
                    if (f instanceof HudFeature) {
                        resetPlacement((HudFeature) f);
                    }
                }
                return;
            } else if (x >= 144 && x < 212) {
                mc.displayGuiScreen(null);
                return;
            }
        }
        for (Map.Entry<HudFeature, int[]> entry : boxes.entrySet()) {
            int[] b = entry.getValue();
            if (mouseX >= b[0] && mouseX < b[0] + b[2] && mouseY >= b[1] && mouseY < b[1] + b[3]) {
                selected = entry.getKey();
                if (button == 1) {
                    mc.displayGuiScreen(new AstreaGUI(selected));
                } else {
                    dragging = true;
                    grabX = mouseX - b[0];
                    grabY = mouseY - b[1];
                }
                return;
            }
        }
        selected = null;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        int[] b = boxes.get(selected);
        if (dragging && b != null) {
            selected.moveTo(mouseX - grabX, mouseY - grabY, width, height, b[2], b[3]);
            AstreaCore.get().config().markDirty();
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
        AstreaCore.get().config().saveIfDirty();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && selected != null) {
            selected.scale.set(selected.scale.get() + (wheel > 0 ? 0.1 : -0.1));
            AstreaCore.get().config().markDirty();
        }
    }

    @Override
    protected void keyTyped(char typed, int key) throws IOException {
        if (key == Keyboard.KEY_R && selected != null) {
            resetPlacement(selected);
        } else {
            super.keyTyped(typed, key);
        }
    }

    @Override
    public void onGuiClosed() {
        AstreaCore.get().config().saveIfDirty();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
