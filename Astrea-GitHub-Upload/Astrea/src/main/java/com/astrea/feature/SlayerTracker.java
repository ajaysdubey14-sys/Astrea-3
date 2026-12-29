package com.astrea.feature;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lightweight, configurable Slayer session tracker for Fakepixel SkyBlock. */
public final class SlayerTracker {
    private static final String[] BOSSES = {"revenant horror", "tarantula broodfather", "sven packmaster", "voidgloom seraph", "inferno demonlord", "riftstalker bloodfiend"};
    private static String boss = "";
    private static long bossSeenAt;
    private static long lastBossSeen;
    private static int drops;
    private static String lastDrop = "None";
    private static float health = -1F;
    private static float maxHealth = -1F;
    private static final Map<String, Integer> bossDrops = new LinkedHashMap<String, Integer>();
    private static final Map<String, Integer> minibossDrops = new LinkedHashMap<String, Integer>();
    private static final Pattern DROP_ITEM = Pattern.compile("(?i)\\((?:(\\d+)\\s*x\\s*)?([^()]+?)\\)");
    private static long minibossDropUntil;
    private static long bossDropUntil;

    private SlayerTracker() {}

    private static boolean selected(String type) {
        if (Features.slayerBoss == null) return true;
        String choice = Features.slayerBoss.get().toLowerCase(Locale.ROOT);
        return choice.equals("all") || choice.equals(type);
    }

    public static void onChat(ClientChatReceivedEvent event) {
        if (event.type == 2 || !FakepixelDetector.onSkyblock() || !Features.slayer.enabled()) return;
        String line = EnumChatFormatting.getTextWithoutFormattingCodes(event.message.getUnformattedText());
        if (line == null) return;
        String lower = line.toLowerCase(Locale.ROOT);

        if (lower.contains("you received kill credit for assisting on a slayer miniboss")
                || lower.contains("miniboss slain") || lower.contains("slayer miniboss slain")) {
            minibossDropUntil = System.currentTimeMillis() + 12000L;
        }

        if (lower.contains("slayer quest complete") || lower.contains("slayer boss slain")
                || lower.contains("boss slain") || lower.contains("slayer completed")) {
            if (!boss.isEmpty()) ActivityLog.add(boss + " defeated");
            bossDropUntil = System.currentTimeMillis() + 12000L;
            boss = "";
            health = -1F;
            lastBossSeen = 0L;
        }

        // Count item announcements separately for boss and miniboss rewards.
        if (lower.contains("rare drop!") || lower.contains("crazy rare drop!")
                || lower.contains("slayer drop!")) {
            Matcher itemMatcher = DROP_ITEM.matcher(line);
            if (itemMatcher.find()) {
                int amount = 1;
                try {
                    if (itemMatcher.group(1) != null) amount = Math.max(1, Integer.parseInt(itemMatcher.group(1)));
                } catch (NumberFormatException ignored) {}
                String item = itemMatcher.group(2).trim();
                if (!item.isEmpty()) {
                    boolean fromMiniboss = System.currentTimeMillis() <= minibossDropUntil;
                    boolean fromBoss = !fromMiniboss && (System.currentTimeMillis() <= bossDropUntil || !boss.isEmpty());
                    if (fromMiniboss) addDrop(minibossDrops, item, amount);
                    else if (fromBoss) addDrop(bossDrops, item, amount);
                }
            }
        }

        for (String type : BOSSES) {
            if (!selected(shortName(type))) continue;
            if (lower.contains(type) && (lower.contains("spawn") || lower.contains("boss")
                    || lower.contains("slayer"))) {
                if (!type.equalsIgnoreCase(boss)) {
                    boss = type.substring(0, 1).toUpperCase(Locale.ROOT) + type.substring(1);
                    bossSeenAt = System.currentTimeMillis();
                    lastBossSeen = bossSeenAt;
                    if (Features.slayerBossAlerts.value) ActivityLog.add(boss + " Slayer detected");
                }
                break;
            }
        }

        // Count only genuine RNG-tier drops. Ordinary "RARE DROP!" messages are
        // frequent and must not affect the RNG counter or overwrite the last RNG drop.
        boolean rngDrop = lower.contains("rngesus") || lower.contains("crazy rare")
                || lower.contains("insane drop");
        if (rngDrop) {
            drops++;
            lastDrop = line.trim();
            if (Features.slayerDropAlerts.value) ActivityLog.add("Slayer RNG drop: " + lastDrop);
        }
    }

    private static void addDrop(Map<String, Integer> target, String item, int amount) {
        Integer old = target.get(item);
        target.put(item, (old == null ? 0 : old) + amount);
    }

    private static void appendDropLines(List<String> lines, String heading, Map<String, Integer> source) {
        if (source.isEmpty()) {
            lines.add(heading + ": —");
            return;
        }
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            lines.add(heading + ": " + entry.getValue() + "x " + entry.getKey());
        }
    }

    public static void tick() {
        if (!Features.slayer.enabled() || !FakepixelDetector.onSkyblock()) {
            health = -1F;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        EntityLivingBase found = null;
        double range = Features.slayerRange == null ? 36.0D : Features.slayerRange.get();
        double best = range * range;
        for (Object object : mc.theWorld.loadedEntityList) {
            if (!(object instanceof EntityLivingBase)) continue;
            EntityLivingBase living = (EntityLivingBase) object;
            if (living == mc.thePlayer || living instanceof EntityPlayer || living.isDead) continue;
            String name = EnumChatFormatting.getTextWithoutFormattingCodes(living.getDisplayName().getFormattedText());
            if (name == null) continue;
            String lower = name.toLowerCase(Locale.ROOT);
            String type = null;
            for (String candidate : BOSSES) {
                if (lower.contains(candidate) && selected(shortName(candidate))) { type = shortName(candidate); break; }
            }
            if (type == null) continue;
            double distance = mc.thePlayer.getDistanceSqToEntity((Entity) living);
            if (distance < best) { best = distance; found = living; }
        }
        if (found != null) {
            String name = EnumChatFormatting.getTextWithoutFormattingCodes(found.getDisplayName().getFormattedText());
            boss = name == null ? boss : name;
            if (bossSeenAt == 0L) bossSeenAt = System.currentTimeMillis();
            lastBossSeen = System.currentTimeMillis();
            health = found.getHealth();
            maxHealth = found.getMaxHealth();
        } else if (lastBossSeen != 0L && System.currentTimeMillis() - lastBossSeen > 5000L) {
            boss = "";
            bossSeenAt = 0L;
            lastBossSeen = 0L;
            health = -1F;
        }
    }

    private static String shortName(String full) {
        if (full.startsWith("revenant")) return "revenant";
        if (full.startsWith("tarantula")) return "tarantula";
        if (full.startsWith("sven")) return "sven";
        if (full.startsWith("voidgloom")) return "voidgloom";
        if (full.startsWith("inferno")) return "inferno";
        return "riftstalker";
    }

    public static String[] hudLines() {
        if (!Features.slayer.enabled() || !FakepixelDetector.onSkyblock()) return new String[]{"Slayer: inactive"};
        List<String> lines = new ArrayList<String>();
        if (boss.isEmpty()) {
            lines.add("Slayer: waiting for " + Features.slayerBoss.get() + " boss");
        } else {
            lines.add("Slayer: " + boss);
            if (Features.slayerShowHealth.value) {
                lines.add(health < 0F ? "Health: scanning"
                        : String.format(Locale.ROOT, "HP: %.0f / %.0f", health, maxHealth));
            }
            if (Features.slayerShowTimer.value) {
                long seconds = Math.max(0L, (System.currentTimeMillis() - bossSeenAt) / 1000L);
                lines.add("Boss timer: " + seconds + "s");
            }
        }
        if (Features.slayerShowDrops.value) {
            lines.add("RNG drops: " + drops);
            lines.add("Last RNG: " + lastDrop);
            appendDropLines(lines, "Boss", bossDrops);
            appendDropLines(lines, "Miniboss", minibossDrops);
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; bossSeenAt = 0L; lastBossSeen = 0L; drops = 0;
        lastDrop = "None"; health = -1F; maxHealth = -1F;
        bossDrops.clear(); minibossDrops.clear();
        minibossDropUntil = 0L; bossDropUntil = 0L;
    }
}
