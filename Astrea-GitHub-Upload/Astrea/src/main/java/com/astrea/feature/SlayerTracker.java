package com.astrea.feature;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.item.ItemStack;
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
    private static String lastSlayerType = "all";
    private static long lastSlayerSeenAt;
    private static final Map<String, Integer> sackSnapshot = new LinkedHashMap<String, Integer>();
    private static boolean sackGuiWasOpen;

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
                    lastSlayerType = shortName(type);
                    lastSlayerSeenAt = bossSeenAt;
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

    /** Reads sack contents from the client-side chest GUI and counts positive quantity changes. */
    private static void scanOpenSackGui(Minecraft mc) {
        if (!(mc.currentScreen instanceof GuiChest)) {
            sackGuiWasOpen = false;
            return;
        }
        GuiChest gui = (GuiChest) mc.currentScreen;
        String title = EnumChatFormatting.getTextWithoutFormattingCodes(
                gui.lowerChestInventory.getDisplayName().getUnformattedText());
        if (title == null || !title.toLowerCase(Locale.ROOT).contains("sack")) {
            sackGuiWasOpen = false;
            return;
        }

        Map<String, Integer> current = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < gui.lowerChestInventory.getSizeInventory(); i++) {
            ItemStack stack = gui.lowerChestInventory.getStackInSlot(i);
            if (stack == null) continue;
            String item = EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
            if (item == null || !isKnownSlayerDrop("all", item)) continue;
            Integer old = current.get(item);
            current.put(item, (old == null ? 0 : old) + stack.stackSize);
        }

        // The first view establishes a baseline; later server-side GUI updates are measurable.
        if (sackGuiWasOpen && !sackSnapshot.isEmpty()) {
            String type = System.currentTimeMillis() - lastSlayerSeenAt <= 120000L
                    ? lastSlayerType : "all";
            for (Map.Entry<String, Integer> entry : current.entrySet()) {
                int previous = sackSnapshot.containsKey(entry.getKey()) ? sackSnapshot.get(entry.getKey()) : 0;
                int gained = entry.getValue() - previous;
                if (gained > 0 && isKnownSlayerDrop(type, entry.getKey())) {
                    addDrop(bossDrops, entry.getKey(), gained);
                }
            }
        }
        sackSnapshot.clear();
        sackSnapshot.putAll(current);
        sackGuiWasOpen = true;
    }

    private static int parseAmount(String value) {
        try { return Integer.parseInt(value.replace(",", "")); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private static String activeSlayerType() {
        String active = boss.toLowerCase(Locale.ROOT);
        if (active.contains("revenant")) return "revenant";
        if (active.contains("tarantula")) return "tarantula";
        if (active.contains("sven")) return "sven";
        if (active.contains("voidgloom")) return "voidgloom";
        if (active.contains("inferno")) return "inferno";
        if (active.contains("riftstalker")) return "riftstalker";
        if (Features.slayerBoss == null) return "all";
        return Features.slayerBoss.get().toLowerCase(Locale.ROOT);
    }

    private static boolean isKnownSlayerDrop(String type, String item) {
        String name = item.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 ]", "").trim();
        String[] revenant = {"revenant flesh", "foul flesh", "undead catalyst", "revenant catalyst", "pestilence rune", "beheaded horror", "revenant viscera", "smite vi", "scythe blade", "wither catalyst"};
        String[] tarantula = {"toxic arrow poison", "spider catalyst", "fly swatter", "digested mosquito", "tarantula silk", "bite rune", "webbed", "tоксic arrow poison"};
        String[] sven = {"wolf tooth", "hamster wheel", "spirit rune", "red claw egg", "couture rune", "grizzly bait", "critical vi", "overflux capacitor", "packmaster tooth"};
        String[] voidgloom = {"null atom", "summoning eye", "ender artifact", "ender relic", "judgement core", "exceedingly rare ender artifact", "emanate", "null ovoid", "twilight arrow poison"};
        String[] inferno = {"derelict ash", "gabagool", "crude gabagool", "distillate", "reaper pepper", "scorched books", "vertex", "apex", "inferno minion"};
        String[] rift = {"hemovibe", "rift prism", "vampire dentist relic", "soul fragment", "blood badge"};
        String[][] lists = {revenant, tarantula, sven, voidgloom, inferno, rift};
        String[] types = {"revenant", "tarantula", "sven", "voidgloom", "inferno", "riftstalker"};
        for (int i = 0; i < lists.length; i++) {
            if (!type.equals("all") && !type.equals(types[i])) continue;
            for (String possible : lists[i]) if (name.equals(possible)) return true;
        }
        return false;
    }

    private static void addDrop(Map<String, Integer> target, String item, int amount) {
        Integer old = target.get(item);
        target.put(item, (old == null ? 0 : old) + amount);
    }

    private static int totalItemDrops() {
        int total = 0;
        for (Integer amount : bossDrops.values()) total += amount;
        for (Integer amount : minibossDrops.values()) total += amount;
        return total;
    }

    public static boolean isInSelectedSlayerArea() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return false;
        net.minecraft.scoreboard.Scoreboard scoreboard = mc.theWorld.getScoreboard();
        if (scoreboard == null) return false;
        net.minecraft.scoreboard.ScoreObjective objective = scoreboard.getObjectiveInDisplaySlot(1);
        if (objective == null) return false;
        StringBuilder sidebar = new StringBuilder();
        for (net.minecraft.scoreboard.Score score : scoreboard.getSortedScores(objective)) {
            if (score.getPlayerName() == null || score.getPlayerName().startsWith("#")) continue;
            net.minecraft.scoreboard.Team team = scoreboard.getPlayersTeam(score.getPlayerName());
            String line = net.minecraft.scoreboard.ScorePlayerTeam.formatPlayerName(team, score.getPlayerName());
            line = EnumChatFormatting.getTextWithoutFormattingCodes(line);
            if (line != null) sidebar.append(' ').append(line.toLowerCase(Locale.ROOT));
        }
        String text = sidebar.toString();
        String choice = Features.slayerBoss == null ? "all" : Features.slayerBoss.get().toLowerCase(Locale.ROOT);
        if (choice.equals("all")) {
            return text.contains("graveyard") || text.contains("spider's den") || text.contains("spiders den")
                    || text.contains("ruins") || text.contains("the end") || text.contains("crimson isle")
                    || text.contains("the rift") || text.contains("rift");
        }
        if (choice.equals("revenant")) return text.contains("graveyard") || text.contains("coal mine");
        if (choice.equals("tarantula")) return text.contains("spider's den") || text.contains("spiders den");
        if (choice.equals("sven")) return text.contains("ruins") || text.contains("howling cave");
        if (choice.equals("voidgloom")) return text.contains("the end") || text.contains("dragon's nest") || text.contains("dragons nest");
        if (choice.equals("inferno")) return text.contains("crimson isle") || text.contains("stronghold") || text.contains("forgotten skull");
        if (choice.equals("riftstalker")) return text.contains("the rift") || text.contains("rift");
        return false;
    }

    public static void tick() {
        if (!Features.slayer.enabled() || !FakepixelDetector.onSkyblock()) {
            health = -1F;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        scanOpenSackGui(mc);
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
            lastSlayerType = type;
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
            lines.add("Total item drops: " + totalItemDrops());
            lines.add("Last RNG: " + lastDrop);
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; bossSeenAt = 0L; lastBossSeen = 0L; drops = 0;
        lastDrop = "None"; health = -1F; maxHealth = -1F;
        bossDrops.clear(); minibossDrops.clear(); sackSnapshot.clear();
        minibossDropUntil = 0L; bossDropUntil = 0L;
        lastSlayerType = "all"; lastSlayerSeenAt = 0L; sackGuiWasOpen = false;
    }
}
