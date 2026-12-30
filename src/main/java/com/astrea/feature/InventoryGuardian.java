package com.astrea.feature;

import com.astrea.core.Features;
import com.astrea.hud.HudRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;

/** Low-cost inventory-full detection with one alert per full-inventory transition. */
public final class InventoryGuardian {
    private static boolean wasFull;

    private InventoryGuardian() {
    }

    public static void tick(boolean onSkyblock) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        if (!onSkyblock || player == null || player.inventory == null
                || Features.inventoryGuardian == null || !Features.inventoryGuardian.enabled()) {
            wasFull = false;
            return;
        }

        boolean full = true;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack == null) {
                full = false;
                break;
            }
        }

        if (full && !wasFull) {
            ActivityLog.add("Inventory is full");
            HudRenderer.toast("ASTREA: Inventory full", 4.0);
        }
        wasFull = full;
    }
}
