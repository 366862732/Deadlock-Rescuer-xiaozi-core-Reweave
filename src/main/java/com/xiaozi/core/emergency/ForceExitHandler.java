package com.xiaozi.core.emergency;

import com.xiaozi.core.XiaoZiCoreMod;
import com.xiaozi.core.config.XiaoZiCoreConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Map;

public class ForceExitHandler {
    public static void startCountdownAndKill(MinecraftServer server) {
        int countdown = XiaoZiCoreConfig.COUNTDOWN.get();
        
        for (int i = countdown; i > 0; i--) {
            try {
                XiaoZiCoreMod.LOGGER.warn("Force exit in {} seconds...", i);
                if (server != null && server.getPlayerList() != null) {
                    server.getPlayerList().broadcastSystemMessage(
                        Component.literal("§c[看门狗] " + i + " 秒后强制结束进程！"), false);
                }
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                break;
            }
        }

        // 打印现场
        dumpThreadStacks();

        XiaoZiCoreMod.LOGGER.error(">>> FORCE TERMINATING <<<");
        // 绕过所有 JVM 关闭钩子，直接强杀进程
        Runtime.getRuntime().halt(1);
    }

    private static void dumpThreadStacks() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== XIAOZI WATCHDOG CRASH DUMP ===\n");
        sb.append("Time: ").append(Instant.now()).append("\n");
        for (Map.Entry<Thread, StackTraceElement[]> entry : Thread.getAllStackTraces().entrySet()) {
            Thread t = entry.getKey();
            sb.append("\nThread: ").append(t.getName()).append(" (State: ").append(t.getState()).append(")\n");
            for (StackTraceElement e : entry.getValue()) {
                sb.append("\tat ").append(e).append("\n");
            }
        }
        
        try {
            Path dumpDir = Paths.get("crash-reports", "watchdog_dumps");
            Files.createDirectories(dumpDir);
            Path dumpFile = dumpDir.resolve("watchdog_dump_" + System.currentTimeMillis() + ".txt");
            Files.writeString(dumpFile, sb.toString());
            XiaoZiCoreMod.LOGGER.info("Thread dump saved to: {}", dumpFile);
        } catch (IOException e) {
            XiaoZiCoreMod.LOGGER.error("Failed to save thread dump", e);
        }
    }
}