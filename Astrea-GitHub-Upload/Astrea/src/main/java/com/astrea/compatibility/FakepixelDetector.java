package com.astrea.compatibility;

import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.util.EnumChatFormatting;

import java.util.Locale;

public final class FakepixelDetector {
    private static boolean onFakepixel;
    private static boolean onSkyblock;

    private FakepixelDetector() {
    }

    public static boolean onFakepixel() {
        return onFakepixel;
    }

    public static boolean onSkyblock() {
        return onSkyblock;
    }

    public static void update() {
        Minecraft mc = Minecraft.getMinecraft();
        ServerData server = mc.getCurrentServerData();
        String wanted = Features.serverAddress.value.toLowerCase(Locale.ROOT);
        boolean fakepixel = server != null && server.serverIP.toLowerCase(Locale.ROOT).contains(wanted);

        boolean skyblock = false;
        if (fakepixel && mc.theWorld != null) {
            ScoreObjective sidebar = mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
            if (sidebar != null) {
                String title = EnumChatFormatting.getTextWithoutFormattingCodes(sidebar.getDisplayName());
                skyblock = title.toUpperCase(Locale.ROOT).contains(
                        Features.sidebarTitle.value.toUpperCase(Locale.ROOT));
            }
        }
        if (fakepixel != onFakepixel || skyblock != onSkyblock) {
            AstreaCore.get().debug("fakepixel=" + fakepixel + " skyblock=" + skyblock);
        }
        onFakepixel = fakepixel;
        onSkyblock = skyblock;
    }

    public static void reset() {
        onFakepixel = false;
        onSkyblock = false;
    }
}
