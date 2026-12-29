package com.astrea.gui;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import org.lwjgl.input.Keyboard;
import java.io.IOException;

/** First screen shown by /astrea. */
public class AstreaLauncher extends GuiScreen {
    private int left, top, right, bottom;
    @Override public void initGui() {
        int w = Math.min(width - 40, 390), h = 190;
        left = (width - w) / 2; top = (height - h) / 2; right = left + w; bottom = top + h;
    }
    @Override public void drawScreen(int mx, int my, float partialTicks) {
        Theme.apply(); drawDefaultBackground();
        drawRect(left - 1, top - 1, right + 1, bottom + 1, 0xFF08070D);
        drawRect(left, top, right, bottom, Theme.BACKGROUND);
        drawRect(left, top, right, top + 2, Theme.ACCENT);
        drawString(fontRendererObj, "ASTREA", left + 18, top + 16, Theme.HIGHLIGHT);
        drawString(fontRendererObj, "Choose what you want to open", left + 18, top + 31, Theme.TEXT_DIM);
        drawCard(left + 18, top + 58, (right-left-48)/2, 82, "CONFIG", "Features, HUDs and settings", mx, my);
        drawCard(left + 30 + (right-left-48)/2, top + 58, (right-left-48)/2, 82, "CAPES", "Custom cape section", mx, my);
        drawString(fontRendererObj, "ESC to close  •  Right Shift opens Config directly", left + 18, bottom - 18, Theme.TEXT_DIM);
        super.drawScreen(mx, my, partialTicks);
    }
    private void drawCard(int x, int y, int w, int h, String title, String desc, int mx, int my) {
        boolean hover = mx >= x && mx < x+w && my >= y && my < y+h;
        drawRect(x, y, x+w, y+h, hover ? 0xFF302A43 : Theme.PANEL);
        drawRect(x, y, x+w, y+1, hover ? Theme.ACCENT : 0xFF383244);
        drawCenteredString(fontRendererObj, title, x+w/2, y+25, Theme.HIGHLIGHT);
        drawCenteredString(fontRendererObj, desc, x+w/2, y+43, Theme.TEXT_DIM);
    }
    @Override protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        int half = (right-left-48)/2, y = top+58;
        if (mx >= left+18 && mx < left+18+half && my >= y && my < y+82) mc.displayGuiScreen(new AstreaGUI());
        else if (mx >= left+30+half && mx < left+30+half*2 && my >= y && my < y+82) mc.displayGuiScreen(new AstreaGUI(com.astrea.feature.Category.CAPES));
    }
    @Override protected void keyTyped(char c, int key) throws IOException { if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(null); else super.keyTyped(c,key); }
    @Override public boolean doesGuiPauseGame() { return false; }
}
