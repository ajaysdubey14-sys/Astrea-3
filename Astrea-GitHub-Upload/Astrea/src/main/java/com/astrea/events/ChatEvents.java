package com.astrea.events;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.AstreaCore;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Logs server messages in debug mode, to collect Fakepixel's real chat patterns. */
public class ChatEvents {
    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (event.type != 2 && FakepixelDetector.onFakepixel()) {
            AstreaCore.get().debug("chat: " + EnumChatFormatting.getTextWithoutFormattingCodes(
                    event.message.getUnformattedText()));
        }
    }
}
