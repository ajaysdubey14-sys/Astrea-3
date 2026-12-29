package com.astrea.feature;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;
import com.astrea.utils.ChatUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChest;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;
import java.util.Locale;

/**
 * Silently queries the HOTM menu for the Sky Mall item's current-buff tooltip.
 * The menu is intercepted before it is displayed and closed after its contents
 * have been read, so the player does not need to open HOTM manually.
 */
public final class MiningNotifier {
    private static final long REFRESH_MS = 5L * 60L * 1000L;
    private static final long QUERY_TIMEOUT_MS = 8000L;
    private static boolean queryPending;
    private static long queryStartedAt;
    private static long nextCheckAt;
    private static String lastBuff = "";

    private MiningNotifier() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || !FakepixelDetector.onSkyblock()
                || Features.mining == null || !Features.mining.enabled()
                || Features.skyMallNotifier == null || !Features.skyMallNotifier.value) {
            if (queryPending && mc.thePlayer != null) closeQueryMenu(mc);
            if (!FakepixelDetector.onSkyblock() || Features.skyMallNotifier == null
                    || !Features.skyMallNotifier.value) reset();
            return;
        }

        long now = System.currentTimeMillis();
        if (queryPending) {
            Container container = mc.thePlayer.openContainer;
            if (container != null && container != mc.thePlayer.inventoryContainer) {
                String buff = readActiveBuff(container, mc);
                if (buff != null) {
                    queryPending = false;
                    closeQueryMenu(mc);
                    nextCheckAt = now + REFRESH_MS;
                    if (!buff.equalsIgnoreCase(lastBuff)) {
                        lastBuff = buff;
                        ChatUtils.send("Sky Mall perk: " + buff);
                    }
                    return;
                }
            }

            if (now - queryStartedAt > QUERY_TIMEOUT_MS) {
                queryPending = false;
                closeQueryMenu(mc);
                nextCheckAt = now + 30000L;
            }
            return;
        }

        // Never interrupt a screen/container the player opened themselves.
        if (mc.currentScreen != null || mc.thePlayer.openContainer != mc.thePlayer.inventoryContainer) return;
        if (now < nextCheckAt) return;

        queryPending = true;
        queryStartedAt = now;
        mc.thePlayer.sendChatMessage("/hotm");
    }

    public static void onGuiOpen(GuiOpenEvent event) {
        if (queryPending && event.gui instanceof GuiChest) {
            // The server still populates openContainer, but the GUI is not rendered.
            event.setCanceled(true);
        }
    }

    private static String readActiveBuff(Container container, Minecraft mc) {
        for (Object object : container.inventorySlots) {
            Slot slot = (Slot) object;
            ItemStack stack = slot.getStack();
            if (stack == null) continue;

            String name = clean(stack.getDisplayName());
            if (name == null || !name.toLowerCase(Locale.ROOT).contains("sky mall")) continue;

            List<String> tooltip = stack.getTooltip(mc.thePlayer, false);
            for (int i = 0; i < tooltip.size(); i++) {
                String line = clean(tooltip.get(i));
                if (line == null) continue;
                String lower = line.toLowerCase(Locale.ROOT);
                if (lower.contains("active buff") || lower.contains("current buff")
                        || lower.contains("today's buff") || lower.contains("todays buff")
                        || lower.contains("new buff")) {
                    String sameLine = extractBuff(line);
                    if (sameLine != null) return sameLine;
                    for (int j = i + 1; j < tooltip.size() && j <= i + 2; j++) {
                        String next = extractBuff(clean(tooltip.get(j)));
                        if (next != null) return next;
                    }
                }
            }
        }
        return null;
    }

    private static String extractBuff(String line) {
        if (line == null) return null;
        String lower = line.toLowerCase(Locale.ROOT);
        if (!(lower.contains("mining speed") || lower.contains("mining fortune")
                || lower.contains("powder") || lower.contains("pickaxe")
                || lower.contains("goblin") || lower.contains("titanium"))) return null;

        int colon = line.indexOf(':');
        if (colon >= 0) line = line.substring(colon + 1).trim();
        line = line.replaceFirst("(?i)^(active|current|today'?s|new)\\s+(sky mall\\s+)?buff\\s*:?\\s*", "").trim();
        return line.isEmpty() ? null : line;
    }

    private static String clean(String value) {
        if (value == null) return null;
        return EnumChatFormatting.getTextWithoutFormattingCodes(value).trim();
    }

    private static void closeQueryMenu(Minecraft mc) {
        if (mc.thePlayer != null && mc.thePlayer.openContainer != mc.thePlayer.inventoryContainer) {
            mc.thePlayer.closeScreen();
        }
    }

    public static void reset() {
        queryPending = false;
        queryStartedAt = 0L;
        nextCheckAt = 0L;
        lastBuff = "";
    }
}
