package com.astrea.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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

/** Client-only SkyBlock item-ID renames. Custom names are never written to server NBT. */
public final class NameStudio {
    private static final Map<String, String> ITEM_NAMES = new HashMap<String, String>();
    private static boolean loaded;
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
            if (root.has("itemEnabled")) itemEnabled = root.get("itemEnabled").getAsBoolean();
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
        root.addProperty("itemEnabled", itemEnabled);
        root.add("items", new Gson().toJsonTree(ITEM_NAMES));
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

    public static boolean isItemEnabled() { load(); return itemEnabled; }
    public static void setItemEnabled(boolean value) { load(); itemEnabled = value; save(); }

    /**
     * SkyBlock's ExtraAttributes.id distinguishes items such as HYPERION and GIANT_SWORD,
     * even though both use the vanilla iron-sword item. Fall back to vanilla ID + metadata
     * for ordinary items that do not carry a SkyBlock ID.
     */
    public static String itemKey(ItemStack stack) {
        if (stack == null) return "";
        if (stack.hasTagCompound()) {
            NBTTagCompound root = stack.getTagCompound();
            if (root.hasKey("ExtraAttributes", 10)) {
                NBTTagCompound extra = root.getCompoundTag("ExtraAttributes");
                String skyblockId = extra.getString("id");
                if (!skyblockId.isEmpty()) return "skyblock#" + skyblockId;
            }
        }
        ResourceLocation id = (ResourceLocation) Item.itemRegistry.getNameForObject(stack.getItem());
        return "vanilla#" + (id == null ? "unknown" : id.toString()) + "#" + stack.getMetadata();
    }

    public static String getItemName(ItemStack stack) {
        load();
        return ITEM_NAMES.get(itemKey(stack));
    }

    /** Used by the held-item name renderer as well as other vanilla display-name callers. */
    public static String overrideDisplayName(String vanilla, ItemStack stack) {
        load();
        if (!itemEnabled || stack == null) return vanilla;
        String custom = ITEM_NAMES.get(itemKey(stack));
        return custom == null ? vanilla : custom;
    }

    public static void setItemName(ItemStack stack, String name) {
        load();
        if (name == null || name.trim().isEmpty()) ITEM_NAMES.remove(itemKey(stack));
        else ITEM_NAMES.put(itemKey(stack), name);
        save();
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        if (event.itemStack == null) return;
        load();
        String custom = itemEnabled ? ITEM_NAMES.get(itemKey(event.itemStack)) : null;
        if (custom != null && !event.toolTip.isEmpty()) event.toolTip.set(0, custom);
    }
}
