package com.astrea.events;

import com.astrea.gui.AstreaGUI;
import com.astrea.hud.HudEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

public class KeyEvents {
    private final KeyBinding menu = new KeyBinding("Open Astrea", Keyboard.KEY_RSHIFT, "Astrea");
    private final KeyBinding editor = new KeyBinding("Open HUD editor", Keyboard.KEY_NONE, "Astrea");

    public KeyEvents() {
        ClientRegistry.registerKeyBinding(menu);
        ClientRegistry.registerKeyBinding(editor);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent event) {
        if (menu.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(new AstreaGUI());
        } else if (editor.isPressed()) {
            Minecraft.getMinecraft().displayGuiScreen(new HudEditor());
        }
    }
}
