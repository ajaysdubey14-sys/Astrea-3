package com.astrea.events;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.Features;
import com.astrea.feature.ActivityLog;
import com.astrea.feature.SlayerTracker;
import com.astrea.feature.MiningNotifier;
import com.astrea.feature.TimerManager;
import com.astrea.hud.HudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiChat;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public class TickEvents {
    private static GuiScreen pending;
    private int ticks;
    private final DebugProbe probe = new DebugProbe();

    public static void open(GuiScreen screen) {
        pending = screen;
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        MiningNotifier.onGuiOpen(event);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (pending != null) {
            Minecraft.getMinecraft().displayGuiScreen(pending);
            pending = null;
        }
        if (++ticks >= Features.detectionTicks.get()) {
            ticks = 0;
            boolean before = FakepixelDetector.onSkyblock();
            FakepixelDetector.update();
            probe.run();
            if (!before && FakepixelDetector.onSkyblock()) {
                ActivityLog.add("SkyBlock detected");
                if (Features.serverAlerts.enabled()) {
                    HudRenderer.toast("Astrea: SkyBlock detected", Features.alertSeconds.get());
                    if (Features.alertSound.value && Minecraft.getMinecraft().thePlayer != null) {
                        Minecraft.getMinecraft().thePlayer.playSound("random.orb", 0.6F, 1.0F);
                    }
                }
            }
        }
        if (Features.timers != null && Features.timers.enabled()) {
            TimerManager.tick(FakepixelDetector.onSkyblock(), Minecraft.getMinecraft().currentScreen instanceof GuiChat);
        } else {
            TimerManager.stopAll();
        }
        SlayerTracker.tick();
        MiningNotifier.tick();
    }
}
