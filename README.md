# Deadlock-Rescuer-xiaozi-core-Reweave

Deadlock-Rescuer-xiaozi-core-Reweave（项目代号 `CrashGuard`）是一个面向 Minecraft 1.21.x 的 NeoForge 服务端看门狗模组，用于检测服务器主线程假死，并在无法恢复时自动保存现场、备份存档、倒计时提示后强制结束进程。

> [!CAUTION]
> 触发紧急处理时，模组会调用 `Runtime.halt(1)`绕过 JVM 正常关闭流程直接结束游戏进程。请在生产环境使用前充分测试，并保留完整备份。

## 功能

- **服务器 Tick 假死检测**：定期检查 `Server thread` 的 Tick 是否持续停止。
- **前后台阈值区分**：游戏窗口位于前台和后台时可使用不同的卡顿判定时长。
- **紧急存档备份**：触发后复制世界目录到 `crash-reports/emergency_backups/`。
- **强制退出倒计时**：倒计时结束后强制终止进程，避免死锁或主线程永久阻塞。
- **线程现场转储**：在强制退出前保存所有线程及堆栈到 `crash-reports/watchdog_dumps/`。
- **紧急日志与诊断数据**：项目包含崩溃日志和诊断报告相关实现，可用于后续分析。
- **聊天警告**：检测到服务器假死时，可向在线玩家广播中文警告信息。

## 环境要求

- Minecraft `1.21.1` 至 `1.21.x`
- NeoForge `21.1+`
- Java `21`
- 支持集成服、专用服或单人整合包运行环境

当前源码主配置为：

- 模组 ID：`xiaozi_core`
- 模组版本：`1.0.0`
- NeoForge：`21.1.219`
- Minecraft：`1.21.1`

## 安装

1. 安装与对应 Minecraft 版本兼容的 NeoForge `21.1+`。
2. 安装 Java 21。
3. 将 `Deadlock-Rescuer-xiaozi-core-Reweave_v1.0.0_MC1.21.x.jar` 放入实例的 `mods` 目录。
4. 启动游戏或服务器。

预编译产物位于仓库的 `compiled/` 或 `publish/`目录中。

## 配置

首次启动后，NeoForge 会在以下位置生成或读取公共配置：

```text
config/xiaozi_core-common.toml
```

可配置项：

| 配置项 | 默认值 | 范围 | 说明 |
| --- | ---: | --- | --- |
| `watchdog.emergencyCountdownSeconds` | `10` 秒 | `3-60` | 触发紧急处理后强制退出前的倒计时 |
| `watchdog.checkIntervalSeconds` | `11` 秒 | `1-60` | 检查服务器 Tick 的间隔 |
| `watchdog.stuckThresholdSeconds` | `33` 秒 | `10-120` | 窗口位于前台时的卡顿阈值 |
| `watchdog.backgroundStuckThresholdSeconds` | `120` 秒 | `30-600` | 窗口位于后台时的卡顿阈值 |
| `watchdog.showChatWarning` | `true` | - | 是否向玩家广播假死警告 |

由于配置项会绑定到游戏运行目录，修改配置后需重启服务端或重新加载模组配置。

## 紧急处理流程

当服务器 Tick 长时间未变化时，模组会执行：

1. 后台或前台状态判定。
2. 按阈值确认服务器是否处于假死状态。
3. 广播紧急警告。
4. 将世界目录复制到紧急备份目录。
5. 保存线程堆栈转储。
6. 倒计时结束后以退出码 `1` 强制结束进程。

生成的文件：

```text
crash-reports/
├── emergency_backups/
│   └── backup_<时间戳>/
└── watchdog_dumps/
    └── watchdog_dump_<时间戳>.txt
```

紧急备份会跳过无法复制的锁定文件，但通常仍建议保留原始存档和云端或本地定期备份。

## 构建

环境要求：

- JDK 21
- Windows PowerShell 或兼容终端

在仓库根目录执行：

```powershell
.\gradlew.bat build
```

生成的主要产物位于：

```text
build/libs/
```

运行开发客户端：

```powershell
.\gradlew.bat runClient
```

运行开发服务端：

```powershell
.\gradlew.bat runServer
```

首次导入或依赖更新后可执行：

```powershell
.\gradlew.bat genSources
```

批量构建脚本 `Build-All.ps1` 会修改版本属性并尝试为多个 Minecraft 1.21.x 版本生成构建产物。执行前请确认脚本内的加载器、映射、NeoForge/Fabric 配置与当前源码一致。

## 项目结构

```text
src/
├── main/java/com/xiaozi/core/
│   ├── Deadlock-Rescuer-xiaozi-core-ReweaveMod.java       # NeoForge 模组入口与配置注册
│   ├── config/                  # 看门狗配置定义
│   ├── crash/                   # 崩溃日志与诊断报告实现
│   ├── emergency/               # 存档备份、线程转储与强制退出
│   ├── event/                   # 服务端启动、停止事件
│   └── monitor/                 # Tick 健康监测
└── main/resources/
    ├── META-INF/neoforge.mods.toml
    └── assets/xiaozi_core/
```

## 许可证

本项目使用 [MIT License](LICENSE.txt)。

Copyright (c) 2026 爱睡觉的白洲梓
