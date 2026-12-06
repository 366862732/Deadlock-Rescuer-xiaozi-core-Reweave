package com.xiaozi.core;

import com.xiaozi.core.config.XiaoZiCoreConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(XiaoZiCoreMod.MOD_ID)
public class XiaoZiCoreMod {
    public static final String MOD_ID = "xiaozi_core";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public XiaoZiCoreMod(IEventBus modEventBus, ModContainer modContainer) {
        // 注册配置
        modContainer.registerConfig(ModConfig.Type.COMMON, XiaoZiCoreConfig.SPEC);
        LOGGER.info("XiaoZiCore initialized for NeoForge.");
    }
}
