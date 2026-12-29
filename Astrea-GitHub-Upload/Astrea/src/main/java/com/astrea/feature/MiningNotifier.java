package com.astrea.feature;

import com.astrea.core.Features;
import com.astrea.utils.ChatUtils;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;

import java.util.Locale;

/** Relays the active Sky Mall buff when the server announces its daily change. */
public final class MiningNotifier {
    private static boolean waitingForBuff;
    private static long waitingSince;
    private static long lastAlertAt;
    private static String lastBuff = "";

    private MiningNotifier() {}

    public static void onChat(ClientChatReceivedEvent event) {
        if (event == null || event.type == 2 || Features.mining == null
                || !Features.mining.enabled() || Features.skyMallNotifier == null
                || !Features.skyMallNotifier.value) return;

        String message = EnumChatFormatting.getTextWithoutFormattingCodes(
                event.message.getUnformattedText());
        if (message == null || message.trim().isEmpty()) return;

        long now = System.currentTimeMillis();
        if (waitingForBuff && now - waitingSince > 8000L) waitingForBuff = false;

        String lower = message.toLowerCase(Locale.ROOT);
        boolean skyMallAnnouncement = lower.contains("sky mall")
                && (lower.contains("buff") || lower.contains("perk"));
        if (skyMallAnnouncement) {
            waitingForBuff = true;
            waitingSince = now;
        }

        String buff = extractBuff(message);
        if (buff == null && waitingForBuff) {
            // Some server versions send the Sky Mall heading and the actual buff
            // as separate chat components/messages.
            buff = extractBuffFromStandaloneLine(message);
        }
        if (buff == null || buff.trim().isEmpty()) return;

        waitingForBuff = false;
        buff = buff.trim();
        if (buff.equalsIgnoreCase(lastBuff) && now - lastAlertAt < 30000L) return;
        lastBuff = buff;
        lastAlertAt = now;
        ChatUtils.send("Sky Mall perk: " + buff);
    }

    private static String extractBuff(String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        int marker = lower.indexOf("new buff:");
        if (marker < 0) return null;
        return firstLine(message.substring(marker + "new buff:".length()));
    }

    private static String extractBuffFromStandaloneLine(String message) {
        String trimmed = message.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("new buff:")) return null;
        return firstLine(trimmed.substring("new buff:".length()));
    }

    private static String firstLine(String value) {
        String cleaned = value.replace('\r', '\n');
        int newline = cleaned.indexOf('\n');
        if (newline >= 0) cleaned = cleaned.substring(0, newline);
        return cleaned.trim();
    }
}
