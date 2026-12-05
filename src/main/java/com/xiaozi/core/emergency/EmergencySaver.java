package com.xiaozi.core.emergency;

import com.xiaozi.core.XiaoZiCoreMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.*;
import java.time.Instant;

public class EmergencySaver {
    public static void backupWorld(MinecraftServer server) {
        if (server == null) return;
        XiaoZiCoreMod.LOGGER.info("Starting emergency world backup...");
        try {
            Path worldDir = server.getWorldPath(LevelResource.ROOT);
            Path backupDir = Paths.get("crash-reports", "emergency_backups", "backup_" + Instant.now().toString().replace(":", "-"));
            
            copyDirectory(worldDir, backupDir);
            
            XiaoZiCoreMod.LOGGER.info("Emergency backup completed at: {}", backupDir);
            if (server.getPlayerList() != null) {
                server.getPlayerList().broadcastSystemMessage(
                    net.minecraft.network.chat.Component.literal("§e[看门狗] 存档已备份至 crash-reports/emergency_backups"), false);
            }
        } catch (Exception e) {
            XiaoZiCoreMod.LOGGER.error("Emergency backup failed!", e);
        }
    }

    private static void copyDirectory(Path source, Path target) throws Exception {
        Files.walk(source).forEach(path -> {
            try {
                Path dest = target.resolve(source.relativize(path));
                if (Files.isDirectory(path)) {
                    Files.createDirectories(dest);
                } else {
                    // 复制时忽略已存在的锁文件，防止卡死
                    Files.copy(path, dest, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception e) {
                XiaoZiCoreMod.LOGGER.warn("Skipped locked file: {}", path);
            }
        });
    }
}