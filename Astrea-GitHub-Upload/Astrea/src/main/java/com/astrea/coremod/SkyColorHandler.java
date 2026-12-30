package com.astrea.coremod;

import com.astrea.core.Features;
import net.minecraft.util.Vec3;

/** Replaces only the colour returned for the rendered sky. */
public final class SkyColorHandler {
    private SkyColorHandler() {
    }

    public static Vec3 override(Vec3 vanilla) {
        if (vanilla == null || Features.customSky == null || !Features.customSky.enabled()
                || Features.skyPreset == null) {
            return vanilla;
        }

        String preset = Features.skyPreset.get();
        if ("Cherry".equals(preset)) {
            return rgb(0xF2A6C8);
        }
        if ("Aether Blue".equals(preset)) {
            return rgb(0x66D9F2);
        }
        if ("Galaxy Night".equals(preset)) {
            return rgb(0x211044);
        }
        if ("Vanilla Night".equals(preset)) {
            return rgb(0x0C1026);
        }
        return vanilla;
    }

    /** Keeps decorative stars visible for selected presets on fixed-day servers. */
    public static float overrideStarBrightness(float vanilla) {
        if (Features.customSky == null || !Features.customSky.enabled()
                || Features.skyPreset == null) {
            return vanilla;
        }
        String preset = Features.skyPreset.get();
        if ("Aether Blue".equals(preset) || "Galaxy Night".equals(preset)
                || "Vanilla Night".equals(preset)) {
            return 1.0F;
        }
        return vanilla;
    }
    private static Vec3 rgb(int colour) {
        return new Vec3(((colour >> 16) & 255) / 255.0D,
                ((colour >> 8) & 255) / 255.0D,
                (colour & 255) / 255.0D);
    }
}
