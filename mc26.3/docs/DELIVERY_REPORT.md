# 交付报告（Delivery Report）

## 1.0.2 / Minecraft 26.2

- 设置窗口删除模式选择按钮背后的重复白色文字。
- 删除“删除空模式”按钮；当前模式为空时加号禁用，当前模式锁定物品后才可新增。
- 点击加号新增成功后，服务端立即选中新模式并刷新窗口。
- TNT三连发改为实际使用 `-5°、0°、+5°` 三个等速方向，不再完全重叠。
- 普通JAR：`divine-staff-1.0.2-mc26.2-fabric.jar`
  - 大小：50309字节
  - SHA-256：`9258D1FE0BCA2A701B4ED972640FD7DFC42F7C7A28A79B199AD7AAC680E18507`
- sources JAR：`divine-staff-1.0.2-mc26.2-fabric-sources.jar`
  - 大小：28155字节
  - SHA-256：`8105A9E33B63FFD97DED1B9002814F8E01385F96F97A217ABE4F2458A10FE416`
- 完整Gradle构建和全部自动回归测试通过。
- 普通JAR已安装到测试游戏，安装哈希与 `dist`一致，活动神明法杖JAR只有1个。
- 旧1.0.1已移动到 `mods\_divine_staff_backup\1.0.1`，可恢复。
- 仍需游戏人工复测设置窗口布局、空模式加号状态、新增后自动切换和TNT三发分离效果。

## 1.0.1 / Minecraft 26.2

- 修复普通箭未生成：普通箭、药箭和光灵箭统一调用 Minecraft 26.2 原版箭物品工厂，并携带法杖武器上下文。
- 修复蓄力三发不稳定：15 Tick及以下按规则中的 `<16 Tick`为单发；达到或超过16 Tick始终三发，不再截断长蓄力；重复按下事件不会重置起点。
- 普通右键模式切换增加独立5 Tick冷却，不占用左键发射冷却。
- 普通 JAR：`divine-staff-1.0.1-mc26.2-fabric.jar`
  - 大小：48638字节
  - SHA-256：`E03992E868DB9AF4FD02946D93824F425DC0234B5D71ED6535F9FD215D4DC005`
- sources JAR：`divine-staff-1.0.1-mc26.2-fabric-sources.jar`
  - 大小：27777字节
  - SHA-256：`B799984F9EF8729A806310924A882C4B13CF49F87434BB76B4973CFC30FA09B5`
- 完整Gradle构建和全部自动回归测试通过。
- 普通JAR已安装到 `G:\game\mcfabric\.minecraft\versions\26.2\mods`，安装哈希与 `dist`一致，活动神明法杖JAR只有1个。
- 旧1.0.0已移动到可恢复备份 `mods\_divine_staff_backup\1.0.0`。
- 仍需游戏人工复测：普通箭单发、16/100 Tick三连发、TNT三连发及连续右键模式切换节流。

## 1.0.0 / Minecraft 26.2

- 普通 JAR（Java 归档）：`divine-staff-1.0.0-mc26.2-fabric.jar`
  - 大小：47797 字节
  - SHA-256：`908F2F65F52D6F9AD96BAC46C7340201958B49EDF91BDBFAA81B1019921EE5DC`
- sources JAR（源码 Java 归档）：`divine-staff-1.0.0-mc26.2-fabric-sources.jar`
  - 大小：27268 字节
  - SHA-256：`ADBEE972204BE8A571172CC082FACEA9181D5F9EFF2AB25A18E5008283F3F9B7`

## 外形一致性审计

- 物品栏界面只引用 `textures/item/divine_staff_inventory.png`。
- 手持、掉落、展示框和第三人称的回退显示只引用 `textures/item/divine_staff_model.png`。
- JAR 中仅存在上述两张法杖视觉贴图；没有木棍、原版物品或占位模型引用。
- 两张贴图均由本次生成的同一套设计制作：深金色长柄、金色翼托、浅蓝菱形核心、悬浮金色光环和浅蓝尾饰。

## 验证结果

- `gradlew.bat clean build`：通过。
- Java 编译：通过。
- 资源处理：通过。
- 普通 JAR 与 sources JAR：均已写入 `dist`（分发目录）。
- 八种语言的键集合：一致。
- 自动回归测试：4项通过。
- 测试游戏安装：`G:\game\mcfabric\.minecraft\versions\26.2\mods\divine-staff-1.0.0-mc26.2-fabric.jar`。
- 安装文件 SHA-256 与 `dist` 一致，测试目录只有1个活动神明法杖 JAR。
- 未进行真实 Minecraft 客户端画面验收；首次进游戏仍需人工确认模型选择 JSON 在 GUI、手持、掉落及展示框四种环境中的渲染结果。
