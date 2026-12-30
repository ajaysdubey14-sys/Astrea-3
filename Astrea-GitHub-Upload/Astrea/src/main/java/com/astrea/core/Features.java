package com.astrea.core;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.feature.Category;
import com.astrea.feature.Feature;
import com.astrea.feature.FeatureRegistry;
import com.astrea.feature.Setting;
import com.astrea.feature.SlayerTracker;
import com.astrea.gui.Theme;
import com.astrea.hud.HudFeature;
import net.minecraft.client.Minecraft;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/** Every feature that exists today. Later phases register theirs here. */
public final class Features {
    public static final FeatureRegistry REGISTRY = new FeatureRegistry();

    public static Setting.Text serverAddress;
    public static Setting.Text sidebarTitle;
    public static Setting.Toggle debug;
    public static Setting.Slider detectionTicks;
    public static Setting.Choice uiTheme;
    public static Setting.Choice globalHudSize;
    public static Feature serverAlerts;
    public static Setting.Toggle alertSound;
    public static Setting.Slider alertSeconds;
    public static Feature slayer;
    public static Setting.Choice slayerBoss;
    public static Setting.Toggle slayerShowHealth;
    public static Setting.Toggle slayerShowTimer;
    public static Setting.Toggle slayerShowDrops;
    public static Setting.Toggle slayerBossAlerts;
    public static Setting.Toggle slayerDropAlerts;
    public static Setting.Slider slayerRange;
    public static Setting.Toggle slayerAreaOnly;
    public static Feature timers;
    public static Setting.Toggle timerHideInTab;
    public static Setting.Toggle timerHideInChat;
    public static Setting.Toggle timerHideInMenus;
    public static Setting.Toggle timerStopOnChat;
    public static Feature reminders;
    public static Setting.Text reminderDefaultMessage;
    public static Setting.Color reminderColor;
    public static Setting.Slider reminderSize;
    public static Setting.Slider reminderDuration;
    public static Setting.Text[] countdownMessages = new Setting.Text[5];
    public static Setting.Text[] locationTriggers = new Setting.Text[5];
    public static Setting.Text[] locationMessages = new Setting.Text[5];
    public static Feature goalBoard;
    public static Setting.Text[] goalTasks = new Setting.Text[5];
    public static Feature customSky;
    public static Setting.Choice skyPreset;

    private Features() {}

    public static void register() {
        Feature general = REGISTRY.register(new Feature("general", "Server detection",
                "How Fakepixel SkyBlock is recognised", Category.GENERAL, false, true));
        serverAddress = general.add(new Setting.Text("serverAddress", "Server address",
                "Part of the address that identifies Fakepixel", "fakepixel"));
        sidebarTitle = general.add(new Setting.Text("sidebarTitle", "Sidebar title",
                "Text in the scoreboard title", "SKYBLOCK"));
        debug = general.add(new Setting.Toggle("debug", "Debug logging",
                "Write detection events and server chat to the log", false));
        uiTheme = general.add(new Setting.Choice("theme", "Astrea theme",
                "Choose the colour palette used by Astrea menus", 0,
                "Amethyst", "End Dark", "Dark Oak"));
        globalHudSize = general.add(new Setting.Choice("globalHudSize", "Global HUD size",
                "Resize the width and height of every ASTREA HUD together", 2,
                "1 - Smallest", "2 - Small", "3 - Normal", "4 - Large", "5 - Largest"));
        globalHudSize.section = "HUD";

        REGISTRY.register(new HudFeature("watermark", "Watermark", "Astrea name on screen",
                Category.GENERAL, true, 0.01, 0.01, new HudFeature.Content() {
            public List<String> lines(boolean preview) { return Arrays.asList("ASTREA"); }
        }));
        REGISTRY.register(new HudFeature("status", "Server status", "Fakepixel and SkyBlock detection",
                Category.GENERAL, false, 0.01, 0.08, new HudFeature.Content() {
            public List<String> lines(boolean preview) {
                return Arrays.asList("Fakepixel: " + yesNo(FakepixelDetector.onFakepixel()),
                        "SkyBlock: " + yesNo(FakepixelDetector.onSkyblock()));
            }
        }));
        REGISTRY.register(new HudFeature("fps", "FPS", "Frames per second",
                Category.GENERAL, false, 0.01, 0.18, new HudFeature.Content() {
            public List<String> lines(boolean preview) { return Arrays.asList("FPS: " + Minecraft.getDebugFPS()); }
        }));
        REGISTRY.register(new HudFeature("clock", "Clock", "Your computer's time",
                Category.GENERAL, false, 0.01, 0.25, new HudFeature.Content() {
            private final SimpleDateFormat format = new SimpleDateFormat("HH:mm");
            public List<String> lines(boolean preview) { return Arrays.asList(format.format(new Date())); }
        }));

        slayer = REGISTRY.register(new Feature("slayer", "Slayer tracker",
                "Tracks nearby Slayer bosses, health, fight timer and detected drops",
                Category.SLAYER, true, true).inSection("General"));
        HudFeature slayerHud = REGISTRY.register(new HudFeature("slayerHud", "Slayer HUD",
                "Boss name, health, timer and genuine Slayer RNG drops", Category.SLAYER, false, 0.72, 0.18,
                new HudFeature.Content() {
            public List<String> lines(boolean preview) {
                return preview ? Arrays.asList("Slayer: Voidgloom", "HP: 120M / 120M",
                        "Boss timer: 32s", "RNG drops: 2", "Last RNG: —") : mergeSlayerLines();
            }
        }));
        slayerHud.inSection("HUD");
        slayerAreaOnly = slayerHud.add(new Setting.Toggle("areaOnly", "Only show in Slayer areas",
                "Show the Slayer HUD only in the selected boss's relevant SkyBlock area", true));
        slayerAreaOnly.section = "Visibility";
        slayerHud.textColor.value = "C4B5FD";
        for (Setting setting : slayerHud.settings()) {
            setting.section = setting.id.equals("x") || setting.id.equals("y") || setting.id.equals("scale")
                    ? "Position" : "Appearance";
        }
        slayerBoss = slayer.add(new Setting.Choice("boss", "Tracked Slayer",
                "Choose which Slayer tracker is displayed; All switches automatically by area", 0,
                "All", "Revenant", "Tarantula", "Sven", "Voidgloom", "Inferno"));
        slayerBoss.section = "General";
        slayerRange = slayer.add(new Setting.Slider("range", "Detection range",
                "Maximum distance to scan for a Slayer boss", 8, 64, 4, 36));
        slayerRange.section = "General";
        slayerShowHealth = slayer.add(new Setting.Toggle("showHealth", "Show boss health",
                "Display the detected boss health", true));
        slayerShowHealth.section = "Boss Tracker";
        slayerShowTimer = slayer.add(new Setting.Toggle("showTimer", "Show boss timer",
                "Display time since the boss was detected", true));
        slayerShowTimer.section = "Boss Tracker";
        slayerBossAlerts = slayer.add(new Setting.Toggle("bossAlerts", "Boss alerts",
                "Add an activity alert when a Slayer boss is detected", true));
        slayerBossAlerts.section = "Boss Tracker";
        slayerShowDrops = slayer.add(new Setting.Toggle("showDrops", "Show Slayer drop tracker",
                "Display this Slayer type’s genuine RNG drop count and last RNG drop", true));
        slayerShowDrops.section = "RNG Drops";
        slayerDropAlerts = slayer.add(new Setting.Toggle("dropAlerts", "RNG drop alerts",
                "Add an activity alert when an RNG drop is detected", true));
        slayerDropAlerts.section = "RNG Drops";

        timers = REGISTRY.register(new Feature("timers", "Timer manager",
                "Run up to five independent timers while playing SkyBlock", Category.TIMERS, true, true)
                .inSection("General"));
        timerHideInTab = timers.add(new Setting.Toggle("hideInTab", "Hide while player list is open",
                "Hide the timer HUD while holding Tab", false));
        timerHideInTab.section = "Visibility";
        timerHideInChat = timers.add(new Setting.Toggle("hideInChat", "Hide while chat is open",
                "Hide the timer HUD while typing in chat", false));
        timerHideInChat.section = "Visibility";
        timerHideInMenus = timers.add(new Setting.Toggle("hideInMenus", "Hide in menus",
                "Hide the timer HUD while a menu or GUI is open", true));
        timerHideInMenus.section = "Visibility";
        timerStopOnChat = timers.add(new Setting.Toggle("stopOnChat", "Stop timers when chat opens",
                "Stop and freeze every running timer when chat is opened", false));
        timerStopOnChat.section = "Timer behaviour";

        HudFeature timerHud = REGISTRY.register(new HudFeature("timerHud", "Timer HUD",
                "Displays up to five independent timers", Category.TIMERS, true, 0.72, 0.38,
                new HudFeature.Content() {
            public List<String> lines(boolean preview) {
                return Arrays.asList(com.astrea.feature.TimerManager.hudLines(preview));
            }
        }));
        timerHud.inSection("HUD");
        timerHud.textColor.value = "FFFFFF";
        timerHud.background.value = "171322";
        timerHud.opacity.set(0.7);
        for (Setting setting : timerHud.settings()) {
            if (setting.id.equals("x") || setting.id.equals("y") || setting.id.equals("scale")) setting.section = "Position";
            else setting.section = "Appearance";
        }

        serverAlerts = REGISTRY.register(new Feature("serverAlerts", "SkyBlock detected alert",
                "Popup when Fakepixel SkyBlock is detected", Category.NOTIFICATIONS, true, true));
        alertSound = serverAlerts.add(new Setting.Toggle("sound", "Play sound", "Sound with the popup", false));
        alertSeconds = serverAlerts.add(new Setting.Slider("seconds", "Duration", "Seconds on screen", 1, 10, 1, 3));

        reminders = REGISTRY.register(new Feature("reminders", "Custom reminders",
                "Hidden countdown and location reminders with transparent on-screen messages",
                Category.NOTIFICATIONS, true, true).inSection("Reminders"));
        reminderDefaultMessage = reminders.add(new Setting.Text("defaultMessage", "Universal message",
                "Used by every reminder unless its own message is set", "Reminder finished!"));
        reminderColor = reminders.add(new Setting.Color("messageColor", "Message colour",
                "Text colour for all reminder popups (no background)", "000000"));
        reminderSize = reminders.add(new Setting.Slider("messageSize", "Message size",
                "Scale of reminder text", 0.5, 2.0, 0.1, 1.0));
        reminderDuration = reminders.add(new Setting.Slider("messageDuration", "Message duration",
                "How long the reminder message stays visible", 1, 10, 1, 4));
        for (int i = 0; i < 5; i++) {
            countdownMessages[i] = reminders.add(new Setting.Text("countdownMessage" + (i + 1),
                    "Countdown " + (i + 1) + " message", "Leave blank to use the universal message", ""));
            countdownMessages[i].section = "Countdown messages";
        }
        for (int i = 0; i < 5; i++) {
            locationTriggers[i] = reminders.add(new Setting.Text("locationTrigger" + (i + 1),
                    "Location " + (i + 1) + " match", "Text found in the SkyBlock sidebar when entering this location", ""));
            locationTriggers[i].section = "Location reminders";
            locationMessages[i] = reminders.add(new Setting.Text("locationMessage" + (i + 1),
                    "Location " + (i + 1) + " message", "Leave blank to use the universal message", ""));
            locationMessages[i].section = "Location reminders";
        }


        goalBoard = REGISTRY.register(new Feature("goalBoard", "Goal Board",
                "Your own five-task checklist shown in a movable on-screen taskbar",
                Category.GENERAL, true, true).inSection("Goal Board"));
        for (int i = 0; i < 5; i++) {
            goalTasks[i] = goalBoard.add(new Setting.Text("goalTask" + (i + 1),
                    "Task " + (i + 1), "Maximum 15 characters, including spaces. Leave blank to hide this row.", ""));
            goalTasks[i].section = "Tasks";
        }
        HudFeature goalBoardHud = REGISTRY.register(new HudFeature("goalBoardHud", "Goal Board taskbar",
                "Movable taskbar for your personal goals; drag it in the HUD editor",
                Category.GENERAL, true, 0.02, 0.45, new HudFeature.Content() {
            public List<String> lines(boolean preview) {
                List<String> lines = new java.util.ArrayList<String>();
                if (!goalBoard.enabled()) return lines;
                lines.add("GOALS");
                if (preview) {
                    lines.add("• Example task");
                    lines.add("• Another goal");
                    return lines;
                }
                for (Setting.Text task : goalTasks) {
                    String value = task.value == null ? "" : task.value.trim();
                    if (!value.isEmpty()) {
                        if (value.length() > 15) value = value.substring(0, 15);
                        lines.add("• " + value);
                    }
                }
                return lines.size() == 1 ? new java.util.ArrayList<String>() : lines;
            }
        }));
        goalBoardHud.inSection("HUD");
        goalBoardHud.textColor.value = "FFFFFF";
        goalBoardHud.background.value = "171322";
        goalBoardHud.opacity.set(0.72);
        for (Setting setting : goalBoardHud.settings()) {
            if (setting.id.equals("x") || setting.id.equals("y") || setting.id.equals("scale")) setting.section = "Position";
            else setting.section = "Appearance";
        }

        Feature performance = REGISTRY.register(new Feature("performance", "Detection rate",
                "How often the server is checked", Category.PERFORMANCE, false, true));
        detectionTicks = performance.add(new Setting.Slider("ticks", "Check every (ticks)",
                "20 ticks is one second", 10, 100, 10, 20));

        customSky = REGISTRY.register(new Feature("customSky", "Custom Sky",
                "Change only the sky colour; shadows, clouds and fog stay unchanged",
                Category.GENERAL, true, true).inSection("Visuals"));
        skyPreset = customSky.add(new Setting.Choice("preset", "Sky preset",
                "Cherry, Aether Blue, Vanilla, Galaxy Night or Vanilla Night", 2,
                "Cherry", "Aether Blue", "Vanilla", "Galaxy Night", "Vanilla Night"));
        skyPreset.section = "Visuals";
    }

    private static List<String> mergeSlayerLines() {
        List<String> lines = new java.util.ArrayList<String>();
        lines.addAll(Arrays.asList(SlayerTracker.hudLines()));
        return lines;
    }

    private static String yesNo(boolean value) { return value ? "yes" : "no"; }
}
