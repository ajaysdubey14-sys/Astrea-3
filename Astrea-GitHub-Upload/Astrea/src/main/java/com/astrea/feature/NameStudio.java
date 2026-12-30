package com.astrea.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/** Client-only tooltip renames. Custom names are never written to server item NBT. */
public final class NameStudio {
    private static final Map<String, String> TYPE_NAMES = new HashMap<String, String>();
    private static final Map<String, String> ITEM_NAMES = new HashMap<String, String>();
    private static boolean loaded;
    private static boolean typeEnabled = true;
    private static boolean itemEnabled = true;

    private static File file() {
        return new File(new File(net.minecraft.client.Minecraft.getMinecraft().mcDataDir, "config/astrea"),
                "name-studio.json");
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        File file = file();
        if (!file.isFile()) return;
        try {
            JsonObject root = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("typeEnabled")) typeEnabled = root.get("typeEnabled").getAsBoolean();
            if (root.has("itemEnabled")) itemEnabled = root.get("itemEnabled").getAsBoolean();
            readMap(root, "types", TYPE_NAMES);
            readMap(root, "items", ITEM_NAMES);
        } catch (Exception ignored) {
            // A damaged optional local file should not prevent Minecraft from starting.
        }
    }

    private static void readMap(JsonObject root, String key, Map<String, String> target) {
        if (!root.has(key) || !root.get(key).isJsonObject()) return;
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject(key).entrySet()) {
            if (entry.getValue().isJsonPrimitive()) target.put(entry.getKey(), entry.getValue().getAsString());
        }
    }

    public static void save() {
        load();
        JsonObject root = new JsonObject();
        root.addProperty("typeEnabled", typeEnabled);
        root.addProperty("itemEnabled", itemEnabled);
        Gson gson = new Gson();
        root.add("types", gson.toJsonTree(TYPE_NAMES));
        root.add("items", gson.toJsonTree(ITEM_NAMES));
        File file = file();
        File parent = file.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) return;
        File temp = new File(file.getPath() + ".tmp");
        try {
            Files.write(temp.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(root)
                    .getBytes(StandardCharsets.UTF_8));
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
        }
    }

    public static boolean isTypeEnabled() { load(); return typeEnabled; }
    public static boolean isItemEnabled() { load(); return itemEnabled; }
    public static void setTypeEnabled(boolean value) { load(); typeEnabled = value; save(); }
    public static void setItemEnabled(boolean value) { load(); itemEnabled = value; save(); }

    public static String typeKey(ItemStack stack) {
        if (stack == null) return "";
        ResourceLocation id = (ResourceLocation) Item.itemRegistry.getNameForObject(stack.getItem());
        return (id == null ? "unknown" : id.toString()) + "#" + stack.getMetadata();
    }

    /** Slot plus item NBT distinguishes identical-looking stacks in the player's inventory. */
    public static String itemKey(ItemStack stack, int slot) {
        if (stack == null) return "";
        String nbt = stack.hasTagCompound() ? stack.getTagCompound().toString() : "";
        return slot + "|" + typeKey(stack) + "#" + nbt;
    }

    public static String getTypeName(ItemStack stack) {
        load();
        return TYPE_NAMES.get(typeKey(stack));
    }

    public static String getItemName(ItemStack stack, int slot) {
        load();
        return ITEM_NAMES.get(itemKey(stack, slot));
    }

    public static void setTypeName(ItemStack stack, String name) {
        load();
        if (name == null || name.trim().isEmpty()) TYPE_NAMES.remove(typeKey(stack));
        else TYPE_NAMES.put(typeKey(stack), name);
        save();
    }

    public static void setItemName(ItemStack stack, int slot, String name) {
        load();
        if (name == null || name.trim().isEmpty()) ITEM_NAMES.remove(itemKey(stack, slot));
        else ITEM_NAMES.put(itemKey(stack, slot), name);
        save();
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (event.itemStack == null) return;
        load();
        int slot = -1;
        net.minecraft.client.entity.EntityPlayerSP player = net.minecraft.client.Minecraft.getMinecraft().thePlayer;
        if (player != null) {
            for (int i = 0; i < player.inventory.mainInventory.length; i++) {
                if (player.inventory.mainInventory[i] == event.itemStack) {
                    slot = i;
                    break;
                }
            }
        }
        String custom = itemEnabled && slot >= 0 ? ITEM_NAMES.get(itemKey(event.itemStack, slot)) : null;
        if (custom == null && typeEnabled) custom = TYPE_NAMES.get(typeKey(event.itemStack));
        if (custom != null && !event.toolTip.isEmpty()) event.toolTip.set(0, custom);
    }
}
