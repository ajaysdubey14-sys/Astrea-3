package com.astrea.events;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumChatFormatting;

import java.util.HashSet;
import java.util.Set;

/** Debug mode only: logs the sidebar when it changes and each newly seen named entity. */
class DebugProbe {
    private final Set<String> seen = new HashSet<String>();
    private String lastSidebar = "";
    private Object world;

    void run() {
        Minecraft mc = Minecraft.getMinecraft();
        if (!Features.debug.value || mc.theWorld == null || !FakepixelDetector.onFakepixel()) {
            return;
        }
        if (world != mc.theWorld) {
            world = mc.theWorld;
            seen.clear();
            lastSidebar = "";
        }
        try {
            sidebar(mc.theWorld.getScoreboard());
            for (Entity entity : mc.theWorld.loadedEntityList) {
                if (entity.hasCustomName() && seen.size() < 500) {
                    String text = EntityList.getEntityString(entity) + " \""
                            + EnumChatFormatting.getTextWithoutFormattingCodes(entity.getCustomNameTag()) + "\"";
                    if (seen.add(entity.getEntityId() + " " + text)) {
                        AstreaCore.get().debug("entity: " + text);
                    }
                }
            }
        } catch (RuntimeException e) {
            AstreaCore.get().error("Debug probe failed", e);
        }
    }

    private void sidebar(Scoreboard board) {
        ScoreObjective objective = board.getObjectiveInDisplaySlot(1);
        if (objective == null) {
            return;
        }
        StringBuilder text = new StringBuilder(objective.getDisplayName());
        for (Score score : board.getSortedScores(objective)) {
            String name = score.getPlayerName();
            text.append(" | ").append(ScorePlayerTeam.formatPlayerName(board.getPlayersTeam(name), name));
        }
        String plain = EnumChatFormatting.getTextWithoutFormattingCodes(text.toString());
        if (!plain.equals(lastSidebar)) {
            lastSidebar = plain;
            AstreaCore.get().debug("sidebar: " + plain);
        }
    }
}
