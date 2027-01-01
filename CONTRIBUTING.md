# 贡献说明

欢迎提议题和 PR。现状：1.21.1 Fabric 主版本与 NeoForge 移植已预发布、未真机验证；改内容前先读 [docs/contracts.md](docs/contracts.md) 与 [HANDOFF.md](HANDOFF.md)。

## 提议题

- Bug 用 Bug 模板，写清复现步骤、版本和日志。
- 想法用功能建议模板。
- 空白议题已关闭，避免信息不全来回问。

## 提 PR

- main 有分支保护，必须走 PR，不能直接推。
- 一个 PR 只做一件事，改动尽量小。
- 正文写清改了什么、怎么验证；没验证的明说。
- CI 四条：文档、资源校验、Fabric 构建、NeoForge 构建，须全绿。本地先跑 `scripts/ci/` 下四个检查（见 [scripts/README.md](scripts/README.md)）。
- 资源文件放 `src/main/resources/assets/aethelzero/` 与 `data/aethelzero/`，路径全小写不带空格；语言文件 `lang/en_us.json` 与 `zh_cn.json` 键尽量对齐。
- Java 文件建议带许可证头：`// SPDX-License-Identifier: LGPL-3.0-only`。
- 发版打 `v*` tag 触发 Release 工作流构建上传双加载器 jar，文件名带游戏版本与加载器。

## 许可证

代码 LGPL-3.0（见 [LICENSE](LICENSE)）。贴图、模型、音效、BGM 与剧情文本保留所有权利，未经授权不要提交或分发这类资产。

## 行为准则

见 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。简单说：就事论事，不人身攻击。
