# 脚本索引

| 脚本 | 用途 |
|---|---|
| `ci/check_docs.py` | 文档内部链接与格式检查 |
| `ci/check_resources.py` | JSON/YAML、语言键、模型贴图引用检查 |
| `ci/check_contracts.py` | 契约冒烟：注册表、Tag、维度/群系/结构引用、类隔离 |
| `ci/check_license_headers.py` | Java 许可证头检查 |
| `datagen_loot.py` | 由注册表生成方块战利品表（`--check` 只校验） |
| `redraw_textures.py` | 16×16 像素贴图重绘，可复现全部贴图 |

本地合并前至少跑 `ci/` 下四个检查；CI 同样会跑，红了不许绕过。
