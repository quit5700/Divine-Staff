# BUG-YARN-PORTS-1091 红色线团跨版本适配

当前根目录为神明法杖独立维护。2026-11-07。

- 26.2编译报找不到Minecraft.screen。根因是该版已与26.3一致，将界面状态移到Gui。RedYarnClient使用c.gui.screen()。直接读取c.screen的尝试失败，不能重复。
- 26.1.2测试编译报EntityTypes不存在。根因是该版仍使用EntityType。YarnGameTests采用EntityType.ZOMBIE。26.2以上保留EntityTypes。
- 部分测试移植初次编译报GameType不存在。根因是移用各版原生测试玩家构造逻辑时未带入导入。YarnGameTests使用完整GameType名称，并保持既有测试玩家构造参数。失败的编译日志保存在本批outputs目录。
- 1.21.11的ResourceKey读取标识已改为identifier()，其他1.x到1.21.10使用location()。按已缓存的原版类型签名适配RedYarn和RedYarnClient。
- 1.21.4的物品属性注册仍须设置物品标识，虽其阻止挖掘方法与1.21.1相同。RedYarn沿用该版原模组的setId。
- 旧版红线通过世界绘制事件提交深度测试线顶点。1.21.10使用分离的世界提取及绘制上下文。1.21.11与26.x使用本版几何线收集器。各版保持分区、视锥及地形遮挡。
- 校验包含三项线团游戏测试、既有游戏测试和存档单元回归。两组游戏测试使用不装及实际安装的快速建造版本。各版真实客户端画面待用户验收，26.3已通过用户实测。

- 26.1.2快速建造联动首测出现“both items have help”。根因是验证脚本仍按旧版两个物品计数。保留每个条目两页和三物品顺序及去重验证，将预期增加为三个条目。失败证据见present-before-help-count.log。

- 1.21.8及1.21.10的游戏测试断言只接受Component，不能照搬26.3的String重载。YarnGameTests使用文本组件承载测试诊断消息，断言条件保持一致。1.21.11可用String重载。
