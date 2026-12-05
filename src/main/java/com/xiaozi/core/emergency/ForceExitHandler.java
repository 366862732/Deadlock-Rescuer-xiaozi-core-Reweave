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
    private static void printFriendlyGuide() {
        XiaoZiCoreMod.LOGGER.error("");
        XiaoZiCoreMod.LOGGER.error("--------------------------------------------");
        XiaoZiCoreMod.LOGGER.error("  [假死拯救者] 游戏已因服务器死锁被强制结束。");
        XiaoZiCoreMod.LOGGER.error("");
        XiaoZiCoreMod.LOGGER.error("   存档已备份至:");
        XiaoZiCoreMod.LOGGER.error("     crash-reports/emergency_backups/");
        XiaoZiCoreMod.LOGGER.error("");
        XiaoZiCoreMod.LOGGER.error("   想快速知道是哪个模组干的？");
        XiaoZiCoreMod.LOGGER.error("安装OBA模组https://www.mcmod.cn/class/32286.html");
        XiaoZiCoreMod.LOGGER.error("     1.重新进游戏后，在游戏中重新触发问题，让它自然强制退出");
        XiaoZiCoreMod.LOGGER.error("     2.然后查看 logs/oba-report-*.txt（OBA 报告通俗易懂）");
        XiaoZiCoreMod.LOGGER.error("");
        XiaoZiCoreMod.LOGGER.error("   想深入分析死锁原因？");
        XiaoZiCoreMod.LOGGER.error("     - 把本模组生成的线程转储和游戏日志<比如logs下的debug.log和latest.log>发给 AI 或开发者:");
        XiaoZiCoreMod.LOGGER.error("       crash-reports/watchdog_dumps/");
        XiaoZiCoreMod.LOGGER.error("     - 附带 crash-reports/ 下的完整日志效果更佳");
        XiaoZiCoreMod.LOGGER.error("---------------------------------------------");
        XiaoZiCoreMod.LOGGER.error("");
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