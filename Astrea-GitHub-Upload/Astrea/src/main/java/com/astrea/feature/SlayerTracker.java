package com.astrea.feature;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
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
    private static final String[] BOSSES = {"revenant horror", "tarantula broodfather", "sven packmaster", "voidgloom seraph", "inferno demonlord"};
    private static String boss = "";
    private static long bossSeenAt;
    private static long lastBossSeen;
    private static int drops;
    private static String lastDrop = "None";
    private static float health = -1F;
    private static float maxHealth = -1F;
    private static final Map<String, Map<String, Integer>> bossDrops = new LinkedHashMap<String, Map<String, Integer>>();
    private static final Map<String, Map<String, Integer>> minibossDrops = new LinkedHashMap<String, Map<String, Integer>>();
    private static final Map<String, Integer> rngCounts = new LinkedHashMap<String, Integer>();
    private static final Map<String, String> lastRngDrops = new LinkedHashMap<String, String>();
    private static final Pattern DROP_ITEM = Pattern.compile("(?i)\\((?:(\\d+)\\s*x\\s*)?([^()]+?)\\)");
    private static long minibossDropUntil;
    private static long bossDropUntil;
    private static String lastSlayerType = "revenant";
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
                    String type = currentAreaType();
                    if (type == null) type = lastSlayerType;
                    if (fromMiniboss) addDrop(minibossDrops, type, item, amount);
                    else if (fromBoss) addDrop(bossDrops, type, item, amount);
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
            String type = currentAreaType();
            if (type == null) type = lastSlayerType;
            Integer count = rngCounts.get(type);
            rngCounts.put(type, (count == null ? 0 : count) + 1);
            lastRngDrops.put(type, line.trim());
            drops = rngCounts.get(type);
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
        IInventory lowerInventory = ((ContainerChest) gui.inventorySlots).getLowerChestInventory();
        String title = EnumChatFormatting.getTextWithoutFormattingCodes(
                lowerInventory.getDisplayName().getUnformattedText());
        if (title == null || !title.toLowerCase(Locale.ROOT).contains("sack")) {
            sackGuiWasOpen = false;
            return;
        }

        Map<String, Integer> current = new LinkedHashMap<String, Integer>();
        for (int i = 0; i < lowerInventory.getSizeInventory(); i++) {
            ItemStack stack = lowerInventory.getStackInSlot(i);
            if (stack == null) continue;
            String item = EnumChatFormatting.getTextWithoutFormattingCodes(stack.getDisplayName());
            if (item == null || !isKnownSlayerDrop("all", item)) continue;
            Integer old = current.get(item);
            current.put(item, (old == null ? 0 : old) + stack.stackSize);
        }

        // The first view establishes a baseline; later server-side GUI updates are measurable.
        if (!sackSnapshot.isEmpty()) {
            String areaType = currentAreaType();
            String type = areaType != null ? areaType : (System.currentTimeMillis() - lastSlayerSeenAt <= 120000L
                    ? lastSlayerType : "all");
            for (Map.Entry<String, Integer> entry : current.entrySet()) {
                int previous = sackSnapshot.containsKey(entry.getKey()) ? sackSnapshot.get(entry.getKey()) : 0;
                int gained = entry.getValue() - previous;
                if (gained > 0 && isKnownSlayerDrop(type, entry.getKey())) {
                    addDrop(bossDrops, type, entry.getKey(), gained);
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
        String[][] lists = {revenant, tarantula, sven, voidgloom, inferno};
        String[] types = {"revenant", "tarantula", "sven", "voidgloom", "inferno"};
        for (int i = 0; i < lists.length; i++) {
            if (!type.equals("all") && !type.equals(types[i])) continue;
            for (String possible : lists[i]) if (name.equals(possible)) return true;
        }
        return false;
    }

    private static void addDrop(Map<String, Map<String, Integer>> target, String type, String item, int amount) {
        Map<String, Integer> items = target.get(type);
        if (items == null) { items = new LinkedHashMap<String, Integer>(); target.put(type, items); }
        Integer old = items.get(item);
        items.put(item, (old == null ? 0 : old) + amount);
    }

    private static int totalItemDrops(String type) {
        int total = 0;
        Map<String, Integer> bossItems = bossDrops.get(type);
        Map<String, Integer> miniItems = minibossDrops.get(type);
        if (bossItems != null) for (Integer amount : bossItems.values()) total += amount;
        if (miniItems != null) for (Integer amount : miniItems.values()) total += amount;
        return total;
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
        scanOpenSackGui(mc);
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
            lines.add("Total item drops: " + totalItemDrops(type));
            lines.add("Last RNG: " + (last == null ? "None" : last));
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; bossSeenAt = 0L; lastBossSeen = 0L; drops = 0;
        lastDrop = "None"; health = -1F; maxHealth = -1F;
        bossDrops.clear(); minibossDrops.clear(); rngCounts.clear(); lastRngDrops.clear(); sackSnapshot.clear();
        minibossDropUntil = 0L; bossDropUntil = 0L;
        lastSlayerType = "all"; lastSlayerSeenAt = 0L; sackGuiWasOpen = false;
    }
}
