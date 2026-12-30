package com.astrea.commands;

import com.astrea.utils.ChatUtils;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;

public class AstreaHelpCommand extends CommandBase {
    @Override public String getCommandName() { return "astreahelp"; }
    @Override public String getCommandUsage(ICommandSender sender) { return "/astreahelp"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public boolean canCommandSenderUseCommand(ICommandSender sender) { return true; }
    @Override public void processCommand(ICommandSender sender, String[] args) {
        ChatUtils.send("§d§lASTREA §7— Quick commands");
        ChatUtils.send("§b/astrea §7Open the configuration menu");
        ChatUtils.send("§b/astrea hud §7Open the HUD editor");
        ChatUtils.send("§b/astrea nc §7Open Name Studio for your held item");
        ChatUtils.send("§b/astrea slayer §7Open Slayer settings");
        ChatUtils.send("§b/astrea timer start [name] §7Start a timer");
        ChatUtils.send("§b/astrea timer stop <1-5> §7Stop a timer");
        ChatUtils.send("§b/astrea timer list §7View all timer slots");
        ChatUtils.send("§b/astrea countdown <1-5> <time> §7Start a reminder (max 6h)");
        ChatUtils.send("§b/astrea countdown <1-5> 0 §7Clear a reminder slot");
        ChatUtils.send("§b/astrea reload §7Reload saved settings");
        ChatUtils.send("§b/astrea toggle <feature> §7Toggle a feature by its ID");
        ChatUtils.send("§b/astrea reset §7Reset settings (run twice within 10s)");
    }
}
