package com.astrea.feature;

import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/** Reads the live Slayer RNG Meter inventory; it never asks the player to enter a target manually. */
public final class SlayerRngMeter {
    private static final Map<String, Long> COSTS = new HashMap<String, Long>();
    private static final Pattern FRACTION = Pattern.compile("([0-9][0-9,]*)\\s*/\\s*([0-9][0-9,]*)");
    private static final Pattern STORED_XP = Pattern.compile("^\\s*RNG Meter\\s*-\\s*([0-9][0-9,]*)\\s+Stored XP\\s*$", Pattern.CASE_INSENSITIVE);
    private static long lastChatMeter = -1L;
    private static long gainPerBoss = -1L;
    private static String boss = "";
    private static String selectedDrop = "";
    private static String selectedId = "";
    private static long progress = -1L;
    private static long required = -1L;
    private static boolean meterMenuOpen;
    private static boolean initialized;

    static {
        COSTS.put("Revenant Horror|DYE_MATCHA", 25000000L);
        COSTS.put("Revenant Horror|FOUL_FLESH", 5000L);
        COSTS.put("Revenant Horror|ZOMBIE_SLAYER_RUNE;1", 200000L);
        COSTS.put("Revenant Horror|UNDEAD_CATALYST", 50000L);
        COSTS.put("Revenant Horror|ATTRIBUTE_SHARD_UNDEAD_ESSENCE;1", 50000L);
        COSTS.put("Revenant Horror|SMITE;6", 200000L);
        COSTS.put("Revenant Horror|BEHEADED_HORROR", 500000L);
        COSTS.put("Revenant Horror|ATTRIBUTE_SHARD_SLAYER_DISCOUNT;1", 250000L);
        COSTS.put("Revenant Horror|REVENANT_CATALYST", 100000L);
        COSTS.put("Revenant Horror|SNAKE_RUNE;1", 333333L);
        COSTS.put("Revenant Horror|FESTERING_MAGGOT", 500000L);
        COSTS.put("Revenant Horror|REVENANT_VISCERA", 5000L);
        COSTS.put("Revenant Horror|SCYTHE_BLADE", 250000L);
        COSTS.put("Revenant Horror|SEVERED_HAND", 666666L);
        COSTS.put("Revenant Horror|SHARD_OF_THE_SHREDDED", 500000L);
        COSTS.put("Revenant Horror|WARDEN_HEART", 2500000L);
        COSTS.put("Tarantula Broodfather|DYE_BRICK_RED", 25000000L);
        COSTS.put("Tarantula Broodfather|TOXIC_ARROW_POISON", 10000L);
        COSTS.put("Tarantula Broodfather|SPIDER_CATALYST", 50000L);
        COSTS.put("Tarantula Broodfather|BITE_RUNE;1", 200000L);
        COSTS.put("Tarantula Broodfather|TARANTULA_CATALYST", 100000L);
        COSTS.put("Tarantula Broodfather|BANE_OF_ARTHROPODS;6", 200000L);
        COSTS.put("Tarantula Broodfather|FLY_SWATTER", 200000L);
        COSTS.put("Tarantula Broodfather|ATTRIBUTE_SHARD_SLAYER_DISCOUNT;1", 250000L);
        COSTS.put("Tarantula Broodfather|TARANTULA_TALISMAN", 200000L);
        COSTS.put("Tarantula Broodfather|DARKNESS_WITHIN_RUNE;1", 200000L);
        COSTS.put("Tarantula Broodfather|VIAL_OF_VENOM", 500000L);
        COSTS.put("Tarantula Broodfather|DIGESTED_MOSQUITO", 500000L);
        COSTS.put("Tarantula Broodfather|ATTRIBUTE_SHARD_COCOON_CHANCE;1", 50000L);
        COSTS.put("Tarantula Broodfather|SHRIVELED_WASP", 250000L);
        COSTS.put("Tarantula Broodfather|ENSNARED_SNAIL", 666666L);
        COSTS.put("Tarantula Broodfather|TARANTULA_SILK", 10000L);
        COSTS.put("Tarantula Broodfather|PRIMORDIAL_EYE", 2500000L);
        COSTS.put("Sven Packmaster|DYE_CELESTE", 25000000L);
        COSTS.put("Sven Packmaster|HAMSTER_WHEEL", 10000L);
        COSTS.put("Sven Packmaster|SPIRIT_RUNE;1", 200000L);
        COSTS.put("Sven Packmaster|FURBALL", 50000L);
        COSTS.put("Sven Packmaster|CRITICAL;6", 200000L);
        COSTS.put("Sven Packmaster|BUTCHER;6", 200000L);
        COSTS.put("Sven Packmaster|RED_CLAW_EGG", 250000L);
        COSTS.put("Sven Packmaster|ATTRIBUTE_SHARD_SLAYER_DISCOUNT;1", 250000L);
        COSTS.put("Sven Packmaster|SLAYENT_RING", 333333L);
        COSTS.put("Sven Packmaster|COUTURE_RUNE;1", 333333L);
        COSTS.put("Sven Packmaster|OVERFLUX_CAPACITOR", 500000L);
        COSTS.put("Sven Packmaster|BOWL_OF_FRESH_AIR", 500000L);
        COSTS.put("Sven Packmaster|GRIZZLY_BAIT", 500000L);
        COSTS.put("Sven Packmaster|GOLDEN_TOOTH", 5000L);
        COSTS.put("Sven Packmaster|ATTRIBUTE_SHARD_FRAGMENT_EXTRACT;1", 50000L);
        COSTS.put("Sven Packmaster|EVER_REGENERATING_HEART", 333333L);
        COSTS.put("Sven Packmaster|NATURE_SPIRIT", 666666L);
        COSTS.put("Sven Packmaster|POINTY_EYE", 666666L);
        COSTS.put("Sven Packmaster|SOUL_OF_THE_OMEGA", 1666666L);
        COSTS.put("Sven Packmaster|PLASMA_NUCLEUS", 2500000L);
        COSTS.put("Voidgloom Seraph|DYE_BYZANTIUM", 25000000L);
        COSTS.put("Voidgloom Seraph|TWILIGHT_ARROW_POISON", 10000L);
        COSTS.put("Voidgloom Seraph|SUMMONING_EYE", 50000L);
        COSTS.put("Voidgloom Seraph|ENDERSNAKE_RUNE;1", 200000L);
        COSTS.put("Voidgloom Seraph|MANA_STEAL;1", 20000L);
        COSTS.put("Voidgloom Seraph|TRANSMISSION_TUNER", 20000L);
        COSTS.put("Voidgloom Seraph|HAZMAT_ENDERMAN", 50000L);
        COSTS.put("Voidgloom Seraph|NULL_ATOM", 10000L);
        COSTS.put("Voidgloom Seraph|POCKET_ESPRESSO_MACHINE", 100000L);
        COSTS.put("Voidgloom Seraph|ATTRIBUTE_SHARD_SLAYER_DISCOUNT;1", 500000L);
        COSTS.put("Voidgloom Seraph|SMARTY_PANTS;1", 25000L);
        COSTS.put("Voidgloom Seraph|DRAGON_RUNE;1", 100000L);
        COSTS.put("Voidgloom Seraph|HANDY_BLOOD_CHALICE", 200000L);
        COSTS.put("Voidgloom Seraph|SINFUL_DICE", 200000L);
        COSTS.put("Voidgloom Seraph|EXCEEDINGLY_RARE_ENDER_ARTIFACT_UPGRADER", 1000000L);
        COSTS.put("Voidgloom Seraph|ETHERWARP_MERGER", 100000L);
        COSTS.put("Voidgloom Seraph|PET_SKIN_ENDERMAN_SLAYER", 200000L);
        COSTS.put("Voidgloom Seraph|ENCHANT_RUNE;1", 666666L);
        COSTS.put("Voidgloom Seraph|ENDSTONE_IDOL", 666666L);
        COSTS.put("Voidgloom Seraph|JUDGEMENT_CORE", 666666L);
        COSTS.put("Inferno Demonlord|DYE_FLAME", 25000000L);
        COSTS.put("Inferno Demonlord|ENCHANTED_BLAZE_POWDER", 10000L);
        COSTS.put("Inferno Demonlord|WISP_POTION", 20000L);
        COSTS.put("Inferno Demonlord|ARROW_BUNDLE_MAGMA", 10000L);
        COSTS.put("Inferno Demonlord|LAVATEARS_RUNE;1", 20000L);
        COSTS.put("Inferno Demonlord|MANA_DISINTEGRATOR", 20000L);
        COSTS.put("Inferno Demonlord|SCORCHED_BOOKS", 50000L);
        COSTS.put("Inferno Demonlord|ATTRIBUTE_SHARD_ATTACK_SPEED;1", 25000L);
        COSTS.put("Inferno Demonlord|KELVIN_INVERTER", 20000L);
        COSTS.put("Inferno Demonlord|CRUDE_GABAGOOL_DISTILLATE", 10000L);
        COSTS.put("Inferno Demonlord|SCORCHED_POWER_CRYSTAL", 20000L);
        COSTS.put("Inferno Demonlord|ARCHFIEND_DICE", 50000L);
        COSTS.put("Inferno Demonlord|SMOLDERING;6", 200000L);
        COSTS.put("Inferno Demonlord|ATTRIBUTE_SHARD_SLAYER_DISCOUNT;1", 500000L);
        COSTS.put("Inferno Demonlord|FINE_OPAL_GEM", 20000L);
        COSTS.put("Inferno Demonlord|FIERY_BURST_RUNE;1", 200000L);
        COSTS.put("Inferno Demonlord|ULTIMATE_REITERATE;1", 25000L);
        COSTS.put("Inferno Demonlord|HIGH_CLASS_ARCHFIEND_DICE", 200000L);
        COSTS.put("Inferno Demonlord|WILSON_ENGINEERING_PLANS", 500000L);
        COSTS.put("Inferno Demonlord|SUBZERO_INVERTER", 500000L);
        COSTS.put("Riftstalker Bloodfiend|DYE_SANGRIA", 500000L);
        COSTS.put("Riftstalker Bloodfiend|ENCHANTED_BOOK_BUNDLE_QUANTUM", 2250L);
        COSTS.put("Riftstalker Bloodfiend|SOULTWIST_RUNE;1", 2250L);
        COSTS.put("Riftstalker Bloodfiend|BUBBA_BLISTER", 3000L);
        COSTS.put("Riftstalker Bloodfiend|CHOCOLATE_CHIP", 3000L);
        COSTS.put("Riftstalker Bloodfiend|GUARDIAN_LUCKY_BLOCK", 4500L);
        COSTS.put("Riftstalker Bloodfiend|MCGRUBBER_BURGER", 9000L);
        COSTS.put("Riftstalker Bloodfiend|UNFANGED_VAMPIRE_PART", 22500L);
        COSTS.put("Riftstalker Bloodfiend|ENCHANTED_BOOK_BUNDLE_THE_ONE", 12857L);
    }

    private SlayerRngMeter() {}

    public static void tick() {
        if (!Features.slayerRngMeter.enabled()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !(mc.currentScreen instanceof GuiChest)
                || !(mc.thePlayer.openContainer instanceof ContainerChest)) {
            meterMenuOpen = false;
            return;
        }
        ContainerChest chest = (ContainerChest) mc.thePlayer.openContainer;
        String title = clean(chest.getLowerChestInventory().getDisplayName().getUnformattedText());
        if (!title.toLowerCase(Locale.ROOT).contains("rng meter")) {
            meterMenuOpen = false;
            return;
        }

        meterMenuOpen = true;
        String detectedBoss = findBoss(title);
        if (!detectedBoss.isEmpty()) boss = detectedBoss;
        selectedDrop = "";
        selectedId = "";
        progress = -1L;
        required = -1L;

        for (int i = 0; i < chest.getLowerChestInventory().getSizeInventory(); i++) {
            ItemStack stack = chest.getLowerChestInventory().getStackInSlot(i);
            if (stack == null) continue;
            List<String> lore = stack.getTooltip(mc.thePlayer, false);
            for (int line = 0; line < lore.size(); line++) {
                String text = clean(lore.get(line));
                String lower = text.toLowerCase(Locale.ROOT);
                if (lower.contains("selected drop") && line + 1 < lore.size()) {
                    selectedDrop = clean(lore.get(line + 1)).trim();
                    NBTTagCompound extra = stack.getSubCompound("ExtraAttributes", false);
                    if (extra != null) selectedId = extra.getString("id");
                }
                if (lower.contains("progress") || lower.contains("rng meter xp")) {
                    Matcher matcher = FRACTION.matcher(text);
                    if (matcher.find()) progress = parseNumber(matcher.group(1));
                }
            }
        }
        Long goal = selectedId.isEmpty() || boss.isEmpty() ? null : COSTS.get(boss + "|" + selectedId);
        required = goal == null ? -1L : goal.longValue();
        initialized = true;
    }

    private static String findBoss(String title) {
        String lower = title.toLowerCase(Locale.ROOT);
        if (lower.contains("revenant")) return "Revenant Horror";
        if (lower.contains("tarantula")) return "Tarantula Broodfather";
        if (lower.contains("sven")) return "Sven Packmaster";
        if (lower.contains("voidgloom")) return "Voidgloom Seraph";
        if (lower.contains("inferno")) return "Inferno Demonlord";
        if (lower.contains("riftstalker") || lower.contains("bloodfiend")) return "Riftstalker Bloodfiend";
        return "";
    }

    private static long parseNumber(String value) {
        try { return Long.parseLong(value.replace(",", "")); }
        catch (NumberFormatException ignored) { return -1L; }
    }

    /** Tracks real server-reported RNG Meter XP, including active bonuses. */
    public static void onChat(String message) {
        if (!Features.slayerRngMeter.enabled() || message == null) return;
        Matcher matcher = STORED_XP.matcher(clean(message));
        if (!matcher.matches()) return;
        long current = parseNumber(matcher.group(1));
        if (current < 0L) return;
        if (lastChatMeter >= 0L) {
            long difference = current - lastChatMeter;
            if (difference > 0L) {
                gainPerBoss = difference;
            } else if (difference < 0L) {
                progress = 0L;
            }
        }
        lastChatMeter = current;
        progress = current;
    }

    private static String clean(String value) {
        String result = EnumChatFormatting.getTextWithoutFormattingCodes(value);
        return result == null ? "" : result.trim();
    }

    public static String[] hudLines() {
        if (!Features.slayerRngMeter.enabled()) return new String[0];
        if (!initialized) return new String[]{"RNG Meter: open the Slayer RNG Meter"};
        if (selectedDrop.isEmpty()) return new String[]{"RNG Meter: no drop selected"};
        List<String> lines = new ArrayList<String>();
        if (required > 0L && progress >= 0L && gainPerBoss > 0L) {
            long missing = Math.max(0L, required - progress + gainPerBoss);
            long bosses = (long) Math.ceil((double) missing / (double) gainPerBoss);
            lines.add(selectedDrop + " in " + String.format(Locale.ROOT, "%,d", bosses) + " bosses!");
        } else {
            lines.add(selectedDrop);
            lines.add("RNG Meter: learning XP per boss...");
        }
        return lines.toArray(new String[lines.size()]);
    }

    public static void reset() {
        boss = ""; selectedDrop = ""; selectedId = "";
        progress = -1L; required = -1L; meterMenuOpen = false; initialized = false;
        lastChatMeter = -1L; gainPerBoss = -1L;
    }
}
