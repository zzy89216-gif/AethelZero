# 机制与配置

- 右键祭坛进出维度，落点是 y=160 的安全平台（7×7，中心是回城祭坛，四角用辉晶照明）。首次进入时强制生成平台，并清空落点上方三格；之后每次进入都会检查落点有没有支撑，缺了就补上地板（未真机验证）。
- 测试遗迹：安全平台东侧由代码生成的小石亭，只生成一次。另外有 12 座随世界生成的遗迹结构（Jigsaw 模板，含战利品箱，箱内有材料与典籍残页），在维度内随区块生成，可用 `/locate structure aethelzero:ruin_quiet_courtyard` 等 ID 定位（未真机验证生成位置）。
- 音乐：5 个群系各有原创配乐自动播放；8 张音乐唱片（群系、Boss 与时之档案主题）可在唱片机播放；祭坛与虚空折返有专属音效。
- 典籍残页按推进绑定：残页一/四在遗迹箱（保底权重），二/三/五由机械哨塔/孢光圣坛/断界主宰必掉，不提前剧透；集齐加回廊神器合成回廊典籍。剧情见 [story.md](story.md)，100 小时章节设计见 [progression.md](progression.md)。成就树是任务书，真实触发（进维度/击杀/收集），不再是假进度。
- 虚空折返：跌到 Y < -16 时传回最近的安全锚点；锚点被挖掉、被堵住，或还没有锚点时，回到安全平台。
- 微重力缓降：维度内下落更慢，摔落距离减半计算。
- Boss 血量越低，阶段越高，移动越快；血条同步显示，掉落推进用的道具。
- 配置：`config/aethelzero.properties`（首次启动时生成），可调 `platform_y`、`void_return_y`、`slow_fall_factor`、`fall_distance_factor`、`test_ruin`，超出范围的数值会自动限制在允许范围内；改 `platform_y` 只影响之后新生成的平台。装了 Mod Menu + Cloth Config 时可在游戏内改配置（可选兼容，不硬依赖，见 [compat.md](compat.md)）；没装就改配置文件。
- 联机：相关逻辑在服务端 tick 中运行；安全锚点、首次进入标记、平台与遗迹的生成标记都保存在服务端（SavedData `aethelzero_anchors`），重启后不丢失。联机压测还没做。

## 与原版互通

- 苍木进了 `minecraft:logs`、`minecraft:planks`、`minecraft:logs_that_burn` 等原版 Tag，以及木制楼梯、台阶、栅栏、门等 Tag，原版配方（木棍、工作台等）和熔炉燃料都会自动认它；也能烧成木炭。
- 断界合金锭与块、蚀铜块、辉晶块进了 `c:ingots/*`、`c:storage_blocks/*`、`c:gems/*`，另外提供 `forge:` 别名 Tag，兼容旧数据包；静石镐进了 `minecraft:pickaxes`、`minecraft:enchantable/mining`、`c:tools/pickaxes`，附魔台类模组能自动识别。
- 本模组的配方按 Tag 取材：木棍用 `#c:rods/wooden`（原版或其他模组的木棍都行），祭坛砖接受静石砖或原版石砖。
- 建材变种：静石与静石砖有楼梯、台阶、墙、按钮、压力板；苍木有楼梯、台阶、栅栏、栅栏门、门、活板门、按钮、压力板和去皮原木；切石机配方齐全。告示牌、船、树叶、树苗还没做。
- Create：1.21.1 没有 Create 的 Fabric 版，Fabric 版靠上面的 `c:` Tag 与 NeoForge 版共用数据；Create 加工的条件配方只放在 NeoForge 版里，不往 Fabric 的 jar 里塞用不上的配方类型。

## 最小闭环验证清单（未真机，待逐项点）

1. 右键祭坛进维度，落在 y=160 安全平台，不窒息不坠落；日志无维度/群系注册报错。
2. 飞/走切换 5 个群系，配乐随群系切换不叠播；`/locate structure aethelzero:ruin_quiet_courtyard` 能定位，首次生成不卡主线程。
3. 跳下平台触发微重力缓降；跌到 Y < -16 折返最近锚点，锚点被挖/被堵/区块未加载时回安全平台。
4. 祭坛回主世界再进维度，锚点与平台标记不丢；联机第二人进维度不回弹、不掉虚空。
