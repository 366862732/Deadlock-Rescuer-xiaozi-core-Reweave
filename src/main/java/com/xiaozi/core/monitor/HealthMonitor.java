package com.xiaozi.core.monitor;

import com.xiaozi.core.XiaoZiCoreMod;
import com.xiaozi.core.config.XiaoZiCoreConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.chat.Component;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class HealthMonitor {
    private static volatile MinecraftServer currentServer;
    private static long lastTick = -1;
    private static long lastTickTime = System.currentTimeMillis();
    private static boolean isEmergency = false;
    
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "XiaoZi-Watchdog");
        t.setDaemon(true);
        return t;
    });

    public static void onServerStarted(MinecraftServer server) {
        currentServer = server;
        lastTick = server.getTickCount();
        lastTickTime = System.currentTimeMillis();
        isEmergency = false;
        
        int interval = XiaoZiCoreConfig.CHECK_INTERVAL.get();
        SCHEDULER.scheduleAtFixedRate(HealthMonitor::checkHealth, 0, interval, TimeUnit.SECONDS);
        XiaoZiCoreMod.LOGGER.info("XiaoZi Watchdog started.");
    }

    public static void onServerStopped(MinecraftServer server) {
        currentServer = null;
        SCHEDULER.shutdownNow();
        XiaoZiCoreMod.LOGGER.info("XiaoZi Watchdog stopped.");
    }

    // 在类里加上这个字段（如果还没有的话）
    private static int stuckCount = 0;

    private static void checkHealth() {
        if (currentServer == null || isEmergency) return;

        // 获取当前 Tick
        long currentTick = currentServer.getTickCount();
        long now = System.currentTimeMillis();

        if (currentTick == lastTick) {
            stuckCount++;
            long stuckDuration = now - lastTickTime;

            // 从配置读取阈值，默认 33 秒
            int thresholdSeconds = XiaoZiCoreConfig.STUCK_THRESHOLD.get();

            // 卡住超过阈值，且服务器仍在运行
            if (stuckDuration >= thresholdSeconds * 1000L && currentServer.isRunning()) {
                // 尝试判断 Server 线程状态（可选，增加准确性）
                Thread serverThread = Thread.getAllStackTraces().keySet().stream()
                        .filter(t -> t.getName().equals("Server thread"))
                        .findFirst().orElse(null);

                triggerEmergency("Server tick stuck for " + (stuckDuration / 1000) + "s (stuckCount=" + stuckCount + "). Thread state: " +
                        (serverThread != null ? serverThread.getState() : "UNKNOWN"));
            }
        } else {
            lastTick = currentTick;
            lastTickTime = now;
            stuckCount = 0; // Tick 动了，重置计数
        }
    }

    private static void triggerEmergency(String reason) {
        isEmergency = true;
        XiaoZiCoreMod.LOGGER.error("!!! WATCHDOG TRIGGERED: {} !!!", reason);
        
        if (XiaoZiCoreConfig.SHOW_CHAT_WARNING.get() && currentServer != null) {
            currentServer.getPlayerList().broadcastSystemMessage(
                Component.literal("§c§l[看门狗] 检测到服务器假死！正在紧急备份存档..."), false);
        }

        // 启动独立的线程进行备份和退出
        new Thread(() -> {
            com.xiaozi.core.emergency.EmergencySaver.backupWorld(currentServer);
            com.xiaozi.core.emergency.ForceExitHandler.startCountdownAndKill(currentServer);
        }, "XiaoZi-Emergency-Worker").start();
    }
}