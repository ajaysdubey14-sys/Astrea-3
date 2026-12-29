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
        ChatUtils.send("§b/astrea §7Open the Config / Capes menu");
        ChatUtils.send("§b/astrea hud §7Open the HUD editor");
        ChatUtils.send("§b/astrea slayer §7Open Slayer settings");
        ChatUtils.send("§b/astrea timer start [name] §7Start a timer");
        ChatUtils.send("§b/astrea timer stop <1-5> §7Stop a timer");
        ChatUtils.send("§b/astrea rngtest <slayer> <drop> §7Test an RNG reveal");
        ChatUtils.send("§b/astrea toggle <feature> §7Toggle a feature by its ID");
        ChatUtils.send("§b/astrea reset §7Reset settings (run twice within 10s)");
    }
}
