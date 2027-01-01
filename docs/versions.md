# 版本矩阵与多版本方案

核实日期：2026-12-31。26.x 是 Mojang 的年份版本号；从 26.1 起游戏 jar 不再混淆，需要 Java 25。

| 目标 | 加载器状态 | 工具链 | 状态 |
|---|---|---|---|
| 1.21.1 Fabric | Loader 0.20.1 稳定，Fabric API 0.116.19 | Loom 1.20.2，Java 21 | **主版本，M1–M5 在此实现，CI 实际构建** |
| 1.21.1 NeoForge | 21.1.x 稳定线 | ModDevGradle，Java 21 | 已移植（`versions/1.21.1-neoforge`，与主版本共享数据和资源，CI 构建通过，未真机验证） |
| 1.20.1 Forge | 47.4.x | ForgeGradle，Java 17 | 占位；API 差异大，需单独移植 |
| 26.1.2 Fabric | Loader 0.19.5，Fabric API 0.155.3+26.1.2 | Loom 1.18.2，Java 25，不混淆 | 移植工程（`versions/26.1.2-fabric`，CI 构建，未真机验证） |
| 26.3 Fabric | Loader 0.20.1，Fabric API 0.165.2+26.3 | Loom 1.18.4，Java 25，不混淆 | 移植工程（`versions/26.3-fabric`，CI 构建，未真机验证） |
| 26.1.2 NeoForge | 26.1.2.114 | ModDevGradle 2.0.148，Java 25，不混淆 | 移植工程（`versions/26.1.2-neoforge`，CI 构建，未真机验证） |
| 26.4.1 Fabric | Loader 0.20.1、Fabric API 0.170.1 稳定 | fabric-loom（no-remap），Java 25 | 占位，优先移植 |
| 26.4.1 NeoForge | 26.4.1.x 仅 beta | ModDevGradle，Java 25 | **暂缓**：等稳定版再做，不把 beta 当正式移植目标（zhou 定） |

方案：一个仓库、多模块逐步演进。先在主版本把玩法做完整，逻辑尽量不绑死某个加载器；移植时用 Stonecutter 预处理，或拆成 common 加平台模块。不要为了凑版本把整个仓库复制一份。
