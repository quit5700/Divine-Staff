# Minecraft 模组默认 UI 模板

本目录保存用户已经实机确认的默认 UI（用户界面）参考实现与材质。所有后续模组只要存在适用的自定义界面，就应先使用本模板，而不是重新设计一套风格。

## 目录内容

- `ui-baseline.json`：机器可读的视觉与交互约束。
- `netease-bedrock/reference/verified_hud_reference.json`：从已验收神明法杖版本冻结的网易基岩版参考界面。
- `netease-bedrock/resource_pack/textures/ui/default_mod/`：可复用的按钮、背景、弹药格和物品格材质。
- `BASELINE_SHA256.txt`：冻结参考文件的 SHA-256（文件校验值）。
- `Test-UiBaseline.ps1`：兼容中文路径的 PowerShell（微软命令行）完整性检查。

## 使用规则

1. 先阅读 `../../docs/DEFAULT_MOD_UI.md`。
2. 网易基岩版可复制所需材质，但必须同步复制同名九宫格 JSON 文件。
3. 参考界面用于复用结构和比例，不能直接发布；新模组必须替换命名空间、翻译键、控件路径和业务回调。
4. Java/Fabric（爪哇/Fabric）不能直接使用网易 JSON，必须按 `ui-baseline.json` 重建相同视觉与交互。
5. 不得把模板中的 `divine_staff` 名称、翻译键或业务功能带入无关模组。
6. 完成后必须验证按钮背景、黑色居中文字、凹陷物品格、短按、长按 0.6 秒拖动、保存恢复和按钮区域零误触。

当前模板冻结日期：2026-09-03。
