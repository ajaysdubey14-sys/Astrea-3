package com.astrea.feature;

public enum Category {
    HOME("Home"), GENERAL("General"), SLAYER("Slayers"), MINING("Mining"), TIMERS("Timers"), DUNGEONS("Dungeons"),
    MAP("Dungeon Map"), SECRETS("Secrets"), PUZZLES("Puzzles"), ESP("Dungeon ESP"),
    HUD_EDITOR("HUD Editor"), NOTIFICATIONS("Notifications"), PERFORMANCE("Performance"),
    ABOUT("About ASTREA");

    public final String title;

    Category(String title) {
        this.title = title;
    }
}
