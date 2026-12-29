package com.astrea.events;

import com.astrea.compatibility.FakepixelDetector;
import com.astrea.core.AstreaCore;
import com.astrea.feature.SlayerTracker;
import com.astrea.feature.MiningNotifier;
import com.astrea.feature.MiningNotifier;
import com.astrea.feature.TimerManager;
import com.astrea.hud.HudRenderer;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

public class WorldEvents {
    @SubscribeEvent
    public void onLoad(WorldEvent.Load event) {
        if (event.world.isRemote) {
            AstreaCore.get().debug("world loaded, dimension " + event.world.provider.getDimensionId());
        }
    }

    @SubscribeEvent
    public void onUnload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            AstreaCore.get().debug("world unloaded");
            cleanUp();
        }
    }

    @SubscribeEvent
    public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        FakepixelDetector.reset();
        SlayerTracker.reset();
        MiningNotifier.reset();
        TimerManager.stopAll();
    }

    private void cleanUp() {
        FakepixelDetector.reset();
        SlayerTracker.reset();
        TimerManager.stopAll();
        HudRenderer.clearToast();
        AstreaCore.get().config().saveIfDirty();
    }
}
