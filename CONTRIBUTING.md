# 贡献说明

欢迎提议题和 PR。先说清现状：本项目目前是设计阶段，仓库只有设计文档，还没有可运行代码（见 README 路线图 M1）。

## 提议题

- Bug 用 Bug 模板，写清复现步骤、版本和日志。
- 想法用功能建议模板。
- 空白议题已关闭，避免信息不全来回问。

## 提 PR

- main 有分支保护，必须走 PR，不能直接推。
- 一个 PR 只做一件事，改动尽量小。
- 正文写清改了什么、怎么验证；没验证的明说。
- CI 三条：文档检查（内部链接与格式）、资源与配置校验（JSON/YAML 能解析、资源路径全小写、语言文件对齐、模型贴图引用存在、许可证头只警告）、构建（有 Gradle 工程后自动真构建并上传 jar，没有就跳过不假装）。本地可先跑 `python3 scripts/ci/check_docs.py` 和 `python3 scripts/ci/check_resources.py`。
- 资源文件放 `src/main/resources/assets/aethelzero/` 与 `data/aethelzero/`，路径全小写不带空格；语言文件 `lang/en_us.json` 与 `zh_cn.json` 键尽量对齐。
- Java 文件建议带许可证头：`// SPDX-License-Identifier: LGPL-3.0-only`。
- 发版打 `v*` tag 触发 Release 工作流构建上传 jar；没有工程前打 tag 会明确报错，不会假发版。

## 许可证

代码 LGPL-3.0（见 [LICENSE](LICENSE)）。贴图、模型、音效、BGM 与剧情文本保留所有权利，未经授权不要提交或分发这类资产。

## 行为准则

见 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。简单说：就事论事，不人身攻击。
