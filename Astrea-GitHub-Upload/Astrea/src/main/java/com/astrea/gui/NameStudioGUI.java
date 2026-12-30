package com.astrea.gui;

import com.astrea.feature.NameStudio;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatAllowedCharacters;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Compact NEU/SkyHanni-inspired editor using Astrea's shared palette. */
public class NameStudioGUI extends GuiScreen {
    private final ItemStack stack;
    private final int slot;
    private boolean individual;
    private String name = "";
    private boolean typing;
    private int left, top, right, bottom;

    public NameStudioGUI(ItemStack stack, int slot) {
        this.stack = stack.copy();
        this.slot = slot;
        String saved = NameStudio.getItemName(stack, slot);
        if (saved != null) {
            individual = true;
            name = saved;
        } else {
            saved = NameStudio.getTypeName(stack);
            if (saved != null) name = saved;
        }
    }

    @Override
    public void initGui() {
        left = (width - 300) / 2;
        top = (height - 240) / 2;
        right = left + 300;
        bottom = top + 240;
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Theme.apply();
        drawDefaultBackground();
        drawRect(left - 1, top - 1, right + 1, bottom + 1, 0xFF08070D);
        drawRect(left, top, right, bottom, Theme.BACKGROUND);
        drawRect(left, top, right, top + 2, Theme.ACCENT);
        drawString(fontRendererObj, "NAME STUDIO", left + 14, top + 12, Theme.HIGHLIGHT);
        drawString(fontRendererObj, "LOCAL ITEM CUSTOMISATION", left + 14, top + 25, Theme.TEXT_DIM);

        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, left + 16, top + 48);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        String preview = name.isEmpty() ? stack.getDisplayName() : name;
        drawString(fontRendererObj, fontRendererObj.trimStringToWidth(preview, 220),
                left + 42, top + 53, Theme.TEXT);
        drawString(fontRendererObj, "Choose what this rename applies to", left + 14, top + 82, Theme.TEXT_DIM);

        drawToggle(left + 14, top + 99, "Item type", NameStudio.isTypeEnabled(), mouseX, mouseY);
        drawToggle(left + 154, top + 99, "Individual item", NameStudio.isItemEnabled(), mouseX, mouseY);
        drawString(fontRendererObj, "Editing: " + (individual ? "Individual item" : "Item type"),
                left + 14, top + 124, Theme.ACCENT);

        drawRect(left + 14, top + 140, right - 14, top + 161, typing ? 0xFF29243A : Theme.PANEL);
        drawString(fontRendererObj, name + (typing ? "_" : ""), left + 20, top + 147, Theme.TEXT);
        drawString(fontRendererObj, "Vanilla colours and formatting · no gradients", left + 14, top + 169, Theme.TEXT_DIM);

        String[] codes = {"§f", "§c", "§6", "§e", "§a", "§b", "§9", "§d", "§l", "§o", "§n", "§r"};
        String[] labels = {"White", "Red", "Gold", "Yellow", "Green", "Aqua", "Blue", "Pink", "Bold", "Italic", "Under", "Reset"};
        for (int i = 0; i < codes.length; i++) {
            int col = i % 6, row = i / 6;
            int x = left + 14 + col * 45, y = top + 185 + row * 16;
            drawRect(x, y, x + 41, y + 13, mouseX >= x && mouseX <= x + 41 && mouseY >= y && mouseY <= y + 13
                    ? Theme.ACCENT_DARK : Theme.PANEL);
            drawCenteredString(fontRendererObj, labels[i], x + 20, y + 3, Theme.TEXT);
        }
        drawButton(left + 14, bottom - 19, 76, "Apply", mouseX, mouseY);
        drawButton(left + 96, bottom - 19, 76, "Clear", mouseX, mouseY);
        drawButton(right - 90, bottom - 19, 76, "Close", mouseX, mouseY);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawToggle(int x, int y, String label, boolean enabled, int mx, int my) {
        drawRect(x, y, x + 132, y + 19, mx >= x && mx <= x + 132 && my >= y && my <= y + 19
                ? Theme.ACCENT_DARK : Theme.PANEL);
        drawString(fontRendererObj, label, x + 6, y + 6, Theme.TEXT);
        drawString(fontRendererObj, enabled ? "ON" : "OFF", x + 105, y + 6,
                enabled ? Theme.SUCCESS : Theme.TEXT_DIM);
    }

    private void drawButton(int x, int y, int w, String label, int mx, int my) {
        drawRect(x, y, x + w, y + 14, mx >= x && mx <= x + w && my >= y && my <= y + 14
                ? Theme.ACCENT_DARK : Theme.PANEL);
        drawCenteredString(fontRendererObj, label, x + w / 2, y + 3, Theme.TEXT);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        if (my >= top + 99 && my <= top + 118) {
            if (mx >= left + 14 && mx <= left + 146) NameStudio.setTypeEnabled(!NameStudio.isTypeEnabled());
            else if (mx >= left + 154 && mx <= left + 286) NameStudio.setItemEnabled(!NameStudio.isItemEnabled());
        } else if (my >= top + 140 && my <= top + 161 && mx >= left + 14 && mx <= right - 14) {
            typing = true;
        } else if (my >= top + 185 && my <= top + 214) {
            int col = (mx - left - 14) / 45;
            int row = (my - top - 185) / 16;
            int index = row * 6 + col;
            String[] codes = {"§f", "§c", "§6", "§e", "§a", "§b", "§9", "§d", "§l", "§o", "§n", "§r"};
            if (col >= 0 && col < 6 && row >= 0 && row < 2 && index < codes.length) name += codes[index];
            typing = true;
        } else if (my >= bottom - 20 && my <= bottom - 4) {
            if (mx >= left + 14 && mx <= left + 90) {
                if (individual) NameStudio.setItemName(stack, slot, name);
                else NameStudio.setTypeName(stack, name);
                mc.displayGuiScreen(null);
            } else if (mx >= left + 96 && mx <= left + 172) {
                if (individual) NameStudio.setItemName(stack, slot, "");
                else NameStudio.setTypeName(stack, "");
                name = "";
            } else if (mx >= right - 90 && mx <= right - 14) {
                mc.displayGuiScreen(null);
            }
        } else if (my >= top + 124 && my <= top + 137) {
            individual = !individual;
            String saved = individual ? NameStudio.getItemName(stack, slot) : NameStudio.getTypeName(stack);
            name = saved == null ? "" : saved;
        } else {
            typing = false;
        }
    }

    @Override
    protected void keyTyped(char typed, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(null);
            return;
        }
        if (!typing) {
            super.keyTyped(typed, key);
            return;
        }
        if (key == Keyboard.KEY_BACK) {
            if (!name.isEmpty()) name = name.substring(0, name.length() - 1);
        } else if (ChatAllowedCharacters.isAllowedCharacter(typed) && name.length() < 64) {
            name += typed;
        }
    }

    @Override
    public void onGuiClosed() { Keyboard.enableRepeatEvents(false); }

    @Override
    public boolean doesGuiPauseGame() { return false; }
}
