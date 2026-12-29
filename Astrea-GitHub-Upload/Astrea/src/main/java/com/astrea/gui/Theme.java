package com.astrea.gui;

import com.astrea.core.Features;

/** Shared Astrea palette. HUD panels keep their own per-widget colours. */
public final class Theme {
    public static int BACKGROUND = 0xFF111019;
    public static int PANEL = 0xFF191725;
    public static int ACCENT = 0xFFA78BFA;
    public static int ACCENT_DARK = 0xFF7C5CFC;
    public static int HIGHLIGHT = 0xFFC4B5FD;
    public static int TEXT = 0xFFFFFFFF;
    public static int TEXT_DIM = 0xFFA5A1B5;
    public static int SUCCESS = 0xFF69D9A5;
    public static int WARNING = 0xFFF3C969;
    public static int DANGER = 0xFFF17486;

    private Theme() {}

    public static void apply() {
        String selected = Features.uiTheme == null ? "Amethyst" : Features.uiTheme.get();
        if ("End Dark".equals(selected)) {
            BACKGROUND = 0xFF090D18; PANEL = 0xFF111B2A;
            ACCENT = 0xFF42D6C8; ACCENT_DARK = 0xFF176E78;
            HIGHLIGHT = 0xFF9AF3E8; TEXT = 0xFFEAFBFF; TEXT_DIM = 0xFF91A8B7;
            SUCCESS = 0xFF68DDAA; WARNING = 0xFFE8C66A; DANGER = 0xFFF0788A;
        } else if ("Dark Oak".equals(selected)) {
            BACKGROUND = 0xFF17110D; PANEL = 0xFF261B14;
            ACCENT = 0xFFC58A52; ACCENT_DARK = 0xFF80502F;
            HIGHLIGHT = 0xFFE6B77F; TEXT = 0xFFFFF4E7; TEXT_DIM = 0xFFB8A18C;
            SUCCESS = 0xFF8BC58B; WARNING = 0xFFE5C36A; DANGER = 0xFFE77E70;
        } else {
            BACKGROUND = 0xFF111019; PANEL = 0xFF191725;
            ACCENT = 0xFFA78BFA; ACCENT_DARK = 0xFF7C5CFC;
            HIGHLIGHT = 0xFFC4B5FD; TEXT = 0xFFFFFFFF; TEXT_DIM = 0xFFA5A1B5;
            SUCCESS = 0xFF69D9A5; WARNING = 0xFFF3C969; DANGER = 0xFFF17486;
        }
    }
}
