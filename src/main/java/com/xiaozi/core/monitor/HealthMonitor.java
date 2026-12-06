package com.xiaozi.core.monitor;

import com.xiaozi.core.XiaoZiCoreMod;
import com.xiaozi.core.config.XiaoZiCoreConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.lwjgl.glfw.GLFW;

public class HealthMonitor {
    private static volatile MinecraftServer currentServer;
    private static long lastTick = -1;
    private static long lastTickTime = System.currentTimeMillis();
    private static int stuckCount = 0;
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
        stuckCount = 0;
        isEmergency = false;

        int interval = XiaoZiCoreConfig.CHECK_INTERVAL.get();
        SCHEDULER.scheduleAtFixedRate(HealthMonitor::checkHealth, 0, interval, TimeUnit.SECONDS);
        XiaoZiCoreMod.LOGGER.info("XiaoZi Watchdog started (interval: {}s).", interval);
    }

    public static void onServerStopped(MinecraftServer server) {
        currentServer = null;
        SCHEDULER.shutdownNow();
        XiaoZiCoreMod.LOGGER.info("XiaoZi Watchdog stopped.");
    }

    private static void checkHealth() {
        if (currentServer == null || isEmergency) return;

        // 后台状态检测（线程安全包装）
        boolean isBackground = isGameInBackground();

        long currentTick = currentServer.getTickCount();
        long now = System.currentTimeMillis();

        if (currentTick == lastTick) {
            stuckCount++;
            long stuckDuration = now - lastTickTime;

            // 根据前后台动态选择阈值
            int thresholdSeconds = isBackground
                    ? XiaoZiCoreConfig.BACKGROUND_STUCK_THRESHOLD.get()  // 后台 120 秒
                    : XiaoZiCoreConfig.STUCK_THRESHOLD.get();            // 前台 33 秒

            if (stuckDuration >= thresholdSeconds * 1000L && currentServer.isRunning()) {
                Thread serverThread = Thread.getAllStackTraces().keySet().stream()
                        .filter(t -> t.getName().equals("Server thread"))
                        .findFirst().orElse(null);

                triggerEmergency("Server tick stuck for " + (stuckDuration / 1000) + "s (stuckCount=" + stuckCount +
                        ", background=" + isBackground + "). Thread state: " +
                        (serverThread != null ? serverThread.getState() : "UNKNOWN"));
            }
        } else {
            lastTick = currentTick;
            lastTickTime = now;
            stuckCount = 0; // Tick 动了，重置计数
        }
    }

    /**
     * 判断游戏窗口是否在后台
     * 线程安全：如果 GLFW 未初始化或任何异常，默认当作前台处理（宁可误杀也不放过真死锁）
     */
    private static boolean isGameInBackground() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getWindow() == null) return false;
            long handle = mc.getWindow().getWindow();
            return handle != 0 && GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_FOCUSED) == 0;
        } catch (Throwable t) {
            return false; // 查询失败时保守当作前台，宁可误杀也不放过真死锁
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