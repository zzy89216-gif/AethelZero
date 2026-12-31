# 模组兼容（全部可选，不硬依赖）

原则：全部可选。没装对方模组时 AethelZero 照常运行，也不在 `fabric.mod.json` 里把任何兼容模组写成必需依赖。

状态说明：`已接入` = 代码或数据已经写好（仍未真机测过共存）；`数据兼容` = 靠 Tag 和配方自动生效；`计划` = 已列入清单，还没做；`不适用` = 该加载器或版本没有对方模组；`等 API` = 对方还没公开稳定版。

## 第一批（P0）

| 模组 | 状态 | 方式 |
|---|---|---|
| JEI | 已接入 | 标准配方自动显示；祭坛、罗盘、护符的信息页走 `jei_mod_plugin` 入口点，API 只在编译时引用（compileOnly），没装 JEI 就不加载 |
| REI / EMI | 数据兼容 | 标准配方自动显示；专用插件在计划中（JEI、REI、EMI 三者先做 JEI） |
| Sodium / Iris | 数据兼容 | 不自定义 RenderType，不动渲染管线；发光方块用原版光照等级，维度天空效果沿用主世界设置。开关 Sodium 进维度对比的效果还没真机测过 |
| Xaero 小地图/世界地图、JourneyMap | 数据兼容 | 维度有正常的天空光和方块颜色，地图按维度 ID `aethelzero:aethelzero` 存图；ID 稳定，不改名 |
| Trinkets | 已接入（数据） | 孢光护符进 `trinkets:chest/necklace`，回廊神器进 `trinkets:hand/ring` Tag；没装 Trinkets 时这些 Tag 会被忽略。护符的抗性效果本身还没接入 |
| Enchanting Infuser（附魔灌注台）/ Apotheosis | 数据兼容 | 静石镐进了 `minecraft:enchantable/mining` 等原版 Tag，附魔台类模组能自动识别；AethelZero 暂无自有附魔 |
| Create | 不适用 | Fabric 1.21.1 没有 Create 本体；材料已进 `c:` Tag，Create 加工的条件配方放在 NeoForge 版（见第二批） |

启动时日志会列出当前装了哪些可选兼容模组（`AethelZero 可选兼容在场: ...`），方便排查共存问题。

## 第二批（P1）

- Create（NeoForge）：已接入锯切苍木、粉碎静石的条件配方（`neoforge:conditions`，没装 Create 就跳过）；还没真机测过维度内动力机械的共存情况。
- Waystones / FTB / KubeJS：不写代码，靠维度、物品、进度的 ID 保持稳定；跨维度传送绕过祭坛门槛的配置建议见下面的整合包作者说明。
- Cloth Config + Mod Menu：已接入可选配置界面（compileOnly + modmenu 入口点）；只装 Mod Menu、没装 Cloth Config 时不会有配置界面，只能改配置文件。
- 暮色森林等维度模组：共存冒烟测试（确认维度 ID 和传送触发不冲突），还没真机测过。

## 第三批（P2/P3）

- Curios（NeoForge）：已备好数据 Tag（孢光护符 `curios:necklace`、回廊神器 `curios:ring`），与 Trinkets 按加载器分发；Fabric 版的 jar 里没有 Curios 时会被忽略。槽位声明要在 NeoForge 版里验证。
- Mekanism / AE2（NeoForge）：锭、块、宝石已进 `c:` Tag，它们处理矿石时靠 Tag 自动识别；本模组自己的粉、板、齿轮还没做，条件配方也还没做。
- Apotheosis / Enchanting Infuser：靠原版附魔 Tag 实现数据兼容（见第一批）；本模组没有自有附魔，不需要注册。
- 与其他维度模组共存（暮色森林、Aether、BetterNether、BetterEnd）：维度 ID 唯一，传送只认自家祭坛，不在其他维度生成结构；共存冒烟测试还没真机做过，不宣称已测。
- Botania：官方 1.21.1 版还没公开发布，等官方 API；不为非官方移植版写兼容代码。
- Patchouli 指南书：评估后暂不引入，免得多一个前置模组；引导靠 JEI 信息页和进度树。

## 整合包作者说明

- ID 稳定承诺：维度 `aethelzero:aethelzero` 以及物品、方块、进度的 ID 都不改名，FTB Quests/Chunks、KubeJS 可以直接引用。
- Waystones 等跨维度传送会绕过祭坛这一进入门槛，整合包作者可以在它的配置里限制跨维度传送；AethelZero 不拦截。
- KubeJS 示例（改配方、加 Tag 走数据驱动即可）：

```js
// server_scripts 示例：让原版石砖也能切静石砖
ServerEvents.recipes(event => {
  event.stonecutting('aethelzero:quiet_stone_bricks', 'minecraft:stone_bricks')
})
```
