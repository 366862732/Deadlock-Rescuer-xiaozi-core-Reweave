package com.xiaozi.core.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class XiaoZiCoreConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue CHECK_INTERVAL;
    public static final ModConfigSpec.IntValue COUNTDOWN;
    public static final ModConfigSpec.BooleanValue SHOW_CHAT_WARNING;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        
        builder.comment("Watchdog Settings").push("watchdog");
        CHECK_INTERVAL = builder.defineInRange("checkIntervalSeconds", 2, 1, 60);
        COUNTDOWN = builder.defineInRange("emergencyCountdownSeconds", 10, 3, 60);
        SHOW_CHAT_WARNING = builder.define("showChatWarning", true);
        builder.pop();

        SPEC = builder.build();
    }
}