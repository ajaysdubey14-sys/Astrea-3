package com.astrea.events;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.AstreaCore;
import com.astrea.feature.SlayerTracker;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Logs server messages in debug mode and forwards Slayer messages to the tracker. */
public class ChatEvents {
    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (event.type != 2 && FakepixelDetector.onFakepixel()) {
            AstreaCore.get().debug("chat: " + EnumChatFormatting.getTextWithoutFormattingCodes(
                    event.message.getUnformattedText()));
            SlayerTracker.onChat(event);
            com.astrea.feature.SlayerRngMeter.onChat(event.message.getUnformattedText());
        }
    }
}
