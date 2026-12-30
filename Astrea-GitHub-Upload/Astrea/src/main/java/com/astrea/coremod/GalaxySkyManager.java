package com.astrea.coremod;

import com.astrea.core.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.client.IRenderHandler;

/** Installs the galaxy renderer only while its preset is selected and restores the prior renderer. */
public final class GalaxySkyManager {
    private static final GalaxySkyRenderer RENDERER = new GalaxySkyRenderer();
    private static WorldProvider activeProvider;
    private static IRenderHandler previousRenderer;

    private GalaxySkyManager() {}

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        WorldProvider provider = mc.theWorld == null ? null : mc.theWorld.provider;
        boolean galaxy = provider != null && Features.customSky != null && Features.customSky.enabled()
                && Features.skyPreset != null && "Galaxy Night".equals(Features.skyPreset.get());

        if (provider != activeProvider) {
            restore();
            activeProvider = provider;
            if (provider != null) previousRenderer = provider.getSkyRenderer();
        }

        if (provider == null) return;
        if (galaxy) {
            if (provider.getSkyRenderer() != RENDERER) provider.setSkyRenderer(RENDERER);
        } else if (provider.getSkyRenderer() == RENDERER) {
            provider.setSkyRenderer(previousRenderer);
        }
    }

    public static void reset() {
        restore();
        activeProvider = null;
        previousRenderer = null;
    }

    private static void restore() {
        if (activeProvider != null && activeProvider.getSkyRenderer() == RENDERER) {
            activeProvider.setSkyRenderer(previousRenderer);
        }
    }
}
