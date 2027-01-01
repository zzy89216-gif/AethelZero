# 契约（只读圣经）

改内容前先读本文件与 [mechanics.md](mechanics.md)。契约与代码冲突时，先停下对齐契约，
不许为了过 CI 改契约迁就代码；改契约本身要单独 PR 并说明存档兼容影响。

## ID 命名规范

- 命名空间恒为 `aethelzero`；路径全小写 `snake_case`，只用 `[a-z0-9_]`。
- 方块与同名物品共用一个 ID；纯物品、实体、声音、群系、结构各自唯一。
- 已发布 ID 不改名、不复用给别的内容（存档兼容）。新增 ID 先在本文件登记类别。
- 维度 ID：`aethelzero:aethelzero`，维度类型同名；代码 `AethelZero.DIMENSION`、
  `data/aethelzero/dimension/aethelzero.json` 的 `type`、
  `data/aethelzero/dimension_type/aethelzero.json` 三处必须一致，CI 校验。
- 定版文案：群系寂静石庭、折光水泽、锈蚀巨构、孢光裂谷、断界穹顶；Boss 机械哨塔、孢光圣坛、断界主宰。浮空生态、悬浮水、机械遗迹、深渊裂谷，往下越深往上越高规则不同。
- 群系 5 个：`quiet_courtyard`、`refracted_shallows`、`rusted_megastructure`、
  `sporeglow_rift`、`fractured_firmament`；维度 `biome_source` 必须恰好引用这 5 个。
- 结构 12 座 `ruin_*`：`worldgen/structure`、`worldgen/template_pool`、
  `structure/*.nbt`、`structure_set/corridor_ruins` 四处一一对应，CI 校验。
- 声音：注册名与 `sounds.json` 键一致；音乐事件用 `music.<群系或主题>`，
  文件名用 `music_<...>.ogg`，`stream: true`。

## Tag 映射表（互通口径）

| 内容 | 原版 Tag | 通用 Tag | 旧别名 |
|---|---|---|---|
| 苍木原木/木材 | `minecraft:logs`、`logs_that_burn` | `aethelzero:still_wood_logs` | — |
| 苍木木板及木制品 | `minecraft:planks`、木楼梯/台阶/栅栏/门等 | — | — |
| 断界合金锭/块 | — | `c:ingots/aethel_alloy`、`c:storage_blocks/aethel_alloy` | `forge:` 同名 |
| 蚀铜锭/块 | — | `c:ingots/rusted_copper`、`c:storage_blocks/rusted_copper` | `forge:` 同名 |
| 辉晶 | — | `c:gems/glow_crystal` | `forge:` 同名 |
| 矿石 | `minecraft:mineable/pickaxe` | `c:ores/*` | `forge:` 同名 |
| 工具 | `minecraft:pickaxes` 等、`enchantable/*` | `c:tools/*` | `forge:` 同名 |
| 食物 | — | `c:foods` | `forge:foods` |
| 祭坛砖 | — | `aethelzero:altar_bricks`（静石砖或原版石砖） | — |

配方按 Tag 取材优先于写死物品；Tag 里引用 `aethelzero:` ID 必须已注册，CI 校验。

## 数据生成（Datagen）口径

- 方块战利品表由 `scripts/datagen_loot.py` 从注册表生成，禁止手搓；
  改掉落后跑脚本重新生成，CI 用 `--check` 校验生成结果与仓库一致。
- 配方、语言键暂为手写，但引用必须过 CI 冒烟校验（见下）；
  新增内容时配方、双语键、模型、贴图、战利品同 PR 齐全，不许先合一半。

## CI 冒烟校验（scripts/ci/check_contracts.py）

合并前必须全绿：双语键对齐且每个注册方块/物品/实体都有双语名；
方块有 blockstate、物品模型、战利品表；模型 parent 与贴图引用存在；
sounds.json 文件存在且注册声音齐全；配方/战利品/Tag/成就引用的
`aethelzero:` ID 已注册；维度/群系/结构/模板池引用对齐；
Jigsaw `size` 与 `max_distance_from_center` 不超限；
通用逻辑不 import 客户端渲染类（`client/` 与可选兼容界面除外）。

## 版本矩阵口径

只认 1.21.1 Fabric / NeoForge 为已发预发布的主线。26.1.2 Fabric、26.3 Fabric、
26.1.2 NeoForge 是已合并的移植工程（CI 构建，未真机验证，未发 jar）；
1.20.1 Forge、26.4.1 Fabric 为占位未实现，26.4.1 NeoForge 暂缓等稳定版。
不许用假兼容/删功能/硬编码糊过 CI；26.x 演进线用特性开关隔离，
不许为过编译改残 1.21.1 逻辑。1.12.2 已取消，不恢复。

## 最小闭环（扩内容前先验）

能进维度 → 刷出 1 个群系 → 安全锚点/虚空折返触发 → 退出不丢档。
未真机验证前，文档与发版说明必须明说未真机；优先盯进维度/切群系日志
与 Jigsaw 遗迹首次生成耗时。
