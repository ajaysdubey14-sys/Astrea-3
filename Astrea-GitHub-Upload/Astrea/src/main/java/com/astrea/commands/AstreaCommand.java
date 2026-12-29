package com.astrea.commands;

import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import com.astrea.events.TickEvents;
import com.astrea.feature.Category;
import com.astrea.feature.Feature;
import com.astrea.gui.AstreaGUI;
import com.astrea.hud.HudEditor;
import com.astrea.utils.ChatUtils;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

public class AstreaCommand extends CommandBase {
    private long resetAsked;

    @Override
    public String getCommandName() {
        return "astrea";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/astrea [help|slayer|dungeon|hud|reload|reset|debug|toggle <feature>]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
        if (sub.isEmpty()) {
            TickEvents.open(new AstreaGUI());
        } else if (sub.equals("slayer")) {
            TickEvents.open(new AstreaGUI(Category.SLAYER));
        } else if (sub.equals("dungeon")) {
            TickEvents.open(new AstreaGUI(Category.DUNGEONS));
        } else if (sub.equals("hud")) {
            TickEvents.open(new HudEditor());
        } else if (sub.equals("reload")) {
            AstreaCore.get().config().load();
            ChatUtils.send("Config reloaded");
        } else if (sub.equals("reset")) {
            reset();
        } else if (sub.equals("debug")) {
            Features.debug.value = !Features.debug.value;
            AstreaCore.get().config().save();
            ChatUtils.send("Debug logging " + (Features.debug.value ? "on" : "off"));
        } else if (sub.equals("toggle") && args.length > 1) {
            toggle(args[1]);
        } else {
            ChatUtils.send(getCommandUsage(sender));
        }
    }

    private void toggle(String id) {
        StringBuilder ids = new StringBuilder();
        for (Feature f : Features.REGISTRY.all()) {
            if (!f.toggleable) {
                continue;
            }
            if (f.id.equalsIgnoreCase(id)) {
                f.setEnabled(!f.enabled());
                AstreaCore.get().config().save();
                AstreaCore.get().debug("feature " + f.id + " enabled=" + f.enabled());
                ChatUtils.send(f.name + (f.enabled() ? " enabled" : " disabled"));
                return;
            }
            ids.append(' ').append(f.id);
        }
        ChatUtils.send("Unknown feature. Try:" + ids);
    }

    private void reset() {
        if (System.currentTimeMillis() - resetAsked > 10000) {
            resetAsked = System.currentTimeMillis();
            ChatUtils.send("Run /astrea reset again within 10 seconds to reset all settings");
            return;
        }
        resetAsked = 0;
        for (Feature f : Features.REGISTRY.all()) {
            f.reset();
        }
        AstreaCore.get().config().save();
        ChatUtils.send("Settings reset");
    }
}
