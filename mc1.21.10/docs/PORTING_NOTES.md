> 2026-11-16目录整理：当前完整源码位于H:/CodexWork/神箭法杖/最新源码/mc1.21.10-1.0.9；正式交付位于H:/CodexWork/神箭法杖/正式交付/1.0.9。旧记录中的原绝对路径属于历史位置，以本条为当前维护入口。

# 当前正式维护基线：1.0.9 / 2026-11-16

用户明确确认十个Java（爪哇）Fabric（织物）版本为正式版；工程统一使用H:/CodexWork/神箭法杖/mc对应游戏版本-1.0.9。各版本独立保留源码和接口适配，不能用单个新游戏版本代码替换其他游戏版本。正式图标为用户定稿原图，不重新设计。后续修改另建新的测试版本。

用户本次明确授权清理旧Java测试交付、旧运行包和旧工程；以下旧路径、测试编号仅为已发生问题和成功方法的历史记录，不表示旧文件仍保留。新的联动测试必须先固定独立副本及散列，不使用可能被其他安装操作改名的游戏运行文件作为长期测试输入。共有Gradle（构建工具）依赖缓存保留，不作为本项目旧版本删除。

---

# 神箭法杖全部Fabric（织物）版本适配基线 / 1.0.8-test2

当前项目根目录：神明法杖独立维护；本记录仅使用当前项目实际编译、回归和游戏测试证据。支持1.20.1、1.20.4、1.21.1、1.21.4、1.21.8、1.21.10、1.21.11、26.1.2、26.2、26.3。

共享功能：原法杖发射、弹药消耗及永久模板、空模式禁止绕过、快捷切换跳过空项、单行翻页和紧凑确认框、隐踪皮甲、快速建造可选物品/帮助页、两物品各两页八语说明。素材、物品标识和旧版各自存档键保持；不新增原版不存在的弹药，不改变已验收视觉方案。

1.20.1/1.20.4：Java（爪哇）17目标；NBT（命名二进制标签）原生ItemStack保存；ArmorMaterial（护甲材质）接口委托LEATHER（皮革）；原生ArmorItem（护甲物品）及80耐久。使用旧网络缓冲协议，界面发送逻辑对应适配。旧目录使用recipes/advancements/tags/items，配方使用item字段。1.20.1按相同PNG和mcmeta边框手绘九宫格；1.20.4使用精灵接口。PoseStack（姿态栈）为三维接口。

1.21.1：注册Holder<ArmorMaterial>（护甲材质持有者）与材质层，使用原生耐久系数。物品组件的动态附魔需RegistryOps（注册表编解码上下文），不能裸NbtOps。界面仍采用三维姿态栈。

1.21.4：使用ArmorItem(ArmorMaterial,ArmorType,Properties)（原生护甲构造器），该版尚无humanoidArmor（人形护甲属性构造链）。界面精灵使用RenderType（渲染类型）函数。

1.21.8：人形护甲属性、RenderPipelines（渲染管线）精灵及二维Matrix3x2fStack（矩阵栈）；提示框为setTooltipForNextFrame（下一帧提示）。

1.21.10：保留ResourceLocation（资源定位符），输入改MouseButtonEvent（鼠标按钮事件）。本地游戏为用户指定的1.21.10服务器目录，已核实Fabric Loader（模组加载器）0.18.1，不能安装到NeoForge（新锻造）目录。

1.21.11：Identifier（资源标识符）、Button.renderContents（按钮内容渲染）和EntityReference（实体引用）；Loom（构建插件）1.15使用旧注解映射时显式启用useLegacyMixinAp，检查运行包中refmap（引用映射）。

1.x怪物目标：Mob（生物）没有26.x的asValidTarget/getTargetUnchecked入口，分别过滤getTarget、阻止setTarget并在AI（人工智能）刻清理原始target字段；LivingEntity.canAttack仅对Mob调用方过滤。旧NeutralMob（中立生物）为UUID（唯一标识），1.21.11改实体引用；Brain（行为记忆）先检查记忆类型已注册再读取。监守者、凋灵侧头及末影龙各有独立拦截。

26.1.2：仍为EntityType（实体类型）常量类；26.2以后改EntityTypes。26.x使用官方未混淆名称，Java25；26.1.2游戏测试模块为4.0.17+867b87624c。

26.3：空桶返还的Inventory.placeItemBackInInventory新增Prediction（预测模式）参数，服务端使用SERVER_ONLY（仅服务端）；配方解锁条件字段为recipes，不能沿用recipe。使用Loom1.17.21及Gradle（构建工具）9.6.0。

所有采用物品组件的版本：模板编码和解码显式提供当前服务端注册表上下文，保留DivineStaff/Modes/Stack/Selected布局。已保留带耐久附魔弓的真实完整往返测试，不能只测普通箭。1.20.x原生NBT已通过同一附魔往返用例，不强改其数据格式。

验证：各版完整单元回归和安装/未安装实际quick_build（快速建造）1.1.9-test16两环境游戏测试分别通过。游戏测试还覆盖真实箭与水桶发射、返桶、模板不消耗、皮甲属性/穿脱、普通怪物与特殊首领、实际帮助分页和物品页去重。各版计数见各版本docs/verification/batch-test2/summary.json。客户端画面、操作手感、长时间及更多模组混用仍待用户实测。

测试运行：中文项目目录原地编译和读取源码/语言数据；为规避JVM（Java虚拟机）测试启动器的中文缓存JAR类路径加载问题，将测试类及完整运行依赖同步到ASCII（纯英文）临时工作目录。不能只同步类而遗漏命名Minecraft JAR；不能把私有匿名组件初始化器当作公开反射接口。

所有具体失败、根因及复测见当前项目docs/bugs/BUG-ALLVERSIONS-1082.md、BUG-TEMPLATE-1082.md。不要重复旧提示框签名、错误护甲构造、裸NbtOps附魔序列化或不完整的测试类路径方案。共享旧版映射缓存的构建阶段串行，不擅自删除全局缓存。

## 2026-11-05 26.3红色线团 / 1.0.9-test1

26.3使用Gui.screen()判断当前页面，不能使用旧Minecraft.screen字段。路线渲染复用本版原生Gizmos（几何绘制）及LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION（方块轮廓提取后事件），通过levelExtractor.collectPerFrameMainThreadGizmos（每帧主线程几何收集器）提交，保持正常深度遮挡，不调用setAlwaysOnTop（始终置顶）。按16格区段与实际摄像机视锥剔除；不生成方块或实体。详细逻辑与限制见新版本VERSION_INFO和docs/YARN_ACCEPTANCE。新游戏测试类必须登记入口并检查实际案例数。可选依赖以当次实际游戏目录元数据为准，本次快速建造为1.1.9-test18，不能复用旧清单中的过期文件名。无耐久是用户对此物品明确指定的例外。

## 2026-11-07 红色线团九版移植

所有十版1.0.9-test1构建与自动验证通过，26.3沿用用户实测通过的原包。1.20.x采用原版旧物品接口与字节缓冲网络；1.21.1到1.21.8使用对应负载注册和世界线顶点事件；1.21.10区分提取与绘制事件；1.21.11与26.x使用各版原生几何线收集器。共用路线模型与存档格式，8种语言及确认材质已校验。全部运行包及各版源码分目录归档。游戏目录实际版本以安装位置清单为准。26.2替换时单人游戏仍在运行，文件占用和复核见BUG-YARN-PORTS-1091。

## 2026-11-15 1.0.9-test2统一同步

十版test2工程统一位于H:/CodexWork/神箭法杖/mc对应游戏版本-1.0.9-test2，原项目的版本入口为目录链接。构建通过GRADLE_USER_HOME使用H:/CodexWork/q5-gradle-cache，JVM临时目录为H:/CodexWork/staff-tmp，单元测试运行依赖和类放在H:/CodexWork/staff-test-staging。脚本和逐版报告位于H:/CodexWork/神箭法杖/20261115_sync_test2。

1.20.4、1.21.1、1.21.4在renderBackground中先执行父类背景，再画自定义面板和文字，避免父类render重新覆盖已绘制界面。其他版本保持各版实际分层流程。生产源码差异已核对，仅这三个版本的YarnRecoverScreen和DivineStaffScreen有本次修改。

1.20.1两个实例使用同一运行包，采用加载器0.18.4及API 0.92.7下限构建，另测加载器0.19.3及API 0.92.11和实际快速建造。两套依赖生成的主类文件散列一致。两实例游戏依赖分别保留实际版本。

游戏测试报告命名随Fabric API版本不同，可为yarngametests.method或带下划线形式。汇总时规范化名称，仍要求三项真实线团用例、零失败和零错误。不得因为报告命名不同重复修改已经通过的模组逻辑。
