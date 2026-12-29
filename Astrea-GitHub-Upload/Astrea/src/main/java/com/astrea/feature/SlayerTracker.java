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

/** Lightweight, configurable Slayer session tracker for Fakepixel SkyBlock. */
public final class SlayerTracker {
    private static final String[] BOSSES = {"revenant", "tarantula", "sven", "voidgloom", "inferno"};
    private static String boss = "";
    private static long bossSeenAt;
    private static long lastBossSeen;
    private static int drops;
    private static String lastDrop = "None";
    private static float health = -1F;
    private static float maxHealth = -1F;
    private static int killsSinceTargetDrop;
    private static int targetDrops;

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
            killsSinceTargetDrop++;
            boss = "";
            health = -1F;
            lastBossSeen = 0L;
        }

        for (String type : BOSSES) {
            if (!selected(type)) continue;
            if ((lower.contains(type) && (lower.contains("spawn") || lower.contains("boss")
                    || lower.contains("slayer"))) || lower.contains("your slayer boss")) {
                if (!type.equalsIgnoreCase(boss)) {
                    boss = type.substring(0, 1).toUpperCase(Locale.ROOT) + type.substring(1);
                    bossSeenAt = System.currentTimeMillis();
                    lastBossSeen = bossSeenAt;
                    if (Features.slayerBossAlerts.value) ActivityLog.add(boss + " Slayer detected");
                }
                break;
            }
        }

        boolean rngesus = lower.contains("rngesus");
        boolean dropMessage = rngesus || lower.contains("rare drop") || lower.contains("slayer drop");
        if (dropMessage && (!Features.slayerRngesusOnly.value || rngesus)) {
            drops++;
            lastDrop = line.trim();
            String target = Features.slayerRngTarget == null ? "" : Features.slayerRngTarget.value.trim();
            if (!target.isEmpty() && lower.contains(target.toLowerCase(Locale.ROOT))) {
                targetDrops++;
                killsSinceTargetDrop = 0;
                ActivityLog.add("RNG target found: " + target);
            }
            if (Features.slayerDropAlerts.value) ActivityLog.add("Slayer drop: " + lastDrop);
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
                if (lower.contains(candidate) && selected(candidate)) {
                    type = candidate;
                    break;
                }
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
            lines.add("Drops: " + drops);
            lines.add("Last drop: " + lastDrop);
        }
        String target = Features.slayerRngTarget == null ? "" : Features.slayerRngTarget.value.trim();
        if (!target.isEmpty()) {
            lines.add("RNG target: " + target);
            lines.add("Kills since target: " + killsSinceTargetDrop + " | Found: " + targetDrops);
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; bossSeenAt = 0L; lastBossSeen = 0L; drops = 0;
        lastDrop = "None"; health = -1F; maxHealth = -1F;
        killsSinceTargetDrop = 0; targetDrops = 0;
    }
}
