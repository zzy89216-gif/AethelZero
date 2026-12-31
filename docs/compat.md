# 模组兼容（可选兼容，不硬依赖）

原则：全部可选。没装对方模组时 AethelZero 照常运行；不把任何兼容写进 `fabric.mod.json` 的 required depends。
状态口径：`已接入` = 代码/数据已落地（仍未真机共存测试）；`数据兼容` = 靠 Tag/配方自动生效；
`计划` = 清单内未做；`不适用` = 该加载器/版本无对方模组；`等API` = 对方未公开稳定版。

## 第一批（P0）

| 模组 | 状态 | 方式 |
|---|---|---|
| JEI | 已接入 | 标准配方自动显示；祭坛/罗盘/护符信息页走 `jei_mod_plugin` 入口点 + compileOnly API，没装 JEI 不加载 |
| REI / EMI | 数据兼容 | 标准配方自动显示；专用插件计划中（三选一先 JEI） |
| Sodium / Iris | 数据兼容 | 不自造 RenderType、不改渲染管线；发光方块用原版光照等级，维度 effects 用原版 overworld。开/关 Sodium 进维度对比未真机 |
| Xaero 小地图/世界地图、JourneyMap | 数据兼容 | 维度有正常天空光与方块颜色，地图按维度 id `aethelzero:aethelzero` 存图；id 稳定不改名 |
| Trinkets | 已接入（数据） | 孢光护符进 `trinkets:chest/necklace`、回廊神器进 `trinkets:hand/ring` Tag；没装 Trinkets 时 Tag 被忽略，饰品效果本身未接入 |
| 附魔灌注台 Enchanting Infuser / Apotheosis | 数据兼容 | 静石镐进 `minecraft:enchantable/mining` 等原版 Tag，附魔台类模组自动识别；AethelZero 暂无自有附魔 |
| Create | 不适用（Fabric 1.21.1 无 Create 本体） | 材料已进 `c:` Tag；Create 加工条件配方在 NeoForge 移植批做 |

启动时日志会列出在场的可选兼容模组（`AethelZero 可选兼容在场: ...`），方便排查共存问题。

## 第二批（P1）

- Create（NeoForge）：已接入锯切苍木/粉碎静石条件配方（`neoforge:conditions`，没装 Create 跳过）；维度内动力运转共存测试未真机。
- Curios（NeoForge）：饰品槽位数据 Tag，与 Trinkets 按加载器分发。
- Waystones / FTB / KubeJS：不写代码，靠维度/物品/进度 id 稳定；跨维度传送绕门槛的配置建议写进整合包说明。
- Cloth Config + Mod Menu：已接入可选配置界面（compileOnly + modmenu 入口点）；只装 Mod Menu 没装 Cloth 时无界面，改配置文件。
- 暮色森林等维度模组：共存冒烟（维度 id、传送触发不冲突）。

## 第三批（P2/P3）

- Curios（NeoForge）：已备数据 Tag（`curios:necklace` 孢光护符、`curios:ring` 回廊神器），Fabric jar 内无 Curios 时被忽略；NeoForge 移植批验证槽位声明。
- Mekanism / AE2（NeoForge）：锭/块/宝石已进 `c:` Tag，其矿石处理靠 Tag 自动识别；自有粉/板/齿轮物品未做，条件配方等 NeoForge 批。
- Apotheosis / Enchanting Infuser：靠原版附魔 Tag 数据兼容（见第一批），无自有附魔需注册。
- 维度类共存（暮色森林/Aether/BetterNether/BetterEnd）：维度 id 唯一、传送只认自家祭坛、不往其他维度塞结构；共存冒烟未真机，不宣称已测。
- Botania：官方 1.21.1 未公开发布，等API；不对非官方移植写代码。
- Patchouli 指南书：评估后暂不引入（避免多一个前置），指南靠 JEI 信息页与进度树。

## 整合包作者说明

- id 稳定承诺：维度 `aethelzero:aethelzero`、物品/方块/进度 id 不改名，FTB Quests/Chunks、KubeJS 可直接引用。
- Waystones 等跨维度传送会绕过祭坛门槛，整合包作者可在其配置里限制跨维度；AethelZero 不拦截。
- KubeJS 示例（改配方/加 Tag 走数据驱动即可）：

```js
// server_scripts 示例：让原版石砖也能切静石砖
ServerEvents.recipes(event => {
  event.stonecutting('aethelzero:quiet_stone_bricks', 'minecraft:stone_bricks')
})
```
