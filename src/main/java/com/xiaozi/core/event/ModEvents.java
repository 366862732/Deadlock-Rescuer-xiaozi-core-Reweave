package com.xiaozi.core.event;

import com.xiaozi.core.XiaoZiCoreMod;
import com.xiaozi.core.monitor.HealthMonitor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@EventBusSubscriber(modid = XiaoZiCoreMod.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class ModEvents {

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        HealthMonitor.onServerStarted(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        HealthMonitor.onServerStopped(event.getServer());
    }
}