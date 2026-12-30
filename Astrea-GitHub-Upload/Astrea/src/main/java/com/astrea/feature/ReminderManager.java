package com.astrea.feature;

import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;

import java.util.List;

public final class ReminderManager {
    private static final long[] END = new long[5];
    private static final boolean[] OCCUPIED = new boolean[5];
    private static final boolean[] LOCATION_ACTIVE = new boolean[5];
    private static String popup;
    private static long popupUntil;
    private static String previousSidebar = "";

    private ReminderManager() {}

    public static boolean startCountdown(int slot, long seconds) {
        if (slot < 1 || slot > 5 || OCCUPIED[slot - 1] || seconds < 1 || seconds > 21600) return false;
        OCCUPIED[slot - 1] = true;
        END[slot - 1] = System.currentTimeMillis() + seconds * 1000L;
        return true;
    }

    public static boolean clearCountdown(int slot) {
        if (slot < 1 || slot > 5 || !OCCUPIED[slot - 1]) return false;
        OCCUPIED[slot - 1] = false;
        END[slot - 1] = 0L;
        return true;
    }

    public static long remainingSeconds(int slot) {
        if (!occupied(slot)) return 0L;
        return Math.max(0L, (END[slot - 1] - System.currentTimeMillis() + 999L) / 1000L);
    }

    public static long remainingSeconds(int slot) {
        if (!occupied(slot)) return 0L;
        return Math.max(0L, (END[slot - 1] - System.currentTimeMillis() + 999L) / 1000L);
    }

    public static boolean occupied(int slot) {
        return slot >= 1 && slot <= 5 && OCCUPIED[slot - 1];
    }

    public static long parseDuration(String value) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)([0-9]+)(h|m|s)").matcher(value);
        long total = 0L;
        int end = 0;
        while (m.find()) {
            if (m.start() != end) return -1L;
            long n;
            try { n = Long.parseLong(m.group(1)); } catch (NumberFormatException ex) { return -1L; }
            long multiplier = m.group(2).equalsIgnoreCase("h") ? 3600L
                    : m.group(2).equalsIgnoreCase("m") ? 60L : 1L;
            if (n > 21600L || total > 21600L - n * multiplier) return -1L;
            total += n * multiplier;
            end = m.end();
        }
        return end == value.length() && total > 0L ? total : -1L;
    }

    public static void tick(boolean inSkyblock) {
        if (Features.reminders == null || !Features.reminders.enabled()) return;
        if (!inSkyblock) {
            for (int i = 0; i < 5; i++) { OCCUPIED[i] = false; END[i] = 0L; LOCATION_ACTIVE[i] = false; }
            previousSidebar = "";
            return;
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < 5; i++) {
            if (OCCUPIED[i] && now >= END[i]) {
                OCCUPIED[i] = false;
                END[i] = 0L;
                show(message(Features.countdownMessages[i].value));
            }
        }
        String sidebar = sidebarText();
        if (!sidebar.equals(previousSidebar)) {
            for (int i = 0; i < 5; i++) {
                String trigger = Features.locationTriggers[i].value.trim();
                boolean matched = !trigger.isEmpty() && sidebar.toLowerCase(java.util.Locale.ROOT)
                        .contains(trigger.toLowerCase(java.util.Locale.ROOT));
                if (matched && !LOCATION_ACTIVE[i]) show(message(Features.locationMessages[i].value));
                LOCATION_ACTIVE[i] = matched;
            }
            previousSidebar = sidebar;
        }
    }

    private static String sidebarText() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) return "";
        ScoreObjective objective = mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
        if (objective == null) return "";
        StringBuilder b = new StringBuilder(EnumChatFormatting.getTextWithoutFormattingCodes(objective.getDisplayName()));
        List<Score> scores = mc.theWorld.getScoreboard().getSortedScores(objective);
        int count = 0;
        for (Score score : scores) {
            if (score.getPlayerName().startsWith("#") || count++ >= 15) continue;
            ScorePlayerTeam team = mc.theWorld.getScoreboard().getPlayersTeam(score.getPlayerName());
            String line = ScorePlayerTeam.formatPlayerName(team, score.getPlayerName());
            b.append(' ').append(EnumChatFormatting.getTextWithoutFormattingCodes(line));
        }
        return b.toString();
    }

    private static String message(String custom) {
        String value = custom == null ? "" : custom.trim();
        if (value.isEmpty()) value = Features.reminderDefaultMessage.value;
        return value == null || value.trim().isEmpty() ? "Reminder finished!" : value;
    }

    private static void show(String value) {
        popup = value;
        popupUntil = System.currentTimeMillis() + (long) (Features.reminderDuration.get() * 1000L);
    }

    public static void render(int width, int height) {
        if (Features.reminders == null || !Features.reminders.enabled() || popup == null || System.currentTimeMillis() >= popupUntil) return;
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRendererObj;
        float scale = (float) Features.reminderSize.get();
        int textWidth = font.getStringWidth(popup);
        GlStateManager.pushMatrix();
        GlStateManager.translate((width - textWidth * scale) / 2.0F, height * 0.18F, 0.0F);
        GlStateManager.scale(scale, scale, 1.0F);
        font.drawStringWithShadow(popup, 0, 0, 0xFF000000 | Features.reminderColor.rgb());
        GlStateManager.popMatrix();
    }
}
