package com.astrea.gui;

import com.astrea.Astrea;
import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import com.astrea.feature.ActivityLog;
import com.astrea.feature.Category;
import com.astrea.feature.Feature;
import com.astrea.feature.Setting;
import com.astrea.hud.HudEditor;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class AstreaGUI extends GuiScreen {
    private static final ResourceLocation LOGO = new ResourceLocation(Astrea.MODID, "logo.png");
    private static final ResourceLocation MARIN_CAPE = new ResourceLocation(Astrea.MODID, "textures/capes/marin.png");
    private static final ResourceLocation REZE_CAPE = new ResourceLocation(Astrea.MODID, "textures/capes/reze.png");
    private static int selectedCape = 0;
    private static final String[] SWATCHES = {"FFFFFF", "A78BFA", "69D9A5", "F3C969", "F17486", "111019"};
    private static final int ROW = 22;

    private interface Action {
        void run(int mouseX);
    }

    private static final class Hit {
        final int x, y, w, h;
        final Action action;

        Hit(int x, int y, int w, int h, Action action) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.action = action;
        }

        boolean contains(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Hit> hits = new ArrayList<Hit>();
    private Category category = Category.HOME;
    private Feature open;
    private String search = "";
    private boolean searching;
    private Setting.Text editing;
    private Setting.Color colorWheel;
    private Setting.Slider sliding;
    private int sliderX;
    private int sliderW;
    private int scroll;
    private int maxScroll;
    private String tooltip;
    private long openedAt;
    private int left, top, right, bottom;

    public AstreaGUI() {
    }

    public AstreaGUI(Category category) {
        this.category = category;
    }

    public AstreaGUI(Feature feature) {
        this.category = feature.category;
        this.open = feature;
    }

    @Override
    public void initGui() {
        int w = Math.min(width - 28, 560);
        int h = Math.min(height - 28, 350);
        left = (width - w) / 2;
        top = (height - h) / 2;
        right = left + w;
        bottom = top + h;
        openedAt = System.currentTimeMillis();
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Theme.apply();
        hits.clear();
        tooltip = null;
        drawDefaultBackground();
        drawRect(left - 1, top - 1, right + 1, bottom + 1, 0xFF08070D);
        drawRect(left, top, right, bottom, Theme.BACKGROUND);
        drawRect(left, top, left + 116, bottom, Theme.PANEL);
        drawRect(left, top, right, top + 2, Theme.ACCENT);
        drawString(fontRendererObj, "ASTREA", left + 12, top + 10, Theme.HIGHLIGHT);
        drawString(fontRendererObj, "SKYBLOCK CLIENT", left + 12, top + 20, Theme.TEXT_DIM);
        drawRect(left + 12, top + 34, left + 104, top + 35, 0xFF302B3D);
        drawSidebar(mouseX, mouseY);
        drawSearch(mouseX, mouseY);

        int slide = (int) Math.max(0, 5 - (System.currentTimeMillis() - openedAt) / 20);
        int x = left + 128 + slide;
        int w = right - 12 - x;
        int y = top + 42;
        drawString(fontRendererObj, search.isEmpty() ? category.title.toUpperCase() : "SEARCH RESULTS",
                x + 1, top + 32, Theme.HIGHLIGHT);
        if (!search.isEmpty()) {
            drawList(searchableFeatures(search), "No features match your search.", x, y, w, mouseX, mouseY);
        } else if (open != null) {
            drawFeature(x, y, w, mouseX, mouseY);
        } else if (category == Category.HOME) {
            drawHome(x, y, w, mouseX, mouseY);
        } else if (category == Category.ABOUT) {
            drawAbout(x, y, w);
        } else if (category == Category.TIMERS) {
            drawTimers(x, y, w, mouseX, mouseY);
        } else if (category == Category.CAPES) {
            drawCapes(x, y, w);
        } else {
            drawList(featuresForCategory(category), "No features here yet. They arrive in a later phase.",
                    x, y, w, mouseX, mouseY);
        }
        if (colorWheel != null) drawColorWheel();
        if (tooltip != null) {
            drawHoveringText(fontRendererObj.listFormattedStringToWidth(tooltip, 160), mouseX, mouseY);
            GlStateManager.disableLighting();
        }
    }

    private void drawSidebar(int mouseX, int mouseY) {
        Category[] nav = {Category.HOME, Category.GENERAL, Category.SLAYER, Category.TIMERS, Category.CAPES,
                Category.HUD_EDITOR, Category.NOTIFICATIONS, Category.PERFORMANCE, Category.ABOUT};
        int step = Math.min(27, Math.max(22, (bottom - top - 48) / nav.length));
        int y = top + 42;
        for (final Category c : nav) {
            boolean active = c == category && search.isEmpty();
            Hit hit = new Hit(left, y, 104, step, new Action() {
                public void run(int mx) {
                    if (c == Category.HUD_EDITOR) {
                        mc.displayGuiScreen(new HudEditor());
                    } else {
                        show(c, null);
                    }
                }
            });
            hits.add(hit);
            if (active || hit.contains(mouseX, mouseY)) {
                drawRect(left + 7, y + 1, left + 109, y + step - 2,
                        active ? 0x503F326B : 0x252C273A);
            }
            if (active) {
                drawRect(left + 7, y + 5, left + 9, y + step - 6, Theme.ACCENT);
            }
            icon(icon(c), left + 14, y + (step - 10) / 2);
            drawString(fontRendererObj, c.title, left + 31, y + (step - 8) / 2,
                    active ? Theme.TEXT : Theme.TEXT_DIM);
            y += step;
        }
    }

    private List<Feature> searchableFeatures(String query) {
        List<Feature> visible = new ArrayList<Feature>();
        for (Feature feature : Features.REGISTRY.search(query)) {
            if (!isDungeonFeature(feature.category)) visible.add(feature);
        }
        return visible;
    }

    private boolean isDungeonFeature(Category c) {
        return c == Category.DUNGEONS || c == Category.MAP || c == Category.SECRETS
                || c == Category.PUZZLES || c == Category.ESP;
    }

    private List<Feature> featuresForCategory(Category selected) {
        if (selected != Category.DUNGEONS) return Features.REGISTRY.in(selected);
        List<Feature> grouped = new ArrayList<Feature>();
        grouped.addAll(Features.REGISTRY.in(Category.DUNGEONS));
        grouped.addAll(Features.REGISTRY.in(Category.MAP));
        grouped.addAll(Features.REGISTRY.in(Category.SECRETS));
        grouped.addAll(Features.REGISTRY.in(Category.PUZZLES));
        grouped.addAll(Features.REGISTRY.in(Category.ESP));
        return grouped;
    }

    private Item icon(Category c) {
        switch (c) {
            case HOME: return Items.nether_star;
            case GENERAL: return Items.redstone;
            case SLAYER: return Items.diamond_sword;
            case TIMERS: return Items.clock;
            case CAPES: return Items.banner;
            case DUNGEONS: return Items.skull;
            case MAP: return Items.filled_map;
            case SECRETS: return Item.getItemFromBlock(Blocks.chest);
            case PUZZLES: return Item.getItemFromBlock(Blocks.redstone_torch);
            case ESP: return Items.ender_eye;
            case HUD_EDITOR: return Items.item_frame;
            case NOTIFICATIONS: return Items.paper;
            case PERFORMANCE: return Items.clock;
            default: return Items.book;
        }
    }

    private void icon(Item item, int x, int y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(0.625F, 0.625F, 1F);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(new ItemStack(item), 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.disableLighting();
    }

    private void drawSearch(int mouseX, int mouseY) {
        int w = 150;
        int x = right - w - 12;
        int y = top + 8;
        drawRect(x, y, x + w, y + 18, searching ? 0xFF2A2640 : 0xFF211E2C);
        drawRect(x, y, x + w, y + 1, searching ? Theme.ACCENT : 0xFF383244);
        String text = search.isEmpty() && !searching ? "Search features..." : search + (searching ? "_" : "");
        drawString(fontRendererObj, text, x + 7, y + 5, search.isEmpty() ? Theme.TEXT_DIM : Theme.TEXT);
        hits.add(new Hit(x, y, w, 15, new Action() {
            public void run(int mx) {
                searching = true;
            }
        }));
    }

    private void drawList(List<Feature> features, String empty, int x, int y, int w, int mouseX, int mouseY) {
        if (features.isEmpty()) {
            fontRendererObj.drawSplitString(empty, x, y + 4, w, Theme.TEXT_DIM);
            if (category == Category.DUNGEONS) {
                drawString(fontRendererObj, "MAP  /  SECRETS  /  PUZZLES  /  ESP", x, y + 34, Theme.ACCENT);
                drawString(fontRendererObj, "Dungeon modules will appear here as they are added.", x, y + 47, Theme.TEXT_DIM);
            }
            return;
        }
        int visible = (bottom - 4 - y) / ROW;
        maxScroll = Math.max(0, features.size() - visible);
        scroll = Math.min(scroll, maxScroll);
        for (int i = scroll; i < features.size() && i < scroll + visible; i++) {
            final Feature f = features.get(i);
            if (i == scroll || !f.section.equals(features.get(i - 1).section)) {
                if (!f.section.isEmpty()) {
                    drawString(fontRendererObj, f.section.toUpperCase(), x + 3, y + 1, Theme.ACCENT);
                    y += 10;
                }
            }
            Hit row = new Hit(x, y, w, ROW - 2, new Action() {
                public void run(int mx) {
                    show(category == Category.DUNGEONS ? Category.DUNGEONS : f.category, f);
                }
            });
            drawRect(x, y, x + w, y + ROW - 2,
                    row.contains(mouseX, mouseY) ? 0xFF252232 : Theme.PANEL);
            drawRect(x, y + ROW - 3, x + w, y + ROW - 2, 0xFF292635);
            drawString(fontRendererObj, f.name, x + 9, y + 6, Theme.TEXT);
            if (f.toggleable) {
                drawSwitch(f.enabled(), x + w - 31, y + 5);
                hits.add(new Hit(x + w - 33, y + 4, 25, 13, new Action() {
                    public void run(int mx) {
                        toggle(f);
                    }
                }));
            } else {
                drawString(fontRendererObj, "›", x + w - 10, y + 6, Theme.TEXT_DIM);
            }
            hits.add(row);
            if (row.contains(mouseX, mouseY)) {
                tooltip = f.description;
            }
            y += ROW;
        }
    }

    private void drawSwitch(boolean on, int x, int y) {
        drawRect(x, y, x + 22, y + 11, on ? Theme.ACCENT_DARK : 0xFF393545);
        int knob = on ? x + 12 : x + 1;
        drawRect(knob, y + 1, knob + 9, y + 10, on ? Theme.HIGHLIGHT : 0xFFB5B1C0);
    }

    private void drawFeature(int x, int y, int w, int mouseX, int mouseY) {
        button(x, y, 40, "< Back", mouseX, mouseY, new Action() {
            public void run(int mx) {
                show(category, null);
            }
        });
        button(x + w - 40, y, 40, "Reset", mouseX, mouseY, new Action() {
            public void run(int mx) {
                open.reset();
                changed();
            }
        });
        drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(open.name, w - 88), x + w / 2, y + 3, Theme.HIGHLIGHT);
        y += 18;
        List<Setting> settings = open.settings();
        boolean narrow = w < 230;
        int rowHeight = narrow ? 32 : ROW;
        int available = bottom - 4 - y;
        int visibleSettings = Math.max(1, available / (rowHeight + 10));
        maxScroll = Math.max(0, settings.size() - visibleSettings);
        scroll = Math.min(scroll, maxScroll);

        if (open.toggleable) {
            drawRect(x, y, x + w, y + rowHeight - 2, Theme.PANEL);
            drawString(fontRendererObj, "Enabled", x + 6, y + 6, Theme.TEXT);
            drawSwitch(open.enabled(), x + w - 26, y + 5);
            Hit hit = new Hit(x, y, w, rowHeight - 2, new Action() {
                public void run(int mx) {
                    toggle(open);
                }
            });
            hits.add(hit);
            if (hit.contains(mouseX, mouseY)) tooltip = open.description;
            y += rowHeight;
        }

        String previousSection = null;
        for (int i = scroll; i < settings.size() && y + rowHeight <= bottom - 4; i++) {
            final Setting setting = settings.get(i);
            if (!setting.section.equals(previousSection)) {
                if (!setting.section.isEmpty()) {
                    if (y + 10 + rowHeight > bottom - 4) break;
                    drawString(fontRendererObj, setting.section.toUpperCase(), x + 3, y + 1, Theme.ACCENT);
                    y += 10;
                }
                previousSection = setting.section;
            }
            if (y + rowHeight > bottom - 4) break;
            drawRect(x, y, x + w, y + rowHeight - 2, Theme.PANEL);
            drawSetting(setting, x, y, w, narrow, mouseX, mouseY);
            y += rowHeight;
        }
    }

    private void drawSetting(final Setting s, int x, int y, int w, boolean narrow, int mouseX, int mouseY) {
        drawString(fontRendererObj, s.name, x + 6, y + (narrow ? 3 : 6), Theme.TEXT);
        if (mouseX >= x && mouseX < x + w / 2 && mouseY >= y && mouseY < y + (narrow ? 12 : ROW - 2)) {
            tooltip = s.description;
        }
        if (narrow) {
            y += 11; // controls go on a second line so they never cover the name
        }
        final int cx = x + w - 112;
        if (s instanceof Setting.Toggle) {
            drawSwitch(((Setting.Toggle) s).value, x + w - 26, y + 5);
            hits.add(new Hit(x + w - 26, y + 5, 20, 10, new Action() {
                public void run(int mx) {
                    ((Setting.Toggle) s).value = !((Setting.Toggle) s).value;
                    changed();
                }
            }));
        } else if (s instanceof Setting.Slider) {
            final Setting.Slider slider = (Setting.Slider) s;
            int fill = (int) ((slider.get() - slider.min) / (slider.max - slider.min) * 70);
            drawRect(cx, y + 9, cx + 70, y + 11, 0xFF3A3750);
            drawRect(cx, y + 9, cx + fill, y + 11, Theme.ACCENT);
            drawRect(cx + fill - 2, y + 6, cx + fill + 2, y + 14, Theme.TEXT);
            drawString(fontRendererObj, String.valueOf(slider.get()), cx + 76, y + 6, Theme.TEXT_DIM);
            hits.add(new Hit(cx - 2, y + 3, 74, 14, new Action() {
                public void run(int mx) {
                    sliding = slider;
                    sliderX = cx;
                    sliderW = 70;
                    slide(mx);
                }
            }));
        } else if (s instanceof Setting.Choice) {
            final Setting.Choice choice = (Setting.Choice) s;
            button(cx + 30, y + 3, 76, choice.get(), mouseX, mouseY, new Action() {
                public void run(int mx) {
                    choice.next();
                    changed();
                }
            });
        } else if (s instanceof Setting.Text) {
            final Setting.Text text = (Setting.Text) s;
            boolean color = s instanceof Setting.Color;
            int boxX = color ? cx + 56 : cx;
            int boxW = color ? 50 : 106;
            drawRect(boxX, y + 3, boxX + boxW, y + 17, editing == s ? 0xFF2A2640 : Theme.BACKGROUND);
            String shown = text.value + (editing == s ? "_" : "");
            while (fontRendererObj.getStringWidth(shown) > boxW - 6) {
                shown = shown.substring(1);
            }
            drawString(fontRendererObj, shown, boxX + 3, y + 6, Theme.TEXT);
            hits.add(new Hit(boxX, y + 3, boxW, 14, new Action() {
                public void run(int mx) {
                    editing = text;
                }
            }));
            if (color) {
                button(cx - 4, y + 3, 50, "Colour wheel", mouseX, mouseY, new Action() {
                    public void run(int mx) { colorWheel = (Setting.Color) text; }
                });
            }
        }
    }

    private void drawColorWheel() {
        int cx = width / 2;
        int cy = height / 2;
        drawRect(cx - 62, cy - 58, cx + 62, cy + 58, 0xF0181524);
        drawRect(cx - 62, cy - 58, cx + 62, cy - 56, Theme.ACCENT);
        drawCenteredString(fontRendererObj, "Choose colour", cx, cy - 48, Theme.TEXT);
        for (int i = 0; i < 24; i++) {
            float hue = i / 24.0F;
            int rgb = java.awt.Color.HSBtoRGB(hue, 0.9F, 1.0F) & 0xFFFFFF;
            double angle = Math.PI * 2.0 * i / 24.0 - Math.PI / 2.0;
            int x = cx + (int) Math.round(Math.cos(angle) * 34) - 5;
            int y = cy + (int) Math.round(Math.sin(angle) * 25) - 5;
            drawRect(x, y, x + 10, y + 10, 0xFF000000 | rgb);
        }
        drawCenteredString(fontRendererObj, colorWheel.value, cx, cy + 40, Theme.HIGHLIGHT);
        drawCenteredString(fontRendererObj, "Click a colour or outside to close", cx, cy + 50, Theme.TEXT_DIM);
    }

    private void drawHome(int x, int y, int w, int mouseX, int mouseY) {
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableBlend();
        mc.getTextureManager().bindTexture(LOGO);
        drawModalRectWithCustomSizedTexture(x, y, 0, 0, 32, 32, 32, 32);
        GlStateManager.disableBlend();
        drawString(fontRendererObj, "Astrea v" + Astrea.VERSION, x + 40, y + 4, Theme.HIGHLIGHT);
        drawString(fontRendererObj, "Minecraft 1.8.9", x + 40, y + 16, Theme.TEXT_DIM);
        y += 40;
        status("Fakepixel", FakepixelDetector.onFakepixel(), x, y, w);
        status("SkyBlock", FakepixelDetector.onSkyblock(), x, y + 12, w);
        drawString(fontRendererObj, "Enabled features: " + Features.REGISTRY.enabledCount(), x, y + 24, Theme.TEXT);
        button(x, y + 38, w / 2 - 3, "Slayer", mouseX, mouseY, new Action() {
            public void run(int mx) {
                show(Category.SLAYER, null);
            }
        });
        button(x + w / 2 + 3, y + 38, w / 2 - 3, "Timers", mouseX, mouseY, new Action() {
            public void run(int mx) {
                show(Category.TIMERS, null);
            }
        });
        y += 60;
        drawString(fontRendererObj, "Recent activity", x, y, Theme.ACCENT);
        for (String entry : ActivityLog.entries()) {
            y += 11;
            if (y > bottom - 12) {
                break;
            }
            drawString(fontRendererObj, fontRendererObj.trimStringToWidth(entry, w), x, y, Theme.TEXT_DIM);
        }
    }

    private void status(String label, boolean detected, int x, int y, int w) {
        drawString(fontRendererObj, label, x, y, Theme.TEXT);
        drawString(fontRendererObj, detected ? "detected" : "not detected", x + w - 72, y,
                detected ? Theme.SUCCESS : Theme.WARNING);
    }

    private void drawTimers(int x, int y, int w, int mouseX, int mouseY) {
        drawString(fontRendererObj, "TIMER MANAGER", x + 2, y + 2, Theme.ACCENT);
        drawString(fontRendererObj, "Up to 5 timers · stopped timers stay available", x + 2, y + 13, Theme.TEXT_DIM);
        int rowY = y + 30;
        for (int slot = 1; slot <= 5; slot++) {
            final int number = slot;
            boolean exists = com.astrea.feature.TimerManager.exists(slot);
            boolean running = com.astrea.feature.TimerManager.isRunning(slot);
            String label = exists ? com.astrea.feature.TimerManager.name(slot) : "Empty slot";
            String elapsed = exists ? com.astrea.feature.TimerManager.elapsed(slot) : "--:--";
            drawRect(x, rowY, x + w, rowY + 27, Theme.PANEL);
            drawString(fontRendererObj, number + ". " + fontRendererObj.trimStringToWidth(label, 82),
                    x + 5, rowY + 4, Theme.TEXT);
            drawString(fontRendererObj, elapsed + (running ? "  RUNNING" : exists ? "  STOPPED" : ""),
                    x + 5, rowY + 15, running ? Theme.SUCCESS : Theme.TEXT_DIM);
            int bx = x + w - 190;
            if (!exists) {
                button(bx, rowY + 6, 43, "Start", mouseX, mouseY, new Action() {
                    public void run(int mx) {
                        if (com.astrea.compatibility.FakepixelDetector.onSkyblock()) com.astrea.feature.TimerManager.start("Timer " + number);
                        else net.minecraft.client.Minecraft.getMinecraft().thePlayer.addChatMessage(
                                new net.minecraft.util.ChatComponentText("§cTimers can only be started in SkyBlock"));
                    }
                });
            } else {
                button(bx, rowY + 6, 43, running ? "Pause" : "Resume", mouseX, mouseY, new Action() {
                    public void run(int mx) { if (running) com.astrea.feature.TimerManager.stop(number); else com.astrea.feature.TimerManager.start(number); }
                });
                button(bx + 46, rowY + 6, 43, "Restart", mouseX, mouseY, new Action() {
                    public void run(int mx) { com.astrea.feature.TimerManager.restart(number); }
                });
                button(bx + 92, rowY + 6, 43, "Reset", mouseX, mouseY, new Action() {
                    public void run(int mx) { com.astrea.feature.TimerManager.reset(number); }
                });
            }
            rowY += 31;
        }
        button(x, rowY + 2, 90, "Stop all", mouseX, mouseY, new Action() {
            public void run(int mx) { com.astrea.feature.TimerManager.stopAll(); }
        });
        button(x + 96, rowY + 2, 90, "Restart all", mouseX, mouseY, new Action() {
            public void run(int mx) { for (int i = 1; i <= 5; i++) com.astrea.feature.TimerManager.restart(i); }
        });
    }

    private void drawCapes(int x, int y, int w) {
        drawString(fontRendererObj, "ASTREA CAPE COLLECTION", x + 2, y + 2, Theme.ACCENT);
        drawString(fontRendererObj, "Original designs · preview gallery", x + 2, y + 14, Theme.TEXT_DIM);
        y += 31;

        int gap = 10;
        int cardW = (w - gap) / 2;
        int cardH = Math.min(190, bottom - y - 42);
        cardH = Math.max(150, cardH);
        drawCapeCard(x, y, cardW, cardH, MARIN_CAPE, "MARIN", "Pink · bow · sakura",
                selectedCape == 1, 1);
        drawCapeCard(x + cardW + gap, y, cardW, cardH, REZE_CAPE, "REZE", "Midnight · lily · violet",
                selectedCape == 2, 2);

        y += cardH + 10;
        drawString(fontRendererObj, selectedCape == 1 ? "Selected: Marin" :
                selectedCape == 2 ? "Selected: Reze" : "Select a cape to preview its details",
                x + 2, y, Theme.HIGHLIGHT);
        y += 14;
        fontRendererObj.drawSplitString(
                "Preview only for now — wearing capes and sharing them between ASTREA users are not connected yet.",
                x + 2, y, w - 4, Theme.TEXT_DIM);
    }

    private void drawCapeCard(int x, int y, int w, int h, ResourceLocation texture,
                              String name, String subtitle, boolean selected, final int capeId) {
        drawRect(x, y, x + w, y + h, selected ? 0xFF302840 : Theme.PANEL);
        drawRect(x, y, x + w, y + 2, selected ? Theme.ACCENT : 0xFF393344);
        int imageW = Math.min(64, w - 16);
        int imageH = Math.min(128, h - 38);
        int imageX = x + (w - imageW) / 2;
        int imageY = y + 8;
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.enableBlend();
        mc.getTextureManager().bindTexture(texture);
        drawModalRectWithCustomSizedTexture(imageX, imageY, 0, 0, imageW, imageH, 64, 128);
        GlStateManager.disableBlend();
        drawCenteredString(fontRendererObj, name, x + w / 2, y + h - 24, Theme.HIGHLIGHT);
        drawCenteredString(fontRendererObj, subtitle, x + w / 2, y + h - 13, Theme.TEXT_DIM);
        if (selected) drawRect(x + 5, y + 5, x + 7, y + h - 5, Theme.ACCENT);
        hits.add(new Hit(x, y, w, h, new Action() {
            public void run(int mx) { selectedCape = capeId; com.astrea.capes.CapeRenderer.setSelectedCape(capeId); }
        }));
    }

    private void drawAbout(int x, int y, int w) {
        drawString(fontRendererObj, "ASTREA  /  ABOUT", x + 2, y + 2, Theme.ACCENT);
        drawString(fontRendererObj, "v" + Astrea.VERSION + "  •  Forge 1.8.9", x + 2, y + 14, Theme.TEXT_DIM);
        y += 30;

        drawString(fontRendererObj, "BUILT FOR THE GRIND. DESIGNED BEYOND IT.", x + 2, y, Theme.HIGHLIGHT);
        y += 13;
        fontRendererObj.drawSplitString(
                "ASTREA is a feature-rich quality-of-life mod made for Fakepixel SkyBlock. "
                + "It brings useful tools into one clean, configurable interface instead of making "
                + "you juggle a pile of separate overlays and commands.",
                x + 2, y, w - 4, Theme.TEXT);
        y += 48;

        drawString(fontRendererObj, "WHAT'S INSIDE", x + 2, y, Theme.ACCENT);
        y += 12;
        fontRendererObj.drawSplitString(
                "Slayer tracking and HUDs, multi-timers, draggable HUD elements, global sizing, "
                + "colour and opacity controls, notifications, and more features as ASTREA grows. "
                + "The Dungeons systems are being kept in the project while their player-facing "
                + "section is temporarily hidden.",
                x + 2, y, w - 4, Theme.TEXT);
        y += 48;

        drawString(fontRendererObj, "THE DEVELOPER", x + 2, y, Theme.ACCENT);
        y += 12;
        fontRendererObj.drawSplitString(
                "Created and developed by Tsundere (aayush2421).",
                x + 2, y, w - 4, Theme.TEXT);
        y += 27;

        fontRendererObj.drawSplitString(
                "And no, I didn't spend all this time polishing it just to hear you call it mid. "
                + "So use the settings, explore the features, and enjoy it... b-baka.",
                x + 2, y, w - 4, Theme.HIGHLIGHT);
    }

    private void button(int x, int y, int w, String label, int mouseX, int mouseY, Action action) {
        Hit hit = new Hit(x, y, w, 14, action);
        hits.add(hit);
        drawRect(x, y, x + w, y + 14, hit.contains(mouseX, mouseY) ? Theme.ACCENT_DARK : 0xFF2A2640);
        drawCenteredString(fontRendererObj, label, x + w / 2, y + 3, Theme.TEXT);
    }

    private void show(Category next, Feature feature) {
        category = next;
        open = feature;
        search = "";
        searching = false;
        editing = null;
        scroll = 0;
        maxScroll = 0;
        openedAt = System.currentTimeMillis();
    }

    private void toggle(Feature f) {
        f.setEnabled(!f.enabled());
        ActivityLog.add(f.name + (f.enabled() ? " enabled" : " disabled"));
        AstreaCore.get().debug("feature " + f.id + " enabled=" + f.enabled());
        changed();
    }

    private void changed() {
        AstreaCore.get().config().markDirty();
    }

    private void slide(int mouseX) {
        double part = Math.max(0, Math.min(1, (mouseX - sliderX) / (double) sliderW));
        sliding.set(sliding.min + part * (sliding.max - sliding.min));
        changed();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            return;
        }
        searching = false;
        editing = null;
        if (colorWheel != null) {
            int cx = width / 2;
            int cy = height / 2;
            double dx = mouseX - cx;
            double dy = (mouseY - cy) * 34.0 / 25.0;
            double radius = Math.sqrt(dx * dx + dy * dy);
            if (radius >= 20 && radius <= 48) {
                double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
                if (angle < 0) angle += Math.PI * 2.0;
                float hue = (float) (angle / (Math.PI * 2.0));
                colorWheel.value = String.format(java.util.Locale.ROOT, "%06X",
                        java.awt.Color.HSBtoRGB(hue, 0.9F, 1.0F) & 0xFFFFFF);
                changed();
            }
            colorWheel = null;
            return;
        }
        // First match wins: small controls are added before the rows behind them.
        for (Hit hit : hits) {
            if (hit.contains(mouseX, mouseY)) {
                hit.action.run(mouseX);
                return;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (sliding != null) {
            slide(mouseX);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        sliding = null;
        AstreaCore.get().config().saveIfDirty();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.max(0, Math.min(maxScroll, scroll + (wheel > 0 ? -1 : 1)));
        }
    }

    @Override
    protected void keyTyped(char typed, int key) throws IOException {
        if ((searching || editing != null) && (key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_RETURN)) {
            searching = false;
            editing = null;
            AstreaCore.get().config().saveIfDirty();
        } else if (searching) {
            search = type(search, typed, key);
            scroll = 0;
        } else if (editing != null) {
            editing.value = type(editing.value, typed, key);
            changed();
        } else {
            super.keyTyped(typed, key);
        }
    }

    private static String type(String text, char typed, int key) {
        if (key == Keyboard.KEY_BACK) {
            return text.isEmpty() ? text : text.substring(0, text.length() - 1);
        }
        return ChatAllowedCharacters.isAllowedCharacter(typed) && text.length() < 48 ? text + typed : text;
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        AstreaCore.get().config().saveIfDirty();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
