# AethelZero NeoForge 1.21.1 移植

与 Fabric 主版本共享数据/资源与纯 Mojang 类（锚点持久化、Boss、配置），
平台层（DeferredRegister 注册、事件总线、客户端渲染、JEI 插件、Create 条件配方、燃料数据映射）只在本模块。
构建：`./gradlew build`（Java 21）。状态：代码已落地，CI 构建验证，未真机验证。
Create 可选兼容：锯切苍木/粉碎静石条件配方，没装 Create 自动跳过；材料 `c:` Tag 与 Fabric 版共用。
