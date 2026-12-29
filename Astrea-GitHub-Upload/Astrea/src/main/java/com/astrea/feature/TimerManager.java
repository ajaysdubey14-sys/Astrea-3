package com.astrea.feature;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;

import java.util.ArrayList;
import java.util.List;

/** Five independent user timers. Timers freeze when the player leaves SkyBlock. */
public final class TimerManager {
    private static final int MAX_TIMERS = 5;
    private static final Timer[] TIMERS = new Timer[MAX_TIMERS];
    private static boolean wasInSkyblock;

    private static final class Timer {
        String name;
        long startedAt;
        long elapsed;
        boolean running;
        long stoppedAt;
        Timer(String name) { this.name = name; this.startedAt = System.currentTimeMillis(); this.running = true; }
        long elapsedNow() { return elapsed + (running ? Math.max(0L, System.currentTimeMillis() - startedAt) : 0L); }
        void stop() { if (running) { elapsed = elapsedNow(); running = false; stoppedAt = System.currentTimeMillis(); } }
        void resume() { if (!running) { startedAt = System.currentTimeMillis(); running = true; stoppedAt = 0L; } }
        void restart() { elapsed = 0L; startedAt = System.currentTimeMillis(); running = true; stoppedAt = 0L; }
    }

    private TimerManager() {}

    public static synchronized int start(String name) {
        for (int i = 0; i < MAX_TIMERS; i++) {
            if (TIMERS[i] == null) {
                String clean = name == null || name.trim().isEmpty() ? "Timer " + (i + 1) : name.trim();
                if (clean.length() > 20) clean = clean.substring(0, 20);
                TIMERS[i] = new Timer(clean);
                return i + 1;
            }
        }
        return -1;
    }

    public static synchronized boolean start(int slot) {
        if (!FakepixelDetector.onSkyblock() || !valid(slot) || TIMERS[slot - 1] == null || TIMERS[slot - 1].running) return false;
        TIMERS[slot - 1].resume();
        return true;
    }

    public static synchronized boolean restart(int slot) {
        if (!FakepixelDetector.onSkyblock() || !valid(slot) || TIMERS[slot - 1] == null) return false;
        TIMERS[slot - 1].restart();
        return true;
    }

    public static synchronized boolean exists(int slot) {
        return valid(slot) && TIMERS[slot - 1] != null;
    }

    public static synchronized boolean isRunning(int slot) {
        return exists(slot) && TIMERS[slot - 1].running;
    }

    public static synchronized String name(int slot) {
        return exists(slot) ? TIMERS[slot - 1].name : "";
    }

    public static synchronized String elapsed(int slot) {
        return exists(slot) ? format(TIMERS[slot - 1].elapsedNow()) : "00:00";
    }

    public static synchronized boolean stop(int slot) {
        if (!valid(slot) || TIMERS[slot - 1] == null) return false;
        TIMERS[slot - 1].stop();
        return true;
    }

    public static synchronized boolean reset(int slot) {
        if (!valid(slot) || TIMERS[slot - 1] == null) return false;
        TIMERS[slot - 1] = null;
        return true;
    }

    public static synchronized void stopAll() {
        for (Timer timer : TIMERS) if (timer != null) timer.stop();
    }

    public static synchronized void tick(boolean inSkyblock, boolean chatOpen) {
        if (wasInSkyblock && !inSkyblock) stopAll();
        wasInSkyblock = inSkyblock;
        if (chatOpen && Features.timerStopOnChat != null && Features.timerStopOnChat.value) stopAll();
    }

    public static synchronized String[] hudLines(boolean preview) {
        List<String> lines = new ArrayList<String>();
        if (preview) {
            lines.add("Timers");
            lines.add("1. Slayer quest  02:34");
            lines.add("2. Dungeon run   05:12");
            lines.add("3. Stopped       00:48");
            return lines.toArray(new String[lines.size()]);
        }
        long now = System.currentTimeMillis();
        for (int i = 0; i < MAX_TIMERS; i++) {
            Timer timer = TIMERS[i];
            if (timer != null && (timer.running || now - timer.stoppedAt < 60000L)) {
                lines.add((i + 1) + ". " + timer.name + "  " + format(timer.elapsedNow())
                        + (timer.running ? "" : " (stopped)"));
            }
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static synchronized boolean hasTimers() {
        for (Timer timer : TIMERS) if (timer != null) return true;
        return false;
    }

    private static boolean valid(int slot) { return slot >= 1 && slot <= MAX_TIMERS; }

    private static String format(long millis) {
        long seconds = millis / 1000L;
        long hours = seconds / 3600L;
        long minutes = (seconds / 60L) % 60L;
        long remainder = seconds % 60L;
        return hours > 0 ? String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, remainder)
                : String.format(java.util.Locale.ROOT, "%02d:%02d", minutes, remainder);
    }
}
