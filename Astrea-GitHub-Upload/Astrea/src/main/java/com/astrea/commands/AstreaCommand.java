package com.astrea.commands;

import com.astrea.core.AstreaCore;
import com.astrea.core.Features;
import com.astrea.events.TickEvents;
import com.astrea.feature.Category;
import com.astrea.feature.Feature;
import com.astrea.feature.TimerManager;
import com.astrea.feature.ReminderManager;
import com.astrea.compatibility.FakepixelDetector;
import com.astrea.gui.AstreaGUI;
import com.astrea.gui.NameStudioGUI;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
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
        return "/astrea [nc|namechange|slayer|hud|timer|countdown|reload|reset|debug|toggle <feature>]";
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
        } else if (sub.equals("nc") || sub.equals("namechange")) {
            ItemStack held = Minecraft.getMinecraft().thePlayer == null ? null : Minecraft.getMinecraft().thePlayer.getHeldItem();
            if (held == null) ChatUtils.send("Hold an item in your main hand first.");
            else TickEvents.open(new NameStudioGUI(held, Minecraft.getMinecraft().thePlayer.inventory.currentItem));
        } else if (sub.equals("hud")) {
            TickEvents.open(new HudEditor());
        } else if (sub.equals("timer")) {
            timer(sender, args);
        } else if (sub.equals("countdown")) {
            countdown(args);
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

    private void countdown(String[] args) {
        if (args.length < 3) {
            ChatUtils.send("Usage: /astrea countdown <1-5> <time|0 to clear>");
            return;
        }
        int slot;
        try { slot = Integer.parseInt(args[1]); }
        catch (NumberFormatException e) { ChatUtils.send("Countdown slot must be 1 to 5"); return; }
        if (slot < 1 || slot > 5) { ChatUtils.send("Countdown slot must be 1 to 5"); return; }
        if ("0".equals(args[2])) {
            ChatUtils.send(ReminderManager.clearCountdown(slot) ? "Cleared reminder slot " + slot : "Slot " + slot + " is already empty");
            return;
        }
        long seconds = ReminderManager.parseDuration(join(args, 2));
        if (seconds <= 0 || seconds > 21600) {
            ChatUtils.send("Use a valid duration from 1s up to 6h (e.g. 15m or 1h30m)");
            return;
        }
        if (!Features.reminders.enabled()) { ChatUtils.send("Enable reminders first: /astrea toggle reminders"); return; }
        if (!FakepixelDetector.onSkyblock()) { ChatUtils.send("Countdown reminders can only be started in SkyBlock"); return; }
        if (!ReminderManager.startCountdown(slot, seconds)) {
            ChatUtils.send("Reminder slot " + slot + " is occupied. Clear it with /astrea countdown " + slot + " 0 first.");
            return;
        }
        ChatUtils.send("Started hidden reminder " + slot + " for " + join(args, 2));
    }

    private void timer(ICommandSender sender, String[] args) {
        if (!Features.timers.enabled()) {
            ChatUtils.send("Enable the Timers feature first: /astrea toggle timers");
            return;
        }
        if (args.length < 2) {
            ChatUtils.send("Timer commands: start [name], start <slot>, stop <slot>, resume <slot>, restart <slot|all>, reset <slot>, list");
            return;
        }
        String action = args[1].toLowerCase(java.util.Locale.ROOT);
        if (action.equals("start")) {
            if (!FakepixelDetector.onSkyblock()) {
                ChatUtils.send("Timers can only be started in SkyBlock");
                return;
            }
            String name = args.length > 2 ? join(args, 2) : null;
            if (args.length > 2) {
                int requested = parseTimerSlot(args[2]);
                if (requested > 0 && args.length == 3) {
                    ChatUtils.send(TimerManager.start(requested) ? "Resumed timer " + requested : "Cannot resume timer " + requested);
                    return;
                }
            }
            int slot = TimerManager.start(name);
            ChatUtils.send(slot < 0 ? "You already have 5 timers. Stop or reset one first."
                    : "Started timer " + slot + (name == null ? "" : ": " + name));
        } else if (action.equals("resume")) {
            if (args.length < 3) { ChatUtils.send("Choose a timer slot from 1 to 5"); return; }
            int slot = parseTimerSlot(args[2]);
            ChatUtils.send(slot > 0 && TimerManager.start(slot) ? "Resumed timer " + slot : "Cannot resume timer " + args[2]);
        } else if (action.equals("restart")) {
            if (args.length < 3) { ChatUtils.send("Choose a timer slot or 'all'"); return; }
            if ("all".equalsIgnoreCase(args[2])) {
                for (int i = 1; i <= 5; i++) TimerManager.restart(i);
                ChatUtils.send("Restarted all existing timers");
            } else {
                int slot = parseTimerSlot(args[2]);
                ChatUtils.send(slot > 0 && TimerManager.restart(slot) ? "Restarted timer " + slot : "No timer in slot " + args[2]);
            }
        } else if (action.equals("stop") || action.equals("reset")) {
            if (args.length < 3) {
                ChatUtils.send("Choose a timer slot from 1 to 5");
                return;
            }
            int slot;
            try { slot = Integer.parseInt(args[2]); }
            catch (NumberFormatException e) { ChatUtils.send("Timer slot must be 1 to 5"); return; }
            boolean ok = action.equals("stop") ? TimerManager.stop(slot) : TimerManager.reset(slot);
            ChatUtils.send(ok ? (action.equals("stop") ? "Stopped timer " : "Reset timer ") + slot
                    : "No timer in slot " + slot);
        } else if (action.equals("list")) {
            String[] lines = TimerManager.hudLines(false);
            for (String line : lines) ChatUtils.send(line);
        } else {
            ChatUtils.send("Timer commands: /astrea timer start [name], stop <1-5>, reset <1-5>, list");
        }
    }

    private static int parseTimerSlot(String value) {
        try { int slot = Integer.parseInt(value); return slot >= 1 && slot <= 5 ? slot : -1; }
        catch (NumberFormatException e) { return -1; }
    }

    private static String join(String[] args, int start) {
        StringBuilder result = new StringBuilder();
        for (int i = start; i < args.length; i++) {
            if (result.length() > 0) result.append(' ');
            result.append(args[i]);
        }
        return result.toString();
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
