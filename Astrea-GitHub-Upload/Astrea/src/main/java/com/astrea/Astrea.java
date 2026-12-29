package com.astrea;

import com.astrea.core.AstreaCore;
import com.astrea.commands.AstreaHelpCommand;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = Astrea.MODID, name = Astrea.NAME, version = Astrea.VERSION,
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class Astrea {
    public static final String MODID = "astrea";
    public static final String NAME = "Astrea";
    public static final String VERSION = "0.2.1";

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        AstreaCore.get().preInit(event.getModConfigurationDirectory(), event.getModLog());
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        AstreaCore.get().init();
        net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(new AstreaHelpCommand());
    }
}
