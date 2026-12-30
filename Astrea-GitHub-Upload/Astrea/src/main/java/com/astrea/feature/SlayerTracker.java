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

/** Lightweight, configurable Slayer session tracker for Fakepixel SkyBlock. */
public final class SlayerTracker {
    private static final String[] BOSSES = {"revenant horror", "tarantula broodfather", "sven packmaster", "voidgloom seraph", "inferno demonlord"};
    private static String boss = "";
    private static long bossSeenAt;
    private static long lastBossSeen;
    private static int drops;
    private static String lastDrop = "None";
    private static float health = -1F;
    private static float maxHealth = -1F;
    private static final Map<String, Integer> rngCounts = new LinkedHashMap<String, Integer>();
    private static final Map<String, String> lastRngDrops = new LinkedHashMap<String, String>();
    private static String lastSlayerType = "revenant";
    private static long lastSlayerSeenAt;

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

        if (lower.contains("slayer quest complete") || lower.contains("slayer boss slain")
                || lower.contains("boss slain") || lower.contains("slayer completed")) {
            if (!boss.isEmpty()) ActivityLog.add(boss + " defeated");
            boss = "";
            health = -1F;
            lastBossSeen = 0L;
        }

        for (String type : BOSSES) {
            if (!selected(shortName(type))) continue;
            if (lower.contains(type) && (lower.contains("spawn") || lower.contains("boss")
                    || lower.contains("slayer"))) {
                if (!type.equalsIgnoreCase(boss)) {
                    boss = type.substring(0, 1).toUpperCase(Locale.ROOT) + type.substring(1);
                    bossSeenAt = System.currentTimeMillis();
                    lastBossSeen = bossSeenAt;
                    lastSlayerType = shortName(type);
                    lastSlayerSeenAt = bossSeenAt;
                    if (Features.slayerBossAlerts.value) ActivityLog.add(boss + " Slayer detected");
                }
                break;
            }
        }

        // Count only genuine RNG-tier drops. Ordinary "RARE DROP!" messages are
        // frequent and must not affect the RNG counter or overwrite the last RNG drop.
        // Trigger the reveal only for Hypixel's two top-tier Slayer result banners.
        // "CRAZY RARE DROP!" is the Pray RNGesus tier; "INSANE DROP!" is RNGesus Incarnate.
        // Do not trigger merely because an unrelated message mentions RNGesus.
        boolean rngDrop = lower.contains("crazy rare drop!")
                || lower.contains("insane drop!");
        if (rngDrop) {
            String type = currentAreaType();
            if (type == null) type = lastSlayerType;
            Integer count = rngCounts.get(type);
            rngCounts.put(type, (count == null ? 0 : count) + 1);
            lastRngDrops.put(type, line.trim());
            drops = rngCounts.get(type);
            lastDrop = line.trim();
            if (Features.slayerDropAlerts.value) ActivityLog.add("Slayer RNG drop: " + lastDrop);
            com.astrea.hud.RngReveal.trigger(lastDrop);
        }
    }

    private static String activeSlayerType() {
        String active = boss.toLowerCase(Locale.ROOT);
        if (active.contains("revenant")) return "revenant";
        if (active.contains("tarantula")) return "tarantula";
        if (active.contains("sven")) return "sven";
        if (active.contains("voidgloom")) return "voidgloom";
        if (active.contains("inferno")) return "inferno";
        
        if (Features.slayerBoss == null) return "all";
        return Features.slayerBoss.get().toLowerCase(Locale.ROOT);
    }

    private static String currentAreaType() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return null;
        net.minecraft.scoreboard.Scoreboard scoreboard = mc.theWorld.getScoreboard();
        if (scoreboard == null) return null;
        net.minecraft.scoreboard.ScoreObjective objective = scoreboard.getObjectiveInDisplaySlot(1);
        if (objective == null) return null;
        StringBuilder sidebar = new StringBuilder();
        for (net.minecraft.scoreboard.Score score : scoreboard.getSortedScores(objective)) {
            if (score.getPlayerName() == null || score.getPlayerName().startsWith("#")) continue;
            net.minecraft.scoreboard.Team team = scoreboard.getPlayersTeam(score.getPlayerName());
            String line = net.minecraft.scoreboard.ScorePlayerTeam.formatPlayerName(team, score.getPlayerName());
            line = EnumChatFormatting.getTextWithoutFormattingCodes(line);
            if (line != null) sidebar.append(' ').append(line.toLowerCase(Locale.ROOT));
        }
        String text = sidebar.toString();
        if (text.contains("graveyard") || text.contains("coal mine")) return "revenant";
        if (text.contains("spider's den") || text.contains("spiders den")) return "tarantula";
        if (text.contains("ruins") || text.contains("howling cave")) return "sven";
        if (text.contains("the end") || text.contains("dragon's nest") || text.contains("dragons nest")) return "voidgloom";
        if (text.contains("crimson isle") || text.contains("stronghold") || text.contains("forgotten skull")) return "inferno";
        return null;
    }

    public static void tick() {
        if (!Features.slayer.enabled() || !FakepixelDetector.onSkyblock()) {
            health = -1F;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        EntityLivingBase found = null;
        String foundType = null;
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
                if (lower.contains(candidate)) { type = shortName(candidate); break; }
            }
            if (type == null) continue;
            double distance = mc.thePlayer.getDistanceSqToEntity((Entity) living);
            if (distance < best) { best = distance; found = living; foundType = type; }
        }
        if (found != null) {
            String name = EnumChatFormatting.getTextWithoutFormattingCodes(found.getDisplayName().getFormattedText());
            boss = name == null ? boss : name;
            if (bossSeenAt == 0L) bossSeenAt = System.currentTimeMillis();
            lastBossSeen = System.currentTimeMillis();
            lastSlayerType = foundType;
            lastSlayerSeenAt = lastBossSeen;
            health = found.getHealth();
            maxHealth = found.getMaxHealth();
        } else if (lastBossSeen != 0L && System.currentTimeMillis() - lastBossSeen > 5000L) {
            boss = "";
            bossSeenAt = 0L;
            lastBossSeen = 0L;
            health = -1F;
        }
    }

    public static boolean isInSelectedSlayerArea() {
        String area = currentAreaType();
        if (area == null) return false;
        String choice = Features.slayerBoss == null ? "all" : Features.slayerBoss.get().toLowerCase(Locale.ROOT);
        return choice.equals("all") || choice.equals(area);
    }

    private static String shortName(String full) {
        if (full.startsWith("revenant")) return "revenant";
        if (full.startsWith("tarantula")) return "tarantula";
        if (full.startsWith("sven")) return "sven";
        if (full.startsWith("voidgloom")) return "voidgloom";
        if (full.startsWith("inferno")) return "inferno";
        return "inferno";
    }

    public static String[] hudLines() {
        if (!Features.slayer.enabled() || !FakepixelDetector.onSkyblock()) return new String[]{"Slayer: inactive"};
        String type = currentAreaType();
        if (type == null) return new String[]{"Slayer: enter a Slayer area"};
        String display = type.substring(0, 1).toUpperCase(Locale.ROOT) + type.substring(1);
        List<String> lines = new ArrayList<String>();
        lines.add(display + " Slayer");
        if (!boss.isEmpty() && activeSlayerType().equals(type)) {
            lines.add("Boss: " + boss);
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
            Integer rng = rngCounts.get(type);
            String last = lastRngDrops.get(type);
            lines.add("RNG drops: " + (rng == null ? 0 : rng));
            lines.add("Last RNG: " + (last == null ? "None" : last));
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; bossSeenAt = 0L; lastBossSeen = 0L; drops = 0;
        lastDrop = "None"; health = -1F; maxHealth = -1F;
        rngCounts.clear(); lastRngDrops.clear();
        lastSlayerType = "all"; lastSlayerSeenAt = 0L;
    }
}
