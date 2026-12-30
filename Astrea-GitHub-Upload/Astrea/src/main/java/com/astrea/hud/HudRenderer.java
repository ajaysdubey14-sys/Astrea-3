package com.astrea.hud;

import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import com.astrea.feature.Feature;
import com.astrea.feature.ReminderManager;
import com.astrea.gui.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiChat;
import org.lwjgl.input.Keyboard;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class HudRenderer {
    private static String toast;
    private static long toastUntil;
    private final Set<String> failed = new HashSet<String>();

    public static void toast(String message, double seconds) {
        toast = message;
        toastUntil = System.currentTimeMillis() + (long) (seconds * 1000);
    }

    public static void clearToast() {
        toast = null;
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        Theme.apply();
        Minecraft mc = Minecraft.getMinecraft();
        if (event.type != RenderGameOverlayEvent.ElementType.TEXT || mc.currentScreen instanceof HudEditor) {
            return;
        }
        ScaledResolution screen = new ScaledResolution(mc);
        for (Feature f : Features.REGISTRY.all()) {
            if (f instanceof HudFeature && f.enabled() && !failed.contains(f.id)) {
                try {
                    if ("timerHud".equals(f.id)) {
                        if (com.astrea.feature.TimerManager.hudLines(false).length == 0) continue;
                        if (Features.timerHideInTab != null && Features.timerHideInTab.value && Keyboard.isKeyDown(Keyboard.KEY_TAB)) continue;
                        if (Features.timerHideInChat != null && Features.timerHideInChat.value && mc.currentScreen instanceof GuiChat) continue;
                        if (Features.timerHideInMenus != null && Features.timerHideInMenus.value
                                && mc.currentScreen != null && !(mc.currentScreen instanceof GuiChat)) continue;
                        if (!com.astrea.compatibility.FakepixelDetector.onSkyblock()) continue;
                    }
                    if ("slayerHud".equals(f.id) && Features.slayerAreaOnly != null
                            && Features.slayerAreaOnly.value && !com.astrea.feature.SlayerTracker.isInSelectedSlayerArea()) {
                        continue;
                    }
                    draw((HudFeature) f, screen.getScaledWidth(), screen.getScaledHeight(), false);
                } catch (RuntimeException e) {
                    failed.add(f.id);
                    AstreaCore.get().error("HUD element " + f.id + " disabled for this session", e);
                }
            }
        }
        ReminderManager.render(screen.getScaledWidth(), screen.getScaledHeight());\n        if (toast != null && System.currentTimeMillis() < toastUntil) {
            int w = mc.fontRendererObj.getStringWidth(toast) + 16;
            int left = screen.getScaledWidth() - w - 6;
            Gui.drawRect(left, 6, left + w, 26, Theme.BACKGROUND);
            Gui.drawRect(left, 6, left + 2, 26, Theme.ACCENT);
            mc.fontRendererObj.drawStringWithShadow(toast, left + 8, 12, Theme.TEXT);
        }
    }

    /** Draws one element and returns {left, top, width, height} in screen pixels. */
    static int[] draw(HudFeature hud, int screenWidth, int screenHeight, boolean preview) {
        List<String> lines = hud.content.lines(preview);
        if (lines.isEmpty()) {
            return null;
        }
        FontRenderer font = Minecraft.getMinecraft().fontRendererObj;
        int inner = 0;
        for (String line : lines) {
            inner = Math.max(inner, font.getStringWidth(line));
        }
        float globalScale = Features.globalHudSize == null ? 1.0F
                : new float[]{0.65F, 0.82F, 1.0F, 1.2F, 1.4F}[
                        Math.max(0, Math.min(4, Features.globalHudSize.index))];
        float scale = (float) hud.scale.get() * globalScale;
        int w = inner + 8;
        int h = lines.size() * 10 + 6;
        int realW = Math.round(w * scale);
        int realH = Math.round(h * scale);
        int left = hud.left(screenWidth, realW);
        int top = hud.top(screenHeight, realH);

        GlStateManager.pushMatrix();
        GlStateManager.translate(left, top, 0);
        GlStateManager.scale(scale, scale, 1);
        int alpha = (int) Math.round(hud.opacity.get() * 255);
        if (alpha > 0) {
            Gui.drawRect(0, 0, w, h, alpha << 24 | hud.background.rgb());
        }
        if (hud.border.value) {
            Gui.drawRect(0, 0, w, 1, Theme.ACCENT);
            Gui.drawRect(0, h - 1, w, h, Theme.ACCENT);
            Gui.drawRect(0, 0, 1, h, Theme.ACCENT);
            Gui.drawRect(w - 1, 0, w, h, Theme.ACCENT);
        }
        for (int i = 0; i < lines.size(); i++) {
            int free = inner - font.getStringWidth(lines.get(i));
            int x = 4 + free * hud.align.index / 2;
            font.drawString(lines.get(i), x, 4 + i * 10, 0xFF000000 | hud.textColor.rgb(), hud.shadow.value);
        }
        GlStateManager.popMatrix();
        return new int[]{left, top, realW, realH};
    }
}
