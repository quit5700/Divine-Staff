# 带附魔模板缺少注册表上下文

类型：物品数据保存/读取与跨版本API。当前根：神明法杖独立维护。
现象：1.21.11、1.21.10真实游戏附魔模板回归抛出Can't access registry minecraft:enchantment；1.21.4同用例读回的物品数据不完整。普通箭用例可通过，因此原有只测普通物品不能证明组件完整保存。
根因：DivineStaffData的ItemStack.CODEC使用裸NbtOps或CompoundTag默认读写，动态附魔Holder需要当前服务端的RegistryOps上下文。旧版本DataResult失败会回落空物品，新版本可能直接抛错。
修改：StaffRegistryContext.java、DivineStaffMod.java、DivineStaffData.java及相关测试。服务启动后保存当前registryAccess，服务停止清理；读写显式使用RegistryOps。没有服务运行的单元测试使用静态注册表用于普通物品。
保留：原NBT根键DivineStaff/Modes/Stack/Selected及锁定、选择规则不变；只补齐编解码上下文，不改变历史数据布局。
验证：保留真实附魔弓模板完整往返与普通箭/水桶发射，所有授权版本逐版复测。初始失败XML保留在各版本验证目录；26.x相同代码路径一并检查。
已尝试失败：裸NbtOps处理动态附魔Holder；不能用普通物品能保存来替代附魔物品验证。下次应覆盖有注册表引用的组件。

## 最终验证（2026-10-28）
10版全部完整构建及本版回归通过，总计342项单元回归、两环境合计218项游戏检查（包含原版内置基线）。所有组件版的附魔模板完整往返通过；1.20.x原生NBT同样通过。实际客户端画面和长期游玩待用户实测。各版报告和环境精确路径见outputs/20261028_all_versions及对应版本docs/verification/batch-test2。测试类路径方案必须同时同步类与依赖JAR，公开组件初始化接口反射已验证，不能再重复单独追加中文路径依赖的失败方案。

最终补充验证：共342项回归、两环境合计220项游戏检查通过。1.21.1已额外验证法杖与皮甲真实工作台合成；保留recipe-before.json及原始失败日志。所有版交付日志未再出现本模组配方加载错误。
