package com.astrea.core;

import com.astrea.commands.AstreaCommand;
import com.astrea.config.ConfigManager;
import com.astrea.events.ChatEvents;
import com.astrea.events.KeyEvents;
import com.astrea.events.TickEvents;
import com.astrea.events.WorldEvents;
import com.astrea.hud.HudRenderer;
import com.astrea.feature.NameStudio;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import org.apache.logging.log4j.Logger;

import java.io.File;

public final class AstreaCore {
    private static final AstreaCore INSTANCE = new AstreaCore();

    private Logger logger;
    private ConfigManager config;

    private AstreaCore() {
    }

    public static AstreaCore get() {
        return INSTANCE;
    }

    public void preInit(File configDir, Logger log) {
        logger = log;
        Features.register();
        config = new ConfigManager(new File(configDir, "astrea"), Features.REGISTRY, log);
        config.load();
    }

    public void init() {
        MinecraftForge.EVENT_BUS.register(new ChatEvents());
        MinecraftForge.EVENT_BUS.register(new TickEvents());
        MinecraftForge.EVENT_BUS.register(new WorldEvents());
        MinecraftForge.EVENT_BUS.register(new HudRenderer());
        MinecraftForge.EVENT_BUS.register(new KeyEvents());
        MinecraftForge.EVENT_BUS.register(new NameStudio());
        ClientCommandHandler.instance.registerCommand(new AstreaCommand());
    }

    public ConfigManager config() {
        return config;
    }

    public void error(String message, Throwable cause) {
        logger.error(message, cause);
    }

    public void debug(String message) {
        if (Features.debug.value) {
            logger.info("[debug] " + message);
        }
    }
}
