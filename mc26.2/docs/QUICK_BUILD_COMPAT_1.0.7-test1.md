# 快速建造可选兼容

本次当前项目为 C:/Users/quit5700/Documents/mc模组/神明法杖独立维护；仅修改其中 神明法杖模组/mc26.2-1.0.7-test1，旧版本独立保留。

公开接口参考来自快速建造 mc26.2/examples/QuickBuildPageCompat.java、公共物品页接入说明及 Q5ItemPage.java；这些是本次用户指定接口的实现资料，未读取、引用或修改快速建造项目的缺陷记录。

兼容行为：自身法杖和胸甲注册完成后，调用 API_VERSION（接口版本）1的公共物品页接口，modId（模组标识）divine_staff，order（排序）100，groupId（分组）tools，完整物品标识列表 divine_staff:divine_staff、divine_staff:veil_chestplate。分组为登记唯一键，不承诺页面固定行列。

原有战斗装备页入口保留。快速建造缺失时不加载其类；接口类缺失、版本不是1、字段或方法签名不兼容时返回false，保留原方案。注册参数错误仍暴露原异常，避免静默漏登记。包装器仅依赖 Fabric Loader（Fabric模组加载器）和Java（爪哇）反射。建议依赖写入 fabric.mod.json 的 suggests（建议项），未放入 depends（必需项）。运行包不包含快速建造实现。

本次新增文件 QuickBuildPageCompat.java、QuickBuildPageCompatTest.java；修改主初始化入口、建议依赖元数据、测试入口版本和游戏测试。法杖、胸甲及界面业务源码不改。

验证方法：在独立临时测试世界先不放快速建造运行包执行 runGameTest（游戏环境测试）、test（回归测试）、build（构建）；随后只将游戏目录已安装的 quick-build-1.1.9-test1-mc26.2-fabric.jar复制到 build/gametest/mods，再执行游戏环境测试。测试不读取用户存档或改变游戏目录中的快速建造文件。

单元回归覆盖：未安装时不加载类、旧版缺接口、未来接口版本、缺失方法签名、实际参数与顺序、注册错误保留原因。真实游戏检查加载器实际存在判断和物品页 appendTo（追加内容）的两件实际物品顺序及去重。测试模块不进入运行包。

页面实际画面和其他模组同时登记时的体验待用户实测。依赖版本见 VERSION_INFO.md。

2026-10-13结果：32项回归通过，两种真实游戏环境各10项检查通过。日志及报告已保存。
