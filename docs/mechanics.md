# 机制与配置

- 祭坛右键进出维度，落点为 y=160 安全平台（7×7，中心回城祭坛、四角辉晶照明）；首次进入强制生成并清上方三格，之后进维度检查落点支撑、缺失补地板（未真机）。
- 测试遗迹：平台东侧代码生成小石亭（桥+四柱+战利品箱含遗迹罗盘），只生成一次、拆掉不重刷；不是世界生成结构，不随新区块出现、无 locate。
- 虚空折返：Y<-16 传回最近安全锚点；锚点已被挖掉/堵住或无锚点时回安全平台落点。
- 微重力缓降：维度内下落减速、摔落距离折半。
- Boss 三阶段加速，血条同步，掉落推进道具。
- 配置：`config/aethelzero.properties`（首次启动生成），可调 platform_y、void_return_y、slow_fall_factor、fall_distance_factor、test_ruin，数值自动钳制；改 platform_y 只影响新生成平台。游戏内配置界面未做（可选兼容批次评估 Mod Menu/Cloth，不硬依赖）。
- 联机：服务端逻辑在 ServerTick；锚点、首次进入标记、平台/遗迹生成标记走服务端 SavedData 持久化（`aethelzero_anchors`），重启不丢。压测未做。

## 原版互通

- 苍木进 `minecraft:logs/planks/logs_that_burn` 与木制楼梯/台阶/栅栏/门等 Tag，原版配方（木棍、工作台等）与熔炉燃料自动接受；烧炭配方齐。
- 断界合金锭/块、蚀铜块、辉晶块进 `c:ingots/*`、`c:storage_blocks/*`、`c:gems/*`，并提供 `forge:` 别名 Tag 照顾旧数据包；静石镐进 `minecraft:pickaxes`、`enchantable/mining`、`c:tools/pickaxes`，附魔台类模组自动识别。
- 自有配方用 Tag 取材：木棍用 `#c:rods/wooden`（原版/其他模组木棍都行），祭坛砖接受静石砖或原版石砖。
- 建材变种：静石/静石砖楼梯台阶墙按钮压力板，苍木楼梯台阶栅栏栅栏门门活板门按钮压力板、去皮原木；切石机配方齐。告示牌/船/树叶/树苗未做。
- Create：1.21.1 无 Create Fabric 版，Fabric 侧靠上述 `c:` Tag 与 NeoForge 版共用数据；Create 加工条件配方在 NeoForge 移植批做，不在 Fabric jar 里塞无效配方类型。
