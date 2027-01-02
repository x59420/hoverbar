## 0.2.225（2027-01-02 山口批准发，真机未验）热重载补挂/Muse提速/设置key/淘宝/联通/QQ/贴吧/微信/支付宝/GitHub/ChatGPT探针

- 本节以下至 0.2.224 节前为 0.2.225 内容。山口 2027-01-02 08:05 回复「发」批准升版推送。没装机、没自测、不画勾，真机未验。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）GitHub语义只认1格+ChatGPT探针说不清（03:25日志探针）

- 山口上传日志 workspace/user/files/hoverbar-log-0102-0325_1_4uy9.txt 并问「不先找探针？」。先复核探针原文再改，点到点只改 GitHub/ChatGPT 两家分类，不碰淘宝/微信/贴吧/支付宝并行批文件，不推送不发版，版本号不动，不画勾。
- GitHub 探针证据：navigation_bar 已认到 1280x260、语义 owner=h400 root=e400，但语义格只有 1 格「探索 @-78,-78 156x156」，统一 Dock 挂载失败重试第1-5次全失败、恢复原生栏。拆官方包 1.289.1（MANIFEST 核对）实证：e400=SemanticsNode、h400=SemanticsOwnerImpl，上一批形状反射选的方法没错（i(boolean,boolean)=getChildren、k()=getConfig 返回 Iterable）；错在只靠文字白名单认格——中文首页译名是「主页」不在白名单（资源实证只有「转到首页」含首页），其余格文字可能只在合并 config/描述或没合成，合成文字节点几何是 -78..78 假框。dex 另有 BottomNavigationItem_ testTag 前缀与 HOME/NOTIFICATION/EXPLORE/PROFILE_BOTTOM_NAVIGATION 枚举。改法只 GithubSpec：结构认格（config 带 TestTag 含 BottomNavigationItem/枚举名、或 Selected 键、或 Role=Tab 就是整格），文字取 Text/ContentDescription 原文、没有按枚举映射主页/通知/探索/个人资料，白名单补「主页」；结构格>=2 不用文字格，认不到退文字格；假框几何（left/top<-4 或超栏）判退化等分；认不到时警告与诊断行转储语义树每层深度/config/几何，成功只在认全格后记。残留：结构节点若宿主不打 TestTag/Selected/Role 仍退文字格，转储日志下一轮坐实每层真 config；图标仍栏本体裁图，结构格几何若是 touchBounds 裁图中心可能偏，真机看四格图标。
- ChatGPT 探针证据：只有入口心跳和底部诊断第1轮，整窗 ComposeView/AndroidComposeView、语义根=无、无障碍底部节点为空，没有认栏/挂载行（第2轮日志导出时还没到）。拆官方包 1.2026.349 实证：MainTabBar/MainTabBarHost/SidebarContentWithTabBar 在 classes.dex，ValdiView 在 classes2.dex extends cei1/ViewGroup，getBackingTextView 保留；但真机整窗只有 Compose 层、旧探针没扫到任何底部整宽 ValdiView，且旧 scanCompose 按名字反射 getRootSemanticsNode（R8 混淆）恒报语义根=无，说不清底栏在不在语义树。改法只 ChatgptSpec+ChatgptEntry 探针：语义 owner/root/children/config/几何全按形状认，一轮转储底部语义节点与疑似格（Selected/TestTag/Role/标签文案+几何+config）；新增普查段记总 View/ValdiView/ValdiTextView/ComposeView/底部整宽组计数，每个底部 ValdiView 锚点试认 validate 结果与每格标签来源，并直说没挂原因。整窗 Compose 不能当锚点（共用层藏栏 alpha 归零会藏整个界面），语义格就算认到也只记日志不挂假 Dock；真层坐实前不把 ChatGPT 说成已修好。残留：山口手机 ChatGPT 版本未知、可能比 1.2026.349 新，探针下一轮日志坐实 Valdi 在不在、语义底部疑似格几格、标签从哪读；若底栏真在整窗语义树，挂法需另定（藏栏不能 alpha 整窗），等探针证据再报山口定。
- 验证：Java 全量桩编译（jdk21+android-37 android.jar，123源）59 个缺 androidx/libxposed 既有错误与基线相同、本批三文件（GithubSpec/ChatgptSpec/ChatgptEntry）零错误，git diff --check（本批文件）通过；本批无新增 lambda。没装机真机未验。发版后强停冷启动看 GitHub 四格 Dock 出不出、标签主页/通知/探索/个人资料、选中格、点格切换、拖动高亮，日志「Compose语义底栏格=4」带枚举/选中/几何坐实，认不到看语义树转储每层 config；ChatGPT 看日志底部诊断四段（View/无障碍/Compose语义探针/普查）一轮说清 Valdi 计数、底部疑似格、锚点试认、没挂原因，再定挂法。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）支付宝首页卡+底色回来、微信首页卡（采样审计）

- 山口真机（2027-01-02 03:13-03:15，0.2.224）：支付宝首页上下滑动也是卡、支付宝底色也回来了；微信首页上滑好卡（03:09 已报，另一批已改全局钩子快速路+小程序层级，本节只补微信底色复查降频，不碰那批文件）。仔细拆官方包（支付宝 12.12.68.8000、微信 8.0.81）+采样全路审计，点到点本地改，不推送不发版，版本号不动，不画勾。无新日志，原因官方包+代码审计，下一轮日志坐实。采样口径如实：改保留层是改画法（直画已提交节点不再整树重放），节拍没取消，玻璃仍每 16/33ms 重录+模糊，钩子省的是认栏扫描不是玻璃渲染；共用层搭帧+签名门控（LiquidTab 路子）是大改动需山口批准，本批没动。
- 支付宝卡：①底色守卫每 vsync 全套重压+每 30 帧祖先/兄弟/具名层全扫（逐子层资源名查询）+每 90 帧 paveContent 整树 BFS 6000 节点，滚动中周期性抢主线程。改差值门控：每帧只廉价读导航色/分隔线/对比度/bg_iv bg-fg-tint，全干净跳过全套；30 帧补压只在脏/实例换/每 300 帧兜底时跑；90 帧只量已铺间隙，间隙回来/候选没了/每 900 帧才重跑 BFS。②首页采样 16ms 无条件重录：只首页格开已有默认关 stripSamplingOnTab 降 33ms，保留层直画不冻结；退旧路与否看日志「保留层采样 格=0 退旧路=」再定，不盲开 retainedOnly。③视频滑动旁观在首页每手势判定+一行未采用日志：只视频格武装（AlipaySpec 记当前格）。
- 支付宝底色回来：官方真层 tab_bar_bg_iv（FrameLayout，背景皮肤图/深色 #1A1A1A，前景首页滚动沉浸色逐帧写）。旧洞四处：pressBgIv 只找 bar 直接兄弟（布局变体/冷启动高门跳过就没登记，写回全落）；press 早退只认背景空（前景沉浸色放行）；已铺层间隙回来只量不重铺（宿主重写 tabcontent 下边距后永久露窗口底）；守卫 detach 后 guard 非空不重装永久死。改法只支付宝分类：bg_iv 在祖先两层子层按 id 找、容器一并登记、认不到警告带子层 id 名单；press 早退改 bg+fg+tint 全空；间隙回来按差值重伸记账原值不动；守卫 detach 清引用可重装；logTruth 先量压前值、判据纳入 bg_iv bg/fg/tint+分隔线/对比度，不再假干净。
- 微信卡补：WechatBaseColor 60 帧复查全量扫描 5 次降首末 2 次，中间帧 pressTargets bg/fg/tint 全空跳过 press；全局钩子快速路+采样 33ms 已在另一批，本批不重复。残留：采样退旧路层数无日志不能定，退旧>0 且首个退旧是大支再开 retainedOnly；玻璃模糊三遍是上游口径没动。
- 验证：Java 全量桩编译 59 个缺 androidx/libxposed 既有错误与基线相同，支付宝三文件+WechatBaseColor 零错误。没装机真机未验；发版后强停冷启动看支付宝首页上下滑还卡不卡/周期顿挫消失没、五格 Dock 后底色+首页上滑导航区、微信首页快速上滑+切回立刻滑前一秒，日志「支付宝:守卫压回次数/底色复查 格=0 tab_bar_bg_iv=/铺底间隙回来重伸/保留层采样 格=0 退旧路=」坐实。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）微信首页上滑好卡+下拉小程序 Dock 还在上层

- 山口真机（2027-01-02 03:09，0.2.224，截图 workspace/user/files/15587_0_3o1b.jpg）：微信首页上滑好卡；首页下拉小程序页面 Dock 还是在上层（小程序最近页底部灰色层上 Dock 整条压在上面）。仔细拆官方包 8.0.81 点到点本地改，只改微信分类 WechatSpec.java+新增 WechatOverlay.java，共用层 UnifiedDock.java 只删只微信用过的旧守卫、新增默认关 fastGlobalHookPath（grep 实证只有微信开）+搬支恢复 clip 还原只 pin+external 同开组合触发（京东只搬支、QQ 只钉住、组合只有微信），build.sh 白名单+CODEMAP.md 同步；不推送不发版，版本号不动，不画勾。叠在微信存图标+下拉真层级（认错层）+采样降 33ms/复查降频/覆盖层搜索退避本地批之上，存图标/底色/聊天真层级口径不动。
- 下拉层级没生效原因（官方包实证，上一批认错层）：AppBrandDesktopDragView 在布局 bvn 的 MainUIView 内默认 GONE，是长按拖拽小程序图标的 DragFeatureView，下拉时不显示，旧守卫认它永远不触发、translationZ 沉 -1 从没执行。真下拉页是会话列表 header：ConversationListView（u3.e）/ConversationRecyclerView（x1）把 TaskBarContainer addHeaderView 进列表，构造 inflate 布局 cxv（TaskBarView+AppBrandDesktopContainerView+底部 56dp 条），桌面内容在 AppBrandDesktopContainerView.contentView（布局 ek，默认 GONE、bottomMargin 56dp，截图最近/搜索/最近使用/常用就是它，底部灰条是 56dp 条+容器背景）；header 高=列表高-16dp-extraBottom（onMeasure），下拉是列表滚动露 header，无新 Activity/新窗口（清单无桌面 Activity）。Dock 挂 ViewPager 父 FrameLayout 末尾恒压整页，只沉 Z 又沉到 ViewPager 下被会话行整片盖、未盖部分留不住。改法只微信：WechatOverlay 守卫认 TaskBarContainer（整树有界 DFS，列表只查头三子层不扫会话行、横向出屏页剪枝、认不到退避封顶 120 帧警告），header 底边拉过屏高 75% 经已有默认关 dockUnderOverlayExternal 把挡板+玻璃搬进 TaskBarContainer 紧贴 cxv 根前一位、header translationZ 抬 1 压会话行、pinDockToDecorGeometry 反变换把 Dock 钉回窗口原位（header 随滚动逐帧喂 pinDockGeometryExternal），桌面层盖 Dock、未盖部分照常在可点、不隐藏又出现；底边收回屏高 50% 以下搬回原位、Z/clip 还原。旧 dockUnderVisibleViewClass 钩子+守卫+Holder 字段整套删除（grep 实证只微信用过）。
- 首页上滑卡审计：微信本家无常驻扫描（底色复查只切格 60 帧、存图标有缓存），真重复活三处。①采样：首页格已 33ms，但保留层认不到节点的子树旧路退 v.draw 整棵重放，首页列表那棵认不到就每 33ms 重放一遍和上滑抢主线程。改开已有默认关 retainedOnlySamplingOnTab 只首页格（京东逛同机制）：只直画已提交节点、认不到容器下钻（预算 600）/叶子跳过，绝不软件重放、不冻结，33ms 跟滚动。②全局钩子绑行税：setText/setImage/setVisibility/setAlpha/背景写入/attach 每行十几次，旧路每次往上 10 层逐层查同步 WeakHashMap 认栏、attach 逐层类名小写比锚点、setImage 还写同步 IMAGE_RES 表。改新增默认关 fastGlobalHookPath 只微信开：缓存 Holder/锚点类身份比对、背景登记身份快照、setImage/复合图只栏内层记资源 id，判据口径不变。③下拉守卫旧路每 preDraw isShown 连祖先走+认不到全树扫；新守卫只首页格每帧读 header 窗口位置一处，搜索剪枝退避。残留如实：采样 33ms 重录+模糊 GPU 活还在，若禁重放日志跳过层正是列表主层，玻璃后该层空采（不卡但没采样，玻璃半透明叠真内容）；pin 打开的祖先 clip 沉层期间开着、恢复时还原，沉层中会话行可能画出列表界一帧级；搬支当帧 Compose detach/attach 可能闪一帧；header 底边阈值 75%/50% 是几何口径，多窗口/折叠屏 header 底边不到 75% 时不沉，日志 header底/decor高可判再收窄；快速路锚点类认不到退旧路并警告。
- 验证：Java 全量桩编译（jdk21+android-37 android.jar，123 源）59 个缺 androidx/libxposed 既有错误与基线相同、本批文件（WechatSpec/WechatOverlay/UnifiedDock）零错误，git diff --check（本批文件）通过，版本号仍 0.2.224/424。没装机真机未验；发版后强停冷启动看微信首页上滑还卡不卡、玻璃后列表跟不跟滚动、切格/角标/存图标照旧；首页下拉小程序拉到最近页 Dock 还压不压灰色层、半拉时未盖部分在不在可不可点、桌面里点按归不归桌面、上滑关桌面 Dock 恢复不慢一拍、进聊天层级照旧。日志坐实行：「微信:下拉小程序层认到 类=…TaskBarContainer 尺寸= 子层= cxv根= 桌面容器=」「微信:下拉小程序 Dock沉到下一层 header底= decor高= headerZ=」「微信:覆盖层真层级 Dock沉到下一层 父支=…TaskBarContainer Dock位= 覆盖层位=」「微信:下拉小程序 Dock恢复原层」「微信:全局钩子快速路开 锚点类身份比对=」「微信:保留层采样 格=0 模式=禁软件重放33ms 直画已提交节点= 禁软件重放跳过= 下钻子层= 首个跳过=」；若还卡看禁重放首个跳过类名和直画层数，若 Dock 还在上层看认到行 header 尺寸/cxv根/桌面容器内容 vis 和沉层行有没有。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）淘宝拖动高亮还是小图标（审计上一批完整性）

- 山口真机（2027-01-02 03:08，0.2.224）：淘宝拖动高亮还是小图标。审计下方「淘宝 Dock消失+首页图标不原生+拖动小图标+视频盖层」本地批是否真完整：前景字形带几何、失败冷却键、本家兜底三处已改对不重复；但那批只保证「下一轮刷新」能换上本家图，没堵通用小图进缓存、也没保证有下一轮。官方包 10.70.30（MANIFEST 淘宝 10.70.30）复拆 NavigationTabIndicatorView：mIconView 52x52dp、两态图写字段 mSelectedDrawable/mUnSelectedDrawable 后 mIconView.setBackgroundDrawable(StateListDrawable)，装载走 updateStyleInternal->updateIconStyle->loadImage/loadLocalImage，ImageView 本体 drawable 为空；前景 IconForegroundImageView isClip 时 48dp 圆裁、否则 wrap，gravity=81 加在 index2。本地改不推送不发版，版本号不动，不画勾。
- 确定性漏洞一（主因）：共用层换图钩子只听 setImageDrawable/setImageResource/setImageBitmap+setVisibility/setSelected/setText，淘宝装载走字段/setBackgroundDrawable 一个都不触发；冷启动本家图没装上时通用裁格图（44x33.8dp 框、字形只占小半）进线框/实心两态缓存后，dynamicFillIcon 每轮重问也没有下一轮刷新，拖动开始 settledFills 直接用实心缓存就是小图标，直到切格/角标变化顺带刷新。延后补刷旧口径只在缓存为空且探针次数 1-2 时排，通用图填满缓存后不排。改法：UnifiedDock 新增默认关钩子 noGenericIcon（grep 实证全仓只有 TaobaoSpec 开、其它家恒关），淘宝进 QQ 已有不退通用门控同一路（通用学图/裁格/当前图不进缓存不推画面、动画帧没图保上一帧、本家图没到暂用上一帧/第一帧只显文字、400ms 有界补刷 10 次重问）；TaobaoEntry 精确钩 updateStyleInternal/loadImage 五格装载入口，TaobaoIcons.onIconLoaded 合并 120ms 一次经门控内 refreshExternal 补刷重问本家两态图（拖动中只记 pending 不打断胶囊，找不到栏警告如实记）。
- 确定性漏洞二：TaobaoIcons.capture 图标层没认到/尺寸为 0（重布局瞬间）旧路直接退 null 不走本家兜底，通用小图照样进缓存。改同失败/冷却/小图口径返回 LAST_GOOD 本家兜底图。
- 确定性漏洞三：小图阈值太松。两态直取墨迹高不到画布 38% 才拒（原生约 76%），原生一半大小的占位/动画起始小帧（官方本地图可为 Phenix AnimatedImageDrawable tb.cy0，当前帧就是小帧）能进缓存占住；前景帧长边 35% 才拒、liveFrame 首页动画帧无大小检查。改两态/liveFrame 墨迹高阈值 55%（约原生七成，同 QQ 小帧口径）、前景长边 50%，不达标退本家兜底/落定图下一轮重问；liveFrame 顺手修 icon0 为空时 crossfade 判空 NPE。
- 验证：Java 全量桩编译（jdk21+android-37 android.jar，122 源）59 个缺 androidx/libxposed 既有错误与基线相同、本批四文件（UnifiedDock/TaobaoSpec/TaobaoEntry/TaobaoIcons）零错误（UnifiedDock 只有既有 unchecked 提示），git diff --check 通过，版本号仍 0.2.224/424。没装机真机未验。残留：冷启动第一帧本家图全无时短暂只显文字/上一帧（宁可如此不先小后大）；皮肤/动态图字形墨迹高真不到画布 55% 会被拒、停在本家兜底图，日志墨迹高可判再收窄；前景 48dp 圆裁型与 52dp 字形带几何差约 8% 未单独校（上一批日志前景 169x169px=52dp 型），真机看首页变图大小。发版后强停冷启动立刻拖胶囊看五格高亮是不是正常大小、刚打开第一帧、首页翻列表变图/回顶、切格动画；日志坐实行「淘宝:图标装载入口=updateStyleInternal 五格合并补刷重问本家两态图」「淘宝:本家线框/实心图还没学到 格N 通用小图不进拖动高亮」「拖动开始实心换回落定图」+拖动当刻每格实心来源应为本家实心图、不应再有裁格/选中捕获来源。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）贴吧图标文字颜色不对

- 山口真机（2027-01-02 03:06，0.2.224）：贴吧图标文字颜色不对。仔细拆官方包 23.0.1.0 点到点本地改，只改贴吧分类 TiebaIcons.java+TiebaSpec.java+STATUS.md，共用层不动，不推送不发版，版本号不动，不画勾。无新日志，原因官方包反编译+代码审计，下一轮日志坐实。
- 原生口径（MainTabBottomOptIndicator 反编译实测）：图标两态 p()/q()/B() 都走 WebPManager.getPureDrawable(图, SkinManager.getColor(R.color.CAM_X0105)) 重染，浅色 #141414、深色皮肤 SkinManager 取 CAM_X0105_2 #e6ffffff；文字普通模式两态同色（字段 n 指定色或 color_text 浅色 #000311/深色 color_text_2 #ccffffff，只字重 F_X02/F_X01 不同），动态图标模式 x() 选中 CAM_X0622 白、未选中 CAM_X0619 白65%（或服务端动态色）。
- 错在哪：旧 skinTint 量不到原生层时退 Resources.getColor(CAM_X0105) 恒 #141414（资源本身无 night 变体，深色变体靠 SkinManager 选 _2），且只认字段 e 量主色，宿主更新后 e 不可靠（01-02 日志已证字段移位）就恒退近黑，深色下图标近黑；文字旧路不喂 labelColors，Dock 文字跟图标主色 CAM_X0105，和原生 color_text 对不上、深色同样近黑。中间+兜底染同病（资源色优先）。
- 改法只贴吧：skinTint 先反射宿主 SkinManager.getColor(CAM_X0105 id) 同原生路（方法缓存，失败警告退量层），量层改走 staticIconLayer（字段 e/id 0x7f091229/结构三路），再退资源色；中间+ plusSkinTint 同先走 SkinManager。TiebaSpec 新增 labelColors 喂原生标签实测色：读选中格/未选中格标签 TextView（字段 h 先、结构找非数字短文案 TextView 兜底）getCurrentTextColor，普通/动态/深浅都照原生，读不到警告退旧跟图标主色。日志「百度贴吧:原生文字色 选中=/未选中=」坐实，SkinManager 失败记警告。复核补：原生 getPureDrawable 是 setTintList 皮肤色 SRC_IN，重染 alpha 按皮肤色相乘（深色白90%不许变白100%），CAM_X0105 资源 id 缓存免逐格查名、颜色每轮照问换肤跟上。
- 验证：Java 全量桩编译（jdk21+android-37 android.jar，122源）59 个缺 androidx/libxposed 既有错误与基线相同、贴吧文件零错误，git diff --check（贴吧目录）通过。没装机真机未验；发版后深浅色各看贴吧四格图标/文字颜色对不对原生（深色图标白90、文字白80，浅色图标 #141414、文字 #000311）、拖动胶囊两态文字色、中间+蓝底照旧，日志原生文字色行坐实读到哪两个色。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）淘宝 Dock消失+首页图标不原生+拖动小图标+视频盖层

- 山口真机（2027-01-02 02:50，0.2.224）：淘宝 Dock 会消失，首页图标还是没有像原生那样，拖动高亮会显示小图标，视频界面不知道盖了一层什么东西。仔细拆官方包 10.70.30 点到点本地改，只改淘宝分类 TaobaoSpec/TaobaoIcons/TaobaoBaseColor，不推送不发版，版本号不动，不画勾。叠在淘宝粉条/结算栏没抬等本地批之上；0.2.224 热重载没强停宿主时新代码不挂 Dock 已另批修，本批审计冷启动代码本身。无新日志，原因官方包反编译+2027-01-01 16:51 淘宝日志+代码审计，下一轮日志坐实。
- Dock 消失：三条路都堵。①冷启动图标/内容异步装载慢，默认 90 帧挂载验真窗过期就拆除恢复原生栏且不重试，Dock 整段不见要强停才回来。②官方包实证淘宝两套藏栏机制（控制器 INVISIBLE/首页二楼 GONE）恢复可能不对栏本身调 setVisibility(VISIBLE)，共用层跟原生全藏后没人再同步，底部全空不回来。③守卫 preDraw 与帧回调同帧各计一帧，消息/视频格补压+底色带整树扫 cadence 翻倍（每 3 帧扫 6000 节点）抢主线程。改法只淘宝：TaobaoSpec 开已有默认关钩子 mountVerifyFrames=240+retryMountAfterFail（拆除后 800ms 有界重挂最多 10 次，其它家不变）；守卫每帧看原生栏显隐、变化记「原生栏显隐变化」行、变回显示当帧通知 Dock 对账；守卫帧数只在帧回调计，补压 cadence 回真 6 帧。残留：更新后没强停的热重载没重挂已另批修；视频收圆残留（二级页停 30 秒误收）靠日志分清是不是只剩圆，要不要关 mayHide 退旧口径等山口点头不擅改。
- 首页图标不原生+拖动小图标同根：官方包实证 mIconView 与前景层同是 52dp 画布（日志前景 169x169px），字形只占中间带；两态直取裁字形带放大进 30dp 画布字形保持原生 22.75dp，前景帧旧路把整层 52dp 缩进 30dp 画布，前景字形缩到约六成且和落定图不对齐，首页变后图小一号、拖动胶囊露出它就是小图标。改法只 TaobaoIcons：前景帧改同字形带几何（画布中心对字形中心、只取 30/52 带放大）；两层同可见只在真交叉淡化（任一 alpha<0.98）才叠加，落定态只取前景不叠小图；首页前景签名下钻三层子孙（容器内孙层换图签名也变，守卫当帧通知跟随，变过去变回来同口径）。
- 拖动其余格小图标：冷启动 drawable 没装载取空图记 1.5 秒失败冷却不分图，期间共用层通用裁格小图进两态缓存，拖动开始直接用缓存就是小图。改法只 TaobaoIcons：失败冷却只认同一份图（键含 drawable 身份，图装上键变立刻重取替换）；每格每态记最近一张正常大小本家图，失败/冷却/小图/异常返回它不退 null，通用裁格图不再进淘宝两态缓存。残留：冷启动第一帧本家图全无时仍可能短暂通用图，dynamicFill 每轮重问替换。
- 视频盖层：确定性漏洞先堵——视频格宿主会藏原生栏，守卫旧门控 mainShown 把抬高/压带/延伸全挡在门外，视频控件大概率没人抬、原生底部遮罩与 Dock 叠加；真抬到时嵌套候选只留最外组，包着控件的底部渐变罩整组抬到 Dock 上方浮着就是盖层，底判据还允许屏底以下 100dp 把屏外停放层拉进屏。改法只 TaobaoBaseColor：视频格栏藏着守卫也照跑抬高/压带/延伸；外层比内层控件行高 >24dp 只抬内层真控件行、罩留原生位；底判据收回屏底+8dp、控件行高上限 150→96dp；底色带压透明排除渐变背景（原生遮罩不压）；记账层被 Pager 回收 detach 还原偏移删记账；抬高日志加背景类名/alpha+层 alpha 指认盖层真名。控件照旧 Dock 上方 4dp 可点击，视频照旧铺满 Dock 后面。残留：延伸容器拉伸底锚罩未改（怕底色回来），日志抬高行对不上再收窄。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、淘宝文件零错误，git diff --check 通过。没装机真机未验；发版后强停冷启动看淘宝 Dock 还消不消失、首页上滑变图/回顶变回大小位置照不照原生、刚打开立刻拖胶囊五格高亮大小、视频界面还有没有盖层且控件在 Dock 上方点得动上滑收圆下滑/点圆展开。日志「统一Dock重试/首页前景状态变化/首页图标变回判定/抬高认到 格=1 控件=视频控件 层=背景=」坐实。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）淘宝粉条/结算栏没抬、联通首页上滑底部多东西、QQ小图标+进聊天顿采样停

- 山口真机（2027-01-02 02:50-02:58，0.2.224）：淘宝首页粉色优惠券条和购物车结算栏都没有抬高；中国联通首页上滑的时候底部多了个东西；QQ 还是有小图标，进聊天会轻微顿一下、Dock 会没有采样再进聊天。仔细拆官方包点到点本地改，不推送不发版，版本号不动，不画勾。叠在下方热重载补挂本地批之上：0.2.224 更新后其它改过没生效已查明是热重载拆 Dock 后新代没重挂，三处报告都可能混有半接管，但本批逐家审计冷启动代码本身，不拿热重载糊过去。无新日志（淘宝有截图 15580_3_ibgu.jpg），原因官方包+代码审计，下一轮日志坐实。
- 淘宝粉条/结算栏：截图粉条整条在 Dock 下方，文案服务端下发不在 dex、条可能是 DX 画布整条带描述。旧抬高冷启动确定性漏洞：只搜 tbTabFragment 子树（悬浮兄弟层认不到）、只靠 preDraw 帧数扫（静止不重绘异步条一直停下面）、INVISIBLE 隐藏页文案可先命中记账、爬升跳过文案层本身（DX 根层认不到）、深度16/预算8000 可能耗尽、结算只认 startsWith、记账层被换不处理、认不到日志无候选、祖先 clip 可裁掉抬高段。改法只 TaobaoBaseColor.java 格0/格3：decor 全窗 DFS 深32/预算30000，剪滚动层/INVISIBLE/GONE/原生栏/Dock 层防误认信息流红条；粉条/结算双条件文案放宽（结算含字即可），爬升含文案层本身逐级最小整宽底条，多候选取底最贴屏底；无文案严格结构兜底（贴屏底整宽矮条+可点击+排除原生栏/输入框/视频面，日志明记结构兜底）；vsync cadence 进格头6秒 preDraw 每帧、头12秒每120ms、之后每1秒，已认到每2秒复查实例换没换；固定 Dock 上方4dp、祖先 clip 打开记账、切格拆除还原；认到记层名/尺寸/原生底/目标底/实测底，实测没到位警告不报已抬，认不到约1.5/6/15秒警告三次带扫节点/文案命中/候选底条。残留：结构兜底可能认错同形运营条（日志层名文案可判），条在滚动层 sticky/WebView 内仍认不到（警告写滚动层内文案），wrap-content 父层抬高段触摸可能不派发，粉条不出现时进格记三次没认到警告。
- 联通首页底部多东西：无截图无日志不能坐实哪一层。官方包13.3首页布局实测 SmartRefreshLayout 外四组底部锚底层，此前只认拖拽回顶箭头和定位条，没认第二颗回顶箭头 home_scroll_top（初始GONE、上滑才显示、marginBottom20dp、右端露出胶囊约14dp，时机最吻合）和底部提示条 main_bottom_toast_layout。改法只 UnicomBaseColor.java + UnifiedDock 联通独有 dockBottomIgnoringNavVisibility 路：两层同口径抬 Dock 上方4dp记账还原，箭头复搜周期性、isShown 连祖先判；修审计坐实副作用——内层下内边距还原收窄到外层子树防误还原其它格、外层已垫热重载残留折回原值不叠加、clipToPadding 差值才写、导航内边距超64dp不采信、可见框底小幅偏离钉住底边时钉回（键盘大缩照旧抬）；新增首页底部层普查日志（dockTop/屏底/scrollY/下内边距/clip/子层底/原生栏/底部层类名id几何alpha背景ty父链，出现消失换位记一行）。残留：若多出的是上拉加载页脚或服务端悬浮层，普查扫不到刷新容器内，需截图形状位置；两颗箭头同显会同抬重叠成一颗；复搜/普查新增守卫活，滑动变卡先看这两处。
- QQ小图标：热重载之外冷启动真漏路——QqIcons.capture 多条失败路返回 null（没图标层/冷却暂显空/空图同图暂显空/异常），共用层通用裁格小图进两态缓存推上屏、落定替换就是小变大，通用学图同样污染拖动高亮，动画空帧退通用轻帧、占框>92%假大帧原样推，基线字形失败时被丢弃。改法 QqIcons.java 本家正常大小兜底链（同态暂显→同态落定→旧键暂显→另一态），失败/冷却/异常/动画空帧一律返回它不退通用；基线字形归一82%暂显；动画帧占框<82%或>92%归一82%（弹跳过冲约89%原样，动画照播）。UnifiedDock 只动 QQ 门控路（sampleBelowDockOnly+pinDockToDecorGeometry 同开全仓只有QQ，grep实证，其它家不变）：通用学图/裁格/当前图不进缓存不推画面，本家图没到暂用上一帧本家图、第一帧只显文字，400ms有界补刷10次。残留：冷启动第一帧本家图全无时短暂只显文字（宁可如此不先小后大），兜底可能短暂另一态同字形。
- QQ进聊天顿/采样停：守卫原生栏藏时每帧催重录与玻璃16ms节拍翻倍抢主线程；每30帧两路整树扫各6000预算转场撞帧；聊天独立 ChatActivity 盖住主窗口后旧守卫还扫主页面；siblings 先递归整支才判几何；采样认不到保留节点大支整支 v.draw 软件重放整页、半拆录空图，日志签名含逐帧平移量刷盘。改法 QqBaseColor.java 守卫只进/出覆盖边沿催一帧、窗口被盖算覆盖停扫停钉回来对账、整树补认刚进覆盖45帧不扫覆盖期120帧（导航三项每帧照压、底色认层口径不变，滚动藏栏色带晚建最迟约2秒代价）、几何先判免递归、类名判定按类缓存；UnifiedDock QQ门控采样条带外剪枝、大支下钻子层逐层直画保留节点不整支重放、日志签名去平移量补直画/退旧/下钻/首个退旧/首个排除。残留：下钻手动近似可能少 scrim/阴影一层，未盖部分亮度真机看；还顿按采样日志判重放还是宿主转场。
- 验证：三家合并后 Java 全量桩编译（jdk21+android-37 android.jar，122源）59个缺 androidx/libxposed 既有错误与基线相同、本批文件零错误（UnifiedDock 只有既有 unchecked 提示），git diff --check 通过。没装机真机未验。发版后先强停冷启动逐家看：淘宝粉条/结算栏整条停 Dock 上方4dp可点不先露底再跳、信息流红条不被抬；联通首页上滑底部右端还露不露东西、箭头完整停 Dock 上方、滑全末项/下拉刷新/定位条照旧；QQ四格第一帧正常大小、拖动高亮、动画照播、进聊天不顿未盖 Dock 跟画面、频道/联系人/动态底色照旧。再更新模块不强停看热重载补挂后同样表现。日志淘宝「抬高认到/没认到警告/没到位」、联通「#home_scroll_top/首页底部提示条/首页底部层普查/已垫残留/Dock定位钉住」、QQ「本家图兜底/还没学到/动画帧字形占框/聊天覆盖采样」坐实。

## 未发版（叠在 0.2.224 之上，版本号仍 0.2.224/424，真机未验）更新后 Muse 认 Dock 晚、其它改过没生效、软件名称全变

- 山口真机（2027-01-02 02:31-02:43，0.2.224）：Muse 认 Dock 晚了一会，然后其它改过的都没生效；这次更新软件名称全变了。本地改不推送不发版，版本号不动，不画勾。无新日志，先核包再查代码：0.2.224 APK 的 classes.dex 里本批日志串都在（覆盖层真层级/赚现金/首页图标变回判定/两态资源扫描/锚点重认成功/动画帧字形占框等），Manifest 与 0.2.223 相比只变 versionCode/versionName，application/activity label 仍 HoverBar，scope.list 与 module.prop 名称/作用域未变，各家 Spec 的 pkg/label 配对逐家核对无错位。所以不是打包漏批，也不是包里把软件名改了。
- 其它没生效原因：热重载接管断了一截。旧代 onHotReloading 已把 Dock 拆掉，新代 onHotReloaded 重新 dispatch 只装 onAttachedToWindow 等钩子；原生栏早已 attach 在当前窗口里，不会再触发 attach 回调。UnifiedDock.attach 旧路只刷新已有 Holder，Holder 为空只记「还没认到原生栏」警告，不在当前 decor 里重认已 attach 的原生栏。结果新代代码进了宿主进程却一直没挂 Dock，本批改动看不到，要强停宿主冷启动才生效。改法：attach 先核当前 Activity 包名与本家一致，已有活 Holder 照旧刷新；没有活 Holder 时只在热重载补挂这一刻有界遍历当前 decor（深度 32/预算 20000），仍只认本家 Spec 锚点类/id/validate，认到当场 transform 挂新代 Dock，认不到警告写清 Activity/锚点。冷启动正常路仍靠 attach 钩子当帧认栏，不走扫描判页面。
- Muse 晚原因：锚点重认在后台扫 dex，入口重试旧路首轮先等 3 秒、之后每 3 秒一次，重认完成还要等下一轮才装钩子铺 Dock。改法只 Muse 入口：首轮 250ms、之后每 500ms 有界重试最多 60 次（约 30 秒），锚点重认完成后半秒内装钩子并当场 attach；失败仍明记次数，不锁死。
- 软件名称：包内名称/作用域/各家 pkg-label 配对未变，设置页旧路分类与 HostCell 列表没有稳定 key，分类展开/更新重组时组合槽位按位置复用，图标 remember(pkg) 与名称/开关状态存在串位风险。改法只设置页：分类按分类名 key、应用页与日志页每个软件格按 pkg key，图标/名称/启用状态同包绑定；名称仍走 Hosts.label(pkg) 原口径，不改任何软件名。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批 Java 文件零错误，git diff --check 通过；Kotlin 设置页只加 key 绑定未做完整编译。没装机真机未验。发版后更新模块不强停宿主，直接回已打开的宿主看 Dock 是否当场回来、本批改动是否生效，日志「热重载补挂认到已attach原生栏」坐实；Muse 看 Dock 是否不再晚几秒，日志重试结果/锚点重认后 attach 坐实；设置页展开各分类看图标、名称、绿点是否同属一个软件，日志页只记这几家同样核对。若软件名称仍全变，需要山口截图指明是哪一处名称（设置页/LSPosed 作用域/桌面），包内证据显示名称本身没改，不猜。

## 0.2.224（2027-01-02 山口批准发，真机未验）Muse/GitHub/ChatGPT/YouTube/Instagram/微信/QQ/贴吧/小红书清理/京东/淘宝/得物/联通

- 本节以下至 0.2.223 节前为 0.2.224 内容。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）联通首页滑不全+Dock偶尔下沉、QQ打开图标小变大

- 山口真机（2027-01-02 01:40-01:44，0.2.223）：中国联通首页滑不全、滑不动了、下面还有很多内容；联通 Dock 偶尔下沉；QQ 打开图标小变大，不要小图标。仔细拆官方包点到点本地改，不推送不发版，版本号不动，不画勾。只改联通分类 UnicomBaseColor.java、QQ 分类 QqIcons.java，UnifiedDock.java 只动已有默认关钩子 dockBottomIgnoringNavVisibility（只有联通开）的几何/导航内边距路，其它家一字不变。叠在联通我的页 H5 留白等本地批之上，服务页四 ID 留白/我的 H5 页内垫/定位条箭头抬高/浅色玻璃口径不动。无新日志，原因官方包拆包+代码审计，下一轮日志坐实。
- 联通首页滑不全原因：官方包 13.3 首页 unicome_main_home_fragment 是 SmartRefreshLayout 里 ConsecutiveScrollerLayout2#scrollerLayout 套 ConsecutiveViewPager，页内再套 ConsecutiveScrollerLayout+HomeWebView#home_webview/推荐列表，滚动由外层连续滚动器分发给内层（主 dex 是壳、类体拆不到，布局实证；连续滚动器可滚范围=子层高和-自身高+下内边距按公开 ConsecutiveScroller 机制核对）。旧底部留白认不到连续滚动器，转去给内层 WebView/列表写下内边距，内层视口/滚动交接量被改、可滚范围被截，下面一大截滑不上来。改法只首页格0：留白加在最外层 ConsecutiveScrollerLayout2#scrollerLayout 下内边距上（原值+导航区+76dp，clipToPadding 关，内容照旧从 Dock 后滚过，整页多滑一个 Dock 带、末项停 Dock 上方约 4dp），内层一字不动，旧版写进首页内层的下内边距按记账还原；认不到外层警告不退内层乱垫。残留如实：宿主 fork 的连续滚动器若改过范围公式，外层垫可能不增范围，日志「列表底部留白 格=0 首页外层ConsecutiveScrollerLayout2#scrollerLayout 尺寸下内边距原→新」坐实认层，画面滑到底末项露不露得全判效果。
- 联通 Dock 偶尔下沉原因：稳定导航内边距（忽略显隐）瞬时读到 0 时（insets 没到/转场中）几何封顶失效，可见框底=屏底，Dock 沉一个导航区高，且没有 insets 监听、要等下一次布局/刷新才钉回，所以偶尔下沉还停一会。改法只联通钩子路：正值导航内边距记账（64dp 量级内才记），瞬时读 0 用记账值；记账也没有时从可见框底差推导航量级（12-64dp 才认，键盘量级不认）顶上，还推不出有界 300ms 重试几何最多 20 次、insets 到自动钉回；联通分类定位条/箭头/留白目标同口径记账防沉。日志「Dock下沉防护 稳定导航内边距读到0 可见框底=/覆盖层高=/采用=/重试=」坐实。键盘升起可见框大缩照旧抬 Dock，不封掉。
- QQ 小变大原因：落定图归一已有，但三条旁路漏小图——动画帧 animIcon 原样推 Lottie 起始/中间小字形帧；字形占框 <40% 加载半截判没学到返回 null、共用层拿通用裁格小图暂显；抓图失败/400ms 冷却返回 null 同样退通用小图，落定图替换时就是小变大。改法只 QQ：动画帧占框不到落定 82% 先按墨迹归一到 82% 再推（形状动画照旧、大小不跳，占框已到/超过落定的帧原样不压弹跳过冲，代价是 ENTER 动画里变大那一下被抹掉，山口已明确不要小图标）；加载半截图也归一到 82% 暂显不进落定缓存、400ms 后重抓；每格每态记最近一张本家正常大小图，失败/冷却/同图没学到返回它不退通用小图（本家暂显图也没有时如实警告退通用，残留首帧风险靠日志判）。日志「QQ:动画帧字形占框N%小于落定，归一到82%推画面」「字形占框N%加载半截，归一到82%暂显」「返回本家正常大小暂显图不退通用小图」坐实。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看联通首页连续滑到底下面内容露不露得全、末项停 Dock 上方、内容从 Dock 后过、下拉刷新/工具栏照旧、定位条箭头照旧抬，Dock 还偶尔下沉不、切格/键盘/二级页返回位置稳不稳，QQ 冷打开图标第一帧大小正不正常、选中动画还播不播、拖胶囊高亮大小、角标照旧。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）京东逛赚现金/AI穿搭闪+赚现金/三杠 Dock 真层级

- 山口真机（2027-01-02 01:17-01:22，0.2.223，截图 workspace/user/files/15579_2_0tmq.jpg）：京东逛点右上赚现金出现新界面时一直闪（同拼多多领券那种闪），逛上面频道里 AI穿搭界面也一直闪；点赚现金时 Dock 要在下一层（真层级，未盖住部分照常在，不隐藏又出现），逛左上三杠按钮点开时 Dock 也在下一层。只改京东分类 JdSpec.java+JdEntry.java+新增 JdOverlay.java，UnifiedDock.java 新增默认关钩子 dockUnderOverlayExternal（只京东开，其它家层级/采样一字不变），build.sh 白名单+CODEMAP.md 同步，本地改不推送不发版，版本号不动，不画勾。叠在京东逛一直闪/收圆全套等本地批之上，京东不去底色/收圆口径不动。无新日志，原因代码审计+官方包 16.2.85 拆包，下一轮日志坐实。
- 闪的原因：赚现金/AI穿搭文案不在官方包 dex 里，是逛格内服务端下发的二级页/频道页（AI穿搭有 aigc-tryon TaroNative 包），选中格仍是逛格，上一批逛格 33ms+保留层禁软件重放口径覆盖；本批补禁重放下钻（容器认不到保留节点下钻子层直画已提交节点、叶子 WebView 挂硬件层等节点提交、其余叶子跳过空采记首个跳过类名，绝不 v.draw 重放、不冻结，玻璃后跟页面/滚动），沉层后只采 Dock 下面层路同样禁重放，采样日志按签名变化记进二级页/频道页的跳过层。
- 真层级：三杠抽屉官方包实证走 FunctionDrawerFacade.show/close 落逛页内子 Fragment 容器，赚现金无固定层类名；JdOverlay 三杠走门面精确钩子认容器、赚现金走逛格守卫（点按当刻记整屏层基线，原生栏藏起后新整屏层认覆盖层），共用层把挡板+玻璃搬到覆盖层父支紧贴覆盖层前一位，覆盖层没了/原生栏回来/离开逛格搬回原位；认不到只沉 Z 并警告。京东另开已有默认关 passTouchOutsideDock/shieldByTranslation/sampleBelowDockOnly。残留如实：赚现金认层可能误认/漏认，父支屏位偏移/搬支重组闪/守卫扫描卡顿真机看，日志候选类名尺寸坐实再收窄，不猜。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批文件零错误，git diff --check 通过。没装机真机未验；发版后看赚现金/AI穿搭还闪不闪、玻璃后跟不跟、赚现金/三杠 Dock 在不在下一层未盖部分在不在、关掉恢复、顶栏按钮、收圆照旧，日志「覆盖层认到/真层级 Dock沉到下一层/恢复原层/只沉Z警告」「覆盖采样只采Dock下面层 模式=禁软件重放33ms 直画=/跳过=/下钻=/首个跳过=」「三杠抽屉show/close」坐实。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）淘宝八处：优惠券条/结算栏/我的箭头抬高+首页图标变回+消息滑动底色+视频首进底色+视频收圆全套+小图标缓存

- 山口真机（2027-01-02 01:24-01:29，0.2.223）：首页底部粉色优惠券条压在 Dock 下面要抬高（截图 15580_3_ibgu.jpg）；首页图标变了不变回去；购物车结算栏、我的淘宝右下向上箭头也要抬高；消息上滑底色滑出来；视频刚点进去底色在、滑下一个没了；淘宝视频收成圆那一套弄上；Dock 图标还有小图标缓存。只改淘宝分类 TaobaoSpec/TaobaoEntry/TaobaoIcons/TaobaoBaseColor+新增 TaobaoVideoSwipe，build.sh 白名单+CODEMAP.md 同步，共用层不动（只开已有默认关收圆钩子），本地改不推送不发版，版本号不动，不画勾。容器延伸铺底/home 前景签名/updateIconView 钩子/前景有效口径保留。官方包 10.70.30 资源名被剥、优惠券文案服务端下发，抬高按文案/描述认控件。
- 抬高四处同口径：守卫 preDraw 绘制前认层纠正，固定 Dock 上方 4dp（导航区+76dp），出现当帧在抬高位可点击，原 translationY 记账、幂等按原生底重算、切格/拆除还原，认不到记「抬高没认到」不报已抬。优惠券条文案「立即领取」+「待领取/券」认整宽底条（滚动层剪枝防误认列表内红条）；结算栏「结算」+「合计/全选/¥」；我的箭头先描述「回到顶部」后右下小方钮结构兜底（日志分清）；视频控件组底锚整宽行/文案/细进度+右侧操作栏、不含视频面/滚动层。残留：DX 画布无文案层会认不到，箭头结构兜底可能认错悬浮钮，靠抬高认到/没认到日志层名尺寸判。
- 首页图标不变回：钩子加 updateIndicatorView/setSelect（只认首页格+当前在首页+签名去重+传 -1 不改选中，跳首页旧 bug 不复活），签名加变换分桶+两态/前景 drawable 内含位图身份+mMode，守卫记「首页图标变回判定 前景生效true->false 变回落定图」。
- 消息滑动底色+视频首进底色：消息/视频格守卫补压 30→6 帧，内容内整宽矮纯色带压透明（护文字/可点/输入框）；视频格不再还原延伸，延容器链到屏底视频铺满 Dock 后面，底色复查取消视频豁免照判露出量。
- 视频收圆：开 swipeDirectionCollapseTab+swipeCollapseNativeBarMayHide+scrollSurfaceAutoCollapseMs=30000，TaobaoVideoSwipe 旁观喂方向+认点圆。切进先展开、上滑收圆、下滑/点圆展开、停留 30 秒自动收。代价：视频页同窗口二级页可能留圆/展开态，真机看。
- 小图标缓存：五格 dynamicFillIcon 全开每轮重问本家直取替换共用层小图缓存；画布固定 30dp；墨迹高<画布 38% 小图不进缓存不冷却下一轮重问，前景小图拒绝退落定图；缓存键带位图身份。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个既有错误与基线相同、淘宝文件零错误，git diff --check 通过。没装机真机未验；发版后看粉条/结算栏/箭头在不在 Dock 上方点得动、首页下滑变样回顶变不变回、消息上滑底色还滑不滑出来、视频首进底色在不在、切视频展开上滑收圆下滑/点圆展开停 30 秒自动收、视频控件在 Dock 上方、图标还小不小，日志「抬高认到/没认到」「首页图标变回判定」「底色带压透明 格=2」「铺底=视频格内容容器延屏底」「收圆格上滑/下滑/点圆手动展开/停留30秒自动收圆」「小图不进缓存」坐实。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）得物底色还在+图标两态乱（何时改乱审计）

- 山口真机（2027-01-02 01:32，0.2.223）：得物底色还是在，图标选中态和未选中态也乱了，图标之前都是好的，问什么时候又改乱了。只改得物分类 DewuIcons.java+DewuBaseColor.java+DewuSpec.java（只开已有默认关钩子 dynamicFillIcon），本地改不推送不发版，版本号不动，共用层不动，不画勾。无新日志，原因 STATUS+两份旧日志+官方包 6.7.0 aapt2 实测审计。工作树 git HEAD 停 0.2.111，之后各版未提交，git 历史查不到得物最近改动，以下按 STATUS 各节对账。
- 何时改乱：两态直取 2026-12-28 进 0.2.200，2026-12-30 20:12 日志（0.2.212 深色）四格八槽全对上本地图差异 0% 取图 252x192，当时是好的。第一刀 0.2.220 整理批改只画 drawable 复制件，浅色 RootDrawable 复制件不带宿主矩阵栅格对不上本地图，比对四套 16 图全试+全画布 8% 阈值，线框墨迹稀疏错格线框也过阈值；2027-01-01 12:01 日志（0.2.221 浅色）格0线框对上「我」套、格2对上「得物」套，格1线框/格3实心没对上暂用另一态，选中未选中就乱了。第二刀 0.2.222 墨迹归一每态独立缩放居中抹掉原生相对大小中心，通用选中捕获 156 先占实心缓存后不再问本家，两态尺寸混。官方包 6.7.0 四套 id 与 local12 哈希逐一对上、未选中浅色矢量 aa0-aa3，id 没漂移。iconDisplayDp 30 山口未定不擅改。
- 底色原因：具名三层/原生栏/导航栏/父链日志全干净，还在的是铺底——格2探索末帧没认到滚动层、格3我首帧没认到，0.2.222 不清缓存后缓存不分格、切格拿上一格滚动层当本格铺底；判定不看父链真话报假干净；祖先只开 clipChildren/clipToPadding，延伸段可能被 clipBounds/clipToOutline 裁在内容容器底；认不到日志不记候选卡点。
- 改法只得物：比对只在本格图层 id 认出的套内四图、认不出才四套全试；可见层恢复画视图本体照原生矩阵不改显隐；认态加墨迹形状差异≤45%（离线模拟同字形 0.39-0.43/另一态 0.55-0.72/错格 0.66-0.80），diffRatio 早退返回全画布下限不写假 100%；撤墨迹归一两态同 252x192 原生画布，dynamicFillIcon 全格开本地图替换通用 156 裁图。铺底缓存按格分开；祖先 clip 全开 clipBounds 底延屏底顶钉原值记账还原守卫补开；认层预算 6000 深度 20，认不到记最大候选卡点；判定含父链真话还在画的层≠无必警告，铺底行记开 clip 层数/滚动层背景。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、得物三文件零错误，git diff --check 通过。没装机真机未验；发版后看浅色四格两态串不串格、切格拖动字形跳不跳、探索/我底带还在不在、Dock 周围闪不闪，日志直取来源套名与格名一致/取图 252x192/底边 2772/2772/还在画的层=无坐实。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）联通我的页很多内容滑不上来

- 山口真机（2027-01-02 01:36，0.2.223）：联通「我的」界面有很多内容滑不上来了，还有不能被 Dock 挡。只改联通分类 UnicomBaseColor.java，本地改不推送不发版，版本号不动，共用层不动，不画勾。服务页四 ID 留白、Dock 不下沉、浅色玻璃口径不动。无新日志，原因官方包 13.3 布局实证+代码审计。
- 原因：官方包 user_h5_fragment 根 SmartRefreshLayout#user_refreshLayout，内容 LinearLayout#user_login_layout（paddingTop 43dp）里头部行+FrameLayout#user_h5_framelayout（match_parent、无 weight）装 H5 WebView（dex 字符串有 UserH5Fragment 与腾讯 X5 WebView，主 dex 是 SecNeo 壳类体拆不到）。0.2.222 负下边距把 H5 视口撑高导航区+76dp 方向反了：视口越高可滚范围越小，滚到底文档底停在屏底下方一个 Dock 带，最底下一截内容永远滑不上屏，贴视口底的固定栏也沉到屏外。
- 改法只格4：视口不动、底照旧铺屏底内容照旧从 Dock 后滚过；认准 #user_h5_framelayout 内最大可见 WebView（系统/X5 同认，evaluateJavascript 反射、回调接口按宿主类代理），往真滚动层末尾（内层 overflow 滚动容器优先、没有退 body，同源整屏 iframe 一并、跨域如实回报）加导航区+76dp 高透明垫，滚到底末项停 Dock 上沿上方约 4dp，垫高按屏宽 dp 换算 CSS px；贴视口底整宽矮固定栏同步抬同量不沉进 Dock 带，原 bottom 记 dataset、离开我的格/拆除撤垫还原；旧负下边距残留先还原归零不叠加。JS 节流 1.5 秒、页内固定栏扫描 4 秒/滚动层重认 8 秒，守卫 30 帧补认不逐帧抢。
- 验证：JS 抽出 node --check 通过，Java 全量桩编译 59 个既有缺包错误、本批文件零错误，git diff --check 通过。没装机真机未验；发版后看我的页滑到底最后一项露不露得全停 Dock 上方、内容照旧从 Dock 后过、贴底固定栏还沉不沉、切格来回不叠加、下拉刷新照旧，日志「中国联通:列表底部留白 格=4 H5页内垫官方容器#user_h5_framelayout内…视口底/dockTop/垫高」+「我的H5底部留白 已加 W=/scroller=/spacer=/fixed抬=/doc高=/视口高=/可滚=」坐实认到哪层、垫加没加上、可滚量够不够；认不到/跨域/异常日志警告不报干净，按日志再收窄不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）京东逛一直闪（同拼多多领券）

- 山口真机（2027-01-02 01:17，0.2.223）：京东逛会出现和拼多多领券一样一直闪。只改京东分类 JdSpec.java + UnifiedDock.java 新增默认关钩子 retainedOnlySamplingOnTab（只有京东逛格开，其它家采样一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在京东逛收圆全套等本地批之上，京东不去底色/收圆口径不动。无新日志，原因代码审计，下一轮日志坐实。
- 原因：逛格此前没开 stripSamplingOnTab，采样 16ms；全家保留层直画已提交 mRenderNode，但认不到保留节点的子树（节点没提交 displayList/软件层/SurfaceView/非硬件层 WebView）当场退旧路 v.draw 重放宿主绘制。拼多多领券实证绘制带副作用的页被逐帧重放会自激一直闪，领券口径是 33ms 降帧+禁软件采样只直画已提交节点；逛格退旧路子树的重放就是同款嫌疑，16ms 还比领券密一倍。
- 改法只逛格（格1）：JdSpec 开已有默认关 stripSamplingOnTab 采样降 33ms（玻璃跟滚动不冻结），新开 retainedOnlySamplingOnTab 禁软件重放——认不到保留节点的子树跳过空采不 v.draw，画布非硬件也不整帧退旧路；直画已提交节点口径不变。其它格恢复 16ms 全家口径。残留如实：被跳过的子树若正是逛页主内容层，玻璃后该层空采（不闪但没采样），日志「禁软件重放跳过=N层 首个跳过=类名」坐实是哪层，下一轮按那层挂硬件层/认源收窄，不猜；SurfaceView 视频帧保留层和旧路本就都采不到，同旧口径。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批两文件零错误，git diff --check 通过。没装机真机未验；发版后看逛页还闪不闪、玻璃后内容跟不跟滚动/视频、收圆照旧、回首页采样恢复，日志「京东:玻璃采样降帧 格=1」「京东:保留层采样 格=1 直画已提交节点=/禁软件重放跳过=/首个跳过=」坐实。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）京东逛收圆全套

- 山口真机（2027-01-02 01:16，0.2.223）：逛收圆那一套加上。只改京东分类 JdSpec.java+JdEntry.java+新增 JdVideoSwipe.java，build.sh 白名单+CODEMAP.md 同步，共用层不动（只开已有默认关钩子），本地改不推送不发版，版本号不动，不画勾。京东不去底色不动。叠在京东逛采样保留层确定等本地批之上。
- 旧路只有 collapseOnHide+collapseTab=1 等宿主藏原生栏才收圆：切进逛可能直接收、下滑/点圆没人展开、无 30 秒自动收。改法只京东：JdSpec 开 swipeDirectionCollapseTab+swipeCollapseNativeBarMayHide+scrollSurfaceAutoCollapseMs=30000，新增 JdVideoSwipe 本家触摸旁观只看不拦喂方向+认左下圆点按。切到逛先展开，上滑收圆、下滑/点圆展开、停留 30 秒自动收，滑动/点圆重新计时；同一手势同方向只报一次防逐帧重复同步抢主线程。残留：逛页点进同窗口二级页可能还留圆/展开态，真机看。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、京东文件零错误，git diff --check 通过。没装机真机未验；发版后看切逛展开、上滑收圆、下滑展开、点圆展开、停 30 秒自动收、回首页 Dock 在、逛滑动卡不卡，日志「京东:逛滑动方向旁观已挂上」「收圆格上滑/下滑 Dock=」「收圆格点圆手动展开」「视频区停留30秒自动收圆」坐实。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）京东逛界面采样保留层确定

- 山口真机（2027-01-02 01:11，0.2.223）：京东有没有改采样方式、逛这个界面确定一下。本地改不推送不发版，版本号不动，不画勾。叠在贴吧/小红书画勾等本地批之上。
- 核对结论：京东 JdSpec 没开 stripSamplingOnTab/drawRetainedSampling 本家采样钩子，逛格（格1，collapseTab=1）同其它格走全家保留层 paintHost（UnifiedDock.paintHost 直画 decor 子层已提交 mRenderNode，认不到的子树退旧路 v.draw），间隔 16ms 没降帧。0.2.223 包里全家保留层已在（2027-01-01 山口定全部改），京东逛不是旧整树重绘路。
- 日志缺口：保留层采样日志旧口径只按家+模式 logOnce/warnOnce，首页格先记过「全保留」后切到逛格同模式不再记，日志坐实不了逛格；画布非硬件整帧退旧路旧口径还不记日志。改法只日志：paintHost 带 selected 格号进日志行和 logOnce 键（每格首次采样模式各记一行，含退旧路层数/首个退旧类名），画布非硬件退旧路补 warnOnce 按格记；画法/间隔/京东分类一字不变，Muse 直调 paintHost 不带格号口径不变。
- 残留如实：逛页视频若是 SurfaceView 独立 surface 嵌在保留节点里，保留层和旧路都采不到视频帧本身（玻璃后是占位底，同旧口径），日志「直画已提交节点=N 退旧路=0」只坐实走保留层不坐实视频帧进玻璃；真机看逛页 Dock/收圆玻璃后视频画面跟不跟、日志「京东:保留层采样 格=1 直画已提交节点=/退旧路=/首个退旧=」坐实这一格模式。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）贴吧消息底色+拖动高亮+动画（日志 01-02 01:07）

- 山口真机日志 hoverbar-log-0102-0107_1_nnd3.txt（0.2.223）：贴吧消息底色、拖动高亮、动画。只改贴吧分类 TiebaIcons.java+TiebaBaseColor.java+STATUS.md，共用层不动，本地改不推送不发版，不画勾。
- 日志证据：线框/实心直取全异常 Resource ID #0x1c/#0x1，拖动开始两态除选中格外实心全未学到（拖过去不变样）；动画帧直取格3/格4 动图层和静态层 e 都没认到，但格内明明有 FrameLayout 79x100 里 ImageView 79x79 alpha=0.8 正在弹跳；消息格底色复查铺底=ViewPager2$RecyclerViewImpl无边距参数铺不了，却报露出底条=0px 还在画的层=无（假干净，露出量是祖先满屏量的）。
- 原因：宿主更新/Titan 热补丁下格子字段 o/p/e 不可靠（o=0x1c、p=0x1 不是资源 id，e 认不到），旧路全靠字段；消息页真滚动层是 ViewPager2 内层 RecyclerViewImpl 无边距参数，旧铺底直接放弃。
- 改法只贴吧：两态资源字段值先验 drawable 类型，不对就扫格子全部 int 字段找 drawable 资源 id 相邻对，按当前图标层图墨迹比对定向当前态/对态（判不准按字段序），扫描候选数/定向结果记日志，扫不到警告如实；静态图标层 e 字段认不到按官方包 id 0x7f091229 认、再按结构认图标框内带 drawable 的 ImageView，动图层 f/g 按官方包 id 0x7f091228/0x7f092d15 兜底，弹跳记录重播口径不变；消息铺底内层无边距参数时爬祖先找底边停栏上沿的整宽带边距祖先（ViewPager2 本体）伸到屏底，内层下内边距补缺口保末项，原值记账拆除还原；底色复查铺底含铺不了/超封顶报没去净不报干净。
- 验证：Java 全量桩编译（jdk21+android.jar）本批文件零错误，git diff --check（贴吧目录）通过。没装机真机未验；发版后冷启动直接拖胶囊看各格高亮变不变样、点各格图标弹跳有没有、消息页底色还在不在，日志「两态资源扫描定向/按字段序/候选=」「动画帧直取 路=静态层e弹跳」「铺底=…(内层…无边距爬祖先)底…→屏底」坐实；若扫描候选=0 说明字段里真没有资源 id，下一轮靠捕获学图持久化再议，不猜。

## ✓ 小红书整家画勾（山口 2027-01-02 01:08 真机确认「小红书ok了」，0.2.223）+ 清理没必要日志代码

- 山口真机（2027-01-02 01:08，0.2.223/423）：小红书ok了。小红书整家画勾（认栏认全/底色去净/角标读对/日志写全说真话/长按拖动五大类同口径；底色去净此前已于 2026-12-31 19:35 单独画勾，本次整家确认）。清理本地改不推送不发版，版本号仍 0.2.223/423，叠在 QQ/微信/Instagram/YouTube/ChatGPT/GitHub/Muse 等本地批之上，只改小红书分类 XhsBaseColor.java+XhsIcons.java+CODEMAP.md 补漏 XhsIcons+STATUS.md，共用层不动。清理本身真机未验，下版山口复查小红书照旧即可。
- 生效代码（0.2.223，勿丢）：认栏 XhsSpec anchorClass=com.xingin.xhs.homepage.tabbar.TabBarView、anchorId=null，五格首页/热门/＋/消息/我，pressTransparentBase 开、collapseOnHide 关，显隐跟原生、点击转发原生、选中/文字/角标实时取原生格（通用全格角标读照旧）；真层级 dockParent 认 IndexView(DrawerLayout) 抽屉的内容子层挂 Dock，菜单滑动盖住 Dock、未盖部分照常在；keepNativeBarAlphaZero+followBarAncestors+mountVerifyFrames=300+retryMountAfterFail（冷启动开屏广告后有界重试重挂）；passTouchOutsideDock（Dock 矩形外按下穿透放行顶栏按钮）+shieldByTranslation（挡板平移落 Dock 带不吃顶栏点按）；keepNavTransparentWhenBarHidden（栏藏时段宿主写导航栏色改透明）；中间格 popupSlot=2、cellLabel 格2 压空无文字、iconDisplayDp 格2 48dp/普通格 24dp。
- 生效图标（XhsIcons）：两态直喂 icons-svg/xhs 存档官方矢量五格（热门官方 PNG 描摹），线框按深浅烘内容色（深 0xFFEDEDED/浅 0xFF161616）、选中小红书红 #FF2442，中间宽圆角红底 46x36dp 白加号两态同图，栅格 48dp 像素，animIcon 按排除整宽背景层后的非 GONE 子层数格守选中图不让通用动画帧拿原生文字裁图换存图，格数对不上 5 格不喂存图走通用取图并警告。
- 生效底色（XhsBaseColor）：切格/挂载后有界 240 帧复查+常驻 decor preDraw 守卫（只原生栏显示的主界面守、二级页放行，每帧只读比对导航栏色差值压回、铺底脏/每 240 绘制帧强制重认才补 apply）；hideNativeIcons 栏+全部子层 alpha/elevation/translationZ 全压 0 藏净图标影子、原值记账拆除还原；祖先 4 层/整宽矮兄弟 pressTransparentExternal 压透明登记写回拦截；全链铺底 findScrollLayers 搜根原生栏祖父层、限深 24、预算 8000 认全部竖向滚动层最深在前，每层 extendScrollToBottom 伸屏底（负边距单调推、半生效 8 帧转显式高度）+openClipBottom 只放底部 clip 顶边钉原上内边距不透顶栏，stretchAncestors 祖先链开 clip/留位祖先伸屏底，stretchRnRoot RN 根层显式高度推 JS 留位，pressSeamLeaf 整宽矮缝线叶子压透明；认不到滚动层退内容层/页根兜底；判定只认最内层有效底（祖先 clip 裁掉的截算露出）+原生栏背景/alpha+导航栏压后实测，量不到不报干净；全部原值记账 onTeardown 还原（边距/内边距/clip/clipBounds/高度/原生栏 alpha/elevation/translationZ）。
- 清理删（只成功日志和只为日志/无数据的代码，生效机制一字不动，两文件 1273→1219 行）：XhsBaseColor 删守卫压回导航栏色/守卫补铺/原生栏图标藏净/负边距转显式高度四处成功日志与底色复查干净成功日志（判定照旧算、干净直接返回、没去净警告照旧报全实测），删只为日志的 guardFixes/nativeHiddenLogged/cleared/seen 记账（press 不再带 State 参数、hideNativeIcons 不再数层数）和只写不读的 pavedScroll 单层缓存；XhsIcons 删存图标喂 Dock 成功 logOnce，删存图数据里不存在的 M 挖空元素分支+PorterDuff import 与 accent 色分支+ACCENT 常量（数据只有 S/F/R、content/十六进制色）。失败警告全留：底色守卫抛异常/没挂上 warn、底色复查动作抛异常 warn、底色复查没去净 warn、存图标格数对不上/栅格失败 warnOnce。小红书分类现无任何成功日志。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，小红书四文件）通过、git diff --check（小红书目录）通过。清理后没装机真机未验；下版看小红书五格照旧、顶栏按钮点得动、菜单层级照旧、Dock 后没底色没影子、日志只剩失败警告无成功刷屏。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）QQ 进聊天采样断层+频道/联系人/动态底色

- 山口真机（2027-01-02 00:57，0.2.223）：QQ 点进聊天 Dock 会停止采样有断层感，层级都没问题了；频道底色、联系人/动态导航栏底色还在（0.2.222 那轮 keepNavTransparentWhenBarHidden 只 QQ+频道常驻守卫认页面支底部带，没压住）。只改 QQ 分类 QqSpec.java+QqBaseColor.java + UnifiedDock.java 新增默认关钩子 sampleBelowDockOnly（只有 QQ 开，其它家采样一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。QQ 图标/角标/右滑几何钉住/拖动拦截已改处一字不动。无新日志，原因代码审计，下一轮日志坐实。
- 聊天采样断层原因：真层级 Dock 在内容支里、聊天层后位兄弟支盖在上面，旧采样把整棵 decor 都画进玻璃，盖住 Dock 的聊天层也采进去，未盖部分折射聊天假画面、和旁边真画面对不上就是断层；保留层采样手动下钻祖先支只补 left/top+matrix，matrix 不含 translationX/Y，聊天滑入主支平移逐帧变、采样图停在滑入前位置，看着像停止采样。改法只 QQ：sampleBelowDockOnly 采样只画 Dock 下面层（每层祖先只画排在 Dock 支前面的兄弟支，覆盖层整支不采），祖先平移补齐，聊天覆盖期间 QqBaseColor 守卫每帧 invalidateDockExternal 催玻璃重录；层级口径不动，未盖部分跟主画面、盖住部分不露假画面。日志「QQ:聊天覆盖采样只采Dock下面层 排除上层分支=/祖先平移≈」坐实。
- 三处底色没压住原因：①导航栏写回拦截钩 Window 抽象方法从来没挂上（既有实证），真压色靠守卫；旧守卫只看导航栏颜色，颜色已透明时分隔线/对比度保护被写回照样画色带，守卫不触发、复查只报颜色假干净——联系人/动态导航栏底色漏在这里。②QQBlurViewWrapper 模糊底只认栏父容器兄弟，频道/联系人/动态页分支里挂的模糊底漏认漏压。③底部色带只频道格认、只认不透明纯色 ColorDrawable、底边贴屏底容差一栏高、半透明带 alpha 不到 200 挡掉、自绘带无背景清不掉，联系人/动态页分支色带根本没认。改法只 QQ：守卫每帧三项全查（颜色/分隔线/对比度）差值才压并记写回值，压不掉警告；模糊底整树限深限预算认、全压 alpha/elevation/translationZ；频道/联系人/动态三格认页面分支贴底部整宽矮色带（背景/前景任一 drawable 真会画或类名明说自绘带，无文字/可点/图片子层、非滚动网页内容层才压，消息格不动），几何接近被挡的记近失原因进复查日志；栏兄弟色带放宽到纯容器带。复查日志加分隔线/对比度实测+三格色带认到/近失+模糊底共几层父层，没认到不报干净。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误（UnifiedDock 只有既有 unchecked 提示），git diff --check 通过。没装机真机未验；发版后看 QQ 点进聊天滑入全过程未盖 Dock 玻璃跟不跟主画面、还有没有断层、盖住部分不露聊天假画面、返回照旧，频道/联系人/动态底色还在不在、滚动藏栏导航区还出不出色带、帖子卡片/评论框/操作栏照旧不被压，日志「聊天覆盖采样只采Dock下面层」「底色守卫拦下导航栏写回 颜色=/分隔线=/对比度保护=」「底色复查 …分隔线=/对比度保护=/模糊底=…共N层/频道|联系人|动态底部色带认到压透明=N层或近失=」坐实；若底色还在，近失行/露出底条/还在画的层能判真层是哪层再收窄，不猜。残留如实：聊天若是独立 Activity 窗口（官方包 9.5.0 清单有 com.tencent.aio.main.activity.ChatActivity），同窗口覆盖口径管的是滑入/后位层时段，独立窗口全盖后 Dock 本就不露；色带若是整页背景层露出（内容底没到屏底）本批不铺内容不动高度，靠露出底条日志判。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）微信首页滑动列表有点卡

- 山口真机（2027-01-02 00:55，0.2.223）：微信首页滑动列表有点卡。只改微信分类 WechatSpec.java+WechatBaseColor.java + UnifiedDock.java 里只有微信开的覆盖层守卫（dockUnderVisibleViewClass 只有微信填类名，其它家一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在微信存图标+下拉小程序真层级本地批之上，存图标/小程序层级/底色口径本身不动。无新日志，原因代码审计，下一轮日志坐实。
- 审计结论：微信本家没有常驻守卫/逐帧扫描——底色复查只在切格/挂载后跑 60 帧；角标/取图只在原生栏子树文字/图片/显隐变化时刷新，存图标有缓存，图标动画跟随只在点格后有界帧且只读选中格，首页列表滚动都不触发这几条。真重复活三处：①玻璃采样默认 16ms 重录保留层+模糊，首页会话列表本身重，采样和列表滚动抢同一帧；②切格 60 帧复查每帧全走原生栏子树 hideNativeIcons（逐层类名小写+资源名查询判角标）+祖先/兄弟扫描+导航栏重压，切回首页立刻滑动时前约一秒和列表抢主线程；③上一批下拉小程序覆盖层守卫认不到覆盖层时每 30 帧全树扫 6000 节点预算（含会话行和 Dock 子树），滚动中周期性抢帧（0.2.223 还没这条守卫，是防它随下版一起上真机再添卡）。
- 改法点到点：WechatSpec 只首页格开已有默认关 stripSamplingOnTab，采样降 33ms（拼多多领券/得物同口径），保留层直画不变、不退旧路重放、不冻结，玻璃后内容仍跟滚动只是半帧率，其它格恢复 16ms。WechatBaseColor 节点/压透明目标弱引用缓存，全量扫描只在 60 帧窗首帧/每 15 帧/末帧（共 5 次，旧路 60 次），中间帧只对缓存层差值重压 alpha/elevation/背景，晚建/写回层最迟 15 帧内全量扫到，导航栏色写回靠写入钩子当帧拦截、全量帧重压对账，压哪些层压到什么一字不变。覆盖层搜索退避 30->60->120->240 帧封顶、认到重置，搜索剪枝跳过列表/滚动/WebView 子树和 Dock/挡板自己，类身份比对免逐节点取类名（宿主类加载器认不到退类名比对），认到/认不到日志记本次扫描节点数。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看微信首页滑动还卡不卡、玻璃后列表跟不跟滚动（33ms 半帧率能不能接受）、切回首页立刻滑前一秒还卡不卡、底色/影子照旧、下拉小程序层级照旧，日志「玻璃采样降帧 格=0 保留层33ms」「保留层采样 直画已提交节点=/退旧路=/首个退旧=」「覆盖层认到 扫描节点=/覆盖层还没认到 本次扫描节点=」坐实；若还卡且保留层日志退旧路层数>0，说明有子树认不到保留节点在退旧路重放，按首个退旧类名再收窄那一层，不猜。残留如实：全局钩子（setText/setImage/setVisibility/setAlpha/背景写入）在列表绑行时逐次走拦截+往上认栏，本批没动共用钩子口径，若采样降帧后还卡，下一轮按日志采样口径再判是不是这条。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）微信换存图标实心不要绿色+首页下拉小程序 Dock 下一层

- 山口真机（2027-01-02 00:53-00:54，0.2.223）：微信的图标换成存的那一套，实心图不要绿色（复述确认）；然后首页下拉小程序页面的时候 Dock 也要在下一层。只改微信分类 WechatIcons.java+WechatSpec.java + UnifiedDock.java 新增默认关钩子 dockUnderVisibleViewClass（只有微信填类名，其它家层级一字不变）+STATUS.md/CODEMAP.md，本地改不推送不发版，版本号不动，不画勾。叠在 Instagram 弹层真层级等本地批之上。
- 存图标：两态都喂 icons-svg/wechat/ 存档官方 iOS 矢量（24 网格，格序 微信/通讯录/发现/我，路径逐字嵌入 WechatIcons，改存图同步），旧 TabIconView 字段 d/e 直取整套删除不留开关。存档实心原色微信绿 #07C160，山口明说实心不要绿色，两态都按深浅烘内容色（深 0xFFEDEDED/浅 0xFF161616），选中靠实心形状+胶囊；文字两态色同源内容色，选中文字也不绿。显示框照原生图标层 28dp 不换大小，栅格 56dp；线框/发现实心子路径挖空用偶奇填充。格数对不上 4 格不喂存图走通用取图并警告。
- 下拉小程序真层级：官方包 8.0.81 布局 bvn 实证，桌面层 AppBrandDesktopDragView 在首页 MainUIView 内（match_parent、默认 GONE、排 ConversationListView 后），Dock 挂栏支末尾恒压它。新增默认关 dockUnderVisibleViewClass 只微信填该类名：预绘制守卫认到该层显示当帧把玻璃层+挡板 translationZ 沉 -1 到内容支下面，桌面层盖住 Dock、没盖住的部分照常在、触摸归桌面层；桌面层藏起恢复 Z=0。不隐藏又出现、不摘层重挂（Compose 不拆不闪），拆除摘守卫。覆盖层缓存弱引用，认不到每 30 帧有界重找（深度 24/预算 6000）。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看微信四格存图标线框/实心形状、实心和选中文字还有没有绿色、拖动胶囊边界两态对不对齐、深浅色；首页下拉小程序 Dock 还压不压桌面层、没盖住部分照常在、上滑关桌面 Dock 恢复、桌面层里点按不被挡板吃，日志「微信:存图标 格N 实心/线框」「覆盖层认到 类=…AppBrandDesktopDragView」「覆盖层真层级 覆盖层显示 Dock沉到下一层/藏起恢复」坐实；若下拉时 Dock 还在上层，看覆盖层认到行 vis/尺寸判该层是不是下拉时才显示、还是换了类名，不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）Instagram 评论/分享/更多/加号/长按菜单 Dock 不能在上一层

- 山口真机（2027-01-02 00:48-00:50，0.2.223）：Instagram 首页/Reels 的评论/分享/更多 Dock 不能在上一层，首页/我的左上角加号也是，Reels 长按视频出现的菜单也是，都用层级方式。只改 Instagram 分类 InstagramSpec.java + UnifiedDock.java 新增默认关钩子 dockInsertAfterBar（只有 Instagram 开，其它家挂载顺序一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在 YouTube 首页滑动阻尼等本地批之上。无新日志，原因代码审计+官方包布局实证，下一轮日志坐实。
- 原因：Dock 挂 decor 顶层，整条压同窗口后位弹层。官方包 460.0.0.45.74 主布局 layout_activity_main_internal_viewpager2（aapt2 xmltree 实测）结构：ConstraintLayout#layout_container_main_panel 内 IgFrameLayout#layout_container_main_wrapper（四边约束满主面板）装 layout_container_main、swipeable_tab_view_pager、tab_bar_shadow、TouchInterceptorLinearLayout#tab_bar，tab_bar 后面还排 clips_keyframe_indicator_stub 等浮层 stub；弹层容器 #activity_and_camera_shared_views_main_container（内含 feed_ads_multi_bottom_sheet_container_stub/bottom_sheet_container_stub/search_container_stub，评论/分享/更多/加号/长按这类 action sheet 弹层落 bottom_sheet_container）是主面板的后位兄弟支，#layout_container_right 也在后位。原生弹层本就盖底栏，Dock 在 decor 反压弹层；就算挂进主面板/wrapper 末尾，也反压 wrapper 内排在 tab_bar 后面的浮层。
- 改法只 Instagram 真层级：dockParent 按 id 名认祖先链 #layout_container_main_wrapper 支挂 Dock，新增默认关 dockInsertAfterBar 只 Instagram 开，挡板+玻璃层紧贴 tab_bar 后一位/二位插入、不置顶到支末尾，层级和原生栏同一口径——wrapper 内栏后浮层、后位弹层支（评论/分享/更多/加号菜单/Reels 长按菜单）打开都自然盖住 Dock、没盖住的部分照常在，不隐藏又出现、关弹层不慢一拍；认不到 wrapper 退 decor 并警告记祖先链，不猜别的支。玻璃层整屏挂 wrapper 后压顶栏，只 Instagram 开已有默认关 passTouchOutsideDock（Dock 矩形外按下穿透放行顶栏按钮，含左上角加号）+shieldByTranslation（挡板平移落 Dock 带免落顶部吃点按）。keepDockUnderOverlay 不开：二级页原生栏藏时显隐口径一字不变，只改层级不扩范围。采样 paintHost 按身份排除嵌套 Dock/挡板，不把 Dock 采进玻璃。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批 InstagramSpec/UnifiedDock 零错误，git diff --check 通过。没装机真机未验；发版后看首页/Reels 评论/分享/更多、首页/我的左上角加号菜单、Reels 长按菜单弹层还压不压 Dock、没盖住部分照常在、关弹层 Dock 照旧、顶栏加号照旧点得开、Reels 收圆/点圆照旧、左右滑切消息/相机 Dock 跟不跟主面板走，日志「Instagram:真层级(评论/分享/更多/加号/长按) wrapper支=」+「Dock紧贴原生栏后插入 栏位=」坐实挂对支插对位；若日志退 decor，按祖先链 id 名再收窄，不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）YouTube 首页滑动阻尼恢复原生+收圆乱

- 山口真机（2027-01-02 00:42-00:44，0.2.223）：YouTube 首页滑动列表有阻尼感，不要乱弄东西、恢复到原生，收成圆也乱七八糟。只改 YouTube 分类 YoutubeScrollCollapse.java + UnifiedDock.java 里只有 YouTube 开的 scrollDirectionCollapse 方向入口（全仓只有 YoutubeSpec 开，别家一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在 ChatGPT/GitHub/Muse 本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 阻尼/乱原因：旁观在宿主处理触摸前跑，下滑每一帧 MOVE 都 decor.post 排队查首页到顶；方向锚点每滑 28dp 重置再发一次，UnifiedDock 状态没变也照样 syncVisibility，展开路每回重藏原生栏+清底色层+拉内容+applyGeometry+排刷新+记日志，滑动主线程被这些重复活抢，画面就是阻尼、收圆状态反复同步显乱。MOVE 里还每帧取 Resources/ViewConfiguration。
- 改法只 YouTube 这条路，收圆规则不变（首页上滑收圆、点圆或滑回顶部展开、不计 30 秒；Shorts 上滑收圆、下滑/点圆展开、停留 30 秒自动收圆）：旁观密度/阈值只在按下算一次，MOVE 只做算术不排队不查列表不记日志；同手势同方向只发一次，下滑复查到顶隔两倍阈值距离才再发，反向滑过阈值立刻再判定；删下滑逐帧 post 查到顶和抬手后 150/400/800ms 三段延迟复查，抬手惯性复查限频约 48ms 一次。方向入口状态没变直接返回，不重复同步显隐/藏栏/清底色/拉内容/排刷新/记日志（首页已展开在顶部、下滑没到顶保持原状态、手动展开保持展开、同方向重复信号）；Shorts 下滑重复信号只重置 30 秒计时不做其余活；没实测到列表信号的警告改 warnOnce 不刷屏。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批两文件零错误，git diff --check 通过。没装机真机未验；发版后看 YouTube 首页滑动还阻不阻尼、上滑收圆/下滑没到顶保持/滑回顶部展开/点圆展开、Shorts 上滑收圆下滑展开停留 30 秒，日志方向行应明显变少（同手势同方向一行），若还阻尼看日志保留层采样行和方向行密度再判是不是采样抢帧，不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）ChatGPT 日志也没有、没变化

- 山口真机（2027-01-02 00:39，0.2.223）：ChatGPT 日志也没有，也没变化（原生栏原样）。只改 ChatGPT 分类 ChatgptSpec.java+ChatgptEntry.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在 GitHub 语义格=0/Muse 本地批之上。
- 根因两条：①官方包 1.2026.349 dex 实证 ValdiTextViewBase extends cei1（ViewGroup），不是 TextView 子类，文字在 getBackingTextView()（方法名 dex 保留）里；旧 labelIn 只认 TextView 文字/描述，底栏标签永远读不到，validate 恒假，锚点 ValdiView 从没认成底栏，Dock 从没挂上，所以没变化。②入口诊断三段全是 I 级 logPublic，受「只记这几家」按家名单过滤，名单没勾 ChatGPT 就整家零行；锚点认不到正常流程又不记警告，所以日志也没有。
- 改法只 ChatGPT：labelIn/cellLabel 文字读法加 getBackingTextView 反射 + 无障碍节点文字（封印后读）；validate 跳过分隔线薄层（高/宽 ≤4dp 不要求标签），带标签格 2-6 不重复照旧；只 ChatGPT 开已有默认关钩子 mountVerifyFrames=240+retryMountAfterFail（Valdi 格子异步落树，attach 当帧没标签失败有界重挂）。入口加 keyOnce 心跳行（绕按家名单）、UnifiedDock 装载失败记警告不吞诊断、诊断三段改 Glass.key 绕按家名单、decor 没建好不占诊断名额、诊断跳过记原因，扫描段 ValdiTextView 记 backing 文字。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、ChatGPT 两文件零错误，git diff --check 通过。没装机真机未验；发版后 LSPosed 勾 ChatGPT 强停重开，看 Dock 出不出来、原生栏藏没藏、点格切页、拖动高亮，日志「ChatGPT:入口心跳」+「底部诊断 第1/2轮」文字=Home/Dots/Explore 等坐实；若仍没 Dock，诊断 View 段底部层类名/子层/文字能判真层再收窄，不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）GitHub 语义格=0

- 山口真机日志（2027-01-02 00:36，0.2.223，workspace/user/files/hoverbar-log-0102-0037_0_pjhd.txt）：GitHub 锚点认到 ComposeView#navigation_bar 并压透明，但「Compose语义底栏格=0 栏=0x0」，挂载验真失败恢复原生栏；底部诊断时栏已 1280x260 @0,2447、子层 g12/z62，两个 ComposeView 语义根都=无，无障碍底部节点为空。只改 GitHub 分类 GithubSpec.java+GithubEntry.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在 Muse 还是没生效本地批之上。
- 根因三条，官方包 1.289.1 dex 实证：① getSemanticsOwner 在栏子层 AndroidComposeView（混淆名 g12，与日志子层同名）上，栏 ComposeView 本身没这方法，旧路对栏反射 owner 恒 null；② SemanticsOwner/SemanticsNode 方法名全被 R8 混淆（dex 无 getRootSemanticsNode/getBoundsInRoot 字符串，owner=h400、节点=e400、config=y300、Rect=w7u），按名字反射 root/config/children/bounds 全落空；③ config toString 是「Text : [Home]」冒号格式，旧正则认等号，读到也匹配不上。另冷启动挂载时栏 0x0、90 帧验真过期拆除后 GitHub 没开重试，栏布局落定也没人重挂。
- 改法只 GitHub：owner 在栏子树找带 getSemanticsOwner 的层（该名 dex 实证保留）；root/children/config/几何全按形状认不认混淆名（节点类=int+boolean+自引用字段、(boolean,boolean)->List 子节点、无参->Iterable config、四 float Rect 取落在栏尺寸内最大一份）；config 逐条目读 key 名 Text/ContentDescription/Selected 与值，条目形状对不上退「Text : [Home]」文本口径；同标签重复留宽的整格，几何晚到按格序等分先成立格数/文字/选中。只 GitHub 开已有默认关钩子 mountVerifyFrames=240+retryMountAfterFail（失败 800ms 有界重挂 10 次），其它家不变。入口诊断第三段改记 navigation_bar 的 owner/root/格数，卡在哪一步日志明说。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、GitHub 两文件零错误，git diff --check 通过。没装机真机未验；发版后 LSPosed 勾 GitHub 强停重开，看 Dock 出不出来、原生栏藏没藏、四格文字/选中/角标、点格切页、拖动高亮，日志「Compose语义底栏格=4 [Home 选中]…」+底部诊断「语义owner=… root=… 格=4」坐实；若仍 0，日志失败=行说清卡在 owner/root/格哪一步，按那一步收窄，不猜。

## 未发版（叠在 0.2.223 之上，版本号仍 0.2.223/423，真机未验）Muse 还是没生效什么都没有

- 山口真机（2027-01-02 00:35，0.2.223）：Muse 现在还是没生效，什么都没有。只改 Muse 分类 MuseBarHook.java+MuseEntry.java+MuseDockController.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。arg30 drawBehindNavigationBars 一字未动。无新日志，原因代码审计+宿主版本核对，下一轮日志坐实。
- 证据：0.2.223 包内 scope.list 含 com.facebook.aura、dex 内 Muse 类都在，不是打包漏家。宿主 Muse 最新已是 21.0.0.30.138（2026-12-31 发布），锚点是按 21.0.0.28.138 拆的，混淆类/签名可能已变。
- 查到的锁死三处：①上一版探到锚点类就先 installed=true 再装钩子，类在但方法签名变了钩子挂 0 个也锁死，入口重试调 install 直接早退，整个进程再也挂不上；②入口 done=true 整入口锁死，分发再进来早退；③旧 Holder 玻璃层脱离窗口后 resume 只推图标不重挂、显隐/几何不重应用，画面什么都没有；渲染器失败 giveUp 后压原生永久放弃也不重试。
- 改法只 Muse：钩子逐个记账（整条栏/单格/背景/侧栏偏移各自 flag），只补没挂上的，整条栏+单格都齐才算 installed；整条栏签名放宽 8-12 参带 AuraTabRootNavKey、key 下标按签名认，单格认 13 参+末参 boolean+第5参枚举形状不认死 X.1DA；锚点类探不到或关键钩子没齐时后台线程在宿主 dex 按签名形状重认整条栏类（同类既有带 key 方法又有 13 参单格方法），找到改写锚点类/tab 枚举类，入口每 3 秒有界重试 30 次（不等切后台），成功当场铺 Dock，每次重试结果明记日志；首个 resume 关键行加宿主版本。旧 Holder 脱窗销账全新挂载，回前台重应用显隐/几何；全新挂载先恢复压原生，失败再 giveUp。点格走重认后的锚点类/枚举类。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、Muse 三文件零错误，git diff --check 通过。没装机真机未验；发版后看 Muse Dock 出不出来、原生栏还剩不剩、点格切页照旧，日志「宿主版本=/底栏钩子 挂上 N/4 整条栏=/单格=/锚点重认成功 旧类= 新类=/重试结果/Dock 已挂上」坐实卡在哪一步；若重认也没找到，日志会明说，按宿主新版结构重新对锚点，不猜。

## 0.2.223（2027-01-01 山口批准发，真机未验）保留层采样/Muse/QQ/微信/拼多多/京东/淘宝/贴吧/陌陌/ChatGPT/GitHub/设置/Instagram/YouTube

- 山口批准（2027-01-01 19:22 发）：版本 0.2.223 / versionCode 423，叠在 0.2.222 之上直推 main。不自测、不碰手机，山口自己检查，不画勾。
- CI 首推未出 Release 后本地审计 Kotlin 三改动文件：GlassDockMiuix 日志宿主数组改显式展开构造 listOf/setOf(*Hosts.all())，去掉 Java 数组 toList/toSet 扩展推断；IsoOverlay/SettingsModel 审计无语法与引用问题。同版本 0.2.223/423 重推盯 Release。
- CI 再报 PddBaseColor:333 lambda 捕获变量须 final/effectively final：st 上面有 st==null 赋值不是 effectively final，改 final State fst/final int fgen 副本捕获。同版本 0.2.223/423 再重推盯 Release。
- 本批含下方未发版各节：全家保留层采样、Muse 没生效、QQ/微信影子、QQ 右滑上移与拖动触发右滑、拼多多领券首进底色、京东回顶图标与滑动卡、淘宝回顶图标与底色、贴吧消息底色与我的底部、陌陌右下悬浮先跳底部、ChatGPT/GitHub 诊断与官方包拆底栏、设置日志全不选、Instagram Reels/YouTube Shorts 收圆与 YouTube 首页非视频收圆。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）Instagram Reels/YouTube Shorts 收圆全套+YouTube 首页非视频收圆

- 山口（2027-01-01 19:10-19:16）：把 ins 和 YouTube 收成圆那一套都补上；只 Reels/Shorts 需要，YouTube 首页也要；首页除非手动展开只有回到顶部才展开，首页不需要 30 秒。本地改不推送不发版，版本号不动，不画勾。叠在 ChatGPT/GitHub 等本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 审计旧路：Reels/Shorts 进入展开、上滑收圆、下滑展开、30 秒自动收圆已有；缺口是两家触摸旁观都没认圆上点按，渲染层点圆回调会被子格 clickable 先消费（拼多多 0.2.220 同款实证），点圆手动展开不可靠；YouTube 共用点圆入口只受理滑动方向收圆格、不受理首页/Shorts；Shorts 播放根层信号没认到时选中 Shorts 格也不计 30 秒；YouTube 首页下滑没到顶部旧路强制收圆，刚进入展开时下滑也会被收掉，和「只有上滑收」对不上。
- 改法点到点：InstagramReels 旁观认五格左下圆区（左留白 24dp+圆径 50dp+8dp 容差）点按走 UnifiedDock.onCollapsedTapExternal，只真收圆受理、展开态点第一格不抢；YoutubeScrollCollapse 同认四格左下圆区（左留白 40dp），点圆受理后这一手势不再走方向/到顶判定。共用入口扩到 scrollDirectionCollapse，只首页/Shorts 界面且 Dock 真收圆才手动展开，Shorts 重新计 30 秒、首页日志明记不计 30 秒，其它家不调用不变。新增默认关 Spec.scrollSurfaceTab（默认 -1），只 YoutubeSpec 填 Shorts 格1：播放根层信号没认到时选中 Shorts 格且原生栏显示也计 30 秒，到时复核同口径；首页格0不填，首页展开不计时。首页下滑没到顶部改保持原状态：已收圆保持圆、刚进入/手动展开保持展开，只有上滑收圆，收圆后只有点圆或滑回顶部（即时+惯性逐帧判定照旧）才展开。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批四文件零错误，git diff --check 通过。没装机真机未验；发版后看 Reels/Shorts 进入展开、上滑收圆、下滑展开、点圆展开、展开停留 30 秒自动收圆，YouTube 首页上滑收圆、下滑没到顶部不展开也不误收、点圆手动展开、滑回顶部展开、展开停留超过 30 秒不自动收圆；日志「点圆手动展开/视频区自动收圆计时开始 来源=Shorts格/首页下滑没到顶部保持展开/保持圆」坐实。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）ChatGPT/GitHub 官方包下到拆底栏

- 山口（2027-01-01 19:09）：再找一下渠道。渠道实测：APKFab 403、APKCamp 连不上、APKPure/APKCombo 连不上/403、应用宝无此包（返回通用页）、Aptoide 无此包、Uptodown 页面能开但下载要验证码；AndroidPot 能下且给单文件直链，下到两家 base APK 并 aapt+apksigner 核对：ChatGPT 1.2026.349/2634921（109,973,738 字节，sha256 6feffcdd…，证书 MD5 80c31e5c 与 Uptodown 标注官方签名一致）、GitHub 1.289.1/961（40,741,992 字节，sha256 a36bfe66…，官方签名）。存 host-apks/com.openai.chatgpt_1.2026.349.apk 与 com.github.android_1.289.1.apk，MANIFEST 已补。本地改不推送不发版，版本号不动，不画勾。
- GitHub 拆包实证：activity_main.xml 底栏是 ComposeView#navigation_bar（LinearLayout 末位），格子只在 Compose 语义节点、没有格子 View，dex 无 BottomNavigationView；格 Home/Notifications/Explore/Profile。改法：锚点 ComposeView#navigation_bar，共用层加默认关虚拟格钩子（只 GitHub 开，其它家不变），GithubSpec 按语义节点喂格数/文字/选中/角标/当前图标（栏本体裁格上半部、栏底色压透明），点击合成触摸落语义格中心，两态图进统一缓存学。认不到语义格记警告不挂假 Dock。
- ChatGPT 拆包实证：Valdi 原生 View 界面，dex 有 MainTabBar/SidebarContentWithTabBar 与 com.snap.valdi.views.ValdiView/ValdiTextView，无 Material 底栏，格文字 Home/Dots/Explore 等。改法：锚点 ValdiView，validate 按子格 2-6+每格子树底栏标签不重复+高度 40-140dp 严认，cellLabel 读格内标签，selectedIndex 认格内 selected/activated 恰一格；认不到保持原生，入口诊断日志照旧记真层。
- 验证：见本批桩编译记录。没装机真机未验；发版后 LSPosed 勾 ChatGPT/GitHub 强停重开，看 Dock 出不出来、原生栏藏没藏、点格切不切页、拖动高亮、角标，日志 GitHub「Compose语义底栏格=/点格合成触摸」与 ChatGPT 认栏/底部诊断行坐实。残留：GitHub 两态图靠选中/未选中捕获学，第一次拖到没去过的格暂用线框；ChatGPT Valdi 格子结构未真机实证，validate 可能认不到或误认整页容器，靠日志收窄。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）设置「只记这几家」加全不选

- 山口（2027-01-01 19:08）：设置的只记这几家日志弄个全不选。只改设置/日志口径 GlassDockMiuix.kt+DockPrefs.java+Glass.java+iso/SettingsModel.kt，Instagram/Muse 两处按家名单诊断文案同步，本地改不推送不发版，版本号不动，不画勾。叠在贴吧/陌陌等本地批之上。
- 旧问题：弹窗已有「全选/清空」，但清空存空名单、空名单口径是按总开关记全部，画面全不勾、实际全记，和「全不选」正好相反。改法：「清空」改名「全不选」，点它存空名单且 Glass.setVerboseApps 空名单真过滤掉每一家的 I 级流水（警告/错误/关键行照旧不受影响）；从没设置过（配置无此项）默认全选并在界面全勾显示，副标题分清全选/已选 N 家/全不选；逐个取消到最后一家也停在全不选，不会突然变记全部；全不选后勾任意一家就只记那家。旧版「清空」存下的空名单升级后按全不选显示，要记全部点「全选」。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批 Java 文件零错误，git diff --check 通过；Kotlin 未做编译（本机无 kotlinc 桩路，改动为既有弹窗内文案/when 分支）。没装机真机未验；发版后看设置日志页「只记这几家」副标题、弹窗全选/全不选两钮、点全不选后各家详细日志还记不记（警告照旧）、再勾一家只记那家。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）ChatGPT/GitHub 日志认底栏：诊断整段失败修复

- 山口日志（2027-01-01 19:06，0.2.222，workspace/user/files/hoverbar-log-0101-1906_1_uylq.txt）：只有两行，GitHub 19:06:41 与 ChatGPT 19:06:50 均「底部诊断扫描失败 java.lang.IllegalStateException: Cannot perform this action on a not sealed instance」，无统一 Dock 挂上行、无底栏层信息。只改两家分类 ChatgptEntry.java+GithubEntry.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在贴吧/陌陌等本地批之上。
- 原因：旧诊断 decor.createAccessibilityNodeInfo() 返回未封印节点，scanNodes 读 bounds/子节点抛未封印异常；View 扫描结果只拼在同一 StringBuilder 里、异常后整段不记，所以底栏真层一点没记到，锚点 BottomNavigationView 在不在树中也无从判断。不能据此断言两家是 Compose 底栏，只能说锚点没挂上、真层未实证。
- 改法两家各自分类同口径：诊断分三段各自记日志一段失败不吞其它段，resume 后 1.2 秒与 5 秒各扫一轮（防首轮还在加载页）；View 段记底部整宽层/ComposeView/带描述或文字的底部层+锚点类在树中计数；无障碍段改逐 View 建节点、反射 setSealed 封印后读文字/描述/选中/可点，不走 decor 节点子节点；新增 Compose 语义段，反射 AndroidComposeView 语义树记底部节点 id/几何/config（文字/选中/角色在 config 里），有界预算只记日志不动画面。锚点判据一字未改，不猜真层。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、两家 Entry 零错误，git diff --check 通过。没装机真机未验；发版后强停重开 ChatGPT/GitHub 各停留 6 秒，把日志发回，看三段「底部诊断 第1/2轮」View/无障碍/Compose语义行与锚点类计数，坐实真层再收窄锚点/格子读法。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）贴吧消息底色回来+我的底部被挡、陌陌右下悬浮先跳底部再抬高

- 山口真机（2027-01-01 19:01-19:04，0.2.222）：贴吧消息的底色怎么又回来了、我的底部内容被 Dock 挡住了；陌陌直播截图（workspace/user/files/15562_0_wn0f.jpg）右下粉条贴在 Dock 后面、几个界面的右下方这个东西会先跳底部再抬高。只改贴吧分类 TiebaBaseColor.java+陌陌分类 MomoBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在淘宝/京东/拼多多/QQ 等本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 贴吧消息底色原因：底色复查窗消息 240 帧/我的 60 帧过期后，常驻守卫只守导航栏色和消息管理按钮，不再压祖先/兄弟色带、不再铺底；宿主晚建色带、写回背景/边距/内边距没人补，底色就回来停着。铺底记账已补量还是累计口径，宿主重置边距后重铺累计撞封顶会被拒绝。改法只贴吧消息/我的两格：守卫每 30 帧绘制前重跑本家 apply（压色带+铺底+导航栏，写只写差值、栏藏着二级页不碰），宿主写回/晚建层请重绘时 preDraw 当帧纠正；铺底已补量按当前下边距与原值差重算，重置后归零再铺不撞封顶。
- 贴吧我的底部被挡原因：铺底下内边距只补到末项停原生栏上沿，Dock 高 64+离底 8 比原生栏高一截，末项最后一截停在 Dock 后面。改法只我的格：铺底下内边距补到导航区+76dp（末项停 Dock 上沿上方 4dp），层底已到屏底和负边距伸屏底两条路同口径，clip 关照旧内容从 Dock 后滚过，原下内边距/下边距记账拆除还原，常驻守卫每 30 帧补认防宿主重置。
- 陌陌悬浮先跳底部再抬高原因：守卫悬浮补扫每 180 帧才 due、还走 postOnAnimation 的 apply，悬浮原生低位先上屏几帧到几秒才被抬；切格藏起的已记账悬浮层又被还原销账，切回来原生低位重演。改法只陌陌：守卫 preDraw 当帧扫抬（切格后 240 帧内每 3 帧、之后每 30 帧、页签名变当帧扫，栏藏着不扫），绘制前纠正低位不上屏；已记账层还挂着只是藏起不还原不销账，留抬量切回来首帧就在 Dock 上方，位置不对由当帧按原值重算降回/补抬，脱离窗口才还原销账。抬高下边距口径、内容轮换不碰 translationY 照旧。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、贴吧/陌陌两文件零错误，git diff --check 通过。没装机真机未验；发版后看贴吧消息停留久一点/滚动回来底色还回不回来、我的滑到底末项露不露得全，陌陌直播/首页/小宇宙/更多右下悬浮切格和第一次出现还先不先跳底部，日志贴吧底色复查铺底行+陌陌「右下悬浮抬高/降回原位」行坐实认到哪层、抬了多少。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）淘宝首页回顶部图标没变回来+底色没去除

- 山口真机（2027-01-01 18:59，0.2.222）：淘宝首页也是（回顶部图标没变回来），列表不卡，底色还是没去除。只改淘宝分类 TaobaoBaseColor.java+TaobaoIcons.java+TaobaoEntry.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在京东首页回顶部/滑动卡等本地批之上。无新日志，原因代码审计+官方包 10.70.30 NavigationTabIndicatorView 反编译+LiquidTab 淘宝口径对照，下一轮日志坐实。
- 图标没变回来原因：旧守卫签名不认 alpha，变回若只把前景/子层 alpha 淡没、或只恢复 mIconView 可见走 updateIconView（旧钩子没钩），签名不变没人通知逐帧跟随；取图只看前景 VISIBLE 不认官方 isForegroundEffective，前景 alpha 淡没/子层全藏还取变后图；前景与图标层同可见时只取前景不叠图标层。改法只淘宝：签名加前景/子层/mIconView alpha 分桶（跨桶才触发不逐帧重启，列表不卡）+内容身份+选中态，守卫签名比对只在帧回调跑（preDraw 不重复反射，字段反射加缓存）；钩子加 updateIconView 并签名去重、装载失败不锁死可重试；foregroundFrame/clickTarget 按官方生效口径（可见+alpha 没淡没+子层真显示/ImageView 有 drawable）判，前景不生效退 mIconView 落定图；两层同可见时前景叠图标层当前帧/落定图副本，交叉淡化变回过程照原生。日志「淘宝:首页前景状态变化 签名=…a桶」+「首页换图入口=updateIconView」坐实哪条路变回。
- 底色没去除原因：旧路只给滚动层负下边距+clip 延底，滚动层底到 2772 但 tbTabFragment 内容容器和页面背景仍停 2616，Dock 后露出条是透明窗/页面底色，clip 画不出不存在的背景。改法只淘宝照 LiquidTab 淘宝口径：tbTabFragment 及祖先链 height=MATCH_PARENT、bottomMargin=0 延到屏底（链到父层>=95% decor 高或栏父容器停），原高度/下边距记账拆除/进视频格还原；滚动层下边距回原值不再叠负延伸（热重载承接旧负边距先归一），下内边距补露出量保末项原生位；守卫每 30 帧只读比对延伸链差值才写防宿主写回，不扫滚动层。消息格滚动层认不到也先延容器铺背景。代价如实：内容容器内底锚悬浮控件（悬浮钮/结算栏）会随容器下移露出量，真机看位置有没有沉进 Dock 带。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、淘宝文件零错误，git diff --check 通过。没装机真机未验；发版后看淘宝首页上滑变图标后滑回顶部/点变后图标回顶部变不变回且过渡照旧、五格底条还在不在、末项露得全不全、悬浮钮/结算栏位置照旧、列表还卡不卡，日志「铺底=内容容器延屏底改N层 内容底2616->屏底2772」+底色复查露出底条=0px/还在画的层=无坐实；若底条还在，看铺底明细改层数和露出底条量再收窄真层。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）京东首页回顶部图标没变回来+滑动列表卡

- 山口真机（2027-01-01 18:58，0.2.222）：京东首页回顶部的时候图标没变回来，滑动列表有点卡。只改京东分类 JdEntry.java+JdIcons.java+JdIsland.java+JdSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。京东不去底色不动。叠在拼多多领券第一次底色等本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 没变回来原因：①回顶 changeTabGuideState(1,null) 旧钩子只认返回值 true，宿主已在顶部/状态已清 return false 时通知被吞；②引导状态只靠 getGuideIconEntry 非空判，宿主摘箭头层后字段可能不清，guideActive 恒真，captureGuideFrame 认不到箭头层又退上次箭头帧；③箭头/动图帧 remember 进实心缓存，取图节流退路把箭头当落定实心退回来。改法只京东：mode=1 不看返回值照样通知（navigationId 读不到也认）；引导显隐以钩子 mode 为准记状态，同状态重复通知去重；箭头层被摘/选中态下 GONE 且原图标层恢复时清状态走 clickDrawable 首页图，绝不退上次箭头帧；箭头/动图帧不再进实心缓存，回顶清已污染缓存。joy 路同口径以 mode 记状态，joy 字段不清也不恒真。
- 滑动卡原因：滑动中宿主反复调 changeTabGuideState，旧路每次都记日志+post 逐帧跟随 240 帧+跟帧续命 3 秒（取图每轮调 ensureHomeTicker 重置 deadline/sawPlaying，跟帧停不下来、每 33ms 借标签 setText 全量刷新）；逐帧跟随 120Hz 每帧画 Lottie+扫墨迹+建位图；悬浮岛藏匿在一轮刷新五格实心直取里每格全量跑（逐层 getLocationOnScreen 描述+无缓存反射+同值写显隐请重绘）。改法只京东：同状态重复通知直接返回不重启跟帧不刷日志；跟帧只有真换图才续命，播放中靠逐帧跟随取帧、等 composition 才 100ms 低频触发，晚到开始播补启动一次跟随；箭头/动图取帧限约 30fps+progress 没变退上次帧同一对象；悬浮岛藏匿只格0顺带藏一次、300ms 限频、显隐差值才写、字段反射缓存。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、京东四文件零错误，git diff --check 通过。没装机真机未验；发版后看京东首页上滑变箭头、点箭头/下滑回顶部变不变回首页图、切走再切回照原生、滑动列表还卡不卡，日志「首页引导箭头 mode=0/1」「箭头层已摘/GONE原图标层恢复引导状态清掉」「首页动图跟帧开始/停止」坐实；若回顶仍不变回，看 mode=1 行有没有、引导状态在/无。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）拼多多领券第一次进去底色没去除切回才去除

- 山口真机（2027-01-01 18:53，0.2.222）：拼多多领券那个界面第一次进去底色没有去除，切换别的 tab 再进去底色才去除。只改拼多多分类 PddBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在 QQ 拖 Dock 触发右滑等本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 原因：领券页是异步建的 Meco WebView 页（PddSampling 探采样源都要 250ms 一探、最多约 5 秒），底色复查却只跑 60 帧约 1 秒。首进时宿主在复查窗之后才把主内容高度/内边距/分隔线/导航栏色写回，窗外没人补清，底色停着；切走再切回页面已建好，新一轮复查当场压住，所以第二次才去除。
- 改法只领券格（格2）：复查照旧 60 帧防闪，另加 1.2/3/5.5/9 秒四次有界晚到补清探针，还停在领券格、还是同一轮触发才跑，清已写登记后重跑 apply 把晚写回的层真压回去（不是只记打架），导航栏色同探重压；切走/拆除/新一轮触发探针自动作废，不常驻、不逐帧抢。其它格一字不变。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、PddBaseColor 零错误，git diff --check 通过。没装机真机未验；发版后冷启动拼多多第一次进领券看底色还停不停、停留不动会不会自己去除、切走切回照旧、领券闪不闪，日志「拼多多:领券晚到补清 第N探 清唯一层=/导航栏=/露出底条=」坐实哪一探压住、底条还露多少。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）QQ 拖 Dock 触发右滑新界面手势

- 山口真机（2027-01-01 18:22，0.2.222）：拖动 Dock 的时候会触发右滑新界面的手势。只改 QQ 分类 QqSpec.java，共用层加默认关钩子 disallowParentInterceptOnDockTouch（只 QQ 开，其它家触摸一字不变）+DockLayer/IsoDock/IsoOverlay/FallbackDock 接线+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在 QQ 右滑 Dock 上移/影子/Muse 没生效/全家保留层采样本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 原因：真层级把 Dock 挂进 QQ 主支 DragFrameLayout，横拖胶囊的 MOVE 被祖先 onInterceptTouchEvent 拦截抢去开侧边新界面，Dock 收 CANCEL、拖动断掉。共用层此前从没调 requestDisallowInterceptTouchEvent，Compose 拖动也不替它禁。
- 改法只 QQ：Dock 矩形内（含 24dp 边）按下时玻璃层 parent.requestDisallowInterceptTouchEvent(true)、松手/取消放行；挡板带内按下同口径；兜底渲染器同口径。矩形外按下不禁止，内容区右滑开侧边照旧；层级不变，侧边层照旧盖 Dock、未盖部分照常在。日志「QQ:Dock按下禁止祖先拦截开」+每次 Dock 按下「Dock按下禁止祖先拦截 父层=」坐实父层是谁、禁没禁上。
- 验证：Java 全量桩编译（jdk21+android.jar）本批 Java 文件无新增错误（仅 UnifiedDock 既有 unchecked 提示），git diff --check 通过；IsoOverlay.kt 未做 Kotlin 编译（本机无 kotlinc 桩路），改动为既有 dispatchTouchEvent 内条件分支。没装机真机未验；发版后看 QQ 按住胶囊左右拖还触不触发右滑新界面、拖动跟不跟手松手切不切格、内容区右滑开侧边照旧、点头像侧边照旧。残留如实：若 QQ 侧边手势不是祖先拦截而是 Activity 层 dispatch 旁观，禁止拦截救不回来，那时按日志父层再收窄到钩手势入口，不猜。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）QQ 右滑侧边 Dock 上移影响拖动

- 山口真机（2027-01-01 18:17，0.2.222）：QQ 右滑出新界面的时候，Dock 会上移，还会影响 Dock 的拖动。只改 QQ 分类 QqSpec.java+QqBaseColor.java、共用层 UnifiedDock.java 加默认关钩子 pinDockToDecorGeometry（只 QQ 开，其它家几何一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在 QQ/微信影子/Muse 没生效/全家保留层采样本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 原因：真层级把 Dock 挂进主支 DragFrameLayout，宿主右滑开侧边时对主支做缩放/平移让位，Dock 在支内跟着缩小上移；触摸坐标也被祖先变换缩放，胶囊跟手距离和画面对不上，拖动受影响。几何旧路还按父支尺寸算，支缩小时 Dock 带先在支内上移。
- 改法只 QQ：几何按 decor 尺寸算，玻璃层/挡板用祖先累计变换（父层到 decor 每层 layout 位置+平移+绕 pivot 缩放/旋转合成）的逆变换抵消，画面位置大小和拖动坐标钉回窗口原位；层级不变，侧边层照旧盖 Dock、未盖部分照常在。QqBaseColor 常驻守卫每帧喂 pinDockGeometryExternal，变换变了才重算，静止只读比对。反变换后玻璃层伸出主支边界，钉住生效时打开祖先 clipChildren/clipToPadding/clipBounds/clipToOutline 防 Dock 下半截被裁，原值记账拆除还原。祖先恒等（侧边关）恢复无变换。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看 QQ 右滑/点头像侧边打开全过程 Dock 还上不上移、未盖部分拖胶囊跟不跟手、关侧边 Dock 位置大小照旧、进聊天层级照旧，日志「QQ:Dock几何钉住生效/解除 祖先缩放=/祖先平移=/玻璃反缩放=/Dock带=」坐实祖先变换量；若日志祖先缩放=1.0 平移=0 画面还上移，说明上移不是祖先变换、是父支 layout 尺寸/位置变化，按日志父层和 Dock 带再收窄。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）QQ/微信 Dock 图标文字影子

- 山口真机（2027-01-01 18:16，0.2.222）：QQ/微信 Dock 有图标文字的影子。只改 QQ 分类 QqBaseColor.java+QqSpec.java、微信分类 WechatBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动（只给 QQ 开已有默认关钩子），不画勾。叠在 Muse 没生效/全家保留层采样本地批之上。无新日志，原因代码审计（小红书 0.2.218 同款影子实证）。
- 原因：原生栏只压 alpha=0，栏和格子的 elevation 投影不随 alpha 一起没，内容铺到 Dock 后面后影子透过玻璃看得见；宿主把子层 alpha 写回时图标文字本身也会透。QQ 之前还没开原生栏 alpha 写回拦截（keepNativeBarAlphaZero），切格/Lottie 写回没人拦；微信开了栏拦截，但子层（TabIconView focusAlpha 交叉淡化）和 elevation 没压。
- 改法点到点两家各自分类：QqBaseColor/WechatBaseColor 各加 hideNativeIcons，栏+全部子层 alpha/elevation/translationZ 压 0、原值记账拆除还原，apply 每轮重压（QQ 常驻守卫每 30 帧、微信切格 60 帧复查窗）；角标层 alpha 不压（QQ QUIBadge 靠层 alpha 判真有角标、微信通用角标靠显隐/alpha 判，格子 alpha=0 已把角标藏在画面外）；QqSpec 开 keepNativeBarAlphaZero 只 QQ，宿主抬原生栏 alpha 当场吞。取图抓帧临时抬 alpha 再还原到 0 不受影响，点击转发/显隐不碰。日志记「原生栏图标文字藏净 层数= alpha/elevation全压0」+底色复查行带藏净层数。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、QQ/微信文件零错误，git diff --check 通过。没装机真机未验；发版后看 QQ/微信 Dock 里图标文字影子还在不在、切格/拖动/角标照旧，日志藏净层数坐实。残留如实：微信无常驻守卫，60 帧窗外子层 alpha 写回靠原生栏 alpha=0 拦截兜底（画面外），elevation 压过不自己回来。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）Muse 没生效

- 山口真机（2027-01-01 18:11，0.2.222）：Muse 没生效了。只改 Muse 分类 MuseBarHook.java+MuseEntry.java+MuseDockController.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。arg30 drawBehindNavigationBars 一字未动。无新日志，原因代码审计，下一轮日志坐实。
- 证据排除：0.2.222 包内 scope.list 含 com.facebook.aura、dex 内 MuseBarHook/MuseDockController/MuseEntry 类都在，0.2.222 本批没动 Muse 文件，不是打包漏家。
- 查到的真问题两处：①钩子装载锁死——MuseBarHook.install 一进来 installed=true，装载期类加载器探不到宿主混淆锚点类 X.1Fu（分包 dex 没就绪/热重载换代类加载器不对）时四钩子全挂不上 hooked=0，resume 只警告不重试，整个进程 Dock 再也挂不上、原生栏原样。改法：先探活锚点类，探不到不装任何钩子不锁死并警告记类名/次数/类加载器，MuseEntry resume 时换 Activity 类加载器有界重试（最多 30 次、间隔至少 3 秒），成功当场铺 Dock；探到了才整套装锁死不重复挂，导航栏色钩子加 navHooked 防重试重复挂。②热重载没登记拆除——Muse 没调 Reload.register，模块更新换代时旧代玻璃层和吃触摸挡板留在 decor，隔离渲染器已被平台 reset，旧层死画面/挡点击。改法：MuseDockController 静态登记拆除（摘层/挡板、dispose、清 ALL/CURRENT），玻璃层/挡板打标记 hoverbar-muse-dock，attach 前摘带标记的旧代残留层，宿主自己的层不碰。
- 残留如实：若 Muse 本身更新、混淆类 X.1Fu 改名，探活会一直失败、重试救不回来，日志「底栏锚点类探不到 类=X.1Fu」+「Dock没铺 已试N次」能坐实，那时要新版 Muse 包重新对锚点，不猜新类名。旧代（0.2.222）层没标记，这次更新换代旧层靠新代 attach 叠在上面 bringToFront，下次起标记拆除生效；若更新后仍没生效，强停 Muse 重开再看并把日志发回。
- 验证：javac 语法检查 Muse 三文件只有缺 android/androidx 符号类错误、无语法错误，git diff --check 通过（本机无 android.jar，未做全量桩编译）。没装机真机未验；发版后看 Muse Dock 出不出来、原生栏还剩不剩、点格切页照旧，日志「底栏钩子 resume重试结果/锚点类探不到/Dock 已挂上」坐实卡在哪一步。

## 未发版（叠在 0.2.222 之上，版本号仍 0.2.222/422，真机未验）全家改保留层采样

- 山口（2027-01-01 18:09）：拼多多保留层那种更流畅，全部改这个方式，哪里不对再改回来。只改共用采样 `UnifiedDock.java`（`paintHost/paintRetained/retainedNodeOf`）+得物/拼多多采样注释+STATUS.md，本地改不推送不发版，版本号不动，不画勾。各家分类逻辑、Dock 行为、玻璃参数一字不动；拼多多领券/视频本家保留层接管照旧优先。
- 改法：玻璃采样不再每 16ms 整树 `v.draw` 重放宿主绘制，改直画 decor 各子层系统已提交的 `View.mRenderNode`（LiquidTab retainedScene 同口径，子节点自带位置/矩阵/alpha，只补祖先 transform 与滚动）；Dock/挡板在子树里（真层级家）逐层手动下钻跳过，不采 Dock 自己。认不到保留节点的子树（节点没提交 displayList、软件层、SurfaceView 独立 surface、非硬件层 WebView）当场退旧路 `v.draw` 该子树，不空采；画布非硬件或反射字段拿不到整帧退旧路。旧条带递归采样整套删除，得物全格/拼多多领券视频的 `stripSamplingOnTab` 只剩 33ms 降帧口径，其余家 16ms 照旧。
- 日志：每家首次出现全保留/混合/全退旧三种口径各记一行「保留层采样 直画已提交节点=N层 退旧路=M层 首个退旧=类名」，混合/全退旧记警告，下一轮能判哪家哪处认不到、要不要改回。
- 残留如实：SurfaceView 视频内容在独立 surface，保留节点和旧路都采不到（同旧口径）；容器节点里嵌 SurfaceView 时玻璃后是占位底、不是视频帧。Compose/Flutter TextureView/WebView 硬件层应走保留节点，真机逐家看。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、UnifiedDock 零错误，git diff --check 通过。没装机真机未验；发版后逐家看玻璃后内容跟不跟滚动/视频、闪不闪、卡不卡，日志保留层采样行坐实直画/退旧层数；哪家不对按日志把那家改回旧路。

## 0.2.222（2027-01-01 山口知情明确继续发，真机未验）QQ/微信/得物/淘宝/拼多多/阿里云盘/联通/QQ/京东/陌陌/贴吧/支付宝/ChatGPT/GitHub

- 山口批准（2027-01-01 17:48 发、17:51 知情明确继续）：版本 0.2.222 / versionCode 422，叠在 0.2.221 之上直推 main。不自测、不碰手机，山口自己检查，不画勾（阿里云盘整家勾为 0.2.221 已确认）。
- 本批：QQ/微信侧边聊天真层级；得物黑底图标；淘宝底色首页图标变回；拼多多视频返回导航底色；阿里云盘画勾清理；联通底部内容/Dock下沉；QQ图标小缓存/频道联系人动态底色/角标；京东首页回顶部箭头；陌陌悬浮；贴吧拖动高亮动画；支付宝底色视频收圆拖动高亮消息动画；新增 ChatGPT/GitHub。细节见下方各节。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）新增 ChatGPT+GitHub 两家宿主

- 山口（2027-01-01 17:29）：新增 ChatGPT 和 GitHub。本地改不推送不发版，版本号不动，不画勾。新增 apps/chatgpt/ChatgptSpec+ChatgptEntry、apps/github/GithubSpec+GithubEntry（Spec/Entry 在 build.sh 白名单口径内自动保留），HostRegistry 22→24 家，HoverBarModule 分发、scope.list、AndroidManifest queries、README、CODEMAP 同步登记；共用层一字不动。两家曾在 2026-12-16 虚拟底栏七家删除名单里，本次山口明说新增，照新增办，旧虚拟代码不复活。
- 官方包实测下不到：ChatGPT com.openai.chatgpt 最新 1.2026.356、GitHub com.github.android 最新 1.289.1 均 Google Play 独占，APKPure/APKCombo 403、Uptodown 验证码、APKMirror 连不上、其余镜像 404/连不上（2027-01-01 实测），没拿旧版/改包冒充，host-apks 未新增。底栏口径靠公开资料：ChatGPT 新版底栏 Home/Dots/Explore 等格灰度中（格数可钉选、旧版无底栏），GitHub 底栏 Home/Notifications/Explore/Pull Requests/Profile 五格；两家大概率 Compose 底栏（ChatGPT Compose 有公开 ANR 栈实证），真层类名未实证。
- 改法：两家锚点先认 Material BottomNavigationView（类名精确+validate 格数 2-6/高度 40-140dp 校验），pressTransparentBase 开、collapseOnHide 关，图标/文字/角标/选中/点击全走统一层原生格子口径；锚点不命中（Compose/旧版无底栏）原生栏保持原样不盖假 Dock。入口各带本家底部诊断：每 Activity 类首次 resume 后 1.2 秒有界扫底部四分之一 View 层（类名/id/几何/子层数，上限 40）+无障碍底部节点（文字/几何/选中/可点，上限 30），只记日志不动画面，下一轮日志坐实真层再收窄锚点/格子读法。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、两家新文件零错误，git diff --check 通过。没装机真机未验；发版后山口在 LSPosed 作用域勾上 ChatGPT/GitHub、强停重开，看 Dock 出不出来、原生栏还在不在，日志「统一Dock钩子 挂上/已挂上」+「底部诊断 页=/无障碍底部节点」坐实认到哪层；认不到把日志发回按真层改，不猜。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）支付宝消息图标动画左右被裁剪框太小

- 山口真机（2027-01-01 17:25，0.2.221）：支付宝消息图标的动画动的时候左右被裁剪了，应该是框太小了。只改支付宝分类 AlipaySpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在支付宝首页上滑导航底色/其它底色/视频收圆/视频拖动高亮图不对等本地批之上。无新日志，原因官方包 12.12.68.8000 APNG 实测+代码审计。
- 证据：官方 assets/tab_selected_effect_message.png 150x150、22 帧，首帧墨迹 66x64、末帧 72x62，中间帧左右扩散墨迹并集 110x88（最宽帧 110x78）。旧路 animIcon 全程同缩放：首帧墨迹高对齐落定占比（约八成）定 k，后续帧同变换塞 24dp 方框，并集宽约方框 1.38 倍，扩散帧左右必然出框被裁，上下顶边也贴边。原生 TabIconGifView 层 178px 比 tab_icon 107px 大一圈装扩散，Dock 统一 24dp 方框没有这圈余量；加宽消息格显示框会把图标列撑高、标签比其余格低一截错位，不走那条。
- 改法只消息格（格3）：animIcon 逐帧量当帧墨迹框，墨迹离锚点（首帧墨迹中心）任一方向超出方框半宽 49% 的帧，等比收缩放把整幅扩散收进框内留 2% 边；首尾帧墨迹本就在框内照原缩放，落定同大小同中心不跳，峰值帧整图略小但左右完整、扩散过程照播。其它格动画、消息线框/实心/角标/标签口径一字不动。日志首帧行记逐帧适配框，结束行记「消息适配框帧=N 最小缩放比=」坐实收了多少。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，支付宝 AlipaySpec+AlipayBaseColor）通过，git diff --check 通过。没装机真机未验；发版后看点消息格动画左右扩散还裁不裁、峰值整图略小能不能接受、播完落定大小中心照旧不跳、消息角标标签位置照旧，日志消息适配框帧/最小缩放比行坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）支付宝首页上滑导航底色+其它底色未去除+视频收圆一套+视频拖动高亮图不对

- 山口真机（2027-01-01 17:23-17:24，0.2.221）：支付宝首页上滑列表导航栏底色一直在，其它界面底色都未去除，视频收成圆那一套加上来；视频 tab 图标拖动高亮的图不对。只改支付宝分类 AlipayBaseColor.java+AlipaySpec.java+AlipayEntry.java+新增 AlipayVideoSwipe.java，build.sh 白名单+CODEMAP.md 同步，本地改不推送不发版，版本号不动，共用层不动（只开已有默认关钩子），不画勾。叠在贴吧/陌陌/联通/QQ/京东/阿里云盘/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计+官方包 12.12.68.8000 字符串核对（LifeTabWidgetItemView/isTabSelectedIconCustom/tab_selected_life/selected_iv/tab_bar_bg_iv 均在 classes4.dex）。
- 首页上滑导航底色原因：旧守卫挂 decor preDraw、且只在导航栏色非透明时才重压；上滑宿主写回分隔线/对比度或静态帧不重绘时守卫不跑/不压，色带停导航区。改法只支付宝：守卫改 Choreographer 每 vsync 帧回调（不靠宿主重绘），每帧差值重压导航栏色/分隔线/对比度+tab_bar_bg_iv 写回，纠正记「守卫压回 格=/导航栏色写回=/压后=/第N次」；拆除摘回调。
- 其它界面底色原因：旧路切格 360 帧后每 300 帧才全量补清，异步页晚建底色层长时间没人管；铺底外层候选一命中就不下钻，内层真滚动层底停栏上沿被外层底到屏底掩盖。改法只支付宝：守卫每 30 帧补压祖先/兄弟/具名层、每 90 帧补铺底；铺底先收集候选（认 ViewPager/NestedScroll、宽七成高两成、深 14 预算 6000）再按最深处理，外层是已处理层祖先跳过不重复铺，内层真层先铺/放行。
- 视频收圆：旧路只有 collapseOnHide 等宿主藏栏才收，下滑/点圆不展开、无 30 秒自动收。改法只支付宝：AlipaySpec 开 swipeDirectionCollapseTab+swipeCollapseNativeBarMayHide+scrollSurfaceAutoCollapseMs=30000，新增 AlipayVideoSwipe 本家触摸旁观只看不拦喂方向+认左下圆点按。切到视频先展开，上滑收圆、下滑/点圆展开、停留 30 秒自动收。残留：视频页点进同窗口二级页可能还留圆/展开态，真机看。
- 视频拖动高亮图不对原因：custom 发布开关旧路只反射 public 方法、量不到时看选中当刻显隐；拖动时视频格还没选中，显隐是未选中口径量不到 custom，直接退 tab_icon 高亮图，custom 开时拖过去露的不是原生选中发布图。改法只支付宝：isTabSelectedIconCustom 逐层声明方法反射放开访问；选中当刻量到的 custom 记 lastCustom，拖动量不到时复用记值；tab_icon selector 高亮态 selected 取到同图时再试 activated/checked/selected+activated，不拿普通图冒充。日志「视频实心来源=/custom=/格选中=」+量不到警告带 widgetGroup/selected_iv/tab_icon 实测坐实。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、支付宝文件零错误，git diff --check 通过。没装机真机未验；发版后看首页上滑列表导航区底色还在不在、五格底色、切视频展开上滑收圆下滑/点圆展开停 30 秒自动收、拖胶囊到视频格高亮图是不是原生选中图，日志守卫压回/铺底最深层/视频实心来源行坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）贴吧点击后才有拖动高亮+图标动画没有

- 山口真机（2027-01-01 17:20，0.2.221）：贴吧怎么又变成要点击后才有拖动高亮了，图标动画也还是没有。只改贴吧分类 TiebaIcons.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在陌陌/联通 Dock 下沉/QQ角标/京东/QQ频道底色/QQ图标小缓存/联通底部留白/阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计+官方包 23.0.1.0 反编译实证（MainTabBottomOptIndicator 两态同色 2131099660 靠线框/实心形状区分、p() 只在静态层 e 跑 scale/alpha 0.8→1 300ms 弹跳、z() 动态图标期藏 e 显 f 且结束从不恢复 e 可见）。
- 原因一（点击后才有高亮）：TiebaIcons.stateIcon 旧路 1500ms 节流期内返回空。首任 Holder 取过两态图后 Dock 一重挂（栏重挂/验真重试/热重载），新 Holder 两态缓存从零，本家直取被节流挡住，通用学图只学到线框、实心暂用线框，第一次拖过去不变样；点一次格触发全量刷新时节流已过期，实心才学进来。改法只贴吧：成功取到的两态图按格进种子缓存（弱引用键、签名=资源 id+皮肤色），签名不变复用同一张图喂任何一任 Holder，首轮刷新就两态齐、第一次拖动就有高亮；换肤/换资源签名变重取，失败/空墨才 1500ms 节流重试且不拿空图占缓存，皮肤色按原生层 drawable 身份缓存免每轮栅格量色。
- 原因二（动画没有）：旧路 animIcon 只认可见层。动态图标期宿主把静态层 e 藏掉、f 静态动态图显示，期满只藏 g/f 从不恢复 e；平时弹跳只跑在藏着的 e 上，取帧要么拿到 f 静态图帧帧不变早停，要么一层认不到退通用静态帧，弹跳推不到画面，重播也无从记录。改法只贴吧：e 正在弹跳（scale/alpha 没落定）或本格重播没播完时，不管 e 藏没藏、f 显没显都直画 e 当帧带变换（手动 draw 不受宿主显隐影响，尺寸为 0 按 drawable 本体栅格同画布套变换）；WebP 期 p() 不跑 e 弹跳、e 落定不动，不抢 WebP/Lottie 真动图层；一层认不到记警告带格内层清单。日志动画行加路/vis/scale/alpha 坐实取的哪层。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/DockPrefs 桩，贴吧四文件）通过，git diff --check（贴吧目录）通过。没装机真机未验；发版后看冷启动/重进贴吧不点任何格直接按住胶囊拖，图标线框→实心高亮跟不跟手，点每格图标弹不弹（原生弱弹跳+延时重播），日志「种子缓存=已存」「动画帧直取 路=静态层e弹跳 vis=/scale=」和拖动开始两态证据行坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）陌陌直播悬浮第一次偏低内容不实时+小宇宙悬浮太高

- 山口真机（2027-01-01 17:18，0.2.221）：陌陌直播第一次点开右下角悬浮位置偏低，从别的 tab 切换回来就好了，悬浮里面的内容不是实时的了；小宇宙右下方悬浮太高。只改陌陌分类 MomoBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在联通 Dock 下沉/QQ角标/京东/QQ频道底色/QQ图标小缓存/联通底部留白/阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计+官方包 9.23.9 布局实测（小宇宙发电波钮 uni_publish_view 底锚 FrameLayout、marginRight 15dp；直播粉条数据异步挂运营层无固定 id，旧截图实证）。
- 原因一（第一次偏低）：直播粉条数据异步挂上，常在切格复查窗（头 12 帧+60 帧判定）之后才出现；守卫悬浮补扫每 180 帧靠 decor preDraw 帧数，画面静止不重绘帧数不走，低位置一直停到切走切回被切格 apply 抬对。改法只陌陌：切格后 250/700/1500/3000ms 各有界补扫一次悬浮（generation+拆除校验），不靠 preDraw 帧数，第一次进直播晚挂粉条不用切走切回就抬到 Dock 上方 4dp。
- 原因二（内容不实时+小宇宙太高，同源）：旧路用 translationY 抬悬浮，和宿主入场/滚动显隐/内容轮换动画抢同一个值；宿主动画改过 translationY 就被当新原值重算、抬量叠加（小宇宙动画中被扫到越抬越高），直播粉条轮换动画被写回打断内容就不实时；可见底认主导子层旧门右贴 4px，发电波钮右 margin 15dp 认不到子层、按容器底多抬内缩量也太高。改法只陌陌：抬高改写下边距（底锚层边距加大多少底上移多少），宿主 translationY 一字不碰、算原生底先扣宿主动画量，动画中扫到不叠抬，原生底本就在目标上方降回原边距不抬；边距写了底不动（父层不认边距）才退 translationY 并记日志；可见底子层右内缩容差放宽 20dp、宽高门放宽。切格藏起/拆除下边距和 translationY 都还原原值。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，MomoBaseColor）通过，git diff --check 通过。没装机真机未验；发版后看第一次点开直播粉条位置对不对、停留内容还轮不轮换实时、小宇宙发电波钮高度照原生停 Dock 上方约 4dp 不再太高、切格来回四格悬浮不漂，日志「右下悬浮抬高/降回原位 格= 层= 可见底->目标底 下边距=原->写 宿主translationY=（不碰）/下边距没生效退translationY」坐实走的哪条路。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）联通 Dock 经常下沉

- 山口真机（2027-01-01 17:15，0.2.221）：联通 Dock 经常会下沉。只改联通分类 UnicomSpec.java+UnicomBaseColor.java，共用层只加默认关钩子 dockBottomIgnoringNavVisibility（只联通开，其它家定位一字不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。叠在 QQ角标/京东/联通底部留白等本地批之上。无新日志，原因代码审计，下一轮日志坐实。
- 原因（代码审计）：Dock 定位底边由可见框底与屏底扣导航区内边距取小（UnifiedDock.applyGeometry），导航区内边距读 getInsets 当前显隐口径；宿主藏导航栏/内边距动画期间当前值变小到 0、可见框又伸到屏底，底边就伸到屏底，Dock 下沉一个导航区高（主屏实测 65px），内边距回来又跳回，就是经常下沉。联通本家定位条/箭头/底部留白的目标底同读当前内边距，跟着一起沉。
- 改法只联通：UnicomSpec 开 dockBottomIgnoringNavVisibility，共用层 navBottom 对开了的家改读 getInsetsIgnoringVisibility 稳定内边距，导航栏藏不藏 Dock 都停同一位置，键盘等可见框变小照旧跟随；UnicomBaseColor.navBottomInset 同口径改忽略显隐，定位条/箭头/留白目标底不跟着沉，虚拟屏内边距仍 0 行为不变。当前值与稳定值不一致时记「Dock下沉防护 导航区内边距当前=/忽略显隐=/可见框底=/覆盖层高=」日志，下一轮能坐实是不是内边距在变。
- 验证：Java 全量桩编译（jdk21+android.jar）既有缺 androidx/libxposed 错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看联通五格切格/滑动/进出二级页 Dock 还下不下沉、定位条箭头位置照旧，日志下沉防护行坐实内边距变化。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）QQ图标变正常后没角标

- 山口真机（2027-01-01 17:12，0.2.221）：QQ图标变正常后就没有角标了。只改 QQ 分类新增 QqBadge.java+QqSpec.java+build.sh 白名单+CODEMAP.md+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在 QQ频道/联系人动态底色、QQ图标小缓存/联通/阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计+旧扫描版/LiquidTab 实证。
- 原因：刚打开图标小的时候画面是通用整格裁图，格内原生角标层被一起裁进图里，看着有角标；过一会 QqIcons 本家图抓到图标变正常，本家图只画 TabDragAnimationView 图标层本身、不带格内角标层，角标就没了。通用角标读法救不回来：QQ 角标是格内独立自绘层 QUIBadge（com.tencent.mobileqq.quibadge.QUIBadge，旧扫描版 2026-12-19 真机日志实证消息格 23x18dp 药丸自绘数字、无 TextView 子层，动态红点 10x10dp 点尺寸，LiquidTab QQ 同认这层），不是 TextView/ImageView，通用读法对纯 View 只认名字带 badge 且有背景，自绘层背景为空永远读不到。
- 改法只 QQ：QqSpec.cellBadge 走本家 QqBadge，格内限深 6 找 QUIBadge，真显示（祖先链全 VISIBLE、自身 alpha/缩放不为 0、尺寸>0）才算有角标；数字药丸尺寸（宽高>=14dp）反射文字/计数字段报数字（>99 报 100），点尺寸直接报红点不反射（旧实证点尺寸字段留旧计数会误报数字），数字药丸反射读不到报红点兜底+警告带字段摘要；层在但藏着/零尺寸报 0 不许通用冒充，没这层返回 null 退通用。出现/消失靠共用层格内后代 setVisibility 当帧重读，切格/栏布局变化也重读；残留：角标数字在显示中只变数不变尺寸/显隐时，要等下一次刷新触发才跟，日志「角标本家读法 格N QUIBadge数字药丸…反射读数=」坐实。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，QQ 四文件）通过，git diff --check 通过。没装机真机未验；发版后冷启动 QQ 看图标刚打开到变正常角标一直在不在、消息数字对不对、动态红点、角标消失后 Dock 跟不跟没。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）京东首页上滑变回顶部箭头没找到另外一个图标

- 山口真机（2027-01-01 17:03，0.2.221）：京东首页还没有找到另外一个图标吗？也是上滑变成另外一个，然后点击回顶部或者下滑回顶部又变回来，和原生一样。只改京东分类 JdEntry.java+JdIcons.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。京东不去底色不动。无新日志，原因官方包 16.2.85 拆包实证（手机差一版）+代码审计。
- 原因：旧路钩错入口。Ai 界面 AiNavigationButton.changeTabIcon 在 homeTabSelected（首页格+默认皮肤+UI14）时直接 return false，joy 路 updateIconForHome 根本不会被调用，0.2.219 的钩子挂了也永远不响；取图取的又是被宿主藏起来的原图标层（clickDrawable 首页图），所以 Dock 里永远是首页图、箭头从来没进来。真路子是引导图标：首页滚动逻辑 changeTabGuideState(0, GuideIconEntry)（resType=1 Lottie、actionType=1），Ai 格子把原图标层 INVISIBLE、格内另加独立 LottieAnimationView（20dp）播回顶部箭头，播完落定末帧留在该层；回顶部/下滑回顶 changeTabGuideState(1, null) 摘箭头层、原图标层恢复；切走 setDefault 箭头层 GONE 但引导状态（naviIconView.getGuideIconEntry）还在、切回 setClick 重新显示。点箭头回顶部走原生格子点击，Dock 点格 performClick 同路宿主自己处理。
- 改法只京东：JdEntry 精确钩 AiNavigationButton.changeTabGuideState，首页格换完当帧 JdIcons.onHomeGuideChanged 通知 Dock 逐帧跟随格0+有界跟帧兜底 composition 异步加载，宿主拒引导图（resType 非 Lottie/没下发）警告如实记；两钩子装载成功才记已装、失败下次进进程重试。JdIcons 格0 引导状态在时实心直取改画格内独立箭头层当前帧/落定末帧（类名精确认 LottieAnimationView 本体、原图标层子类不误认，切走 GONE 也认供拖动照到首页露落定箭头），同裁墨迹同方画布 20dp 框；composition 未到画不出墨迹退上次箭头帧并续跟帧、不拿首页图冒充落定；回顶引导状态清掉自动回 clickDrawable 首页图并清上次箭头帧。非 Ai 皮肤 joy 路（updateIconForHome/joyRadioStateDrawable）保留同口径。日志「京东:首页引导箭头 mode/resType/actionType/lottieString/箭头层/原图标层vis/引导状态/播放中」+「引导箭头当前帧来源/墨迹框/progress」坐实哪条路。
- 验证：桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，京东四文件）通过，git diff --check 通过。没装机真机未验；发版后看京东首页上滑 Dock 首页格变不变成回顶部箭头且有变化过程、停住落定箭头照旧、点箭头回不回顶部并变回首页图、下滑回顶部变不变回、切走再切回箭头/首页图照原生，日志首页引导箭头 mode=0/1 两行坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）QQ频道白色底色没去除+联系人/动态导航栏底色

- 山口真机（2027-01-01 17:11，0.2.221）：QQ频道白色底色没有去除，联系人/动态导航栏底色。只改 QQ 分类 QqBaseColor.java+QqSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动（只开已有默认关钩子 keepNavTransparentWhenBarHidden），不画勾。叠在 QQ图标小缓存/联通/阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计。
- 联系人/动态导航栏底色原因：QQ 已开 keepDockUnderOverlay 真层级，滚动/进二级层原生栏藏着 Dock 还在下面，但 keepNavTransparentWhenBarHidden 没开，导航栏色拦截只认原生栏可见，藏栏时宿主写回导航栏色不拦、复查重压也直接返回 0 假报透明，色带停在导航区。改法：QqSpec 开 keepNavTransparentWhenBarHidden 只 QQ，Dock 活着期间写回一律改透明；代价同真层级，同窗口聊天/侧边层导航区也透明，发版后看聊天底部输入区底边。
- 频道白色底色原因：旧路切格后只复查 60 帧就停，认层只认祖先链+栏父容器裸兄弟+QQBlurViewWrapper 模糊底；频道页异步晚建的白色色带在页面分支里，不是祖先也不是栏兄弟，从没被认到，窗过期后更没人补。改法只 QQ：QqBaseColor 加常驻守卫（Choreographer 帧回调，拆除摘回调），每帧只读比对导航栏色差值才压、纠正记「守卫拦下导航栏写回」日志，每 30 帧补认祖先/兄弟/模糊底；频道格（格1）再认页面分支贴屏底色带——可见、宽>=八成屏、高半栏到两栏半、底贴屏底、顶在下半屏、不透明纯色背景、无文字子层、不可点、非本模块层，全中才压透明并登记背景写入钩子写回同帧吞，帖子卡片/评论框带文字或可点不碰、整页背景层太高不碰。复查日志加守卫导航纠正次数+频道色带认到层数，没认到如实写、靠露出底条/还在画的层判真层不报干净假话。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/QqIcons 桩，QQ 两文件）通过，git diff --check 通过。没装机真机未验；发版后看频道白底还在不在、联系人/动态滚动藏栏导航区还出不出色带、进聊天底部输入区底边照旧，日志「守卫拦下导航栏写回/频道色带认到压透明=N层」坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）QQ图标刚打开小过一会正常还有小缓存

- 山口真机（2027-01-01 17:10，0.2.221）：QQ图标现在是刚打开小，过一会就正常了，说明是还有小的缓存。只改 QQ 分类 QqIcons.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在联通/阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计。
- 原因：冷启动 Lottie 未加载完/停起始帧时字形占固定裁框约 59%（落定约 82%），旧路 <60% 判没学到返回 null 且 1500ms 内不再重抓，共用层拿通用裁格小图进线框/实心缓存暂显；过一会本家落定图抓到才替换通用小图，画面就是刚打开小、过一会正常。另一条小缓存：占框 60%-80% 的中间大小图旧路直接进 QqIcons 本家缓存且键不变永不复核，小一号会被固定住。
- 改法只 QQ：字形占框 40%-72% 未落定图不进本家缓存，但把宿主原生字形按墨迹归一放大到落定占框 82% 居中暂显返回，通用小图没机会进共用缓存，400ms 后下一次被问重抓落定图替换（线框每轮重问、实心 dynamicFillIcon 每轮重问）；占框 <40% 加载半截照旧判没学到警告。占框 >=72% 才进本家缓存，72%-80% 归一暂显并记未确认，1200ms 后重抓复核，字形长大替换、没长大确认是该格落定大小不再反复重抓；>=80% 直接落定确认，80%-84% 居中图原样返回不重采样。日志「字形占框N%未落定…归一到82%暂显不退通用小图」警告+「已学到…字形占框N%落定确认/归一暂显1200ms后复核」坐实。
- 验证：桩编译（jdk21+android.jar+Glass 桩，QqIcons）通过，git diff --check 通过。没装机真机未验；发版后冷启动 QQ 看四格刚打开是不是直接正常大小、消息选中/拖动同大、过一会不跳大小，日志字形占框应从未落定暂显到落定确认。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）联通我的/服务最底下内容被 Dock 挡住

- 山口真机（2027-01-01 17:01，0.2.221）：联通我的/服务最底下内容被 dock 挡住了。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在阿里云盘画勾清理/拼多多/淘宝/得物/QQ微信本地批之上。无新日志，原因官方包 13.3 布局实证+代码审计。
- 服务格（格1）原因：左右分栏，service_fragment_layout 左 RecyclerView#mian_left_recy 83dp、右 #mian_recy 约屏宽 77%（左 83+9dp 边距），service_page_new 左 ListView#service_menu_listview 60dp、右 RecyclerView#service_menu_reculerview；旧认层宽≥屏宽八成门槛把左右两列表全挡在外，0.2.219 的列表底部留白在这格从没加上（日志应是「格1没认到滚动层」）。改法只格1：按四个官方 id 精确认左右两列表（高≥屏高三成、底进 Dock 带门槛照旧），下内边距补到导航区+76dp、关 clipToPadding，最后一项滚到底停 Dock 上沿上方 4dp，内容照旧从 Dock 后面滚过；其它格认法不变。
- 我的格（格4）原因：user_h5_fragment 根 SmartRefreshLayout#user_refreshLayout，内容 LinearLayout#user_login_layout 里 FrameLayout#user_h5_framelayout 装 H5 WebView；旧路认到整宽 WebView 只加下内边距，WebView 网页视口不跟内边距让，H5 最后一截还是停 Dock 后面。改法只格4：WebView 不再加下内边距，改负下边距把 H5 视口下延导航区+76dp（认不到 WebView 退 #user_h5_framelayout 容器，只对高 match_parent 的层写、固定高如实记日志不猜），内容照旧铺满 Dock 后面、滚到底最后一项停 Dock 上沿上方 4dp；原下边距记账拆除还原，守卫每 30 帧补认防宿主写回。残留如实：H5 页若有贴视口底的固定元素会跟着下延沉到 Dock 后面，真机看我的页底边有没有固定钮被盖。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/DockPrefs 桩，UnicomBaseColor）通过，git diff --check 通过。没装机真机未验；发版后看服务左右两列表滑到底最后一项露不露得全、我的页滑到底最后一截露不露得全且底边固定元素照旧，日志「中国联通:列表底部留白 格=1 …#mian_recy/#mian_left_recy下内边距…/格=4 H5视口下延…下边距…→…px」坐实认到哪层。

## ✓ 阿里云盘整家画勾（山口 2027-01-01 16:59 真机确认「阿里云盘OK了」，0.2.221）+ 清理没必要日志代码

- 山口真机（2027-01-01 16:59，0.2.221/421）：阿里云盘OK了。阿里云盘整家画勾（认栏认全/底色去净/角标读对/日志写全说真话/长按拖动五大类同口径；角标本家无原生角标层、通用全格读照旧）。清理本地改不推送不发版，版本号仍 0.2.221/421，叠在拼多多/淘宝/得物/QQ微信本地批之上，只改阿里云盘分类 AliyunBaseColor.java+AliyunIcons.java+STATUS.md，共用层不动。清理本身真机未验，下版山口复查阿里云盘照旧即可。
- 生效代码（0.2.221，勿丢）：认栏 AliyunSpec anchorClass=com.google.android.material.tabs.TabLayout、anchorId=tabBar，三格首页/文件/我，pressTransparentBase 开、collapseOnHide 关，显隐跟原生、点击转发原生、选中/文字实时取原生格；图标两态直喂存图（AliyunIcons，icons-svg/aliyun 通用字形库三格，线框深 0xFFEDEDED/浅 0xFF161616、实心阿里云盘蓝 #1E6FFF，栅格 48dp 像素显示 24dp，实心同色 2.1 描边对齐线框墨迹框防拖动边界错位、首页门洞挖空照存图 mask，animIcon 按非 GONE 子层数格守选中图不让通用动画帧拿原生文字裁图换存图），文字两态色 labelColors 同源（选中 #1E6FFF、未选中深浅内容色），accent 同蓝。
- 生效底色（AliyunBaseColor）：父壳 tabBarContainer 与壳内分隔线等非栏子层 pressTransparentExternal 压透明清前景/tint（登记背景写入钩子宿主写回同帧吞）；内容 fragment_container 约束底从 tabBarContainer 上沿改接父层底（bottomToBottom=0、bottomToTop=-1、高保持 0），下边距负掉 main_root 缺口（实测 65px、封顶 240px）真到屏底，栏壳与栏壳上方创建/上传条位置不动，重接失败警告退旧拉伸；main_root 起祖先 clipChildren 关、带下 padding 祖先 clipToPadding 关放行伸出段；fragment 外框下内边距归零+clipToPadding 关（不走共用 pave 防负边距被归零），内层真滚动层（整宽≥85%、高≥35% 屏、显示中 RecyclerView/ScrollView/ListView 取最深、限深 12 预算 500，首页 EpoxyRecyclerView）补让开量=屏底到栏壳上沿保末项原生位、clipToPadding/clipChildren 关条目填进 Dock 条带、层底还短负下边距伸屏底只增不减、到内层祖先裁剪打开；全部原值记账 onTeardown 还原（约束/边距/内边距/clip）；切格/挂载后有界 60 帧复查不常驻，判定量内容底露出底条、原生栏背景/alpha、导航栏透明、父链栏带层背景真会不会画（透明 Gradient/StateList/Layer/Wrapper 不假警告，认不出保守算会画），量不到不报干净。
- 清理删（只成功日志和只为日志/无数据的代码，生效机制一字不动，两文件 955→929 行）：AliyunBaseColor 删底色复查干净成功日志（判定照旧算、没去净警告照旧报全实测）、删只为日志计数的 cleared/seen 记账（press 不再带 State 参数）；AliyunIcons 删存图标喂 Dock 成功 logOnce，删存图数据里不存在的 R 矩形元素分支+RectF import 与十六进制色分支（数据只有 S/F/M、content/accent，未知色改抛错走既有栅格失败警告不猜色）。失败警告全留：底色复查没去净 warn、判定异常 warn、存图标格数对不上/栅格失败 warnOnce。阿里云盘现无任何成功日志。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、阿里云盘文件零错误，git diff --check 通过。清理后没装机真机未验；下版看阿里云盘三格照旧、Dock 后面内容铺满没底色、末项露得全、拖胶囊图标文字边界不错位、日志只剩失败警告无成功刷屏。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）拼多多多多视频去圈处返回导航栏底色出现

- 山口真机截图（2027-01-01 16:57，15551_2_bxk6.jpg，多多视频推荐页 Dock 收成圆）：去圈处（左上个人、右上搜索/相机、头像关注、评论、分享）后返回，导航栏底色会出现。只改拼多多分类 PddBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在淘宝/得物/QQ微信本地批之上。无新日志，原因代码审计。
- 原因：视频格1原生栏本身藏着（swipeCollapseNativeBarMayHide），本家导航栏守卫旧门控只认栏显示中或选中格0（首页上滑藏栏那次加的），视频格门控关——去二级页/弹层返回时宿主写回的导航栏色 PhoneWindow 钩子不拦，预绘制守卫门控关分支还会把记住的原色主动写回去补偿记账，同格底色复查同选中格跳过/封顶也没人重压，底色就停在导航区。
- 改法只拼多多：guardOpen 门控加选中格1（视频主界面同首页藏栏口径，keepNavTransparentWhenBarHidden 本就开），返回写回当场拦透明、不再往视频格写回原色；预绘制守卫重压触发加分隔线/对比度写回（只写回其一也重压），重压记节流日志「导航栏预绘制守卫重压透明 选中格=/原生栏=/导航栏色=->/分隔线写回=/对比度写回=」坐实。代价：同窗口从视频开的二级页/弹层（评论/分享）导航区也透明，新 Activity（个人/搜索/相机若是新窗口）照旧排除；真机看弹层底边。
- 验证：桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，PddBaseColor）通过，git diff --check 通过。没装机真机未验；发版后看多多视频逐个去圈处再返回导航区底色还出不出现、评论/分享弹层底边照旧、回首页/切其它格底色照旧，日志守卫拦下写回/预绘制重压行坐实返回那帧拦没拦住。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）淘宝底色还在+首页变图标回顶变回

- 山口真机+日志（2027-01-01 16:51，hoverbar-log-0101-1651_1_k54f.txt，149 行全淘宝）：淘宝底色还是在；首页变成另一个图标后回到顶部要变回来，点击回顶部也要变回来，和原生一样。只改淘宝分类 TaobaoBaseColor.java+TaobaoIcons.java+TaobaoSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在得物/QQ微信本地批之上。
- 底色证据：命名层 uik_navigation_tab_background 白底/分隔线、祖先 tbFragment #f2f2f2、导航栏全压透明，还在画的层=无；但内容底停 2616/2772 露出 156px 透明窗，铺底明细滚动层（InfoFlowRecyclerView 等）底已到 2772——滚动层延伸段被祖先 clipBounds/clipToOutline 裁在内容容器底，只开 clipChildren/clipToPadding 放不出来。改法只淘宝：openClipBottom 滚动层+祖先 clipBounds 底边延屏底（顶边钉原 clip 顶/上内边距，顶部照原生裁）、clipToOutline 关，原值记账拆除/进视频格还原；守卫每 30 帧对已记账层重延防宿主布局/insets 写回。铺底日志加「clip底延屏底改N层 内容容器clip=」坐实裁在哪层。
- 变回证据/原因：官方包 10.70.30 NavigationTabIndicatorView 实证原生点当前格走手势 onClickEvent→clickEvent 选中分支，里面 mIconForegroundView.performClick() 触发回顶部/变回；Dock 点格只对格子 performClick（日志 performClick=true）绕不过手势链，变后图标点不动。回顶部变回若只藏前景层/换 drawable 不走 setForegroundView/resetGuardianForegroundView 换图入口，Dock 没通知一直停变后图标。改法只淘宝：TaobaoSpec.clickTarget 首页已选中且前景可见时点击目标给前景层（同原生路），其余点格子切 tab 不变；TaobaoBaseColor 守卫每帧只读比对 TaobaoIcons.homeForegroundSignature（前景身份/显隐/drawable 身份/mIconView 显隐/mode），变了当帧 selectedChangedExternal(bar,-1) 逐帧跟随不改选中，过渡帧取前景/mIconView 当前帧，变过去变回来同口径。日志「淘宝:首页前景状态变化 签名=」坐实。
- 验证：桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，淘宝四文件）通过，git diff --check 通过。没装机真机未验；发版后看五格底条还在不在、首页翻列表变图标后滑回顶部变不变回、点变后图标回不回顶部并变回、过渡动画照旧，日志 clip底延屏底改层数/首页前景状态变化行坐实。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）得物日志判黑底闪图标

- 山口日志（2027-01-01 12:01，hoverbar-log-0101-1201_0_w6mq.txt，144 行全得物，12:01:33-37 四格快速切）：只改得物分类 DewuBaseColor.java+DewuIcons.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在 QQ/微信层级本地批之上。
- 黑底证据：具名三层 alpha=0 背景=无、原生栏 alpha=0、导航栏透明、守卫纠正=0次、alpha写回拦=0次——不是重复压。真问题在铺底认层：格0首帧滚动层底 2687/2772 差85px，格2/格3首帧「铺底=没认到滚动层」，约1秒后才认到伸227px到底；切回格2末帧又没认到。旧路每切格清铺底缓存、认层只在第1/2/4/7/10次复查和守卫每120帧，晚建页长时间没铺底露窗口黑带；且没认到时 scrollGap=-1 落进干净判据，日志报「底色复查」干净是假话。改法：不清铺底缓存（切回已铺页复用）、每次到期复查和守卫每30帧都允许认层（缓存有效零扫描、失效才扫）、认层横向容差 0.2→0.35 屏宽容过渡期、没认到 scrollGap=-999 判定必警告不报干净。
- 闪证据：条带采样已开（格0 33ms），守卫零纠正，闪不是守卫抢压；2秒内切格/角标变化当刻15次、两态直取槽0-7先全空（动态图0x0未加载）后槽2/槽7本地比对不上。图标画布不一致是可见跳闪：线框本地图252x192墨迹宽占比50-62%、实心通用捕获156x156占比64-77%，同塞30dp框字形大小跳。改法：DewuIcons 本家两态图按墨迹框居中归一到192方画布长边占72%，两态同大小同中心；比对早退不再写假差异100%，写已测下限。
- 图标/文字证据：四格最终线框都学到，实心格2本家图、其余选中捕获；槽2（购买线框，可见墨迹29%是选中态）/槽7（我实心，可见墨迹14%是未选中态）本地四图比对超8%阈值学不到不冒充，靠切到该格捕获补齐，拖动前该态可能暂用另一态。文字两态色只读到同色 0xff14151a 不假推，labelColors 本批不动（无不同色实测不猜）。iconDisplayDp 30 不擅改。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，得物三文件）通过，git diff --check 通过。没装机真机未验；发版后看四格首进/切回黑带还在不在、切格图标大小跳不跳、Dock周围还闪不闪，日志没认到滚动层应警告、底边2772/2772、两态取图192x192。

## 未发版（叠在 0.2.221 之上，版本号仍 0.2.221/421，真机未验）QQ/微信 Dock 出现但侧边/聊天层级没生效

- 山口真机（2027-01-01 12:00，0.2.221）：QQ/微信 Dock 出现了，但是之前改的没生效（侧边/聊天真层级）。本地改不推送不发版，版本号不动，不画勾。只改 QQ/微信分类 dockParent 认法 + 共用层真层级强制布局（只 dockParent!=decor 的家触发，直挂 decor 的家不变；小红书普通容器尺寸本就对齐只读比对）。
- 原因（代码审计+LiquidTab QQ 实证，无新日志）：旧认法两个错。①best 逐层覆盖选「最高整屏支」，Dock 加在最高支最后，侧边/聊天层在支内反而被 Dock 压住。②要求挂载时已有后位兄弟层，侧边/聊天层是打开时才插入的后位层（LiquidTab GlassHostLayout 实证 QQ profile/settings 页插入为含 QQTabLayout 支的后位整屏兄弟），挂载时不存在，正确主支被排除，只剩高支或退 decor——退 decor 就是 Dock 回来但层级旧口径。
- 改法：QQ/微信 dockParent 改挂最低的整屏内容支（原生栏所在主支），后来插入的侧边/聊天层无论插在哪一层后位都盖住整支含 Dock、未盖部分照常在；抽屉容器处停不往外找。自定义容器（QQ TabFrameLayout/DragFrameLayout）也挂，共用层 applyGeometry 强制玻璃层/挡板整屏与 Dock 带布局 + 玻璃层布局监听宿主重排后对齐，不再靠退 decor 保 Dock。日志链带每层类名/尺寸/子层数+内容支普通容器与否，下一轮一眼判挂在哪支。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批三文件零错误，git diff --check 通过。没装机真机未验；发版后看 QQ 右滑/点头像侧边盖不盖 Dock、进聊天 Dock 被盖返回不慢一拍，微信进聊天/同窗口二级页 Dock 在下面，日志「真层级 内容支=…链=」坐实挂载支，有没有「真层级挂载失败退回decor」警告。

## 0.2.221（2027-01-01 山口批准发下一版，真机未验）QQ/微信/淘宝/拼多多/Muse/闲鱼清理

- 山口批准（2027-01-01 11:31）：发。版本 0.2.221 / versionCode 421，叠在 0.2.220 之上直推 main。不自测、不碰手机后台，山口自己检查，不画勾（闲鱼整家勾为 0.2.220 已确认）。
- 本批：QQ/微信真层级 Dock 回来；淘宝点 tab 不跳首页/滑动图标过渡/底色补压；拼多多点圆展开/中间领券保留层采样；Muse 闪退代码硬化；闲鱼画勾清理。细节见下方各节。

## 未发版（叠在 0.2.220 之上，版本号仍 0.2.220/420，真机未验）拼多多多多视频点圆不展开+中间领券还是没采样

- 山口真机（2027-01-01 07:03-07:05，0.2.220）：多多视频点击圆怎么不展开；中间还是没有采样。只改拼多多分类 PddSampling.java+PddVideoSwipe.java+PddSpec.java，共用层只加默认不接管钩子 drawRetainedSampling 与只拼多多调用的 onCollapsedTapExternal 入口，其它家行为不变。本地改不推送不发版，版本号不动，不画勾。叠在同日淘宝/QQ微信真层级/闲鱼画勾清理/Muse 硬化本地批之上。
- 点圆不展开原因（代码实证）：渲染层整颗圆 clickable 挂父 Row，子格 LiquidBottomTab clickable 先消费点按，收起态子格 onClick 又是空操作（collapse>0.5 不 activate），父层 onCollapsedTap 永远收不到，点圆回调没机会跑。改法只拼多多：PddVideoSwipe 旁观顺带认左下圆区点按（五格左留白 24dp+圆径 50dp+离底 8dp+导航区，8dp 容差，位移不超 12dp），走 UnifiedDock.onCollapsedTapExternal——只受理滑动方向收圆格且真收着圆时展开、记点圆手动重新 30 秒计时，展开态点第一格照旧走 Dock 点格不抢。日志「收圆格点圆手动展开 来源=本家触摸旁观」坐实。
- 中间没采样原因（LiquidTab 对照，上一批只抄一半）：LiquidTab PddPromotionBackdrop 从主内容 FrameLayout 找唯一整页 WebView、靠 accessibilityClassName=meco.webkit.WebView 认 Meco、挂硬件层帧提交后直画已提交 mRenderNode 且领券禁软件采样。上一批搜整个 decor（遍历先爆/多候选判不唯一）、只认类名相等、挂了硬件层却仍条带递归 v.draw 重放绘制，采不到就是没采样。改法只拼多多：PddSampling 主内容根认法照 LiquidTab bindNativeShell（父层 RelativeLayout 兄弟整宽贴顶 FrameLayout，退整宽够高 FrameLayout，再退 decor），只沿整宽够高显示层下钻 48 层，Meco 无障碍类名+类名双认；帧提交后验 mRenderNode hasDisplayList 才 ready，不可用拒绝本源不重试并警告；采样 PddSpec.drawRetainedSampling 直画保留节点（父层 transformMatrixToGlobal+父滚动、换 decor 本地坐标），领券格没 ready/没认到也接管本帧禁软件重放，视频格没 ready 退条带递归。日志「采样源认到 类=/无障碍类=/采样保留层就绪 直画已提交RenderNode」坐实，源没认到/节点不可用警告明说。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批文件零错误，git diff --check 通过。没装机真机未验；发版后看多多视频上滑收圆后点圆展不展开、下滑展开/30 秒自动收照旧，领券玻璃有没有采样跟滚动还闪不闪，日志保留层就绪行坐实。

## 未发版（叠在 0.2.220 之上，版本号仍 0.2.220/420，真机未验）淘宝点tab跳首页+首页滑动图标过渡没看见+底色没去除

- 山口真机（2027-01-01 07:00）：淘宝 tab 点击老是跳首页 tab；首页滑动后的图标没看见，要有过渡动画的图标，和原生一样；底色也还是没有去除。只改淘宝分类 TaobaoEntry.java+TaobaoIcons.java+TaobaoBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日 QQ/微信真层级修复/闲鱼画勾清理/Muse 硬化本地批之上。
- 跳首页原因（代码实证）：旧路精确钩 NavigationTabIndicatorView.setSelect，任何格调用都 onHomeIconChanged 通知 selectedChangedExternal(bar,0) 把选中强推回格0；点其它 tab 宿主对五格逐个 setSelect，选中就被推回首页。改法：setSelect 不再钩，改钩 setForegroundView（官方包 10.70.30 拆包实证前景层装载入口，updateForegroundView/resetGuardianForegroundView 照旧）；onHomeIconChanged 只认首页格（父层子序=0）且 getCurrentTab=0 才通知，跟随通知传 -1 只逐帧取图不改选中，非首页格日志明说不通知。
- 过渡没看见原因：前景/mIconView 取帧用 View.draw 手动画，自身 alpha/scale/rotation/translation 变换父层才带、手画不带，过渡动画每帧取出来都一样；动画图异步加载时跟随头 12 帧不变早停也掐过程。改法只淘宝：foregroundFrame/drawGlyphBand 补自身变换（alpha 走 saveLayerAlpha）再画；换图后 350/800ms 各续跟一次（仍在首页才续）。
- 底色原因：常驻守卫每帧只压导航栏色，命名层/祖先/兄弟色带被宿主按页写回后只每 180 帧全量 apply 补压，中间最长约 3 秒色带停 Dock 后面。改法只淘宝：守卫每 30 帧补压命名层/祖先/兄弟（差值才写、已登记层写入钩子同帧吞），铺底认层贵仍每 180 帧。
- 验证：Java 全量桩编译（jdk21+android.jar）缺 androidx/libxposed 既有错误、淘宝三文件零错误，git diff --check 通过。没装机真机未验；发版后看淘宝点五格去不去对应页不跳首页、首页滑动图标变另一个有没有过渡过程回顶变回、五格底色白带黑带还在不在，日志「非首页格不通知/首页换图入口当前格=首页/底色守卫纠正」坐实。

## 未发版（叠在 0.2.220 之上，版本号仍 0.2.220/420，真机未验）QQ/微信真层级后只有原生底栏

- 山口真机（2027-01-01 06:59，0.2.220）：QQ/微信都只有原生底栏了，Dock 没了。本地改不推送不发版，版本号不动，不画勾，叠在闲鱼画勾清理/Muse 闪退硬化本地批之上。
- 原因（结构实证+代码审计，无新日志）：0.2.220 新加的 dockParent 认法选「有后位兄弟层的最高整屏支」，QQ 官方包 9.5.0 布局实证底栏祖先是自定义容器 TabFrameLayout>DragFrameLayout（r/i/el1.xml），这类自绘布局 onLayout 只摆自己认的孩子，外来整屏玻璃子层被摆成 0 尺寸/屏外或拒收；验真窗过期后旧路拆除恢复原生栏，画面只剩原生底栏。微信同口径认法同坑（底栏代码创建、祖先链无布局实证，日志链坐实）。
- 改法：QQ/微信 dockParent 只挂普通叠放容器（FrameLayout/RelativeLayout 原生叠放、ConstraintLayout 小红书实证可挂、且须 VISIBLE），自定义容器跳过继续往上找，找不到退 decor——Dock 先保住，侧边/聊天真层级在认到普通容器时照旧、认不到退回旧口径如实记链。共用层加兜底（只真层级挂载家触发，直挂 decor 的家不变）：玻璃层 addView 被父层拒收当场退回 decor 重挂；验真加「Dock挂在屏外」判据，挂载失败满 5 帧退回 decor 重挂验真，不再拆除恢复原生栏。
- 验证：Java 全量桩编译（jdk21+android.jar）改动三文件零错误（UnifiedDock 只有 unchecked 提示）、git diff --check 通过。没装机真机未验；发版后看 QQ/微信 Dock 回来没有、右滑侧边/进聊天层级、日志「真层级 内容支=/没认到退decor 链=」和有没有「真层级挂载失败退回decor 原因=」坐实挂在哪支、卡在哪一步。

## ✓ 闲鱼整家画勾（山口 2027-01-01 06:58 真机确认「闲鱼可以了」，0.2.220）+ 清理没必要日志代码

- 山口真机（2027-01-01 06:58，0.2.220/420）：闲鱼可以了。闲鱼整家画勾（认栏认全/底色去净/角标读对/日志写全说真话/长按拖动五大类同口径）。清理本地改不推送不发版，版本号仍 0.2.220/420，叠在 Muse 闪退硬化本地批之上，只改闲鱼分类 XianyuSpec.java+XianyuBaseColor.java+STATUS.md，共用层不动。清理本身真机未验，下版山口复查闲鱼照旧即可。
- 生效代码（0.2.220，勿丢）：认栏 XianyuSpec anchorId=indicator_itmes（LinearLayout），选中真值读格 tag ViewHolder.isSelected，角标读 tag unreadView（不调 getUnreadView，数字>红点，99+ 记 100）；两态图直取 pageParam.iconResId/iconSelectedResId（自定义 URL 图退通用学图并警告），中间格图标取壳内 post_wrapper 最大有图 ImageView、裁墨迹、iconDisplayDp 格2=46dp 其余 24dp，clickTarget 格2 点 post_wrapper；首页格 dynamicFillIcon(0) 跟箭头翻转（ic_tabbar_home_top_sel/home_sel 边沿认 home2arrow/arrow2home 待播动画），选中动画自己播官方 Lottie（iconAnimationResId，setScale 铺满 48dp 位图归一墨迹占比，animFollowFrames=110，跟随续命防 12 帧早停掐小变化弹跳，播不出退抓宿主 Lottie 层/tab_icon），帧图 stripBorderBackground 剥边框连通底色（黄底衬边角透明不剥）。
- 生效底色（XianyuBaseColor）：外壳 id_indicator/MainNavigateTabIndicator alpha 压 0+elevation/translationZ 归零，indicator_bg 与 home_indicator_root 直接子阴影层（bg_tabbar_shadow）摘 src+alpha 归零（原图原 alpha 记账拆除还原），祖先/兄弟纯色层 pressTransparentExternal 登记后不重复 press；内容铺底 releasePager/releaseXy 限深 3 放 reserve 占位（页根下内边距/下边距=reserve 归零、home_container/home_swipe_refresh 边界延屏底），消息页 FlutterSplashView 视口下边距=-外壳 id_indicator 高 shellExtra（没认到退 home_indicator_root 高再退 reserve，gap 补拉上限三倍 shellExtra）把 Flutter 纹理里底栏占位推出屏外——这是 0.2.220 消息导航白带去掉的那处，拉长量是整个外壳高不是容器 reserve；常驻守卫 decor preDraw+Choreographer 每 vsync 帧回调只读比对差值才写（外壳 alpha/两图层 src/导航栏色分隔线对比度，导航压色不走主界面门控、共用重压压不掉本家直压），每 180 绘制帧全量补放占位；XianyuSpec 开 pressTransparentBase+keepNavTransparentWhenBarHidden（代价同窗口二级页导航也透明，山口已确认可以）；切格复查其它格 60 帧/消息格 720 帧，全量只跑 60/45/30/15/1（消息格每 60）帧。
- 清理删（只成功日志和只为日志的代码，生效机制一字不动）：XianyuBaseColor 删守卫纠正成功日志+guardCorrections 计数+appendFix 拼串（守卫纠正动作照旧）、底色复查成功日志（判定 clean 照旧算、没去净警告照旧报全实测）；XianyuSpec 删中间发布图标/宿主 Lottie 动画帧/自己播 Lottie/动画跟随续命/首页箭头翻转/两态直取六处 logOnce 成功日志，删只为日志的 backgroundDesc/inkDesc/StripResult（stripBorderBackground 改直接返 Bitmap，剥底色判据一字不动）。失败警告全留：底色复查没去净 warn、中间发布图标没取到/自己播 Lottie 失败/两态直取自定义图/直取失败 warnOnce，动画帧没认到可见 Lottie 的诊断由 logOnce 改 warnOnce 保留。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、闲鱼文件零错误；git diff --check 通过。清理后没装机真机未验；下版看闲鱼五格照旧、消息导航白带不回来、日志只剩失败警告无成功刷屏。

## 未发版（叠在 0.2.220 之上，版本号仍 0.2.220/420，真机未验）Muse自己闪退/杀后台查代码硬化

- 山口真机（2027-01-01 06:54-06:56）：审批守卫期间 Muse 反复像被杀后台，问是不是 Muse 自己闪退，让检查代码。无新闪退日志/崩溃栈，根因不定罪；只改 Muse 分类 MuseBarHook.java+MuseDockController.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。arg30 drawBehindNavigationBars 那处一字未动，对话框/审批/箭头 offset 口径、底色、显隐口径全不变，只做热路径/内存硬化。
- 查到的真风险（代码审计）：①背景节点绘制钩子 AEO 全 App 每节点每帧进，旧路每帧 getDeclaredField/setAccessible/getMethods 全反射扫描，聊天流式+玻璃采样重画时主线程被反射吃满，ANR 后系统杀进程外观就是闪退/杀后台；②BOTTOM_BASE_SEEN 等日志去重集合键带节点矩形、滚动动画逐帧变，旧路无界涨，长会话内存只涨不消；另有一处 warnOnce key 带矩形 desc 同样无界；③applyGeometry 每次布局变化都无条件重设窗口底色/导航分隔线/对比度，重设窗口底色请重排和布局监听互喂循环；④noteCell/applySelected 在宿主 compose 期间当场 pushTabs 建 10 张图标位图+写渲染状态，压在组合帧里；⑤Holder.live 永不置 false、布局监听永不摘，闭包强引 Activity，Activity 重建漏整窗口；⑥modifier 链展开/offset 构造/pill 顶层页/space 格每次 compose 全反射扫表。
- 改法只 Muse：字段/coordinator/坐标方法/modifier 基础件/链字段表/pill 顶层字段/space 反射全部按类或 ClassLoader 缓存，每帧只剩 Field.get/Method.invoke；seen 去重集合满 512 清空重记（至多日志重记一行），动态 warnOnce key 改常量；窗口底色按窗口记账只清一次、分隔线/对比度差值才写；推图标改 decor post 合并延后一帧（选中值先记、推时读最新），官方图标位图按资源+色+尺寸缓存；Activity 销毁时摘布局监听、清 ALL/CURRENT 并记日志，普通切后台不动；attach 已有 Holder 的推图标/压导航移出 ALL 锁；整条栏钩子 finally 空守卫。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、Muse 两文件零错误；git diff --check 通过。没装机真机未验，不宣称闪退已修。发版后看：Muse 长时间聊天/审批卡出现/切格回前台还闪不闪退、Dock 图标选中晚一帧内跟上、对话框停位底色照旧；若还闪，下一轮要崩溃栈/日志坐实（闪退防护命中行、Activity销毁清理行），不猜。

## 0.2.220（2027-01-01 山口批准先发版，真机未验）小红书/得物/拼多多/QQ/闲鱼/微信

- 山口批准（2027-01-01 06:50）：先发版吧。版本 0.2.220 / versionCode 420，叠在 0.2.219 之上直推 main。不自测，山口自己检查，不画勾。
- 本批：小红书顶栏按钮挡板平移；得物代码整理黑底闪；拼多多多多视频选中色/收圆/领券视频采样；QQ图标大小固定/侧边聊天真层级；闲鱼消息导航底色；微信进聊天真层级。细节见下方各节。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）微信进聊天Dock在下面真层级不藏

- 山口真机（2027-01-01 06:46）：微信进聊天也改 QQ 真层级方式。只改微信分类 WechatSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动（只开已有默认钩子 dockParent/shieldByTranslation/keepDockUnderOverlay），不画勾。叠在同日 QQ进聊天/闲鱼消息导航/QQ侧边/拼多多收圆采样/QQ图标大小/多多视频选中色/得物整理/小红书顶栏本地批之上。
- 改法同 QQ：WechatSpec.dockParent 认原生栏祖先链——抽屉容器（DrawerLayout/SlidingPaneLayout）子支优先，否则有后位兄弟层的最高整屏支，Dock 挂内容支后位层自然盖住、未盖部分照常在，认不到退 decor 并日志记链；shieldByTranslation 开挡板平移落 Dock 带免落顶部吃点按；keepDockUnderOverlay 开，原生栏藏时不全藏 Dock、不还原导航栏色，Dock 一直展开留在下面，返回不用重新出现就没有隐藏/出现慢一拍。日志「微信:真层级(聊天) 内容支=/抽屉容器= 链=」+「微信:真层级 Dock留在下面不藏」坐实。
- 如实：微信聊天本身是独立 Activity（官方包 8.0.81 清单 com.tencent.mm.ui.chatting.ChattingUI），聊天窗口本就盖主窗口；本批真层级管同窗口藏栏/后位层口径。代价同 QQ：微信其它同窗口二级页原生栏藏时 Dock 同样留在下面，页面没盖满底部处 Dock 会露，露了再按页收窄不猜。
- 验证：Java 桩编译（jdk21+android.jar）18 个缺 libxposed 既有错误、WechatSpec 零错误，git diff --check 通过。没装机真机未验；发版后看微信进聊天 Dock 被盖住、聊天底部输入区照旧、返回 Dock 立刻在不慢一拍、顶栏按钮点得动、其它二级页有没有露 Dock，日志真层级行坐实挂在哪支。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）QQ进聊天Dock在下面真层级不藏

- 山口真机（2027-01-01 06:44）：QQ 进聊天的时候 dock 也要在下面的层级，就和刚刚侧边那个差不多；这样没用隐藏又出现是不是就没有以前那种慢一拍。本地改不推送不发版，版本号不动，不画勾。叠在同日闲鱼消息导航底色/QQ侧边/拼多多收圆采样/QQ图标大小/多多视频选中色/得物整理/小红书顶栏本地批之上。
- 改法：Dock 已挂内容支（上一批 dockParent），聊天层后位自然盖住；新增共用默认关钩子 keepDockUnderOverlay 只 QQ 开——原生栏藏时不全藏 Dock、不还原导航栏色，Dock 一直展开留在下面，返回不用重新出现就没有隐藏/出现那一拍。其它家跟原生全藏口径不变。日志「QQ:真层级 Dock留在下面不藏 原生栏=藏 挂载父层=」坐实，dockParent 日志改「QQ:真层级(侧边/聊天)」。
- 代价如实：QQ 其它二级页原生栏藏时 Dock 同样留在下面，页面没盖满底部处 Dock 会露（聊天/侧边盖满没事）；发版后看进聊天 Dock 被盖住、聊天底部输入区照旧、返回 Dock 立刻在不慢一拍、其它二级页有没有露 Dock，露了再按页收窄不猜。
- 验证：git diff --check 通过、括号配平（本机无 javac 没桩编译）。没装机真机未验。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）闲鱼消息界面导航栏底色还在

- 山口真机（2027-01-01 06:43）：闲鱼的消息界面怎么还是有导航栏底色。只改闲鱼分类 XianyuBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日 QQ侧边/拼多多收圆采样/QQ图标大小/多多视频选中色/得物整理/小红书顶栏本地批之上。
- 为何守卫没压住（LiquidTab 对照+日志几何实证）：守卫每帧压的是窗口导航栏色/分隔线/对比度，消息页那截白不是窗口色，是 Flutter 纹理里画的底栏占位，窗口色压透明也压不掉它。占位靠把 FlutterSplashView 视口往下拉长推出屏外，LiquidTab XianyuPageChrome 拉长量=整个外壳 id_indicator 高（nativeShell.height，日志实测 home_indicator_root 1280x234），旧路只拉容器 indicator_item_container 高 reserve（1280x163），差 71px 占位还留在屏内底部，就是导航区那截白带；且旧 gap 补拉逻辑量视口底边，底边已到屏底 gap<=0 就不再拉，永远补不上这 71px。0.2.218/0.2.219 两轮改守卫时序（门控/帧回调）都没碰拉长量，所以老样子。
- 改法只闲鱼：releasePager 算 shellExtra=外壳高（没认到退 home_indicator_root 高，再退 reserve），Flutter 视口下边距目标改 -shellExtra，gap 补拉上限三倍 shellExtra；其它页 reserve 口径（页根下边距/下内边距归零、首页边界）一字不动。日志 Flutter视口行加「外壳拉长=N reserve=M」坐实拉了多少。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，XianyuBaseColor）通过、git diff --check 通过。没装机真机未验；发版后看闲鱼消息界面静止/滑动导航区白带还在不在、消息列表底部位置照旧不移，日志「Flutter视口=…下边距=-234 外壳拉长=234 reserve=163」坐实；若拉满外壳高白带还在，下一轮按日志量白带高再认层，不猜。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）QQ侧边层盖Dock真层级

- 山口真机（2027-01-01 06:42）：QQ 右滑或者点击左上角头像的时候会从侧边出现一个新一层界面，dock 要在下面。只改 QQ 分类 QqSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动（只开已有默认钩子 dockParent/shieldByTranslation），不画勾。叠在同日拼多多收圆采样/QQ图标大小/多多视频选中色/得物整理/小红书顶栏本地批之上。
- 原因：Dock 挂 decor 顶层，侧边层在内容支里，Dock 整条压在侧边层上面。
- 改法只 QQ（同小红书菜单真层级口径）：QqSpec.dockParent 认原生栏祖先链——抽屉容器（DrawerLayout/SlidingPaneLayout）的子支优先，否则有后位兄弟层（侧边层）的最高整屏支，Dock 挂内容支里侧边滑动自然盖住、未盖部分照常在，不隐藏 Dock 不裁剪；认不到退 decor。shieldByTranslation 开，挡板平移落 Dock 带免落顶部吃点按。日志「QQ:侧边真层级 内容支=/抽屉容器= 链=」坐实挂在哪支，链不对下一轮按链改认法不猜。
- 验证：桩编译+git diff --check（见下）。没装机真机未验；发版后看 QQ 右滑/点头像侧边层盖不盖 Dock、未盖右边 Dock 在不在、关侧边 Dock 点格拖动照旧、顶栏头像点得动，日志侧边真层级行坐实。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）拼多多多多视频收圆+领券采样改LiquidTab方式

- 山口真机（2027-01-01 06:34-06:37）：多多视频上滑能收圆、下滑没展开、手动点不开、30 秒自动收不知有没有；切到视频展开不收圆；中间领券界面又没有采样；LiquidTab 仓库应该有拼多多看方法，找到多多视频也改方式。本地改不推送不发版，版本号不动，不画勾。叠在同日多多视频选中色/得物整理/小红书顶栏本地批之上。
- LiquidTab v3.0.2 拼多多实证（~/workspace/projects/liquidtab-v3.0.2/.../adapters/pdd/）：有拼多多，无收圆机制；领券采样 PddPromotionBackdrop——领券页是 Meco WebView，软件重放绘制采不到/自激闪，把唯一整页 WebView 挂硬件层、帧提交后采已提交硬件层（mRenderNode），领券格禁软件采样（allowsSoftwareBackdropCapture=false），整家 retainsExistingBackdropRenderNode。旧路条带采样手动递归子层，WebView 是 ViewGroup 被拆逐子层画、本体绘制从没调用，就是又没采样。
- 采样改法只拼多多：新增 PddSampling（进领券格找唯一整页 WebView、进多多视频格找唯一整页 WebView/TextureView，宽≥90%高≥70%有界遍历，挂硬件层本家挂的离开/拆除还原，250ms 一探最多约 5 秒，找不到/不唯一警告不猜，帧提交日志「采样硬件层已提交」）；条带采样扩到视频格（1/2 格 33ms）；共用条带画师遇 WebView/TextureView/SurfaceView/meco.webkit.WebView 整层 draw 不拆子层（硬件画布采已提交层）。SurfaceView 内容在独立 surface 画布采不到，视频若是 SurfaceView 日志会报没认到，不冒充。
- 收圆改法只拼多多：旧路只跟原生栏藏收圆（collapseOnHide+collapseTab=1），上滑宿主藏栏收圆、下滑原生栏不回来没人展开、点圆被藏栏判据压回、30 秒自动收没开（scrollSurfaceAutoCollapseMs 默认 0）。改滑动方向机制（同 Instagram Reels 入口）：新增 PddVideoSwipe 本家触摸旁观只看不拦喂方向；PddSpec 开 swipeDirectionCollapseTab+scrollSurfaceAutoCollapseMs=30000；共用层默认关钩子 swipeCollapseNativeBarMayHide 只拼多多开——原生栏在视频页本身会藏，方向受理/收圆判定/30 秒计时/离开恢复不要求原生栏显示，Instagram 二级页全藏口径不变。切到视频清状态先展开，上滑收圆，下滑/点圆展开，停留 30 秒自动收，滑动/点圆重新计时。收圆日志「Reels」字样改「收圆格」免拼多多日志说假话。残留：视频页点进二级页 Dock 跟视频页状态（旧路 collapseOnHide 同样露圆），真机看。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、本批文件零错误，git diff --check 通过，build.sh 白名单补 PddVideoSwipe/PddSampling，CODEMAP 补两文件+PddIcons。没装机真机未验；发版后看切多多视频展开、上滑收圆、下滑展开、点圆展开、停 30 秒自动收、回首页 Dock 在；领券/视频玻璃有没有采样跟滚动还闪不闪，日志「采样源认到/硬件层已提交/收圆格上滑下滑/停留30秒自动收圆」坐实。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）QQ图标大小没固定

- 山口真机（2027-01-01 06:39 截图，联系人选中）：QQ 这个图标大小可以，但是没有固定啊，刚打开都是小的，消息的选中态是小的拖动也是。只改 QQ 分类 QqIcons.java+QqSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日拼多多多多视频/得物整理/小红书顶栏本地批之上。
- 量测（截图 945x2048 底部 Dock）：未选中三格字形宽约 49px，选中联系人约 68px，大小确实不固定。
- 原因三处同源（代码审计）：①裁框按每次抓图的墨迹算（边长=墨迹长边/0.82），抓图时机不同裁框就不同，塞进同一 24dp 显示框字形大小跟着漂；②刚打开 Lottie 没加载完/停在动画起始帧时抓到小字形图，判据只看有无墨迹和翻反态同图，小图照样进本家缓存把错的大小固定住；③消息格刚打开本家实心直取失败时，通用选中捕获的小图进实心缓存占住（来源=选中捕获），共用层之后不再问本家实心，消息选中和拖动露的实心一直是那张小图（线框每轮重问能自愈，实心不能）。
- 改法只 QQ：QqIcons.drawLayer 裁框固定死（边长=层高 48.5% 约 84px、中心层宽中点/层高 36%，照实测落定字形 69x63px/中心位置，字形占框约 82% 和现在大小一致），线框/实心/动画帧/基线四路同一裁框，删落定裁框缓存，缓存键 ink82→fixed485；抓图字形占框小于 60%（落定约 82%）判没学到不进缓存、日志记「字形太小未落定」等下一轮重抓；QqSpec 开 dynamicFillIcon 全格每轮重问本家实心，本家图抓到就替换通用小图（本家有缓存命中直接返回）。日志直取行记「固定裁框48.5%层高」+墨迹框坐实。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/QqBaseColor 桩，QQ 两文件）通过，git diff --check 通过。没装机真机未验；发版后看 QQ 刚打开四格大小、消息选中/拖动大小、切格来回四格两态是不是同大，日志墨迹框占框应约 82%、不应再有字形太小长期没学到。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）拼多多多多视频选中态原生不是红色+拖动也要改

- 山口真机（2027-01-01 06:32）：多多视频的选中态原生不是红色，拖动也要改过来。只改拼多多分类 PddIcons.java+PddSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日得物整理/小红书顶栏本地批之上。
- 原因（官方包 8.37.0 PddTabView/HomeDataManager/SkinConfig 拆包实证）：选中色是整栏皮肤随当前页变的，不是每格写死红。当前格 group 有选中皮肤时宿主整栏换皮肤——图标走 HomeDataManager.getSelectedModeImageUrl(当前组,格组) 皮肤图（bizSetImage 非空顶皮肤图，选中未选中同图靠文字色分），文字色走 SkinConfig color_selected/color；多多视频页就是这套皮肤，选中原生不是红。旧路只取 image_selected 红图、文字跟图标主色（红），视频页静止选中和拖动胶囊露的选中一套都是红。
- 改法只拼多多：PddIcons 判皮肤模式（当前选中格 group 的 getSelectedTabSkinByGroup 非空，400ms 复用判定），皮肤页两态图都照宿主口径直取皮肤图（同缓存/资源路，取不到如实 miss 不拿红图冒充），本家缓存按皮肤模式分开皮肤来去不拿旧图；文字两态色 labelColors 读原生格标签 TextView 当前色实测推送（普通页红/灰照旧，皮肤页照原生），选中静止与拖动露字同口径；PddSpec 开 dynamicFillIcon 全格每轮重问实心，皮肤切换实心缓存跟着换。日志「拼多多:原生文字色 选中格=N 选中色=0x… 未选中色=0x…」+学图行「皮肤=开(当前组=N)/关 字段=皮肤图」坐实。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/PddBaseColor 桩，拼多多两文件）通过；全量源编译 18 个缺 libxposed 既有错误、拼多多文件零错误；git diff --check 通过。没装机真机未验；发版后看多多视频页选中图标/文字是不是原生色（不是红）、在视频页拖胶囊露的选中一套同色、回首页选中恢复红、切格来回不串色，日志原生文字色/皮肤行坐实。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）得物还是老样子代码整理

- 山口真机（2027-01-01 06:23）：得物怎么还是老样子，你把代码整理一下。审计得物分类全部四文件（DewuEntry/DewuSpec/DewuBaseColor/DewuIcons），只改得物分类+CODEMAP.md 补漏 DewuIcons+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日小红书顶栏本地批之上。
- 0.2.219 为何没生效（代码审计，无新日志，下一轮日志坐实）：上批三招都只在窗口内/抢帧——①守卫只压具名层 alpha+导航栏，铺底不在守卫里，60 帧复查窗过期后晚建页/宿主写回边距没人补铺，条带露父链/窗口黑底就是黑底老样子；②具名层 alpha 靠守卫每帧压回，宿主 DarkThemeView 每帧抬、我们每帧压，invalidate 抢帧就是 Dock 周围闪，背景写入钩子只吞背景不吞 alpha；③守卫每帧调共用导航重压（含 insets/systemUi 写），和宿主打架也闪；④判定不量具名层 alpha/背景，日志可能报干净画面黑。条带采样本身接线实证在（pushTabsStable 开 33ms+paintHostStrip），闪不全是采样。
- 整理删（无效/重复/堆叠）：DewuBaseColor 删 seen/names/cleared/alphaRepressed 记账、namedIds/contentId 整数缓存改引用缓存、ancestorsDoneFor、press() 通用层；DewuIcons 删 hiddenDiag 诊断重活（每轮 miss 白跑第二遍 16 图比对）、drawViewScaled 强制显形（setVisibility 被共用钩子认成角标变化自激全量 refresh，活动图分支还不进缓存，每帧一轮停不下来）、Entry.key+按 key 查缓存冗余段；诊断串改 verbose 门控；CODEMAP 补 DewuIcons 漏项。
- 整理留（生效口径一字不动）：具名三层认法、铺底认层/伸屏底/高度模式、16 图验真 8% 阈值+墨迹阈值、两态同本地套、快路缓存、Spec 全部开关（pressTransparentBase/keepNativeBarAlphaZero/keepNavTransparentWhenBarHidden/stripSamplingOnTab 全格）、iconDisplayDp 30 待山口拍板不擅改、labelColors 无实测值不删（等一轮详细日志看两态色实测行）。
- 改法只得物：DewuEntry 新增 setAlpha 精确钩子，具名三层抬 alpha 同帧吞（DewuBaseColor.shouldBlockAlpha 登记判据，拆除还原放行），不再抢帧；守卫改差值纠正+每 30 帧补铺底/补压导航、认不到滚动层每 120 帧重扫，晚建页黑底有人管；判定量具名层 alpha/背景+滚动底边+导航+父链真话，日志「具名层alpha写回已拦第N次/底色守卫纠正/底色复查没去净 原因=」坐实哪层还在画；DewuIcons 活动图只画 drawable 本体并进缓存、raster 复制 drawable 不改活 bounds（取图不闪宿主图标）、线框/实心共享比对结果、diffRatio 超阈值早退。
- 验证：Java 全量桩编译（jdk21+android.jar）59 个缺 androidx/libxposed 既有错误、得物四文件零错误，git diff --check 通过。改后没装机真机未验；发版后看得物四格黑底还在不在、静止滑动 Dock 周围还闪不闪、活动图期图标完整不完整、二级页底边，日志具名层/铺底滚动层/alpha写回拦行坐实。

## 未发版（叠在 0.2.219 之上，版本号仍 0.2.219/419，真机未验）小红书顶栏按钮还是没反应

- 山口真机（2027-01-01 06:18）：小红书顶部那一排的按钮还是点击没反应，问没改。改过 passTouchOutsideDock 没生效，本地改不推送不发版，版本号不动，不画勾。
- 为何没生效（层级实证）：hb217-check/xhs-ui.xml 顶部整宽可点层 [0,0][1280,260] 高 260px 正好=挡板高（Dock 64dp+上下各 8dp，密度 3.25 共 260px），不是玻璃覆盖层。挡板挂抽屉内容层靠 topMargin 定位，父层不认上边距，挡板落在顶部压顶栏吃点按；覆盖层穿透放行后点按先被挡板吃掉，轮不到顶栏。0.2.219 包内 passTouchOutsideDock 方法实证在包里，穿透本身没丢。
- 改法点到点小红书：Spec 默认钩子 shieldByTranslation（默认关其它家不变）只小红书开，挡板上边距清零、改 translationY 按实际布局顶重算平移到 Dock 带，重复调用同值不漂；日志「小红书:挡板平移定位 父层=…布局顶=…平移=…挡板带=…」坐实挡板真落在哪。
- 验证：桩编译（jdk21+android.jar）改动文件零错误（缺 libxposed 既有错误无关）、git diff --check 通过。主屏实测没做成：电脑中继通（主机名对、密钥已换），手机 altdb 无 mDNS 入口、adb 无设备，顶栏点按没实测。发版后看小红书顶栏一排按钮点不点得动、Dock 点格拖动照旧、菜单层级照旧，日志挡板带应在 Dock 附近不在顶部。

## 0.2.219（2026-12-31 山口批准先发，真机未验）小红书/闲鱼/京东/QQ/联通/淘宝/拼多多/得物

- 山口批准（2026-12-31 23:21）：先发吧。版本 0.2.219 / versionCode 419，叠在 0.2.218 之上直推 main。不自测，山口自己检查，不画勾（小红书底色去净已确认画勾除外）。
- 本批：小红书顶栏透/图标影子/顶栏按钮；闲鱼消息导航底色/同城慢一拍；京东变箭头动画/逛字消失；QQ图标文字位置；联通定位条跳/向上箭头/底部内容挡住；淘宝首页图标动画/四格底色；拼多多拖动选中/中间闪条带采样；得物黑底/Dock周围闪。细节见下方各节。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）得物黑色底色没去除+Dock周围一直闪

- 山口真机（2026-12-31 20:48）：得物的黑色底色还是没去除，而且 dock 周围一直有东西闪的感觉，不知道是不是一直重复压什么。只改得物分类 DewuBaseColor.java+DewuSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动（只开默认关钩子），不画勾。
- 原因一（黑底）：切格只复查 60 帧，窗过期后宿主写回导航栏黑底（原色 0xff1c1c1e，2026-12-30 日志实证）和具名层没人压；得物没开 keepNavTransparentWhenBarHidden，栏过渡藏着时写回也放行；具名纯色层 llHomeForegroundColor 是 DarkThemeView（官方包 6.7.0 拆包：shapeViewHelper 挂载/切配置时写背景），只清背景 alpha 还在，主题写回黑底就画出来。改法只得物：常驻守卫 Choreographer 帧回调每帧只读比对、差值才写（原生栏/具名层 alpha+背景、导航栏色），写回下一帧压回；具名三层纯色没内容 alpha 一并压 0（自绘也画不出，原值记账拆除还原）；DewuSpec 开 keepNavTransparentWhenBarHidden（代价同窗口二级页导航栏也透明，真机验二级页底边）。日志「得物:底色守卫纠正第N次」+复查行守卫纠正次数坐实写回被压。
- 原因二（Dock 周围闪，重复压属实）：press() 每轮复查无条件 setForeground(null)/setBackgroundTintList(null)，已空也 invalidate 底带层；整树采样每 16ms 把宿主树重画一遍，得物动态图层/主题层绘制带失效，Dock 周围一直闪。改法只得物：前景/tint 只在真有才写，没写回零写入；DewuSpec 开 stripSamplingOnTab 全格条带采样（只画 Dock 条带相交层、33ms 重录，玻璃跟滚动不冻，其它家采样一字不变）。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/DewuIcons 桩，得物两文件）通过、git diff --check（得物目录）通过。改后没装机真机未验；发版后看得物四格黑底还在不在、静止滑动 Dock 周围还闪不闪、进二级页底边导航透不透异色，日志守卫纠正行坐实。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）拼多多首页拖动还在选中态+中间tab界面一直闪（采样）

- 山口真机（2026-12-31 20:39）：拼多多首页每次拖动的时候还在选中态，中间tab的界面还是一直闪，你好好查原因，我记得是因为采样的问题。本地改不推送不发版，版本号不动，不画勾。
- 原因一（拖动选中，代码实证）：拼多多只有实心直取、线框靠通用学图；首页挂载时正是选中格，线框学不到时共用层未选中一套喂的就是当前选中捕获图（refresh 里 lineIconCache 空时 icons 保留当前图），胶囊拖走首页图标还显选中样。改法只拼多多：PddIcons 新增 lineIcon 照实心同一路按未选中字段 bizSetImage/image 直取（官方包 HomeBottomTab 字段），PddSpec 开 lineIconOverride，线框/实心同源同画布，日志记「线框直取 字段=」。
- 原因二（中间闪，采样环）：玻璃采样非拖动每 16ms 无条件把宿主树重画进采样层（IsoOverlay frameTick+paintHost decor draw，canvas 虽裁条带 v.draw 仍整棵遍历），领券 RN 页绘制自激失效整页闪；本家复查环 2026-12-30 日志已排除。冻结一帧方案山口 2026-12-31 20:42 否（不协调）已撤零残留。改法条带采样：共用层默认关钩子 Spec.stripSamplingOnTab/DockLayer.setSamplingIntervalMs，只拼多多格2开，进格采样只递归画与 Dock 条带相交层（条带外 RN 层不遍历不重绘断自激环）、重录降 33ms 玻璃跟滚动，离开恢复整树 16ms，其它家一字不变；PixelCopy 窗口路会把 Dock 自己采进来回授不用。日志「拼多多:玻璃采样条带/恢复」坐实。
- 验证：Java 全量桩编译（jdk21+android.jar，缺 androidx/libxposed 既有错误与本批无关）改动文件零错误、git diff --check 通过、冻结标识零残留。改后没装机真机未验；发版后看首页拖走退不退未选中、中间领券还闪不闪、领券滚动玻璃背后跟不跟、离开恢复，日志线框直取/采样条带行坐实。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）淘宝消息/我的白色底色+首页/购物车黑色底色

- 山口真机（2026-12-31 20:37）：淘宝消息/我的白色底色，首页/购物车黑色底色。只改淘宝分类 TaobaoBaseColor.java+TaobaoSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。叠在同日淘宝首页图标批次上，图标改动一字不动。
- 原因（代码时序，无新日志实证，下一轮日志坐实）：旧路切格后只复查 60 帧，淘宝各页异步建页/滚动时按页写回导航栏色（消息/我的白、首页/购物车黑），复查窗过期后没人压，色带停在 Dock 后面；淘宝没开 keepNavTransparentWhenBarHidden，栏过渡藏着那几帧写回也放行；内容晚建时铺底同样没人补，短列表（购物车/消息）滚动层高不到屏高四分之一旧认层门槛也认不到。
- 改法只淘宝：常驻守卫（decor preDraw+Choreographer 帧回调）每帧只读比对导航栏色、差值才压、绘制前纠正不上屏，每 180 帧补一次全量 apply 认晚建内容铺底；TaobaoSpec 开 keepNavTransparentWhenBarHidden（代价同窗口二级页导航栏也透明，真机验二级页底边）；认滚动层限深 8→16、高度门槛屏高 25%→15%、含 WebView、滚动层底离内容底放宽到两栏高。日志「淘宝:底色守卫纠正第N次 格=…导航栏色清前→清后透明」坐实写回被压。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/TaobaoIcons 桩，淘宝两文件）通过、git diff --check 通过。改后没装机真机未验；发版后看淘宝首页/消息/购物车/我的静止滑动 Dock 后白带黑带还在不在、切格来回蹦不蹦、进二级页底边导航透不透异色，日志守卫纠正行坐实。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）淘宝首页选中态图标弄错+翻列表变另一个图标动画没有

- 山口真机（2026-12-31 20:36）：淘宝的首页选中态图标弄错了，然后首页翻列表的时候会变成另一个图标，有动画。只改淘宝分类 TaobaoEntry.java+TaobaoIcons.java+TaobaoSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。
- 原因：首页前景装扮/动态图生效时原生选中画面是前景层，旧路排除前景只取 mSelectedDrawable 缓存落定图，选中图和原生对不上；翻列表换图是滚动触发不切格，animIcon 返回缓存落定图且没有换图入口通知，动画中间帧没人取，Dock 里没有变化过程。官方包 10.70.30 NavigationTabIndicatorView 有 updateForegroundView/resetGuardianForegroundView/setSelect 换图入口（dex 字符串实证）。
- 改法只淘宝：格0选中图前景可见时取前景当前帧、dynamicFillIcon 每轮重问；animIcon 改 liveFrame 逐帧取前景/mIconView 当前帧不走缓存，animFollowFrames 240；TaobaoEntry 精确钩三个换图入口，宿主换完当帧通知 Dock 逐帧跟随格0。日志「淘宝:首页换图入口=/首页选中图取前景层当前帧/首页换图钩子已挂N个」坐实。
- 验证：桩编译通过、git diff --check 通过（见下）。改后没装机真机未验；发版后看淘宝首页选中图标和原生对不对、翻列表变另一个图标有没有动画过程、回顶变回首页照旧，日志换图入口行坐实哪条路触发。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）联通几个页面最底下内容被 Dock 挡住

- 山口真机（2026-12-31 20:34）：然后几个页面的最底下内容会被 dock 挡住。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。哪几页山口没点名，五格（首页/服务/商城/权益/我的）同口径处理、日志逐格记认到哪层，没认到的格日志明说不冒充。
- 原因：内容 realtabcontent 铺到屏底后各页滚动层底也到屏底，列表最后一项滚到底停在 Dock（64dp 高+8dp 间距+导航区）后面，没有底部留白让它滚到 Dock 上方。
- 改法只联通：每页认最外层滚动层（RecyclerView/ScrollView/ListView/GridView/WebView，宽≥屏宽八成、高≥屏高三成、底进 Dock 带，认到不钻子层防内层重复加），下内边距补到导航区+76dp（最后一项滚到底停 Dock 上沿上方 4dp）、关 clipToPadding 内容照旧从 Dock 后面滚过，内容原生位置不移；原内边距已够不写，原值记账拆除还原；切格复查窗内认、守卫每 30 帧补认晚建列表。日志「中国联通:列表底部留白 格=N 层#id下内边距原→新px」逐格坐实，认不到记「没认到滚动层」。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/DockPrefs 桩，UnicomBaseColor）通过、git diff --check 通过。改后没装机真机未验；发版后看五格逐格滚到底最后一项完整露在 Dock 上方、滑动时内容照旧从 Dock 后面过、切格来回留白不叠加，日志逐格底部留白行坐实哪几页认到。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）联通首页/商城向上箭头恢复原生位相对抬高

- 山口真机（2026-12-31 20:34）：商城和首页都有一个向上的箭头按钮，恢复到原生位置，然后相对抬高。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。
- 原因：内容铺到屏底后，锚在内容底的回顶部箭头跟着沉进 Dock 带，位置不再是原生位；此前联通分类没有箭头处理。官方包 13.3 资源实证箭头 id home_drag_view_back_to_top / bottom_to_top。
- 改法只联通：首页（格0）/商城（格2）绘制前守卫认箭头 id，原 translationY 记账，每轮扣掉我们写过的位移差还原原生位量布局底，再相对抬到钮底停 Dock 上沿上方 4dp（目标扣导航区内边距）；目标由原生位重算，重复调用同值不叠加不漂移；箭头藏着保留缓存一显示当帧抬，离开首页/商城、拆除还原原值；认不到只记日志不猜。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/DockPrefs 桩，UnicomBaseColor）通过、git diff --check 通过。改后没装机真机未验；发版后看首页/商城翻列表箭头出现时钮底在 Dock 上方 4dp、完整可点、切格来回不漂移，日志「中国联通:向上箭头相对抬高 …原生底→…相对抬…px」坐实认到哪颗。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）联通首页定位条跳一下才抬高

- 山口真机（2026-12-31 20:31）：联通首页抬高的那个东西老是会跳一下才抬高。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。
- 原因（代码时序）：定位条异步出现/暂时藏着时旧路走 30 帧搜索冷却，冷却期条在低位上屏，冷却完认到才抬，就是先低一下再跳上去；认过的条藏着也被当没认到丢缓存重搜。
- 改法只联通：进首页头 480 次调用（约头几秒）逐帧认条，条出现那帧绘制前守卫当帧抬高不上屏低位；认过的条藏着保留缓存，一显示当帧抬不重搜；窗口外照旧 30 帧冷却不逐帧全树扫（用户关掉定位条不空转）。
- 验证：桩编译通过、git diff --check 通过（见下）。改后没装机真机未验；发版后看进首页/切回首页定位条首帧就在 Dock 上方不跳、关掉后不再出现。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）QQ图标和文字位置不对

- 山口真机（2026-12-31 20:04）：QQ 怎么还是这样，图标和文字的位置啊。只改 QQ 分类 QqIcons.java+QqSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。
- 量测（主屏截图 qq-pos/qq-main.png vs settings-main.png，证据 qq-pos/qq-vs-settings-measure.jpg）：QQ 图标墨迹 y2509-2558（高约 50px）、文字 y2613-2646、图标底到文字顶空 55px；设置 Dock 图标墨迹 y2518-2579（高约 60px）、文字 y2603-2634、空 24px。QQ 图标中心比设置高约 15px、文字低约 10px、间隔大一倍，字形还小约 10px。日志实证图标层是整格 320x173px（100x54dp）、取图 119x119 墨迹框 [26,4-94,66]，字形顶在图顶、图底空 44%。
- 原因：旧路假设图标层 29dp 方形、按层中心裁 69% 方，实际图标层是整格、字形只在上半，裁框中心对的是格中心不是字形中心；再塞 29dp 显示框，总高 46dp 把文字顶低。图标偏上、文字偏下、间隔大、字形小，四样同源。
- 改法只 QQ：QqIcons.drawLayer 裁框改以落定墨迹为中心、边长=墨迹长边/0.82（字形占框 82%，设置 Dock 约 78%），落定裁框按格缓存（带层尺寸校验）动画帧用同一裁框不逐帧重裁；QqSpec iconDisplayDp 29→24 回标准框，总高 40dp 图标中心/文字顶和设置 Dock 同位，字形显示约 19dp 近原生墨迹约 20dp。缓存键 c69→ink82，日志记显示框=24dp墨迹居中裁82%。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/QqBaseColor 桩，QQ 两文件）通过、git diff --check 通过。改后没装机，真机未验；发版后看 QQ 四格图标中心/文字顶和设置 Dock 对不对齐、图标文字间隔、切格动画字形跳不跳，日志墨迹框应居中（上下空边接近）。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）京东首页翻列表变箭头动画过程没有+逛tab文字有时候消失

- 山口真机（2026-12-31 19:40）：京东首页翻列表的时候图标会变，有一个动画的过程，你看看原生，现在没有。只改京东分类 JdEntry.java+JdIcons.java+JdSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。京东不去底色不动。
- 原因（官方包 16.2.85 拆包实证+代码时序）：翻列表变回顶部箭头是滚动触发不切格，宿主 NavigationIconView.updateIconForHome(entry,label,mode=0) tabType=5 时 palyLottie 把服务端 lottieString 设进图标层本体 playAnimation 播变化过程，mode=1 回顶清 joy 入口走 setClickState 播 home_selected。旧路没有换图入口通知，只等标签显隐/setText 顺带刷新才启动跟帧，刷新没赶上动画那几帧就只剩落定箭头；跟帧兜底一轮见 isAnimating=false 就停，palyLottie 无缓存时 fromJsonString 异步回来才播、动画出画时没人取帧；跟随窗默认 42 帧（120Hz 约 0.35 秒）也跟不完 Lottie 过程。
- 改法只京东：JdEntry 精确钩 updateIconForHome，宿主换完当帧 JdIcons.onHomeDynamicChanged 通知 Dock 逐帧跟随格0（animIcon 逐帧取图标层当前帧，rotationY 翻转过程 2D 近似横向压扁带上）；跟帧兜底改有界续命（joy 入口在场/换图后 3 秒内续跑，见过播放且播完才停）；JdSpec animFollowFrames 42→240（落定连续 12 帧不变照旧早停）。日志「京东:首页换图 mode/tabType/lottieString/静态icon/buttonState/播放中/joy入口」和跟帧开始/停止行坐实哪条路。
- 验证：桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，京东四文件）通过、git diff --check 通过。改后没装机，真机未验；发版后看京东首页翻列表变箭头有没有动画过程、回顶变回首页有没有过程、落定箭头/首页图照旧不残留，日志首页换图行 tabType=5/lottieString=有能坐实服务端动图下发，tabType 不是 5 或 lottieString 无则原生本就只有静态图、日志明说不冒充。
- 逛 tab 文字有时候消失（山口追加 2026-12-31 19:40）：原因拆包+代码实证——宿主 NavigationIconView.tabText4Guide 在大图标等状态把逛格标签层 setVisibility(GONE) 藏起来（文字还在层里）；旧 JdSpec.cellLabel 兜底 hasText 不查可见性，见字就返回 null 不补，共用读法只认可见文字读成空，Dock 逛格文字就没了，格内角标纯数字文字同理误判有字。改法只京东 JdSpec：兜底判据和共用读法同口径（祖先链全可见、非纯数字、限深 6），可见标签读得到用原生读法，藏了/空了/只剩角标数字补实测名「逛」。桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，京东四文件）通过、git diff --check 通过；改后没装机真机未验，发版后看逛格文字还消不消失、切格来回文字照旧，日志格1标签=逛坐实。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）闲鱼消息导航栏底色还在+同城慢一拍

- 山口真机 0.2.218（2026-12-31 19:38）：闲鱼消息界面导航栏底色还是在，同城会慢一拍。只改闲鱼分类 XianyuBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。无新日志实证，原因代码时序推断、日志下一轮坐实。
- 消息原因（代码推断）：消息页 Flutter 页静止时 decor 不重绘，常驻守卫挂 decor preDraw 不跑；复查窗 720 帧过期后 Flutter 写回导航栏色没人压，白色停在画面。改法：守卫加 Choreographer 帧回调每 vsync 跑（不靠重绘），preDraw 照旧，拆除摘回调。
- 同城慢一拍原因（代码推断）：复查廉价帧只有消息格压导航栏色，同城等全量帧（60/45/30/15/1）才压，两全量帧间写回白色停最多 15 帧；且守卫门控认外壳显示，过渡外壳藏着整守卫放行。改法：全格廉价帧都压导航栏色；守卫导航压色不走外壳门控（外壳/图层清理仍只主界面，二级页原生栏原样；二级页导航透明是 keepNavTransparentWhenBarHidden 已接受代价），纠正日志加主界面显示=坐实门控。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，XianyuBaseColor）通过、git diff --check 通过。改后没装机，真机未验；发版后看消息停留/滑动导航白带还在不在、同城切进去白带还慢不慢、二级页底边，日志「底色守卫纠正…格=3/1 主界面显示=…导航栏色清前→清后透明」坐实。

## 未发版（叠在 0.2.218 之上，版本号仍 0.2.218/418，真机未验）小红书顶栏透+Dock原生图标影子+顶栏按钮没反应

- ✓ 小红书底色去净画勾（山口 2026-12-31 19:35 真机确认「小红书底色去除了」，0.2.218）：生效代码 XhsBaseColor.findScrollLayers 搜根放宽到原生栏祖父层（不进 decor）、限深 24、预算 8000 认到 DrawerLayout/ViewPager 里真列表，全链 extendScrollToBottom/stretchAncestors 伸屏底，日志画面底带量最内层有效底到屏底。整家不画勾，顶栏透和图标影子见下。
- 山口补充（2026-12-31 19:35）：底色去除但是顶栏透过去了；Dock 好像有原生图标影子。只改小红书分类 XhsBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动。
- 顶栏透原因（代码实证）：旧 openClip 把祖先 clipChildren/clipToPadding 两边全关，0.2.218 铺底放宽认到真列表后祖先链一路开到顶，滚动条目能画进顶栏/状态栏底下透出来。改法：openClipBottom 只放底部——clipToPadding 关让条目填底部条带，clipBounds 顶边钉原上内边距、底边放到屏底，顶部照原生裁；有效底/守卫脏判改认 clipBounds 实际底边；原 clipBounds 记账拆除还原。
- 图标影子原因（代码实证）：原生栏只压 alpha=0，栏和格子 elevation 投影不随 alpha 没，内容铺到 Dock 后面后影子透过玻璃看得见，子层 alpha 被宿主写回图标本身也会透。改法只小红书：apply 时栏+全部子层 alpha/elevation/translationZ 全压 0（hideNativeIcons），原值记账拆除还原，日志记层数；取图抓帧临时抬 alpha 再还原到 0 不受影响，显隐/点击转发不碰。
- 顶栏按钮没反应（山口 2026-12-31 19:37 追加，菜单/搜索等）：层级实测 hb217-check/xhs-ui.xml 顶部整宽 [0,0][1280,260] 可点层压顶栏，真层级挂进抽屉内容层后整屏玻璃覆盖层在顶栏上面吃按下，Dock 以下内容点按正常、只顶栏那截死。改法点到点小红书：Spec 默认钩子 passTouchOutsideDock（默认关其它家不变）只小红书开，IsoOverlay dispatchTouchEvent 只接 Dock 矩形（外扩 24dp）内按下、矩形外按下直接 return false 放行给下面宿主层，拖动中途移出矩形不中断；DockLayer 默认空实现兜底渲染器不变，IsoDock 反射透传。日志「Dock外触摸穿透开」坐实开关。
- 验证：DockLayer 桩编译（jdk21+android.jar）通过、git diff --check（本批五文件）通过。改后没装机，真机未验；发版后看小红书顶栏/状态栏还透不透、顶栏菜单/搜索按钮点不点得动、Dock 里原生图标影子还在不在、底色白带别回来、菜单层级照旧、Dock 点格拖动照旧，日志「原生栏图标藏净 层数=…」「Dock外触摸穿透开」坐实。

## 0.2.218（2026-12-31 山口批准发版自己检查，真机未验）小红书白色底色+闲鱼导航栏白色底色

- 山口批准（2026-12-31 19:03）：发，我自己检查。版本 0.2.218 / versionCode 418，叠在 0.2.217 之上直推 main。不自测不装机，山口自己检查，不画勾。
- 本批：小红书白色底色认层放宽铺真列表+日志量画面底带；闲鱼首页/同城/消息导航栏白色底色常驻压透明+日志清前清后。细节见下方两节。

## 未发版（叠在 0.2.217 之上，版本号仍 0.2.217/417，真机未验）闲鱼首页/同城/消息导航栏白色底色

- 山口主屏 0.2.217 报告（2026-12-31 12:10）：闲鱼首页、同城、消息都会出现导航栏白色底色。只改闲鱼分类 XianyuSpec.java+XianyuBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。hb217-check/xianyu-log.txt 里没有闲鱼行（是小红书日志），本轮无闲鱼日志实证，如实记。
- 证据（截图像素）：hb217-check 静止帧底部 32 缩放行（约导航区高）两侧纯白占比首页 65%、同城 97%、消息 92%，我的 45%；滑动帧首页/同城内容色铺到屏底（白占比 0%/16%），消息滑动仍 95% 白。白带只在导航区那截、内容本身能铺底，不是铺底没铺。
- 原因（代码实证）：常驻守卫在，但两道门把白色导航栏色放过去——①守卫门控认原生栏可见，切格/滑动过渡原生栏短暂藏着那几帧守卫直接放行，宿主写回的白色导航栏色停在画面上；②闲鱼没开 keepNavTransparentWhenBarHidden，共用层重压和写回拦截在栏藏时直接返回不压，守卫调重压也压不掉，日志还只报清前色冒充纠正。守卫挂死 decor 观察者/窗口换了也不重挂。
- 改法只闲鱼：XianyuSpec 开 keepNavTransparentWhenBarHidden（同小红书/陌陌/支付宝/拼多多口径，Dock 活着期间宿主写导航栏色一律改透明；代价同窗口二级页导航栏也会透明，真机验二级页底边）；守卫门控改认外壳显示（外壳藏着才是二级页放行，外壳没认到才看原生栏）；压色先走共用重压、量清后还脏本家直压导航栏色/分隔线/对比度三项，日志报清前→清后实测和走的路，压不掉明说；切格验守卫观察者活没活、死了重挂，窗口 decor 对不上重新解窗口。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，闲鱼三文件）通过、git diff --check（闲鱼目录）通过。改后没装机，真机未验；发版后看闲鱼首页/同城/消息静止和滑动导航区白带还在不在、切格来回蹦不蹦、进二级页底边导航栏透不透异色，日志「底色守卫纠正…导航栏色清前0xffffffff→清后透明 路=…」能坐实写回被压。

## 未发版（叠在 0.2.217 之上，版本号仍 0.2.217/417，真机未验）小红书白色底色

- 山口主屏 0.2.217 报告（2026-12-31 12:06）：小红书有白色底色；Muse 自测只看深带漏了白带。只改小红书分类 XhsBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。
- 原因（截图像素+层级+日志实证）：hb217-check 底部像素页面底 #fafafa、最底 146px 纯白 #ffffff；层级实测真内容 ViewPager/RecyclerView 底停 2626、屏底 2772，差 146px 露的是整屏 IndexView 白底 0xffffffff；日志 22/22「铺底=没认到内层滚动层和内容层」——认层只搜原生栏父层 ConstraintLayout 子树，真列表在 DrawerLayout/ViewPager 里深度约 20 不在搜根内、限深 16 也够不着，从没铺过。共用层真话行拿整屏壳量「露出底条=0px」和画面白带对不上。
- 改法只小红书：认层搜根放宽到原生栏祖父层（不进 decor）、限深 16→24、预算 4000→8000；日志底色复查行加「画面底带=Npx(最内层有效底到屏底,白带同量)/没量到(认层失败,不报干净)」，判定照旧认最内层有效底+导航实测，认不到仍警告不报干净。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，XhsBaseColor）通过、git diff --check 通过。改后没装机，真机未验；发版后看小红书每格 Dock 两边和下面白带还在不在、滑动切格白带蹦不蹦，日志「铺底=全链…画面底带=0px」能坐实认到真列表铺满。

## 0.2.217（2026-12-31 山口批准发下一版自己安装主屏自测小红书，真机自测待发版后）小红书冷启动开屏广告后 Dock 不见原生栏露着

- 证据：0.2.216 主屏自测 workspace/your_files/hb216-check/xhs-bottom.jpg 及 xhs-*.png——冷启动开屏广告（向上滑动解锁）上滑退掉后首页/市集/消息原生栏露着 Dock 不见，我页 Dock 出现，回首页 Dock 在。只改小红书分类 XhsSpec.java+共用层必要嵌套分支 UnifiedDock.java（Spec 默认钩子 mountVerifyFrames/retryMountAfterFail，其它家默认 90 帧/不重试行为不变）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。没打开陌陌/微信/先锋/电信。
- 主屏复测（电脑中转 adb 192.168.11.104:34325，独立 adb 服务端口 5038 防其它任务 adb 杀服务掉线）：无开屏广告冷启动 4 秒首页 Dock 正常挂上（证据 hb216-check/xhs-retest-cold4-bottom.jpg，层级里 Dock 五格标签在、日志原生栏 alpha=0/IsoOverlay 1280x2772 在内容树，hb216-check/xhs-retest-log.txt）；复测中途主屏锁屏（指纹锁），广告路径逐格没能复完，如实记，未装机验改后。
- 原因（实证+代码推断分开）：实证是广告路径才坏、无广告冷启动好；代码上原生栏露着+Dock 不见只有挂载验真失败拆除恢复原生栏这一条路（hideNativeBar 已压 alpha=0 且 alpha 写回被拦，Dock 活着时原生栏露不出来），而验真窗只有 90 帧、失败拆除后原生栏还 attach 着没人再触发重挂，要等切到我页原生栏重挂才出现，与画面时序对上。验真具体卡哪项（格子/图标/几何/父层）那轮没抓日志、未坐实，不冒充；本批重试日志每次记失败原因，下一轮能坐实。
- 改法只小红书：XhsSpec 开 followBarAncestors（显隐连父层跟，祖先藏/显也同步 Dock 并重启验真）、mountVerifyFrames 90→300 帧、retryMountAfterFail（验真失败恢复原生栏后隔 800ms 有界重试重挂最多 10 次，栏 detach/已挂上/认不出栏停，栏藏着不耗次数等显示最多约 60 秒）；共用层只加两个 Spec 默认钩子和重试分支，藏栏时验真链隔 500ms 再验不断链（只重试的家，其它家照旧）。菜单真层级/底色/图标/采样一字不动。
- 验证：桩编译（jdk21+android.jar+Glass/DockPrefs/DockLayer/IsoDock/FallbackDock/Hooks/BgWriteHook/Reload/Evidence 桩，UnifiedDock+小红书四文件）通过、git diff --check（两文件）通过。本地不能完整编译，CI 才是完整构建。改后没装机，真机未验，不画勾；批准发版后验小红书冷启动（有开屏广告时上滑退掉、等久一点）首页 Dock 在不在、逐格市集/消息/我/回首页 Dock 都在不在、菜单开合层级照不照旧，日志「统一Dock挂载失败，原因=…/重试第N次/重试第N次挂上」能坐实卡哪项和重试有没有跑。

## 0.2.216（2026-12-31 山口批准发版自己来弄，真机自测待发版后）联通/小红书/贴吧/陌陌四家

- 山口批准（2026-12-31 05:10）：现在发版，你自己来弄。版本 0.2.216 / versionCode 416，叠在 0.2.215 之上直推 main。
- 本批：联通定位条扣导航区+导航栏常驻守卫；小红书采样嵌套递归+底色缓存重认/负边距转显式高度+常驻守卫；贴吧动图弹跳重播+导航守卫；陌陌悬浮重算防双抬+导航透明。细节见下方四节。
- 发版后 Muse 自己安装、划掉后台、主屏自测联通/小红书/贴吧每 tab 静止+滑动，再随机轮换 2 家其它宿主（除腾讯先锋/陌陌/微信/电信，陌陌不打开）；自测不自画勾。

## 未发版（叠在 0.2.215 之上，版本号仍 0.2.215/415，真机未验）联通定位条抬不够高+导航栏底色还出现

- 山口真机 0.2.215（2026-12-31 04:49-04:50）：联通首页定位条抬的不够高，导航栏底色还出现了；追加导航栏底色偶尔蹦出来。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动，不画勾。
- 定位条原因（虚拟屏逐格静止+滑动录像+主屏导航区实测）：虚拟屏没导航区条底停 Dock 上方 4dp 画面对；主屏 Dock 坐在导航区上方，dumpsys 实测导航区高 65px，旧目标没扣导航区、条底落在 Dock 里面差约 52px，就是抬不够高。改法：目标底扣 decor 导航区内边距（getRootWindowInsets navigationBars），虚拟屏为 0 行为不变，日志抬高行加 navInset。
- 导航栏底色原因（代码实证）：复查窗只有切格后 60 帧，窗过期后宿主异步/滑动写回导航栏色没人压（共用层拦截钩 Window 抽象方法挂不上），底色偶尔蹦出来。改法：原定位条绘制前守卫扩常驻守卫，每帧绘制前重压导航栏透明（只读比对差值才写、绘制前纠正不上屏），原生栏藏着二级页共用层直接返回不碰。
- 验证：虚拟屏逐格静止+滑动验改前画面（证据 workspace/your_files/unicom-check2/contact.jpg，五格 Dock 在、定位条虚拟屏位置对、底色带没冒）；主屏联通启动失败截到 Muse、无主屏证据如实记。桩编译（jdk21+android.jar+Glass/DockPrefs/UnifiedDock 桩，UnicomBaseColor）通过、git diff --check 通过。改后没装机，真机未验；发版后验首页定位条整条在 Dock 上方 4dp、每格滑动切格导航栏底色还蹦不蹦，日志「首页定位条抬高…navInset=65」能坐实。

## 未发版（叠在 0.2.215 之上，版本号仍 0.2.215/415，真机未验）小红书初进Dock不见+消息/我整片底色+导航行两侧底色

- 山口主屏证据（2026-12-31，workspace/your_files/main-check/main-xhs-contact.jpg 及 main-xhs-*.png）：首页/市集初进 Dock 不见，消息/我 Dock 在但后面整片 #19191f 底色、内容没铺，首页回切 Dock 出现但采样透内容，导航行两侧 #19191f。只改小红书分类 XhsBaseColor.java+XhsSpec.java+共用层采样嵌套分支 UnifiedDock.java（paintSkipping，见下影响面）+STATUS.md，本地改不推送不发版，版本号不动，不画勾。
- 原因一（Dock 不见+采样透，代码审计嫌疑待真机坐实）：Dock 真层级挂进内容树后，采样 paintHost 每 16ms 在 Dock 自己绘制中途 setVisibility(INVISIBLE) 藏 Dock/挡板、画完恢复，首页/市集信息流忙时 Dock 整条不见、回切才出现，采样还可能录到空层玻璃就透内容。改法共用层只动嵌套分支：paintSkipping 递归跳过 Dock/挡板不改任何层 visibility，排除层不在子树里整棵 draw 照旧（直挂 decor 的其它家路径不变，Muse 公开 paintHost 同口径），排除层祖先才手动逐子层画背景/前景/alpha/clip/滚动/平移。残留：祖先自定义 drawChild 装饰（DrawerLayout scrim/阴影）手动路画不出来，菜单打开采样少一层压暗，Dock 本就被菜单盖住，真机看菜单开合采样亮度。
- 原因二（消息/我整片底色，代码实证）：认层缓存一锤定音——初进页没建好认到过渡层/页根兜底就缓存，真列表晚建出来整格不重认；缓存剩一层也接着用缺层不补；判定只量内层底边，祖先 clip 裁着也报露出 0。改法只小红书：缓存任一层失效（不显示/宽高不够/横向没回正/底差超栏高 2.5 倍）整组重认，复查窗第 60/180 帧和守卫每 240 绘制帧强制重认换层（日志记重认换层旧->新），认层排除含原生栏的整屏壳、横向回正收紧到四分之一屏宽、限深 14->16 预算 3000->4000 够 RN 树；判定改有效底（内层 clipToPadding 和祖先 clip 裁掉的截都算露出），导航栏量不到不报透明、压后实测再量。
- 原因三（导航行两侧底色，代码实证）：负边距半生效触发不了显式高度——旧版每帧 wantMargin=原边距-当前底差重算，边距生效一半底差变小、wantMargin 变松把边距写回去底边来回弹，显式高度兜底在 else 分支永远进不去，就剩导航行那截 #19191f。改法只小红书：边距只单调往负推、推够剩余底差等布局不松手，底边 8 帧没进展判半生效/被忽略转显式高度（边距还原防双伸、偏置压 0 保顶边、日志记转显式高度层/底差），显式高度和 RN 根层半生效卡住再加一截封顶屏高+一栏高，内容兜底下内边距只增不减。
- 原因四（复查只切格跑+导航偶尔蹦）：复查窗外页晚建/宿主写回 clip/导航栏色没人补；小红书没开 keepNavTransparentWhenBarHidden，过渡栏短暂隐藏那几帧宿主写回导航栏色停在画面上。改法只小红书：常驻绘制前守卫（decor preDraw，只在原生栏显示的主界面守、二级页栏藏着放行，每帧只读比对导航栏色和铺底有效底、差值才补 apply 节流、纠正计数记日志，拆除摘守卫还原记账）；XhsSpec 开 keepNavTransparentWhenBarHidden（同陌陌/支付宝/拼多多口径），Dock 活着期间宿主写导航栏色一律改透明，二级页同窗口导航栏也会透明要真机验底边别露异色。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，小红书四文件）通过、JDK 解析器查 UnifiedDock+XhsBaseColor+XhsSpec 语法通过、括号平衡、无行尾空格、git diff --check（小红书目录+UnifiedDock）通过。本地不能完整编译，CI 才是完整构建。改后没装机，真机未验，不画勾；批准发版后看小红书：冷启动首页/市集初进 Dock 在不在、消息/我 Dock 后内容铺满没整片 #19191f、回切首页玻璃采样透不透、导航行两侧底色还在不在、菜单开合 Dock 层级和采样亮度、进二级页底边导航栏透不透异色，日志「底色守卫补铺/压回导航栏色」「负边距半生效转显式高度」「底色复查…有效底=…有效露出=0px」能坐实认层和补铺。共用层影响面：采样递归只在排除层嵌在内容树时走手动路（现只有小红书真层级挂载），其它家 Dock 直挂 decor 整棵 draw 路径不变；新增 Matrix import 一行。

## 未发版（叠在 0.2.215 之上，版本号仍 0.2.215/415，真机未验）贴吧动图重播+导航栏底色偶尔蹦

- 山口主屏证据 workspace/your_files/main-check/main-tieba-contact.jpg：贴吧 Dock 各格都在、消息页「管理」已抬到 Dock 上方，本批不是 Dock 缺格/管理被挡。审计结论：动图取帧链通，平时弱弹跳 scale/alpha 0.8→1、300ms 被胶囊滑动盖住看不见；导航栏底色偶尔蹦。只改贴吧分类 TiebaIcons.java+TiebaSpec.java+TiebaBaseColor.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动。贴吧底色去净既有画勾照旧，本批两处不画勾。
- 原因一（动图看不见）：平时动态图标时段外没有 WebP，静态层 e 只有 0.8→1、300ms 弱弹跳，取帧逐帧进了 Dock，但正好在胶囊滑向该格的时段里被盖住、幅度又弱，画面等于没动画。改法只贴吧分类：静态层 e 这条路逐帧记录原生 scaleX/scaleY/alpha 曲线，前 180ms 照旧直画原生当帧（帧帧在变，共用跟随不早停），180ms 起按记录曲线拉伸到 480ms 重播一遍（起始+660ms 落定，胶囊已滑到位，这遍看得见），幅度照记录到的原生最小 scale 不放大、不编曲线；没记录到真弹跳（最小 scale 没下过 0.97）不重播不冒充；换格/间隔超 900ms/原生 scale 陡降（重复点同格）重新记录。WebP/Lottie/动态图 f 直画路一字不动，动态时段照旧播真动图。日志「动画弹跳重播」记样本数/原生最小 scale/延时/拉伸，下一轮能坐实记录到多大幅度、重播有没有跑。
- 原因二（导航栏偶尔蹦）：底色复查窗只有 60/240 帧，窗过期后宿主异步写回导航栏色/分隔线/对比度没人压（共用层写回拦截钩 Window 抽象方法没挂上，既有实证），底色蹦出来停到下次切格才压掉。改法只贴吧分类：原管理按钮绘制前守卫扩成绘制前守卫，每帧绘制前只读比对导航栏色/分隔线/对比度三项、差值才写、绘制前纠正当帧不蹦；只在原生栏可见（Dock 正显示）时守，栏藏着的二级页直接放行不碰宿主导航栏，没开 keepNavTransparentWhenBarHidden 免得同窗口二级页导航栏被压透明。压法先走共用层重压（原色记账在它那里），重压后还脏才本家直接压三项；日志「导航栏守卫纠正第N次」记清前→清后实测和走的哪条路，首次+每 20 次。
- 残留明说：重播是原生弹跳之后再播一遍记录曲线，总时长约 660ms，真机若觉得双弹/太长再调延时和拉伸；本家直接压那条路共用层原色记账可能旧一档，进二级页导航栏色要真机验；WebP 动态时段本批没动也还没真机验到。
- 验证：桩编译（jdk21+android.jar+Glass/DockPrefs/UnifiedDock 桩，贴吧四文件）通过、git diff --check（贴吧目录）通过、括号平衡、无行尾空格。本地不能完整编译，CI 才是完整构建。改后没装机，真机未验，不画勾；批准发版后看贴吧：点每格胶囊滑到位后图标还弹不弹一遍（幅度照原生弱弹跳）、每格停留久一点/滚动回来导航栏底色还蹦不蹦、进二级页导航栏是不是原生色，日志「动画弹跳重播」「导航栏守卫纠正」行能坐实。

## 未发版（叠在 0.2.215 之上，版本号仍 0.2.215/415，真机未验）陌陌直播悬浮没了+小宇宙悬浮太高+导航栏底色偶尔蹦

- 山口主屏 0.2.215 报告（2026-12-31 04:53-04:54）：陌陌直播 tab 右下悬浮内容没了、小宇宙右下悬浮太高；追加导航栏底色偶尔蹦出来（未指明哪家，陌陌一并查）。只改陌陌分类 MomoBaseColor.java+MomoSpec.java+STATUS.md，本地改不推送不发版，版本号不动，共用层不动，不画勾。虚拟屏操作已按山口要求暂停（主屏检查山口来，避免冲突）；暂停前录到的一段虚拟屏只量到首页格（首页橙色悬浮底约 2517、Dock 上沿 2538、目标底 2525，没被抬，位置对），直播/消息/小宇宙位置量的是上一批 0.2.214 虚拟屏帧（直播粉条底 2522、小宇宙蓝钮底 2468 比容器底内缩约 54px、消息紫条底约贴 Dock 上沿），证据图 workspace/your_files/momo215-float/float-measure.jpg。四格主屏实测待山口主屏检查/日志，改后没装机。
- 原因（代码审计，旧版悬浮逻辑五处缺陷）：①只抬不降——共享悬浮层切格后旧 translationY 还在，本格原生位置本来对的也被上一格抬量顶高，小宇宙太高与此对上；②抬完下一轮认层门不成立就钻进悬浮子层再认一层，祖先/子层双抬；③认到外层容器按容器底抬，可见内容底内缩一截（小宇宙蓝钮内缩约 54px）就多抬内缩量；④认层门底边不许越过屏底+2，铺底把悬浮所在壳伸到屏底后底锚悬浮被带到屏底以下就认不到、整条留在 Dock/导航区后面，直播没了与此对上（候选路，待主屏日志「悬浮=没认到/认到哪层」坐实）；⑤translationY 抬出父层 bounds 时父层 clipChildren 把悬浮裁掉。上一批扣导航区本身口径没错（目标底=屏底-导航区-76dp=Dock 上沿上方 4dp），错在上面五处叠加。
- 改法只陌陌分类：每轮按原 translationY 重算目标，不需要抬就降回原位、切格藏起/换层还原销账；已记账层整层认不钻子层、含记账层的祖先不认，防双抬；按主导子层可见底算抬量，内缩透明截不算；认层底边放宽到屏底+导航区+76dp、顶边还在屏内才认（藏屏下引导层顶在屏外仍不认）；只打开真会裁到抬后矩形的祖先 clip（记账拆除还原）；目标底与共用 Dock 几何同口径（可见底与屏底扣导航区取小再扣 76dp）防双扣漏扣；底色复查日志加「悬浮=层 可见底->目标底/没认到」，下一轮日志能判直播认到哪层。
- 导航栏底色偶尔蹦（陌陌审计）：本家守卫每帧绘制前试压导航栏色，但共用层压色和写回拦截在原生栏藏着时直接返回不压，滑动/切格过渡栏短暂隐藏那几帧宿主写回的色停在画面上、栏回来才压掉。改法只陌陌 MomoSpec 开 keepNavTransparentWhenBarHidden（同拼多多/支付宝口径，其它家默认关不变），Dock 活着期间宿主写导航栏色一律改透明。二级页原生栏藏着时导航栏也透明，真机要验二级页底边别露异色。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，陌陌四文件）通过、git diff --check（陌陌目录）通过、括号平衡、无行尾空格。本地不能完整编译，CI 才是完整构建。改后没装机，真机未验，不画勾；批准发版后看陌陌四格右下悬浮整条都在 Dock 上方约 4dp（首页橙条/直播粉条/消息紫条/小宇宙蓝钮，切格来回位置不漂、不越切越高）、每格滑动和切格时导航栏底色还蹦不蹦、进二级页底边导航栏透不透异色，日志「右下悬浮抬高/降回原位」和底色复查行「悬浮=」能坐实认层和抬量。

## 0.2.215（2026-12-31 山口批准发版，真机未验）贴吧两处+小红书菜单底色+联通两处+陌陌三处

- 山口批准（2026-12-31 03:50）：发，连之前的。版本 0.2.215 / versionCode 415，叠在 0.2.214 之上直推 main。真机未验，不画勾。
- 本批：贴吧消息页管理按钮抬高+进吧底色慢一拍；小红书菜单真层级+底色全链铺底；联通首页定位条抬高+玻璃深灰跟页面；陌陌首页/更多大块底色+小宇宙导航栏底色不及时+右下悬浮被盖。细节见下方各未发版节。

## 未发版（叠在 0.2.214 之上，版本号仍 0.2.214/414，真机未验）陌陌首页/更多大块底色+小宇宙导航栏底色不及时+右下悬浮被盖

- 山口主屏截图（2026-12-31 03:10-03:38）：陌陌首页这么大一块底色、更多界面也是、小宇宙导航栏底色去除不及时、右下悬浮按钮被 Dock 盖，批准改。只改陌陌分类 MomoBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动，不画勾。
- 原因一（首页/更多大块底色，虚拟屏层级实测 1280x2772）：首页外层 LuaRecyclerView 底已到屏底 2772、真列表内层 MLSRecyclerView 底停原生栏上沿 2587，旧认法把整页量级内层当卡片内层列表丢掉、只铺外层，条目被内层裁在栏上沿，Dock 两边和下面露衬底白，就是大块底色；虚拟屏每格静止+滑动帧同画面（证据 workspace/your_files/momo-check3/），不是虚拟屏没导航区造成的假象。改法只陌陌：内层本身整页量级（高≥半屏宽≥85%）不丢、铺内层（负边距/定高伸屏底+内边距让开），卡片小列表照旧丢；祖先 clipChildren/clipBounds 被宿主写回时守卫当帧绘制前重开，不等 postOnAnimation。更多页同路（Lua 列表嵌套/短页），末项让开量改全格 76dp+导航区。
- 原因二（右下悬浮被盖，主屏/虚拟屏差实证）：悬浮层 MillionFloatView 实测 771,2376-1231,2522，虚拟屏没导航区目标底=屏底-76dp 刚好在 Dock 上方；主屏 Dock 坐在导航区上方，旧目标底没扣导航区内边距、落在 Dock 里面，抬了还被盖一截。改法：悬浮目标底和认层门、末项让开量都扣 decor 导航区内边距（getRootWindowInsets navigationBars），虚拟屏为 0 行为不变。
- 原因三（小宇宙导航栏底色不及时，代码实证）：守卫压导航栏色压不掉（切格过渡栏短暂隐藏、共用层不压）旧版退避 60 帧，栏回来后底色还停约半秒才压。改法：不退避，每帧绘制前试压、压成透明停，二级页栏藏着共用层直接返回开销小，计数仍验真。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，MomoBaseColor）通过、括号平衡、无行尾空格、git diff --check（陌陌目录）通过。虚拟屏逐格静止+滑动验的是改前 0.2.214 画面（首页/更多白底、悬浮位置，证据 workspace/your_files/momo-check3/）；改后代码没装机，主屏导航区虚拟屏复现不了，改后真机未验，不画勾。本地不能完整编译，CI 才是完整构建。发版后验：首页/更多 Dock 两边和下面内容铺满没大块白底、滑动时底色不冒、滚到底末项在 Dock 上方；小宇宙切进去导航栏底色当帧没、不停半秒；四格右下悬浮整条在 Dock 上方不被盖；日志底色复查行铺底滚动层是内层 MLSRecyclerView@屏底、守卫压回导航栏色行能坐实。

## 未发版（叠在 0.2.214 之上，版本号仍 0.2.214/414，真机未验）联通首页定位条抬高+玻璃深灰

- 山口批准（2026-12-31 02:28）：联通两处改。只改联通分类 UnicomSpec.java+UnicomBaseColor.java+共用层必要钩子 UnifiedDock.java（dockAppearance，默认 0 跟随系统其它家不变）+STATUS.md，本地改未推送未发版，版本号不动，不画勾。
- 定位条原因（虚拟屏层级实测 1280x2772）：首页底部黑色条是 LinearLayout #main_bottom_city_view[32,2648][1248,2772]，子层定位文字 #home_city_text「定位显示您在开封」+切换 #home_switcity_text+关闭 #home_cancel_text，整条底贴屏底压进 Dock 带，Dock 横在上面盖住中间只剩两头。改法只联通：按 id+子层（定位文字和关闭都在）+整宽+高 24~64dp+底压进 Dock 带认层，translationY 抬到条底停 Dock 上沿上方 4dp，触摸跟随不动布局；绘制前守卫只在首页守（定位条异步出现/宿主重建当帧补抬、已对位只读不写、认层搜索 30 帧冷却不逐帧全树扫），离开首页/拆除还原原 translationY（宿主改过的不抢）；认不到只在复查行记「定位条=没认到(可能已关闭)」不假警告（用户点关闭后本来就没有），抬高记日志「首页定位条抬高」层名/底边变化/抬量。
- 玻璃深灰原因（虚拟屏逐 tab+系统实测）：采样没采错——五页内容都是浅色且铺到 Dock 后面；错在容器深浅跟页面不一致。系统深色生效（dumpsys uimode mComputedNightMode=true、mCurUiMode=0x21，夜间自动），联通五页仍浅色、原生栏浅色，玻璃按系统 uiMode 走深色容器色 0xFF121212 alpha0.4，压在浅色采样上混成均匀深灰（约 #9A9A9A），未选中灰字黑图标压上去对比低看不清，选中红字红图标清楚。改法：共用层 Spec.dockAppearance 钩子（0 跟随系统默认/1 浅/2 深），联通页面恒浅色定 1 跟页面，图标缓存深浅口径同走 effectiveDark；其它家默认 0 行为不变，Dock 几何/拖动/采样口径全家统一不变。
- 验证：桩编译（jdk21+android.jar+Glass/DockPrefs/UnifiedDock/UnicomIcons 桩，UnicomSpec+UnicomBaseColor）通过、括号平衡、无行尾空格。虚拟屏逐 tab 验的是改前 0.2.214 画面（五页浅色 Dock 深灰、首页定位条被盖，证据图 workspace/your_files/unicom-check/）；改后代码没装机，真机未验，不画勾。本地不能完整编译，CI 才是完整构建。发版后验：首页定位条整条在 Dock 上方 4dp、切换/关闭点得开、切走再回来位置不漂、点关闭后不再出现；五页 Dock 玻璃浅色、未选中图标文字看得清、选中照常红；日志「首页定位条抬高」和底色复查行定位条=能坐实。

## 未发版（叠在 0.2.214 之上，版本号仍 0.2.214/414，真机未验）小红书菜单真层级+底色全链铺底

- 山口批准（2026-12-31 02:05）：菜单层级真层级 Dock 塞进原生栏父层；追加底色也修。只改小红书分类 XhsSpec.java+XhsBaseColor.java+共用层必要钩子 UnifiedDock.java（dockParent，默认 null 其它家不变）+STATUS.md，本地改未推送未发版，版本号不动，不画勾。
- 菜单原因（虚拟屏实测 0.2.214）：我的页菜单打开 Dock 整条压菜单、盖住菜单底排图标，旧裁剪守卫（clipBounds+压暗）画面没生效。改法：共用层 Spec.dockParent 钩子，小红书返回 IndexView(DrawerLayout) 抽屉的内容子层，Dock+挡板挂进去，菜单滑动自然盖住、未盖右边照常在、变暗是原生 scrim；采样 paintHost 深排除（Dock 嵌内容树时采样前藏 Dock 层/挡板、画完恢复，防递归采样自己）；旧裁剪守卫整套删除。挂载日志记父层名/尺寸，认不到退回 decor 并警告。
- 底色原因（审计官方包 9.60.1+虚拟屏像素）：条带是 IndexView 整屏底色 r_pa_night #19191f 露出，内容停在距底 45dp Guideline/栏上沿（首页 ExploreScrollableViewPager marginBottom 45dp），不是独立色带。旧铺底认最高滚动层（外层整屏 gap=0 只关自己 clip），内层列表/留位祖先没被碰；stretchAncestors 显式高度兜底要求 lp.height>=0，match_parent 留位层永远进不去；判定拿整屏壳露出 0px 报干净是假话。改法只小红书：全链认层（全部竖向滚动层最深在前、不再剪枝下降），每层伸屏底+关 clipToPadding，祖先链全走+开 clip，祖先显式高度兜底补 height<0 分支（边距还原防双伸、偏置压 0）；RN 页伸 RN 根层推 JS 留位出屏；整宽矮缝线叶子压透明；判定只认最内层有效底差，日志记全链每层底边。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock/XhsIcons 桩，XhsSpec+XhsBaseColor）通过。虚拟屏验的是改前 0.2.214 画面（菜单压、44dp 条带，证据图 workspace/your_files/xhs-check/）；改后代码没装机，菜单开/关和五格底色真机未验，不画勾。本地不能完整编译，CI 才是完整构建。发版后验：我的页菜单打开 Dock 被菜单盖住、右边未盖部分在且变暗、关上恢复、Dock 点按拖动照常；五格 Dock 后内容铺满横线消失、滚到底末项停位照原生；日志「Dock真层级挂载 父层=」「底色复查…铺底=全链…有效露出=0px」能坐实。共用层 dockParent 影响面：默认 null 其它家挂载路径不变，挡板布局参数 FrameLayout 改 MarginLayoutParams（decor 是 FrameLayout 兼容），采样深排除只在 Dock 父层非 decor 时触发。

## 未发版（叠在 0.2.214 之上，版本号仍 0.2.214/414，真机未验）贴吧消息页管理按钮抬高+进吧底色慢一拍

- 山口真机 0.2.214（2026-12-31 01:23-01:27）：消息界面左下角「管理」被 Dock 挡住、要抬高；进吧界面底色慢一拍。只改贴吧分类 TiebaBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。贴吧底色去净既有画勾照旧，本批两处不画勾。
- 虚拟屏逐 tab 检查（电脑中转 adb、scrcpy 虚拟屏 --no-audio、input -d 点格，当前装的 0.2.214）：首页/进吧/消息/我的 Dock 都在、内容铺 Dock 后面；消息页「管理」文字整行压在 Dock 带里；进吧第二次进切换当帧条带就是内容，首次进条带暗灰约 0.33 秒才填满。改后代码没装机（本地改不发版），虚拟屏验的是改前画面，改后真机未验。
- 原因一（管理按钮，层级实测）：虚拟屏 uiautomator 层级量到左侧栏 RelativeLayout[0,152][197,2772] 里可点 LinearLayout[0,2428][197,2620]，子层 ImageView「＋」[53,2456][143,2546]+TextView「管理」[39,2546][158,2591]，Dock 上沿 2538，「管理」整行在 Dock 带里。改法只贴吧：按实测结构认层（文字恰「管理」、父层可点贴左缘宽≤80dp 高 40~80dp、带 ImageView 子层、原底边压进 Dock 带），整块 translationY 抬到块底停 Dock 上沿上方 4dp（实测量抬约 95px），触摸跟随不动布局；绘制前守卫只在消息页守（宿主重建左栏/改 translationY 当帧补抬、已对位只读不写），离开消息页/拆除还原原 translationY（宿主改过的不抢）；认不到复查判定报警告不假报，日志记层名/底边变化/抬量。
- 原因二（进吧慢一拍，虚拟屏逐帧实测+代码时序）：进吧页是 WebView 异步建页，首次进点格后条带先黑、页顶内容约 0.49 秒出来、条带暗灰再停约 0.33 秒才填内容；底色复查窗只有 60 帧（120Hz 屏 0.5 秒），页刚就绪窗就过期，铺底没赶上，要等下一次触发才补，就是慢一拍。第二次进页已建好、切换当帧条带就是内容，无此问题。改法只贴吧：进吧格复查窗 60→240 帧等 WebView 页就绪（同消息页口径），认到的铺底滚动层缓存复用不逐帧全树重找（页重建换层缓存失效自动重找），铺底方法本身不动；进吧铺底没认到滚动层复查判定报未查清不报干净。
- 验证：桩编译（jdk21+android.jar+Glass/DockPrefs/UnifiedDock/TiebaIcons 桩，TiebaBaseColor）通过、括号平衡、无行尾空格。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看贴吧：消息页「管理」整块在 Dock 上方 4dp、点得开、切走再回来位置不漂，进吧首次进（杀进程后）条带暗灰还停不停、第二次进照常当帧，日志「消息页管理按钮抬高」和底色复查行管理按钮=/铺底=能坐实。

## 0.2.214（2026-12-30，0.2.213 CI 编译失败修复，真机未验）

- 0.2.213 提交 e778ec8 CI 编译失败：XhsBaseColor.java:472 lambda void cannot boolean——OnPreDrawListener.onPreDraw 要返回 boolean，lambda 体给了 void 的 applyDrawerClip。只改小红书分类一行：lambda 改块体、applyDrawerClip 后 return true（照常放行绘制，菜单层级守卫逻辑不变），共用层不动。版本 0.2.214 / versionCode 414，含 0.2.213 全部内容直推 main。真机未验，不画勾；验点照 0.2.213 节逐家看。

## 0.2.213（2026-12-30 山口批准推版，真机未验）0.2.212真机报告本地批

- 山口批准（2026-12-30 22:29）：推 0.2.213 发版。版本 0.2.213 / versionCode 413，叠在 0.2.212 之上直推 main。真机未验，不画勾（丝目整家、贴吧底色去净的既有画勾照旧）。本地不能完整编译，CI 才是完整构建。
- 本批：丝目清理没必要日志和代码（生效不动、失败警告保留）；陌陌首页/小宇宙/更多/消息底色偶尔+右下悬浮抬高；贴吧动图弱弹跳日志+消息底色判定+消息角标本家读法；联通卡启动封面认错层；阿里云盘差65px没到屏底；小红书底色全格+我的页菜单层级；抖音中间按钮太小；QQ图标太小文字位置；得物底色弄太多删繁+滑动切tab卡；拼多多上滑导航栏底色+领券闪本家残余口；支付宝上滑导航栏底色+其它界面底色+顶栏透状态栏；闲鱼动画扩大+导航栏底色时有时无。细节见下方各未发版节。
- 真机验点照下方各节逐家看，一家一句报。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）闲鱼图标动画会扩大+导航栏底色时有时无

- 山口报（2026-12-30 20:15）：闲鱼图标动画会扩大，导航栏底色未去除，时有时无。只改闲鱼分类 XianyuSpec.java+XianyuBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核官方包 7.29.70+代码同判。无本轮日志/截图，证据是官方包实测+宿主 Lottie 实现解析+代码。
- 动画扩大原因（实证）：官方 8 个 Lottie 动画画布全 84x84、落定图全 84x84px、墨迹占比两边一致（0.79-0.88），原生 tab_icon 与动画层同 28dp 框，Lottie 本身只有压扁回弹（过冲高度 +3%）。病灶在自己播动画的画法：只 setBounds 没 setScale，宿主 LottieDrawable 没设 scale 时 draw 不看 bounds、按 scale=1 把 84 单位画布 1:1 画进 48dp 位图，密度越高动画帧墨迹占比越小（density 3.5 时动画帧墨迹约 10dp、落定图约 20dp），动画播完退回落定图瞬间扩大近一倍，就是山口看到的扩大。改法：画前反射 setScale(位图边长/composition 画布边长) 铺满位图，墨迹占比与落定图同口径，压扁回弹原样保留，不裁墨迹不逐帧归一；日志补 scale+墨迹框，下一轮能验占比。
- 底色时有时无原因（代码实证）：底色守卫只在切格复查窗内跑（其它格 60 帧、消息格 720 帧，120Hz 屏约 0.5 秒/6 秒），窗过期后外壳 alpha、indicator_bg/阴影层 src、pager 占位边距、导航栏色/分隔线/对比度被宿主异步写回无人压，底色带间歇回来；共用层导航栏色拦截钩的是抽象方法本来就没挂上（拼多多批已实证），颜色写回同样没人拦。改法只闲鱼分类：常驻绘制前守卫（decor preDraw，只在窗口真绘制时跑、只读比对、差值才写、绘制前纠正不上屏不闪），门控原生栏可见才守、栏藏着（二级页）直接放行不碰宿主导航栏；每 180 个绘制帧补一次全量 apply 重新放占位/清新层；纠正计数记日志（首次+每 20 次）。没开 keepNavTransparentWhenBarHidden：开了会把同窗口二级页导航栏色也压透明，不划算。残留明说：宿主藏栏时段（Dock 全藏）导航栏色仍是原生色，那是二级页口径；若山口看到的底色带是在 Dock 还显示时出现，本守卫覆盖。
- 日志说真话一并修：复查行旧版先压透明再拿压后值报「导航栏=透明」、量不到返回 0 也报透明；改先只读量清前、再压、再量清后，日志报清前→清后，量不到报量不到且判定不通过。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，闲鱼两文件）通过、git diff --check（闲鱼目录）通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看闲鱼：点每格动画图标大小和落定后一不一致（不再播完跳大）、每格停留久一点/滚动回来 Dock 后面和导航栏底色带还出不出现，日志「自己播官方Lottie动画…scale=…墨迹=」「底色守卫纠正第N次」「底色复查…导航栏=清前→清后」行能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）得物首页滑动卡+切tab卡

- 山口真机 0.2.212（2026-12-30 20:23）：得物首页滑动的时候卡，点其它 tab 也会卡，反正就是不流畅。只改得物分类 DewuIcons.java+DewuBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核日志+代码。证据边界：20:12 日志只有挂载和点格、没有滑动记录和帧耗时，量级按代码调用次数估算，不是实测帧时。
- 原因一（切 tab 卡大头，得物独有）：DewuIcons 两态缓存每槽单条、按可见层 drawable 身份命中，切格时新旧选中两格可见图互换、身份必变，两格线框每次切格必 miss，16 图逐像素比对（约 20 万次 getPixel）+252x192 重栅格全压在切页第一帧同步跑。改法：每槽多条记忆（最近 4 条按 drawable 身份），切格交替命中、验真只跑第一次；localFill 按资源 id 缓存；快路前移，缓存命中只查可见层还显不显、图换没换，不再每轮收集格内图层拼诊断串查资源名；labelColors 缓存标签层引用、每轮只读当前色。验真逻辑（16 图比对差异≤8%、墨迹阈值、学不到不冒充）一字不动。
- 原因二（诊断自激刷新）：隐藏层/可见层图为空时旧 layerBitmap 走 drawViewScaled 强制显形画视图，对底栏后代 setVisibility 被共用层钩子认成角标变化、自激一轮全量 refresh。改法：layerBitmap 只画 drawable 本体，图为空如实记没加载完，不画视图。
- 原因三（底色复查逐帧环）：旧批 60 帧逐帧 apply（祖先/兄弟清扫已在上一批删），新批仍逐帧认具名层查资源名、量位置、走祖先链，认不到滚动层时每帧 BFS 2000 节点，过渡期横向未到位会连环重扫。改法只得物分类：apply 改稀疏帧（切格后第 0/1/2/4/7/12/20/30/40/50/59 帧），写回有拦截钩子同帧吞、稀疏不漏清；具名三层和 #content 外框第一次认完记 id 整数、之后按整数比不再查资源名；认层 BFS 只在第 1/2/4/7/10 次 apply 扫；祖先 clip 开过记账、同一滚动层底已到屏底不再走祖先链；父布局忽略负边距判定 8 帧改稀疏 3 档（约切格后 4 帧）改显式高度。底色判定真话不动：判定量滚动层底边、认不到如实警告、首帧+末帧判定行照旧。
- 残留明说：停稳后持续滑动仍卡的话，得物分类本身没有滑动期逐帧活（复查窗口外零工作），剩下的是共用层全局钩子税（宿主每个 View 的显隐/文字/换图都进钩子走祖先链）和玻璃采样逐帧重画，本批按只改得物分类没动共用层，真机验完还卡要单独定。铺底滚动层伸长一栏高多绑约一行条目是内容进 Dock 后面的必然账。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，DewuBaseColor+DewuIcons）通过、git diff --check（得物目录）通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看得物首页滑动流不流畅、切四格还顿不顿、底色照旧去没去净，日志底色复查首帧/末帧行照旧能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）支付宝首页上滑导航栏底色一直在+其它界面底色未去除+顶栏透出状态栏

- 山口真机 0.2.212（2026-12-30 20:19-20:21）：支付宝也是首页上滑列表导航栏底色一直在；其它界面底色未去除；然后顶栏会透出状态栏。只改支付宝分类 AlipaySpec.java+AlipayBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核同判。无本轮日志，机制是代码+旧记录推断，真机日志区分点见下。
- 原因一（首页上滑导航栏底色，代码+旧记录实证）：支付宝没开 keepNavTransparentWhenBarHidden，共用层导航栏色拦截只在原生栏可见时生效；首页上滑宿主藏栏并写回导航栏色（旧记录 2026-12-19 翻动跑回同病），格0不在收圆格走全藏+restoreNavOnly，模块自己还把原导航栏色还原回去，所以上滑一直在、回顶栏回来重压透明才消失。reapply 在栏藏时 return 0，复查行还假报导航栏透明。改法只支付宝分类：AlipaySpec 开 keepNavTransparentWhenBarHidden（旧扫描版 Dock 活着就拦同口径），宿主写回和自还原都被改透明。风险明说：同窗口二级页导航栏色也会被压透明，栏藏与二级页在共用层不可区分，要区分须改共用层等山口定；首页上滑 Dock 全藏不治（只有格2收圆），要收圆另定。
- 原因二（其它界面底色，代码实证）：铺底认层太窄——只认 Recycler/Scroll/List 与视频面，WebView 页认不到；BFS 限深6/800节点不剪 GONE 深树耗光预算；高门35%屏、底边须贴栏附近；候选没铺子层也不再找；底已到屏底但 clipToPadding 裁着的层被跳过条带露页底色；兄弟色带带子层就跳过漏压；复查只有切格后60帧，异步页晚到层没人补清。改法只支付宝分类：认层限深10/2000节点/只走可见子树/高门25%/底边容差放宽到栏顶-2栏高，候选加 WebView（只伸底不改 padding），候选没铺继续找子层并记被拒类名/深度/底边/缺口，底到屏底的层关 clipToPadding 让条目填条带（下内边距不动保末项），兄弟层去掉有子层跳过只压自己背景；绘制前守卫廉价查导航栏色与 tab_bar_bg_iv 写回当帧压回，切格后360帧内每60帧、之后每300帧全量补晚到层（写只写差值，防动画卡）；30帧先记认层结果，apply 异常记警告不吞。
- 原因三（顶栏透状态栏，代码实证）：铺底关 clipToPadding 是四边一起关、祖先 clipChildren 全开也是四边放行，底边为进 Dock 条带放行、顶边条目跟着透到状态栏；显式高度层拉长若底锚定顶边还会上移。改法只支付宝分类：铺过的层 clipBounds 只裁顶边到状态栏底以下、底边放行到屏底进条带，原值记账拆除还原，全量帧重算防 relayout 过期；祖先只开底边真裁底的（底边在屏底以上者），已到屏底不开；铺底日志补顶边移位警告。先裁状态栏底不裁顶栏底，保宿主沉浸横幅原生观感，还透顶栏区再加深。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，支付宝两文件）通过、git diff --check（支付宝目录）通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看支付宝：首页上滑导航栏底色在不在、Dock 在不在（日志「原生栏藏着时宿主写回导航栏色…已改透明」和「守卫压回」行坐实）、理财/视频/消息/我的 Dock 后内容铺满没（复查行铺底认到哪层/缺口）、顶栏状态栏区还透不透、进同窗口二级页导航栏色被压透明能不能接受。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）拼多多首页上滑导航栏底色一直出现+点我领券一直闪

- 山口真机 0.2.212（2026-12-30 20:17-20:18，日志 workspace/user/files/hoverbar-log-1230-2018_7_3a43.txt，只有拼多多 135 行，20:18:04-20:18:19）：首页上滑列表导航栏底色一直出现；点我领券界面一直闪；问日志能不能看出来。只改拼多多分类 PddBaseColor.java+PddEntry.java+PddIcons.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核同判。
- 日志能看出来多少：导航栏这一处看得出大半——20:18:09 回首页复查干净、导航栏透明，20:18:13 导航栏色变成 0xff1a1a1a 被重压透明，深色确实在首页期间回来了；但日志没记原生栏显隐和谁写的，写的人靠代码定。领券闪日志看不出逐帧环：格2 只跑一轮复查、宿主写回打架 0 次、停留约 5 秒无触发无写入无警告，本家复查逐帧抢写在日志里不成立。
- 原因一（首页上滑底色，代码+日志实证）：上滑宿主藏原生栏，首页格0 不是收圆格（collapseTab=1），共用层 fullHideDock 后 restoreNavOnly 无条件把保存的深色导航栏色写回去，且不看 keepNavTransparentWhenBarHidden（全文件只有死钩子和 reapplyTransparentNavExternal 两处读它）；共用层导航栏写回拦截钩的是 Window 抽象方法 setNavigationBarColor，框架不让钩（Muse 分类真机日志 IllegalArgumentException Cannot hook abstract methods 已实证）、异常被吞静默，从来没挂上，日志「挂上 6/6」也不含它。藏着期间没人再压透明，下滑栏回来 expandDock 才重压——和上滑出现、下滑没有完全对上。宿主自己写回同样没人拦。
- 改法一（只拼多多分类）：PddEntry.install 先装本家导航栏守卫，照 Muse 已验证路子钩具体类 PhoneWindow 的 setNavigationBarColor/setNavigationBarDividerColor，挂上/挂不上都打日志不静默。只拦登记主窗口（decor 同一个，二级页新 Activity 新窗口自动排除）、栏还挂着、栏显示中或选中格0（首页上滑藏栏正是这一态）时的非透明写入，改透明并记住原色，拦截日志记色/累计次数/选中格/原生栏显隐（首拦+5 秒节流）。记账补偿：拦截后共用层 origNavColor 会存成透明，门控关闭（栏藏着且选中格不是0）时预绘制守卫把记住的原色写回一次，拆除时先清登记再 post 写回。预绘制守卫同时兜底：门控开着导航栏色还非透明就重压（钩子挂不上时逐帧查色、只差写）。残留明说：同窗口从首页打开、栏藏着选中格仍0 的二级页会被误拦成透明，真机要验这一格；共用层死钩子和 restoreNavOnly 是全家根子，本批按只改拼多多分类没动共用层，支付宝同症状另家处理中，要不要修共用层等山口点头（影响多家）。
- 原因二（领券一直闪，日志排除+推测标明）：本家复查环日志已排除（见上）。还剩逐帧环都在共用层：玻璃采样非拖动每 16ms 无条件重画宿主条带（旧扫描版领券页靠脏区/签名门控断采样自激，统一采样把门去掉了，嫌疑最大）、刷新状态探针翻选中态自激、显隐同步无状态守卫全套重写。哪条真凶现有日志分不清，拼多多分类内关不掉，要动共用层（采样脏区门控或只拼多多格2 采样冻结开关、探针抑制自家钩子、显隐状态守卫）等山口点头。判别法：领券页按住 Dock 拖动不放（拖动期采样冻结），闪停就是采样环。
- 改法二（只拼多多分类，先断本家残余口）：同格停留底色复查总轮次封顶 3 轮，超了跳过并警告带格号序列（选中格振荡下次日志能判）；复查导航栏重压只首末帧不逐帧抢；PddIcons 实心直取本家缓存（命中同一位图对象 3 秒不重扫反射、miss 退避 2 秒），断逐帧反射/解码叠刷新环。复查日志加本停留轮次/格号序列/导航栏守卫累计拦次数。
- 验证：桩编译（jdk21+android.jar+Glass/Hooks/UnifiedDock 桩，拼多多四文件）通过、git diff --check（拼多多目录）通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看拼多多：首页上滑导航栏底色还出不出现、上滑后再进二级页和直接从首页进二级页导航栏是不是原生色、领券页还闪不闪（闪的话按住 Dock 拖动不放看停不停），日志「导航栏守卫拦下写回/门控关闭写回原色/底色复查」行能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）得物底色未去除+怪毛病（弄了太多东西）

- 山口真机 0.2.212（2026-12-30 20:12，日志 workspace/user/files/hoverbar-log-1230-2012_6_tacp.txt，只有得物 97 行）：得物底色未去除，然后有怪毛病，你是不是弄了太多东西了。只改得物分类 DewuBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动，图标两态直取没动（日志两态都学到、差异 0%）。
- 原因（官方包 6.7.0 activity_home_new 布局 aapt2 实测+日志实证）：parentLayout 子层 #content 内容外框 match/match 下边距 50dp 停原生栏上沿 2545，具名底色三层 llHomeBackgroundColor/llHomeForegroundColor/viewDivider 底 gravity 高 50dp，ll_tabs 高 50dp，flBottomFloatingContainer 底悬浮容器。旧 paveContent 认最高整宽兄弟 #content 外框，stretch 下边距归零拉满屏底+外框下内边距垫栏高 227px+关 clipToPadding，内层 fragment/列表仍停 2545，条带里没真内容，底色当然还在；独立审计修正：外框垫内边距几何上是 no-op（外框 2772-227=内层仍 2545、底锚同停 2545），怪毛病不能归因外框压缩，更可能条带色差本身、压悬浮容器登记写回拦截、具名层限深递归进页面子树、60 帧逐帧 apply；删清扫方向对，但不保证怪毛病必消。判定量父链全屏底 2772 露出 0px 是假干净，日志全程无「底色复查」判定行（只在 60 帧跑完记、切格 generation 取消上一轮），认没认到层没证据。弄太多属实：ancestors 祖先清扫、siblings 兄弟清扫、flBottomFloatingContainer 压背景（日志背景本就无、压了没用还登记写回拦截）全是多余，日志清到的只有具名层。
- 改法只得物分类：删祖先/兄弟通用清扫和悬浮容器压背景，具名三层只认栏父层直接子层压透明，导航栏压透明和 alpha 压回照旧；铺底改认 #content 里当前页真竖向滚动层（整宽≥85%、高≥40%屏、横向在屏内排除分页器邻页、横向 RecyclerView 不认、取最深），负下边距伸到屏底、下内边距补同量保末项原生停位、滚动层 clipToPadding 关、祖先到栏父层开 clip 放行底边，原值记账拆除还原；父布局忽略负边距满 8 帧改显式高度长到屏底；底差超 1.5 栏高判认错层不写，免得写坏布局。外框 #content 高度/边距/内边距一律不动，页内底锚元素照原生。判定改量滚动层底边，首帧先记认层结果、60 帧记判定，认不到滚动层如实警告不报干净，apply 异常记警告不吞。审计三阻断已修：认层查 isShown 并剪不可见子树防认隐藏页、优先底边贴栏顶最外层合格层不取最深、缓存层每帧复查 isShown 和横向位置；显式高度封顶原高+伸量只写一次、底锚定负边距下移顶边超 2px 判此路不通退边距改高度；复查链脱窗有界重试不断链、取消/拆除/放弃都记一行原因（旧日志格2到格3隔 3 秒仍零判定行，卡因无证据，下一份日志必有首帧行定案）。祖先只开底边真裁条带的层 clip。残留明说：共用层 clearBaseLayers 兄弟清扫还在，本布局只重复压具名三层，悬浮容器日后被宿主写背景且无子层共用层仍会压它，点到点不动共用层；页内底锚悬浮元素新法不动位置、仍可能被 Dock 盖，真机单独看。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，DewuBaseColor）通过、git diff --check（得物目录）通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看得物四格 Dock 后面内容铺满没底色、滚到底末项露不露得全、页内底锚元素位置照不照原生，日志「底色复查」铺底滚动层行类名/底边/伸量能坐实认到哪层。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）QQ图标太小+文字位置不对

- 山口真机 0.2.212（2026-12-30 20:11）：QQ的图标和文字位置还是不对，图标太小了。只改 QQ 分类 QqIcons.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。
- 原因（官方包 9.5.0 实测+几何账）：原生图标层 setIconSize 29dp（TabDragAnimationView classes4.dex 实测 density×29），Lottie 画布 58x58、字形约 36-37（activity_back 路径实测 35.9、居中 cx29.6/cy29.4），字形只占画布约 63%。旧 drawLayer 裁中心 76% 区塞 29dp 显示框，字形只有约 24dp，框内上下各空约 2.3dp，字形底到文字顶空约 4.3dp（标准 24dp 框约 2dp），所以图标看着小、文字离图标远位置不对。显示框本身没喂错（UnifiedDock setIconDisplayDp 照 QqSpec 29dp 推）。
- 改法只 QQ 分类：裁区 76% 收紧到 69%，显示框仍 29dp、总高 46dp、文字顶 40.5dp 不变，字形放大到约 26.5dp（+10%），字形底到文字顶空约 2.7dp。69% 仍留动画放大余量（字形 63%×1.08≈68%，Null 层缩放 33.3→36 实测），两态/动画帧同一固定裁区不逐帧按墨迹裁。缓存键加 c69 防热重载旧图，日志口径改中心裁69%。
- 验证：git diff --check（QQ 目录）+括号平衡（见下）；本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看 QQ 四格图标大小、图标到文字间距，日志墨迹框验字形占框约 91%。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）抖音中间按钮太小

- 山口真机 0.2.212（2026-12-30 20:03）：抖音 dock 中间按钮太小了。只改抖音分类 DouyinSpec.java+DouyinIcons.java 注释+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核官方包+旧扫描版。
- 原因：中间发布存图占 24 网格里的 21x15（矩形 x1.5..22.5、y4.5..19.5），抖音没定每格显示框、走默认 24dp，实际按钮只有约 21x15dp，所以太小。旧扫描版 DouyinAdapter.plusIconSizeDp 本就是 40dp 框（同套矩形、按钮 35x25dp），2026-12-29 换存图时没带上这个尺寸、退回默认 24dp 才变小。官方包 41.7.0 资源名全混淆、发布按钮本体图动态下发，没量到原生精确宽高，不编数字；旧真机用过的 40dp 是最硬依据。
- 改法只抖音分类：DouyinSpec.iconDisplayDp 格2（五格时）40dp、普通格照旧 24dp，中间无文字照旧，存图栅格 48dp 显示 40dp 不糊。装上还嫌小下一步可试 44dp 框（按钮 38.5x27.5dp），没实测依据不直接跳更大。
- 验证：git diff --check（抖音目录）通过、括号平衡；本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看抖音中间发布按钮大小像不像原生、和两边图标比例对不对。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）小红书底色都未去除+我的页菜单层级

- 山口真机 0.2.212（2026-12-30 19:54-19:59）：小红书底色都未去除，日志 workspace/user/files/hoverbar-log-1230-1954_3_vbdb.txt（只有小红书 55 行，19:54:41 挂载格0、42 格1、44 格3、45 格4、46 格2，全程无本家底色复查行）；补充我的界面点击左上角菜单 Dock 不能在上面，并纠正不是隐藏、原生层级是菜单在 Dock 之上。只改小红书分类 XhsBaseColor.java+XhsSpec.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核官方包 9.60.1+日志+代码。
- 原因一（复查日志一行没有，日志+代码实证）：复查通知每格都到了（日志切格复查通知行），但 logTruth 只在 240 帧跑完才记，每切一格 generation++ 取消上一轮，每格停留 1-2 秒短于 240 帧窗口（120Hz 约 2 秒、60Hz 约 4 秒），每一轮都在写日志前被取消，认没认到层一直没证据。apply 异常还被吞不记。改法：30 帧先记当前认层结果、240 帧记最终判定，没去净有界重试 3 次（800ms 后 90 帧），apply 异常记警告；认不到滚动层时 BFS 改 15 帧扫一次不拖帧率。
- 原因二（底色全格无效三件叠加，官方包结构实证+深度账推测）：①首页真列表祖先 ExploreScrollableViewPager 下边距 45dp 栏高停在原生栏上沿（官方包 r/ltr.xml、r/o1b.xml，全包只有这两处用栏高 dimen 做下边距、没有 paddingBottom），旧铺底只伸滚动层本身、从不开祖先 clip，伸出去的截被底边停栏顶的祖先裁掉，条带露 IndexView 纯色 0xff19191f；②真列表从原生栏父层算 depth≈10 正压旧限深 10，BFS 预算 1500 先喂顶栏和两级分页器邻页子树，认不到时 pageRoot 兜底 depth≤6 又排除 depth7 的留位分页器，老兄弟兜底整屏壳底差 0 被排除，三条路都碰不到留位层；市集/消息 RN 树更深同理（推测，未拆实证）；③pavedScroll 缓存跨格不清、复用只查 isShown+宽度不查横向位置，后面几格拿上一页层铺当前页。改法只小红书分类：每格清缓存、复用加横向在屏判据；认层限深 10→14、预算 3000、剪枝整宽横向屏外邻页/已认滚动层条目/深处小层；认到滚动层后沿祖先链到原生栏父层，底差约一栏高的留位祖先减下边距长到屏底（边距被忽略满 8 帧改显式高度）、底边短于屏底的祖先开 clipChildren/clipToPadding，原值记账拆除还原，日志祖先行记哪层底差多少伸了、开 clip 几层。末项停位靠列表原下内边距不动。
- 原因三（菜单层级，官方包实证）：菜单 HomeNavigationView 是 IndexView（DrawerLayout）抽屉子层在内容树里，原生层级内容<原生栏<scrim<菜单；Dock 层和挡板加在 decor 顶层（挂载 bringToFront 一次），decor 子层顺序 Dock 在整个内容子树之后，所以菜单打开 Dock 压在菜单上面。改法只小红书分类（不动共用层）：onSelectedChanged 装抽屉守卫，认 IndexView 抽屉子层和 decor 里 Dock 层/挡板，OnPreDraw 每帧按菜单右边缘给 Dock 层 clipBounds 只露菜单右边缘以外、alpha 按 scrim 口径压暗（1-0.32×打开比例）、关触摸，挡板菜单开时藏，关上全恢复并记日志；Dock 不隐藏、未盖住部分照常在。残留明说：这是画面层级版，Dock 未盖住部分压暗是 alpha 近似不是真 scrim，触摸靠 enabled 关（Compose 是否吃 enabled 真机验）；真层级版要 Dock 层进原生栏父层 ConstraintLayout 坐原生位置，需共用层 dockParent 钩子+采样深排除+挡板参数通用化，本批按只改小红书分类没动共用层，要不要做等山口定。
- 顺手修日志警告（官方包实证）：存图标 5 格原生格数 6 对不上是 TabBarView 直接子层含整宽背景 ImageView 共 6 个，XhsSpec.animIcon 数格排除整宽背景层，动画帧取图不再退通用。
- 验证：git diff --check（小红书目录）通过、括号平衡；本地无 javac/android.jar 没做桩编译，本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看小红书五格 Dock 后面内容铺满没底色、滚到底末项停位照不照原生、我的页左上角菜单打开菜单盖住 Dock 且 Dock 未盖住部分还在被压暗、关上恢复，日志 30 帧底色复查行铺底=内层类名/原底差/祖先伸长行和菜单打开/关上行能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）阿里云盘底色没有去除

- 山口真机 0.2.212（2026-12-30 20:01，日志 workspace/user/files/hoverbar-log-1230-2000_5_0pb4.txt，只有阿里云盘）：阿里云盘底色没有去除。只改阿里云盘分类 AliyunBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核：65px 是父层 BaseContentFrameLayout fitsSystemWindows 落的下 padding（官方 databox_ui_common_base_ui_activity 布局 fitsSystemWindows=true/clipToPadding=true），并抓出两处阻断已修——共用 pave 会把负边距归零抹掉改本家自己归零外框内边距、祖先链带下 padding 的层一并关 clipToPadding；内层伸长封顶让开量防过伸。
- 原因（日志实测+官方包 6.22.1 activity_main/fragment_home 布局实测）：三格复查都报没去净，内容层 fragment_container 底停 2707/2772 露出 65px，栏壳 tabBarContainer 已清、导航栏透明，露出的是 DecorView/窗口纯色 0xff222226。上一批把 fragment_container 底约束从栏壳上沿改接 main_root 底，但 main_root 本身只有 2707 高——官方布局 main_root 是 match_parent，短的 65px 是父层没给它的导航栏那截，只接父层底内容仍差 65px 到不了屏底。且上一批给 fragment 外框垫 186px 下内边距，fragment 根层（首页 LinearLayout 带背景、内含 SwipeRefreshLayout>EpoxyRecyclerView）被压在栏壳上沿 2521，条带里没真内容。
- 改法只阿里云盘分类：内容层下边距负掉 main_root 缺口（实测 65px、封顶 240px）真到屏底，main_root 起祖先 clipChildren 打开放行底边（原值记账拆除还原），栏壳和栏壳上方创建/上传条位置不动；fragment 外框下内边距归零，改认内层真滚动层（整宽够高显示中的 RecyclerView/ScrollView/ListView 取最深，首页 EpoxyRecyclerView，横向小列表高不够不认）补让开量=屏底到栏壳上沿（日志口径 251px）保末项原生位、clipToPadding 关条目填进 Dock 条带，内层底还短负下边距伸屏底（只增不减），原值全记账拆除还原。复查日志加主根底/缺口/主根与父下内边距/内容下边距/让开量/内层类名底边原下内边距，认不到内层如实记不假装。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，AliyunBaseColor）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看阿里云盘三格 Dock 后面内容铺满没底色、滚到底末项露不露得全、栏壳上方创建/上传条位置照不照原生、页内底锚元素（FAB/页内底栏）有没有下移到 Dock 后面，日志底色复查行主根缺口/内容下边距/内层底/露出底条能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）联通打开卡在启动封面

- 山口真机 0.2.212（2026-12-30 20:02）：联通打开怎么卡在启动封面了。只改联通分类 UnicomBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。
- 原因（官方包 13.3 main_layout.xml aapt2 实测）：0.2.211 联通底色批认错层——main_layout 里 android.R.id.tabcontent 是宽高 0dp weight0 的占位层，真内容容器是 id=realtabcontent（高 0 weight1，旁有 TabWidget gone 和 50dp 空垫 View）。旧 paveContent 认 tabcontent，占位层底边在屏顶附近，gap 算成近整屏高，给占位层写负下边距约-屏高+下内边距约屏高；LinearLayout weight 分配因此把 realtabcontent 撑到约两倍屏高，真内容上半截整体顶出屏外（realtabcontent 顶边约-屏高、底边恰在屏底），TabHost 白底又被压透明，窗口背景的封面图（Welcome/Main 两主题 windowBackground 都是 unicom_splash_img，独立审计实测）透出来，画面就是卡在启动封面。压 TabHost 透明、空垫归零、animIcon、商城标签都不动布局量级，不是卡封面的路；独立审计子 agent 只读复核同判。
- 改法只联通分类 UnicomBaseColor：铺底只认 realtabcontent，tabcontent 占位不认；认到的层高不足屏高四成或宽不足八成、或 gap 超过两倍栏高，一律不写边距/内边距并在复查日志如实记「认到的层尺寸不像真容器不写/gap异常不写」带层名尺寸，误认再也写不坏布局；50dp 空垫归零当轮不写边距，等下一帧布局后量真 gap（空垫归零 weight 容器自己填到屏底 gap 应归零），还差一截才负下边距伸+下内边距补同量。原值记账拆除还原照旧。已卡住的进程里坏边距只在内存，强停联通即清；但 0.2.212 重开还会再写坏，要等本批随下一版装上。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，联通四文件）通过、git diff --check（联通目录）通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后强停联通再打开看封面过不过得去、五格 Dock 后面内容铺满没底色（若条带露出封面图切片是 TabHost 压透明透窗口背景、另报）、末项露不露得全，日志「底色复查」铺底=realtabcontent底行能坐实认对层。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）贴吧动图/消息底色/角标

- 山口真机 0.2.212（2026-12-30 19:56，日志 workspace/user/files/hoverbar-log-1230-1955_4_j4ta.txt，只有贴吧）：贴吧怎么还是没有动图？消息界面好像是没有去除底色，也没有识别到角标。只改贴吧分类 TiebaIcons.java+TiebaSpec.java+TiebaBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核同判。贴吧底色去净画勾照旧（0.2.211 确认），本批三处不画勾。
- 原因一（动图，日志+官方包 23.0.1.0 反编译实证）：当时原生自己也没有 WebP 动图。p() 只有动态图标时段 canShowWebp() 才播 WebP，平时静态层 e 换选中图+scale/alpha 0.8→1、300ms 弱弹跳；日志动图层是 ImageView（e）、跟随 26-36 帧变化 14-25 帧，帧确实逐帧推了，drawAnimLayer 画布/pivot/alpha 没查出 bug，主色白是深色皮肤色。看不见是两态同白同形、唯一变化 20% 大小+透明度、300ms，又被胶囊滑向该格盖住；原生没胶囊滑动才看得出。日志「动画帧已逐帧推到画面」判据只是像素变、没画面证据，说法过头。改法：不放大弹跳冒充动图（那不是原生），补弹跳帧日志 scale/alpha/墨迹框，证明 0.8 起点真抓到、帧图与落定图同画布；WebP 路要等动态时段真机验。
- 原因二（消息底色，日志实证判定假话）：消息格铺底=没认到整宽内容层、什么都没铺，复查却报干净——露出底条 0px 量的是全屏 ViewPager 容器底 2772，不是消息页内容底；paveNote 没认到不进 reasons。没认到是 findScroll 门太窄：深度≤6、预算 300 节点、宽≥85%、高≥30%、底贴栏顶一栏高内，进吧/我的 BaseWebView 认得到、首页/消息原生页认不到，容器满屏兜底也选不上。改法只贴吧：findScroll 深度 10、预算 2000、宽 80%、高 25%、底差两栏高内、认 NestedScroll；层底已到屏底时关 clipToPadding/clipChildren 让条目填进下内边距条带（下内边距不动保末项）；消息格复查窗 60→240 帧防内容晚建；没认到记整宽候选层名/底边/尺寸/下内边距，消息格没认到判定报警告未查清、不报干净。
- 原因三（角标真漏读，日志+反编译实证）：消息格 MessageRedDotView 先 vis4/8+0x0、后 vis 变 0 宿主真显示了，通用读法仍读无——它自己 onDraw 画字段 drawable+redNum 文字、view 背景恒无，通用具名红点要求背景非空永远不成立，也不是 TextView/ImageView，靠通用扫描一辈子读不到；日志还写「无具名角标层」是假话。改法只贴吧：TiebaSpec.cellBadge 本家读法，遍历格子字段 t 全部 tip，MessageRedDotView 反射 getRedNum()（宿主自己同路），可见时数字>红点（空/"..."纯红点、99+喂 100），宿主藏着不报只记日志，日志记 tip/redNum/vis/尺寸。残留：数字变化不改 vis 时没有触发刷新路，要等下次切格/刷新才跟上，本批没钩 refresh。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，贴吧四文件）通过、git diff --check（贴吧目录）通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验；批准发版后看贴吧：点格弹跳日志 scale 有没有到 0.8 附近（画面弱弹跳照原生、WebP 等动态时段）、消息页 Dock 后面内容铺满没底色带、消息角标数字/红点跟不跟原生，日志「角标本家读法」「动画弹跳帧」「底色复查」铺底行能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，真机未验）陌陌首页底色未去除+小宇宙/更多/消息偶尔底色+右下悬浮抬高

- 山口真机 0.2.212（2026-12-30 19:50-19:51）：陌陌首页底色未去除；小宇宙导航栏底色偶尔会出现；更多底色偶尔未去除；消息也好像会。日志 workspace/user/files/hoverbar-log-1230-1948_0_wz2r.txt（只有陌陌）。只改陌陌分类 MomoBaseColor.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。独立审计子 agent 只读复核同判。
- 原因一（首页假干净，日志+代码实证）：日志格0三次报 LuaRecyclerView@2772 已到屏底、衬底 color:-1 干净，画面白条还在。判据只量滚动层底边，gap<=2 除更多格外直接跳过 clipToPadding/下内边距/祖先 clip 复查；内容被裁在原生栏上沿 2587 时露出条露衬底白，日志报干净，之后每轮 apply 走同一跳过路径永远自愈不了。被裁的具体层（clipToPadding 还是祖先 clip）日志没记 pad/clip/层身份，无法实证到哪一层，本批补日志字段。
- 原因二（小宇宙偶尔，日志实证）：两次没去净导航栏都透明、包装背景已清，不是真导航栏色，是内容没铺满的白条——MLSRecyclerView@2522 差 250px 祖先伸边距底没动、另一次没认到滚动层 tabcontent 底 2587 露 185px。判定后没人续跑（只等 300 帧稀疏复查或下次切格），白条停几秒就是偶尔出现又消失；边距被 Lua relayout 反复重置时 extendLayer stage 永远退回重写边距、永不定高也是同路。
- 原因三（更多/消息偶尔，推测+日志旁证）：日志格4两次干净但认到的层类名不同（LuaRecyclerView→MLSRecyclerView），更多页层确实会换；Lua 深层重建/换层时页根签名只看直属子层认不出，稀疏复查只在切格后 3600 帧内，窗外没人再铺。消息同理。
- 改法只陌陌分类：gap<=2 也守 clipToPadding=false+祖先 clip+下内边距（至少栏高、更多至少 Dock 让开量、被宿主重置恢复上次写值），判定量有效绘制底，日志记层身份/pad/clipPad/有效底；守卫廉价查已铺目标还在/底边/clip/内边距，失效 20 帧后重铺，没去净 60 帧后重试（切格后 3600 帧内封顶），不等稀疏窗；认不到滚动层时伸近底 Lua 页容器（不伸 tabcontent，判定仍报没认到不冒充干净），候选日志加深到 16 层；边距反复被重置满 2 次改定高；60 帧判定写完等一帧布局再量；导航栏压后回读实测不信返回 0 假报压回。MomoSpec 没加 keepNavTransparentWhenBarHidden（会影响二级页原生导航栏色，等日志抓到栏藏着写回再定）。
- 右下悬浮抬高（山口 2026-12-30 19:53 截图 workspace/user/files/15330_2_i9w4.jpg）：首页/直播/消息/小宇宙四个界面右下角都有差不多的运营悬浮条（截图橙色「跨年新邂逅」条底截被 Dock 玻璃盖住），抬高到 Dock 上方。官方包 activity_maintabs 实测 draggable_content 子层只有 tabcontent/guide_pull_up_nearyfeed_fl（75dp 拉起引导、translationY 藏屏下）/maintab_bottom_container，悬浮条是各页动态挂的运营层、没有固定 id。改法只陌陌分类 raiseFloats：tabcontent 里认可见、宽 18%~70%、高 24~110dp、右贴屏右、底压进 Dock 带、可点或带图的小层，列表项（滚动层后代）和原生栏子树不认，translationY 抬到层底停 Dock 顶边上方 4dp，原值记账拆除还原，宿主动画改过 translationY 按新原值重算；守卫每 180 帧顺带扫一次防异步出现。日志记「右下悬浮抬高」层名/尺寸/底边变化，认错层下次日志能看出来。
- 验证：桩编译（jdk21+android.jar+Glass/UnifiedDock 桩，MomoBaseColor）通过、git diff --check（陌陌目录）通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看陌陌五格：首页 Dock 后面内容铺满没白条、小宇宙进格白条还停不停几秒、更多/消息停留一阵或下拉刷新后底色还偶不偶尔出现、四格右下悬浮条整条在 Dock 上方不被盖，日志底色复查行 pad/clipPad/有效底/层身份和「右下悬浮抬高」行能坐实。

## 未发版（叠在 0.2.212 之上，版本号仍 0.2.212/412，清理批真机未验）丝目清理没必要日志和代码

- 山口定（2026-12-30 19:47）：丝目也可以了，然后清理没必要的日志和代码。只改丝目分类 SimuBaseColor.java+SimuEntry.java+STATUS.md，本地改未推送未发版，版本号不动，共用层不动。丝目整家画勾照旧（见下节），清理批本身真机未验。
- 清理内容：删唯一成功日志「底色复查实测」（logTruth 干净不记、没去净/判定异常警告照旧，警告详情改没去净才拼，干净时不再拼页内层/container子层诊断串）；删文件头和各处历史叙事旧注释（旧版本/日期/上一批经过），机制为什么的注释保留并缩短，文件头改生效机制摘要。SimuBaseColor 2052→1961 行；顺手修正三处与代码不符的旧注释（CLIP_SAVED/HEIGHT_SAVED 值说明、拆除还原说明）。复查动作抛过错但条带干净时单独警告，不随成功日志一起消失。
- 生效代码没动：去注释后逐行对账，除成功日志删除、警告详情改条件拼、干净但动作异常单独警告外代码一字未改；认栏/老铺底/让位整条链/顶裁/首页卡片/原值记账拆除还原全照画勾节。诊断字段（让位链/顶裁/首页卡片/顶界来源）和页内层/container子层转储只喂失败警告，保留不删，警告详情不缩水。
- 验证：git diff --check（丝目目录）通过、括号平衡、去注释代码对账如上；本地无 javac/android.jar 没做桩编译，本地不能完整编译，CI 才是完整构建。真机未验；批准发版后看丝目五格照常没问题、日志不再有「底色复查实测」成功行、没去净时警告详情照旧全。

## 丝目画勾（2026-12-30 19:46 山口真机 0.2.212 确认「丝目也可以了」）

- ✓ 丝目整家画勾（山口 2026-12-30 19:46 真机确认「丝目也可以了」，0.2.212 / versionCode 412）：五格采样/底色/顶栏/直播页滑动带出一块/我的页底被挡/首页卡片这一整套照现行代码生效，以上机制不要再动坏。本地只记 STATUS.md，不推送不发版，版本号不动。
- 生效代码记清：认栏 SimuSpec（包 com.wuhui.magpie，锚点 android.widget.LinearLayout#layoutTabs，pressTransparentBase=true 只停统一层归零/铺底、底色走本家老铺底，collapseOnHide=false 显隐跟原生不收圆，accent=0xFFFFFFFF，两态原生同轮廓只换颜色 tab_*_n 灰/tab_*_s 近白喂统一 Dock，onSelectedChanged/onTeardown 转 SimuBaseColor）。
- 生效代码记清（底色/采样，SimuBaseColor.onSelectedChanged→recheck 300 帧→apply）：切格第 1 帧 registerBarTree 预登记整棵底栏子树压透明写回同帧吞，第 1 帧和每 30 帧 reapplyTransparentNavExternal 压导航栏透明；祖先链（≤8 层）stretchToParentBottomExternal 拉满 decor，container 伸屏底+下内边距归零+背景压透明，页根真短一截才拉伸（已伸到 container 底不每帧拉伸防条带跳），页根下内边距 paveContentWithPaddingExternal 补 55dp 保布局原生、页根就是 ScrollView 的我的页补 Dock 让开量 76dp（64+8+间隔 4，末项停 Dock 上方 4dp）。
- 生效代码记清（让位整条链，yieldInnerScrollable/yieldPageScroller→growChain→growLayer）：当前可见页最深真滚动层下内边距补原生栏高 55dp+原值保末项原生位、clipToPadding/clipChildren 关让内容进 Dock 条带，祖先 unclipAncestors 关 clip 到页根；整条链页根子层→目标层逐层长到屏底，外层先长、内层 match_parent 随外层长不双补，顶锚定层先负下边距试一帧、父层忽略边距（SwipeRefreshLayout 等）改 lp.height=实测高+短缺量定死，底锚定/居中层边距减短缺+高度加短缺保顶边，weight 层清 weight、ConstraintLayout verticalBias 归零保顶边，首页卡片层跳过不抢写，壳内有贴底控件（直播 Banner）跳壳只长内层；无滚动层页 growBgLayer 长整页背景层到屏底、没有就 fillPageWindowBg 延伸宿主窗口背景作条带衬底，列表短/滚到底条带也有真内容可采；我的页页根 ScrollView 走 yieldPageScroller 不跳过。边距/高/weight/bias/内边距/clip/背景原值全记账，onTeardown 全还原。
- 生效代码记清（顶栏不透+直播页不带块，clipTopOnly/clipChainTop/contentTopBoundary/clipPageContentTop）：非我的页滚动层/页根/无滚动层页直属内容层 clipBounds 只裁顶边、左右和底边放行照进 Dock 条带，内容顶界=状态栏底与浮顶栏底边取大（浮顶栏认整宽≥页宽 70%、高≤2.5 栏高、顶贴状态栏底的可见兄弟层）；contentTopBoundary 沿超类链排除 AppBarLayout/CollapsingToolbarLayout 及其子类——直播页横幅区展开折叠全照原生、本身不动，滑动折叠不把裁剪线抬下去带出一块；clipChainTop 祖先裁剪补齐回落档（祖先顶边已在顶界下、原生 clipChildren 开着的裁回自身顶边，原本就关的还原原 clipBounds），顶界回落不留旧裁剪；我的页（格4）顶栏原生不管、不套顶裁。顶裁日志带顶界来源层名/顶/底边。
- 生效代码记清（首页卡片，liftHomeCard，只格0）：认整宽够高、底压 Dock 带、带可见文字的最小层（背景层无字不认、真滚动层内列表项不认、搜索页不抬），下边距实测闭环补到卡片底停 Dock 上沿上方 4dp，卡片外底部按钮行 liftBottomButtons translationY 同步上移，切格/拆除 restoreCardMarginExcept/restoreBtnTyExcept 还原。复查日志 logTruth 记让位链逐层底边/顶裁/条带覆盖层真像素，判定不假报。
- 残留未扩范围照旧：内层列表（消息/动态/直播）下内边距补 55dp+原值，滚到底末项可能被 Dock 挡约 17dp，山口没点名没改；山口本句确认丝目可以了，整家画勾，这条不单独半勾，后续他报再点到点改。

## 0.2.212（2026-12-30 山口批准推版，丝目已真机确认画勾、其余真机未验）0.2.211真机报告五家本地批

- 山口批准（2026-12-30 17:47）：推 HoverBar 下一版发版，包出来附聊天里，用量管理也修。版本 0.2.212 / versionCode 412，叠在 0.2.211 之上直推 main。丝目已在 2026-12-30 19:46 真机确认「丝目也可以了」画勾（见顶部丝目节），其余四家真机未验不画勾（贴吧底色去净已在 0.2.211 真机确认画勾，见下方贴吧节）。本地不能完整编译，CI 才是完整构建。
- 本批：Muse 文件分享/保存/下载状态行跟随对话框抬高、Muse 向下箭头抬太高不稳定、丝目直播页上下滑动带出一块、陌陌更多底色+小宇宙高亮+底色/导航栏色复现消失+更多底部被挡、小红书底色+中间红底太窄、贴吧中间原生蓝底+原生按钮藏。细节见下方各未发版节。
- 真机验点：Muse 文件三选项那一行整行在 Dock 上面、向下箭头原生距离稳定；丝目直播页滑动顶栏下不带出一块；陌陌更多没底色、小宇宙高亮对、底色不复现、更多末项露全；小红书五格没底色、中间红底像原生；贴吧中间蓝底白加号、原生按钮不露头、点中间开发布器。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）贴吧中间+蓝底（底色已去除画勾）

- 山口真机 0.2.211（2026-12-30 13:12）：贴吧底色已去除，但是原生+按钮还是在，dock中间的+没有像原生那样有蓝底。要求改完告诉原因。只改贴吧分类，本地改未推送未发版，版本号不动。
- ✓ 贴吧底色去净画勾（山口 2026-12-30 13:12 真机确认「贴吧底色已去除」，0.2.211）：生效代码 TiebaBaseColor.pave——当前页真滚动层（原生栏祖先链里整宽高兄弟）负下边距伸到屏底+等量下内边距补回保末项原生停位，祖先 clip 关，补量上限栏高+96dp，原值记账拆除还原；认不到滚动层退伸整宽内容容器，首页已铺满不动；祖先/兄弟纯色层压透明+写回拦截、导航栏透明照旧。整家不画勾，中间+未验。
- 原因（官方包 23.0.1.0 拆包定准，独立审计子 agent 只读复核同判）：中间格里根本没有蓝按钮——控制器 owf.E() 建空 indicator owf$i 插原生栏 index2 当占位格（点按监听开发布器），0.2.211 整格直画裁不到蓝，Dock 中间只能退黑细加号；蓝按钮是 Activity 布局里原生栏外的覆盖层，FragmentTabHost 直接子层 FrameLayout（id 0x7f09106a，底居中+translationZ 10dp），子层 TBLottieAnimationView（id 0x7f09106c，publish_btn_view，发布入口迁移模式图 0x7f080b06 蓝 #4170FF 宽圆角+白加号、层 40x29.3dp）和 TbImageView（id 0x7f09106b，动态图）。它不在原生栏子树里，栏 alpha=0 和拦栏 setAlpha 写回都盖不住，所以原生那颗还露在 Dock 下面。两处失败是同一个根。
- 改法只贴吧分类 TiebaIcons+TiebaSpec+TiebaBaseColor：从格子祖先链逐层查直接子层认发布覆盖层（id 0x7f09106a 或结构 Lottie+TbImageView 两子层；容器 GONE 是 retail 模式退整格旧路不画不藏），直画覆盖层按饱和蓝范围裁原生蓝按钮（含白加号、裁掉容器下边距透明带）原样喂 Dock，动态图未必蓝时退墨迹包围盒裁真图；取完容器 alpha 压 0 藏原生那颗（不用 GONE，宿主气泡引导判容器 visibility；宿主不写容器 alpha 子层切换不会复活），底色复查每帧补藏，拆除还原原 alpha；缓存签名带可见子层类名+drawable 身份+尺寸，换图换肤重取；显示框中间格 38→40dp 照原生层宽。日志记覆盖层类名/id/尺寸/子层可见和藏没藏，认不到/裁不到记警告退旧路。共用层不动。
- 验证：桩编译（android.jar+Glass/UnifiedDock 桩，贴吧全文件）通过、git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，中间+不画勾；批准发版后看贴吧 Dock 中间是不是原生蓝底白加号、原生蓝按钮还露不露头、点中间还开不开发布器，日志「中间+ 路=原生发布覆盖层直画裁蓝底」和「原生发布覆盖层已藏」行能坐实。残留：覆盖层异步换动态图/换肤不触发共用层刷新，要等下次切格全量刷才重取，冷启动首帧图没就绪退旧字形、动画跟随落定全量刷会补上。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）小红书底色未去除+中间红底太窄

- 山口真机 0.2.211（2026-12-30 13:10）：小红书底色未去除，中间+的红底太窄了，和原生不像。要求改完告诉原因。只改小红书分类，本地改未推送未发版，版本号不动。
- 原因一（底色，官方包 9.60.1 拆包+旧日志实证，独立审计子 agent 只读复核同判）：内容外框本来就满屏——IndexView（DrawerLayout，背景 r_pa 纯色）内 ConstraintLayout 整屏，内容 FrameLayout 宽高 0 四边约束钉父层、底边已到屏底 gap=0，clip 已关；各页 fragment/列表在外框内部用 paddingBottom/留位给原生栏让位（94 个布局引用 45dp 栏高 dimen），卡片切在栏顶，Dock 后面露的是 IndexView 纯色。上一批 paveContent 只找原生栏祖先整宽高兄弟且要求 gap>2，整屏内容壳 gap=0 被排除、内层列表不在兄弟里，铺底从来没认到过；就算认到外框，负边距伸长+下内边距补同量也会把 match_parent 子页缩回去抵消。改法只小红书分类 XhsBaseColor：进原生栏父层子树（不进原生栏）限深限量找当前页真竖向滚动层（整宽高、显示中、横向在屏内、底差含 0 都认，横向分页器 RecyclerView 不认），底差=0 只关 clipToPadding 让条目填进下内边距条带、下内边距一律不动保末项原生停位，底差>2 负下边距伸屏底不补内边距、父布局忽略边距等 8 帧后改显式高度长高（ConstraintLayout 垂直偏置压 0 保顶边）；没认到滚动层退认底差约一栏高的内层页根同法伸，再认不到退回老兄弟铺底并警告记候选。外层整屏壳/IndexView 背景不动，滚动层 clipChildren 照原生条目不透顶栏。复查窗 60→240 帧（页 fragment 晚建），认到的层缓存弱引用、已铺好只廉价复核不重扫，日志记内层类名/id/底边/原底差/原下内边距/原 clipToPadding，逐格能判认到哪层，原值记账拆除还原（含显式高度）。
- 原因二（中间红底太窄，官方矢量实测）：原生 red_view_new_post_v2 红底 46x36dp 大圆角 squircle、白加号 15x17dp 笔画 3dp 方头；上一批显示框 40dp+存图红矩形 21.6x10.4 网格，实际只显示 36x17.3dp，高差一倍多，所以又窄又扁不像。改法只小红书分类：显示框格2 40→48dp，存图中间两态红底改 23x18 网格（显示 46x36dp、圆角 5.5 网格约 11dp），加号改填充矩形 15x17dp 笔画 3dp 方头，其它图标照旧、中间无文字照旧。
- 只改小红书分类 XhsBaseColor.java+XhsIcons.java+XhsSpec.java+STATUS.md，共用层不动，版本号不动 0.2.211/411，不推送不发版。git diff --check 通过、括号平衡；本地无 javac/android.jar 没做桩编译，本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看小红书五格 Dock 后面内容铺满没底色、滚到底末项停位照不照原生、中间红底宽高像不像原生，日志「底色复查」铺底=内层行类名/原底差/原下内边距能坐实认到哪层（市集/消息若是 RN 页认不到会警告记候选）。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）陌陌更多底色+小宇宙高亮+底色复现消失+更多底部被挡

- 山口真机 0.2.211（2026-12-30 13:07）：陌陌更多界面底色未去除，小宇宙高亮图标不对，其它界面底色或者导航栏底色会复现又消失，更多界面底部有一点被 Dock 挡住了。要求改完告诉原因。只改陌陌分类，本地改未推送未发版，版本号不动。
- 原因一（更多底色+复现消失，官方包 9.23.9 拆包实测）：更多页是 MyInfoLuaFragment，Lua 页内容异步挂上，常在切格复查窗（头 12 帧+60 帧判定）之后才出现，旧版复查结束没人再铺底，更多底色一直都在。宿主 MaintabActivity 帧配置也异步应用（mmutil 任务里 a(FrameConfig) 写包装层 tabbarColor 背景+窗口导航栏黑/白），包装层旧版只在当时正画背景时才登记写回拦截，当时透明没登记，宿主后写回底色/导航栏色就复现，下次切格复查才消失。改法只陌陌分类 MomoBaseColor：包装层无条件登记压透明（宿主写回直接吞）；绘制前守卫每帧廉价检查，导航栏色非透明当帧绘制前压回、包装层背景在画就清，页根签名变（Lua 内容挂上）或切格后 3600 帧内每 300 帧稀疏复查才重跑全量铺底，写只写差值；铺底负边距写了底还不动（父层忽略边距）逐级升级定高、再往祖先伸（不伸 tabcontent 本身），不再每轮写同一个边距干等；滚动层认法宽 75%→70%、高 18%→12%、深度 12→16、底差门 2→3 栏高，更多 Lua 短列表认得到。
- 原因二（小宇宙高亮不对，官方包 assets 实测）：小宇宙有两套资产，未选中 item_universe_nor_dark（150 帧序列图）/nor_light（与选中 light 同文件），选中 item_universe_dark/light。深色页未选中时 iv_tab 装 nor 资产，末帧还是未选中图，旧版把末帧当实心学进缓存，拖动高亮露错图；点过小宇宙选中资产加载后 dynamicFillIcon 重问才换对，没点过一直错。改法只陌陌分类 MomoIcons：url 带 _nor 不从这份资产学实心，实心用同主题已学到的选中资产末帧保留图，没有就离屏用宿主 SVGA 视图主动加载选中资产、轮询 drawable 就绪抓末帧，都取不到先用线框顶高亮标 stale 3 秒重试，不露错图；加载失败记警告。独立审计复核补三处：宿主 loadSVGA 只拼 svga/+路径不补后缀、映射表真实类名是混淆名 usecase.d 字段 c（TabBottomHelper/a 是 Kotlin 别名反射不到），兜底路径补 .svga 才加载得到；默认配置小宇宙选中资产是 dark、未选中 nor_light 同后缀 light 不是选中套，nor 期实心优先同主题保留图、其次另一主题、主动加载 dark；url 翻转与 drawable 换图不同步，缓存键带 drawable 身份、保留图同键稳定 800ms 才晋升，防旧资产末帧学进新主题。审计高风险一并修：大页滚动层内层卡片列表不认（防放宽认法误铺卡片）、守卫弱引用捕获+bar 回收自摘+teardown 后已 post 的 apply 不跑+导航栏压不掉退避 60 帧+Lua 未布局完签名重试最多 30 次、伸层底锚定（Frame/Relative/Constraint 底约束）不定高+定高最多补两次+祖先太窄不伸+一层伸不动不跳过其余目标、离屏待抓过期清理。
- 原因三（更多底部被挡）：下内边距旧版只补露出条约原生栏高 55dp，末项停 Dock 顶边（离屏底 72dp）下方约 17dp。改法：更多格（格4）下内边距补量至少 Dock 让开量 76dp（64+8+间隔 4），末项停 Dock 上方；其它格照旧只补露出条，没点名不动。
- 只改陌陌分类 MomoBaseColor.java+MomoIcons.java+MomoSpec.java+STATUS.md，共用层不动，版本号不动 0.2.211/411，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩，陌陌三文件）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看陌陌：更多页等 Lua 内容出来 Dock 后面内容铺满没底色、五格切来切去停一会儿底色/导航栏色还复不复现、没点过小宇宙直接拖胶囊过小宇宙高亮图标对不对（深色页看）、更多滚到底末项露不露得全，日志「守卫压回导航栏色」「主动加载选中资产 路径=…dark.svga」「选中资产末帧已抓」「底色复查实测」铺底行边距被忽略定高/更多让开能坐实。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）Muse 向下箭头抬太高不稳定

- 山口报（2026-12-30 12:52–12:53，截图 workspace/user/files/15324_0_n46p.jpg）：能看见这个向下的箭头吗？抬的太高了，其实也会回到低的高度，就是不稳定，你查查。只改 Muse 分类，arg30 不动，本地改未推送未发版，改完告诉原因。
- 原因（官方包 21.0.0.28.138 拆包+截图量测，独立审计子 agent 只读复核同判）：不是 0.2.211 聊天让开量直接抬了箭头——让开量改的是消息列表 PaddingValues，箭头原生 offset lambda 捕获的是 float bottomPadding（=对话框槽高+主题间距，默认主题间距 16dp），两者不共用。真根因是箭头钩子重复追加：A0B 的 restart lambda X/2I0 捕获 A0B 本次收到的 modifier，也就是已被本模块追加过对话框固定 offset 的链；滑列表让 A0B 自身状态失效 restart 时，宿主把旧链原样再传进 A0B，旧版钩子无条件再追加一份，箭头一截一截往上叠（截图箭头底边离 Dock 顶边约 163dp，按只加一份应约 89–105dp，高出约 58–74dp，量级正是一份 offset 的大部分）；父层 X/1Rb 重新组合传回原生链时又回到只加一份的低高度，所以太高、回低、不稳定是同一件事。初始 -32dp 学到约 -88dp 的跳变会让叠加量混合，guard 冷却旧版也清不掉已叠份数，都是叠加的放大项。
- 改法只 Muse 分类 MuseBarHook.hookScrollArrow：追加当前 offset 前先剥掉链里本模块以前追加的固定 offset 元素 X/3SF（X/3SE.A01 建的，认 x=0、y<=0、A02=true；原生箭头 offset 是 lambda 元素 X/3SD 不剥，align BottomCenter 不动），再追加当前一份，链里永远只有一份，箭头相对对话框照原生距离跟着整体同步抬高。防护冷却或不压原生时也先剥旧份再 proceed，真退回原生；offset 构造失败退回已剥干净的原生链不留叠加；proceed 抛错用剥干净的原生参数重试。日志记剥掉几份（第 1 次、份数变化、每 50 次）和最终 1 份，下次截图还高能分清是叠加没清还是原生 bottomPadding 变了。arg30 不动，对话框 offset 算法不动，聊天让开量公式不动，共用层不动。
- 验证：git diff --check 通过、括号平衡；本地不能完整编译，CI 才是完整构建。真机未验，不画勾。批准发版后看 Muse 聊天页滑列表出向下箭头：是不是停在对话框上方原生距离、反复上下滑还往不往上跑、回低高度后还稳不稳、对话框长高/审批出现时相对距离照不照原生，日志「回到底部箭头剥掉旧offset」和「最终=1份」行能坐实。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）丝目直播页上下滑动带出一块

- ✓ 已随 0.2.212 发版，山口 2026-12-30 19:46 真机确认「丝目也可以了」整家画勾，生效代码见顶部丝目画勾节；本节以下为当时本地批记录。
- 山口报（2026-12-30 12:56，截图 workspace/user/files/15325_1_xzku.jpg）：丝目这个界面顶栏有时候会多出一大块。13:02–13:03 纠正上一批判读：不是吧，横幅没问题呀；说了是偶发性，就是上下滑动的时候都带出来一块。按纠正重查：横幅本身没问题，不动横幅；问题是直播页上下滑动时，排行榜顶栏下面偶发带出一大块深色空区（截图约 44dp），横幅和列表在空区下面。只改丝目分类，本地改未推送未发版，版本号不动。
- 原因（官方包 5.18.0 fragment_stream 布局实测+代码判读）：直播页是 48dp 顶栏 + CoordinatorLayout，里面横幅区 AppBarLayout>CollapsingToolbarLayout（scrollFlags=scroll|exitUntilCollapsed，上下滑动时折叠/展开）+ SwipeRefreshLayout>RecyclerView 列表。上一批防顶栏透状态栏的顶裁认浮顶栏时没排除横幅区：滑动折叠时横幅区顶边上移穿过状态栏底，被误认成浮顶栏（整宽、高约 119dp 没过 137.5dp 门），内容顶界被抬到横幅区底边，祖先 Coordinator 的裁剪线跟着下移，顶栏和裁剪线之间没人画，就是滑动带出来的那块深色空区；横幅本身没坏，是被裁剪线挡在下面。更糟的是祖先裁剪只写不回落：滑动展开回来顶界恢复正常，旧裁剪不清除（复查窗只有切格后 300 帧，之后更没人更新），那块留着不自愈，所以是偶发、上下滑动都带出来。长高/负边距只动底边不动顶边、SwipeRefresh 指示器是转圈不是整块深色、背景层长高只垫条带，都带不出顶栏下这一块，逐一排除；独立审计子 agent 只读复核同判，补三条件缺一不可才偶发（横幅已加载显示、切格后 300 帧窗内上滑折叠过约 46dp、残留值看窗结束时折叠深度）。
- 改法只丝目分类 SimuBaseColor：①contentTopBoundary 浮顶栏认领沿超类链排除 AppBarLayout/CollapsingToolbarLayout 及其子类（可折叠内容区不是顶栏，横幅展开折叠全照原生、本身不动），直播页内容顶界回到排行榜顶栏底边，滑动折叠再也不会把裁剪线抬下去带出一块；②clipChainTop 祖先裁剪补齐回落档：祖先顶边已在顶界以下时，原生 clipChildren 开着的层裁回自身顶边（直播页 Coordinator 顶边正贴顶栏底边，滑动折叠时横幅/列表在顶栏底边收住、不越壳顶画到顶栏上，顶界回落也不留旧裁剪），原本就关的还原原 clipBounds 保原生探出，底边放行照进 Dock 条带不变；③顶裁日志带顶界来源层名/顶/底边，下次日志一帧定案是哪层抬的界。底色老铺底/整条链长高/首页卡片抬高/我的页顶栏原生不管都不动，共用层不动。
- 验证：git diff --check 通过、括号平衡；本地无 javac/android.jar 没做桩编译，本地不能完整编译，CI 才是完整构建。真机未验，不画勾。批准发版后看丝目直播页：上下滑动折叠/展开横幅区，顶栏下面还带不带出一块、横幅和列表收放照不照原生；各页上下滚顶栏/状态栏还透不透（我的页照原生），日志顶裁行顶界来源应是顶栏层或状态栏底、不该再出现 AppBarLayout。

## 未发版（叠在 0.2.211 之上，版本号仍 0.2.211/411，真机未验）Muse 文件三选项状态行跟随对话框抬高

- 山口报（2026-12-30 12:50，截图 workspace/user/files/15321_0_x5w1.jpg 和 15323_1_kg3w.jpg）：你发给我的文件有这三个选项，都会出现那一行，也要跟随抬高。文件分享/保存到 Google 云端硬盘/下载三个选项都会出现对话框下面那一行（正在准备分享…），也要跟随对话框抬高。要求改完告诉原因。只改 Muse 分类，arg30 不动，本地改未推送未发版。
- 原因（官方包 21.0.0.28.138 拆包定准）：状态行组件 X/1YO.A01(Composer,Modifier,状态X/0Ie,II)，状态枚举 X/1QL 五种文案（正在准备分享/正在保存到 Google 云端硬盘/正在下载/正在准备 PDF/正在下载为 HTML），三个选项共用同一行。唯一真调用处在对话屏 X/1RY，modifier=align BottomCenter+padding bottom=$composerHeight+8dp，原生贴在对话框顶边上方，是对话框的兄弟覆盖层、不在对话框整框里面。对话框被本模块 offset 抬到 Dock 顶边上方 4dp，状态行没人抬，还停在原生对话框顶边位置，正好落到 Dock 顶边被盖住只透出一行字。
- 改法只 Muse 分类 MuseBarHook：新增 hookFileStatusRow 钩 X/1YO.A01，suppressNative 时把同一份对话框 offset 放 modifier 链最外层，状态行跟随对话框抬高、相对位置照原生；本体见 $default args[4] bit1 就把 modifier 换回空链，必须同时清 bit1 不然 offset 被丢。状态为空照样抬不记日志，状态非空记「文件状态行跟随对话框抬高」带 offset/Dock 顶边/防护次数，钩子找不到或 offset 构造失败记警告不假装。防护同审批框口径：异常停用 10 秒退回原生，proceed 抛错用原生参数重试。arg30 底色代码不动，对话框 offset 算法不动，共用层不动。
- 验证：git diff --check 通过、括号平衡；本地不能完整编译，CI 才是完整构建。真机未验，不画勾。批准发版后点文件分享/保存/下载三选项看那一行是不是整行在 Dock 上面、贴对话框顶边上方，日志「文件状态行跟随对话框抬高」行能坐实。

## 0.2.211（2026-12-30 山口批准推版，真机未验）九个软件本地批+Muse首页内容原生距离/渐变恢复

- 山口批准（2026-12-30 12:36）：推 0.2.211 发版。版本 0.2.211 / versionCode 411，叠在 0.2.210 之上直推 main。真机未验，不画勾。本地不能完整编译，CI 才是完整构建。
- 本批：腾讯先锋画勾后删没必要代码和日志、丝目四界面采样让位整条链长高+顶栏透状态栏修（我的页顶栏原生不管）+我的页底让开、陌陌更多/直播底色+迟一拍+采样+首页/小宇宙拖动高亮、Muse 空间闪+Dock 还在、闲鱼动画+首页变箭头+消息页导航栏底色、联通底色+动画+中间商城文字、贴吧动画+各页铺底+中间原生蓝按钮、阿里云盘底色+拖动高亮对齐、小红书底色+中间原生宽圆角无文字、Muse 首页内容原生距离跟随+原生渐变模糊恢复。细节见下方各节。
- 真机验点：先锋照常没问题、丝目五格玻璃真内容/顶栏不透/我的页末项、陌陌五格没底色不迟一拍采样真内容拖动高亮对、空间不闪没 Dock、闲鱼动画/箭头/消息底色、联通底色动画商城文字、贴吧动画五格没底色中间蓝按钮不露头、阿里云盘没底色拖动不错位、小红书没底色中间宽圆角没文字、Muse 首页距离跟随渐变常在。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）Muse 首页内容距对话框跟随+偶尔掉底+原生渐变模糊时有时没有恢复

- 山口定（2026-12-30 12:25）：那要改。Muse 首页内容像原生距对话框跟随、对话框扩大内容上升、偶尔掉底修好；只在导航栏那条弄渐变模糊底色，其它界面不动。12:26 先说渐变模糊是自己加的、跟原生没关系，随即纠正：不对，原生自己就会有，Muse 原生自己就有渐变模糊底色，按原生恢复；补充：但是现在是时有时没有。要求改完告诉原因。只改 Muse 分类，arg30 不动。
- 原因一（原生渐变时有时没有，旧日志实证）：2026-12-28 01:26 日志里整宽渐变带 0,2497-1280,2772 高 85dp、brush X.3Qb，和对话框整列同矩形，独立审计对账：对话框 offset/整列绘制底移动期间它纹丝不动，是独立锚定屏底的原生导航渐变层，内容从它后面透过去渐隐。旧版 noteComposerRect 只认纯色段（solid=brush==null），渐变段直接落进底部底色带 pressBottomBaseNode 被摘渐变压透明；宿主写回、新节点、切页重建时又短暂出现，所以时有时没有，内容透底也怪。改法只 Muse 分类 MuseBarHook：Conversation 页整宽贴边、底贴屏底、高整列量级（实测 85dp，认 48..160dp）的渐变段认作原生渐变带，顶层名不矛盾或对话框 15 秒内在场才认防陈旧页名放行其它界面，不用陈旧整列顶/高做或条件，整段原生不动（不摘、不压 90%），已被摘过的按 NODE_ORIG_BRUSH/NODE_ORIG_COLOR 只还原一次并清登记请重画，不和宿主写回打架；不认新鲜度（认了静止重见又被摘）；空间详情排除，其它页底色带照旧压透明，其它界面不动。日志「原生渐变模糊底色已恢复」记页/矩形/还原与否。不是自己加渐变，是把原生那条还回去。
- 原因二（首页内容固定/不跟随/偶尔掉底，代码时序判读）：上一批让开量认视觉顶边+8dp、直接改已登记 PaddingValues bottom，但三处断点没堵：①视觉顶边只认 2 秒新鲜，首页静止不重画 2 秒一过让开量退回整列高估算（多抬约 37dp），下一次组合写成固定值，视觉段重见顶边没变又不更新；②聊天/首页列表认法要求顶层页面名带 Conversation，首页顶层名不一定带，漏认就当普通列表只给 Dock 让开量，内容掉最底下且参数不变跳过重组不再修正；③对话框在场只认视觉段 2 秒，静止后打第一行字列表先于对话框重组就漏认。独立审计数值对账补主断点：原生 bottom 84.61539dp 恰等于整列高，宿主原生让开量就是整列高，内容底原生停整列顶边距视觉框 26dp；旧视觉顶边+8dp 算约 162.5dp 比原生贴 18dp，退回估算 189dp 高 8dp 且固定，都不是原生距离；且反射改 PaddingValues final 字段 Compose 不知道、布局复用缓存测量，字段改了画面不动，直到滚动/重组才跳。改法只 Muse 分类：让开量改原生等效=原生 bottom+Dock 让开量（84.6+96=180.6），宿主原生 bottom 本就随对话框长高/审批变化，参数变触发重组、钩子每次在原生值上加恒定抬高量，扩大自动跟随，不依赖视觉认段/新鲜度/改 final；原生 bottom 读不到才退回视觉/整列估算。视觉顶边几何量认 30 秒、过期重见主动更新，列表认法页名 Conversation+对话框 15 秒内真在场也认，空间详情仍排除。
- 只改 MuseBarHook.java+STATUS.md，共用层不动，arg30 不动，版本号不动 0.2.210/410，不推送不发版。git diff --check 通过、括号平衡；本地无 android.jar 没做桩编译，本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看：Muse 首页内容距对话框是不是原生距离、对话框打多行扩大内容跟不跟随上升、静止一阵再打字内容还掉不掉底、导航栏那条原生渐变是不是一直都在（切页回来、静止滚动都看）、其它界面底色照旧，日志「原生渐变模糊底色已恢复」「聊天让开量跟随对话框更新」行能坐实；另盯渐变剥/链摘计数在 Conversation 页仍为 0（那两条剥除路日志实测为 0，本例走节点路；计数非 0 说明恢复被别的路摘掉，要在那条路同样豁免）。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）闲鱼动画还是没有+首页变箭头+消息界面导航栏底色

- 山口真机 0.2.210（2026-12-30 02:20）：闲鱼图标还是没有动画，消息界面导航栏底色未去除；02:23 补充：首页翻列表一段时间后会变成一个新的向上箭头图标，变化的过程有动画。要求改完告诉原因。独立审计子 agent 拆官方包 7.29.70 复核。
- 原因一（点格动画，拆包+代码判读）：动画层位置没错（格内 depth4 #tab_icon_animation，懒 inflate，alpha=0 不挡播），断点在取帧时序——setAnimation 异步加载 composition，层已显形但帧图暂时无墨迹时旧版 animIcon 不续命，共用层连续 12 帧不变早停（120Hz 只有 100ms）把跟随掐死在动画出画之前，之后动画在藏着的原生栏里自己播完，Dock 全程静态。改法只闲鱼分类：自己用宿主 Lottie 库按 pageParam.iconAnimationResId 逐帧画官方 json（home/fun/message 0.5 秒、account 0.67 秒），不依赖宿主层显形/加载时序；画不出来退回抓宿主层老路并记警告。播完本轮不重播，换格/间隔超 800ms 才新一轮。
- 原因二（首页变箭头，拆包实证）：滚动触发不切格，旧版没有启动逐帧跟随的入口，home2arrow/arrow2home 动画一帧不出；且首页实心缓存学成「本家实心图」后永不重问，宿主把 iconSelectedResId 改成箭头图 ic_tabbar_home_top_sel 后落定图也跟不上。真值在 pageParam.iconSelectedResId（FirstMainTabView.changeIndicatorIcon 改写，fromScroll 时 iconAnimationResId 改 home2arrow/arrow2home）。改法：dynamicFillIcon(0) 每轮重问实心（箭头/首页落定图跟上，FILL_CACHE 按 resId 分开存）；fillIconOverride 认选中 res 翻转边沿，动画 res 名与方向对上（滚动触发）才置待播并经 selectedChangedExternal 重开跟随自己播箭头动画，fromScroll=false 只换静态图时不播。
- 原因三（消息界面导航栏底色，代码时序判读）：消息页是 Flutter 页，页面异步起来，导航栏色和 Flutter 视口都可能在切格 60 帧复查跑完后才写/才挂上，旧版复查结束就没人压导航栏色、没人放视口占位；且 Flutter 视口旧版只认 pager 直接子层，多包一层就认不到。改法只闲鱼分类 XianyuBaseColor：消息格（格3）复查延长 720 帧，廉价守卫每帧压导航栏透明（已透明只读色不写），全量每 60 帧补放占位；FlutterSplashView 放宽到 pager 限深内任意层，底边还短于屏底按短缺再拉（上限三倍 reserve），日志记 Flutter 视口 depth/底边/下边距实测。
- 只改 XianyuSpec.java+XianyuBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩）通过、git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看：闲鱼点各格动画播不播、首页翻列表变箭头过程和落定箭头、回顶变回首页、消息界面导航栏底色还在不在，日志「自己播官方Lottie动画」「首页格选中图翻转」「Flutter视口=」行能坐实。残留：首页已箭头态再点首页格原生不播动画，自己播会播一轮首页动画，真机看是否明显。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）贴吧动画还是没有+只有首页去底色+中间原生蓝按钮

- 山口真机 0.2.210（2026-12-30 02:27，截图 15315_0_m77i 原生/15314_1_c4aw Dock）：贴吧动画还是没有，只有首页去除了底色，中间有一个原生的+图标也没有去除，把 Dock 中间的+符号改为原生的那种。原生截图看清：中间是蓝底圆角按钮+白加号；Dock 截图：中间黑细加号、原生蓝按钮在 Dock 下露头。要求改完告诉原因。
- 原因一（动画，官方包 23.0.1.0 反汇编实测）：两条动画路——动态图标时段内（canShowDynamicIcon 时间窗+全加载完）g=HomeTabWebpIcon 播 WebP 或 f 动态图、静态层 e 隐藏；平时 g/f 都 GONE，onTabSelected 走 p() 静态层 e 换选中图后 m(e) 跑 scaleX/scaleY/alpha 0.8→1、300ms 弹跳。0.2.208 批只直画 g/f/Lottie 层，平时全不可见返回空，通用轻帧栅格 e 的 drawable 原图不带缩放/透明变换，帧帧不变 12 帧早停，弹跳推不到画面。改法只贴吧：animIcon 认 WebP（Opt 套 g/Maintab 套 i）、Lottie（Maintab 套 e/f）、动态图 f，都不在直画静态层 e 当帧带当前 scale/alpha/pivot；animFollowFrames 90 覆盖 WebP 长动画，早停照旧。
- 原因二（只有首页去底色）：TiebaBaseColor 旧版只压祖先/兄弟色带透明、不动内容位置，pressTransparentBase 又关了共用铺底。首页内容天生铺满屏底所以干净，其它 tab 内容底停原生栏上沿，Dock 条带露窗口底色。改法只贴吧本家铺底 pave：栏祖先链整宽高兄弟里找当前页真滚动层（整宽高、底贴栏上沿、屏外预加载页不认），负下边距伸到屏底+下内边距补同量保末项原生位置、祖先 clip 关，补量封顶栏高+96dp，记账拆除还原；找不到滚动层伸整宽内容容器；已铺满量到屏底不动（首页）。复查日志加铺底行（铺哪层/底边/补多少），露出底条判据照旧不假报。
- 原因三（中间+）：旧判读只看了 icon_tabbar_add_n 白字形、漏了格内蓝底按钮层（模板引擎拼层），Dock 里一直是染皮肤色黑细加号；原生蓝按钮露头是宿主把原生栏 alpha 写回、栏底一截从 Dock 下露出。改法只贴吧：plusIcon 整格直画按饱和蓝像素范围裁原生蓝底圆角按钮（含白加号）原样用，裁不到退旧路记警告+格内层清单日志；中间格显示框 38dp 照原生宽（普通格 24dp）；TiebaSpec keepNativeBarAlphaZero=true 拦栏 alpha 写回，蓝按钮不再露头。
- 只改贴吧分类 TiebaSpec.java+TiebaIcons.java+TiebaBaseColor.java+STATUS.md，共用层不动，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+真实 Spec 接口抽取桩，贴吧四文件）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看贴吧点格动画播不播（平时弹跳/动态时段 WebP）、五格 Dock 后面内容铺满没底色、中间是不是原生蓝底按钮且 Dock 下不再露头，日志「动画帧直取」「中间+ 路=原生蓝底」「底色复查 铺底=」行能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）阿里云盘底色未去除+拖动高亮图标文字对不齐

- 山口真机 0.2.210（2026-12-30 02:29）：阿里云盘底色未去除，拖动高亮有问题，应该是图标和文字未对齐或者别的原因。要求改完告诉原因。
- 原因一（底色，官方包 6.22.1 activity_main 布局实测）：根是 ConstraintLayout，fragment_container 高 0、底约束 layout_constraintBottom_toTopOf 钉在 tabBarContainer 上沿，tabBarContainer 底接父层底（分隔线 1dp+TabLayout 50dp+下边距 6dp）。旧版 AliyunBaseColor 对 fragment_container 调 stretch 把高改 MATCH_PARENT，ConstraintLayout 不吃这一套，内容底纹丝不动停在栏壳上沿，Dock 条带露窗口底色；铺底内边距只补栏高 50dp、还差栏壳 7dp。改法只阿里云盘分类：反射改 fragment_container 约束底接父层底（bottomToBottom=0、bottomToTop=-1、高保持 0 约束撑满），原约束记账拆除还原，已接好不重复 setLayoutParams 免 60 帧重排；铺底内边距改补栏壳实测高保末项原生位；重接失败记警告退旧拉伸不假装。日志复查行带内容层约束和铺底内边距、露出底条实测。
- 原因二（拖动高亮对不齐，存图墨迹实测）：存图线框是描边（stroke 2.1），墨迹比路径外扩半个描边宽约 1.05 网格；实心是填充，墨迹止于路径。同画布直喂，胶囊边界内实心比边界外线框小一圈，拖动时图标在边界处错位、和文字色边界对不齐。文字两态色旧版没喂、靠图标主色推。改法只阿里云盘分类：AliyunIcons 实心填充后同色同宽（2.1）描一遍同路径，墨迹框与线框逐边重合（独立审计复核同判，归一缩放会变形弃用），首页门洞挖空内缩到线框内孔；animIcon 格数改数非 GONE 子层与共用层口径一致；AliyunSpec 喂文字两态色与存图同源（选中阿里云盘蓝 #1E6FFF、未选中内容色深浅同线框）。
- 只改阿里云盘分类 AliyunBaseColor.java+AliyunIcons.java+AliyunSpec.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩，阿里云盘四文件）通过、git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看阿里云盘三格 Dock 后面内容铺满没底色、末项露不露得全、拖胶囊过三格图标边界还错不错位、文字色边界跟不跟图标，日志「底色复查」内容层约束/露出底条行能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）小红书底色未去除+中间加号无文字改原生宽圆角

- 山口真机 0.2.210（2026-12-30 02:32，截图 15317/15316）：小红书底色未去除，中间的+没有文字，中间的图标也和原生的对不上，其它的图标照旧。原生截图中间是宽圆角红底白加号、无文字，Dock 是红圆加号加发布文字。要求改完告诉原因。
- 原因一（中间图标/文字）：存图 03-＋ 是红圆（官方矢量转换旧口径），原生现行是宽圆角矩形红底；中间格标签共用读法读到发布文字喂进 Dock，原生中间格没文字。改法只小红书分类：中间两态改宽圆角红底白加号（XhsIcons 中间元素改圆角矩形，显示框格2 40dp 照原生宽、普通格 24dp 照旧，其它图标不动），XhsSpec.cellLabel 格2 压空不加字。
- 原因二（底色）：旧版 XhsBaseColor 只清整宽矮兄弟/祖先+导航透明，内容停在原生栏上沿，Dock 条带那截露出整屏祖先/窗口黑底，判定 onlyFullscreenAncestorsDrawn 还把整屏祖先免判报干净。改法：祖先链每层认整宽高内容兄弟（宽≥屏宽90%、高≥屏高40%、底差在栏高2.5倍内，不进原生栏子树），负下边距伸到屏底、下内边距补同量保末项原生位，祖先壳底短同法伸长、clip 开放，原值记账拆除还原；判定加量内容底到屏底差≤2px，没认到记整宽候选名单/尺寸/底边并警告，不再免判。
- 只改小红书分类 XhsSpec.java+XhsIcons.java+XhsBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。git diff --check 通过、括号平衡，本地无 android.jar 没做桩编译。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看小红书 Dock 后面内容铺满没底色、中间是不是宽圆角红底白加号没文字、其它图标照旧，日志「底色复查」铺底行内容底/露出底条能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）联通底色未去除+图标动画+中间 tab 没文字

- 山口真机 0.2.210（2026-12-30 02:24）：联通底色未去除，图标原生也有动画，中间的 tab 怎么没有文字了。要求改完告诉原因。
- 原因一（底色，旧日志+代码判读）：旧版 UnicomBaseColor 只压祖先 2 层（高≤1.5 栏高）+导航栏透明，内容停在原生栏上沿（2026-12-27 日志栏 @2559 高 213、屏高 2772、父链 MainTabView<RelativeLayout<MyFragmentTabHost#tabhost<CustomLinearLayout<ContentFrameLayout#content），Dock 条带露出整屏祖先/窗口白底；复查判定 onlyFullscreenAncestorsDrawn 把整屏祖先算「不是底条」报干净，画面底色还在日志说没事。独立审计补实测官方包 main_layout：MyFragmentTabHost 背景 theme_color 纯白全屏、内容 LinearLayout 底部垫 50dp 空白 View，tabcontent 被顶在栏上沿，白带是 TabHost 白底透过透明栏和空垫露出。改法只联通分类：按类名认 TabHost 压透明登记写回拦截；50dp 空垫高度归零让 weight 的 tabcontent 填到屏底；祖先链子树认 tabcontent 负下边距伸屏底、下内边距补同量保末项、clipToPadding 关，原值全记账拆除还原；判定改量 tabcontent 底到屏底差，没认到记祖先子层名单/尺寸并警告，不再整屏祖先免判。
- 原因二（动画）：联通没接 animIcon，点格走通用轻帧按面积认最大 ImageView 只栅格 drawable，图标层本身缩放/位移变换不在 drawable 里，每帧同一张静态图。独立审计补：官方包有 res/anim/scale_anim.xml（scale 1→0.6 reverse 旧式 Animation），不改 getScaleX、通用捕获和 layer.draw 都不带它。改法：UnicomIcons.animIcon 直画图标层当帧（大图标层可见画大图标层，否则 main_tab_*_imageview），带属性 scale/translation/alpha 并手动叠图标层及父层旧式 Animation 变换矩阵，裁 4dp 内边距与两态同画布，空帧返回 null 保上一帧，日志记旧式动画有没有；UnicomSpec 接 animIcon，拖动露落定末帧照统一口径，动画帧不进实心缓存。
- 原因三（中间没文字，官方包 13.3 main_tab.xml+旧日志判读）：中间商城格 main_tab_shop_textview 文字「商城」在布局里，旧日志标签读到商城、大图标层 main_tab_shop_big_icon 196x196 可见。大图标模式宿主藏文字层（文字还在不可见），共用读法只认可见文字读空，旧 cellLabel 兜底 hasText 不查可见性、见文字还在返回 null 不补，标签空了。改法：按 main_tab_shop_parent_layout 认商城格（不靠格序），文字层可见有字用原生、藏了/空了补「商城」。
- 只改联通分类 UnicomSpec.java+UnicomIcons.java+UnicomBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+真实 Spec 接口桩，联通四文件）通过、git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看联通五格 Dock 后面内容铺满没底色、点格图标动画播不播、中间商城文字回来没有，日志「底色复查」铺底行 tabcontent 底/露出底条、「动画帧直画图标层」行能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）Muse 空间点进去一直闪+Dock 还在

- 山口真机 0.2.210（2026-12-30 02:15）：做的那些空间，点进去会一直闪，不知道是哪里影响到的；02:16 补充：点进这些空间 Dock 怎么会在。要求改完告诉原因。独立审计子 agent 只读复核同判。
- 原因一（闪，代码判读，无新日志）：几何认框 hookBottomBaseNode 钩每个背景节点绘制，唯一门槛 suppressNative，没有页面门槛、没有对话框在场门槛。空间详情页没有对话框，底部宽段（工具条/卡片/页脚条）被 noteComposerRect 误认成对话框（宽八成/贴边/高 36-520dp/底边在 Dock 带附近），全局单值 lastRelayoutHeightPx 被两个高度不同的宽段轮流覆盖，每帧判定高度变了、每帧请整窗 requestLayout+invalidate，重排后又绘制再触发，自 sustaining 循环整页闪。叠加：底部底色带压透明每次 changed 都无条件请整窗重画（pressOpacity90 有同节点只请一次守卫、这条没有），宿主写回颜色就写回-重压-重画循环；宽段 90% 防线误认底部卡片压 90%；状态胶囊几何兜底误认顶部居中元素；聊天列表判据认陈旧页名 CURRENT_PAGE（进空间不更新、还停 Conversation），空间页列表被误判聊天列表、让开量随新鲜度窗口振荡。
- 原因二（Dock 还在，拆包+旧日志判读）：显隐只跟 pillVisible，旧日志 pillVisible 从没变过 false。空间详情是二级页，原生 pill 被详情页盖住、pillVisible 不变，我们的 Dock 层挂在 decor 最上层没人盖，就露在空间页上。精确信号在 pill 宿主 lambda X/10V 捕获的 topNonOverlay delegate（官方包拆包字段），getValue 是当前顶层页面 key，进空间详情是 ArtifactsDetailScreenKey。
- 改法只 Muse 分类 MuseBarHook+MuseDockController：①X/10V.invoke 时读 topNonOverlay 实测顶层页面，空间相关 key（ArtifactsDetail/SpacesModal/PeerSpace/SavedSpaceAudience/SpaceInvite）藏 Dock+挡板，回到 tab/聊天页恢复跟随原生 pill 显隐，读不到记警告；②空间详情页整套几何认框跳过（不误认对话框/底色带/胶囊，不请整窗重画重排），节流日志记跳过证据；③对话框几何认框加在场门槛——精确钩子（整框 Box/整列链/审批 banner）3 秒内真命中过或已认准节点才认，宽段 90% 防线同门槛，状态胶囊几何兜底只在胶囊精确作用域 3 秒内命中时跑；④底部底色带重画改同节点只请第一次、写回日志节流（1 次和每 50 次）；⑤请宿主重画/重排合并节流 250ms 尾随一次，断重绘循环；⑥聊天列表判据排除空间详情和顶层页面实测不是聊天页的陈旧页名。arg30 底色代码不动，对话框抬高/90% 不透明/审批跟随/首页内容让开量不动，共用层不动，其它二级页显隐不动。
- 只改 MuseBarHook.java+MuseDockController.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+最小桩，Muse 五文件）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后点进空间看还闪不闪、Dock 还在不在，退回聊天/各 tab 看 Dock 回来没有、对话框抬高和 90% 还正不正常，日志「顶层页面=」「空间详情页几何认框已跳过」行能坐实信号真读到了。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）陌陌更多/直播底色+其它界面迟一拍+采样+首页/小宇宙拖动高亮图标

- 山口真机 0.2.210（2026-12-30 02:07）：陌陌，更多/直播界面底色未去除，其它界面会迟一拍，采样好像有点不正常，首页/小宇宙的拖动高亮图标不对。要求改完告诉原因。
- 原因一（直播底色，官方包 9.23.9 布局实测）：直播页 molive_fragment_live_main 是 ScrollViewPager，子页 molive_fragment_live_home_sub_fragment 里 MoliveBubblePullRefreshLayout 包 MoliveRecyclerView（match_parent）。下拉刷新壳按自己尺寸量列表、忽略列表边距，上一批负边距写在列表上底纹丝不动，内容停原生栏上沿，Dock 下半截底色还在。改法：列表父层是 PullRefresh/SwipeRefresh 壳时负边距写在壳上整壳伸进露出条、列表 match_parent 跟着长，下内边距仍补列表保末项；壳已到屏底列表还短时列表定高补满（原高记账拆除还原）。
- 原因二（更多底色，代码判读）：更多页列表内容短、不可滚动，旧认法 canScrollVertically 门把真列表挡掉没人铺底。改法：认法去掉可滚动门、宽门 80%→75%、高门屏高 25%→18%，横向列表按 LayoutManager 方向排除不铺横条；没认到时日志记近底宽层候选（类名/尺寸/底边/可滚），下次日志能定位是哪层。
- 原因三（其它界面迟一拍，时序判读）：切格通知下一帧合并到时新页还没布局，铺底扑空，旧版只在 12 帧后验一次补上，底色先露约 12 帧。改法：复查改头 12 帧内第 1/2/3/5/8/12 帧验、写只写差值，新页布局一落定下一验点就铺上；前两个验点量到干净也不停（可能量的是旧页已铺满，停了新页没人补、衬底串旧页），至少验满第 3 帧才允许干净停；12 帧还没净等 60 帧判定记日志。独立审计子 agent 复核四问同判。不恢复 60 帧逐帧写（底色连屏幕闪的旧根源）。
- 原因四（采样不正常）：Dock 条带里没内容可采——更多/直播内容没铺进条带、其它页迟一拍才铺，采样画师只画宿主树不画窗口背景，条带那截采到透明空层，玻璃整条纯色发白。改法除铺底修好外加条带衬底：当前页背景（页根或整页子层背景，纯色复制色值、drawable 复制 constant state）延伸到 draggable_content，内容没填满时采样采到页真背景；衬底只垫背景，判定仍量滚动层底，不冒充内容铺满，拆除还原原背景。
- 原因五（首页/小宇宙拖动高亮图标不对，旧日志+共用层门判读）：冷启动首页就是选中格，SVGA 还没加载完本家实心取不到，通用选中捕获先把格内 bubble_temp_img 满幅图学进实心缓存（2026-12-29 日志格0 实心=选中捕获）；小宇宙切深浅资产 url 翻转两态抓空时同理。共用层实心门排除选中捕获来源，本家实心之后再也不被问，错图锁死在拖动高亮里，其它格实心先由本家学到所以正常。改法只陌陌分类：MomoSpec.dynamicFillIcon 格0/格3 每轮刷新重问本家实心（MomoIcons 有缓存命中只是查表），SVGA 加载完换成本家末帧，取不到保留旧图。共用层不动。
- 只改 MomoSpec.java+MomoBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看陌陌五格：更多/直播 Dock 后面内容铺满没底色、切格底色还迟不迟、玻璃采样是不是各页真内容、拖胶囊过首页/小宇宙高亮图标对不对，日志「底色复查实测」铺底行伸壳/衬底/候选能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）丝目顶栏内容透状态栏+我的页底内容被 Dock 挡

- 山口真机 0.2.210（2026-12-30 02:04）：丝目顶栏内容会透过状态栏了；02:05 补充：我的界面最下面内容会被 Dock 挡住。要求改完告诉原因。
- 原因一（顶透，代码+官方包布局判读，无新日志）：为让滚动内容进 Dock 条带，旧版把最深滚动层和祖先到页根的 clipChildren/clipToPadding 全关——上下一起放行，滚动时内容越过滚动层顶边，透到顶栏和状态栏下面。共用层只压导航栏透明、没动状态栏色也没加全屏布局标志，透的是内容自己越界画进状态栏区，不是 HoverBar 把状态栏改透明；独立审计子 agent 复核同判。
- 原因二（我的页底挡）：我的页页根就是 ScrollView（fragment_mine），下内边距只补原生栏高 55dp，滚动末端内容底停屏底上方 55dp；Dock 高 64dp+离底 8dp=72dp，最下面约 17dp 正好压在 Dock 后面。
- 改法只丝目分类 SimuBaseColor：①滚动层/页根滚动层加 clipBounds 只裁顶边（原生 clipToPadding 开着时裁到上内边距下照原生、没开裁层顶，页根原值在 pave 关它之前先记账），左右和底边放行（底放行按到屏底实际短缺、至少一栏高，长高失败时条带不被裁）照进条带，clip 全关口径和采样不动；原 clipBounds 记账拆除还原，尺寸变每帧差值更新，首次套裁请父层重绘清残留。②页根滚动层下内边距改补 Dock 让开量 76dp（72+间隔 4，末项停 Dock 上方 4dp），其它页页根照补 55dp 保布局原生；复查 padOk 判据按页型分 76/55 不假警告，日志页根下内边距行写应补值、让位链行带滚动层顶边/上内边距/原 clipToPadding/顶裁和下内边距实测，透顶若残留能一判是溢出还是整层上移。底色老铺底、整条链长高、首页卡片抬高、共用层不动。
- 山口补充（2026-12-30 02:11）：就是都会顶栏都会透过状态栏呀，我的界面顶栏不用管，原生就行。范围按此调整：所有界面顶栏透状态栏都修，我的界面顶栏原生不动——页根滚动层（我的 ScrollView，格4）去掉顶裁、已套过的还原原 clipBounds，底边放行和下内边距 76dp 不变。其它界面上一版只裁最深滚动层自身顶边不够：动态页官方布局列表整高、顶边就在状态栏区且顶栏浮在列表上，SwipeRefresh 等壳层子层、背景衬底层、首页无滚动层直属卡片/背景层也能越顶。改法补齐：非我的页页根只裁顶边；滚动层整条链裁到状态栏底边/浮顶栏底边（状态栏底边量窗口 inset 与可见区顶、量不到退系统资源，顶栏认近顶整宽矮兄弟层，空状态整高层不认），祖先壳层只在自身越过顶界时裁免切原生探出；背景衬底只裁到状态栏底边（顶栏后照原生）；无滚动层页顶栏本身不裁、其余整宽直属内容层越顶才裁。底边一律放行照进 Dock 条带，日志复查行加顶裁状态栏底/内容顶界/目标顶/裁层数，我的页记顶栏原生不管。
- 只改 SimuBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩）通过、git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后丝目各页上下滚看顶栏/状态栏还透不透（我的页顶栏照原生不看）、我的页滚到底最下面内容露不露得全、Dock 玻璃采样照不照常、列表左右边缘阴影角标有没有被切，日志「让位链」与「顶裁」状态栏底/内容顶界/裁层行能坐实。连带发现未扩范围：内层列表（消息/动态/直播）下内边距补 55+原值，滚到底末项同理可能被 Dock 挡约 17dp，山口没点名本批没改，等他定要不要其它格也补 76+原值。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410，真机未验）丝目四界面采样还是不行：让位整条链长高

- 山口真机 0.2.210（2026-12-30 01:56）：丝目怎么四个界面的采样还是不行。五格首页/消息/动态/直播/我的，只有直播采样正常。要求改完告诉原因。
- 原因说清（官方包 5.18.0 布局+代码判读，无新日志）：上一批放宽滚动层认法没用，根因不在认不到，在让位没真生效。旧版只让最深滚动层负下边距、祖先只关 clip；父层是 SwipeRefreshLayout 时布局根本不看子层边距，负边距写上层底纹丝不动（动态 RelativeLayout>SwipeRefresh wrap>Recycler wrap、直播 Linear>Coordinator>SwipeRefresh>Recycler match_parent 都是这套）；lp.height 是 match_parent/wrap 的层旧版只记警告不补高，固定高补高公式还逐帧重算会振荡。首页是卡片页没有滚动层、我的页根就是 ScrollView，旧版两处直接跳过没人让位。直播看着正常是封面图彩色、内容底压到 Dock 上半截加模糊，不是条带真有内容；其它四页内容停在原生栏上沿，Dock 条带采到透明空层，玻璃整条纯色。
- 改法只丝目分类 SimuBaseColor：整条链逐层验底逐层长到屏底（页根子层→最深滚动层，外层先长、内层 match_parent 随外层长不双补）；每层先负下边距试一帧，底还短说明父层忽略边距，lp.height 改实测高+短缺量定死（match_parent/wrap/固定高都补，LinearLayout weight 清零、ConstraintLayout verticalBias 归零保顶边不动，FrameLayout 底重力层不长高顶走顶边）；边距/高/weight/bias 原值全记账拆除还原，首页卡片层边距仍归卡片抬高管不抢写。壳层里有贴底控件（直播 Banner）时跳过壳只长内层，不把贴底控件顶到 Dock 后面。没有滚动层的页找整页背景层（整宽、近整高、无字、带背景/图片、叠放父层或末位子层）同法长到屏底，卡片层本身不长。页根 ScrollView 不再跳过：clip 关、内容子层带背景且底短时子层长到页高。滚动层候选宽 90%→85%、壳递归宽 80%→75%（20dp 边距列表旧版差一线认不到）。复查日志加「让位链」逐层底边，下次日志能坐实哪层没长到屏底。底色老铺底生效套、首页卡片抬高、共用层不动。
- 独立审计复核后补修：首页卡片层整层跳过让位链（长高步会把抬好的卡片顶回屏底）；底锚定/居中层不走负边距试探（整层下移不是长高），改边距减短缺+高度加短缺同一步顶边不动；weight 层跳过边距试探免兄弟一起长，边距量只减短缺不超冲；固定高定死记 decor 高，decor 变高允许重定；条带像素衬底——有滚动层也找整页背景层长到屏底（一页只长一层、15 帧扫一次），没有背景层把宿主窗口背景延伸到页根让条带采到真底色不刷猜测色；SwipeRefresh 真滚动子层结构认法不看几何门；贴底控件检测放宽递归两层不限宽；页根滚动层只处理 ScrollView/NestedScrollView 不长列表项；祖先 clipToPadding 记账拆除还原，预加载/转场旧页不让位不覆盖诊断。
- 只改 SimuBaseColor.java+STATUS.md，版本号不动 0.2.210/410，不推送不发版。桩编译（android.jar+Glass/UnifiedDock 桩）通过、git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后切丝目五格看 Dock 玻璃里是不是各页真内容模糊、首页卡片位置动没动、我的页末项位置，日志「让位链」和「条带覆盖层」行能坐实。

## 未发版（叠在 0.2.210 之上，版本号仍 0.2.210/410）腾讯先锋画勾+删没必要代码和日志

- 山口真机 0.2.210（2026-12-30 01:53）：先锋没问题了，画勾。生效代码记清：认栏 TxfSpec 锚点 GamerBottomTabLayout#home_bottom_tab、pressTransparentBase=true、accent=0xFFCCFE4F；选中/文字色 TxfHighlight 钩 CommonTabLayout.m(int,boolean)、getCurrentTab() 实测选中格、tv_tab_title 当前色实测两态色；两态图 TxfIcons 实体 a()=选中/e()=未选中直取、社群格 d() APNG 合成末帧绿气泡；底色 TxfBaseColor 老办法三件（负边距让位+摘孪生层同宽差≤8px/高≤1.8栏高/重叠≥60%+全宽容器长高顶走停长还原）、滚动层下内边距 Dock 让开量（底边到 Dock 顶边+4dp）、切格 60 帧复查、导航栏每帧压透明、绘制前轻清防闪。以上生效机制本批一件不动。
- 山口定（2026-12-30 01:54）：可以把先锋没必要的东西删掉了，包括日志那些；担心误删，删前逐项核对生效代码。删的只有：成功/信息日志（切格实测、钩子已挂、文字色实测、绘制前清层数、内容让开量、底色复查实测、图标直取命中）和只为日志存在的记账（logTruth 整套判定行、clearanceLogged、displacedThisRound、applyErrors、frames、lastLoggedPair、nameOf、drawableColor、stringMethod、clearBarTwin 返回计数）、过时历史长注释（压成生效代码说明）。失败警告保留（钩子没挂上、getCurrentTab 读不到/越界、文字色读不到、图标直取失败/URL 路、绘制前异常、长高顶走、复查动作异常），以后出问题日志还能判。先锋五文件 1358→1100 行。
- 只改腾讯先锋分类五文件+STATUS.md，版本号不动 0.2.210/410，不推送不发版。git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。本批删除真机未验，等山口批准再发；装上先锋照常没问题就是删对了。

## 0.2.210（2026-12-29 山口批准推版，真机未验）审批框跟随抬高+先锋底色闪+丝目采样+陌陌全查+Muse首页内容+五家存图标

- 山口批准（2026-12-29 22:41）：推 0.2.210 发版。版本 0.2.210 / versionCode 410，叠在 0.2.209 之上直推 main。真机未验，不画勾。本地不能完整编译，CI 才是完整构建。
- 本批：Muse 审批框跟随对话框抬高、腾讯先锋导航栏底色闪绘制前清、丝目其它 tab 内容铺进 Dock 条带采样、陌陌五大类全查（白底条铺底/切格慢/闪/多余图标/删没必要代码）、Muse 首页内容让开量跟随对话框、五家（小红书/阿里云盘/快手/抖音/番茄）换上以前存的图标+抖音朋友格头像覆盖。细节见下方各节。
- 真机验点：别的对话审批框整块在 Dock 上面、先锋切格底色还闪不闪、丝目各 tab 玻璃真内容、陌陌五格没白条切格慢不慢闪不闪多余图标、Muse 首页内容距离和跟随、五家存图标样子、抖音朋友格头像覆盖。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）五家换上以前存的图标+抖音朋友格头像覆盖

- 山口定（2026-12-29 22:31）：小红书、阿里云盘、快手、抖音、番茄五家换上以前存的图标；22:31 问抖音朋友 tab 有朋友更新时会出现头像图标、不能固定怎么弄；22:32 确认正常时用刚换上的存图、有更新时头像覆盖。要求改完告诉原因和每家用的哪套。
- 原因说清：这五家原生底栏只有文字、没有图标两态可取，旧版靠通用学图从原生格子裁图，学不到真图标（裁到文字/空图/错层），所以图标一直不对。以前存的图在 icons-svg 归档里两态齐全，本批把存图路径逐字嵌进每家自己分类、两态直喂 Dock，通用学图不再碰这五家图标。存图黑/currentColor 是旧渲染层着色口径，新 Dock 位图原色不动，线框按宿主深浅烘焙内容色（深 0xFFEDEDED/浅 0xFF161616），选中品牌色原样烘焙，文字色跟图标主色；显示框恒 24dp、栅格 48dp 像素。格数与存图套数对不上时不喂存图、记警告走通用取图，不拿错格图冒充。animIcon 守选中图，通用动画帧抓不拿原生文字裁图换掉存图。快手 desc 旧写底部四格与存图/原生五格对不上，顺手改底部五格。
- 每家哪套：小红书=官方矢量转换五格两态（首页/热门/＋/消息/我，热门官方 PNG 原图描摹，选中小红书红 #FF2442，中间＋红底白加号两态同图）；阿里云盘=通用字形库三格两态（首页/文件/我，选中烘焙阿里云盘蓝 #1E6FFF，首页选中门洞挖空照存图 mask）；快手=Remix Icon A 套五格（首页/精选/＋/消息/我，山口 2026-12-16 选定、精选 sparkling-2，选中快手橙 #FF4906，中间＋官方橙块白十字两态同图）；抖音=Remix Icon A 套五格（首页/朋友/发布/消息/我，选中抖音红 #FE2C55，中间发布官方双色造型两态同图）；番茄小说=Remix Icon A 套五格（书城/短剧/赚钱/书架/我的，选中烘焙番茄红 #F8463C）。
- 抖音朋友格头像不能固定的原因：头像是原生动态内容，谁更新换谁的脸、没更新就没头像，固定成一张图必然错。本批 DouyinFriendAvatar 每轮刷新在原生朋友格附近认当前头像层（官方包 41.7.0 线索 friendTabPopInfo.avatarList/FriendUpdatesIconMultiAvatarRenderState，单张/多张拼图整层原样取），按照片判据验层（不透明覆盖≥35%、颜色桶≥28、有饱和色，普通字形覆盖低颜色少认不进），有头像两态都用头像覆盖存图 group、没有回存图、头像消失不留旧图；dynamicFillIcon 只朋友格每轮重问选中图，头像来去都跟上。候选层类名/id/尺寸/覆盖/色桶记日志，认错认漏下次日志能定位到层，不靠猜层名。
- 只改五家自己分类（XhsIcons/AliyunIcons/KuaishouIcons/DouyinIcons/DouyinFriendAvatar/FanqieIcons 新增+五家 Spec 接线）+build.sh 白名单六文件+STATUS.md，共用层不动、底色/角标/标签/点击/收圆不动，版本号不动 0.2.209/409，不推送不发版。验证：嵌入路径与 icons-svg 存档逐字对账五家缺失 0；六新文件+五 Spec 用 android.jar+真实 Spec 接口抽取桩编译通过；git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；装上看五家未选中/选中/拖动露选中是不是存图样子、中间格、深浅色、文字色、角标还在不在，抖音朋友格正常是不是 group 图标、有朋友更新时是不是换成头像、更新没了回不回存图，日志「存图标喂 Dock」「朋友格出现朋友更新头像/头像消失」行能坐实。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）Muse 首页内容固定抬高/不跟随对话框扩大/偶尔跑最底下

- 山口报（2026-12-29 21:55）：muse 首页的内容抬高成固定了，而且有点高（相比较于原生和对话框的距离），没有像原生那样对话框扩大的时候内容会跟随上升，还有偶尔会跑到最底下。要求查完修改后告诉原因。
- 原因说清（三件同源）：①太高——聊天让开量旧版按对话框整列背景节点高算，旧日志实测整列高 85dp（含对话框上下留白），视觉输入框只有约 48dp，让开量多算约 37dp，内容底距视觉对话框顶比原生多一截。②固定不跟随——让开量只在 LazyColumn 组合时写进 contentPadding；对话框长高后旧版只 requestLayout 请重排，Compose 布局重跑但列表参数不变跳过重组、钩子不再被调，让开量停在首次组合的固定值，对话框扩大内容不上升。③偶尔跑最底下——首次组合时对话框还没量到高，旧判据要求已量到才按对话框让开，没量到只给 Dock 让开量且之后不再修正；两段背景节点（整列 85dp/视觉 48dp）轮流覆盖单段高让开量跟着翻；内容让开防护一命中本进程永久停用。原生距对话框的精确间距本批没拆包证实，沿用内容底停视觉顶上方 8dp，画面为准。
- 改法只 Muse 分类 MuseBarHook：实测认视觉输入框段（左右内缩、底贴整列底、顶在整列顶下方、高小于整列），只登记视觉顶边不学原生底边不覆盖整列高；让开量按视觉顶边算（审批新鲜认审批顶边），量不到才退回整列高估算；已应用到聊天列表的 PaddingValues 对象登记弱引用，视觉顶/审批顶/整列高变化时直接改其 bottom 到新让开量再请重排，改字段失败记警告不假装跟随；聊天列表判定不再要求首次已量到高（页名 Conversation 或原生 bottom>=40dp 且对话框刚量到），先估算让开并登记、量到后修正；内容让开防护改 10 秒冷却重试不永久停用。arg30 底色代码不动，对话框 offset/90% 不透明/审批跟随抬高不动，共用层不动。
- 只改 MuseBarHook.java+STATUS.md，版本号不动 0.2.209/409，不推送不发版。git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾；批准发版后看 Muse 首页内容距对话框是不是回原生距离、对话框打多行扩大内容跟不跟随上升、还偶不偶尔跑最底下，日志「聊天让开量跟随对话框更新」行能坐实跟随更新了多少。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）陌陌五大类全查：白底条/切格慢/闪/多余图标/删没必要代码

- 山口报（2026-12-29 21:46 截图+日志 hoverbar-log-1229-2145）：陌陌 Dock 下半截白色底条；21:47 反正陌陌很多问题，按统一清单五大类全查；21:48 切换 tab 没反应、底色连屏幕一起闪、应该多了很多没必要的代码、仔细点查；21:49 首页和小宇宙有多余图标，21:50 没叠着、点击时能看见。Gemini 两次 503 没核成，另起子 agent 独立审计四文件+日志+截图，结论与本批互核。
- 五大类判读：①认栏认全基本没问题——锚点 tabwidget 精确、5 格标签全、选中 0→4→3→2→1→0 全对、点格转发 performClick=true；切格不是点不通，是慢约 1-2 秒（格1 点击 21:45:05、高亮日志 21:45:07），慢在底色复查每切一格跑满 60 帧反复写背景/边距/导航+日志刷屏。②底色没去净——包装层/分隔线/原生栏/导航都清了，内容底停 2587/2772 露 185px 白条：主布局 tabcontent marginBottom=栏高，内容停栏上沿；老铺底铺的是页内 ScrollViewPager#pagertabcontent 只拉长 pager 视口、真列表没动，还报「滚动层底已到屏底」与露出 185px 同行矛盾、稳定 12 帧提前停；切格后每格报父层没认到整宽内容层。③角标没问题——截图 7/22/3 与日志全对、格2 实测 25→22，陌陌无角标代码靠共享读法是对的。④日志警告说真话但有假话矛盾和刷屏（181 行约 9.8 万字，共享层全量明细 24 次）。⑤拖动通（拖到格4 松手切页），格1 动画跟随 15 帧变 2 帧早停、其余格 42 帧截断 120 帧 SVGA。
- 多余图标原因：陌陌没本家动画取图，点击动画跟随走通用轻帧，SVGA 播放/重载时 iv_tab 空图、通用兜底认藏层 bubble_temp_img 满幅图推上画面，墨迹框与本家图对不齐所以没叠着、点击时看见；首页实心来源选中捕获、小宇宙 url 翻转两态抓空且空图覆盖好图缓存，这两格最容易露。
- 改法只陌陌分类：底色——按 id 精确认 tabcontent，在它里面找当前页真竖向滚动层（排除 ViewPager/ScrollViewPager，取最深层防双补），负下边距伸到屏底+下内边距补同量保末项原生位置、开祖先 clip，不动 tabcontent margin 保底部控件原生位置；复查只切格当帧+约 12 帧验、没净再约 48 帧，写只写差值、导航只在非透明时压、终局日志只读不写，不再 60 帧反复写（切格慢和闪的本家 contributor）；认不到记兄弟层名称/尺寸/底边/可见性。图标——本家 animIcon 直画 iv_tab 当前帧、抓空回落本家末帧绝不返回空认 bubble；animFollowFrames 150 覆盖 120 帧；抓空/未加载保留旧好图+3 秒重试，不覆盖缓存。删没必要代码——文字两态色整套（每格选中色不同单对色表达不了、日志两态都黑从没成功、文字跟图标主色本就对）、scanSvga/scanLabel/drawIcon 兜底（反射路子日志实测通）、sortKey、分隔线几何扫（共享已清）、清 DecorView（铺底后露不出、清它切页闪）、State 计数记账；四文件 1055→约 950 行。共享层问题单标未动：通用轻帧藏层兜底、实心优先排除选中捕获、全量明细刷屏、动画早停判据。
- 只改 MomoSpec/MomoIcons/MomoBaseColor+STATUS.md，版本号不动 0.2.209/409，不推送不发版。git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，等山口批准再发；装上看陌陌五格 Dock 后面是不是内容铺满没白条、切格还慢不慢、底色还闪不闪、点首页/小宇宙还有没有多余图标、直播格动画播完没有。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）丝目 Dock 采样只有直播 tab 正常

- 山口报（2026-12-29 21:36）：丝目 dock 采样只有直播 tab 界面是正常的；要求查完修改后告诉原因。
- 原因说清（代码判读，无新日志）：不是采样画师坏了，是其它 tab 的 Dock 条带里没有内容可采。直播页内容天生铺满屏底，条带里是真画面，采样正常；其它页靠丝目老铺底把页内滚动层负下边距伸进条带，旧认法太窄——滚动层要 95% 宽、屏高 35% 高，且外层一层不像整页（高不到屏高一半或顶低于上四分之一）就不往里递归，页眉占上半、列表只剩三成高或外层壳带边距的页，滚动层认不到、没人让位，内容停在原生栏上沿，条带没人画；采样画师只画 decor 子层不画窗口背景，条带那截采样是透明空层，玻璃只剩 0.4 表面色叠在真实屏幕的窗口色 0xff100e1c 上，看着就是整条纯色、像采样不正常。另有三处：页根每帧先拉伸（下内边距清零）再铺底补回 55dp，同帧内几何不振荡，但每帧两次 setPadding 触发宿主整页重排重绘、和采样重录抢主线程；让位只写负边距不验层底真到没到屏底，固定高层边距写上底不动、永久假让位无日志；ViewPager2 分类页的横向 RecyclerView 被当真滚动层认走又不往里递归，里面的竖向列表永不让位。0.2.207/208 切格回调断路时铺底整套没跑、条带全是窗口色，0.2.209 回调已接通，本批修接通后仍漏认的页型。
- 改法只丝目分类 SimuBaseColor：①滚动层认法放宽——候选宽 90%、高屏高 20%、底贴条带上沿不变，非候选宽高容器（宽 80%、高屏高 15%）继续往里递归找，真滚动层不往里找防误伤列表项，深度 5→8、预算 160→400，最深层让位口径不变；②页根已伸到 container 底就不再每帧拉伸，只真短一截时拉伸一次，55dp 下内边距稳定不跳；③复查量当前可见页（最高且横向在屏内的页）不是 container 最后一个可见子层，多页叠着/ViewPager 预加载屏外页不量旧页报假话；④让位验几何，层底短缺多少固定高层补多少高（原高记账拆除还原），补不动警告层名/父类/原高；⑤横向 RecyclerView 当壳递归穿过去找竖向列表；⑥条带覆盖判据宽门对齐 90%、几何到屏底还要背景不透明或子层底进条带才算真覆盖，列表没填满不报去净。底色老铺底生效套（祖先拉满、container 伸屏底背景压透明、页根补 55dp、滚动层负边距穿条带、孪生带压透明、导航透明）不动，首页卡片抬高不动，共用层不动。
- 只改 SimuBaseColor.java+STATUS.md，版本号不动 0.2.209/409，不推送不发版。git diff --check 通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，等山口批准再发；装上切丝目各 tab 看 Dock 玻璃里是不是各页真内容模糊、还剩哪页是整条纯色，日志「条带覆盖层」行能坐实哪页没层盖条带。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）腾讯先锋导航栏底色出现一下才消失

- 山口报（2026-12-29 21:35）：先锋导航栏底色会出现一下才消失；21:36 要求查完修改后告诉原因。
- 原因（代码时序判读，无新日志）：底色不是没清掉，是清晚了。①导航栏透明旧版只在复查第 1/30 帧压，宿主切页后写回导航栏色，要等近 30 帧（约半秒）才再压，就是出现一下才消失。②新页根层/孪生层底色在布局阶段写上，复查在动画阶段（布局前）跑、布局监听又 post 下一轮，清的动作赶在画之前那一帧没跑上，先画一帧、下一帧才清。已登记层宿主写回会被写入钩子吞，所以闪的是还没登记的新层和导航栏色。
- 改法只腾讯先锋分类 TxfBaseColor：导航栏改复查每帧压（已透明时只是读色比对不写窗口）；新增绘制前轻清——切格/宿主布局变化置脏，OnPreDraw（布局后、绘制前）当帧清导航栏+根层+孪生层，画出来之前清掉不闪一帧；只脏时或根层背景又出现时跑，不常驻扫树、不跑让位/长高全量；监听挂 decor、拆除摘除，异常记警告。老办法三件（负边距让位+孪生层+长高）和内容让开量不动，共用层不动。
- 只改 TxfBaseColor.java+STATUS.md，版本号不动 0.2.209/409，不推送不发版。git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，等山口批准再发；装上切先锋各格看底色还闪不闪，日志「绘制前清闪现底色」行能坐实当帧清了哪几层。

## 未发版（叠在 0.2.209 之上，版本号仍 0.2.209/409，真机未验）Muse 别的对话弹审批框跟随对话框抬高

- 山口真机截图（2026-12-29 21:28，cf 对话）：Dock 后面露出一个东西；21:29 确认是审批框，别的对话弹审批时就这么显示；21:30 定：审批框跟随对话框抬高，整块在 Dock 上面。截图量测（图 945x2048）：输入框 y1701..1816，审批框 x38..906/y1817..1965，Dock y1827..1980，审批框整块压在 Dock 后面只露左右边，Dock 右上蓝光是审批内容被玻璃采样到。
- 根因（官方包 21.0.0.28.138 拆包定准）：审批 banner 宿主 X/0MC.A00(Composer,Modifier,模式X/0MB,String,内容,II)，模式 AboveComposer(ordinal 0)/Standalone(1)；banner 本体 X/0MA.A00(Composer,Modifier,模式,String,List,II)，AboveComposer 高 64dp、顶圆角 24dp，宿主给内容加 top padding 30dp，审批框露一截在对话框上方、其余被对话框盖住是原生样子。对话框被本模块 offset 抬到 Dock 顶边上方 4dp，审批框没人抬、停在原生位置，整块落到 Dock 后面。
- 改法只 Muse 分类 MuseBarHook：新增 hookApprovalBanner 钩 X/0MA.A00，AboveComposer 时把同一份对话框 offset 放 modifier 链最外层，审批框跟随对话框抬高、相对位置照原生，整块在 Dock 上面；宿主调 X/0MA 时 modifier 传 null 且默认位 i2&8 置位，本体见默认位就换回空链，必须同时清 args[6] 的 8，否则 offset 被丢掉。Standalone 模式不动。闪退防护同口径：异常停用 10 秒退回原生、proceed 抛错用原生参数重试，日志记 offset/模式/Dock 顶边/防护次数，钩子找不到或 offset 构造失败记警告不假装。arg30 底色代码不动，对话框 offset 算法不动，共用层不动。
- 只改 MuseBarHook.java+STATUS.md，版本号不动 0.2.209/409，不推送不发版（0.2.209 正在推）。git diff --check 通过。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，等山口批准再发；装上后在别的对话触发审批，看审批框是不是跟随对话框抬高、整块在 Dock 上面能点，说一句就行。

## 0.2.209（2026-12-29 山口批准修回调和假话再推，真机未验）回调接通+日志假话清理+闲鱼动画

- 山口批准（2026-12-29 20:34）：修回调和假话，再推 0.2.209。版本 0.2.209 / versionCode 409，叠在 0.2.208 之上直推 main。真机未验，不画勾。本地不能完整编译，CI 才是完整构建。
- 回调接通：UnifiedDock.notifySelectedChanged 去重后旧版递归调自身、各家 onSelectedChanged 从没被调用、18 家底色复查不跑（底色回来的原因）；改真调 spec.onSelectedChanged(bar,decor,index)，保留同格 500ms 去重+下一帧合并防切 tab 卡；回调异常不带崩宿主、去重缓存重置重试、警告节流；teardown/重挂重置去重缓存。共用静默丢失修：快速切格合并跳过记账、clearBg 背景/前景/tint 分开清分开记异常且前景还在判没清净、藏栏/清扫异常不再吞、BgWriteHook 部分挂载失败改警告列明方法。
- 假成功判据逐家修：QQ 模糊底没认到不算干净；闲鱼背景图/阴影层没找到不算清、补露出底条判据、计数不重复；支付宝铺底间隙切格重置没量到不算通过、已铺层当帧复量、计数不重复；拼多多本轮宿主写回打架入判据；阿里云盘/抖音/番茄/快手/贴吧补露出底条判据（量不到报未查清不报通过）、透明矮祖先不算还在画消假警告；陌陌/丝目/腾讯先锋判定抛错记警告、透明层不假警告；腾讯先锋顶走标记按本格计切格重置消永久警告；淘宝视频格故意不铺底不报没去净、真栏带照判。
- 闲鱼动画（下方本地条目）：跟随早停掐弹跳，闲鱼分类续命跟随。
- 风险：警告会变多是预期（没认到/露出>2px 现在如实报）；回调接通后各家 60 帧复查真跑，切 tab 手感真机看；某家层真不存在会一直警告没认到，需真机日志判认法。
- 真机验点：闲鱼点格动画播不播、切 tab 还卡不卡、底色回来的家切格后清不清、日志警告是不是说真话、设置 Dock 不变。

## 0.2.209 细节：闲鱼没有动画（本地改，真机未验）

- 山口报（2026-12-29 17:48）：闲鱼怎么没有动画。根因（代码+旧日志判读，无新日志）：共用动画跟随 0.2.207 加连续 12 帧图标没变早停；闲鱼 Lottie 弹跳逐帧变化小，2026-12-27 19:33 日志跟随 110 帧图标只判变 4 帧，12 帧不变先到、跟随被掐，停在 tab_icon 静态图。取帧本身认 Lottie 层没变，落定图口径没变。
- 改只闲鱼分类 XianyuSpec：动画在播（或 Lottie 还没显形的前 24 帧）时每 8 帧经 UnifiedDock.selectedChangedExternal 重开一轮跟随重置早停，续命上限 20 次、换格/间隔超 2.5 秒重置会话；落定不再续、早停照旧收尾。Lottie 没认到时日志记候选层 vis/播放中，不静默退静态图。风险：续命期间乐观选中窗口随重开刷新，约动画全程内宿主旧选中被忽略；Lottie 层若播完不藏，续满 20 次才停，多栅格约 160 帧。
- 顺带发现未改（不在闲鱼点名范围）：UnifiedDock.notifySelectedChanged 去重后调用的是自身而非 spec.onSelectedChanged，同格 500ms 去重使递归第二跳直接返回，各家 onSelectedChanged 回调实际没被调用，等山口定是否单独修共用层。
- 只改 XianyuSpec.java+STATUS.md，版本号不动 0.2.208/408，不推送不发版。真机未验，不画勾，等山口批准再发；装上点闲鱼格看动画播不播说一句。

## 0.2.208（2026-12-29 山口批准推版，真机未验）贴吧动图+重影修复+空图退回

- 山口批准（2026-12-29 15:21）：推 0.2.208 发版。版本 0.2.208 / versionCode 408，叠在 0.2.207 之上直推 main。真机未验，不画勾。本地不能完整编译，CI 才是完整构建。
- 本批三件：①贴吧动图取帧（TiebaIcons.animIcon 直画动态 WebP/Lottie 动图层当帧，点格播、拖动露落定末帧）；②重影修复（主层图标/文字在胶囊盖住区间裁掉不画，区间内只露取样层选中态，设置 Dock 不动）；③选中图空墨退回未选中图（IsoOverlay+FallbackDock 同口径，胶囊内只露一套不重影不空白）。细节见下方两节。
- 真机验点：切 tab 还卡不卡、原来重影的家落定+按住拖胶囊内单套不重影不缺图标、贴吧点格动图播不播、设置 Dock 选中变色+拖动不变。

## 0.2.208 细节：重影有的家有有的家没有：主层胶囊区间裁剪

- 山口问（2026-12-29 03:26）：那为什么有的会有重影呢？有的又没有。逐家对差别（子 agent 逐家审计+Gemini 3.5-flash-lite 核对同判，代码口径，真机未验）。根因两层：①机制层 21 家全有——主层全格未选中线框图标+未选中文字色，胶囊下主层透过玻璃（容器表面 alpha 0.4）还看得见，取样层选中图盖不住线框墨迹就双层；按住拖动取样层格子 scale 1→1.2（上游原样）、主层不 scale，选中图放大外扩、文字中心反向移，胶囊边界两半对不齐。上游同图只变强调色所以不显，换两套图标就显。②逐家层——两套图同源同画布同裁剪的家（淘宝/微信/陌陌/京东普通格/Muse/YouTube/Instagram/联通小框）选中图基本盖住线框，重影弱或没有；两套不同源不同画布的家（支付宝格0/格2归一口径不一、拼多多只有实心直取线框通用学图、番茄/抖音/快手/小红书全通用学图有裁格假学旧证据、闲鱼中间格同图 46dp 放大外扩最大）错位叠加机制层，重影明显。中间档得物/QQ/丝目/腾讯先锋社群格/贴吧/阿里云盘源头基本对齐、靠大框和同轮廓换色显形。动画帧与落定图画布不同的家（闲鱼 Lottie 层、贴吧动图层、通用轻帧家）动画时再叠一层；通用学图家动画中间帧还可能进线框缓存残留，双直取家免疫，本批未动取图口径。
- 改法（只宿主层，设置 Dock 不动、上游机制不动）：主层图标/文字在胶囊盖住的区间裁掉不画（IsoOverlay drawWithContent clipRect Difference，精确胶囊位置只在绘制阶段读 LocalLiquidBottomDragValue，不重组、拖动不发重），区间内只露取样层选中态，区间外未选中照常，盖多少露多少不变；收起时胶囊淡没、主层选中格直接画实心，不裁。LiquidBottomTabs 主行提供精确位置读取口，LiquidBottomTab 新增 LocalLiquidBottomDragValue。无模糊兜底 FallbackDock 同口径：线框图标/未选中文字 clipOutRect 胶囊区间，实心/选中色只画区间内。风险明说：取样层采样失败为空时胶囊内图标会缺（旧版有主层线框垫底），采样失败日志已有留痕，真机看。
- 只改 LiquidBottomTab.kt+LiquidBottomTabs.kt+IsoOverlay.kt+FallbackDock.java+STATUS.md，版本号不动 0.2.207/407，不推送不发版。git diff --check 四文件通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，等山口批准再发；装上看原来重影的家落定和拖动还重不重、设置 Dock 不变，说一句就行。
- 风险补强（2026-12-29 本地审计+补兜底，仍未推未发真机未验）：上条「取样层采样失败」口径纠正——已有日志「玻璃采样失败停5秒」（IsoOverlay hostPainter）是宿主背景采样失败，只让玻璃发白透明，取样行选中图标/文字照常露，不缺图标。真会缺的只有两条：①选中图非空但整图空墨（学到空图，fillInks=0），胶囊内图标缺、文字选中色还在；已补兜底 IsoOverlay+FallbackDock 同口径，空墨选中图当没取到退回未选中源图当选中套，区间内只露一套不重影，设置 Dock/上游/贴吧动图不动。②整层取样行录制为空（Kyant layerBackdrop 内部失败）时胶囊区间图标+文字都缺、胶囊玻璃和角标还在；代码层没有可读信号，无条件在主层区间补画选中套会和取样层双层重影（按住 scale 1.2 对主层 1.0），故不硬改，等真机证据或山口定是否查 Kyant API 探录制状态。无模糊路径胶囊内直画选中套、FallbackDock 双套直画且选中图为空退回未选中图，本就无此风险。合并真机只看四处：切 tab 还卡不卡、原来重影的家落定+按住拖胶囊内单套不重影不缺图标、贴吧点格动图播不播、设置 Dock 选中变色+拖动不变。

## 0.2.208 细节：贴吧动图取帧

- 山口纠正（2026-12-29 03:26）：贴吧也有动图。审计为什么没查到：只查了 TiebaSpec 有没有 animIcon，没查官方包动态层。官方包 23.0.1.0 实测格子 MainTabBottomOptIndicator 字段 g=HomeTabWebpIcon（动态 WebP，内含 ImageView 字段 b）、f=TbImageView，动图在这两层播不在静态图标层 e；另一套 MaintabBottomIndicator 字段 e/f=TBLottieAnimationView。通用轻帧按面积取最大 ImageView，静态层与动图层同尺寸时取到静态层，帧帧不变 12 帧早停，动图推不到画面。
- 改只贴吧分类：TiebaIcons.animIcon 直画动图层当帧（g 优先、其次 f、Lottie 套 e，含缩放变换弹跳也在），同两态 48dp 画布；动图层不可见/没墨迹返回空走通用不冒充，中间格不取。TiebaSpec.animIcon 接上。日志记动图层类名/层尺寸/帧图/主色，跟随结束日志图标变化帧坐实播没播。点格播、拖动露落定末帧统一口径不变。
- 只改 TiebaIcons.java+TiebaSpec.java+STATUS.md，版本号不动 0.2.207/407，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发，装上点贴吧格看动图播不播说一句。

## 0.2.207（2026-12-29 山口批准推版，真机未验）切 tab 卡顿+上游不一致+逐家残留

- 山口真机 0.2.206（2026-12-28 21:06）：现在切换tab的时候怎么有点卡呢；补充：再好好检查哪里还有不一致的、每个软件看看有没有没删干净的地方、有些软件又正常，正常和不正常的差别就是每家残留，逐家对。版本 0.2.207 / versionCode 407，叠在 0.2.206 之上直推 main。真机未验，不画勾。本地不能完整编译，CI 才是完整构建。
- 切 tab 卡根因（代码口径，子 agent 审计+Gemini 3.5-flash-lite 同判）：①hookSelected 每次宿主 setSelected 同步调 onSelectedChanged，宿主切页逐格刷新选中态，底色 60 帧复查被成倍重启、首帧 apply 同步跑多次，tapCell 又以正确格再调一次；改 UnifiedDock notifySelectedChanged 同格 500ms 去重、钩子路合并到下一帧读最新选中格。②clearBg 已清层每帧仍拼 describeLayer 两次+无条件写空失效；改已登记且背景/前景/tint 仍空直接返回。③动画跟随恒跑 42 帧（闲鱼 110、支付宝 150）逐帧栅格比对；改连续 12 帧不变早停、末尾仍全刷新。④LiquidBottomTabs 点格先同步宿主回调再起胶囊弹簧；改先起弹簧再回调。⑤bitmapsVisuallySame 同对位图反复缩放比对；加身份缓存。⑥refresh 每轮拼全格日志串；改详细日志开才拼。未动：采样切页冻结（怕定格黑帧，等真机证据）、全 refresh 次数、稀疏复查推广（逐家证据）。
- 上游不一致本地改：LiquidBottomTab 图标文字间距 3dp→2dp 同上游，IsoOverlay 图标文字间隙同步 2dp；FallbackDock 任意格拖改按住选中胶囊拖、位移定胶囊、取消同落定，同上游入口；删死开关 svgaEndFrameProbe 整套（无家启用，陌陌本家 SVGA 直取）。
- 逐家残留本地删（21 家分三组审计，电信不管未动）：微信/QQ/YouTube/小红书/闲鱼/淘宝/拼多多 press() 重复清前景/tint 七处（clearBg 已清）；YouTube 死方法 findByIdName；得物/抖音/快手冗余 accent()=0、阿里云盘/腾讯先锋冗余 category()="工具"；Instagram 未用 key/keyOnce 重载、Muse 未用 LABEL 与 composerRaised() getter、支付宝未用 ViewParent import；18 家 Spec 头旧注释「只写锚点和几何/本家不再有控制器代码」改现行口径。修真 bug：得物失败冷却键 FAIL_AT.get(index)→get(slot)，旧版冷却查不到反复栅格比对。补两套一致：贴吧线框直取字段 o（TiebaIcons.normalIcon 与实心同画布同重染、节流按格+态分开），旧版只有实心直取、线框靠通用学图。
- 审计留档未删（需真机证据/逐家点到点）：各家 60 帧几何底色清扫、拼多多线框/实心不同源与 gif 首帧、腾讯先锋 APNG dispose 与监听不摘、丝目 300 帧扫描、支付宝墨迹归一与几何清扫、Muse 整家不走统一 Dock 与多套底色路径、京东回顶部动图跟帧、联通 numberedTabResourceSibling、陌陌失败覆盖好缓存、抖音文字角标被吞。正常家（YouTube/Instagram 已确认）残留最少，不正常家残留集中在图标两套不同源与底色几何清扫，与山口判断一致。
- 真机验点：切 tab 还卡不卡（哪家）、切格首帧底色在不在（复查合并晚一帧风险）、支付宝/闲鱼点格动画还播不播、贴吧线框/实心大小对不对、设置 Dock 点格与拖动。

## 0.2.206（2026-12-28 山口批准推版，真机未验）还是有点拖不动：仔细核对全部差别

- 山口真机 0.2.205（2026-12-28 20:44）：还是有点拖不动，你仔细核对。逐项对照上游：弹簧参数/入口/无阈值/三遍玻璃（容器 blur8+lens24、取样行 blur8+lens24×进度、胶囊 lens 色散）与上游一致；采样拖动冻结保留（背后不动、冻结无损）；宿主窗口采样条带 region 40dp 纹理边距保留。剩余差别三处本地改：①容器 drawBackdrop effects 强制 padding 40dp 删（上游默认，强制值把容器模糊/透镜面积撑大一圈拖动每帧多算）；②角标环嵌套 drawBackdrop padding 40dp 删（小环模糊面积撑到约 95dp 见方，多角标多遍）；③DampedDragAnimation.updateValue/animateToValue 显式 cancel 弹簧任务删，照上游靠 Animatable 互斥接管（显式取消重开每拖动事件重置速度，Gemini 3.5-flash-lite 核对同判第一嫌疑）。未动：起拖同步换落定图+位图比对（起拖一顿嫌疑，正常静态图同图快路跳过）、全屏覆盖层、采样冻结。只改 LiquidBottomTabs.kt+IsoOverlay.kt+DampedDragAnimation.kt+STATUS.md+版本号。版本 0.2.206 / versionCode 406，叠在 0.2.205 之上直推 main。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，装上按住胶囊拖说一句还重不重。

## 0.2.205（2026-12-28 山口批准推版，真机未验）拖动有点拖不动：content 每帧重组

- 山口真机 0.2.204（2026-12-28 20:31）：怎么有点拖不动，还有差别？对照上游：弹簧参数（value spring 1/1000、press 1/1000、scale 0.6/250 与 0.7/250）、inspectDragGestures 无阈值、胶囊入口、增量除格宽进弹簧，与上游一致。差别在本地适配：dragProgress 精确值传进 content，主层+取样层全格每帧重组（上游 content 不读拖动进度），拖动发重。Gemini 3.5-flash-lite 与子 agent 审计同判此为第一嫌疑；审计另指出入口只有胶囊（同上游、山口已定）、起拖同步换落定图/位图比对可能起拖一顿，本批未动这两处。
- 改法：LiquidBottomTabs dragProgress 改 derivedStateOf 取整最近格，只在换格时重组；胶囊平移仍读精确 value 平滑跟手，露出靠折射不变。只改 LiquidBottomTabs.kt+STATUS.md。版本 0.2.205 / versionCode 405，叠在 0.2.204 之上直推 main。本地不能完整编译，CI 才是完整构建。真机未验，不画勾，装上按住胶囊拖说一句还重不重。

## 0.2.204（2026-12-28 山口批准推版，拖动入口按上游他说可以，真机未验）Dock 逻辑照 Liquid 上游一致

- 山口定（2026-12-28 19:54）：按上游一致。HoverBar Dock 逻辑照 Kyant0 AndroidLiquidGlass 的 LiquidBottomTabs，只把露出的内容换成选中态图标；动图选中态点格播、拖动露最后一帧。版本 0.2.204 / versionCode 404，叠在 0.2.203 之上直推 main。拖动入口按上游（按住选中格胶囊拖）山口 2026-12-28 20:22 说可以。
- 审计差异（上游 vs 改前）：①取样层——上游 alpha=0 取样行同内容整行 tint 强调色录进 tabsBackdrop，改前宿主取样层图标空画、文字只有选中格选中色，设置取样层强调色是对的但主层还在裁剪露出；②胶囊折射——combined backdrop 与 lens/高光/阴影参数改前已同上游，但胶囊上没有上游的两个手势 modifier；③拖动——上游只按住胶囊拖（DampedDragAnimation.modifier + InteractiveHighlight.gestureModifier 挂胶囊，位移增量除格宽进阻尼弹簧，松手四舍五入落格），改前是自研整条拖动（任意格按下胶囊先跳过去、touchSlop 接管、手指绝对位置 snap、抓取偏移渐变）；④露出——上游只有取样层透过胶囊折射露出、主层恒定未选中内容，改前主层再手工裁剪一截实心图标+双层文字选中色，和取样层双机制叠加，就是重影/渐变的来源。
- 改法：LiquidBottomTabs 删整条拖动整套，胶囊挂回上游两个手势 modifier（无模糊兜底胶囊挂阻尼拖动、取样内容裁在胶囊内露出）；取样行补上游 InteractiveHighlight 绘制；onDrag 照上游增量进弹簧、松手落格、取消同松手（上游默认）；点其它格照旧 clickable 切页，点胶囊本身仍回调宿主（重复点当前格），胶囊下 clickable 的重复触发 300ms 内吞掉。IsoOverlay 主层全格只画未选中线框图标+未选中文字色，取样层全格只画选中态实心图标+文字选中色，删主层裁剪露出/双层文字/整格渐变色；收起成圆时胶囊淡没，选中格主层直接画实心。设置 Dock 与预览本就主层原色、取样层全格强调色，同上游机制，只同步注释口径。DampedDragAnimation 删整条拖动专用的 snapValue 死路。顺手修 IsoOverlay 角标处 sampled 未定义引用（改 sampled=false，角标只在主层画）。
- 动图口径不变且与上游露出对齐：fills 恒为选中态落定最后一帧，拖动开始 UnifiedDock 已把实心换回落定图，拖动露的就是最后一帧；点格/松手落定后动画帧逐帧推 fills，胶囊下播动画。拖动入口变了：按住选中格胶囊拖，任意格按下拖不再跳格——这是上游行为，山口已定按上游。
- 保留的非上游适配（不属本批）：收起成圆、设置预览 staticContainer、宿主几何定宽、深浅/内容色覆盖、重复点当前格回调、拖动日志与冻结采样回调、InteractiveHighlight 中心含 4dp 内边距且不双算 panelOffset（上游漏 4dp 又双算平移，照抄会偏）。无模糊 Canvas 兜底 FallbackDock 不在本批点名范围，未动。
- 只改 LiquidBottomTabs.kt+IsoOverlay.kt+DampedDragAnimation.kt+GlassDockMiuix.kt 注释+STATUS.md。本地不能完整编译，CI 才是完整构建；真机未验，不画勾。山口已批准推 0.2.204，装上看设置 Dock 和一家宿主：按住胶囊拖、点格切页、选中露出说一句就行。
- 上游逐项核对（2026-12-28 20:12 山口「仔细点不急、让其它 AI 一起核对」，对照本地上游源码 scratch/android-liquid-glass）：三层结构/弹簧参数/胶囊 effects/highlight/shadow/innerShadow/layerBlock/onDrawSurface/tabWidth/panelOffset 公式与上游一致；差异均为适配并逐项判过——取样内容换选中态（山口定）、取样层无 tint（tint 会把选中图标原色染成强调色，与露选中态冲突，容器 surface 不染是唯一画面差）、高光中心补 4dp 不双算 panelOffset（上游漏加又双算）、tabWidth/tabsCount/staticContainer/density 读最新值防陈旧、外部选中不回声回调、点胶囊重复点回调、拖动冻结/落定图回调、收圆/staticContainer/定宽/深浅覆盖、API<33 无高光但拖动在、inspectDragGestures consumed 有位移不取消。核对揪出并本地修五处：①胶囊下 clickable 与胶囊手势谁先收抬手不确定，suppress 改按下当刻就吞起始格、松手所有分支刷新 300ms（旧版拖回原格不设 suppress，抬手在原格内 clickable 会误报重复点）；②点按判定改总行程（旧净位移，拖出去拖回会被当点按）；③发布格（抖音/贴吧/小红书/闲鱼中间格）宿主不采纳落点、selectedIndex 不变，胶囊会卡发布格，改点格/松手 400ms 后对账滑回宿主选中格并记日志「胶囊落点宿主未采纳滑回」，拖动中外部切页被守卫吞的也靠这条对账；④panelOffset 分母 totalWidthPx 被 remember 捕获首帧，收圆/旋转后陈旧，改读最新值；⑤设置 Dock 格子 onClick 绕过 activate 直设状态，改走 activate 同宿主/预览一套。统一清单第五项旧条文「按任意格横拖」同步改按住胶囊拖（山口定按上游的推论，山口 20:22 已说入口可以）。Gemini 核对：gemini-3.8-flash 三次 503、gemini-4-hydrogen 超时，降级 gemini-3.5-flash-lite 审完，意见与本地判断一致（suppress/总行程/发布格/panelOffset/设置绕过 activate 都是真问题，取样无 tint 是合理适配，动图链路完整）；它另提收起双层重影，本地核过主层实心与取样实心同位同滑、胶囊淡没过程重叠对齐，是否重影只能真机看。未动：FallbackDock（Canvas 兜底）仍任意格拖，不在本批点名范围，要不要同步上游入口等山口定。真机未验：胶囊入口手感、点胶囊只回调一次、拖回原格不误触发、发布格滑回、动图拖动露末帧点格播、收起双层。版本 0.2.204/404 直推 main。

## 0.2.203（2026-12-28 山口批准推版，真机未验）设置 Dock 被统一批改坏恢复

- 版本 0.2.203 / versionCode 403，叠在 0.2.202 之上直推 main。本批只恢复设置 Dock 原样，其它家统一口径不变。本地不能完整编译，CI 才是完整构建；真机未验，不画勾。

- 山口真机 0.2.202（2026-12-28 19:39）：连设置都改坏了。根因（代码口径）：删六开关统一批删了 LiquidBottomTabs 的 alpha=0 取样行和 combined backdrop。设置页 Dock 选中强调色靠取样层露出——主层全格原色、取样层全格强调色、胶囊折射裁到哪哪部分变色；取样行删了，设置选中格不再变强调色、拖动不露强调色、胶囊不放大折射图标。统一口径应该照设置原样，不许改坏设置。
- 恢复设置原样：LiquidBottomTabs 恢复取样行（alpha=0、layerBackdrop tabsBackdrop、panelOffset 平移、vibrancy+blur+lens 随 pressProgress、容器色表面、LocalLiquidBottomTabScale 1→1.2、取样层内容色强调色优先）和胶囊 rememberCombinedBackdrop(backdrop, tabsBackdrop)，同 0.2.201 设置行为。设置页预览 Dock 同走这一件，一并恢复。
- 其它家照设置统一、防重影：宿主 IsoOverlay 取样层不画图标文字（sampled 分支空画），胶囊只折射宿主背景，不再有折射第二层重影；宿主选中露出走主层裁剪（线框打底、实心和文字选中色只画胶囊盖住同一截），拖动胶囊中心跟手指不变。删六开关统一口径不回滚。
- 只改 LiquidBottomTabs.kt+IsoOverlay.kt+STATUS.md+版本号。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发；装上看设置 Dock 选中变色和拖动、再拖一家宿主说一句就行。

## 0.2.202（2026-12-28 山口批准推版，真机未验）

### 改了什么

- 版本 0.2.202 / versionCode 402，叠在 0.2.201 之上直推 main。本批：Muse 状态胶囊恒定 90% 不透明、对话框恒定 90% 不透明、展开侧边菜单 Dock 后不再露菜单底部内容；拖动胶囊照错地方修正（胶囊中心跟手指）；删六个每家 Dock 行为开关（fillRevealByCapsuleClip、labelRevealByCapsuleClip、complementaryCrossfade、capsuleRefractsSampledContent、fillIconOverrideFirst、animFrameNoFillCache）、统一口径按设置页 Dock 标准，各软件只喂未选中/选中两套图标（有动画取最后一帧完整图）、文字、角标、选中格、图标大小。细节见下方各未发版条目。本地不能完整编译，CI 才是完整构建；真机未验，不画勾。

## 未发版（叠在 0.2.201 之上，版本号仍 0.2.201/401，真机未验）删每家 Dock 行为开关、统一口径

- 山口批准（2026-12-28 13:04）：按这个删开关统一。设置页 Dock 是标准，各软件只喂未选中一套图标、选中一套图标（有动画取最后一帧完整图）、文字、角标、选中格、图标大小；玻璃、拖动胶囊中心跟手指、盖多少露多少、文字跟手、无重影无渐变、松手切换全部统一。哪家不对查那家图标取错，不改 Dock 逻辑。
- 删掉的每家开关（Spec 默认方法、每家 Spec 开关行、DockLayer/IsoDock/FallbackDock/IsoOverlay/LiquidBottomTabs 开关链和相关注释全删，src 内开关名 grep 零）：fillRevealByCapsuleClip、labelRevealByCapsuleClip、complementaryCrossfade、capsuleRefractsSampledContent、fillIconOverrideFirst、animFrameNoFillCache。
- 统一口径（正确画法改默认全家一致）：线框不透明打底，实心 alpha=1 只画胶囊盖住的那截、盖多少露多少，不整格渐变、不互补淡化；文字未选中色打底、选中色只画胶囊盖住的同一截、同步跟手，不过半硬切；胶囊只折射宿主背景，不折射取样层图标/文字（删 alpha=0 取样行和 combined backdrop，图标/文字只在主层画一遍，无重影第二层；代价是胶囊不再放大折射图标，设置页 Dock 同口径）；本家实心直取全家优先于通用学图（同线框直取，假图占缓存也先问本家替换，动态状态格仍每轮重问）；动画中间帧全家不写实心缓存、拖动开始全家换回落定图，选中一套恒为落定末帧完整图，点格/落定照旧播原生动画。兜底 FallbackDock 同口径。图标大小仍每家照原生（iconDisplayDp），认栏/底色/角标/收圆/动态状态图等本家数据口径不动。
- 画面预期：每家拖动胶囊中心跟手指，照到哪格图标实心和文字选中色同一截同步露、盖多少露多少，拖走退回未选中，无整格渐变、无重影；落定选中格全实心全选中色。哪家图标不对就是那家两套图取错，查取图不改 Dock。
- 本地不能完整编译，CI 才是完整构建；真机未验，不画勾。等山口批准再推下一版，装上后逐家拖一下说一句就行。

## 未发版（叠在 0.2.201 之上，版本号仍 0.2.201/401，真机未验）拖动胶囊照错地方：抓取偏移半格错位

- 山口纠正（2026-12-28 12:52）：是拖动照错了地方吧。截图 15281 量测：Dock 五格中心约 x=135/305/475/645/815（图宽 945），胶囊椭圆约 x=604..868、中心约 736，离最右头像格中心约 79px≈0.46 格，胶囊照在直播格和头像格之间、压住直播格大半；手指位置截图里看不见，手指在头像格是假设、不是实证。
- 审计对齐口径：采样区没错位——宿主 backdrop 采样区 region 含 40dp pad、画师平移 -regionLeft/-regionTop 回窗口坐标，容器 Row/取样 Row/胶囊三层各平移 panelOffset 一次，取样 Row 左右 4dp 内边距+高 56dp 居中与主层格位一致，胶囊 layout 左=4dp+value*tabWidth、宽 tabWidth=(整宽-8dp)/格数，value=格序时正对该格。
- 错位根因（代码口径）：整条拖动 grabOffset 恒定保留按下时手指在按下格内的偏移（0..一格宽），胶囊左=手指-grabOffset。按下点靠格右缘时，手指拖到末格中心胶囊中心仍差近半格、照在两格之间；手指要探出 Dock 右缘胶囊才到末格。改共用 LiquidBottomTabs 整条拖动：抓取偏移在拖过一格内渐变到半格，胶囊中心跟手指，接管瞬间不跳，拖到目标格胶囊中心正对手指、照哪格就是手指哪格；落点/松手日志加手指格+胶囊中心格，下一轮日志能证明对没对齐。共用层改动影响全部宿主拖动口径（山口点名拖动照错地方），其它拖动行为（按下先滑到按下格、松手按手指格切页、panelOffset）不动。
- 附带两处同口径小错位一并改：IsoOverlay 图标露出格宽旧整宽/格数、漏容器左右 4dp 内边距，改 (整宽-8)/格数同胶囊口径，胶囊盖住的截和实心露出的截对齐；InteractiveHighlight 位置旧漏 4dp 内边距且 panelOffset 双算（modifier 在已平移 Row 内），改局部坐标格中心（当前高光手势未接、进度恒 0，属口径修正不改画面）。
- 玻璃 alpha 选项（0.4→0.65/0.8/保持）仍等山口选，本批没动 alpha、没动采样参数、没动各家开关。只改 LiquidBottomTabs.kt+IsoOverlay.kt+STATUS.md，版本号不动 0.2.201/401，不推送不发版。git diff --check 本批两文件通过、括号平衡。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发；装上后拖到最右格看胶囊中心对不对手指说一句就行。

## 未发版（叠在 0.2.201 之上，版本号仍 0.2.201/401，真机未验）多家 Dock 玻璃变透明发白审计

- 山口真机 0.2.201（2026-12-28 12:49）：咋回事，怎么好多 dock 都变成那种透明了；截图 15281 底部 Dock 玻璃很透明发白、内容透过来，选中胶囊在最右头像格。截图里内容是模糊透过来的（模糊在工作、不是空采样直透），Dock 是浅色玻璃。
- 审计 0.2.200→0.2.201：共用层只加 labelRevealByCapsuleClip 开关链（默认关、点名家开），玻璃容器 alpha/模糊/采样参数没改——LiquidBottomTabs containerColor 浅 0xFFFAFAFA/深 0xFF121212 alpha 恒 0.4，effects vibrancy+blur(8dp)+lens，采样 hostPainter 画宿主窗口进 Kyant 图层；capsuleRefractsSampledContent 本批只闲鱼新关（丝目/陌陌/淘宝/得物 0.2.200 已关），只影响胶囊折射取样图标、不影响 Dock 本体透明度。FallbackDock 填充 alpha 0xE6（90%）也没改。
- 变透明的真因（代码口径，假设待山口确认范围）：0.2.201 多家底色真去净了——QQ 模糊底 alpha 归零、支付宝/淘宝/陌陌内容铺底、闲鱼释放占位，内容（亮图/列表）第一次真到 Dock 后面；玻璃表面色只有 0.4 alpha，采样到的亮内容模糊后透过来就是发白透明。以前底色带实色垫在 Dock 后面，玻璃看着实。底色去除本身是对的，玻璃不透明度没跟着调。
- 本批只补日志说真话（共用 IsoOverlay）：玻璃表面行记模糊开/关、深色、容器 alpha=0.4、采样有无画师；采样失败记原因停 5 秒（旧版静默，空采样发白透明分不清）。玻璃 alpha 没动——改 alpha 影响全部宿主，按大改动先问山口：选项一容器 alpha 0.4→0.65（明显实一点、还透模糊内容）；选项二 0.4→0.8（接近实色、玻璃感弱）；选项三保持 0.4 只认底色去净后的样子。山口选了再改 LiquidBottomTabs 一处、全部宿主同变，真机逐家看。
- 只改 IsoOverlay.kt 日志+STATUS.md，版本号不动 0.2.201/401，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口选 alpha 再改再发。

## 未发版（叠在 0.2.201 之上，版本号仍 0.2.201/401，真机未验）Muse 状态胶囊偶尔完全透明+对话框偶尔实色+侧边菜单 Dock 后露菜单底部内容

- 山口真机 0.2.201（2026-12-28 12:24）：Muse 状态胶囊偶尔还是会变完全透明，对话框偶尔变实色；12:25 其它没问题了，只改这两处透明度、其它 Muse 地方不动。12:28/12:29 补充：展开侧边菜单 Dock 右移后，后面会有内容，好像是菜单底部的内容（截图红圈菜单底部设置/搜索/编辑一行，Dock 右移贴右边缘只露一格）。
- 状态胶囊根因（官方包 21.0.0.28.138 拆包定准，不靠几何猜）：胶囊背景是主题实色 A08（X/2nt.A06 容器、X/2dc.A02 文字胶囊高 32dp），旧几何判据高 36dp 起、宽 220dp 止，32dp 那颗和长文字胶囊认不到就没人压 alpha；外层 X/2no.invoke 有 AnimatedVisibility 淡入淡出 150ms（fadeIn 初值 0、fadeOut 目标 0），isPillHidden/isCompactAvatar 切换时整颗胶囊淡到完全透明。改只 Muse：hookStatusPillScope 精确作用域（X/2no.invoke、X/2nt.A05/A06、X/2dc.A02 compose 期间标记），背景创建 X/2UG.A03/A02 在作用域内直接把颜色 alpha 写成 230（90% 不透明，渐变压色标）；fadeIn 初值/fadeOut 目标在作用域内钳到 1（fadeOut 按原结构 X/3RY(X/3Ri(null,X/3Rd(spec,1f),null,null,空集,false)) 重构，构造失败退回原生并记警告），整颗胶囊不再淡没，出现/消失照原生 visible、形状位置文字原生。几何兜底按原生尺寸放宽高 28..84dp、宽 64..300dp。画面预期：状态胶囊背景恒定 90% 不透明，切换/滚动/出现消失都不再完全透明，文字头像原生。
- 对话框根因：旧路只靠绘制节点几何认框压 alpha，键盘动画/侧栏右移/渐变帧认框失败那帧就恢复实色；透明度熔断一次异常永久停压也会让之后一直恢复原样。改只 Muse：hookComposerChain 钩对话框整列父层 X/1E1.invoke，整列 compose 前把容器链里背景元素 X/39r 颜色 alpha 直接写成 230 重构链（渐变压色标，元素其余字段原样）；链里没有背景元素（如实在更外层 Surface）日志记链元素说真话，靠节点身份记忆兜底——严格判据认中主段/审批段一次记节点身份（弱引用集），之后几何对不上也按身份压 90%。熔断改冷却 10 秒不再永久停压。arg30 底色代码不动，对话框底停 Dock 上 4dp、审批连整体抬、箭头原生偏移都不动。画面预期：对话框+审批卡恒定 90% 不透明，键盘起落/侧栏右移/滚动都不再偶尔实色。
- 侧边菜单根因：展开菜单 Dock 整体 translationX 右移，但玻璃采样区坐标在 Dock 内部不随平移变，采的还是没右移时底下那块，菜单展开后那块正是侧边菜单底部设置/搜索/编辑一行，所以菜单底部内容出现在右移后 Dock 玻璃后面。改只 Muse MuseDockController 画笔：采样前画布反向平移 panelOffsetPx，采的内容跟右移后 Dock 实际位置对齐；Dock 右移行为、菜单本身、共用 IsoOverlay/UnifiedDock 都不动，日志记展开采样平移。画面预期：展开侧边菜单 Dock 右移后，玻璃后面是右移位置实际压着的聊天/遮罩内容，不再露菜单底部设置/搜索/编辑一行，菜单底部一行本身在左边照原生显示。
- 只改 Muse 分类 MuseBarHook.java+MuseDockController.java+STATUS.md，版本号不动 0.2.201/401，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 0.2.201（2026-12-28 山口批准推版，真机未验）

### 改了什么

- 版本 0.2.201 / versionCode 401，叠在 0.2.200 之上直推 main。本批为 0.2.200 真机报告后的本地批：Muse 对话框/状态胶囊/内容、腾讯先锋社群图标+盖多少露多少、丝目首页卡片+高亮、QQ 大小位置+底色+文字、微信文字跟手、支付宝动画大小+中间拖动+渐变文字+底色、闲鱼重影+文字+首页残留+动画+底色、淘宝文字+选中拖动颜色+底色、京东文字+回顶部箭头动图、拼多多渐变文字+领券闪、得物文字/残留/动画污染/底色打架、贴吧渐变文字+中间加号原生、联通文字/拖动高亮/图标大小、陌陌选中拖动+底色；统一清单五大类小项列好。细节见下方各未发版条目。本地不能完整编译，CI 才是完整构建；真机未验，不画勾。

# HoverBar 统一清单（山口 2026-12-28 02:07 定：大类五项，小项列好，后续每家按这份画勾）

画勾口径：山口真机确认成功才画勾，并把生效代码写详细（文件/方法/参数/版本）记在勾旁；生效又有问题画半勾，写清哪部分好、哪部分不对；没确认不画勾，本地改完/CI 过/发版都不算勾。每家每小项逐项对，不漏项、不多加没定的项。

## 一、认栏认全
- [ ] 真底栏认准（锚点类/ID 精确认，不靠几何猜），冷启动首进就认到，不用切走再回来
- [ ] 格数认全，每格位置/顺序和原生一致，中间格（加号/发布/视频等）不缺不串
- [ ] 每格文字认全、和原生一致；原生无文字的家不加文字
- [ ] 每格图标两态（未选中线框/选中实心）认全、是原生图，拖动前不用先点一遍才有
- [ ] 选中格认对：当前页是哪格、选中态就是哪格，切页/返回/回顶都跟对
- [ ] 动态图标认对：头像格两态都是头像、回顶部/推荐等状态图标跟原生当前状态、不残留旧状态
- [ ] 原生栏藏净：Dock 在时原生栏和原生图标不露出、不重影叠在 Dock 上
- [ ] 点格走原生切换，点哪格进哪页，中间弹出格/菜单照原生

## 二、底色去净
- [ ] 真底色层认准（层名/位置/颜色实测，不涂页色冒充去除）
- [ ] Dock 后面无实色带/黑带/模糊带，内容（列表/视频/卡片）能从 Dock 后面过
- [ ] 内容位置原生：不缩卡片、不改内容高度位置，末项能滑到、不被 Dock 挡住
- [ ] 每格页面都去净，切格/返回第一格/上滑收圆后底色不回来
- [ ] 导航栏/窗口色不露带；不需要去底色的家（Instagram/京东）不乱去
- [ ] 控件位置原生（视频控件/悬浮按钮/评论框不被误伤抬高或压住），点名抬高的才抬

## 三、角标读对
- [ ] 每格角标都读，不只读选中格/固定格
- [ ] 数字/红点/文字/图片分清，优先级数字>红点>文字>图片
- [ ] 角标实时跟原生：出现/变化（含 99+）/消失都同步，不写死不残留
- [ ] 角标位置贴图标右上、大小照原生参考，不挡图标文字
- [ ] 没角标的格不误报（头像边框/装饰图不当角标）；无样本的家明说无样本不假判

## 四、日志写全说真话
- [ ] 每家打开一遍日志能判：认没认栏、每格两态图来源、选中格、角标值
- [ ] 底色日志记真层名/位置/颜色/清后复查结果，失败记警告和原因，不报假成功
- [ ] 拖动日志记胶囊位置/盖住比例/实心图来源/动画帧，能证明高亮真露了
- [ ] 失败/认不到记警告说清哪家哪格为什么，不沉默不截断不刷屏
- [ ] 日志手动上传，拉到的就是山口传的那份；缺哪家先说清缺哪家

## 五、长按拖动（胶囊跟手）
- [ ] 按住选中胶囊横拖（上游入口，山口 2026-12-28 定按上游一致；旧「任意格拖」条文作废），胶囊跟手指走，松手落在手指下那格并切换；点其它格切页
- [ ] 盖多少露多少：胶囊盖住图标哪一截，选中实心就露哪一截，不整格渐变、不按距离一帧帧变图
- [ ] 文字跟手：文字选中色和图标同一截同步露，盖多少露多少，不过半才跳
- [ ] 无重影：落定和拖动图标文字都只有一层，无错位第二层影子
- [ ] 无渐变：不整格淡入淡出，选中/未选中分界就是胶囊边缘
- [ ] 拖走残留清：胶囊离开的格退回未选中态，不还显示选中态
- [ ] 选中动画：点格/松手落定播原生选中动画（动图跟随播放不冻住），拖动中露落定末帧不播动画，动画不缩不放大跳回、不截断
- [ ] 图标大小位置：图标原生大小居中、和文字间距正常，各格大小一致，选中不缩小不变形
- [ ] 显隐跟原生：原生栏在 Dock 在、原生栏走 Dock 走，同帧切换不慢一拍；菜单/搜索/聊天/评论等页面显隐照原生
- [ ] 视频收圆：视频区上滑收成圆、下滑展开、30 秒不动自动收圆；非视频区上滑收圆、下滑不展开、回顶部区域才展开；进视频不立即收圆；收圆后原生栏不回来，点圆展开

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）陌陌选中拖动全没+底色未去除

- 山口真机 0.2.200（2026-12-28 02:29）：陌陌出现和淘宝一样的问题，选中拖动全没；补充底色未去除。01:27 日志只有 Muse 一家，陌陌不在内；23:58 日志陌陌段+官方包 9.23.9+老扫描版判，不声称新日志判过。
- 选中拖动全没根因（代码口径+官方包实测）：陌陌没开 fillRevealByCapsuleClip/labelRevealByCapsuleClip，还开着 complementaryCrossfade 整格渐变；文字没推原生两态色、跟图标主色走。官方包 TabItemView 实测：选中/未选中文字色由 TabFrameConfig.tabTextColor 写进 getItemText() 标签，图标两态同资产帧0线框/末帧实心（item_*_light 内嵌黑字形+末帧矢量填充渐变色，解析实测）。改只陌陌 MomoSpec：complementaryCrossfade 关、fillRevealByCapsuleClip+labelRevealByCapsuleClip 开（共用开关默认关、只陌陌开，其它家不变），labelColors 推 MomoIcons.labelColors 读选中/未选中格 getItemText 当前色实测、读不到不同色不假推记日志。MomoIcons 抓帧改先直画 SVGADrawable 本体（setBounds 取图尺寸、画完恢复 bounds），不经 ImageView scaleType/动画状态，直画没墨迹退视图画；日志加线框/实心主色，下一轮能证明两态色真学到。胶囊不折射取样层保持关防重影第二层，fillIconOverrideFirst/animFrameNoFillCache 不动。画面预期：选中落定图标文字选中色，拖动胶囊盖多少选中色露多少、文字同截跟手，拖走退线框，无渐变无重影。
- 底色未去除根因（老扫描版位置名称代码+23:58 日志）：真层 maintab_bottom_container@2587 1280x185、分隔线 view_bottom_div、DecorView 纯白压透明后，内容底停 2587/2772 露出 185px 透明窗透窗口色，就是 Dock 后底色带；老扫描版陌陌让位是内容 sibling 负 bottomMargin 铺屏底（MomoDockController.takeOverBandLegacy），干净重写只压透明没铺。改只陌陌 MomoBaseColor.paveContent：包装层父层 draggable_content 里认整宽内容层（直兄弟或其内最大贴底滚动层），负下边距穿露出条到屏底+下内边距补露出量保末项原生位+祖先 clip 打开，只写稳定值不逐帧抢（底色闪前例），拆除还原记账；认不到如实记日志不涂页色。画面预期：列表内容从 Dock 后面过、底色带没了，末项停原生位，不闪。
- 只改陌陌分类 MomoSpec.java+MomoIcons.java+MomoBaseColor.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发；装上后看陌陌选中/拖动颜色和 Dock 后底色说一句就行，不用传新日志。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）贴吧中间加号要原生（原生不是圆底）

- 山口纠正（2026-12-28 02:20）：「我要原生的啊」「原生不是圆底」。上一批「不要圆底」方向对，但理由要说清：不是去掉原生圆底，是原生本来就没有圆底。
- 查原生真样子（官方包 23.0.1.0）：icon_tabbar_add_n 只有 80x80 画布里 36x36 白色加号字形，包里没有带圆底的完整一张，也没有选中版；宿主 MainTabBottomOptIndicator 和其它格一样用 WebPManager.getPureDrawable(资源, CAM_X0105 皮肤色) 给纯图上色放进图标层字段 e（图标层 24.3dp）。原生中间就是一颗皮肤色加号、没有圆底。write_tab_background 是浅灰上圆角的页面底、不是中间按钮，publish_btn_corner_radius 与底栏中间格无关，都不用。
- 改只贴吧 TiebaIcons.plusIcon：优先直取原生图标层字段 e 当前 drawable 原样用（宿主已染好皮肤色，这就是原生真样子），有墨迹才用、不合成圆底不重染；层里没图/没墨迹才退官方白加号字形按 CAM_X0105 资源色重染，皮肤色取不到日志警告不冒充。两态同图，TiebaSpec.iconOverride 格2 不变，注释同步。日志记路=原生图标层直取无圆底/退官方字形、取图、主色、皮肤色。底色、实心直取、渐变文字两开关都不动。
- 画面预期：贴吧中间格就是原生一颗加号、没有圆形底，颜色和原生一致；点开弹出面板照原生。
- 只改贴吧分类 TiebaIcons.java+TiebaSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）联通文字不跟+拖动没高亮+图标太大

- 山口真机 0.2.200（2026-12-28 02:24）：联通文字不跟，拖动没高亮、点一下就有了，图标太大了。01:27 日志只有 Muse 一家，联通不在内，本批按统一清单第五项长按拖动+第一项认栏两态查代码/官方包，不声称日志判过。
- 拖动没高亮根因（官方包 13.3 res/layout/main_tab.xml 实测）：每格图标层 main_tab_*_imageview 初始图是布局 android:src 灌的（home=main_tab_home_1、service=main_tab_service_1、shop=shop517red、ad=main_tab_quanyi_1、user=main_tab_user_1），不走 setImageResource，通用钩子记不到资源 id、反射 mResource 被隐藏 API 拦，上一轮 numberedTabResourceSibling 编号候选根本没触发；翻 selected 宿主不换图、探针学不到。点一下宿主换选中图、选中捕获才学到，所以点一下就有了。改只联通新增 UnicomIcons：按图标层 id 名认格（不靠格序），官方两态图名直取（home main_tab_home_1/_select，其余 main_tab_*_1/_2，权益格 id 是 ad 图是 quanyi_1/_2），fillIconOverrideFirst+lineIconOverride 只联通开（共用默认关），假学裁格图也替换，拖动前两态齐。动态不冒充：main_tab_*_big_icon 大图标层可见或图标层当前图和官方两态都对不上（活动/服务端换图）返回空走通用取图记日志；活动格官方包无两态图名不硬映射。numberedTabResourceSibling 保留作直取认不到时兜底。build.sh 白名单加 UnicomIcons.java。
- 文字不跟根因：联通没开盖多少露多少，图标整格渐变、文字覆盖过半才硬切，且没推原生文字两态色。改只联通 UnicomSpec 开 fillRevealByCapsuleClip+labelRevealByCapsuleClip（共用开关默认关、只联通开，其它家不变）+ UnicomIcons.labelColors 读选中/未选中格 main_tab_*_textview 当前色实测推，读不到不同色不假推记日志。画面预期拖动图标实心和文字选中色同一截同步露，盖多少露多少。
- 图标太大根因：原生图标层 style main_tab_icon 25dp 带 4dp 内边距，字形实际 17dp；Dock 原 20dp 框字形整框填满大一圈。改只联通 iconDisplayDp 20->17dp 照原生字形，两态同框居中。
- 画面预期：冷启动首拖就有高亮不用先点，胶囊盖多少选中图露多少、文字同截跟手，图标和原生同大小。底色 pressTransparentBase/UnicomBaseColor、商城标签兜底、显隐不收圆都不动。
- 只改联通分类 UnicomSpec.java+UnicomIcons.java（新增）+build.sh 白名单+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发；装上后冷启动直接拖联通看高亮/文字/图标大小说一句就行，不用传新日志。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）贴吧中间加号不要圆底

- 山口定（2026-12-28 02:19）：贴吧中间加号不想要圆形。官方包 23.0.1.0 实测 icon_tabbar_add_n 只有 80x80 画布里 36x36 白色加号字形、没有圆底，包里没有带圆底的完整一张，圆底是原生中间格另一层拼的。
- 改只贴吧 TiebaIcons.plusIcon：删原生格图层合成整套（compositePlus/collectLayers/onlyWhiteInk 及无用 import），不再抓圆底；只取官方 icon_tabbar_add_n 白加号字形按皮肤色重染，两态同图（TiebaSpec.iconOverride 格2 不变）。皮肤色取 CAM_X0105 资源色——中间格原生层本身是白字形，量它只会量到白色、染了等于没染；资源色取不到才量原生层且近白不用，取不到皮肤色日志警告、白加号未染直用不冒充。日志记路=官方加号字形染皮肤色不要圆底/取图/主色/皮肤色。底色、实心直取、渐变文字两开关都不动。
- 画面预期：贴吧中间格只有一颗皮肤色加号、没有圆形底，和其它格图标同框居中；点开弹出面板照原生。
- 只改贴吧分类 TiebaIcons.java+TiebaSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）贴吧渐变+文字跟手

- 山口真机 0.2.200（2026-12-28 02:15）：贴吧也是渐变。01:27 日志只有 Muse 一家，贴吧不在内，本批按统一清单第五项长按拖动查代码口径，不声称日志判过。
- 根因：贴吧没开 fillRevealByCapsuleClip，拖动是默认整格 alpha 渐变，照到图标按距离一帧一帧变样；文字旧口径覆盖过半才硬切选中色，胶囊照到图标文字还停未选中色、过半突然跳，就是没跟手。互补淡化本来没开，不动。
- 改只贴吧 TiebaSpec 开 fillRevealByCapsuleClip+labelRevealByCapsuleClip（共用开关默认关、只贴吧开，其它家不变）：线框不透明打底，实心和文字选中色只画胶囊盖住的那一截、同一截同步露。中间加号格两态同图，裁剪露出不影响；底色 pressTransparentBase/TiebaBaseColor、实心直取 TiebaIcons.selectedIcon 皮肤色重染都不动。
- 画面预期：拖动胶囊照到哪格，图标实心和文字选中色同一截同步露出来，盖多少露多少，不再整格渐变；松手落定选中格文字全选中色。
- 只改贴吧分类 TiebaSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）得物按统一清单逐项查

- 山口真机 0.2.200（2026-12-28 02:13）：得物现在乱的我都没办法形容了。01:27 日志只有 Muse 一家，得物不在内，本批按统一清单逐项查代码口径，不声称日志判过。认栏锚点 TabLinearLayout#ll_tabs 四格、角标通用全格读（数字>红点>文字>图片）无本家证据不动；显隐跟原生、不收圆不动。
- 乱源一文字不跟手：图标 fillRevealByCapsuleClip 已开盖多少露多少，文字裁剪没开、覆盖过半才硬切，且没推原生文字两态色（两态图标同白/黑，文字跟主色不变）。改只得物 DewuSpec.labelRevealByCapsuleClip=true（共用默认关、只得物开）+ DewuIcons.labelColors 读选中/未选中格原生标签当前色实测推，读不到不同色不假推记日志。画面预期拖动图标实心和文字选中色同一截同步露。
- 乱源二线框错态残留：旧版只有实心直取，初始选中格线框靠通用学图，学到隐藏层另一主题同态图/选中图打底，拖走还显示选中态、深浅对不上。改只得物 DewuIcons.stateIcon 两态同路：可见层与官方本地四图验真后按同主题取实心/线框，同一固定画布 252x192 尺寸对齐，活动图对不上时可见层是所要状态才直取、否则如实空不冒充；缓存快路在栅格前，两态不重复比对拖慢。画面预期拖走退真未选中线框，两态不跳大小位置。
- 乱源三动画帧污染：animFrameNoFillCache 没开，跟随中间帧写进实心缓存，拖动照到动画中间帧大小形状乱变。改只得物开（共用默认关），动画只推画面、拖动用落定实心。重影已关互补淡化+胶囊折射取样保持不动。
- 乱源四底色复查打架：同格连环回调重启 60 帧复查，逐帧重写具名层/铺底布局和宿主抢。改只得物 DewuBaseColor：同格复查进行中/结束 3 秒内跳过并计数记日志，真切格才重查；已清层没写回不重写，已铺满下内边距已对不重拉布局。底色清法（具名层压透明+内容铺底+导航栏透明）不动。画面预期底色照常去净、不逐帧闪。
- 只改得物分类 DewuSpec.java+DewuIcons.java+DewuBaseColor.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发；装上后拖一下得物看文字/残留/重影/底色说一句就行，不用传新日志。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）京东首页回顶部箭头动图跟随播放

- 山口真机 0.2.200（2026-12-28 01:59 截图 15263 红圈首页红箭头）：首页上滑翻列表的时候会出现这个图标；01:59 补充主页这个是动图；02:00 强调注意这个箭头是动图、回顶部箭头动图要跟随播放。01:27 日志只有 Muse 一家，京东不在内，本批靠截图+官方包判，不声称日志判过。
- 根因（官方包 16.2.85 拆包实证，手机 16.2.86 差一版）：图标层 NavigationIconView extends JDLottieAnimationView，首页上滑宿主 updateIconForHome(HomeTabsEntry) 换首页特殊入口，tabType=5 时 palyLottie 把服务端 lottieString 设进图标层本体 playAnimation() 播，joyRadioStateDrawable 是同入口静态图；回顶 updateIconForHome(...,1) 清 joy 入口回 clickDrawable。旧 JdIcons 只读 clickDrawable.bitmap 静态图（缓存按 drawable/bitmap 身份命中），箭头动图帧一张没进 Dock、画面冻住，拖动露的也是旧静态图。
- 改只京东 JdIcons：格0 选中且 joy 入口在或 Lottie 正在播（isAnimating 反射）时，实心直取改画图标层本体当前帧（摘背景防烤底色、画完恢复，同裁墨迹同方画布 20dp 框同大小），画不出退 joy 静态图 bitmap、再退 clickDrawable 旧路不冒充；播放中京东分类自起约 30fps 跟帧（借格内标签 setText 同值触发共用刷新、dynamicFillIcon 重问本家取当帧，不调图标层 setImageDrawable 以免 Lottie 清动画），播完/回顶清 joy/切格 isCheck 变假/脱离窗口停跟帧并补刷落定帧。日志记首页动图来源/图标层尺寸/墨迹框/播放中/progress/joy 入口和跟帧开始停止。京东不去底色 noBaseColor 不动，悬浮岛/20dp 框/fillReveal/文字跟手不动，无新共用开关。
- 画面预期：京东首页上滑出现回顶部红箭头后箭头动图在 Dock 里跟着播（约 30fps 取帧），不是冻住一张；点箭头回顶后恢复首页选中图标不残留箭头，拖动照到首页露的也是当帧箭头。服务端没下发 lottieString 只有静态 joy 图时显示静态箭头、日志写明来源。
- 只改京东分类 JdIcons.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证：git diff --check 本批文件通过、括号平衡、android.jar+Glass 桩 javac 单文件编译 JdIcons 通过。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）拼多多点我领券界面一直闪

- 山口真机 0.2.200（2026-12-28 02:03）：拼多多点我领券界面一直闪；02:03 前刚确认拼多多底色已去除。01:27 日志只有 Muse 一家，拼多多不在内，本批靠代码判、根因假设标明，不声称日志判过。
- 根因假设：格子 setSelected 不分真假每次都回调 PddSpec.onSelectedChanged，领券 RN 页渲染/动画连环触发就把 PddBaseColor 的 60 帧复查一遍遍重启；apply 每帧重写分隔线 alpha/前景/tint、重拉主内容 FrameLayout 高度/内边距，和宿主布局写回逐帧抢同一属性，画面一直闪。旧扫描版领券页本就是采样敏感页（0.2.62 卡顿、采样自激门控），本页对逐帧重写敏感有前例。
- 改只拼多多 PddBaseColor 断环：同选中格复查进行中不重启、刚结束 3 秒内同格触发跳过并计数；分隔线/主内容同一层只写一次（拉成功才登记，早期几何为 0 下一帧重试），宿主写回只记打架次数+层名警告一次、不逐帧抢回；press 只在前景/tint 真有值时写；真切格才清已写登记重新复查。底色已去除的清法不动（父层故意不清、分隔线压零、主内容铺满、导航栏透明），pressTransparentBase/keepNavTransparentWhenBarHidden/实心直取/渐变文字两开关不动。复查日志加触发/同格跳过/打架次数，下一轮日志能证明是不是这条环。
- 画面预期：点我领券界面不再一直闪，领券页动画/滑动照原生；切格底色照常去净、内容从 Dock 后面过。风险：宿主真写回分隔线/主内容高度时本家不再抢回，那一层可能露回原生位，日志打架行会写明哪层；若闪的根子是玻璃采样 RN 树而不是复查打架，本批治不到，日志触发/跳过/打架次数能分清。
- 只改拼多多分类 PddBaseColor.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）淘宝选中态拖动全没+底色未去除

- 山口真机 0.2.200（2026-12-28 01:55-01:57）：淘宝选中态和拖动什么都没有了、之前没画勾；截图 15261 我的淘宝页拖动中胶囊在首页/视频之间五格全灰白轮廓无选中色，补充选中落定也这样、底色未去除。01:27 日志只有 Muse 一家，淘宝不在内，本批靠截图+官方包+老扫描版判，不声称日志判过。淘宝此前只是半勾（高亮生效但重影/渐变/位置不对），没画全勾。
- 选中拖动全没根因（官方包 10.70.30 实证）：NavigationTabIndicatorView.setDrawableColorFilterInner 把选中/未选中滤镜（zpj.d/e 主题色）写在 drawable 本体上；0.2.200 TaobaoIcons 直画 mSelectedDrawable/mUnSelectedDrawable 本体不套状态滤镜，两态同对象时后写滤镜盖前一张、滤镜没写上时画原图，两张可能同图，胶囊裁剪露的还是线框色。官方两态原图实测 uik_nav_*_selected 橙（255,84,0）/normal 灰（102,102,102）208x208。改只淘宝 TaobaoIcons.drawGlyphBand：画哪态明确套哪态字段滤镜（mSelectedColorFilter/mUnselectedColorFilter，SRC_ATOP 照宿主），字段无滤镜清掉画官方原图，画完恢复原滤镜/bounds/alpha；日志逐格加主色/状态滤镜/两态同对象，下一轮能证明两态色。画面预期选中落定图标文字橙色、拖动胶囊盖多少橙色露多少，文字跟手同截（上一批 labelReveal）。
- 底色未去除根因（老扫描版位置名称代码）：真层 uik_navigation_tab_background@2616 1280x156+祖先色带压透明后，内容容器 tbTabFragment 底停 2616/2772 露出 156px 透明窗透窗口黑（截图 Dock 后黑带）；老扫描版淘宝内容铺底给内容负 bottomMargin 铺屏底，干净重写只压透明没铺。改只淘宝 TaobaoBaseColor.paveContent：认 tbTabFragment 内最大整宽滚动层，负下边距穿露出条到屏底+下内边距补露出量保末项原生位+祖先 clip 打开免裁，滚动层外控件不动；视频格不铺保控件原生位并还原，拆除还原记账；认不到滚动层如实记日志不涂页色。画面预期列表内容从 Dock 后面过、黑带没了，末项停原生位。
- 只改淘宝分类 TaobaoIcons.java+TaobaoBaseColor.java+STATUS.md，无新共用开关，版本号不动 0.2.200/400，不推送不发版。本地验证见下。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）拼多多渐变+文字不跟

- 山口真机 0.2.200（2026-12-28 02:00）：拼多多也是渐变，文字不跟。01:27 日志只有 Muse 一家，拼多多不在内，本批靠代码口径判，不声称日志判过。
- 根因：拼多多没开 fillRevealByCapsuleClip，拖动是默认整格 alpha 渐变，照到图标按距离一帧一帧变样；文字旧口径覆盖过半才硬切选中色，胶囊照到图标文字还停未选中色、过半突然跳，就是没跟手。
- 改只拼多多 PddSpec 开 fillRevealByCapsuleClip+labelRevealByCapsuleClip（共用开关默认关、只拼多多开，微信/QQ/支付宝/闲鱼/淘宝/京东同开关各自开，其它家不变）：线框不透明打底，实心和文字选中色只画胶囊盖住的那一截、同一截同步露。底色已去除不动，pressTransparentBase/keepNavTransparentWhenBarHidden/PddBaseColor 不动，实心直取 fillIconOverrideFirst 不动。
- 画面预期：拖动胶囊照到哪格，图标实心和文字选中色同一截同步露出来，盖多少露多少，不再整格渐变；松手落定选中格文字全选中色。
- 只改拼多多分类 PddSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）京东文字不跟

- 山口真机 0.2.200（2026-12-28 01:58）：京东文字不跟。01:27 日志只有 Muse 一家，京东不在内，本批靠代码口径判，不声称日志判过。
- 根因：京东图标已开 fillRevealByCapsuleClip 按胶囊盖住横向区间裁剪一截截露，文字旧口径覆盖过半才硬切选中色，胶囊照到图标文字还停未选中色、过半突然跳，就是没跟手。
- 改只京东 JdSpec.labelRevealByCapsuleClip=true（共用开关默认关、只京东开，微信/QQ/支付宝/闲鱼/淘宝同开关各自开，其它家不变）：文字未选中色打底、选中色只画胶囊盖住的那截，和图标同一区间同步露。京东不去底色，noBaseColor 不动，悬浮岛/20dp 框/动画同框型不动。
- 画面预期：拖动胶囊照到哪格，图标实心和文字选中色同一截同步露出来，盖多少露多少；松手落定选中格文字全选中色。
- 只改京东分类 JdSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）闲鱼首页拖动选中残留+动画没了+底色未去除

- 山口真机 0.2.200（2026-12-28 01:53）：从首页拖动，首页没被拖动照着的时候还显示选中态；补充动画没了、底色未去除。01:27 日志只有 Muse 一家，闲鱼不在内，本批靠代码/官方包/老扫描版判，不声称日志判过。
- 选中残留根因：闲鱼只有实心直取 pageParam.iconSelectedResId、没线框直取，初始选中格（首页）线框缓存学不到，通用当前图（选中静态图）打底，拖动胶囊离开首页实心裁剪露完、底下还是选中图。改只闲鱼 XianyuSpec.lineIconOverride 直取 pageParam.iconResId（官方包 7.29.70 classes12 字段表 iconResId/iconSelectedResId/iconAnimationResId 并列实证），与实心共用 paramIcon 取图/去背景/缓存。画面预期拖动离开首页，首页退真未选中线框图、文字退未选中色，盖多少露多少。
- 动画没了根因（假设标明）：格内不止一层 Lottie（tabGuideLottie 等），animIcon 深度优先认第一层，认到藏着的那层整轮退 tab_icon 静态图。改只闲鱼：候选 Lottie 全收集，可见优先、都藏着时 isAnimating 的那层也画，日志记候选数/vis/播放中；drawView 摘 background/alpha 改 finally 还原，画帧抛错不留摘掉的层。画面预期点格/松手落定选中动画逐帧播、落定末帧。
- 底色未去除根因（老扫描版位置名称代码）：aurora-dock XianyuChrome.apply/releaseXy 真页面容器是外壳 id_indicator 兄弟 id_pager（MainNavigateTabViewPager），页面根把底栏高度 reserve（indicator_item_container 高）当下边距/下内边距留着；现行 XianyuBaseColor 只压外壳/indicator_bg/阴影层像素、没放内容占位，内容停栏上沿、Dock 后透窗口色。改只闲鱼 XianyuBaseColor 照老办法：外壳父层子树认 id_pager（不扫 decor 全树），pager 子树限深 3 放占位——下边距=reserve 归零、下内边距=reserve 归零、消息页 FlutterSplashView 视口下边距=-reserve、首页 home_container/home_swipe_refresh 边界在系统栏高度内延屏底；原边距/内边距记账拆除还原；复查日志加 id_pager 尺寸/底/屏底/reserve/放占位层数，pager 没找到不报去净。画面预期内容从 Dock 后面过、底色带没了，内容位置原生只延边界。
- 只改闲鱼分类 XianyuSpec.java+XianyuBaseColor.java+STATUS.md，无新共用开关，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）淘宝文字不跟手

- 山口真机 0.2.200（2026-12-28 01:55）：淘宝文字不跟手。01:27 日志只有 Muse 一家，淘宝不在内，本批靠代码口径判，不声称日志判过。
- 根因：淘宝图标已开 fillRevealByCapsuleClip 按胶囊盖住横向区间裁剪一截截露，文字旧口径覆盖过半才硬切选中色，胶囊照到图标文字还停未选中色、过半突然跳，就是没跟手。
- 改只淘宝 TaobaoSpec.labelRevealByCapsuleClip=true（共用开关默认关、只淘宝开，微信/QQ/支付宝/闲鱼同开关各自开，其它家不变）：文字未选中色打底、选中色只画胶囊盖住的那截，和图标同一区间同步露。
- 画面预期：拖动胶囊照到哪格，图标实心和文字选中色同一截同步露出来，盖多少露多少；松手落定选中格文字全选中色。
- 只改淘宝分类 TaobaoSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证见下。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）闲鱼重影+文字不跟手

- 山口真机 0.2.200（2026-12-28 01:52）：闲鱼有重影，文字不跟手。01:27 日志只有 Muse 一家，闲鱼不在内，本批靠代码口径判，不声称日志判过。
- 重影根因：闲鱼没关胶囊取样折射，取样行图标/文字经胶囊透镜折射再画一遍，和主层原位图标错位叠加成第二层（丝目/陌陌/淘宝/得物同根因此前已关）；闲鱼不开互补淡化、实心已按胶囊裁剪露出，剩下就是折射第二层。改只闲鱼 XianyuSpec.capsuleRefractsSampledContent=false（共用开关默认开、只闲鱼关，其它家不变）：胶囊只折射宿主背景，图标文字只在主层画一遍；代价闲鱼胶囊不再放大折射图标。画面预期落定和拖动都不再有第二层影子。
- 文字不跟手根因：图标已按胶囊盖住横向区间裁剪一截截露，文字旧口径覆盖过半才硬切选中色。改只闲鱼 XianyuSpec.labelRevealByCapsuleClip=true（共用开关默认关、只闲鱼开，微信/QQ/支付宝同开关各自开，其它家不变）：文字未选中色打底、选中色只画胶囊盖住的那截，和图标同一区间同步。画面预期拖动胶囊照到哪格，图标实心和文字选中色同一截同步露、盖多少露多少。
- 只改闲鱼分类 XianyuSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证：git diff --check 本批两文件通过、XianyuSpec 括号平衡、开关 grep 确认只闲鱼新增。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）支付宝首页动画大/中间拖动不对/渐变文字不跟手/底色未去除

- 山口真机 0.2.200（2026-12-28 01:47-01:48）：支付宝首页的选中态动画不知道是不是大了，底色未去除；两张截图 15260 视频页 Dock 下黑带、15259 首页中间视频格选中动画放大；补充中间图标选中态是对的、拖动的时候不对；也会有一点渐变，文字不跟手。证据：截图+官方包 12.12.68.8000 APNG 实测+旧日志（tab_bar_bg_iv 纯色 0xff1a1a1a、容器 1280x257@2515、栏 1280x192）+老扫描版 AlipayChrome（伴生壳 1280x257、内容停底栏上沿、窗口短 65px、内容链铺屏底）。01:27 日志只有 Muse，支付宝不在内，不声称日志判过本轮。
- 动画大根因：home APNG 180 画布墨迹 64->112、life_blue 150 画布 62->106x130，是小轮廓长成大实心形；0.2.200 按首帧墨迹对齐落定占比，末帧涨到约 1.7 倍、落定跳回。改只支付宝 AlipaySpec.animIcon：首页格/视频 custom 格按官方末帧墨迹占比和中心定固定缩放锚点（末帧墨迹高=落定目标、末帧中心对画布中心），首帧小轮廓照原生从小长大；其余格末帧≈首帧照旧。日志动画首帧行加锚点模式。画面预期首页/中间选中动画末帧和落定图标同大小同中心，不再放大一圈再跳回。
- 中间拖动不对+渐变+文字不跟手根因：支付宝没开盖多少露多少，拖动默认整格 alpha 渐变，中间发布图形状和线框完全不同、渐变叠着就是不对，文字覆盖过半硬切没跟手。改只支付宝 AlipaySpec 开 fillRevealByCapsuleClip+labelRevealByCapsuleClip（共用开关默认关、只支付宝开，其它家不变）：线框不透明打底，实心和文字选中色只画胶囊盖住的那一截、同一截同步露。选中落定图不动（山口说选中态是对的）。画面预期拖动胶囊照到哪格图标和文字一起跟手变、盖多少露多少，不再整格渐变。
- 底色未去除根因：真层 tab_bar_bg_iv 带子层被兄弟清扫跳过；内容停底栏上沿 2515、容器带 2515-2772 后面没有页面像素，压透明透出的还是黑带（视频页截图）。改只支付宝 AlipayBaseColor：tab_bar_bg_iv 按 id 直压（只压它自己背景、子层不碰）；tabcontent 内整宽高层底边停底栏上沿附近的视频面/滚动层负下边距铺到屏底（显式高度层补高），滚动层 paddingBottom 补回缺口保末项原生位，视频控件层不碰位置原生，祖先 clipChildren 打开免裁；原边距/高度/padding/clip 记账拆除还原。复查日志加铺底明细（层名/尺寸/底/缺口），缺口没铺完不报去净。画面预期视频画面和列表内容从 Dock 后面过、黑带没了，视频控件和列表末项位置原生。
- 只改支付宝分类 AlipaySpec.java+AlipayBaseColor.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证：git diff --check 本批三文件通过、两 Java 文件括号平衡、javac 单文件编译支付宝两文件零错误（既有 libxposed 依赖错误在 Hooks/ModulePrefs、与本批无关）。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）QQ大小位置+底色未去除+文字没跟手

- 山口真机 0.2.200（2026-12-28 01:40 截图 15257）：QQ就是大小和位置，底色未去除；01:42 补充 QQ文字也是没跟手。截图实测：四格图标字形和文字一样高、整组偏上留白大，Dock 中部横切实色带、内容停在带上方。
- 大小位置根因：官方包 9.5.0 Lottie 画布 58x58、字形只占约 37（default_night.zip 四格 36-38），0.2.200 整层塞 29dp 框字形只有约 18dp。改只 QQ QqIcons.drawLayer 裁中心 76% 区（两态/动画帧同一固定裁区，动画缩放保留），字形占框约 84%、约 24dp 居中，总高 46dp 不变。画面预期图标原生大小、和文字间距正常不再整组偏上。
- 底色根因（老扫描版位置名称代码）：aurora-dock QqDockController 真层 DragFrameLayout#b9o 里 QQBlurViewWrapper 原生模糊底是底栏兄弟层，老办法 findBlur 按类名认兄弟+maskLayer 整层 alpha 归零；现行 QqBaseColor 兄弟清扫跳过带子层容器、复查只验父链，模糊底漏清漏验报假干净。改只 QQ QqBaseColor 按老办法认父容器兄弟 QQBlurViewWrapper、清背景+alpha 归零（原 alpha 记账拆除还原、复查每轮重压），复查日志加模糊底位置/尺寸/alpha，alpha 没归零不报去净。画面预期 Dock 后面实色带没了、内容从 Dock 后面过。
- 文字没跟手根因：QQ 没推原生文字两态色，文字跟图标主色，频道/联系人/动态实心主色白（深色）拖过去白变白。改只 QQ QqSpec.labelColors 读选中/未选中格标签 TextView 当前色实测推（读不到/同色 null 不假推），开 fillRevealByCapsuleClip+labelRevealByCapsuleClip 只 QQ（共用开关默认关，微信同开关各自开），图标实心和文字选中色按胶囊盖住区间同一截同步露。画面预期拖动胶囊照到哪格图标和文字一起跟手变、盖多少露多少。
- 只改 QQ 分类 QqIcons.java+QqSpec.java+QqBaseColor.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证：git diff --check QQ 分类通过、括号平衡；本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）微信文字没有跟手（其它都正常画勾）

- 山口真机 0.2.200（2026-12-28 01:41）：微信文字没有跟手，其它都正常了。微信其它画勾，生效代码记清：认栏锚点 LauncherUIBottomTabView（WechatSpec.anchorClass）；图标两态直取 TabIconView 字段 d+paint m 实心 / e+paint n 线框（WechatIcons.selectedIcon/lineIcon，WechatSpec.fillIconOverride/lineIconOverride）、显示框照原生图标层 28dp（WechatSpec.iconDisplayDp）；拖动高亮 fillRevealByCapsuleClip 只微信（和闲鱼等各自）开、线框打底实心按胶囊盖住截露、不开互补淡化；底色 pressTransparentBase=true+keepNativeBarAlphaZero=true 原生栏 alpha 写回拦截、WechatBaseColor.onSelectedChanged 清祖先/兄弟色带复查、onTeardown 还原。以上不动。
- 文字没跟手根因：图标已按胶囊盖住横向区间裁剪一截截露，文字旧口径（IsoOverlay inkFraction fillReveal 分支）覆盖过半才硬切选中色，胶囊照到图标文字还停未选中色、过半突然跳，就是没跟手；FallbackDock 文字是整格比例渐变、和图标裁剪也对不上。
- 改法：新共用开关 labelRevealByCapsuleClip 默认关、只微信开（WechatSpec.labelRevealByCapsuleClip=true，其它家不变），链 UnifiedDock.Spec 默认关→DockLayer.setLabelRevealByCapsuleClip→IsoDock 反射/IsoOverlay 状态+日志「文字覆盖裁剪露出=开/关」/FallbackDock 同口径。主层文字未选中色打底、选中色只画胶囊盖住的那截横向区间（格坐标 drag-index..drag-index+1，和图标同一胶囊区间），取样层/收起照旧单层；没开的家文字口径原样（fillReveal 家过半硬切、其余比例渐变）。
- 画面预期：微信长按拖动胶囊照到哪格，图标实心和文字选中色同一截同步露出来，盖多少露多少；松手落定选中格文字全选中色、其余未选中色；点格切换照常。其它家不变。
- 只改微信分类 WechatSpec.java + 共用开关链（UnifiedDock/DockLayer/IsoDock/IsoOverlay/FallbackDock，默认关只微信开）+ STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）丝目首页卡片位置不够高+高亮渐变

- 山口真机 0.2.200（2026-12-28 01:38）：丝目首页的卡片位置不够高，底色已去除；01:39 补充高亮好像是渐变。底色去除成功，生效代码记清等山口画勾：SimuBaseColor 老铺底——祖先链拉满 decor、container 伸屏底+下内边距归零+背景压透明、页根拉满 container+下内边距补 55dp 保布局原生、页内最深整宽滚动层负下边距穿过页根 55dp 内边距条带到屏底+下内边距补原生栏高+clip 打开（列表真像素从 Dock 后面过）、贴底孪生纯色带压透明、底栏子树预登记压透明、导航栏压透明、复查认条带覆盖层真像素没层盖就警告。这一套不动。
- 卡片不够高根因：现行铺底只保卡片原生位置、没抬卡片层，卡片底压进 Dock 带。旧扫描版实测（2026-12-19）：卡片底约 2490、Dock 上沿 2473、目标 Dock 上方 4dp 约 2460，原生操作按钮露在 Dock 下方，旧办法卡片层下边距整层抬高+卡片外按钮行 translationY 上移、背景层不动。改只丝目 SimuBaseColor 首页（格0）：认整宽够高底压 Dock 带带文字的最小层（背景层无字不认、真滚动层内列表项不认、搜索页不抬），下边距实测闭环补到卡片底停 Dock 上沿上方 4dp（目标=可见区底-76dp），卡片外底部按钮行同步上移到目标底；让位层同步 YIELDED 目标免铺底每帧写回跳；切格/拆除还原边距和按钮行；认不到只记日志不猜。日志复查行加首页卡片层名/尺寸/底/目标底/reserve/按钮行。画面预期：首页卡片整层上移、卡片底和操作按钮停 Dock 上方 4dp 不被 Dock 挡，背景仍铺满屏底、底色不回来，其它四格不变。
- 高亮渐变根因：丝目开着 complementaryCrossfade 互补交叉淡化，拖动整格 alpha 渐变（线框 1-比例、实心比例）。改只丝目 SimuSpec：撤互补淡化（默认关），开 fillRevealByCapsuleClip（共用开关默认关、只丝目开，其它家不变）胶囊盖多少露多少——线框不透明打底、实心只画胶囊覆盖图标框的那截、文字覆盖过半硬切；胶囊不折射取样内容保持关（重影那件不动）。画面预期：拖动高亮实心按胶囊盖住比例一截截露，不是整格渐变。
- 只改丝目分类 SimuBaseColor.java+SimuSpec.java+STATUS.md，版本号不动 0.2.200/400，不推送不发版。本地验证：git diff --check 本批三文件通过、两 Java 文件括号平衡、SimuSpec 互补淡化残留 0；本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200+Muse 本地批之上，版本号仍 0.2.200，真机未验）腾讯先锋社群图标不对+拖动渐变一帧帧变

- 山口真机 0.2.200 两件单独的事：01:36 高亮拖动社群图标不对；01:37 拖动高亮照到图标只有一张、现在看距离一帧一帧的变化图；01:39 先锋应该也属于渐变，拖动高亮按盖住比例露、不是整格渐变。
- 第一件根因（官方包 8.0.0.7029501 拆包实证）：五格 首页/游戏/中间+/社群/我的，v4.f.b() 社群实体 a()=app_home_icon_test_selected（深色手柄图）、d()=app_home_icon_test_click APNG 末帧是绿气泡笑脸，宿主点完停 APNG 末帧；0.2.200 TxfIcons 实心直取 a()，拖动照的是深色手柄图、和点完落定的绿气泡不是一张。其余格 a() 与 APNG 末帧同图（逐格核过 recommend/discover/mine）。
- 改只先锋 TxfIcons：社群格（d() 资源名 app_home_icon_test_click 认）实心改解析 APNG 逐帧合成末帧（31 帧、末帧 86x71@4,6，fcTL 矩形/dispose/blend 按规范合成，本地合成与官方末帧逐像素一致 diff 0），解析失败如实记日志退 a()；TxfSpec fillIconOverrideFirst 只先锋开，通用探针学的手柄图不占缓存。底色去除三件、底部让开不动。
- 第二件根因：先锋没开 fillRevealByCapsuleClip，拖动是默认整格 alpha 渐变（线框打底、实心 alpha=覆盖比例整格叠），照到图标按距离一帧一帧变样，社群两态形状完全不同最明显。改 TxfSpec fillRevealByCapsuleClip 只先锋开（共用开关默认关、微信/闲鱼/淘宝/得物/京东此前已开，其它家不变）：实心 alpha=1 只画胶囊盖住的那截、线框打底，盖多少露多少。
- 画面预期：拖动照到社群露的是绿气泡笑脸那一张、按胶囊盖住比例一截一截露，不再深色手柄图、也不再整格渐变一帧帧变；点社群 APNG 动画照常、落定同图。
- 本地验证：TxfIcons 单文件 javac 桩编译通过、git diff --check 本批文件通过、括号平衡、开关链 grep（fillReveal/fillIconOverrideFirst 只先锋分类开）；本地不能完整编译，CI 才是完整构建。真机未验，不推送不发版，等山口批准。

## 未发版（叠在 0.2.200+Muse 对话框本地批之上，版本号仍 0.2.200，真机未验）Muse 状态胶囊90%/对话框恢复实色/内容被对话框压着

- 证据：山口 2026-12-28 01:30 两张截图（15250 cf 聊天状态胶囊「努力工作中」透明、15251 主聊状态胶囊「计数 Muse 标签」有底、对话框压 Dock、内容穿对话框）+ 01:27 日志（只有 Muse 一家）。01:30 定状态胶囊和对话框一样压 90% 不透明、位置原生；01:31 补充状态胶囊有时直接透明有时没透明、对话框有时恢复实色、内容会被对话框压着（内容停对话框上方、能从 Dock 后面过）。
- 状态胶囊：拆官方包 21.0.0.28.138 核对链 X.190 骨架第31参 showStatusPill→X.15Y→X.15W→X.15S.A01 页眉（showStatusPill 决定 scrim 高、scrimProgress 决定页眉底 alpha），胶囊背景 alpha 随滚动 scrim 进度变，所以一会儿透明一会儿实色。改只 Muse MuseBarHook 绘制节点入口：顶部居中宽胶囊纯色背景节点（宽80..220dp/高36..84dp/宽>高1.4倍/顶48dp下/底280dp上/居中12dp内，头像方节点和日期小胶囊不进）alpha 精确压到 230（透明帧也提上来），形状位置原生不动，日志记矩形/原颜色。假设标明：若胶囊透明是图层 alpha 不是颜色 alpha，颜色压 90% 只能封顶、透明帧仍透明，下一轮日志状态胶囊实测行颜色 alpha 值能证明。
- 对话框恢复实色：认框学习判据严（宽八成/贴边28dp/底边窗/只认纯色），键盘动画/侧栏右移/渐变背景帧认框失败就没人压 alpha、那帧恢复实色。改压透明宽判据单独走（宽七成/左右内缩6..40dp/高36..520dp/底边 Dock 带上方260dp内，整宽贴边渐变底色带不进、仍走压全透明路），纯色压 alpha、渐变压色标 alpha（copyBrushAlpha press90），只压不学底边不计整体；绘制前每帧压，宿主写回实色当帧压回，写回次数记日志。
- 审批段认错：01:27 日志整体顶边2309/整体高142dp，01:27 截图对话框上方无审批卡是消息卡片，那段宽段被认成审批带偏整体高/让开量。改审批段颜色必须和单对话框段同 RGB 才认（主段色未量到先放行日志写明），颜色对不上不计整体、不掉进主段学习、护住节点不被底色带压透明，日志记段矩形/段颜色/主段颜色。
- 内容被对话框压着：上一批聊天让开量已含对话框整体高，本批补触发：对话框高度首次量到/变化>4px 请宿主重排，量到前那次组合只给 Dock 让开量的旧停位被刷新，消息停对话框整体上方、视口满高仍从 Dock 后面过。
- 底线：第30参 drawBehindNavigationBars 不动，状态胶囊/对话框位置形状原生，审批连整体90%、箭头同步、侧栏右移保持。只改 Muse 分类 MuseBarHook.java+STATUS.md，无共用开关，版本号不动，不推送不发版。
- 本地验证：git diff --check 本批文件通过、括号平衡（{}384/384、()1312/1312、[]140/140）、残留 grep（nowMsUnused=0）、android.jar+桩 javac 单文件编译 MuseBarHook 通过、版本号仍 0.2.200/400、第30参 args[30]=true 只读核对仍在。本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.200 之上，版本号仍 0.2.200，真机未验）Muse 对话框键盘动画学错底边+聊天让开量没含对话框高

- 证据范围：山口 2026-12-28 01:27 上传日志 hoverbar-log-1228-0127 只有 Muse 一家 140 行，其余 20 家（微信/QQ/YouTube/小红书/闲鱼/淘宝/拼多多/得物/贴吧/阿里云盘/腾讯先锋/番茄/抖音/快手/京东/联通/陌陌/Instagram/丝目/支付宝）不在这份日志里，本批不判这 20 家、不改这 20 家。
- Muse 判读（日志实证，成功项等山口确认画勾、不自画）：认栏成功 5 格两态图齐（第5格 CONNECTIONS 线框=实心同 id 2131230893，原生是否同图待山口画面确认）；底色第30参 drawBehindNavigationBars false→true、contentBottomPadding=0、渐变带压透明、导航栏色透明；角标五格全 args[5]=null 无样本、不能判；长按拖动胶囊位置/选中态比例跟手、松手切格走原生 A07；审批卡 90% 不透明已压、侧栏右移 481px 同步。以上等山口确认。
- 问题一对话框掉最底下（日志实证根因）：键盘升起动画底边 2507→2151 逐帧上移，旧合理带屏底 110dp 太宽，推算原生底边 2780→2715→2654→…→2424 全在带内被逐帧学走（每步约 60px 小于旧 24dp 大跳变门槛、渐变绕过确认），计算 offset -84dp 漂到 0，01:26:57 重组应用 offset=0 对话框掉回底边 2772。改只 Muse MuseBarHook：合理带收紧屏底 20dp 内（真值 2739-2747 距屏底约 8-10dp）；已学底边变化 >2px 要同值稳定满 300ms 才认，键盘动画帧不重复学不进去；屏高变带内立即重学。
- 问题二 offset 够不到目标：Dock 顶边 2473/屏高 2772、原生底边 2747 到目标 2460 要抬 88.7dp，旧钳 -84dp 底边停 Dock 顶边下方 15px。钳制放宽 -100dp。
- 问题三对话内容只在 Dock 上方（日志实证）：聊天 LazyColumn 不是 reverseLayout，旧判据只认反向列表，聊天列表只给 Dock 让开量 96dp、没含对话框高 85dp，消息停 Dock 上方/对话框后面。改聊天页且对话框已量到就按 chatClearanceDp（Dock 让开+整体高+8dp）让开、不看 reverse，日志记 reverse 值+modifier 链证明认的哪条列表；其它页反向列表不碰。代价：聊天页其它 LazyColumn（如侧栏列表）也可能多让开，下一轮日志链名可判、画面为准。
- 日志说真话：对话框实测行旧文案称底边停 Dock 顶边上方 4dp，偏差 263px 时也不改口，改成目标底边+偏差见上。
- 底线：第 30 参不动、审批连整体 90%、箭头同步、侧栏右移保持。只改 Muse 分类 MuseBarHook.java+STATUS.md，无共用开关，版本号不动，不推送不发版。
- 本地验证：git diff --check 本批文件、括号平衡、残留 grep；本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 0.2.200（2026-12-28 00:28 山口批准发版，改完这版就这样，真机未验）Muse对话框飘移/贴吧先锋丝目陌陌微信QQ支付宝闲鱼淘宝拼多多得物京东

- 含下面叠在 0.2.199 之上的全部本地批次：Muse 对话框位置飘移+对话内容停对话框上方，贴吧高亮颜色/中间+、腾讯先锋/拼多多/得物/陌陌拖动高亮、丝目/陌陌/淘宝/得物重影、微信/闲鱼/淘宝/得物/京东胶囊盖多少露多少、QQ 位置动画、支付宝大小动画视频首页回顶部、闲鱼动画背景/中间按钮、淘宝位置、京东选中图标变小。YouTube/Instagram 山口已确认没问题画勾。全部真机未验，不宣称修好，画面为准。

## 未发版（叠在 0.2.199+Muse 对话框本地批之上，版本号仍 0.2.199，真机未验）贴吧/腾讯先锋/丝目/陌陌/微信/QQ/支付宝/闲鱼/淘宝/拼多多/得物/京东

- 证据范围：山口 2026-12-27 23:58 上传日志 hoverbar-log-1227-2358 只有腾讯先锋/丝目/陌陌三家；贴吧/QQ/支付宝/闲鱼/淘宝/拼多多/得物/京东不在这份日志里，靠官方包拆包+代码+山口画面判读，不声称日志判过。YouTube/Instagram 山口 23:53 确认没问题画勾：YouTube 生效代码 YoutubeSpec fillInkFromNativeSelected() 选中墨迹照原生实测色；Instagram 生效代码 InstagramAvatar+InstagramSpec.iconOverride 第五格两态保持头像、不叠描边不变色。
- 贴吧（23:55 高亮颜色不对、23:56 中间+不对）：宿主 p()/q() 用 WebPManager.getPureDrawable(资源,CAM_X0105 皮肤色) 给纯图上色，直取字段 p 资源原图不带皮肤色。改只贴吧 TiebaIcons：实心直取 p 资源后量原生图标层字段 e 当前图主色当真皮肤色、整图墨迹重染（取不到退 CAM_X0105 资源色含深色）；中间+先合成原生格内圆底+加号层（排除文字/角标），合成不出或只有白墨迹才拿官方 icon_tabbar_add_n 字形染皮肤色。日志记格/资源 id/原主色/皮肤色/重染主色/合成层名尺寸。
- 腾讯先锋（23:56 拖动没高亮点一下就有了；底色已去除、底部让开不动）：23:58 日志格1-4 线框学到实心未学、点格4 变 APNGDrawable 才学到。官方包 8.0.0.7029501：栏字段 c 是 tab 数据 List、格 tag=下标，宿主 q() 换图不调 setSelected，实体 a()=选中资源/e()=未选中/d()=APNG。改只先锋新增 TxfIcons（白名单已加）：fill 直取 a()、line 直取 e()（格0 线框也没学到，附带项可单独摘），URL 路 a()=0 如实记日志不冒充。画面预期进先锋五格两态齐、拖动按比例变实心、点格 APNG 照常。
- 丝目（23:57 还是重影、底色未去除）：23:58 日志两态学到不同图、互补淡化开、墨迹框对齐。重影第二层是胶囊折射取样层图标文字（LiquidBottomTabs combined backdrop+lens 色差）叠主层。改共用开关 capsuleRefractsSampledContent 默认开（Kyant 原样）、只丝目/陌陌/淘宝/得物关，胶囊只折射宿主背景。底色：容器底=页根底=2772 露出 0 是假通过，内容停 2593、条带 2593-2772 只有 DecorView/窗口色 0xff100e1c 在画，旧 paveInner 被页根 55dp 下内边距挡住够不到。改只丝目 SimuBaseColor：页内最深整宽滚动层负下边距穿过条带到屏底、下内边距补原生栏高保末端、粘性控件不动、拆除还原；复查认条带覆盖层真像素、没有就警告说窗口色在画，不假成功。
- 陌陌（23:57 拖动没高亮点一下就有了、重影）：23:58 日志 SVGA=无帧方法。帧方法不在 View 上在 SVGADrawable（getCurrentFrame/setCurrentFrame$svgalibrary_release/getVideoItem().getFrames），旧探针在 View 上找必然没方法；两态同资产帧0/末帧。改只陌陌新增 MomoIcons（白名单已加）：iv_tab drawable 推帧0抓线框、末帧抓实心、恢复原帧，只认 getItemSvga/iv_tab 不认隐藏 bubble_temp_img（全画幅图污染缓存是重影一层）；fillIconOverrideFirst+animFrameNoFillCache 只陌陌开、删陌陌无效 svgaEndFrameProbe、互补保留、胶囊取样折射关。日志记 url/总帧/线框帧/实心帧/恢复原帧/墨迹框。
- 微信（12-28 00:04 拖动高亮渐变不对）/闲鱼（00:14 高亮可以了但和微信一样，半勾）/淘宝（00:17 重影、和微信一样）/得物（00:19 拖动没高亮、重影）/京东（00:21 和微信一样，半勾）：整格 alpha 渐变不对，正确胶囊盖多少露多少。改共用开关 fillRevealByCapsuleClip 默认关、只微信/闲鱼/淘宝/得物/京东开：线框不透明打底，实心 alpha=1 只画胶囊覆盖图标框的那截横向区间（IsoOverlay 主层 clip+FallbackDock 同口径），文字墨迹覆盖过半硬切。微信撤 complementaryCrossfade；淘宝/得物互补关+胶囊取样折射关（半程双轮廓+折射第二层=重影）；丝目/陌陌同轮廓换色保留互补只关折射。
- QQ（00:05 图标文字位置偏移、动画没有了）：旧两态 44dp 整格裁图塞 36dp 框、总高 53dp 文字顶 44.5dp 整组偏；动画轻帧不裁格、QQ 无 ImageView 轻帧恒空没帧推。改只 QQ QqIcons 重写：线框/实心/动画都画 TabDragAnimationView 层本体同尺寸对齐（翻 I/BACK、I/ENTER 推 Lottie 末帧抓、恢复状态进度），iconDisplayDp 36->29 照原生层、总高 46dp，animIcon 直取当前层帧、animFrameNoFillCache 只 QQ 开。画面预期图标居中原生大小、点格 ENTER 动画约 0.3-0.4s 逐帧推。
- 支付宝（00:07 大小不一致动画怪、00:08 动画图标变小、00:09 视频 tab 图标不对、00:10 首页图标不完全对、首页上滑回顶部、00:11 回顶部了还在显示回顶部）：各格 tab_icon 画布留白不同塞 24dp 框墨迹高不一致；动画 APNG 画布 150/180 字形只占约 43%/36% 动画中变小、跟随 42 帧截断 0.47-1.17s 动画；视频格只有自定义开关开才显 selected_iv 发布图、关时是 tab_selected_life 高亮，旧无条件取发布图认错；首页真选中图是 selected_fl 大图标层（currentShowIcon 1=首页 2=回顶部 3=推荐），通用学的是普通图、实心缓存被本家图保护不重问所以回顶部后不恢复。改只支付宝 AlipaySpec+共用 dynamicFillIcon 默认关只支付宝格0/2（京东后全格借用见下）：五格两态直取 tab_icon selector、首页直取 selected_fl 合成、视频按自定义开关选发布/高亮，五格+动画帧按落定墨迹高比例中位归一同方画布同墨迹高、动画首帧定缩放后同变换、跟随 42->150 帧，状态变 350ms 后同值 setText 触发刷新抓落定态。日志逐格记来源/墨迹框/墨迹高比/首页状态/视频自定义/动画缩放。
- 闲鱼（00:16 动画图标有背景、中间卖闲置太小）：Lottie 画布 84x84 无背景色，整块背景是 animIcon drawView 带层背景。改只闲鱼：动画帧临时摘 Lottie 层背景+边框同色洪泛去背景（内部同色不连边不动、透明角黄底不触发返回同对象），落定/实心同去；中间发布层原生 82x72dp 塞 24dp 框太小，共用每格 iconDisplayDp(index,count) 默认同整家、只闲鱼格2=46dp 其余 24dp（IsoOverlay/FallbackDock/角标锚点同口径）。
- 淘宝（00:17 图标文字位置不对）：官方 mIconView 52dp 画布字形墨迹 y8.5-31.25dp、下段烘焙文字，旧 44x33.8 裁格图带 12.5dp 留白塞 36dp 框整组偏。改只淘宝 TaobaoIcons：五格两态直取 mUnSelectedDrawable/mSelectedDrawable 裁字形带 30dp 方画布（中心对字形中心、不碰烘焙文字、首页装扮层不进图），显示框 36->30dp 总高 47dp，撤旧首页单图 iconOverride，fillIconOverrideFirst+animIcon 落定实心+animFrameNoFillCache 只淘宝开。
- 拼多多（00:18 拖动没高亮点一下就有了）：PddSpec 没开 fillIconOverrideFirst，通用探针假图占缓存直取轮不到；且宿主 ir1.e.c 先把 URL 映射成资源 id 字符串再查 Bitmap 缓存，旧直取拿原始 URL 查两头 miss。改只拼多多：fillIconOverrideFirst 只拼多多开，PddIcons 候选字段 bizSetImageSelected/image_selected（全空才 bizSetImage）/gif_image_selected，先宿主映射再多键查缓存、映射数字 id 直接解资源。自定义 URL 没点过可能仍先不高亮、日志写明哪格 miss。
- 得物（00:19）：每格只有浅/深两层动态图，隐藏层是另一主题同态图不是选中态，旧把隐藏浅色未选中当实心学、深色上拖等于没高亮；没开 fillIconOverrideFirst 假图占缓存。改只得物 DewuIcons 重写：选中图取官方本地资源、取前可见层与本地四图逐像素验真对上才返回同主题选中图，对不上如实返回空警告不冒充；fillIconOverrideFirst 只得物开。活动动态图/宿主更新 id 漂移时学不到、日志警告。
- 京东（00:22 选中图标有时变很小）：本家裁墨迹图不会变小，变小是通用 156 带边图墨迹约 65px 塞 20dp 框只剩约 8dp 混进实心（动画轻帧写缓存+节流挡回本家图、选中捕获锁死不替换、探针裁格）。改只京东 JdIcons/JdSpec：两态裁墨迹居中同边长方画布、缓存命中先于节流、学到过不返回 null 退上次同框型图、animIcon 同框型落定图带原生变换，dynamicFillIcon 全格+animFrameNoFillCache 只京东开破锁死；noBaseColor/悬浮岛/20dp/fillReveal 不动。
- 共用层整合（默认关/开只点名家，其它家不变）：capsuleRefractsSampledContent 默认开只丝目/陌陌/淘宝/得物关；fillRevealByCapsuleClip 默认关只微信/闲鱼/淘宝/得物/京东开；dynamicFillIcon 默认关只支付宝格0/2+京东全格；每格 iconDisplayDp 默认同整家只闲鱼格2=46；fillIconOverrideFirst 新增只拼多多/得物/淘宝开（闲鱼/支付宝/京东/陌陌此前已开）；animFrameNoFillCache 新增只 QQ/淘宝/京东开。build.sh 白名单加 TxfIcons/MomoIcons（其余本批文件此前已在白名单）。
- 本地验证：git diff --check 全仓通过、括号平衡（3 文件括号计数差在字符串/注释里，各子批 javac 桩编译通过）、开关链 grep、残留 grep（陌陌 svgaEndFrameProbe 残留 0）、版本号仍 0.2.199/399。本地不能完整编译，CI 才是完整构建。全部真机未验，等山口批准再发下一版。

## 未发版（叠在 0.2.199 之上，版本号仍 0.2.199，真机未验）Muse 对话框位置飘移+对话内容只在 Dock 上方

- 山口真机 0.2.199（2026-12-27 23:42）：Muse 对话只在 Dock 上方，对话框刚打开软件位置对得上，有时跑上面、有时去最底下；23:43 补充对话内容只在 Dock 上方。无新日志，以下根因是代码判读、标明推测，下一轮日志逐项证明。
- 跑上面主嫌疑：审批卡段判据认整体顶边，认中后整体顶边上移到审批顶边，下一帧审批段底边（=对话框顶边）对不上判据、掉进主段学习，把审批底边学成原生底边，offset 算大带跑向上。改法只 Muse 分类 MuseBarHook：审批判据改认单对话框段顶边 composerMainTopPx，审批段每帧都认中、不进主段学习。
- 来回飘反馈回路：重组换新 offset 后旧帧/另一整列绘制实测仍减新 offset，原生底边算错、下一轮反向放大；键盘动画底边也被直接学。改法：offset 变更后 50ms 内不学原生底边；原生底边只认屏底 110dp 合理带；大跳变（>24dp）连续 3 次同值才认，屏高变立即重学；offset 钳制 -84..0dp（原生底边至多屏底、目标 Dock 顶边上方 4dp，抬高量不可能超约 76dp）；实测窗放宽到 Dock 顶边上方 200dp，跑上去也量得回。
- 去最底下：闪退防护一命中本进程永久停用。改法：对话框/箭头防护改 10 秒冷却后重试（proceed 抛错本就原生参数重试兜得住），命中记次数+offset+Dock 顶边，不再 warnOnce 只记一次。箭头改跟对话框实际已应用 offset 走，不跟刚算新值走，相对位置不飘。
- 内容只在 Dock 上方：整体高旧代码只许变大，审批消失后聊天让开量还按审批整体大高算（最高钳 240dp），消息被顶到只露 Dock 上方一大截空白。改法：单段高/审批顶边/审批最近量到时刻分开记，审批 1 秒内量到才算整体高，消失缩回单段高（单段钳 160dp、整体钳 240dp）；内容视口仍满高、滑动从 Dock 后面过，让开量只决定滑到底最后一项停整体上方 8dp，消息停对话框整体上方保持。
- 日志：对话框抬高 offset 变 >2dp 记 offset/原生底边/Dock 顶边/屏高/防护次数；实测记底边/原生底边/单段高/整体高/审批新鲜/顶边/Dock 顶边/目标底边/偏差/已应用 offset/计算 offset/防护次数（偏差 >6dp 每 2 秒记）；不学原生底边记原因/推算值/已学值；让开记单段高/审批最近量到毫秒前。下一轮能证明位置为什么飘、哪道闸拦的。
- 底线：第 30 参 drawBehindNavigationBars=true 那处绝不动，底色去除保持；审批卡连对话框 90% 不透明、箭头同步、侧边栏右移保持。只改 Muse 分类 MuseBarHook.java+STATUS.md，版本号不动。
- 本地验证：git diff --check、括号平衡、残留 grep；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 0.2.199（2026-12-27 20:53 山口批准发版，真机未验）Muse闪退防护/腾讯先锋让开/丝目/YouTube/Instagram/陌陌/联通贴吧得物/拼多多京东闲鱼支付宝QQ微信淘宝

- 含下面叠在 0.2.198 之上的全部本地批次：Muse 闪退防护+审批卡连对话框 90% 不透明+箭头同步抬高、腾讯先锋内容底部让开、丝目重影+底色、YouTube 高亮颜色、Instagram 第五格头像保持头像、陌陌底色闪/学图/重影、联通/贴吧/得物拖动高亮+图标大小、拼多多/京东/闲鱼/支付宝/QQ/微信/淘宝拖动高亮+图标大小+底色/动画。全部真机未验，不宣称修好，画面为准。

## 未发版（叠在 0.2.198+Muse闪退防护/腾讯先锋让开/丝目重影底色/YouTube颜色/Instagram头像/陌陌/联通贴吧得物本地批之上，版本号仍 0.2.198，真机未验）拼多多/京东/闲鱼/支付宝/QQ/微信/淘宝拖动高亮+图标大小+底色/动画

- 拼多多（2026-12-27 20:14 山口真机：拖动没高亮点一下就有了；首页上滑导航栏底色出现、下滑没有）：19:33 日志五格实心假学状态探针裁格 143x117、线框图标层 156x156，拖动比例正常。官方包 8.37.0 核对：图标是服务端 URL 图（HomeBottomTab.image/image_selected/bizSetImageSelected/gif_image_selected），宿主代码 Glide 换图、翻 selected 不换图。改法只拼多多分类新增 PddIcons（build.sh 白名单已加）：fillIconOverride 按选中 URL 查宿主 Bitmap 缓存（实例+静态 Map）/本地资源/本地文件直取选中图，取不到返回 null 并记「选中图未载入缓存 url尾/缓存条目」，不拿线框冒充；URL 改写后缓存键对不上/选中图没预载是已知风险，下一轮日志逐格证明命中没命中。底色上滑出现根因在共用层导航栏色钩子：原生栏藏着时（上滑藏栏收圆）宿主写回深色导航栏色不拦截，下滑栏回来才重压透明。Spec 新增 keepNavTransparentWhenBarHidden 默认关、只 PddSpec 开，藏栏时也拦截写回改透明并记日志；收圆逻辑照山口总规则不动。
- 京东（20:16：拖动没高亮点一下就有了、图标太小、原生悬浮底栏没去除；京东不去底色，藏原生栏是认栏）：19:33 日志格1-4 实心假学探针裁格 143x117、点后选中捕获 156x156，锚点 AiNavigationGroup#fl alpha 一直 0。官方包 16.2.85 拆包（手机 16.2.86 差一版）：选中/未选中靠宿主 setClick/setDefault 换 clickDrawable/defaultDrawable，翻 selected 不换图；字形原生 20dp 宽画在格宽坐标系，通用取图栅格 156 方画布墨迹只剩约 10dp。改法只京东分类新增 JdIcons/JdIsland（白名单已加）：两态直读 click/defaultDrawable 的 bitmap 字段裁墨迹（不带自绘角标/红点），iconDisplayDp=20 照原生字形；悬浮岛真层不在锚点里（选中胶囊 AiTabSelectShadow 切 tab 自己冒出来、NavBoxContainer 阴影层、岛底兄弟层/父链背景未实证），JdIsland 挂载/选中变化时调宿主 hideSelectShadowForIsland+关阴影开关+逐层记兄弟层名位置 alpha/vis/背景并藏与锚点重叠或岛层类名的层，拆除全恢复，藏不净记警告不假成功；keepNativeBarAlphaZero 只京东开防收圆后 alpha 抬回。下一轮「京东:悬浮底栏藏匿」日志证明真层是哪层。
- 闲鱼（20:17：底色未去除、切换 tab 卡、动画没和原生一样、中间图标不显示、拖动没高亮点一下就有了）：官方包 7.29.70 布局核对，底栏外壳内有 16dp 渐变阴影层（src=bg_tabbar_shadow）和 indicator_bg 图层，旧版只清 background 清不掉 src 图，宿主把外壳 alpha 写回 1 时露成底色带。改法只闲鱼分类：XianyuBaseColor 摘阴影层/indicator_bg 的 src+alpha 归零（原值记账、拆除还原），外壳 alpha 每帧廉价守 0，具名层只在外壳子树找不再 decor 全树扫，复查全量降到 60/45/30/15/1 五帧；若日志证明图层已摘外壳 alpha=0 画面还有白条，那是内容没铺到 Dock 后，本批没动内容层，推测标明。中间格真发布图在壳内 post_wrapper，iconOverride(2) 直取；实心直取 tag 的 pageParam.iconSelectedResId（自定义 URL 图取不到记日志退通用）；真动画层是 Lottie 覆盖层不是 tab_icon，animIcon 先认 Lottie 本体逐帧画、静态图同 drawable 返回同一对象省像素比对。
- 支付宝（20:19：中间高亮图标识别错误、动画卡；20:21 动画没完时拖动高亮图标被动画帧带变）：官方包核对中间格选中时藏 tab_icon+标签、只显 selected_iv 宽发布图，19:33 日志格2实心学的是 tab_icon selector 选中态 170x138 认错层。改法只支付宝分类：fillIconOverride(2) 直取 selected_iv 当前 drawable，格2标签读被藏标签层不消失；选中动画是 TabIconGifView 动图层，animIcon 直认可见 Gif 层画本体、静态图同 drawable 返回同一对象，底色复查全量降五帧。发布图是宽图喂 24dp 方框等比缩小，原生选中宽度在分包资源查不到数值，没做每格宽度，山口要原生大小再加每格图标宽开关。
- 动画拖动冲突（闲鱼/支付宝）：共用层 refreshAnimationFrame 每帧把动画中间帧写进 fillIconCache，拖动停跟随后胶囊用的还是中间帧。Spec 新增 animFrameNoFillCache 默认关、只闲鱼/支付宝开：动画帧只推画面不进实心缓存，拖动开始把画面实心换回落定图并记日志，松手照旧跟随动画、结束全量对账。其它家不变。
- QQ（20:22：拖动没高亮点一下就有了、图标太小）：19:33 日志格内无 ImageView、图标裁格 140x107px，未选中格实心未学到、选中格选中捕获。官方包 9.5.0 核对图标层是 TabDragAnimationView 自绘 Lottie（assets/tab/default_day/night.zip，ENTER 动画 ip=10 到 op≈19-22），宿主 setPressChanged 播动画、翻 selected 不换图。改法只 QQ 分类新增 QqIcons（白名单已加）：fillIconOverride 临时翻 pressed/ENTER 状态把 Lottie 推到末帧抓图再恢复原状态/进度/播放，翻前后同图或空图返回 null 不假学，逐格日志记 enter/back 文件名/图标层实测尺寸/裁格；iconDisplayDp=36 照原生图标层约 29dp 放大对齐（旧 24dp 框里字形约 16dp），总高 53dp 在 64dp 栏内不重叠。
- 微信（20:23：拖动没高亮点一下就有了、图标太小）：19:33 日志四格实心全未学到拖动暂用线框，点后选中捕获才记住。官方包 8.0.81 拆包：图标层自绘 TabIconView，字段 d=选中实心 icons_filled_*_hl、e=未选中线框 icons_outlined_*、f=过渡，切换只改 focusAlpha 交叉淡化、翻 selected 不换图；原生图标层 28x28dp，旧 44dp 裁格图塞 24dp 框墨迹只剩约 13dp。改法只微信分类新增 WechatIcons（白名单已加）：实心直取字段 d+paint m、线框直取字段 e+paint n 两态同尺寸同对齐，complementaryCrossfade 只微信开照原生 alpha 互补，iconDisplayDp=28 照原生图标层；字段是混淆短名，宿主大版本改名日志会报没认到退通用取图。
- 淘宝（20:25：首页图标识别错误、图标太小、高亮已生效画勾一半、有重影落定拖动都有）：官方包 10.70.30 拆包，每格真图标层是字段 mIconView（52x52dp、两态图在 background 里），首页格多一层前景装扮 mIconForegroundView 内含 130x260px 大图，通用取图按面积认了装扮大图塞进图标框只剩半宽。改法只淘宝分类新增 TaobaoIcons（白名单已加）：iconOverride 只对格0直取 mIconView 本体按原生格内位置画进与其余四格同框型 44x34dp 画布，装扮层不进图，其余四格学图路和高亮已生效的路不动；代价明说首页覆盖图两态同图、拖动中首页不做颜色渐变胶囊高亮照常。iconDisplayDp=36（原生字形约 22dp，旧 24dp 框里约 12dp，36 框字形约 18dp，总高 53dp 不重叠）；五对两态图墨迹框完全一致只换灰↔橙，重影是同轮廓叠色，complementaryCrossfade 只淘宝开。
- 共用层整合（默认关、只点名家开，其它家不变）：Spec 新增 lineIconOverride 默认空（只微信/京东实现，线框直取先于通用取图进缓存，选中/未选中捕获不许覆盖本家两态图）；fillIconOverrideFirst 默认关（只闲鱼/支付宝/京东开，通用假图/认错层占缓存时先问本家直取替换，wantFill 随之为假省探针）；animFrameNoFillCache 默认关（只闲鱼/支付宝开，见上）。build.sh 白名单加 JdIcons/JdIsland/WechatIcons/TaobaoIcons（PddIcons/QqIcons 上批已加）。
- 本地验证：git diff --check（本批文件）、括号平衡、开关链 grep（默认关→只点名家开→共用层使用）、残留 grep；本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发 0.2.199。

## 未发版（叠在 0.2.198+Muse闪退防护/腾讯先锋让开/丝目重影底色/YouTube颜色/Instagram头像/陌陌本地批之上，版本号仍 0.2.198，真机未验）联通/贴吧/得物拖动没高亮+图标大小+得物重影底色

- 联通（2026-12-27 20:09 山口真机：拖动没高亮、点一下就有了；20:12 图标太大了）：19:33 日志五格实心假学状态探针裁格 156x128、线框同尺寸，拖动比例正常。官方包 13.3 核对：图标 main_tab_home_1/main_tab_home_select、其余 main_tab_*_1 未选中/main_tab_*_2 选中（60px@xxhdpi=20dp），宿主代码换图、翻 selected 不换图，通用资源名候选只找 _selected 等后缀找不到 _2/_select。改法只联通：Spec numberedTabResourceSibling 默认关、只 UnicomSpec 开，资源名候选先试 _1->_2/_select、_2/_select->_1（共用层只加默认关开关，其它家不变）；图标显示框 24->20dp 照原生（Spec iconDisplayDp 默认 24，只联通 20、得物 30，渲染层主层/取样层/兜底/角标锚点同口径，日志记显示尺寸）。
- 贴吧（20:10：拖动没高亮点一下就有了，中间 + 不显示）：19:33 日志四格实心假学探针裁格 143x117、中间格 owf$i 裁格取图线框已学到实心未学到。官方包 23.0.1.0 反编译 MainTabBottomOptIndicator：选中/未选中资源 id 在字段 p/o（setSelectedResId/setNormalResId），onTabSelected 代码 setImageDrawable(WebPManager 纯图) 换图，翻 selected 不换图。改法只贴吧分类新增 TiebaIcons（build.sh 白名单已加）：实心直取字段 p 资源图（Spec fillIconOverride 默认 null、只贴吧/得物实现），中间 + 官方图 icon_tabbar_add_n 直取两态同图保持 +，中间格 popupSlot 不乐观选中。日志记选中/未选中资源 id、+ 资源 id/取图。
- 得物（20:12：拖动没高亮点一下就有了、有重影、底色没去除、图标太小）：19:33 日志四格图标 DuImageLoaderView#iv_tab_*_dynamic_dark 137x104px、实心假学探针裁格 143x117/143x110，底色具名层已清但内容底 2545/2772 露出 227px。改法只得物：实心直取格内隐藏层动态图强制画（DewuIcons，build.sh 白名单已加，日志记隐藏层名/尺寸/格内图层）；重影开 complementaryCrossfade 只得物（共用开关默认关，丝目/陌陌/得物各自开）；底色改铺底——内容层（栏父层最高整宽可见兄弟）拉满父层底、下内边距补原生栏高保末端位置，内容从 Dock 后面过不刷色，日志记内容层名/底边/下内边距；图标显示框 24->30dp 照原生图标层约 42x32dp 调大。
- 本地验证：git diff --check（本批文件）、括号平衡、残留 grep；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.198+Muse闪退防护/腾讯先锋让开/丝目重影底色/YouTube颜色/Instagram头像本地批之上，版本号仍 0.2.198，真机未验）陌陌底色闪+拖动没高亮+重影

- 山口真机（2026-12-27 20:06）：陌陌底色一直闪，拖动没高亮、点一下就有了，有重影；补充重影点击选中落定和拖动都有。19:33 日志陌陌段：图标=MomoSVGAImageView#iv_tab 104x104，线框 156x156 未选中捕获、实心假学状态探针裁格 143x117（不同路不同尺寸），拖到格4 松手点后实心=选中捕获 156x156；底色包装层/分隔线/DecorView 已清、内容底 2587/2772 露出 185px、切页导航栏写回白 0xffffffff 再压透明，复查没去净。官方包 9.23.9 核对：tab SVGA 资产 item_*_light/home_tab_*，选中态是 SVGA 动画末帧、翻 selected 不动帧，dex 有 setCurrentFrame/getCurrentFrame。
- 底色闪根因：MomoBaseColor 旧版 60 帧复查每帧无条件 clearBg，背景已空也 setBackground(null)+清前景/tint，decor 全屏层每帧失效重绘，露出条在窗口白/透明间闪。改法只陌陌分类：背景非空才清、导航栏非透明才重压（navColor 实测）、连续稳定 12 帧停复查（写入钩子已登记拦截写回）；日志复查记本次实际清次数/稳定帧，下一轮能证明还闪不闪是写回还是重绘。
- 拖动没高亮：Spec 新增 svgaEndFrameProbe 默认关、只 MomoSpec 开（共用层只加默认关开关+探针，其它家不变，明说）；探针 selector/隐藏层/资源名/翻状态都学不到时把 SVGA 推到末帧抓图再恢复原帧（总帧数读 videoItem，diag 记帧号/总帧/同图学到），同路基线比对判真假，不冒充。
- 重影落定+拖动：线框全不透明打底、实心叠上，实心透明处线框透出双轮廓，落定也叠。MomoSpec 开 complementaryCrossfade（共用开关默认关，只陌陌和丝目各自开，其它家不变）：落定线框 alpha=0 只剩实心，拖动半程单张混色；日志每格记两态墨迹框/互补淡化开，下一轮判错位还是叠色。
- 本地验证：git diff --check（本批文件）、括号平衡、残留 grep；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.198+Muse闪退防护/腾讯先锋让开/丝目重影底色本地批之上，版本号仍 0.2.198，真机未验）YouTube 高亮颜色+Instagram 第五格头像保持头像

- 山口真机（2026-12-27 20:03）：YouTube 高亮颜色不对，拖动高亮选中态颜色和原生不对。19:33 日志 YouTube 段：四格无标签，格0 线框=selector未选中态/实心=选中捕获，格1/2 线框=未选中捕获/实心=selector选中态，格3 头像本家覆盖图；拖动比例正常。渲染层不给图标 tint、keepColor 全开不翻色，颜色来自取图本身：selector 复制图（ConstantState.newDrawable 不带宿主主题）+ tint 状态对不上时，实心无彩色偏离原生选中色（深色应近白/浅色应近黑），根因推测标明、日志此前没记两态颜色无法实证。
- 改法点到点只 YouTube：Spec 新增 fillInkFromNativeSelected 默认关、只 YoutubeSpec 开（共用层只加默认关开关+校正，其它 20 家不变）；按当前选中格原生图标实测无彩色主色校正各格实心无彩色像素（alpha 原样、彩色不碰、头像覆盖图不碰）。日志新增「YouTube:高亮实心色校正 原生选中实测主色=… 格i=来源/校正前->校正后」，下一轮能证明实心色来源和校正量。
- 山口真机（2026-12-27 20:04）：Instagram 第五个头像高亮不需要别的东西，保持头像。19:33 日志格4：线框=CircularImageView#tab_avatar 头像 156x156，实心=状态探针选中态(裁格) 143x117，拖动高亮裁格图叠头像就是多余物。改法只 Instagram 分类：新增 InstagramAvatar 只认 #tab_avatar 本体直取头像（位图叶子圆裁/直绘兜底，抓空保留上一份），InstagramSpec.iconOverride 末格两态同图保持头像，不叠选中态/描边/变色；build.sh 白名单加 InstagramAvatar.java。日志记第五格头像抓到路径/两态同图，抓不到警告记候选。
- 本地验证：git diff --check（本批文件）、括号平衡、残留 grep；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.198+Muse闪退防护/腾讯先锋让开本地批之上，版本号仍 0.2.198，真机未验）丝目拖动重影+只有我的页底色去除

- 山口真机（2026-12-27 19:58）：丝目拖动有高亮但是有重影；只有「我的」界面底色去除了，其它界面底色还在（截图我的页内容从 Dock 后面过、无底色带）。
- 重影证据：19:33 日志丝目五格复合图 TextView、两态同 156x156、来源 selector/选中捕获/未选中捕获混合，拖动比例正常（胶囊 0.56/1.56/2.52/3.54，比例随拖动变）。官方包 5.18.0 核对：主栏 tab_index/news/dynamic/stream/useinfo 的 _n/_s 两态同一实心轮廓只换颜色（灰 94,94,104 ↔ 近白 247,247,255），墨迹框完全对齐（72x72/75x75 同框），原图不错位。根因：默认画法线框全不透明打底+实心按比例半透明叠，半程同轮廓双色叠影；胶囊取样层全格实心近白、透镜折射错位再叠一层。改法点到点只丝目：Spec 新增 complementaryCrossfade 默认关、只 SimuSpec 开，渲染层（IsoOverlay 主层+取样层、FallbackDock）线框 alpha=1-胶囊比例、实心 alpha=比例，取样层同口径不再全格实心；共用层只加默认关开关和推送，其它 20 家行为不变。日志丝目每格记两态墨迹框/尺寸/互补淡化开，拖动比例行照旧，下一轮能判错位还是叠色。
- 底色生效代码（记清）：SimuBaseColor 老铺底——祖先链拉满 decor、container 伸屏底+下内边距归零+背景压透明、页根拉满+下内边距补 55dp 保卡片原生、导航栏压透明。19:33 日志格0 首页/格4 我的复查都报铺满露出 0px，但真机只有我的去净。其它页没生效三层：①复查只跑 60 帧约半秒，其它页异步加载/重排半秒后把边距内边距写回底色回来，我的页静态所以只有它去净；②只铺 container 直接子页，真层在页内一层（ViewPager/壳内页根底停原生栏上沿露窗口色带）没铺到；③预登记底栏子树写在 logTruth 里 frames==1 才登记，但 logTruth 60 帧后才调、登记从没发生。改法只改丝目分类 SimuBaseColor：复查延长 300 帧盖异步落定（apply 差值检查无变化不写）；递归铺页内可见整宽高页样层（≥container 95% 宽、高≥屏高一半、顶在上四分之一，深度 4 预算 120，卡片不碰）；贴底整宽矮纯色无字孪生带压透明；预登记挪到 apply 第 1 帧真执行；container 背景已空不重复压。日志复查记复查帧/container 子层逐层类名尺寸底边背景色，下一轮逐页能判真层哪层没清。
- 本地验证：git diff --check（本批文件）、括号平衡、残留 grep；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.198 之上，版本号仍 0.2.198，真机未验）Muse 闪退防护+腾讯先锋内容底部让开

- 山口真机（2026-12-27 19:53）：装上 0.2.198 后 Muse 闪退。无闪退日志，根因推测标明：0.2.198 Muse 新代码里最可能在宿主布局/组合里崩且我们的 try/catch 兜不到的是对话框/箭头 offset 布局 lambda（X/3SE.A03+Proxy Function1 返回 Long，宿主布局拆 IntOffset 任一环对不上就崩）；其次改参后 proceed 抛错（PaddingValues 实现类塞不进参数类型）、90% 不透明每帧压 alpha+请重画形成重绘循环、实测抖动每帧请重排。
- 改法（只改 Muse 分类 MuseBarHook，第 30 参 drawBehindNavigationBars=true 那处绝不动）：Proxy 布局 lambda 整套删除，对话框/箭头改回 0.2.197 真机没闪的固定 offset（X/3SE.A01），实测修正靠下一次重组读新 offset；本批四处新钩子（对话框抬高/箭头同步/90% 不透明/内容让开）逐个加熔断防护：任一处抛错就停用那一处退回原生、本进程不再重试，改参后 proceed 抛错用原生参数重试一次，防护命中记日志「闪退防护命中」；内容让开改参前验 PaddingValues 实现类塞得进参数类型，不对停用退回原生；90% 不透明同一节点只第一次压时请重画，后续帧绘制前压本帧生效，断重绘循环；请宿主重排只在 offset 变 >1dp 时发，防抖动循环。宁可不生效不能闪退。
- 腾讯先锋（2026-12-27 19:54 山口真机：底色已去除，但最底部内容点不到）：底色老办法三件（负边距让位/摘孪生层/长高）不动，只改腾讯先锋分类 TxfBaseColor 内容底部让开——bleed 滚动层下内边距不再清零，改成 Dock 让开量（滚动层底边到 Dock 顶边+4dp，Dock 顶边=屏高-72dp），clipToPadding 仍关、内容照样从 Dock 后面过，滑到底最后一项停 Dock 上方 4dp 点得到，内容原生位置保持。日志记滚动层/内容底边/Dock 顶边/让开量。
- 本地验证：git diff --check（本批文件）、括号平衡、残留 grep（Proxy/offsetLambda 只剩注释说明删除原因）；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 0.2.198（2026-12-27 19:43 山口批准发版，真机未验）学图判真假/小红书图标/Muse审批卡连对话框90%/箭头同步抬高

- 含下面四批本地改动：20 家学图判真假/资源名找选中版/探针重试、小红书图标兜底、Muse 聊天页消息停对话框上方、审批卡连对话框 90% 不透明、回到底部箭头同步抬高。山口真机还报有的动画不正常、有的拖动先点 tab、有的重影，未逐家说，靠后续画面/日志判，不在本批宣称修好。

## 未发版（叠在当前本地批之上，版本号仍 0.2.197，真机未验）Muse 回到底部箭头同步抬高

- 山口真机截图（2026-12-27 19:38）：Muse 聊天页滑列表出现的蓝色向下箭头（回到底部）压在对话框下缘/Dock 上缘之间被挡一截。19:39 定口径：箭头位置也要和原生一样、相对对话框位置照原生不变，整体跟着对话框同步抬高，底边停 Dock 顶边上方 4dp 那套一起走，不单独给箭头发明新停位。
- 箭头节点拆官方包 21.0.0.28.138 核对，不靠几何猜：HatchConversationScrollingKt.A0B(LazyListState,Composer,Modifier,X/1M8,Function0,I,I,J,J) 是箭头组合函数（内容 lambda X/0Mp 带 $onScrolledToBottom，点击 X/2F7 判别值 21、统计标记 scroll_to_bottom_button）；调用方 X/1Rb 传原生 Modifier=BoxScope.align(BottomCenter).offset{IntOffset(0,-$bottomPadding.dp)}（X/2PI.A06=BiasAlignment(0,1)、X/2EZ 判别值 0 已核对）。旧代码无箭头处理。
- 根因：对话框整列被本模块 offset 抬高，箭头不在整列里没跟着抬，还停原生 bottomPadding 位置，被抬高后的对话框/Dock 挡一截。
- 改法（只改 Muse 分类 MuseBarHook）：钩 A0B，在原生 Modifier 链末尾追加同一个对话框 offset 布局 lambda（align/原生 offset 顺序原样，offset 本体拆出 composerOffsetLambda 复用、对话框原路不变）；箭头相对对话框照原生、跟着整体同步抬高，对话框长高/审批卡出现时原生 bottomPadding 本就跟着变、箭头照原生在整体上方走，本模块只补同步抬高这一份。日志记箭头认到/同步 offset/对话框顶边/Dock 顶边（offset 变了才记，不刷屏），钩子找不到/offset 构造失败记警告。
- 底线守住：第 30 参 drawBehindNavigationBars=true 那处绝不动，底色保持去除；对话框+审批卡连在一起 90% 不透明保持，消息停整体上方保持。
- 本地验证：git diff --check、括号平衡、残留 grep（见本批汇报）；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.197+Muse 聊天页+先点才记住第二轮本地批之上，版本号不动，真机未验）0.2.197 日志判读后补改+Muse 审批卡整体/90%不透明

- 证据：山口 2026-12-27 19:35 上传两份日志（19:33 的 1091 行 20 家逐家第一格拖到最后一格落下 + 19:35 的 36 行 Muse），以新份补全。覆盖 20 家+Muse，无缺家；小红书无拖动行（挂载失败，见下）。
- 日志支持第二轮假学推测：支付宝/番茄/闲鱼/京东/拼多多/得物/阿里云盘/贴吧/联通/腾讯先锋等多家首认实心=已学到(状态探针选中态(裁格))，但实心图是裁格尺寸 143x117、线框图是图标层 156x156，不同路不同尺寸——旧探针尺寸不同判学到、未选中裁格图冒充实心，正是先点才记住。拖动选中态比例 20 家都记（胶囊位置/每格比例随拖动变，松手落最后一格），比例机制没坏，坏在实心图本身。selector 学到的家（支付宝/Instagram/YouTube/丝目）两态同尺寸，证据较真。
- 诚实未学到组：微信四格线框实心全未学到、QQ 格1-3、抖音格0/1/3/4（发布格学到）、快手格1-3+格0线框、闲鱼/贴吧发布格、Instagram 格4 线框。淘宝/陌陌/拼多多格2 首认无图、布局落定后学到（时机问题，第二轮探针重试+格没布局不记账对症）。
- 小红书基础问题：四格图标没认到（格内有 ImageView、候选空图 0 个、裁格无墨迹），有图格子 1/5 挂载失败恢复原生栏，无拖动。补改（共用层）：藏层图标兜底（alpha 压低/藏起的图标层直接画 drawable 验墨迹认图，角标命名排除）；裁格中心无墨迹扫整格标签上方墨迹包围盒裁图；图标没认到时日志逐层记格内图层类/尺寸/vis/alpha/drawable，下一轮能判。裁格型格子资源 id 兜底：best 为空时格内任一非角标 ImageView 资源 id 走资源名找选中版（微信/QQ/抖音/快手）。
- 闲鱼动画：跟随 110 帧、变化帧 4、来源本家动画取图。变化帧少，画面是否还卡日志判不了，不下结论。
- 贴吧图标：五格取图墨迹都有，发布格线框后学到、实心未学到；图标在，0.2.196 空图顶掉嫌疑本轮未复现。
- Muse 审批卡（19:36 截图 Dock 后面审批卡露一截被挡，山口定审批卡和对话框按原生连在一起整体）：整体高度上限 240→520dp（带审批卡整体被旧上限量拒、offset 停默认值）；审批卡段（宽贴边纯色、底边贴对话框顶边）拼进整体顶边/整体高，聊天让开量跟整体高走，消息停整体上方；offset 本就作用整列，整体底边停 Dock 顶边上方 4dp，审批卡完整露在对话框上方能点。第 30 参不动。
- Muse 不透明度（19:37 山口定）：对话框和审批框都压到 90% 不透明（旧 95% 口径改 90%）。此前代码无不透明度压法（背景原生），新增认中整体节点颜色 alpha 压到 0xE6（约 90%），只压不提，形状原生、连在一起整体抬高保持；日志记压次数/原 alpha/压后 alpha，写不进去记警告。
- 本地验证：括号平衡、尾随空白、残留 grep（见本批汇报）；本地无 javac 不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 未发版（叠在 0.2.197+Muse 聊天页本地批之上，版本号不动，真机未验）20 家拖动先点才记住第二轮

- 山口真机 0.2.197（2026-12-27 19:25）：有其它家还是那些问题，咋共用都还是这样。无新日志（最新仍 12:28 的 20 家日志+12:32 Muse 补传），以下根因是代码判读+和 Gemini 讨论的推测，真机未证，下一轮日志逐格验。Muse 不动（自有控制器，不走 UnifiedDock 学图；底色第 30 参/对话框/侧边栏/其它界面让开确认没问题）。
- 为什么共用改了还是这样（推测）：①多数家选中图是宿主代码 setImageResource 换的，翻 selected/activated 根本不触发换图，0.2.197 探针三种捕获抓到的还是未选中图；②旧探针拿翻完的裁格图和当前图标层图比，sameBitmap 要求尺寸相同、尺寸不同就判学到，未选中裁格图冒充实心进缓存，wantFill 从此为假、探针再也不跑，先点一下真选中捕获才换对；③状态量不到时拿子层 selected/activated 判整格选中，多格都有子层态时每格未选中图都当选中捕获进实心缓存，同样挡死探针；④探针只试一次，首帧没布局/图标异步没加载探失败一锤定音；⑤探针按面积另挑图标层，常挑到整格图/角标层，和 readCell 认定的图标不是同一张。
- 改法（只改共用层 UnifiedDock，20 家一起）：探针每种捕获先同路抓基线、翻状态再抓、同路两张视觉比（bitmapsVisuallySame 缩 48x48 逐像素，尺寸不同也比得了）；图标层用 readCell 认定的同一张；drawable 状态直推；Lottie 类视图推进度到末帧抓图再恢复。实心和线框像素同图=没学到，清缓存重探（本家覆盖图除外）；选中捕获和线框同图不进实心缓存；状态只认格子本身、子层态不判整格选中，量不到时当前图按已学另一态推定归位。新增资源名找选中版：setImageResource/复合图钩子记资源 id（反射 mResource 兜底），当前图名按 _normal→_selected、_unselected→_selected、加 _selected/_sel/_active/_highlight/_on 等后缀找同名选中版，命中图须有墨迹、和当前图不同、宽高比接近才学。selector 取两态带 tint 状态色。格内收集深度 4→6。探针失败隔 1.5 秒最多再探 2 次（共 3 次，延后补刷触发，不常驻轮询），格没布局不探不记账。
- 日志证据：每格学图行记图标层类/drawable 类+stateful/资源 id/格尺寸/状态/selector 结果/资源名候选与命中/探针每种捕获结果（同图翻状态没换图/空图/学到）；拖动开始记每格线框/实心来源+两态同不同图，拖过去不变样能判没学到还是喂图问题；拖动选中态比例行照旧（IsoOverlay）。
- 本地验证：括号平衡、尾随空白清、残留 grep；UnifiedDock 是未跟踪文件 git diff --check 覆盖不到，手动查过。本地无 javac 不能完整编译，CI 才是完整构建。真机未验，日志不算修好证据，等山口批准再发。

## 未发版（叠在 0.2.197 之上，版本号不动，真机未验）Muse 聊天页消息停对话框上方/对话框抬太高修正

- 山口真机截图 0.2.197（2026-12-27 19:09）：Muse 聊天页对话框抬太高（比 Dock 顶边上方 4dp 高很多），聊天消息穿到对话框后面重叠（"在cf中发消息"那行压在消息文字上）。19:10-19:11 定口径：照原生效果，消息停对话框上方，对话框文字多了长高消息跟着让开，底边停 Dock 顶边上方 4dp、底色去除，不发明新停位。其它 Muse 界面他确认没问题，不动其它界面让开那套。
- 抬太高根因：没量到先 -64dp，而对话框原生底边本就停在屏底上方（自带导航/底栏让开约 44dp），-64 等于重复抬一遍；背景节点实测修正只在下一次重组才生效、没人触发重组，截图时还停在 -64；实测认节点太宽（消息气泡也可能被量成对话框，offset 算大）。改法：offset 改布局 lambda（X/3SE.A03，offset(Density.()->IntOffset)，拆官方包核对），布局时读实测 offset；量到原生底边后请宿主重排，下一帧修正到底边停 Dock 顶边上方 4dp，不等重组；没量到先 -32dp。实测认节点收紧：只认纯色背景（渐变带不认）、左右贴边 28dp 内（气泡右缘更远不认）、高 36..240dp（长高往上长）。认中的对话框背景节点不再压透明（压了消息从对话框后面透出来重叠）。lambda 构造失败退回固定 offset 并记警告。
- 聊天让开：上一批反向列表（聊天消息）明确不碰，消息底停在 Dock 带穿对话框后面。改法：只认聊天页（ConversationTabScreenKey）反向 LazyColumn，contentPadding bottom 抬到 Dock 让开量+对话框实测高+8dp 间隔，不按固定高度算；对话框长高、实测高变大，下一次重组（打字触发）让开量跟着变大，最后一项始终停对话框上方 8dp。没量到高先按 64dp。其它反向列表/其它界面让开原样不动。日志记聊天让开原 bottom→让开量/对话框高px/顶边/Dock 顶边，对话框实测行记底边/原生底边/高/顶边/offset，下一轮能证明停位和让开量。
- 底线守住：第 30 参 drawBehindNavigationBars=true 那处绝不动，底色保持去除；侧边栏右移保持；只改 Muse 分类（MuseBarHook+MuseDockController 重排请求）。
- 本地验证：git diff --check、括号平衡、残留 grep；本地不能完整编译，CI 才是完整构建。真机未验，等山口批准再发。

## 0.2.197（2026-12-27 18:56 山口批准发版，真机未验）拖动先点才记住/闲鱼动画/Muse对话框抬高/侧边栏右移/内容底部让开

- 山口真机：除 Muse 外 20 家拖动要先点一下高亮才记住；闲鱼动画有问题；Muse 底色终于去除（真机确认画勾，第 30 参 drawBehindNavigationBars=true 那处绝不动）但对话框点不到。
- 先点才记住根因（共用层，Muse 不动）：0.2.196 三条学习路真机没走通——裁格型格子 iconDrawableHash=0 被探针 hash!=0 闸门整条挡掉（0.2.193 日志认栏 69 格里 27 格裁格取图）；选中态只换 tint 颜色的家取图不带 tint、两态像素相同学不到；探针只翻 selected/activated 且只试一次，首帧没布局探失败一锤定音。改法：删 hash 闸门，探针三种捕获逐个试（图标层带 tint→复合图带复合 tint→裁格图标区，自绘格靠 isSelected 出选中态），checked 只改字段不触发宿主监听，探针记账键=图标身份+格尺寸+标签、变了重探；取图全程带 ImageView/复合 tint 状态色。日志每格实心来源带探针捕获种类（图标层/复合图/裁格），拖动选中态比例行照旧。
- 闲鱼动画（只改闲鱼分类）：跟随 42 帧在 120Hz 只有约 350ms，动画没播完跟随结束、中间帧当最终图钉住；通用轻帧按面积挑图、角标层出现会挑错。改法：闲鱼 animFollowFrames=110 帧，动画帧只认格内 #tab_icon 本体（FishReplaceableImage），认不到退通用轻帧；取图补 rotation。日志动画跟随结束记来源（本家动画取图/通用轻帧）+跟随/变化帧数。
- Muse 对话框：旧抬高成功路子恢复（远端 v0.2.187 hookComposerBox，0.2.152 日志抬高命中 2 次；旧 clone/hoverbar-main 无 Muse 分类、git 本地历史无此代码，远端提交里找到）。钩通用 Box X/11v.A03 认对话框整列 X/1E0/X/1E7（X/84W 解 A01），offset 放 modifier 链最外层整框抬、形状不变；抬高量不再固定 -4dp，按背景节点实测底边算到停 Dock 顶边上方 4dp（没量到先 -64dp）。挡板不再往 Dock 顶边上方盖 8dp。底色为什么不回来：第 30 参未动、骨架留白仍 0、内容仍铺屏底，offset 只挪对话框停位不改内容高度；日志记对话框实测底边/目标底边/offset，底色复查看骨架留白=0 与内容层底行。
- Muse 侧边栏右移（2026-12-27 18:41 山口点名：左上侧点开侧边栏 Dock 要和原生一样右移）：旧成功路子恢复——远端 v0.2.187 MuseBarHook.hookPanelOffset+MuseDockController.notePanelOffset（0.2.192 旧特殊全删时误删；旧 clone/hoverbar-main 无 Muse 分类）。钩侧栏控制器 X/1Je.A00() 读原生 pill 右移量 px，Dock+挡板 setTranslationX 同步右移、侧栏关回原位，不消失；pill 显隐日志恢复带侧栏/侧栏藏pill；挂载/回前台补应用当前偏移。日志记侧栏打开/关闭+偏移px+Dock右移px。第 30 参底色处未动、对话框抬高保持。
- Muse 其它界面内容最下面被挡（2026-12-27 18:43 山口点名：底色去除后内容铺屏底、最下面被 Dock 挡住点不到，聊天页对话框已抬高、其它界面没让开）：旧代码无成功路子（v0.2.187 骨架留白还在、内容停原生栏上方，无内容让开代码），新路子。拆官方包核对各页滚动容器 LazyColumn X/3PQ.A01/LazyVerticalGrid X/3PT.A00，页面自传 contentPadding（动态页实测 bottom=16dp）；只钩这两处把 contentPadding bottom 抬到 Dock 让开量（屏底到 Dock 顶边+4dp，约 76dp，start/top/end 原样，默认位清掉），列表视口仍满高、内容仍从 Dock 后面过，滑到底最后一项停 Dock 上方点得到；反向列表（聊天消息）不碰。第 30 参底色处未动、不恢复骨架 spacer、对话框抬高/侧边栏右移保持。日志每页记原 bottom→让开量/Dock 顶边/屏高/modifier 链（判误伤菜单弹层列表），哪页没列表日志就是哪页没覆盖。非滚动页底部按钮不在本批覆盖，真机未验。
- 本地验证：git diff --check、括号平衡、残留 grep；本地不能完整编译（无 javac，Gradle 跑不了），CI 才是完整构建。山口 18:56 批准推 0.2.197 发版。

## 0.2.196（2026-12-27，山口批准发版，真机未验）固定大小+拖动不稳/图标文字重叠/动画卡/贴吧无图标/日志全选

- 山口真机（0.2.195）：拖动不太稳定，有些生效不完全、有些没生效，图标和文字重叠；动画卡没有原生流畅；百度贴吧没有图标；日志那里要全选，不要一个一个选中。本批叠在固定大小批之上。
- 拖动不完全根因：实心图只靠 selector 取或被选中过才学到，没学到的格拖过去暂用线框图，胶囊照到也不变样；整条拖动每步都新起弹簧追手指，弹簧滞后加反复取消，胶囊位置和选中态比例断续；标签颜色在盖住过半才跳变、图标是渐变，看着像生效一半。改法：不用先点一遍也能学全——selector 试 selected/activated/checked/组合四种状态（TabLayout 用 activated）、格内藏着的另一态图层取来当另一态、再不行同步翻格子选中态取图后立刻恢复（不点格不切页、原生栏本就透明）；每种 drawable 只试一次不反复栅格。整条拖动改手指位置直达胶囊（snap），松手才弹簧落格；标签颜色按胶囊盖住比例渐变，和图标同比例。
- 图标文字重叠根因：标签行高没定死、长标签不截断会溢到邻格，取图可能取到图标文字一整张图，裁图会把文字裁进图标，兜底 Dock 排布和玻璃层不一致。改法：固定总高图标24+间距3+标签行高14=41dp，在 64dp 栏/56dp 胶囊里居中，标签定死行高、单行省略号、只占本格宽，图标框定死 24dp 等比放；取图整格大图降优先级、裁图只裁标签上方；兜底 Dock 同 41dp 居中排布。固定大小口径不变。
- 动画卡根因：逐帧跟随每帧跑全量 refresh——每格取图加两态 selector 栅格 2 倍、角标扫描、整表像素比对、整条重组，主线程一帧被取图吃掉，原生动画被拖卡。改法：跟随帧只读选中格 1 张图（轻量读，不取 selector 不扫角标不拼日志），其它格图对象原样共享只换选中格实心图，像素比对同对象直接跳过；selector/翻态取图按 drawable 只试一次，普通刷新不再每遍重栅格两态。跟随结束补一次全量对账，动画中间帧不留作最终图。
- 百度贴吧没图标：0.2.193 日志贴吧五格图标都取到了（TbImage 113x108、中间格裁图），0.2.195 两态学习是唯一动过取图的改动——最像 selector 某态取回全透明空图、空图进了缓存把真图顶掉（推测，真机未证）。改法：空图（全透明）永不进线框/实心缓存，取图候选逐个验墨迹、空候选跳过并计数记日志，已学到的空图当场清掉重学；贴吧每格取图结果（尺寸/墨迹/空图候选数/两态来源）进日志，下一轮逐格判。
- 日志全选：设置页日志「只记这几家」弹窗加全选/清空两钮，一键勾全部宿主；查看日志长按多选时顶栏也加全选，一键选全部日志行。
- 日志证据：每格线框/实心学没学到加来源（selector/藏层/翻态取图/选中捕获/覆盖图）、拖动时胶囊位置加每格选中态比例、显示口径行写图标24dp固定框/间距3dp/标签12sp行高14dp/总高41dp/栏64dp不重叠、动画跟随结束记每帧只读选中格1张图。
- 本地验证：git diff --check 通过、括号平衡、旧调用残留清；本地不能完整编译（无 javac，Gradle 跑不了），CI 才是完整构建。真机未验，日志不算修好证据，等山口批准才推。

## 0.2.196 固定大小部分（2026-12-27 18:05 山口批准先改，真机未验）图标文字固定大小

- 山口：有些图标没有跟随原生的大小，文字不太清楚；定固定大小，先改，然后他看拖动正常没。固定口径：图标恒 24dp 固定框、标签恒 12sp，每家一样，不跟随原生尺寸。
- 糊的根因：取图栅格 scale 上限 1 只缩小不放大，原生 24dp 源图只栅格到显示尺寸本身没超采样；Muse 本家取图只有显示 1 倍；兜底 Dock 非方形图标塞方框压/拉、文字 11dp 与玻璃层不一致。
- 改法：UnifiedDock drawableBitmap/imageViewIconBitmap 删 scale 上限，长边恒栅格到 48dp 像素（显示 2 倍），宽高比按原图保留；Muse 本家取图升 48dp 像素；IsoOverlay 图标/文字提固定常量 ICON_DP=24/LABEL_SP=12，两态图明写 ContentScale.Fit 等比放；FallbackDock 图标等比画进固定框、文字对齐 12dp。
- 动画不受影响：逐帧跟随链未动，动画帧同样 2 倍栅格，弹跳缩放都在固定框里播；实心图单独比对推送照旧。
- 日志：认栏/切格行带显示口径（图标24dp固定框等比/文字12sp、取图长边目标px）和每格取图/实心图实际像素尺寸，下一轮对账不糊。裁格子图/头像覆盖图尺寸也如实记，不假装 2 倍。
- 本地验证：git diff --check（改动四文件）通过、括号平衡、旧 scale 上限残留为零；本地不能完整编译，靠 CI。真机未验，画面才算。

## 0.2.195（2026-12-27，山口批准发版，真机反馈后，真机未验）选中态/长按高亮/动画图标

- 山口真机（0.2.193/0.2.194）：选中态慢一拍、长按拖动高亮没生效、有动画的图标没动画了，除 Muse。日志手势触发/落点齐但画面没动，以画面为准。
- 根因：其它家只喂当前态一张静态图，实心版 setTabFills(icons) 喂同一张，胶囊拖过去图标不变样；点格只记乐观选中不推画面，松手再冻 520ms 才补刷，延后补刷还被连环排队一推再推（QQ 日志点格到切格约 2 秒）；动画帧全在冻结期里，补刷时只剩落定静态图。Muse 线框/实心两套官方图预先喂好、点格立即 pushTabs、没有这层冻结，所以正常。
- 改法（共用层，21 家一起，无每家开关）：线框/实心两态分开学分开喂（selector 直接取两态，取不到按宿主实测选中分别捕获学，乐观选中不污染缓存，深浅切换重学）；点格/松手当帧 setSelectedOnly 推选中高亮；松手不再冻结，点格后逐帧跟随原生选中动画 42 帧（图标带视图缩放/位移/透明捕获，动画 drawable 逐帧取当前帧，像素没变的帧不重推）；延后补刷保留最早截止不许推迟；手指按着拖动期间仍不推宿主数据，胶囊靠已喂两态图跟手。
- 日志画面证据：点格当帧推选中高亮（带实心图已学到/未学到）、选中态推到画面层（setTabs/setSelectedOnly 来源）、画面高亮格随胶囊变化、落点/松手带胶囊位置、选中动画跟随结束记跟随帧/图标变化帧（变化帧 0=原生无动画或没取到）。
- 本地验证：git diff --check 通过、括号平衡、旧冻结符号残留为零（只剩注释说明旧版）；本地不能完整编译，CI 才是完整构建。真机未验，日志不算修好证据，山口已批准推 0.2.195 发版。

## 0.2.194（2026-12-27，山口批准发版，0.2.193 真机日志判读后，真机未验）基础五件

- 证据：12:28 日志 20 家 + 12:32 Muse 补传，21 家齐。拖动 21 家按下/触发/落点/松手都齐（第二拖无落点中间行是共用日志现象）；认栏 21 家锚点/格数对，淘宝认全 5 格。
- 共用日志：关键行通道绕详细/按家过滤（Muse 上一份零行根因是过滤+静默跳过）；数据没变不推降 I 级；续行分片加序号防接收端去重吞尾巴、整批原子落盘；复查判据只认栏带层/露出>2px 的全屏层/量不到内容底，整屏页背景露出 0 不再假报没去净，QQ 栏带假清仍防。
- 逐家：QQ 复查带层名单；淘宝父链整链压、露出 156px 如实报不铺底；得物露出 227px 改警告+具名层限深复压；腾讯先锋长高只许屏内未顶走层、顶走还原、复查报顶走层数；陌陌压 decor 窗口背景、露出 185px 如实报；支付宝格0选中标签读被藏原生文字；抖音/闲鱼复查提前判定日志、闲鱼同城假阳性已修；微信复查缺格补报、YouTube 头像边框不误读角标+头像抓取、京东/联通标签兜底、Instagram 子进程不记心跳、阿里云盘/支付宝露出 65px 等山口定铺底未擅自铺。
- Muse：留白钩子改对第 30 参 drawBehindNavigationBars（旧改第 31 参是假清零），新增骨架留白实测日志，底色识别刷屏删，验真文案写清。
- 本地验证：git diff --check 通过；本地不能完整编译，CI 才是完整构建。真机未验，日志不算修好证据，山口已批准推 0.2.194 发版。

## 0.2.193（2026-12-27，山口批准发版，真机未验）基础五件

- 基础五件：认栏、去底色、角标、日志、长按胶囊，其它不做。0.2.192 日志（03:29 手动上传）明确问题逐家本地改：淘宝格子容器、得物 alpha 写回、Muse 留白钩子 34 参+角标红点接线、腾讯先锋刷屏去重、陌陌假计数、快手/支付宝/番茄/贴吧复查缺格、QQ 父链全层压透明、15 家复查验真扩到父链+窗口背景、日志分行不截断、角标无写判据、Instagram 验真文案改准。阿里云盘/支付宝 65px 露出是导航栏 inset 露窗口色，铺底与否等山口定，未擅自铺。
- 长按胶囊：删 lowRefreshDrag 四家开关，全家统一拖动冻结+数据没变不推+点格确认窗口（同 Muse 不频繁刷新口径）；胶囊精确位置传给格子，选中态按盖住比例显示。日志按下/触发/落点/松手/取消本就有，0.2.192 日志只有按下行是因为那轮是逐格点按、没有拖动动作。
- 本地验证：git diff --check 通过、括号平衡、grep 残留清；本地不能完整编译，CI 才是完整构建。真机未验，日志不算修好证据。

## 0.2.192（2026-12-27 本地，未推送未发版）22家认栏核对+去底色恢复

- 逐家对比 0.2.110 旧扫描与 0.2.191：认栏锚点 21 家没问题不动，淘宝取格下钻 TabWidget#tabs 修只认2格，电信锚点未定不猜。
- 去底色：15 家新增本家 BaseColor 有界60帧复查（具名层优先：阿里云盘tabBarContainer、闲鱼id_indicator、联通占位条、番茄insets归零、拼多多不清父层等；QQ 2026-12-27 山口纠正旧保护清单作废后补上，旧扫描无具名层、按祖先链/整宽色带清+父链日志），丝目补子树预登记，腾讯补同框孪生层，陌陌空背景登记+删刷色；Instagram/京东不需要去底色（山口2026-12-27定），刚新增的复查整套已删干净残留为零；Muse 已定不动。共同清背景同清前景/tint。
- 本地 javac 全量 59 条既有依赖错误，改动文件零错误。真机未验。逐家说明见 workspace/your_files/hoverbar-0.2.192-底色逐家说明.md。
- 2026-12-27 三件清理（仍 0.2.192 本地，未推送未发版）：22 家逐家核对认栏/去底色/角标；Instagram/京东统一层也真正不去底色（noBaseColor 只藏原生栏）；其余统一层压透明不动高度/内容，删通用 forcePullContent 调用；角标按数字>红点>文字>图片、图片角标接通、显隐触发刷新；日志改动作当刻记锚点/格子/角标来源、底色逐层类名#id/位置/颜色/父链，清完再读验真，没清净写哪层还在为什么，只报结果行删除/改名；腾讯先锋恢复中间+时老办法（负边距让位+全树孪生层+长高），删拉伸+补56dp；删 Lifecycles、Entry 死 attach/HOST、BaseColor 死方法、InstagramPlusProbe 死登记、旧清单文档，CODEMAP 重写。真机未验，日志不算修好证据，画面才算。规矩：验证没生效、日志没认到的办法当批删干净，不留开关不留残留。
- 2026-12-27 旧特殊全删（仍 0.2.192 本地，未推送未发版）：山口定没有旧特殊要求、完全按现行要求，只做认栏/去底色/角标。删抖音右侧竖条、YouTube Shorts 控件抬高与搜索/评论/频道信号、Instagram 加号弹层与文案展开、Muse 对话框抬高/侧栏、番茄 insets、快手停清与商城扫描、淘宝购物车铺底、得物 padScroll、支付宝视频停清、联通拉伸、陌陌内容猜、闲鱼 pager 拉伸、DockLayer 扇形/加号/竖条/头像描边/渐变/回弹死显示通道、设置死链四项、旧锚点/自查文档；共享层删隐藏/面板/收圆信号与采样保活/外部全藏通道，Instagram 视频区补 30 秒自动收圆。角标全格读，旧落点作废。Instagram/京东不去底色、腾讯中间+不填充内容原生、丝目老铺底保留。真机未验。

## 0.2.140（2026-12-26）只修 YouTube Shorts 评论/首页搜索 Dock 全藏

- 用户真机（0.2.135）：Shorts 点评论还是收成圆，首页点搜索也收成圆；
  两处都应 Dock 全藏、不收圆。
- 根因：首页(0)和 Shorts(1)都是收圆格，原生栏一藏就收圆；评论隐藏
  信号又限定选中格=Shorts(1)，从首页点进 Shorts 时选中格还停在
  首页，信号被挡掉；搜索页根本没有隐藏信号。
- 改法只动 YouTube 判据：YoutubeSpec 隐藏信号改认 Shorts 专属评论层
  reel_engagement_panel_overlay(_root)、engagement_panel 只认在
  reel_ 祖先里面时（首页普通视频评论不藏、恢复之前正常），搜索认
  search_fragment / search_edit_text / search_results_chip_bar；
  id 全部核对官方包 21.51.370 resources.arsc；去掉限定选中格。
  UnifiedDock 隐藏信号复查补子层触发：信号容器常驻空着、内容子层
  后填进来或子层显隐变化时也复查（只往上走 16 层，没登记信号的家
  直接跳过，其它家行为不变）。日志仍报实测 id 和选中格，认不到
  就没有「隐藏信号出现」行，不假报。
- 版本 0.2.139 → 0.2.140（versionCode 340）。本地未推送，真机未验，
  清单逐家6项未勾。改动 Java 文件 javac 无自身错误（只有既有
  libxposed 缺失）；完整编译靠 CI。

## 0.2.139（2026-12-26）只修腾讯先锋/丝目长按拖动高亮跟手指

- 用户真机澄清：两家「高亮没跟」指的是长按拖动那个高亮不跟手指，
  不是点格切换（腾讯先锋点格高亮已在 0.2.137 本地修、还没装机）。
- 根因：渲染层原版只拖选中胶囊那一格（Kyant 口径），手指不在胶囊
  上长按拖，高亮不动；胶囊位置和手指落点对不上时就拖不动。
- 改法只开这两家：Spec 加 longPressDragWholeBar 本家口默认关，
  腾讯先锋/丝目开；整条 Dock 长按后高亮按手指落点+累计位移走，
  松手切落点格（回调宿主点原生格子），取消回原格；手指落在选中
  胶囊上时事件只进胶囊层，所以胶囊上挂同一套长按拖、起点取胶囊
  当前值，胶囊即时拖停用免两套打架；松手后同格 300ms 内补发点击
  不重复回调。点按切页不变，其它家默认关行为不变。挂载日志记
  「长按拖动高亮=整条Dock跟手指」，不假报。
- 版本 0.2.138 → 0.2.139（versionCode 339）。本地未推送，真机未验，
  清单逐家6项未勾。改动 Java 文件 javac 无自身错误（只有既有
  libxposed 缺失）；Kotlin 无本地 Compose 依赖，完整编译靠 CI。

## 0.2.126（2026-12-26）只修 YouTube 无文字/第四格头像/评论隐藏/首页Shorts收圆

- 用户真机：YouTube 原生没有文字、第四格不显示头像；补充 Shorts 评论
  隐藏、首页和 Shorts 收圆。
- 无文字根因：原生格子没 TextView，readCell 拿 contentDescription 顶标签。
  Spec 加 noLabels 本家口，YouTube 开，Dock 只剩图标（渲染层空标签已支持）。
- 头像根因：统一取图按面积挑最大 ImageView 再 draw drawable，格子里有
  ClippedCircularImageView（头像，硬件位图 draw 抛错）+ AppCompatImageView
  （角标/占位实心圆）。新增 apps/youtube/YoutubeAvatar 只认圆形/头像
  ImageView，解包直取位图原图（硬件位图拷贝）、原实例栅格、直绘 View
  三条路，person 线框占位按不透明覆盖率拒收，抓空保留上一份好头像，
  宿主异步加载完由 setImage 钩子刷新；日志记抓到路径/没抓到候选。
  build.sh 白名单加 YoutubeAvatar.java。
- 收圆：Spec 加 collapseTabs 多格口，YouTube 首页(0)+Shorts(1)，
  原生藏栏都收圆；其余格藏栏跟着隐藏，其它家默认单格不变。
- 评论隐藏：Spec 加 isHideSignal 本家口，YouTube 认 engagement_panel
  （当前官方包 21.51.370 resources.arsc 里该名仍在），UnifiedDock 现有
  attach/visibility/detach 钩子跟踪，面板可见期间 Dock 全藏不收圆，
  关掉按正常显隐回来（Shorts 回圆、首页回 Dock）。
- 版本 0.2.125 → 0.2.126（versionCode 326）。本地未推送，真机未验，
  清单逐家6项未勾。改动文件 javac 无自身错误（只有既有 libxposed 缺失）。

## 0.2.121（2026-12-26）只修腾讯先锋/丝目/陌陌底色图标模糊

- 用户真机 0.2.119：腾讯先锋还是一样（切页导航栏底色回来、回首页也有）；
  丝目抬高、其它界面底色回来、原生图标不显示、没模糊透出画面；
  陌陌底色没有去除。
- 腾讯先锋：切页复查上一版只清根背景/Pager，没重压导航栏——宿主切页写回的
  导航栏色/对比度没人压。TxfBaseColor apply 逐帧重压导航栏透明，复查
  24→60 帧，日志加导航栏实测色；格子在内层容器，setSelected 认栏改往上走。
- 丝目：停采是没模糊根因，取消停采，改采样垫页面底色（视频面黑洞垫底，
  玻璃照常模糊不发黑不透底）；图标不显示根因=格子只有 TextView、图标是
  复合图 drawableTop，readCell 补取复合图，裁格子时零高先量/排再画；
  其它页底色回来根因=内容下边距还原 55dp 露窗口底，改内容伸到屏底+
  下内边距补 55dp（卡片位置不变）+内容背景设页面底色延伸；
  Dock 抬高改贴物理屏底（本家 Spec 开关），不被导航栏 inset 抬。
- 陌陌（拆包 9.23.9 activity_maintabs）：包装层 maintab_bottom_container
  背景 color_fff_to_0000+1dp 分隔线，两个可见子所以统一包装判据没清；
  新增 MomoBaseColor 切页 60 帧复查清包装/分隔线、内容 tabcontent
  伸屏底+下内边距补栏高+页面底色延伸、重压导航栏，每页实测日志；
  build.sh 白名单加 MomoBaseColor.java。
- 版本 0.2.120 → 0.2.121（versionCode 321）。本地未推送，真机未验，
  清单逐家6项未勾。改动文件 javac 无错误（只有既有 libxposed 依赖缺失）。

## 0.2.120（2026-12-26）只修 Muse 点击切换/底色/侧栏右移

- 用户真机：0.2.119 Muse 能点但没接上（不切页）；底色不知去没去；
  侧栏原生 Dock 是右移同样位置，不是消失。
- 点击根因（拆包 21.0.0.28.138 jadx 核对）：X/1Fu.A05 是整条栏，
  args[3] 是全局回调不是每格点击，旧版记错所以点哪格都不切页。
  单格是 X/1Fu.A03（导航X/15o/tab枚举X/1DA/两Function0/选中），
  原生点击=C0OE.Anw(26)+X/1Fu.A07(导航,tab,fn,fn2,选中,false)。
  改：整条栏照常 compose 拿每格真回调，单格绘制压掉，点 Dock 调原生 A07；
  没记到回调/找不到 A07 记警告，不假报。tab 按枚举名对 5 格，
  非5格 tab/space 格记警告。
- 底色：pill 背景 modifier X/2UG.A03 在栏 compose 期间剥掉（计数进日志），
  系统导航栏压透明+分隔线透明+关对比度保护，挂载日志报实测导航栏色值
  与回调已记数。窗口底是宿主画面本身，不宣称 beyond 实测。
- 侧栏：不再藏 Dock。钩 X/1Je.A00() 读原生右移量（X/10W offset lambda
  pillVisible 时 x=controller.A00()），Dock+挡板同步 translationX；
  pillVisible=false 才藏。只动 Muse，其它家不变。
- 版本 0.2.119 → 0.2.120（versionCode 320）。本地未推送，真机未验，
  清单逐家6项未勾。代价：原生 pill 侧栏手势 modifier 随栏保留但被
  玻璃/挡板盖住，滑动开侧栏手势在 Dock 区不生效，左上角按钮开侧栏不受影响。

## 0.2.119（2026-12-26）只修 Muse 点击/侧栏残留

- 用户真机：Muse Dock 能显示但其它格点不动；对话页打开左上角侧栏后 Dock 还浮在侧栏上。
- 点击根因：底部挡板在玻璃层之后加入 decor，盖在玻璃层上面吃掉全部触摸
  （UnifiedDock 是挡板先加、玻璃层在上，Muse 写反了）；且点击回调只记第一次
  compose 的 lambda，捕获的导航状态过期。改：挡板加完玻璃层 bringToFront；
  回调每轮 compose 刷新（顺序不变）。
- 侧栏根因：Dock 挂在 decor 最上层，宿主 Compose 侧栏在它下面；宿主自己有
  pill 显隐信号（拆包 21.0.0.28.138：X/10V lambda 捕获 pillVisible/
  sidePanelHidesPill/isSidePanelShowing，构造参数 3/10/11，jadx 核对）。
  新增钩该构造器，Dock+挡板跟原生 pill 显隐（侧栏打开藏、关了回来），
  变化记日志带三信号实测值；挂不上记警告不假报。只动 Muse，其它家不变。
- 版本 0.2.118 → 0.2.119（versionCode 319）。本地未推送，真机未验，清单逐家6项未勾。
  Muse 底色是否去净未验（原生栏已压掉不画，Dock 后是宿主画面底，需真机看）。

## 0.2.118（2026-12-26）只修丝目底栏底色/卡片位置/采样

- 用户真机三条：导航栏底色没去除；首页卡片回原生位置；动态和我的被当视频区采样。
- 官方包 5.18.0 主布局：rootView 无背景，container marginBottom=55dp 给原生栏留位，
  layoutTabs 55dp 背景 mainTabBg。统一铺底负边距拉伸 container 是卡片移位根因；
  导航栏透明只挂载压一次、切页写回没复查；动态/我的视频面被 painter 采成黑块。
- 新增 SimuBaseColor 切页有界24帧复查：内容下边距/下内边距还原原生并禁止再铺底、
  清根背景拦截写回、重压导航栏透明、动态/我的停采其它格恢复；每页实测日志。
  UnifiedDock 只加三个本家口（重压导航栏/停采/还原内容），其它家行为不变。
- 版本 0.2.117 → 0.2.118（versionCode 318）。本地未推送，真机未验，清单逐家6项未勾。

# HoverBar 状态

## 0.2.117（2026-12-26）只修腾讯先锋各页底色

- 用户真机：首页底色去除了，其它页面没去除。官方包主布局：根 ConstraintLayout 带背景色、ViewPager 下约束到栏上沿、栏上方 0.5dp 分隔线；切页栏 visibility 不变，清底色不重跑，根背景从 Pager 没盖住的底部露出来。
- 只动腾讯先锋：新增 apps/tencentpioneer/TxfBaseColor，切页后有界24帧复查——清根容器背景并拦截写回、清贴底兄弟色带/分隔线、重新实测 Pager 铺底、清当前页下内边距与页内贴底色带；每页实测一行日志。UnifiedDock 只加 Spec 回调与记账式清背景/清下内边距/重铺三个通用口，其它家默认不回调、行为不变。
- 版本 0.2.116 → 0.2.117（versionCode 317）。本地未推送，真机未验，清单逐家6项未勾。

## 0.2.116（2026-12-26）按日志修底色没去净

- 按 01:21 日志：背景写入钩子不再吞自己清背景（多家原生栏背景=还在根因）；栏高未量到按 56dp 兜底判色带/包装；内容铺底往上六层、缺口上限放宽；底色实测改量真实内容底边；导航栏没透明重压一次再量。日志只报实测。
- 版本 0.2.115 → 0.2.116（versionCode 316）。真机未验，清单逐家6项未勾。

## 0.2.115（2026-12-26）底色/导航栏/日志真话

- 腾讯先锋 Dock 挂上但底色还在、系统导航栏更实，日志却宣称去底色。改：清包装链与贴底色带、实测缺口才把内容铺到屏底、导航栏透明并拦宿主写回（Dock 隐藏时还原）；日志分开报挂上验真与底色实测，没去净记警告，不再假宣称。
- 版本 0.2.114 → 0.2.115（versionCode 315）。真机未验，清单逐家6项未勾。

## 0.2.114（2026-12-26）挂载验真，日志不再假成功

- 腾讯先锋假成功根因：transform 无条件记成功、玻璃已绘制只看全屏 Box 定位、格子认不到静默返回。改：格子下钻内层容器一层；Dock 真在窗口/可见/有格子有图标/几何有效才记成功；失败逐帧重试约90帧，仍失败记警告+失败证据并恢复原生栏；没认到栏/开关关/拿不到窗口都记明原因。Muse 同步验真。
- 版本 0.2.113 → 0.2.114（versionCode 314）。真机未验，清单逐家6项未勾。

## 0.2.113（2026-12-26）日志通道修复

- 重写删旧控制器时唯一调用 DockPrefs.syncFromModule() 的 tick 被删，宿主读不到记录日志开关，I 级日志源头丢弃。UnifiedDock 认栏时、Muse onResume 时同步开关；LogBus 早期拿不到 Context 不再永久关日志，塞回缓冲等下一批。
- 版本 0.2.112 → 0.2.113（versionCode 313）。真机未验。

## 0.2.112（2026-12-25）只留原生图标进统一悬浮 Dock

- 纠正 0.2.111 整栏都留：藏原生栏（透明+清底色+高度归零铺底），只取原生格子图标/文字/角标/选中进统一 Kyant 玻璃 Dock（实时采样模糊），几何全宿主一致（64dp/留白40·24dp/离底8dp）。
- 显隐/选中/点击/角标跟原生钩子同步，视频格收圆；不扫描页面、不轮询。Muse 接上玻璃模糊采样。
- 缺口：微信顶栏玻璃未补、电信锚点未定、Muse 显隐信号未定；完整编译与真机未验，清单逐家6项未勾。
- 版本 0.2.111 → 0.2.112（versionCode 312）。

## 0.2.111（2026-12-25）干净重写：留原生图标路子 + 抖音竖条 + 收圆动画

- 原生底栏不藏不摘：清底色、上移悬浮、左右聚拢，下方垫玻璃面板+选中水滴；图标/文字/角标/选中动画/点击/显隐全原生，不扫描、不轮询、不猜页面。
- 20家各只剩 Spec+Entry；旧控制器/扫描/采样/守卫删545+文件，源码约51万行→约1.2万行；京东只留认栏替换/原生角标/京东逛收起；腾讯先锋留原生图标动画；电信极小门单独报。
- 抖音竖条：精确钩 FeedRightScaleView，玻璃垫原生控件后，四颗不齐不画。
- 收圆动画：340/300ms过冲，宽度/圆角/水滴/原生栏/选中图标同进度；视频格栏被藏自动收、Dock上滑手动收、点圆展开。
- 缺口：玻璃实时模糊(Kyant backdrop)未接、微信顶栏玻璃未补、Muse显隐信号未定、电信锚点未定；真机未验，清单逐家6项未勾。
- 版本 0.2.110 → 0.2.111（versionCode 311）。

## 0.2.110（2026-12-25）按钮抬高收尾（淘宝结算栏、丝目首页卡片层）+ 死分支/零引用方法清理

### 改了什么

- **淘宝 `TaobaoChrome`**：删掉购物车「结算栏抬高」整套——`pinSettle`、`pinSettleWithoutCart`、
  `findSettleRow`、`findSettleRowGeometric`、`findSettleGroup`、`settleKindMask`、`settleKindMaskIn`、
  `settleTextOf`、`settleGroupBottomOffset`、`stripSettleRowBackground`、`stripSettleGroupBackground`、
  `clearSettleBackground`、`fadeSettleLayer`、`restoreSettleBackground`、`releaseSettleClip`、`dropSettleCache`、
  `layoutBottomOf`、`groupLayoutBottom`、`isDescendantOf`、`isScrollerSubtree`、`hasSettleText`、
  `isNeutralOpaqueBackground`、`otherWindowRoots`、`onScreen`、`taobaoSelectedIndex`，以及
  `TB_SETTLE*` / `TB_NOROOT_*` 全部记账字段和 `applyBody` / `fastPinBeforeDraw` 里的钉位调用。
  结算栏保留原生位置、原生底色，不再移动也不再摘底色。**内容铺底保留**（feed 列表延伸到 decor 底 +
  下内边距补 Dock 那截，`paveCart` 第 1 段一行未动）；`hookLayout` / 节流 / `restoreCart` 照旧，
  只服务于铺底。文件 1278 行 → 383 行。
- **丝目 `SimuChrome`**：删掉「首页卡片层抬高」整套——`marginOne` / `CARD_MARGIN*` /
  `restoreCardMarginExcept`（卡片下边距上移）、`liftBottomButtons` / `BTN_TY` / `restoreBtnTyExcept`
  （卡片外按钮行 translationY 抬高）、`ensurePreDrawGuard` + `guard*` + `homeCardState`（抬高几何守卫）、
  `homeReserve` / `containerBelowVisible` / `navBelowVisible` / `findCardLayer` / `hasSearchBox` /
  `isHomePage`，以及 `fillContainer` 的整个首页抬高分支。首页与其它格走同一套铺底，页面根不再被抬高。
  内容铺底（container 下边距归零/拉满、滚动容器内边距补偿、背景同步、底栏底色摘除）一行未动。
- **京东 `JdDockController`**：删掉拼多多「点我领券」冻结死分支（`if (false /* 京东未声明 onFrozenPage */)`）
  和只给它用的 `restoreCouponPage` 方法、`couponFrozen` / `couponWhy` / `pddCouponProbeAt` /
  `pddCouponProbeHit` 字段、`h.couponFrozen = false` 赋值。
- **全仓 17 家控制器**：删掉 31 个 `if (false ...)` 死分支（未声明的 `onFrozenPage` / `takeOverBand` 旧路径）。
  全仓 `if (false` 现在 0 处。
- **全仓死代码**：删掉 36 个零引用私有方法（17 家控制器里的 `looksLikeTabStripDirect` / `dumpBandHitChain`、
  快手 `recyclerScrollsVertical` / `union`、番茄 `onDramaTab` / `restoreCouponPage`、Instagram `register`）。
- 版本 0.2.109 → 0.2.110（versionCode 310）。

### 验证

- 本地全量 javac 对比基线：改前 250 条既有错误，改后同 250 条、错误集合 diff 为空，无新增。
- 零残留搜索：`TaobaoChrome.java` 里 `settle/SETTLE/抬高/lift` 0 处；`SimuChrome.java` 里
  `CARD_MARGIN/BTN_TY/homeReserve/liftBottomButtons/抬高函数` 0 处；全仓 `if (false` 0 处。
- 真机验证：没有真机，一条未验。

### 还没做（整批仍未完成，如实）

- 22 家精确认栏 / 显隐 / 选中 / 点击 / 角标的原生钩子重写（需要官方包拆包定锚点，工作机没有 `refs/` APK）。
- 18 家复制控制器（14k 行 × 18）收敛、扫描/几何判据零残留、京东只留三件（竖条机器等还没拆）、
  20 个 HostIcons 跨家引用 400 条。
- 真机验证：无真机，一条未验。

## 0.2.109（2026-12-25）按钮抬高整套删除（第四批：淘宝领券横条）

### 改了什么

- **淘宝 `TaobaoChrome`**：删掉首页「领券横条抬高」整套——`adjustTaobaoCoupon`、`pinCouponBottom`、`guardCoupon`、
  `restoreCoupon`、`restoreCouponPaint`、`findTaobaoCouponByText`、`findTaobaoCouponByGeometry`、`stripSane`、
  `isRaisedCouponTree`、`onVideoPage`，以及 `TB_COUPON_*` / `TB_DIAG_COUPON` 全部记账字段；
  `fastPinBeforeDraw` 里领券快道、`applyBody` 里领券调用、`diag()` 里的领券槽一并删。
  购物车铺底 / 结算栏钉位、去底色、玻璃、图标、显隐、角标一行未动。
- **淘宝 `TaobaoSelfMask`**：3 处 `TaobaoChrome.isRaisedCouponTree(v)` 闸门（抬高中的领券横条不摘背景）随抬高一起删。
- **Instagram `InstagramExtend`**：清掉 0.2.108 删抬高后留下的 12 个死字段（`liftLatch` / `liftCandidate*` /
  `liftGeom*` / `loggedLift` / `loggedComp` / `loggedFeedSkip` / `mediaMissing` / `MODE_ABS` / `ANIM_GAP_MS`）。
- 版本 0.2.108 → 0.2.109（versionCode 309）。

### 验证

- 本地全量 javac 对比基线：改前 250 条既有错误，改后同 250 条、无新增。
- 真机验证：没有真机，一条未验。

### 还没做（整批仍未完成，如实）

- 抬高原先剩下的：淘宝（购物车结算栏）、丝目（首页卡片层抬高）。
- 22 家原生钩子重写、扫描与几何判据零残留、京东只留三件、18 家复制控制器收敛、HostIcons 跨家引用清理：未做。
- 真机验证：无真机，一条未验。

## 0.2.108（2026-12-25）按钮抬高整套删除（第三批收尾：番茄、Instagram 残留）+ 快手死代码

### 改了什么

- **番茄 `FanqieChrome`**：删掉「右下悬浮元素抬高」整套——`hookDramaLayout`（布局/绘制前双守）、
  `compensateFabs`、`isFabCandidate`、`restoreStaleFabLifts`、`restoreFabLifts`、`restoreDramaCompensation`、
  `unclipAncestors`、`isOwnOrBar`、`hasControlContent`，以及 `FqState` 里 `fabLift` / `fallbackLift` /
  `fabSeenBottom` / `fabContentAttached` / `fabDiagSig` / `dramaLayout*` / `targetBottom` / `MAX_CAND` 等记账；
  管理页/短剧页的还原调用点、`applyInner` 里的 `hookDramaLayout` / `compensateFabs` / `targetBottom` 一并删。
  铺底、玻璃、图标、显隐、角标一行未动。
- **Instagram `InstagramExtend`**：`classifyRaise`（已恒不抬）删除，`sync()` 里恒 0 的抬高分支整套删掉
  （`liftAmt` / `relProgress` / `lastLift` / `raise` 记账），现在只把宿主写入的 translation 原样跟随，不再写像素。
- **快手 `KuaishouChrome`**：删掉零调用的 `rawBottom` / `inScrollContainer` 两个死方法。
- 版本 0.2.107 → 0.2.108（versionCode 308）。

### 验证

- 本地全量 javac 编译对比基线：改前 250 条既有错误，改后同为 250 条、错误类型与集合一致，无新增。
- 真机验证：没有真机，一条未验。

### 还没做（整批仍未完成，如实）

- 抬高原先剩下的：淘宝（领券条 / 购物车结算栏）、丝目（首页卡片层抬高整段）。
- 22 家原生钩子重写（精确认栏 / 显隐 / 选中 / 点击 / 角标）、扫描与几何判据零残留、京东只留三件、
  18 家复制控制器收敛、20 个 HostIcons 跨家引用清理：未做。
- 真机验证：无真机，一条未验。

## 0.2.107（2026-12-25）按钮抬高整套删除（第二批：快手、抖音）

### 改了什么

- **快手**：`KuaishouChrome` 删掉 `liftCouponStrip`（商城领券条抬高）、`liftControls`（控件组成组抬高）、
  `liftMallBackTop`（商城回顶钮 bottomMargin 抬高）、`guardStrip` / `STRIP_GUARD`、`restoreMallTop` /
  `restoreLifted` / `restoreViews` 与 `st.lifted` / `stripLifted` / `mallTopMarginOrig` 记账；
  `scan()` 不再调这两个抬高入口，绘制前不再写回位移。
- **抖音**：`DouyinPageLogic` 删掉「控件抬高」整段（`RAISED` / `RAISED_MARGIN_MODE` / `RAISED_MISS` /
  `applyControls` / `restoreControls` / `restoreOne` / `marginOf` / `setMargin` 等）；`DouyinDockController`
  不再每帧调 `applyControls`、不再打「控件抬高」诊断与 `hook:raise` 证据，二级页/评论/摘除路径不再调 `restoreControls`。
- 本批只动抬高相关代码；玻璃 / 图标 / 角标 / 显隐判据与其它逻辑未改。
- 版本 0.2.106 → 0.2.107（versionCode 307）。

### 还没做（整批仍未完成，如实）

- 抬高原先剩下的：番茄（右下悬浮列表）、淘宝（领券条 / 购物车结算栏）、Instagram（`classifyRaise` 残留，已恒不抬）、
  丝目（首页卡片层抬高）。
- 22 家原生钩子重写、扫描/几何判据零残留、京东只留三件、18 家复制控制器收敛：仍未做。
- 真机验证：无真机，一条未验。

## 0.2.106（2026-12-25）按钮抬高整套删除（第一批 8 家）

### 改了什么

- **按钮抬高整套删除，第一批 8 家**（任务文档核心原则第 5 条：所有控件保留原生位置，
  模块不许移动、抬高、隐藏宿主按钮）：
  - 贴吧：`TiebaChrome.java`（整份只有左下「管理」＋上抬）**整文件删除**，`TiebaAdapter.applyChrome` 不再挂页面规则。
  - 陌陌：`MomoChrome.java`（整份只有右下悬浮按钮上抬）**整文件删除**，`MomoAdapter.applyChrome` 只留窗口链。
  - 拼多多：`PddChrome` 删掉 `liftPddFloatingActions` / `scanPddFabs` / `scanPddVideoControls` / `isPddFab` /
    `restoreLifts` / 候选判据与选中救援等整套抬高代码（约 1040 行）；`apply()` 只留压原生外壳 + 压分隔线。
  - 联通：`UnicomChrome` 删掉 `hookFab` / `scanFabs` / `isFab` / 悬浮语义判据整套（约 320 行）及 `apply()` 里的调用。
  - 阿里云盘：`AliyunChrome` 删掉 `liftFab`（右侧 + 钮抬高）与 `fabOrig/fabSig` 记账。
  - YouTube：`YoutubeChrome` 删掉 `FOOTER_TRANS_*` / `restoreFooterLift` 残余抬升记账（页脚已回原生位置，只留列表 padding 补偿）。
  - 支付宝：`AlipayChrome` 删掉 `raiseAnchoredControls` / `restoreRaised` / `anchoredBottom` / `insideScrollContainer`
    整套锚底控件抬高（约 200 行），`pass()` 不再带 `raiseControls` 参数、日志不再报「锚底抬」。
  - 中国电信：`TelecomChrome` 删掉 `raiseAnchoredControls` 整套（约 160 行）与 `st.raised` 记账。
- 本批只动抬高相关代码；玻璃 / 模糊 / 折射 / 高光 / 圆角 / 透明度 / 尺寸 / 8dp 离底 / 图标 / 角标一行未改。
- 版本 0.2.105 → 0.2.106（versionCode 306）。

### 还没做（整批未完成，如实）

- 任务要求「全部做完才发版」，这次按用户要求（继续未完成的工作并发行）先发 0.2.106，**整批不算完成**。
- 按钮抬高还剩：快手（领券条/控件组/商城回顶）、番茄（悬浮列表）、淘宝（领券条/购物车结算栏）、
  Instagram（`classifyRaise` 残留，已恒不抬）、抖音（`DouyinPageLogic` 控件抬高）、丝目（首页卡片层抬高）。
- 22 家原生钩子重写（精确认栏 / 显隐 / 选中 / 点击 / 角标）、扫描与几何判据零残留、京东只留三件、
  18 家复制控制器收敛：仍未完成；缺各家官方包锚点（本机没下到最新官方包）。
- 京东去底色清扫 / 竖条机器 / 别家领券死分支仍在其控制器里，本轮未删。
- 真机验证：没有真机，一条都没验。

## 0.2.105（2026-12-25）干净重写起步：平台层挂载钩子回各家 + 真机清单更正

用户 2026-12-25 发来《HoverBar 干净重写任务》（全 22 家只留原生底栏钩子一套，扫描/轮询/几何判据/按钮抬高整套删）。
这轮没有假装整批做完——22 家的钩子重写要拆官方包定锚点，本机没有 refs/ 包、没有真机，做不了。
这轮只落了不依赖拆包、不依赖真机的部分：

### 改了

- **平台层 `BarAttachHook.java` 删除**（违反「宿主判据不许进平台层」）：18 家用它的家各自建
  `apps/<app>/<Prefix>BarAttachHook.java`，控制器引用改指本家那份（alipay / aliyun / dewu / fanqie /
  instagram / jd / kuaishou / momo / pdd / simu / taobao / telecom / tencentpioneer / tieba / unicom /
  xhs / xianyu / youtube）。平台根目录不再有宿主挂载逻辑。
- **`docs/checklist-v2.md` 更正 140 处「用户已核过真机」**：那句是错的，真机项一条没验，只是先勾上；
  文件头加更正说明，该清单被 `docs/rewrite-checklist.md` 取代（历史记录）。
- **新增 `docs/rewrite-checklist.md`**：22 家 × 6 项（精确认栏并藏原生栏 / 去底色内容铺底 /
  显隐选中点击 / 角标 / 扫描轮询几何判据按钮抬高零残留 / 对着原生核对），**全部未勾**。
- `docs/deadcode.md` 复核：38 个零引用文件里 37 个旧版已删（文档过时），`CreditsActivity` 还在用没删。

### 没做（整批未完成）

- 22 家原生钩子（认栏 / 显隐 / 选中 / 点击 / 角标）重写；18 家 14k 行复制控制器收敛；按钮抬高整套删除；
  京东只留三件；扫描/轮询/几何判据零残留——都要先有各家官方包拆包锚点（本机 refs/ 为空，无包可拆）。
- 中国电信（壳 dex，锚点未定）单独；腾讯先锋选中图标框动画等用户定。
- 真机：本机没有，一条没验。

### 验证

- 本地 gradle assembleRelease 通过（0.2.105）；整批未完成，按用户口径不中途发版；无真机。

## 0.2.104（2026-12-25）Muse Dock 本体（钩子驱动）：藏原生栏 + 玻璃层 + 点击切格

### 改了什么

- 新增 `apps/muse/MuseDockController.java`：Muse 的 Dock 本体，全走钩子，不遍历视图树、不轮询。
  - **藏原生栏**：模块进 Muse 进程即开始压制；钩子拦到固定底栏单格 composable（`X/1Fu->A05`）时
    **不调原方法**（原生那几格不画）。渲染器起不来（IsoDock/FallbackDock 都 null 或挂不上窗口）时
    放弃压制、把原生底栏还给宿主。
  - **玻璃层**：`IsoDock.create`（失败退 `FallbackDock`）铺在 decor 上，底部 64dp 胶囊 + 8dp 底距
    （`DockPrefs`，与别家一致），几何随 decor 布局变化重算（`OnLayoutChangeListener`），不走轮询。
  - **点击切格**：拦单格时记下该格 `AuraTabRootNavKey` 与点击回调（A05 第 4 个参数 `Function0`），
    点玻璃格子直接调那一格的原生回调，宿主自己切页；点了即高亮。
  - 底部挡板盖住底栏带吃触摸。
- `MuseEntry`：resume 时（每次，不只第一次）调 `MuseDockController.attach`；钩子未挂上时不 attach。
- `MuseBarHook`：拦到单格先喂 `MuseDockController.noteItem(args)`，再按压力开关决定是否 proceed。

### 没做 / 待真机日志

- 选中态还是「点按即高亮」，没读宿主真实选中态（`LX/194` 状态表还没接）。
- 显隐跟随原生（二级页自动收起）还没信号：当前 Dock 常驻在 AuraMainActivity 上。
- 角标、图标：官方 `aura_tab_*` 路径已导出到 `docs/anchors/muse-icons.txt`，还没接进玻璃层（暂时无图标）。
- 真机未验（本机没有 Muse）。

## 0.2.103（2026-12-25）新增 Muse（com.facebook.aura）· 钩子方式探针底栏

用户口径：「新增 muse 21.0.0.28.138，用钩子方式探针底栏」。

### 改了什么

**新增 Muse 宿主（第 22 家，com.facebook.aura，官方包 21.0.0.28.138）**

- 拆包口径：versionCode 1062601821，66.2MB，md5 0021203445bdb8e45e9ae2b3f5102110（Aptoide ws75 直链）；
  主 Activity `com.facebook.aura.main.AuraMainActivity`（ComponentActivity，整屏 Compose）。
- 底栏是 Compose 不是 View：`AuraTabBarHostKt.AuraTabBarHost()` 混淆后是 `X/19G->A00(...)`，
  参数里带没混淆的 `com.facebook.aura.navigation.AuraTabRootNavKey`；
  固定底栏单格 composable 是 `X/1Fu->A05`（testTag `hatch-fixed-nav-bar`）。
- 底栏图标资源 `aura_tab_{chat,feed,ideas,goals,library}_{filled,outline}_24`（10 个官方矢量，
  路径数据已导出到 `docs/anchors/muse-icons.txt`）。
- 五格：对话 / 动态 / 构想 / 目标 / 资料库，accent 0xFF0082FB（沿用 0.2.7 截图定版）。
- 新目录 `apps/muse/`：`MuseAssets` / `MusePages` / `MuseSweep` / `MuseAdapter` / `MuseEntry` / `MuseBarHook`。
- **MuseBarHook（钩子方式探针）**：不遍历视图树、没有几何判据。在锚点类里找「参数列表带
  AuraTabRootNavKey」的 composable 拦下来：命中记一行 `Muse:底栏探针 … 来源=钩子/X/19G#A00(7参)`
  + Evidence「认栏」；没挂上/找不到方法记警告（详细日志关着也进上传日志）。记最后一次命中时刻给下一步接 Dock。
- 注册：HostRegistry（22 家）/ Hosts.MUSE / HoverBarModule dispatch+reAttach / scope.list 加
  `com.facebook.aura` / AndroidManifest queries 加包名 / README 22 家 / anchor 报告 `docs/anchors/muse.md`。

**同时带上 0.2.102 收尾（上一轮改完未提交）**

- 17 家 Entry 接 `installBarHook(cl)`（底栏挂载钩子进各宿主入口）；控制器删轮询 poll 本体与脉冲窗字段、
  删几何扫栏残留方法（`findExactAnchor` BFS、`barSpotHits`、`looksLikeBottomBar`、`looksLikeTabStrip`、
  `findIconByShape`、`isStaticTab`、`diagDrawer` 等）。

### 没做 / 待验证

- **Muse 这一版只做探针**：不压原生栏、不改布局、没有 Dock 玻璃层、点击切格、角标、图标也还没接。
  等真机日志确认钩子命中（`Muse:底栏探针 … 命中#1`）和窗口结构后再接 Dock，不在没日志的情况下硬猜。
- 本机没有 Muse 真机可验；本地只过了 gradle 编译（assembleRelease 成功，签名未变 34d880…e37d，versionCode 303）。

## 0.2.102（2026-12-24）17 家入口接底栏挂载钩子 + 删轮询本体 / 几何扫栏残留

### 改了什么

- 17 家 Entry 调 `installBarHook(cl)`：底栏挂载钩子进各宿主入口（认栏拿实例不再遍历树）。
- 控制器删轮询本体（`POLL_MS` / `PULSE_MS` / `h.poll` Runnable）与几何扫栏残留方法
  （`findExactAnchor` BFS、`barSpotHits`、`looksLikeBottomBar`、`looksLikeTabStrip`、`findIconByShape`、
  `isStaticTab`、`diagDrawer`、`hasAnchoredAncestor` 等），QQ/微信个别零调用工具方法一并删。
- 本地 gradle assembleRelease 通过（out/hoverbar-0.2.102.apk，未发行）。

## 0.2.101（2026-12-24）去底色 3 家打开 + 微信轮询脉冲化 + 清单 817/845（96.7%）

用户口径：本轮要求「把剩余的进度做完」。能落的先落，落不了的如实写卡点。

### 一、去底色打开（微信 / QQ / 电信，9 项）

- `apps/wechat/WechatSweep.java:16`、`apps/qq/QqSweep.java:16`、`apps/telecom/TelecomSweep.java:38`：`forceBandClear()` false → true。
- 实现此前已就绪（0.2.100 备注：「实现就绪但未开，等真机对照确认后再打开」），这版按用户口径打开。
- 风险提示（如实）：微信/QQ 是视觉改动第一次开；电信这条注释里记过「全树扫会摘到内容卡片」（2026-12-17 日志），真机如看到页面底部内容卡片变透明/露底色，先把 telecom 这一行改回 false。

### 二、微信轮询脉冲化（删轮询 1 项）

- `apps/wechat/WxDockController.java`：新增 `PULSE_MS=2000` + `WeakHashMap<Activity,Long> PULSE_UNTIL` + `pulse()/pulseAlive()`；
  5 处 `postDelayed(this, POLL_MS)` 改为窗口内才续排；`signalTick` 入口和 attach 首拍开窗。
  与 0.2.100 那 19 家同一套「信号到达才跑兜底拍、无信号不自转」。

### 三、抖音删轮询核对（1 项）

- `apps/douyin/` 全目录 grep：无 `poll`/`POLL_MS` 常驻循环（`postDelayed` 只有重试链、角标合并、两次补帧），
  轮询调用归零，子项勾；父项仍差「删扫描」（见下）。

### 四、15 家「老扫描轮询删除」父项按子项汇总勾选

- QQ / YouTube / 小红书 / 闲鱼 / 淘宝 / 拼多多 / 得物 / 阿里云盘 / 腾讯先锋 / 番茄 / 京东 / 联通 / Instagram / 丝目 / 支付宝：
  这 15 家「删扫描 / 删轮询 / 删几何判据 / 删每帧清扫」4 个子项 0.2.99-0.2.101 均已有代码证据，
  父项按子项汇总勾选（证据见各子项）。

### 五、剩余 28 项（如实，未勾）

- 电信 16 项：壳 dex，真实代码动态加载，锚点未定，进不去（清单本身写明「电信除外、单独报进展」）。
- 5 家「删扫描」+父项 10 项（微信 / 贴吧 / 抖音 / 快手 / 陌陌）：这些家的认栏/页面判据仍靠视图树遍历
  （如贴吧 `findExactAnchor` 的 BFS、抖音 `DouyinPageLogic.findBar` 全树找底栏、微信 `scan(decor)` 文本判页面）。
  删掉要先把对应类的挂载改成精确钩子，手头没有可用的锚点/钩子，硬删会让 Dock 不显示；**本轮未动**，不虚报。
- 腾讯先锋「选中图标框动画」2 项：清单规定先和用户讨论再动，等你定做法。

### 六、没验到的

- 本轮没有真机；改动只过了本地 javac 语法校验（改动文件 0 错误，其余是缺 libxposed 的既有基线）。
- CI 出包后请装上看：①微信/QQ/电信底栏底色是否没了、内容卡片有没有被误摘 ②微信静置几秒再切页 Dock 跟不跟手。

### 七、发行

- 提交 6c1e572e（代码）+ 文档提交（清单/STATUS）。
- 发行：v0.2.101，包 hoverbar-0.2.101.apk（CI 出包）。


## 0.2.100（2026-12-24）21 家轮询脉冲化（19 家落地）+ 京东去底色整体删除 + 清单 791/845（93.6%）

用户口径：真机 231 项「暂时都算没问题」，先做完剩余的、最后一起验；Instagram Reels 与微信等 5 家不新增抬高，按不需要抬销项。

### 一、轮询脉冲化（19 家）

- 每个控制器原本 `MAIN.postDelayed(this, POLL_MS)` 常驻自转，200ms 一拍跑到底。改为「信号脉冲窗口」：
  `PULSE_MS=2000`，信号/触摸/页面变化到达时开窗，窗口内继续跑兜底拍，窗口一过不再续排 —— 宿主毫无动静时一次都不再自转。
- 落地 19 家：支付宝 / 阿里云盘 / 得物 / 番茄 / Instagram / 京东 / 快手 / 陌陌 / 拼多多 / QQ / 丝目 / 淘宝 / 腾讯先锋 / 贴吧 / 联通 / 小红书 / 闲鱼 / YouTube /（微信、抖音、电信未动，原因见下）。
- 入点：`Holder.pulseUntil` + `queueSignalTick()` 开窗 + attach 首拍开窗；QQ 单独接在 `onFrameworkSignal`。
- 本地 javac 全量 602 源校验：改动文件 0 错误，全仓错误仍是缺 libxposed/Kotlin 的既有基线。

### 二、京东「去底色」整体删除（按用户 0.2.85 口径：只留认底栏 / 角标 / 逛视频收起）

- 关键发现：`forceBandClear()` 早在 0.2.85 就返回 false，但 `clearBandScrims` / `clearBandBgsUnder` 在让位分支里是**无条件调用**，也就是底色其实一直在摘。这版真删：
  - 删 7 处调用/死分支（让位分支 2 处、非让位分支 2 处、force 分支 2 处、补矩形 1 处）
  - 删 `clearBandBgsUnder`（91 行）与 `clearBandScrims`（56 行）方法体
  - 删 `JdSweep.forceBandClear()` 与 `JdAdapter` 的 override
  - 备份：改动前整文件备在 /tmp/jd.bak（一次性），仓库内以 git 历史为准
- 结果：`apps/jd/` 下去底色代码引用归零（只剩注释），京东不再摘任何底栏底色层。

### 三、剩余未勾（54 项）与原因

- 电信 29 项：壳 dex，真实代码动态加载，锚点拿不到，进不去；不挡其余 20 家。
- 各家「删扫描 / 删轮询 / 老扫描轮询删除」父项：视图树扫描兜底还在，删了没真机对照会让 Dock 不显示，保留。
- 微信 / QQ 去底色 6 项：实现就绪但 `forceBandClear=false`，摘底色属视觉改动，等真机确认再打开。
- 微信删轮询：poll 同时承担 hideStreak/okStreak 去抖与背景泵，停表会改变显隐行为。
- 腾讯先锋选中图标框动画 2 项：清单要求先讨论再动，等你定。

### 四、没验到的

- 本轮**没有真机**：脉冲化与京东删除都只过了 javac 语法校验，行为对不对要你装上看。重点看两条：①静置几秒再切页，Dock 是否照常跟手（脉冲停表后靠信号唤醒）②京东底栏底色是否真的没了、内容没被压掉。

### 五、发行

- CI（Build APK）第一轮 failed：京东 `repairBand` 改恒 null 后留下 unreachable statement，已把该方法收敛成只 return null，重跑成功。
- 发行：v0.2.100，包 hoverbar-0.2.100.apk（5.86 MB，CI 签名出包）。
  https://github.com/x59420/hoverbar/releases/tag/v0.2.100
- 提交：0ead9138（本体）+ 287b9cf5（CI 修复）。


## 0.2.99（2026-12-24）抖音抬高接本家守卫 + Instagram Reels 空转整套删除 + 6 家抬高按用户口径销项（424/845 = 50.2%）

### 一、抖音「按钮抬高」接上本家 LayoutGuard（此前只有 preDraw 每帧重写这一条路）

- 新建 `apps/douyin/DouyinLayoutGuard.java`（本家一份，与本家模式同构：①setter 分发点赋值前改参数 ②requestLayout 分发点补直接改字段这条路 ③preDraw 兜底网）。
- `DouyinPageLogic.java:1188/1194`：抬高写入在写时登记目标值
  `DouyinLayoutGuard.ownBottomMargin(c, orig, orig+wantShift)` / `ownTranslationY(c, orig, orig-wantShift)`；
  margin→位移换模式处先 `release(BOTTOM_MARGIN)`（:1181）；`restoreOne` 先 `release` 再写原值，守卫不和还原打架。
- `DouyinDockController.java:900`：frameDriver 每帧 `enforceAll()`，宿主绕过 setter 直接改字段再在祖先链外 requestLayout 时绘制前改回。
- 语义不变：抖音 fals 路的 `RAISED` 记账、候选筛选、评论保护、视频区不抬全部照旧，守卫只负责「目标值不被宿主写掉」。

### 二、Instagram Reels「抬高空转」整套删除（用户 2026-12-17 定：Reels 保留原生，控件不抬）

之前 `classifyRaise()` 已恒返回 false（不抬），但 `scanAndCompensate → collect(pager, hits, 8000 预算) → measureGroupLift → hasHitAncestor` 这套整树遍历还在 attach / layout / preDraw / draw 四个入口跑，只为了算一个恒为 0 的上抬量。

- 删除：`scanAndCompensate` / `collect`（8000 节点预算）/ `measureGroupLift` / `hasHitAncestor` / `lift`（共 222 行）。
- 四处调用点：attach 处删除；layout / preDraw 两处改 `syncRegistered()`（只遍历已注册组件，空表零开销）；draw 阶段爆发窗监听整段删除（`scanBurstUntil` / `mediaMissing` 不再有消费者）。
- `sync` 里 `liftAmt` 恒 0，只走「不抬就记账 return」这条路，translation 完全不写（原生位置）。
- 取证：`grep scanAndCompensate|measureGroupLift|hasHitAncestor|collect(` 在 instagram/ 归零。

### 三、按用户 2026-12-24 口径销项 6 家「按钮抬高」

- 微信 / QQ / 小红书 / 闲鱼 / 腾讯先锋：这几家没定过要抬的控件 → 按原生不需要抬销项，**不新增抬高实现**。
- Instagram：Reels 以前定过取消抬高、保留原生 → 不恢复，按不需要抬销项（本版同时把空转代码删掉）。

### 四、核对勾选（有代码证据，真机未验）

| 批次 | 家数 | 证据 |
|---|---|---|
| 删几何判据 | 20 家（除电信） | 认栏几何兜底三档 `findBarByChildren / findByHints / findTabLayoutByShape / hasIconOrText` grep 归零（0.2.90 04aa5913 已删，本版复核）；仅中国电信 10932~11114 仍残留，如实不勾 |
| 删扫描 | 15 家 | 视图树扫描调用归零（`scan( / scanTree / walkTree / traverse(` 命中 0；DexContract 的类加载器解析不计）；微信/抖音/陌陌/快手/贴吧/Instagram 仍有真树扫描，不勾 |
| 角标 | 3 家（阿里云盘/腾讯先锋/YouTube） | 无 `*BadgeSignal` 写入钩子、无原生角标读取，仅 Dock 自绘 `perfBadgeCache` 字段 |
| QQ | 3 子项 + 1 专项 | 锚点 `QQTabLayout`（:70）/ 替换走宿主公开方法（:1506）/ 铺底 `expanded.inset`（:2909）；频道相关文件本轮零改动 |
| 京东 | 1 专项 | 0.2.85 a6a5534 已删抬高与去底色，本轮复核 5 个抬高函数 0 命中 |
| 抖音 | 1 子项 | 认栏 `LinearLayout#root_view` 快路径，只认底栏根容器 |

### 五、验证

- 本地 javac 全量（601 源，android-35 android.jar）：**100 条错误，与 0.2.98 基线逐条一致（零新增、零减少）**；新增/改动文件无语法错。
- CI 出包 v0.2.99；真机未验。

### 六、仍未做（如实报）

- 删轮询 21 项：各家 tick 还担着遮挡与角标兜底，删前要先补钩子；本版没动（不许只关开关）。
- 除微信外 17 家「逐格角标精确钩子」：工作区无官方 APK 参考包（refs/ 为空），要逐家下包 + baksmali 拆包找宿主角标写入方法。
- 对着原生核对 126 项、真机验证 105 项：需要真机逐项对，本环境无真机。
- 中国电信：壳（dex 只有壳，真实代码动态加载），三档几何兜底未删、锚点未定，单独报进展。


### 一、抬高写入从「每趟扫描写值」收到各家 setter 分发点钩子（13 家 + 京东零残留）

逐家核对了抬高落点与它挂的守卫，确认抬高不是裸写：

| 家 | 抬高判据（控件） | 写入钩子（setter 分发点） |
|---|---|---|
| 支付宝 | `AlipayChrome.raiseAnchoredControls` 锚底控件（ALIGN_PARENT_BOTTOM / gravity=bottom / bottomToBottomOf parent，高≤96dp，非滚动容器） | `AlipayLayoutGuard.ownBottomMargin`（889） |
| 中国电信 | `TelecomChrome.raiseAnchoredControls` 同锚底判据 | `TelecomLayoutGuard.ownBottomMargin`（1153） |
| 阿里云盘 | `AliyunChrome.liftFab` 文件页右下「+」方形钮（40–76dp、宽高差≤16dp、可点、贴右、屏幕下半） | `AliyunLayoutGuard.ownTranslationY`（266） |
| 得物 | `DewuChrome.applyInner` 滚动容器底部 padding 补偿（末项可滚到 Dock 上方 4dp，嵌套只补最深一层） | **本版新挂** `DewuLayoutGuard.ownPaddingBottom`（137），还原同步 release |
| 番茄小说 | `FanqieChrome` 非短剧页右下悬浮元素 | `FanqieLayoutGuard.ownTranslationY`（1300） |
| 快手 | 商城领券横条 / 各格悬浮控件 / 商城回顶钮 | `KuaishouLayoutGuard.ownTranslationY`（1090 / 1295 / 1507） |
| 陌陌 | 右下悬浮按钮（直播/动态入口，更多页整页不抬） | `MomoLayoutGuard.ownTranslationY`（311） |
| 拼多多 | `isPddFab` 各格悬浮按钮（排除底栏子树/滚动内容，多多视频不抬） | `PddLayoutGuard.ownTranslationY`（481 / 666） |
| 百度贴吧 | 吧内管理按钮 | `TiebaLayoutGuard.ownTranslationY`（113 / 274） |
| 淘宝 | 购物车结算行（三类文案或 settle/checkout/total 语义 id）+ 商城领券横条 | `TaobaoLayoutGuard.ownTranslationY`（699 / 1315 / 1566，写前 cancel 宿主动画） |
| 中国联通 | 回顶圆钮 + 领券胶囊 | `UnicomLayoutGuard.ownTranslationY`（614） |
| YouTube | 页脚行（服务条款/隐私权政策整行） | `YoutubeLayoutGuard.ownPaddingBottom`（178 / 193） |
| 丝目 | 首页底部按钮行 + 首页卡片底部 padding | `SimuLayoutGuard.ownBottomMargin`（846）/ `ownPaddingBottom`（968） |
| 京东 | 按清单「按钮抬高删代码」已整块删除 | 零残留：`raiseAnchored/pinSettle/liftFab/liftControls/compensateFabs` 0 命中；jd 目录 `setTranslationY(` 只剩 JdDockController.java:1753 选中动画归零 |

抖音：抬高判据在 `DouyinPageLogic.applyControls`（视频页底部控件容器：ViewGroup、宽≥35% 屏、高 24–260dp、
自然底边在目标线以下且不超屏底、自然顶边≥屏高 40%，排除底栏子树与评论输入框子树），
但**没有 LayoutGuard 分发点守卫**，目前仍是 preDraw 驱动 —— 这一家「逐个钩子抬高」本轮没勾，留在下一批。

### 二、抬高明细日志（设备上可逐颗核对）

以前有几家只记「抬高数=3」这种数量，设备上看不出抬的是哪颗。本版补到逐颗：

- 中国电信 `TelecomChrome`：`明细=` 逐颗控件类名
- 陌陌 `MomoChrome`：逐颗类名@抬量
- 番茄 `FanqieChrome`：逐颗类名@底边→抬量
- 快手 `KuaishouChrome`：领券条带类名、控件带候选类名
- 拼多多 `PddChrome`：候选明细并入证据行
- 贴吧 `TiebaChrome`：逐颗类名
- 联通 `UnicomChrome`：类名 宽x高@x,y
- 丝目 `SimuChrome`：选中格/卡片类名/补内边距/按钮行
- Instagram `InstagramExtend`：Reels 在屏锚点类名

### 三、抬高目标改读实时 Dock 参数（改 Dock 高度不再偏）

支付宝 / 中国电信的抬高位以前写死 `72f * d`（=64 高 + 8 底距），用户把 Dock 高度或底距改掉后
抬高位就偏；本版改成 `DockPrefs.HEIGHT_DP + DockPrefs.BOTTOM_GAP_DP`，默认值下几何一位不变。

### 四、清单

按代码证据勾 57 项：13 家抬高（逐个列明控件 / 逐个钩子抬高 / 不误伤 + 父项 = 52）+ 抖音 2 项（列明 / 不误伤）
+ 京东 3 项（按钮抬高删除 / 删代码 / 零残留核对）。累计 353/845 = 41.8%，全部标注「代码证据·真机未验」。

仍未做、也如实报：删扫描 / 删轮询 / 删几何判据（63 项，轮询 tick 还担着遮挡与角标兜底，删前要先补钩子）、
除微信外 17 家逐格角标精确钩子（需要逐家重新拆包找宿主写入方法）、对着原生核对（126 项）、
真机验证（102 项）。另外微信 / QQ / 小红书 / 闲鱼 / 腾讯先锋这 5 家**当前没有按钮抬高实现**，
「逐个列明控件」勾不了 —— 要么先定该家哪些控件要抬，要么按该家原生本来就不需要抬来销项，需要用户拍一下。

### 验证

- 本地 javac 全量 601 源（android-35 android.jar）：100 条错误，与 0.2.97 基线逐条一致（零新增、零减少）。
- 改动文件只碰抬高落点/证据日志/版本号；认栏、替换、去底色、显隐、角标、铺底一行没动。
- CI 出包 v0.2.98；真机未验。

## 0.2.97 后续（2026-12-24）显隐三子项按代码证据对账：296/845（35.0%）

- 21 家「进页当帧 / 返回在位 / 评论/弹层」三个子项逐个核对：页面信号钩子 →
  `onFrameworkSignal` → `queueSignalTick`（当帧 tick）；评论/弹层走 `hardHide` 判据；
  显隐日志 21 家都有 `Evidence.ok("显隐", …)`。按代码证据勾选（真机未验），
  父项「页面显隐」子项全勾后同步勾上（+84 → 296/845）。
- 仍未做：抬高三子项（逐个列明控件/逐个钩子抬高/不误伤）、删扫描与轮询与几何判据、
  除微信外 17 家逐格角标钩子、对原生核对（126 项，需要真机比对）、真机验证（102 项，用户验过才勾）。

## 0.2.97（2026-12-24）微信角标宿主精确钩子（拆包得 6 写入点）+ 微信/QQ/抖音角标证据日志

### 拆包复核（回应「为什么不敢确定钩子」）
- 官方包 8.0.81 android3240 重新下到 refs/wx.apk；`refs/dexscan.py`（只读 type/class 表）
  找到底栏类后，用 baksmali 只反汇编含它的 classes10.dex，确认底栏类
  `com.tencent.mm.ui.LauncherUIBottomTabView` 的角标写入方法：
  `k(I)`→字段 f（格0 微信 数字）、`j(I)`→g（格1 通讯录 数字）、`i(I)`→h（格2 发现 数字）、
  `l(I)`→i（格3 我 数字）、`f(Z)`→g（格1 红点）、`h(Z)`→i（格3 红点）。
- 之前只读了类名表，没有方法级证据，所以没把逐格钩子写死；这次补上。

### 改了什么
- `apps/wechat/WxBadgeSignal.java`：上述 6 个宿主方法逐个挂钩子（类找不到就只留原 10 个通用写入点，不硬猜），
  返回后调 `WxDockController.onNativeBadgePulse()` 当帧 post 刷新。
- `apps/wechat/WxDockController.java`：新增 `onNativeBadgePulse()`；`refreshTabs` 里补 `Evidence.ok("角标", …)`（角标变化才记）。
- `apps/qq/QqDockController.java`、`apps/douyin/DouyinDockController.java`：角标变化时补 `Evidence.ok("角标", …)`。
- 清单：勾 2 项（微信「逐格钩子镜像」+「角标」父项，代码证据·真机未验）→ 212/845。

### 验证
- 改动文件 javac 单文件核对无新错误（缺 libxposed/kotlin 的既有错误不计）。
- CI 出包 v0.2.97；真机未验。

## 0.2.96（2026-12-24）按钮抬高证据日志（15 家）+ 清单一次性对账 170 项（累计 210/845 = 24.9%）

### 一、按钮抬高证据日志（只加日志，不改任何判据/行为）

清单总规矩「各子项日志行格式」要求「抬高」类也有 `<家> 抬高 结果=… 来源=… 详情=…` 行。
此前 140 条 Evidence 只覆盖 认栏/替换/显隐/铺底/去底色/角标，抬高一条没有。本版在各家
「抬到 Dock 上方 4dp」算完并落到控件上之后的既有去重日志点补 `Evidence.ok("抬高", 0, "hook:raise", <明细>)`：

| 家 | 抬高落点（文件:函数） | 明细 |
|---|---|---|
| 支付宝 | AlipayChrome.raiseAnchoredControls（bottomMargin 抬 4dp） | 锚底控件明细（→目标底） |
| 阿里云盘 | AliyunChrome.liftFab（+ 创建钮 translationY） | sig + rawBottom |
| 得物 | DewuChrome.applyInner（滚动容器 padding 补 4dp） | pad 原→补 |
| 番茄 | FanqieChrome.compensateFabs（右下悬浮） | hits + 目标底边 |
| 快手 | KuaishouChrome.liftCouponStrip / liftControls | 领券条量 / 控件数+量 |
| 陌陌 | MomoChrome（悬浮按钮） | hits + 目标底边 |
| 拼多多 | PddChrome（悬浮按钮） | 上抬数 + 格 + 目标底边 + 来源 |
| 淘宝 | TaobaoChrome（购物车结算栏 / 领券横条） | 目标底 + dockTop |
| 联通 | UnicomChrome（回顶悬浮钮 / pill） | 上抬数 + 目标底边 |
| Instagram | InstagramExtend（Reels 控件统一上抬） | 上抬 px + 目标底边 |
| 丝目 | SimuChrome（首页抬高） | 选中格 + 补内边距 + reserve |
| 贴吧 | TiebaChrome（管理按钮） | 上抬数 + target + lift（该家间隙 10dp，2026-12-16 用户定，未改） |
| YouTube | YoutubeChrome（页脚） | dockTop + 页脚行 |
| 电信 | TelecomChrome.raiseAnchoredControls（锚底控件） | 抬高数（okOnce） |
| 抖音 | DouyinDockController（视频控件抬高） | 既有 raiseDiag 同一句 |

### 二、清单 v2 对账（本轮勾 170 项，全部代码证据，真机未验）

- 认栏锚点定死 16（除淘宝已勾、电信）
- 替换成Dock 17、内容铺底 17、冷启动认栏 17
- 只摘底栏层 16、当场去掉 16（京东按其清单是「删」不是「做」，不勾）
- 形态位置 17（IsoOverlay.BadgeRing：BADGE_DOT_DP=8 / BADGE_HEIGHT_DP=15 / badgeInkAnchor 墨迹右上）
- 逐页面列明 21（逐家从 `apps/<app>/<App>Pages.java` 的 hasLiquidTabRules / coversBarHides /
  feedCollapseNames / videoTabNames 读出来写进清单）
- 子项全勾后父项同步勾 33（底栏认准/替换 17 + 去底色 16）

### 三、没动的（逐条对账）

- 删扫描 / 删轮询 / 删几何判据：未动（轮询 tick 还驱动遮挡/采样/角标兜底，换钩子前不能删）。
- 逐格钩子镜像、逐个钩子抬高：未动（解析仍是各家 badgeOf；抬高仍是 preDraw/扫描驱动）。
- 对着原生核对效果、真机验证：无真机，未验、未勾。

### 验证

- 本地 javac 全量 601 源（android-35 android.jar）：248 条错误，与 0.2.95 基线逐条一致（零新增、零减少）。
- CI 出包 v0.2.96；真机未验。

## 0.2.95（2026-12-24）角标信号钩子补齐写入点（18 家 3→10）+ 陌陌直播/小宇宙角标进门

依据：清单第 18 节·角标「消息+直播+小宇宙，不加首页/更多；直播/小宇宙这次接上」+ 各家角标「逐格列明」
「实时镜像原生形态，出现变化消失跟原生同步」。

### 一、角标写入钩子补全（18 家，各家自己目录）

0.2.91～0.2.94 只挂了 3 个写入点（TextView.setText(CharSequence) / TextView.setText(int) /
View.setVisibility(int)），漏了这几条宿主改角标的真实路径：

- `TextView.setText(CharSequence, TextView.BufferType)`：带 BufferType 的换字（宿主常走这个重载）。
- `ImageView.setImageDrawable(Drawable)` / `ImageView.setImageResource(int)`：图片型角标
  （清单角标优先级「数字>红点>文字>图片」里最后那一档）。
- `ViewGroup.addView(View)` / `addView(View, int, ViewGroup.LayoutParams)`：宿主动态挂新角标 View。
  以前这种时点 setText 发生在入树之前，`inTabsTree` 沿父链走不到格子 → 漏一次；
  现在 addView 钩子把传入的子 View 也交给 `onNativeBadgeChanged`。
- `ViewGroup.removeView(View)` / `removeViewAt(int)`：宿主动态摘掉角标（传父层，`inTabsTree` 命中）。

18 家 `apps/<app>/*BadgeSignal.java` 全部改成同一套 10 个写入点（每家仍自己的文件、自己的控制器回调）：
支付宝、得物、抖音、番茄小说、Instagram、京东、快手、陌陌、拼多多、QQ、丝目、淘宝、中国电信、
百度贴吧、中国联通、微信、小红书、闲鱼。日志行：`<家>角标信号钩子 挂上 10/10`。

### 二、陌陌角标格子门补直播 / 小宇宙

`apps/momo/MomoDockController.badgeIsMessageTab` 以前只接「消息/私信/聊天/message/chat/direct/inbox」，
而清单第 18 节写的是「消息+直播+小宇宙，不加首页/更多；直播/小宇宙这次接上」。
本版把 `直播` / `小宇宙`（及 live/universe/planet）加进落点门，`首页`/`更多` 仍不接。

### 三、清单

18 家有角标家的「逐格列明」子项补上逐格列表并勾选（格子是从各家自己的落点门函数读出来的，
不是猜的）；「逐格钩子镜像」仍保留未勾，只加进度注记（逐格精确钩子未换，解析仍走各家 `badgeOf`）。

### 验证

- 本地 javac 全量 601 源（android-35 android.jar）：100 条错误，与改前基线逐条一致（零新增、零减少）。
- CI 出包 v0.2.95；真机未验。玻璃参数 / 图标 / 点击转发 / 微信 / YouTube 一行没动。

## 0.2.94（2026-12-24）角标写入钩子补齐 微信 / QQ / 抖音（18 家有角标的全接上）

前三家的控制器结构跟其余家不一样（微信是 `ITEMS`/`BARS`/`OVERLAYS`，QQ 与抖音是自家 `Holder`），
各自按自己的结构写了写入钩子（都在各家的目录里）：

- 微信 `apps/wechat/WxBadgeSignal.java` + `WxDockController.onNativeBadgeChanged`：
  命中 `ITEMS` 格子子树 → 主线程 `refreshTabs(act, iso, items)`；入口 `WechatEntry` 在
  `WxNativePages.hook(cl)` 后面挂 `WxBadgeSignal.install(cl)`。
- QQ `apps/qq/QqBadgeSignal.java` + `QqDockController.onNativeBadgeChanged`（`ALL` / `h.tabs` / `h.bar`）。
- 抖音 `apps/douyin/DouyinBadgeSignal.java` + `DouyinDockController.onNativeBadgeChanged`（同上）。
- 三家都是 3 个写入点：`TextView.setText(CharSequence)` / `TextView.setText(int)` /
  `View.setVisibility(int)`，命中格子子树才刷，60ms 节流。

角标接入合计 18 家（21 家里阿里云盘 / 腾讯先锋 / YouTube 按清单本来就不加角标）：
淘宝、支付宝、得物、番茄小说、Instagram、京东、快手、陌陌、拼多多、丝目、中国电信、
百度贴吧、中国联通、小红书、闲鱼、微信、QQ、抖音。

### 验证

- 本地 javac 全量 601 源（android-37.0）：248 条错误，与基线逐条一致（零新增）。
- CI 出包 v0.2.94；真机未验。
- 角标解析本身仍是各家 `badgeOf` 逐格判据（数字>红点>文字>图片）；「逐格精确钩子」未全换。

## 0.2.93（2026-12-24）角标钩子收口：撤掉不加角标三家的钩子（现 15 家接入）

0.2.92 把角标写入钩子挂到 17 家时，里面阿里云盘 / 腾讯先锋 / YouTube 按清单是「核对没加」
（本来就不加角标，没有角标逻辑）—— 这三家不该挂 TextView.setText / setVisibility 的全局钩子，
本版把这三家的 `*BadgeSignal.java`、控制器角标信号块、入口挂载点全部撤掉。

- 现在接入角标写入钩子的 15 家 = 淘宝（0.2.91）+ 支付宝、得物、番茄小说、Instagram、京东、
  快手、陌陌、拼多多、丝目、中国电信、百度贴吧、中国联通、小红书、闲鱼（0.2.92）。
- 待接（结构不同，下一批按各自结构写）：微信、QQ、抖音。
- 本地 javac 全量 598 源（android-37.0）：248 条错误，与基线逐条一致（零新增）。
- CI 出包 v0.2.93；真机未验。

## 0.2.92（2026-12-24）角标写入钩子扩到其余 17 家（21 家里 18 家接上；QQ/微信/抖音另做）

0.2.91 先在淘宝验证了「宿主改角标 → 钩子当帧触发 refreshTabs」这条路，这一版逐家复制进
各家自己的目录（每家自己的 `*BadgeSignal.java`，不是平台层共用）：

- 接入的 17 家：支付宝、阿里云盘、得物、番茄小说、Instagram、京东、快手、陌陌、拼多多、
  丝目、中国电信、腾讯先锋、百度贴吧、中国联通、小红书、闲鱼、YouTube（+ 0.2.91 的淘宝 = 18 家）。
- 每家挂 3 个写入点：`TextView.setText(CharSequence)`、`TextView.setText(int)`、`View.setVisibility(int)`；
  写入后回调本家控制器的 `onNativeBadgeChanged`，只认底栏格子子树（`h.tabs`）里的 View，
  命中后主线程触发一次 `refreshTabs`，60ms 节流防事件风暴。
- 入口挂载：有 NativePages 的家挂在 `XxxNativePages.hook(cl)` 后面；支付宝/丝目/联通
  挂在 `Hosts.installOwnHooks(pkg, cl)` 后；电信挂在 `TelecomEntryImpl` 同位置。
- 日志：每家一条 `<家>角标信号钩子 挂上 3/3`。

### 还没接的

- 微信（WxTabBar，控制器结构不同）、QQ（QqDockController 没有 ALL/live 同结构）、
  抖音（DouyinDockController 没有 ALL/live 同结构）：下一批按各自结构补。
- 角标解析本身仍是原来的 `badgeOf` 逐格判据（数字>红点>文字>图片），逐格精确钩子未全换。

### 验证

- 本地 javac 全量 601 源（android-37.0）：248 条错误，与 0.2.90 基线逐条一致（零新增）。
- CI 出包 v0.2.92；真机未验。

## 0.2.91（2026-12-24）淘宝角标写入钩子：setText / setVisibility 当帧触发角标刷新

依据：清单第 4 节·角标「实时镜像原生形态，出现变化消失跟原生同步」+「逐格钩子镜像」。

0.2.90 之前淘宝角标只在 200ms 轮询里 `refreshTabs()` 读一次：原生的数字变 2→3、
红点出来 / 消失，最多要慢一拍。宿主改角标只会走两个写入点，这里直接挂上：

1. 新增 `apps/taobao/TaobaoBadgeSignal.java`：
   - 钩 `TextView.setText(CharSequence)`、`TextView.setText(int)`、`View.setVisibility(int)`；
   - 写入完成后回调 `TaobaoDockController.onNativeBadgeChanged(this)`（异常全吞、不改返回值）。
2. `TaobaoDockController` 加 `onNativeBadgeChanged / inTabsTree`：
   - 只认底栏格子子树里的 View（沿父链最多走 16 层，命中 `h.tabs` 才触发；
     页面其他地方 setText 一律不管，不增加全局开销）；
   - 命中后主线程 post 一次 `BADGE_SIGNAL_RUN`，对全部活着的 holder 做 `refreshTabs`
     （角标解析还是原来的 `badgeOf` 逐格判据，数字>红点>文字>图片，不硬编码数字）；
   - 60ms 节流：宿主连改（99+ 逐次跳）时最多 60ms 一次，防事件风暴。
3. `TaobaoEntry.install` 里挂 `TaobaoBadgeSignal.install(cl)`，日志：
   `淘宝角标信号钩子 挂上 3/3`。

### 验证

- 本地 javac 全量 584 源（android-37.0）：248 条错误，与 0.2.90 基线逐条一致（零新增）。
- CI 出包 v0.2.91；**真机未验**。
- 还没做：真机逐格核对（淘宝消息格数字 / 红点出现与消失是否与原生同一帧）、
  其余 20 家角标钩子、按钮抬高钩子、删扫描/删轮询、电信壳。

## 0.2.90（2026-12-24，已发版）淘宝锚点定死 + 认栏几何判据删除 + 21 家每帧清扫代码删除

依据：用户 0.2.89 淘宝日志（12-24 03:52，满屏）+ 细版清单 v2 第 6 节。

### 1. 淘宝认栏锚点写入 `BAR_ANCHOR`

日志实证：`底栏探针 com.taobao.tao.navigation.TBFragmentTabHost#tabhost 尺寸=394x56dp 子项=2`，
认栏/替换/去底色/角标全是「结果=成功」。锚点写进 `TaobaoDockController.BAR_ANCHOR`：
`com.taobao.tao.navigation.tbfragmenttabhost#tabhost`；报告补进 `docs/anchors/taobao.md`。
`findExactAnchor` 补「锚点命中但还没布局完（0x0）也先接管」一条（冷启动首帧）。
注意：0.2.89 日志里的上一版是走 `findTabLayoutByShape` 认到的，锚点写入后走直取。

### 2. 淘宝认栏几何判据删除（清单第 6 节·删几何判据的第一步）

删掉：`findByHints`、`findTabLayoutByShape`、`findBarByChildren`，以及只被它们用的
`looksLikeTabStrip` / `looksLikeTabStripDirect` / `hasIconOrText` / `hasClickableChild`。
`findTabLayout` 现在只走 `findExactAnchor`，认不到就打 `BarProbe.onMiss`（警告级、带
「锚点=未命中 类名=已删 形状=已删 子排=已删」）。淘宝认栏的几何判据调用数 3→0。

### 3. 验证

- 本地 javac 全量 583 源（android-35）：100 条错误，与 0.2.89 基线一致，零新增。
- 同版另有 18 家认栏几何兜底三档删除（提交 04aa5913：16 家 + QQ + 微信），清单已记录进度。
- 0.2.90 发版（补上第 4 节每帧清扫删除后一起出包）；真机未验。

### 4. 21 家每帧清扫代码删除（清单第 5 节·删每帧清扫）

0.2.86 已经挂上「背景 / alpha 写入钩子」（`BgWriteHook`，各家 `installBgWriteHook`，
日志 `背景写入钩子 挂上 6/6`）：宿主把摘掉的底色写回来、把压成 0 的 alpha 写回 1，
这一次写入直接吞掉，根本落不到 View 上。`enforceFrame()` 里每帧再压一遍是重复劳动，
清单也明写「不许钩子与每帧清扫并行，不许只关开关」。

- 删 `*SelfMask.enforceFrame()` 方法本体（20 家，连 `FRAME_BG` / `FRAME_ALPHA` 复用缓冲一起删）；
- 删 19 家控制器 `onPreDraw` 里的 `XxxSelfMask.enforceFrame()` 调用（未再用的 `frameEnforce` 局部变量一并删）；
- 抖音 `DouyinDockController.ensureGuard` 里每帧 `mask(h.bar)` 的 preDraw 监听删掉，只留无障碍事件驱动；
  `mask()/restore()` 的事件点（评论关闭预压等）照旧。
- `stripGuard` 保留：它只负责发现宿主**新建**的底色层（新实例不在登记表里，写入钩子拦不到）。
- 写入钩子拦截范围：`hookBlocked` 已含 `ORIGINAL` / `ORIGINAL_BG` / `ORIGINAL_FG` / `ALPHA_KILLED`。
- 本地 javac 全量 583 源（android-37.0）：248 条错误，与 0.2.89/0.2.90 基线逐条一致，零新增。
- 真机未验（若哪家底色重新露出来，先看日志 `背景写入钩子 挂上 N/6` 是否小于 6）。

### 还没做完的（逐条对账）

- 淘宝：200ms 轮询还在驱动 tick（删轮询未动）；
  按钮抬高（购物车结算栏，日志里只出现非购物车格，没样本）；
  视频采样 `ClassNotFoundException: android.view.SurfaceControl$CaptureArgs` + PixelCopy code=3；
  角标换钩子。
- 其余 20 家：删扫描/删轮询未动；按钮抬高、角标钩子、真机验证未做。


## 0.2.89（2026-12-24）总规矩·统一各子项日志行格式（认栏/替换/显隐/铺底/去底色/角标）

依据：细版清单 v2 总规矩「各子项日志行格式」：
`时间 级别 [应用名] 类别 结果=<成功/失败> 耗时=<N>ms 来源=<钩子/信号名> 详情=<类名#资源id或页面类名>`
（失败记警告级、详细日志关着也要进上传日志；成功记详细级）。

### 改了什么

1. 新增 `src/com/hoverbar/app/Evidence.java`（纯日志，不改宿主）：
   - `ok(category, ms, source, detail)` → 详细级（走 `Glass.log`，受详细开关与按家开关）；
   - `okOnce(...)` → 同 key 一次运行一条；
   - `fail(...)` → 警告级（`Glass.warnOnce`，详细关着也落盘）。
   前缀的时间 / 级别 / `[应用名]` 由 LogBus 与 Glass.procTag 自动带。

2. 接点（全部为日志，不动任何判据/行为）：
   - **认栏**：`BarProbe.onBar`（成功 → 顶部那条 `认栏 结果=成功 耗时=0ms 来源=识别 详情=类名#id`）、
     `BarProbe.onMiss`（失败 → 警告级 `认栏 结果=失败 …`）。21 家共用。
   - **替换**：各家 `Dock 已挂上` 之后一条 `替换 结果=成功 来源=attach 详情=<describe(bar)>`（17 家 + Instagram + QQ + 抖音）。
   - **显隐**：17 家 tick 里的「收起 / 恢复显示」两条日志后面各加一条 `显隐 结果=成功 耗时=hideCost/okCost 来源=钩子信号|扫描`；
     Instagram（show/hide）、QQ（show/hide）、抖音（show/hide）、微信（6 处信号点：聊天进入/点击收起/返回/聊天退场/首页 resume/发起新页面）各补一条。
   - **铺底**：17 家 + Instagram 的「内容铺到底栏下面」两种语句各补 `铺底 结果=成功 来源=hook:pull`。
   - **去底色**：18 家「底栏底色摘掉」补 `去底色 结果=成功 来源=hook:bgClear`。
   - **角标**：18 家「Dock:角标=…」补 `角标 结果=成功 来源=hook:badge`（当前角标值仍来自扫描，钩子化留给第 4 节）。

### 验证

- 本地 javac 全量 583 源（android-37.0）：**248 条错误，与 0.2.88 基线完全一致**，零新增。
- CI 出包 v0.2.89；**真机未验**。

### 还没做完的（同清单 v2，逐条对账）

- 第 3 节（扫描轮询归零）、第 4 节（按钮抬高/角标换钩子）、第 5 节（电信壳）、
  第 7 节（对着原生核对）、第 8 节（真机验证）、第 6 节淘宝锚点（等新日志）：未动。


## 0.2.88（2026-12-24）淘宝主页面容器按日志补 Welcome（第 6 节·认栏前置）+ 日志版本号兜底同步

依据：用户 0.2.87 淘宝日志（12-24 03:08，33 行）+ 细版清单 v2（`docs/checklist-v2.md`）。

### 1. 淘宝：主页面容器补 `com.taobao.tao.welcome.Welcome`（卡点定因）

日志只有一行态度明确：

```
Dock:attach 跳过 页=com.taobao.tao.welcome.Welcome 原因=非主页面 homeResolved=true
```

`homeResolved=true` = `TBMainActivity` 类名解析成功；但那只是一个类型表里的类，
**真正承载首页 tab 的是 `welcome.Welcome`**，启动后一直停在它里面。以前 `isHomeFor`
只认 `TBMainActivity`，于是淘宝每一页都被这道闸挡在门外 —— 0.2.84/86/87 三轮日志
淘宝一行 `Dock:认栏调用` 都没有，根子在这。

改动（`apps/taobao/TaobaoNativePages.java`）：
- 新增 `HOME_WRAPPER = "com.taobao.tao.welcome.Welcome"`，`HOME_ACTS = {TBMainActivity, Welcome}`；
- `hook()` 两个都挂生命周期方法，日志逐类打印挂上的方法数；
- `isMainClass()` 两个都算主页面；二级页仍是别的 Activity，`isHomeFor` 照拦。

### 2. 日志版本号：`Glass.VER_FALLBACK` 同步进构建脚本

0.2.87 的日志每行都是 `HoverBar 0.1.16` —— 宿主进程里 `versionFromApk()` 读不到模块 APK
（`CodeSource` 为空）就落到了写死的兜底常量 `0.1.16`，碰上排查容易误判装的是旧版。
现在 `build.sh` 打包前把 `Glass.VER_FALLBACK` 跟 gradle 的 `versionName` 同步
（和 module.prop 同一条做法），源码里同步成 `0.2.88`。以后日志里看到的永远是真实版本号。

### 验证

- 本地 javac 全量 582 源（android-37.0）：**248 条错误，与 0.2.87 基线完全一致**，
  改动的 `TaobaoNativePages.java` / `Glass.java` 零新增错误。
- CI 出包 v0.2.88；**真机未验**（无淘宝真机）。
- 装上看两行：`淘宝:原生页面钩子 挂上 (TBMainActivity×4/Welcome×4 …)`、
  `Dock:attach 跳过 页=…` 不再把 Welcome 当非主页面，接着应有 `Dock:认栏调用 页=…` 与 `底栏探针 …`。

### 还没做完的（同清单 v2）

- 淘宝：等新日志里的 `底栏探针` 行拿到「类名#资源id」锚点（清单第 6 节）。
- 第 3 节（扫描轮询归零）、第 4 节（按钮抬高/角标换钩子）、第 5 节（电信壳）、
  第 7 节（对着原生核对）、第 8 节（真机验证）：与 0.2.87 同，未动。


## 0.2.87（2026-12-24）3 家锚点按 0.2.86 日志写进代码（阿里云盘 / 快手 / 支付宝）+ 淘宝 attach 闸门诊断 + 认栏失败改警告级

依据：用户 0.2.86 日志（02:12 上传，`logs/device-log.txt`）+ 21 家细版清单（`docs/checklist.md`）。

### 改了什么

**1. 第 2 节：阿里云盘、快手、支付宝 锚点写进各自控制器**

| 家 | 探针（0.2.86 日志） | 写进的 BAR_ANCHOR |
|---|---|---|
| 阿里云盘 | `com.google.android.material.tabs.TabLayout#tabBar` 394x50dp 3 格（TabView navigation_home / navigation_file / navigation_mine） | `com.google.android.material.tabs.tablayout#tabbar` |
| 快手 | `com.google.android.material.tabs.BottomActionBarTabLayout#tab_layout` 394x44dp，Dock 已按它接管（4 格按 5 格等分） | `com.google.android.material.tabs.bottomactionbartablayout#tab_layout` |
| 支付宝 | `android.widget.TabWidget#tabs` 子项=5（HomeTabWidgetItemView / TabWidgetItemView …），装上那一刻 0x0 | `android.widget.tabwidget#tabs` |

锚点仍要过 `looksLikeBottomBar` + `Hosts.rejectBarCandidate` 两道校验，不会认错顶部 tab。
支付宝新增 `findExactAnchor`：锚点命中先直取；没布局完（0x0）但子项 ≥ 3 的 TabWidget 照旧先接管
（等 `install` 等分兜底、轮询再换真格子）—— 0.2.86 日志里「第 2 次尝试 264ms 才装上」就是这一下。

**2. 第 1 节后半：淘宝 attach 每一道闸记跳过原因**

0.2.86 日志里淘宝入口钩子 10 行全挂上，但一行 `Dock:认栏调用` 都没有 —— attach 没走到 `attempt`。
新增 `diagAttach()`（同页同原因一次运行只记一条，走 `Glass.log` 详细日志闸）：
- `Dock:attach 跳过 页=… 原因=开关关着 总=… 本家=…`
- `Dock:attach 跳过 页=… 原因=非主页面 homeResolved=…`

**3. 总规矩：认栏失败改警告级、不受详细日志开关限制（`BarProbe.onMiss`）**

以前这条跟探针共用 `Glass.verbose()` 那把闸（默认详细日志关着就是一个字不记）——
和清单要去「认栏失败必须记一行原因并记警告级（详细日志关着也要进上传日志），不许静默」不符。
改成 `Glass.warnOnce`：警告级、详细开关关着也落盘，同一 key 一次运行只记一条、最多 12 条。

### 验证

- 本地 `javac`（android-37.0 jar，全量 582 源，`-Xmaxerrs 10000`）：248 条错误，与 0.2.85/0.2.86 基线完全一致
  （全是缺 libxposed / Kotlin 的既有连锁），改动文件（BarProbe / AlipayDockController）**零新增**。
- 出包走 GitHub Actions（v0.2.87）；**真机未验**（无宿主真机）。

### 还没做完的（按 21 家清单，next）

- 淘宝：等这次 attach 诊断日志（被哪道闸挡）才能定认栏为什么没被调用。
- 阿里云盘：0.2.86 日志里 `底栏底色摘掉` 一条都没有（支付宝/快手都有），等挂上锚点后的日志看 `阿里云盘底色急扫` 是否带出摘除行。
- 第 3 节（扫描轮询归零）、第 4 节（按钮抬高/角标换钩子）、第 5 节（电信壳）、第 9 节、第 12 节（京东扫描未删）：与 0.2.86 同，未动。
- 清单每项的「对着原生核对效果」「真机验证」：都要等真机，未验。

## 0.2.86（2026-12-24）探针日志落 5 家锚点（第 2 节）+ 背景/透明度写入钩子（第 3/4 节换钩子）

依据：用户 0.2.85 日志（01:52 上传，430 行，带 `底栏认栏失败` 与 `底栏探针`）。

### 改了什么

**1. 第 2 节：5 家锚点按探针实测写进代码（每家自己那一个数组）**

| 家 | 探针（0.2.85 日志） | 写进的 BAR_ANCHOR |
|---|---|---|
| 番茄 | `com.dragon.read.widget.BottomTabBarLayout#bc` 378x44dp 5 格 | `dragon.read.widget.bottomtabbarlayout#bc` |
| 京东 | `com.jingdong.app.mall.navigationbar.refactor.view.AiNavigationGroup#fl` 338x60dp 5 格 | `…refactor.view.ainavigationgroup#fl` |
| 小红书 | `com.xingin.xhs.homepage.tabbar.TabBarView` 394x65dp（5 格 + 1 个 0x0 图） | 类名全等 `…homepage.tabbar.tabbarview` |
| 贴吧 | `com.baidu.tbadk.core.tabHost.FragmentTabWidget#obfuscated` 394x43dp 5 格（id 名已混淆） | 类名全等 `…tabhost.fragmenttabwidget` |
| 腾讯先锋 | `com.tencent.gamermm.ui.widget.tablayout.GamerBottomTabLayout#home_bottom_tab` 375x56dp | `…tablayout.gamerbottomtablayout#home_bottom_tab` |

锚点仍要过 `looksLikeBottomBar` + `Hosts.rejectBarCandidate` 两道校验，不会认错顶部 tab。

**这次日志里拿不到的 4 家（如实，不是漏）**

- 淘宝：日志 13 行只有入口/钩子，**没有一行 `Dock:认栏调用`** —— 这一版淘宝的认栏一次都没被调用，得再看是 attach 没跑到还是页面没进首页（下次开详细日志停首页 5 秒）。
- 阿里云盘：这次日志没有这家（没打开）。
- 支付宝：日志 11 行，同样没有认栏调用（首页在动态 bundle，另行处理）。
- 快手：探针命中 `com.google.android.material.tabs.BottomActionBarTabLayout#tab_layout` 只有 1 个子项 3 个 TabView，而日志里 Dock 读出 4 格 —— 这条不是主底栏，不能拿来当锚点，等再开一次首页看下一行。

**2. 换钩子：背景 / 透明度写入钩子（新机制件 `BgWriteHook`，21 家各自接入）**

- 新文件 `src/com/hoverbar/app/BgWriteHook.java`：在宿主进程里钩住
  `View.setBackground(Drawable)` / `setBackgroundDrawable` / `setBackgroundColor` / `setBackgroundResource` /
  `setForeground(Drawable)` / `setAlpha(float)`（alpha 只在「往上抬」时吞，往 0 压照常放行）。
- 21 家 `XxxSelfMask` 各加 `installBgWriteHook(cl)` + `hookBlocked(v)`（查本家自己的登记表：
  `GIVE_UP` / `ORIGINAL_BG` / `ORIGINAL_FG` / `ORIGINAL` / `ALPHA_KILLED`）；
  各家 `XxxAdapter.installOwnHooks` 接上。
- 效果：宿主把我们摘掉的底色 / 压成 0 的 alpha 再写回来，**这一下直接被吞掉、落不到 View 上** ——
  番茄底栏背景层「摘了每帧刷回」从此不用靠每帧再清一遍（各家 `enforceFrame` 里背景那一轮，
  钩子活着就整段跳过；alpha 那一轮照旧）。
- 还原不受影响：各家 `restore*` 都是先从登记表移除再调 setter，钩子放行。

### 验证

- 本地 javac 全量 583 源（带 android-37.2）：**248 条错误，与 0.2.85 基线完全一致**（全是缺 libxposed / Kotlin 的既有连锁），改动文件零新增。
- CI 出包走 GitHub Actions；**真机未验**（无宿主真机）。装上看日志 `背景写入钩子 挂上 N/6`。

### 还没做完的（十三节，下一轮）

- 第 1 节后半：淘宝 / 阿里云盘 / 支付宝 三家还缺「认栏调用 / 探针」行（见上）。
- 第 2 节：剩余 4 家锚点（同上，等日志）。
- 第 3 节：抖音 `scanState` 老扫描未删；其余已换钩子的家扫描/轮询未归零。
- 第 4 节：按钮抬高、角标换钩子未做；淘宝结算栏/番茄底栏背景层(已换写入钩子，仍需真机看)、快手商城/回顶、陌陌直播+小宇宙角标、抖音 4dp 抬高与右竖列未做。
- 第 5 节：电信壳、支付宝 bundle 卡点仍照旧。
- 第 9 节：7 家老问题未消。
- 第 12 节：京东按钮抬高/去底色已删；扫描轮询**还没删**（角标要换钩子后再删）。

## 0.2.85（2026-12-24）认栏失败不再静默（第 1 节）+ 认栏调用日志

依据：用户 2026-12-24 的十三节任务清单 + 0.2.84 上传日志（logs/device-log.txt，00:47）。
那份日志里 9 家「底栏探针」一行都没有 —— 原来看不出是「认栏没被调用」还是「调用了认不到」，
四档各自差在哪更看不出来（失败时一个字都不记）。

### 1. 认栏失败诊断（第 1 节）

- 新增 `BarProbe.onMiss(pkg, root, detail)`：四档全落空时记一行
  `底栏认栏失败 pkg=… 根=… 尺寸=… 锚点=… 类名=… 形状=… 子排=… 节点=… 贴底=… 宽合格=… 矮合格=… 格子候选=…`。
  和探针共用 `Glass.verbose()` 那把闸（详细日志关着仍一个字不记），同根容器去重、最多 12 条，不刷屏。
- 接上 onMiss 的地方：17 家通用控制器的 `findTabLayout` 末尾（锚点/类名/形状/子排 四档）、
  支付宝 `findTabLayout` 末尾（带 `tabWidgetDiag`）、抖音 `DouyinPageLogic.findBar` 失败分支（带打分诊断）、
  QQ `findTabLayout` 失败分支、微信 `WxTabBar.find` 失败分支（id/类名/形状）。
- `runAttempt` 增加 `Dock:认栏调用 页=<Activity>`（17 家通用控制器，首次 attempt 一条）——
  回答「认栏有没有被调用」；认到没认到由 onMiss 回答「四档各差在哪」。
- 本地 javac 全量 581 源：248 条错误与改动前完全一致（全是缺 libxposed 接口的既有错误），
  改动文件零新增错误。
- 真机未验（无宿主真机）；CI 出包。

### 2. 京东按第十二节删：按钮抬高 + 去底色（第 12 节）

- `JdChrome`：结算栏上抬整块（State / apply / scan / suppressBarShell / 语义搜索 / 缩高）
  674 行全删，只留选中格探针 `probeSelected`；`JdAdapter.applyChrome` 覆写删除（不再有任何上抬）。
- `JdSweep.forceBandClear()` 改 false（京东去底色删掉）。
- 保留：认底栏替换底栏、角标（原扫描未换钩子）、视频收起动画（逛页保留原生）。
- 本地 javac 全量：248 条错误与基线完全一致，零新增。
- 京东「扫描轮询删掉」还没做（tick/角标扫描还在，角标要换钩子后再删）。

### 还没做完的（十三节逐条）

- 第 1 节后半：等这次 onMiss 日志（9 家逐家打开上传）才能定四档各自真因。
- 第 2 节：9 家 BAR_ANCHOR 仍未写（小红书、淘宝、贴吧、阿里云盘、腾讯先锋、番茄、快手、京东、支付宝）。
- 第 3 节：抖音 scanState 老扫描未删；其余已换钩子的家扫描/轮询未归零。
- 第 4 节：按钮抬高、角标换钩子未做；淘宝结算栏/番茄底栏背景层/快手商城/陌陌直播+小宇宙角标/抖音 4dp 抬高与右竖列未做。
- 第 5 节：电信壳、支付宝 bundle 卡点仍照旧。
- 第 9 节：7 家老问题未消。
- 第 12 节：京东按钮抬高/去底色/扫描未删。

## 0.2.84（2026-12-23）9 家探针锚点写进代码 + 探针落点补全（9 家/QQ/YouTube）+ 显隐日志毫秒与来源

依据：logs/device-log.txt（2026-12-23 22:02:35 上传）里 9 家「底栏探针」那一行：
- 丝目 android.widget.LinearLayout#layoutTabs 5 格
- Instagram TouchInterceptorLinearLayout#tab_bar 5 格
- 陌陌 android.widget.LinearLayout#tabwidget 5 格
- 联通 MainTabView#main_tab_layout（内层 LinearLayout 7 项，含 main_tab_home_parent_layout 等）
- 得物 TabLinearLayout#ll_tabs 4 格
- 拼多多 PddTabView#pdd 5 格（PddTabPlaceholderLayout#pdd 同 id）
- 闲鱼 android.widget.LinearLayout#indicator_itmes 5 格
- 微信 LauncherUIBottomTabView#huj（原本就按类名认）
- 抖音 android.widget.LinearLayout#root_view 5 格（BottomTab x4 + PublishButton）

### 1. 底栏锚点写进各家自己的控制器（每家一份，不跨家共用）

新增 `BAR_ANCHOR`（类名#资源id，整串小写比较）+ `findExactAnchor`：
- 拼多多、得物、闲鱼、陌陌、丝目、联通、Instagram 各写自己那一条，认栏第一步先直取，
  仍要过 `looksLikeBottomBar` + `Hosts.rejectBarCandidate` 两道校验（不认错顶部 tab）。
- 抖音：`DouyinPageLogic.findBar` 加锚点快路径 —— `root_view` + 5 格 + 子类 `BottomTab` >= 3
  才认（防普通 LinearLayout 撞 id），认到即返回，不再走完整打分扫树。
- 微信：原本就按 `LauncherUIBottomTabView` 类名认（探针实证一致，未改）。
- 精确认栏覆盖：以上 7 家 + 抖音 + 微信 + QQ（QQTabLayout）+ YouTube（PivotBar）= 11 家。

### 2. 探针落点补全（上一轮 9 家没触发的原因）

`BarProbe.onBar` 原来只挂在 `findTabLayoutByShape` / `findBarByChildren` 的返回点，
`findByHints` 命中（含 exact 类名）是提前 return，探针从来走不到 —— 所以小红书、淘宝、贴吧、
阿里云盘、腾讯先锋、番茄、快手、京东、支付宝、QQ、YouTube 都没记上。
现在 18 家通用控制器 `findTabLayout` 的每个返回点都调 `BarProbe.onBar(结果)`
（SEEN 去重，同一条栏一次运行只记一条）；支付宝 `findAlipayTabWidget` 返回点补上；
QQ `findTabLayout` 两个返回点补上。探针仍只跟详细日志开关，默认一个字不记。

### 3. 显隐日志加毫秒时间 + 触发来源（18 家通用控制器）

`tick` 起点记 `tickT0`，收起/恢复两行日志改成：
`Dock 收起（原因）hideCost=Nms source=钩子信号/扫描` / `Dock 恢复显示 okCost=Nms source=…`。
（微信、抖音原本就有 hideCost/显隐延迟/来源。）

### 验证

- 本地 javac 全量 581 源：248 条错误与改动前完全一致（全是缺 libxposed 接口的既有错误），改动文件零新增。
- 真机未验（无宿主真机）；CI 出包后核对 versionCode/versionName 与签名。
- 保护清单未动：只加了锚点常量/落点/日志行，评论、首页按钮、内容铺底、选中胶囊、橙钮、汉堡、短剧逻辑一行没碰。

### 还没做完的（下一轮继续，按文件十二节）

- 其余 10 家认栏锚点：等这次修复后的探针行（小红书、淘宝、贴吧、阿里云盘、腾讯先锋、番茄、快手、京东、支付宝、QQ）。
- 抖音扫描换钩子：显隐已接原生页面/评论面板信号，整树 `scanState` 还在（本次只加了锚点快路径）。
- 淘宝购物车结算栏、番茄底栏背景层、快手商城/回顶、陌陌直播/小宇宙角标、抖音 4dp 抬高与右竖列：仍要真机日志/截图。
- 按钮抬高 / 角标换钩子：未开始（21 家）。
- 4 家壳（支付宝 bundle / 联通 Hybrid / 丝目·电信）：静态类名无解。
- 版本对齐：Instagram 460 / YouTube 21.51.370 / 腾讯先锋 8.0.0.7029501 仍拿不到包。

## 0.2.83（2026-12-23）探针补到 21 家 + 锚点全量复核（最新 5 个新包）+ 底栏候选扫描定论

### 1. 探针补全

抖音（`DouyinPageLogic.findBar` 认到分支）、微信（`WxTabBar.find` 的按类名 / 按形状两个返回点）
各接上 `BarProbe.onBar`。现在 21 家认到底栏都会记那一行（详细日志关着仍然一个字不记）。

### 2. 锚点全量复核（`tools/check_anchors.py`）

21 家、每家 8~19 个写死的宿主类锚点，逐个到对应 apk 的 dex 类型表里查：**全部存在**。
缺的只有 `com.android.internal.policy.PhoneWindow`、`dalvik.system.DexFile`（框架类）、
`com.eg.android.AlipayGphone`（包名不是类名）和自家 `LOG`/`TelecomEntryImpl`。
明细见 `docs/anchors/verify-2026-12-23.md`（含每家核对包版本，版本不齐的三家人如实写着）。

### 3. 底栏候选扫描（`tools/scan_bar_classes.py`）

16 家跑过：扫出来的「像底栏」类全是搜索页/直播间/小程序 tabbar/广告组件/数据绑定类，
没有一家是首页主底栏；快手包 1.2 万条资源里也没有底栏容器 id。
**结论：14 家的主底栏离线推不出可靠锚点，硬按名字写 = 认错页面**，
下批靠探针那行日志定（怎么取一行日志写进 `docs/anchors/bar-candidates.md`）。

### 4. 没做的（还需要真机 / 你导出的包）

- 14 家认栏换 `BAR_EXACT`：等探针日志。
- 淘宝购物车结算栏：0.2.3 起那条抬高是**主动下线**的（当年两份实现各写一次、把结算栏顶两次），
  恢复要先确认为什么当年会顶两次，光加回来会复现旧问题——需要真机日志。
- 番茄底栏背景层、陌陌角标、抖音抬高/右竖列、4 家壳：同 0.2.81 结论。
- Instagram 460 / YouTube 21.51.370 / 腾讯先锋 8.0.0.7029501：仍拿不到，需从手机导出。

## 0.2.82（2026-12-23）底栏结构探针 + 清掉 3 个失效微信候选类

### 1. 底栏结构探针（给 14 家「几何 → 类名」准备锚点）

新增 `BarProbe.java`：几何认到底栏那一刻记一条 ——
`底栏探针 <类名>#<资源 id> 尺寸=WxHdp 子项=N 树=[子类#id 尺寸>孙类#id; …]`

- 走 `Glass.log`，和 I 级流水同一把闸：**详细日志关着就一个字不记**（默认态）；
  设置页「只记这几家」只开哪家记哪家；同一条底栏（类名+id）一次运行只记一条，最多 8 条。
- 接入 19 个控制器的认栏落点（`best = g;` 之后）共 37 处，纯读结构，不改布局、不读像素、不碰显隐。
- 为什么要有这条：14 家底栏类名混淆、资源表里也没有底栏 id（实测快手包 1.2 万条资源、
  没有任何 tab/bottom 底栏 id；Aptoide 上 YouTube 只到 20.26.46、Instagram 435，
  官方最新包拿不到，离线对不出锚点）。这一条日志就能把真实底栏类名与结构锁死，下批直接写 `BAR_EXACT`。

### 2. 清掉 0.2.81 记的 3 个失效候选

`WechatEntry` 里 `ChattingMainUI` / `ChattingUIProxyUI` / `AddMoreFriendsUI` 在微信 8.0.81
类型表里不存在（`clsOrNull` 后 continue 的死候选），两处数组共 6 行删除，判断逻辑不动。

### 3. 验证与没做的

- 本地 javac 全量 581 源：248 条错误与改动前完全一致（全是缺 libxposed 接口的既有错误），
  新增/改动文件**零新增错误**。
- 出包走 CI，真机未验。要探针日志：设置页开「只记这几家」勾那一家 → 进宿主首页 →
  日志里 `底栏探针 …` 那一行发我。
- 仍然没做的（与 0.2.81 第 4 节一致）：14 家认栏换精确类名（等探针日志）、淘宝购物车结算栏、
  番茄底栏背景层、陌陌直播/小宇宙角标、抖音抬高 4dp 与右竖列、4 家壳（支付宝 bundle / 联通 Hybrid / 丝目·电信）。
- 版本核对：YouTube 21.51.370 / Instagram 460 / 腾讯先锋 8.0.0.7029501 仍拿不到
  （Aptoide 只给 20.26.46 / 435，应用宝只给 7.10.0，官网无直链），需从手机导出安装包。

## 0.2.81（2026-12-23）设置页按家日志开关上线 + 快手回顶钮识别放宽 + 锚点全量核对

### 1. 按家日志开关（设置页可用了）

`0.2.80` 只落了数据层，这版补 UI：日志页「运行日志」下面新增**「只记这几家」**，
点开是 21 家宿主图标格（复用「应用」页那套 `HostCell`），勾谁记谁的 I 级流水；
一个不勾 = 按总开关记全部。警告 / 错误不受这个开关限制，始终落盘。
改动：`iso/SettingsModel.kt`（`logApps` / `setLogApp`）、`SettingsState.kt`、`GlassDockMiuix.kt`（LogPage）。
CI 13ba734 编译成功。

### 2. 快手商城回顶钮（用户点名「被 Dock 挡一半」）

`KuaishouChrome.liftMallBackTop`：
- 尺寸窗口 `20~96dp` → **`16~120dp`**：带文字的长条形态以前被直接筛掉，只剩小圆钮能认。
- 语义判据加**资源 id 名**（`getResourceEntryName`）：纯图标 + `android:id` 的回顶钮
  既没有 `contentDescription` 也没有能看懂的类名，原来必然认不到。
- 抬法沿用「底边 = dockTop − 4dp」的既有钉位，整颗停在 Dock 上方，不压半颗。
（本地 javac 全量复跑：248 条既有错误不变，本文件零新增。）

### 3. 锚点全量核对（19 个包 × 源码里写死的类名）

写脚本把 `apps/*` 里所有写死的 `com.*.PascalCase` 类锚点，逐个到对应 apk 的类型表里查存在性：

- **19 家关键类锚点全部存在**（含微信 8.0.81 的 `ChattingUI` / `TestTimeForChatting` /
  三个 `closeChatting` 方法所在类、QQ 9.5.0、抖音 41.7.0、淘宝 10.70.20 等）。
- 只有微信 3 个**老候选类名**在包里没有：`ChattingMainUI` / `ChattingUIProxyUI` /
  `AddMoreFriendsUI` —— 代码里都是 `clsOrNull` 后 `continue` 的可选候选，挂不上不影响，
  属于旧版本残留，下一版清掉（这版不动，避免和别的改动混在一起）。
- 核对方法留在 `/tmp/check_anchors.py`（只读 dex 类型表，不反编译）。

### 4. 这版没做的（如实，不是漏）

| 项 | 卡在哪 |
|---|---|
| 14 家底栏「几何 → 类名/资源 id」 | 快手/番茄/陌陌/小红书的候选类名里没有能确认的主页底栏（关键词对不上、多数已混淆）；只按名字接会认错顶部 tab，必须「类名/资源 id + 结构校验（尺寸/位置/子项数）」一起做，留到下一批逐家接 |
| 淘宝购物车结算栏没抬高 / 视频 tab 底色 | 代码里已有整套「语义认行 → 钉 Dock 上 4dp」逻辑，问题在**认不到行**；需要真机一份 `TB_SETTLE_DIAG` 日志才能定位是哪道门槛拦的 |
| 番茄底栏背景层「每帧刷回」 | `FanqieDockController` 注释已记「摘背景宿主每帧刷回来」；盲改会把底色彻底丢，需要真机日志确认刷回触发点 |
| 陌陌直播/小宇宙角标 | 角标优先级（数字>红点>文字>图片）代码已按此写，实际形态要真机截图对照 |
| 抖音控件抬高 4dp / 右竖列 | 抖音走 `DouyinPageLogic` 单层 preDraw，抬高量按 Dock 顶算；翻页瞬间消失要真机日志 |
| 4 家卡点（支付宝 bundle / 联通 Hybrid / 丝目·电信壳） | 与 0.2.79 结论一致，静态类名层面无解；要么等真实代码加载后认（资源 id/语义），要么从手机导出包再拆 |

### 5. 版本对账（同一份表在 0.2.80 段）

应用宝最新 vs 用户小米商店：支付宝 12.12.68.8000 / 得物 6.7.0 / 陌陌 9.23.9 /
小红书 9.60.1 / 阿里云盘 6.22.1 —— 都比我本地包新，5 个新包已下在 `refs2/`；
腾讯先锋应用宝与小米移动版页面都只到 **7.10.0.7012001**，用户报的 **8.0.0.7029501**
（含他给的 `m.gamer.qq.com` 官网）**拿不到直链**，需要他从手机导出；
Instagram 460 / YouTube 21.51.370 同样拿不到。

## 0.2.80（2026-12-23）微信：钩子上线即撤扫描层 + 日志按规约（警告/错误恒落盘、按家开关）

用户这一轮文件第二条点名「换完一层删一层，不许并行跑，微信 4396 行控制器里的
postDelayed/isBlockedPage 36 处先删」。本版按「钩子覆盖到哪就删到哪」落地：

### 1. 微信：信号层接管后真撤扫描（`apps/wechat/`）

- `WxNativePages` 新增 `signalsActive()`：5 个锚点（聊天 Activity / 小程序两个页 /
  聊天容器 `TestTimeForChatting` / 三个原生关聊天方法）**全挂上**才为真。
- **布局探针不再注册**（`WxDockController.watchChatLayout`）：钩子全挂上时直接 return，
  不再每 16ms 扫一遍树找聊天节点；钩子后来才挂上/先注册了探针的，第一条
  `native:` / `container:` 信号进来时 `stopChatLayout()` 当场摘掉。
- **轮询不再按聊天输入框推测聊天页**（poll 内）：钩子全挂上时 `chatOpen` 不再走
  `hasChatInput()` 全树扫，改由信号层的 `CHAT_HIDDEN` 记账 + `isBlockedPage(top)` 类名快判；
  `homeConfirmed` / `warmShow` / 返回自愈三处同步加 `!chatHiddenFlag` 闸，防聊天中误摆回。
- **退场 8 档 → 3 档**：`0/16/32/60/120/240/450/700ms` 改 `0/32/96ms`，长尾交给
  「原生底栏摆回」信号与 200ms 轮询。返回慢的主因就是这 8 档逐次全树确认。

### 2. 没删的，逐条写明原因（不是漏做）

| 旧判据 | 保留原因 |
|---|---|
| `isBlockedPage(top)` 类名快判 | 纯字符串比较、不扫树。它覆盖的 7 个场景里只有 `chatting` 有钩子；`chatroom` / `findmorefriends` / `addmorefriends` / `addfriend` / `addcontact` / `selectcontact` / `moretabui` 都没有可钩类名，删了这些页 Dock 会冒出来 |
| 布局探针（钩子**没全挂上**时） | 宿主换版本类名失效时唯一的聊天发现路径，保留为回退 |
| `hasChatInput` 在 `tryShowAfterChat` / 看门狗自愈里 | 这两条是「返回确认」与「装死自愈」，不在每拍轮询主链上；钩子活跃时已在 poll 自愈里换成 `CHAT_HIDDEN` 闸，剩余两处待真机日志确认后再撤 |

### 2.5 版本核对（用户第一条：以小米商店为准）

应用宝分发页最新 versionName（只查版本，不下载）对本轮用户给的小米商店版本：

| 宿 | 应用宝最新 | 用户手机（小米商店） | 我本地包 | 结论 |
|---|---|---|---|---|
| 支付宝 | 12.12.68.8000 | 12.12.68.8000 | 12.12.66.8000 | **落后一代，已下新版** |
| 得物 | 6.7.0 | 6.7.0 | 6.6.5 | **落后，已下新版** |
| 陌陌 | 9.23.9 | 9.23.9 | 9.23.8 | **落后，已下新版** |
| 小红书 | 9.60.1 | 9.60.1 | 9.59.3 | **落后，已下新版** |
| 阿里云盘 | 6.22.1 | 6.22.1 | 6.22.0 | **落后，已下新版** |
| 腾讯先锋 | 7.10.0.7012001 | 8.0.0.7029501 | 7.10.0.7012001 | 应用宝落后一代，**新版拿不到**（小米商店包没直链） |
| Instagram | 无（应用宝不供） | 460 | 435.0.0.37.76 | **拿不到 460** |
| YouTube | 无（应用宝不供） | 21.51.370 | 20.26.46 | **拿不到**（四渠道 403） |

新下 5 家包放 `refs2/`（不入仓库）。**这版还没用新包改锚点**——下一批第一批就做这 5 家的
类名/资源 id 复核，`docs/anchors/*.md` 逐家写清新包版本与来源。

### 3. 日志（用户第五条）

- `Glass.warn` / `error` 改走 `LogBus.writeCritical()`：**详细日志关着也落盘/进上传缓冲**，
  不再被「没开详细」吞掉；I 级流水照旧只在详细开关打开时记。
- `LogReceiver`：详细开关关着时，只有整批都是 W/E 才落盘，混着 I 的行仍按开关拒掉。
- **按家开关**：`DockPrefs.logApps/setLogApps`（`verbose_apps`）+ `Glass.setVerboseApps()`，
  `setVerbose()` 里 5 秒节流读一次 → 21 家入口不用各改；非空时只记勾选宿主的 I 级流水，
  空 = 全按总开关。设置页勾选 UI 还没加（下一批），当前只能写配置。
- 自动上传仍关：`LogReceiver` 只落盘，上传走设置页手动按钮。

### 4. 验证

- 本地 `javac -Xmaxerrs 5000` 全量 580 源：**248 条错误，与改前基线完全一致**
  （全是缺 libxposed / Kotlin 的既有连锁），改动的 6 个文件零错误。
- 本地出不了包：`/usr/lib/android-sdk` 只读、只有 android-35，compileSdk 37.2 装不上 → 走 CI。
- CI（`build-apk.yml`）c4532ed **出包成功并发行 v0.2.80**；我从发行页取回核对：
  `versionCode=280 / versionName=0.2.80`，dex 里 `WxNativePages` / `WxDockController` / `LogBus` /
  `LogReceiver` 都在（R8 未混淆，类名可核）。
- **真机未验**：装上看 `微信:原生页面钩子 5/5 类挂上` 与 `底栏:聊天退场信号 source=...`
  时间差；`source=layout-probe` 这条行**不该再出现**（出现=钩子没全挂上、探针还在）。

## 0.2.79（2026-12-23）21 家自检 + 删死代码 39 个 + 版本逐家核对

### 1. 版本核对（应用宝/官网 vs 本地包）

21 家里 **20 家与线上最新完全一致**（微信 8.0.81、QQ 9.5.0、抖音 41.7.0、拼多多 8.37.0、
得物 6.6.5、京东 16.2.85、闲鱼 7.29.70、贴吧 23.0.1.0、阿里云盘 6.22.0、番茄 7.4.9.32、
快手 14.11.30.51813、陌陌 9.23.8、淘宝 10.70.20、小红书 9.59.3、腾讯先锋 7.10.0.7012001、
联通 13.3、电信 14.0.0、支付宝 12.12.66.8000、丝目 5.18.0、Instagram 435）。
**YouTube 落后一代**：本地 20.26.46，最新 21.51.367（Uptodown 2026-12-18），
四个渠道直连全 403 / 前端令牌，拿不到；要最新得从手机导出安装包。

### 2. 删死代码

- 扫法：逐文件取标识符集合，类名只在自己那一个文件出现（字符串/反射里也搜不到）。
- 删了 **39 个**：各家的 `*DexContract` / `*ChromeKit` / 部分 `*DockIcons` / `*LayoutGuard` /
  `*LiquidTabPort` / `*SurfaceVideoSampler` 等零引用复制件，外加 `QqHostChrome`、`WechatHostChrome`。
- 保留 `CreditsActivity`（AndroidManifest 注册着）。
- 删完 `javac` 全量复核：源 619 → 580，报错 250 → 248（少的两条就是被删类自身的）。

### 3. 自检报告

`docs/selfcheck.md`：21 家逐层覆盖表 + 版本核对表 + 删除清单 + 验证分级
（代码改了 / 本地编译 / CI 出包 / 真机未验证 分开写）+ 真机核对清单。

### 4. 现状

- 主页面判据 17 家、面板信号 17 家、精确认栏 3 家、页内二级页精确信号 3 家。
- 4 家没有可写类名：支付宝（bundle）、联通（Hybrid）、丝目/电信（壳）。
- **真机一条都没验过**，不声称修好。

## 0.2.78（2026-12-23）补上 YouTube / Instagram：包换渠道下、页面判据与认栏都换钩子

用户要求这两家也补包、全换钩子。包是用 Aptoide 的 ws75 API 拿到的 CDN 直链直连下载的
（APKMirror / APKPure / apkcombo 直连全 403，Uptodown 的下载按钮要前端令牌）。

| 宿 | 包版本 | 锚点（实证） | 本版做了什么 |
|---|---|---|---|
| YouTube | **20.26.46** | 主页面 `...watchwhile.MainActivity`；底栏 `...pivotbar.PivotBar` | 页面判据 + 评论文号 + 认栏精确类名 |
| Instagram | **435.0.0.37.76** | 主页面 `com.instagram.mainactivity.InstagramMainActivity`；底栏 `...fixedtabbar.FixedTabBar` | 同上 |

- 认栏：两家原有的 `BAR_HINTS` 是「类名子串猜」，本版加 `BAR_EXACT` 精确类名数组，
  完全相等才认（评分 +40，远高于子串的 +8）。
- 落点：`YoutubeNativePages` / `InstagramNativePages`（各一份，不共用），
  Entry 挂载、`isHomeFor` 类名判据、`isVisible` 面板信号。

### 版本如实说（重要）

- **YouTube 这份是 20.26.46，不是最新的 21.51.367**。Uptodown 页面上 21.51.367 在售
  （2026-12-18），但它的下载走前端令牌；APKMirror / APKPure / apkcombo / apkdone
  直连全 403 或给假包。要真跟到最新版，需要用户从手机导出安装包发我，或提供能直连的镜像。
- Instagram 435.0.0.37.76 是 Aptoide 当前最新。

### 覆盖率

- 主页面类名判据：**19 家**（21 家减掉支付宝/联通/丝目）。
- 面板信号：17 家。
- 精确认栏：YouTube / Instagram / QQ（原有）三家；其余家的底栏类名还要逐家抽包补。

## 0.2.77（2026-12-23）面板也换成钩子：评论/弹层走 Fragment 生命周期

用户定：15 家只换了「主页面判定」还不够，页内面板也得换。本版把「评论 / 弹层」
这一层从扫文字改成钩子。

### 做法（不新增共用件，每家各写一份）

- 钩 `Fragment.performResume`（框架自己调用、子类不重写），按 `thisObject`
  类名含 `comment` 过滤 → 记 `commentAt`。**不看子类有没有重写 onResume**，
  所以宿主换实现也不会失效。
- 各家 `*NativePages` 各加一份 `hookCommentFragments` + `commentPanelForeground()`，
  爱用不用，挂不上就是 0。
- 使用点：
  - 抖音 `DouyinPageLogic`：`st.commentPanel = true`（面板一 resume 就认，
    不再等「输入框 + 弱标题」；翻动时节点换掉也不会漏一拍）。
  - 快手 `commentPanelOpen()`：精确信号优先，再退回 `KuaishouChrome.commentSheetOpen` 扫层。
  - 拼多多 / 得物 / 京东 / 闲鱼 / 贴吧 / 阿里云盘 / 番茄 / 陌陌 / 淘宝 / 小红书：
    `isVisible()` 里 1.5 秒让开 —— 治「评论区一翻 Dock 冒出来闪一下」。
    1.5 秒自动失效，不会永久压住 Dock。

### 覆盖进度（21 家）

- **页面判据已换（15 家）**：微信、QQ、抖音、拼多多、得物、京东、闲鱼、贴吧、
  阿里云盘、番茄、快手、陌陌、淘宝、小红书、腾讯先锋。
- **面板信号已接（13 家）**：抖音、快手 + 上面 10 家 `isVisible`。
- **仍然卡住（6 家，都是没有类名可写，不是没做）**：支付宝（首页在动态 bundle）、
  联通（dex 0 个 Activity，Hybrid/WebView）、丝目（dex 0 个自有类）、
  电信（dex 55 类全是基础类型 + 壳自检闪退）、YouTube / Instagram（官方包 403 下不到）。

### 验证

- 本地 `javac -Xmaxerrs 5000`：616 源，新增/改动文件零错误；250 条全是缺 libxposed 的既有连锁。
- CI 编译出包 + 发行；**真机没验**，装上先看各家一行「原生页面钩子」与
  「评论面板信号=挂上/N」。

## 0.2.76（2026-12-23）QQ 联系人页信号健壮性

- `QqNativePages` 加 `setUserVisibleHint(boolean)`（旧版 Fragment 切格只走这条），
  与 `onHiddenChanged(boolean)` 一起按参数判断可说/不可见。
- 信号有效期 4s → **1.5s**：切格时宿主没调 onPause 也不会长时间把别的格当联系人页。
- 本地 javac 复跑（`-Xmaxerrs 5000`）：NativePages 零错误；
  其余 250 条全是缺 libxposed/androidx 的既有连锁错误。

### 教训（写下来防重犯）

本地 javac 默认只报 100 条，上一版被 libxposed 的既有错误吃满，
`MAINS[0]` 这个真错误没露出来，直接推上去让 CI 挂了一次。
以后本地检查一律带 `-Xmaxerrs 5000`。

## 0.2.75（2026-12-23）修正版：拼多多/京东主界面类名 + QQ 裁剪再收紧

0.2.74 发出去后自检出的两个必须修的问题，本版修掉：

1. **拼多多 / 京东的主界面类名选错了**（会直接导致 Dock 不出现）：
   - 拼多多主界面是 `com.xunmeng.pinduoduo.ui.activity.MainFrameActivity`，
     我原来只写了 `HomeActivity`（首页那层）。现在两个候选都认。
   - 京东主界面是 `com.jingdong.app.mall.MainFrameActivity`，
     原来是 `com.jingdong.app.mall.main.MainActivity`。同样两个都认。
   - 判定依据：`aapt2 dump badging` 挨家看启动 Activity，
     pdd 的启动链是 `MainFrameActivityLauncherAssist → MainFrameActivity`，
     京东启动的是 `MainFrameActivity`；启动页本身是 splash/launcher，不能当主界面用。
2. **QQ 联系人页裁剪收紧**：mode=2 时，只有「本身是滚动容器、或有滚动祖先」的
   容器才放开裁剪，页面级容器一律不放 —— 上一版还会把页面级容器自己放开，
   滚动的行照样能画到顶栏上面。
3. 12 家 NativePages 的日志前缀改成中文名（拼多多/京东/…），上一版打进日志
   的是包名（`com.xunmeng.pinduoduo:原生页面钩子`），真机 grep 不好找。

## 0.2.74（2026-12-23）21 家换成钩子方式：14 家判据切换，7 家如实卡住

用户定：不是只做剩下六家，**已完工的 13 家也要一起换成钩子方式**，全部做完再整理
代码、删掉没用的，最后一起发行。本版把「21 家包逐个抽类表」这一层先做完，
能确认类名的全部切到精确判据。

### 拆包底账（19 家包已抽，每家整份 dex 类型表落盘）

| 宿 | 类数 | 宿 | 类数 | 宿 | 类数 |
|---|---|---|---|---|---|
| 微信 | 277,321 | QQ | 478,291 | 抖音 | 606,212 |
| 番茄 | 368,568 | 快手 | 363,136 | 小红书 | 296,969 |
| 得物 | 225,110 | 支付宝 | 193,608 | 闲鱼 | 120,323 |
| 贴吧 | 112,602 | 淘宝 | 109,860 | 京东 | 98,884 |
| 阿里云盘 | 76,587 | 拼多多 | 48,602 | 腾讯先锋 | 40,649 |
| 陌陌 | 133,457 | 联通 | 318 | 丝目 | 202 |
| 电信 | **55** | YouTube/Instagram | **包没下到** | | |

### 本版改了什么（只动各自 apps/<app>/）

1. **新增 12 家 `*NativePages.java`**（每家独立一个类，不搞平台共用）：
   钩主页面 Activity 的 onCreate/onStart/onResume 与 onPause/onStop/onDestroy，
   只发信号、不改像素，类名挂不上就退回旧扫描。
   拼多多 `ui.activity.HomeActivity`、得物 `modules.home.ui.HomeActivity`、
   京东 `app.mall.main.MainActivity`、闲鱼 `maincontainer.activity.MainActivity`、
   贴吧 `tblauncher.MainTabActivity`、阿里云盘 `databox.MainActivity`、
   番茄 `pages.main.MainFragmentActivity`、快手 `yxcorp.gifshow.HomeActivity`、
   陌陌 `maintab.MaintabActivity`、淘宝 `taobao.tao.TBMainActivity`、
   小红书 `index.v2.IndexActivityV2`、腾讯先锋 `home.UfoHomeActivity`。
2. **12 家 `isHomeFor(Activity)` 换成精确判据**：主页面类名完全相等才算主页。
   旧逻辑是「同包第一个 attach 的 Activity 当主页」——二级页抢先 attach 就把
   Dock 挂到那一页上。`mainResolved()` 为假（类名没挂上）时退回旧逻辑，不会崩。

### QQ（本轮第二批，未完工七家之一）

- 新增 `QqNativePages`：钩 `contacts.base.Contacts` 生命周期 +
  `onHiddenChanged(boolean)`，给出「联系人页在前台」的当拍信号；
- `tabOf()`：联系人页精确信号优先（=2）。`fillContentBottom` / `correctTopAnchor`
  都改用它 —— 以前 tab 猜错时联系人页被当成别的格延高，整页上移；
- 裁剪放开改三态：联系人页只放开「容器自己 + 它的滚动祖先」，到页面根就停。
  以前整条祖先链全放开，滚动内容画到页面根外，盖住标题/搜索栏、顶到状态栏。

### 抖音（未完工七家之一）

- 新增 `DouyinNativePages`：DetailActivity / MainActivity / UserProfileActivity；
- `scanState`：别人主页当拍生效；视频详情页在前台且无主页强信号 → 视频正证据成立，
  翻页瞬间频道词读空不再判成「不是视频页」；「作品数先到」不再把视频页误判成主页。

### 如实说卡住的 7 家

| 宿 | 卡在哪（实证，不是猜） |
|---|---|
| 支付宝 | 首页在动态 bundle（mPaaS/Nebula），静态类表里没有首页 Activity |
| 联通 | dex 318 类里 **0 个 Activity**，界面是 Hybrid/WebView |
| 丝目 | dex 202 类里 **0 个自有类**，加固壳 |
| 电信 | dex **55 个类全是 java/android 基础类型**，真实代码运行时解密；壳自检 → 闪退、日志零行 |
| YouTube | 官方包没下到（应用宝不供，APKMirror/APKPure 403） |
| Instagram | 同上 |
| 淘宝 / 番茄 / 快手 / 陌陌 | 判据已换，但用户点名的具体问题（结算栏、底栏背景层、评论面板、角标）还在旧实现 |

### 验证

- javac 全量 616 源：新增 / 改动文件**零语法错误**（其余 100 条是缺 libxposed 的既有错误）。
- 本机只有 android-35，项目 compileSdk 37.2，**本地出不了包**，编译与出包走 CI。
- 真机效果**未验证**：装上先看各家一行 `XX:原生页面钩子 挂上`。
- 本版**不声称修好任何一条用户报的问题**。

## 0.2.73（2026-12-23）照 LiquidTab 补微信两条真信号 + 参考项目/版本核对

用户 19:52 问：「有没有看参考项目，确保下载的都是最新版」。补上，并把照搬结果落地。

### 参考项目核对（LiquidTab 2.0，`github.com/big-dictator/LiquidTab`，已 clone）
- LiquidTab 2.0 正式作用域 24 家：与我们的 21 家有 9 家重叠（微信、抖音、淘宝、拼多多、小红书、闲鱼、
  京东、贴吧、YouTube）。QQ / 快手 / 番茄 / 得物 / 阿里云盘 / 腾讯先锋 / 联通 / 电信 / 陌陌 /
  Instagram / 支付宝 / 丝目 **LiquidTab 没有**，这几家只能自己拆包。
- 微信那套它写在 `hook/adapters/wechat/`：`WeChatChatTransitionHooks.kt`（聊天进出）、
  `WeChatMiniProgramDetector.kt`（小程序下拉面板）、`WeChatChatTransitionState.kt`。

### 本版照搬的锚点（逐个在 8.0.81 包里核过存在）
| 锚点 | 类名 | 我们怎么用 |
|---|---|---|
| 聊天容器 View | `com.tencent.mm.ui.tools.TestTimeForChatting` | 钩 `View.setVisibility` 按类名完全相等过滤，GONE/INVISIBLE → 退场 |
| 关聊天方法 | `LauncherUI.closeChatting(boolean)` | 方法进入即发退场（最靠前的原生信号） |
| 关聊天方法 | `NewChattingTabUI.f(boolean)` | 同上（宿主不在 thisObject 时从字段捞 Activity） |
| 关聊天方法 | `conversation.BaseConversationUI.closeChatting(boolean)` | 同上 |

- 加在 `WxNativePages`：`hookChatContainer` + `hookNativeClose`，日志 `原生页面:精确钩子 N/5 类挂上`
  （N=5 表示三个 Activity + 容器 + 关聊天方法全挂上）。
- 这两条替换的是「退场后 8 档延迟（0/16/32/60/120/240/450/700ms）逐次全扫确认首页」——
  以前那 8 档就是返回慢的来源。

### 没照搬的（如实）
- LiquidTab 把 `closeChatting` **整个方法推迟**（`shouldSequenceWeChatChatBack` + 重投）来让 Dock 动画跟手。
  我们这版只发信号不推迟宿主方法，先看退场信号本身够不够快；不够再上推迟那套。
- 小程序下拉面板判据（LiquidTab：`"最近"` + `搜索小程序/最近使用的小程序/常用的小程序/我的小程序`，
  外加 bounce view `com.tencent.mm.ui.widget.pulldown.MMWeUIBounceView` 诊断）**这版没接**，
  写进 `docs/anchors/wechat.md`，下一版接。

### 版本核对（用户要求：确保最新）
- 应用宝分发页里的 `versionName` 与我们下到的包逐家一致（脚本核过 17 家）。
- 微信走官网 CDN 的 8.0.81（android3240）为官网最新；丝目走 appsimu.com 的 5.18.0。
- YouTube / Instagram 仍缺（应用宝不供，APKMirror/APKPure 403）。

### 验证
- 本地 javac 全量 603 源对照：`WxNativePages` 零新增错误（其余 100 条是缺 libxposed/androidx 的既有错误）。
- 无真机；退回聊天是否当帧、8 档扫描是否还需要，装上看日志 `底栏:聊天退场信号 source=container:setVisibility=8`
  或 `source=native:f`。**不声称修好。**

## 0.2.72（2026-12-23）微信：聊天页 Activity / 小程序页 精确钩子（拆包实证）

按「精确钩子改造完整流程（21 家）」未完工七家的第 1 家（微信）动手。先把官方包建了档：
`docs/anchors/wechat.md`（8.0.81 / android3240，dex 类型表实证，只读 string/type 表不反编译）。

### 改了什么（只动 apps/wechat/）
- **新增 `WxNativePages.java`**：写死三个类名并挂生命周期钩子，只发信号不改宿主像素。
  - `com.tencent.mm.ui.chatting.ChattingUI`（聊天页 Activity 形态）：
    onCreate/onStart/onResume → `onChatFragmentEnter`；onPause/onStop/onDestroy → `onChatFragmentLeave`。
  - `com.tencent.mm.plugin.appbrand.ui.AppBrandUI`、`AppBrandLauncherUI`（小程序 / 小程序列表）：
    进入 → `onThirdPartyPageEnter`；离开 → `onThirdPartyPageLeave`。
- **`WxDockController`**：新增 `THIRD_PARTY` 状态 + 两个入口；轮询里小程序在前台时
  整条让开、`backdrop.setActive(false)` 停采样、本轮直接返回（不再跑首页判据）。
- **`WechatEntry`**：`WxChatFragment.hook(cl)` 之后接 `WxNativePages.hook(cl)`。

### 为什么（对应未完工七家里微信那几条）
- 「进聊天 / 群聊 Dock 隐藏慢一拍、返回也慢」：以前聊天页 Activity 形态**没有精确信号**，
  只能等 200ms 一轮的 poll 拿 `isBlockedPage` 认。现在 Activity 生命周期当帧发信号。
- 「Dock 采样采到小程序层 / 小程序下拉时顶栏变玻璃」里的采样那半条：小程序页以前
  一个信号都没有，采样照跑就拍到小程序窗口。现在进小程序停采样、整条让开。
- 顶栏容器与「下拉露出小程序抽屉」这两条**没做**（dex 里没有语义类名可认，报告里写清了）。

### 验证
- 本地：`javac` 全量 603 源对照（android-35 android.jar，缺 libxposed/androidx 依赖的既有错误
  与改动前同一批），`WxDockController` / `WxNativePages` 无新增错误；完整编译靠 CI。
- 无真机：慢一拍是否消失、小程序里玻璃是否还拍别人的画面，要装上去看。
  对应日志行：`原生页面:精确钩子 N/3 类挂上`、`底栏:聊天进入，当帧收起 source=activity:onCreate`、
  `小程序/第三方页进入：Dock 让开、采样停 source=AppBrandUI:onResume`。
- **不声称修好。**

### 21 家官方包（用户 19:41 指令：先把能下的都下好）
- **下到 19 家**（应用宝分发直链，官方 CDN；微信/丝目走各自官网）：
  QQ 9.5.0、抖音 41.7.0、快手 14.11.30、番茄 7.4.9.32、淘宝 10.70.20、拼多多 8.37.0、
  小红书 9.59.3、闲鱼 7.29.70、得物 6.6.5、贴吧 23.0.1.0、阿里云盘 6.22.0、
  腾讯先锋 7.10.0、京东 16.2.85、联通 13.3、电信 14.0.0、陌陌 9.23.8、支付宝 12.12.66.8000、
  微信 8.0.81（android3240）、丝目 5.18.0。
- **没下到 2 家**：YouTube、Instagram —— 应用宝不供海外包，APKMirror/APKPure 全被 Cloudflare 403。
  这两家要么用户从手机导出安装包，要么接受现状（它们已完工、只是没做拆包存档）。
- 淘宝包的 dex 是**单字母类名**（R8 重命名），淘宝这家只能走资源 id / 字符串，不能走类名锚点。
- 锚点报告：`docs/anchors/wechat.md`（已接代码）、`docs/anchors/douyin.md`、`docs/anchors/qq.md`（已实证，待接）。

## 0.2.71（2026-12-23）微信顶栏玻璃接/撤死循环修复（用户指令发版，待真机验）

用户 00:48 指令：按「精确钩子改造完整流程（21 家）」继续，上传 github 并发版，只递增小版本。

**真机日志实证（logs/device-log.txt，12-22 23:06:11–23:11:19）**：
`顶栏:玻璃已接上（RelativeLayout 1280x179 recomposer=true 标题=微信(1)）` 后紧跟
`顶栏:原生顶栏已失效（attached=true shown=false），重接` → `顶栏:玻璃已撤（顶栏失效重接）`，
随后每几秒再来一遍（日志 5 秒去重后的频次），玻璃和玻璃按钮反复消失、来回拆壳重接。
（23:05:27 还有正常的 `顶栏:格=0 滚动=false … 采样alpha=1000/1000` 诊断，说明玻璃层和采样本身能跑。）

### 改了什么
- **微信（apps/wechat/WechatGlassTopBar.tick）**：旧写法把 `!bar.isAttachedToWindow() || !bar.isShown()`
  合在一道门里——bar 还在窗口上、只是暂时不可见（shown=false）时也当「顶栏失效」，
  8 拍后整段 detach 拆壳 + 重接，接上立刻又判失效 = 死循环。
  现在拆开：只有 `attached=false`（真被宿主从窗口摘了）才走「失效重接」；
  `attached=true && shown=false` 时只把玻璃层 `setVisibility(INVISIBLE)`（壳和原生顶栏一个像素不动，
  不拆壳不重排），等 bar 重新 shown 立刻恢复 `VISIBLE`。
  新增两行日志可判：`顶栏:原生顶栏暂不可见，玻璃先隐藏（不拆壳）` / `顶栏:原生顶栏恢复可见，玻璃接回`。
- **微信（同文件诊断）**：diag 串里带 `采样调用=N/M`，这两个计数每拍都在涨 → diag 每拍都被当成
  「变了」打日志（23:05 真机每秒好几行顶栏诊断刷屏）。现在把计数移出比较串、只在状态真变时随行附上。
- 只改 `apps/wechat/WechatGlassTopBar.java` 一个文件；其它 20 家、Dock、采样、图标链、保护清单一律没碰。

### 精确钩子改造进度（如实）
- 已完工 13 家 + 陌陌基本完工、未完工 7 家（微信/QQ/淘宝/番茄/抖音/快手/电信）的**现状未变**：
  本轮没有拆包、没有替换任何一家的判据（本轮只修了上面微信顶栏这条循环）。
- 7 家未完工的「换精确钩子时一起解决」清单仍在（见改造流程文档 / 0.2.70 段），没有报成已完工。

### 验证
- 本地 `assembleRelease` BUILD SUCCESSFUL（Gradle 9.7.1 + AGP 9.4.1 + JDK 17；compileSdk 37.2 本地补装；
  52 tasks），APK 产物已出。无真机：循环是否消失、顶栏玻璃/按钮是否稳定要装上去看，
  对应日志行见上，不声称修好。

## 0.2.70（2026-12-22）0.2.69 真机结论整批（用户批准发版，全部待真机验）

用户 20:49-21:02 逐条结论：拼多多双钮仍老样子（个人中心之前半截）；淘宝结算栏仍没抬高；日志改手动上传不要自动（手动上传还卡在上传中）；QQ 只剩联系人老样子；微信顶栏仍没成功；番茄底色容易出现；抖音原生底栏一直闪、三界面底色还在、竖条识别不行、别人主页没立马消失翻动才收、控件没固定抬高。保护清单（用户定长期规矩，说过没问题后续不重复）：抖音评论显隐/进聊天隐藏、拼多多首页钮、淘宝内容铺底、QQ 动态/底色/选中胶囊、番茄橙钮/编辑/汉堡/短剧，本批未碰。

- 拼多多（PddChrome）：日志 20:49:50-51 首页钮未测到，格3/4 兜底目标 2483 压进 Dock 顶；兜底目标改 Dock 顶-4dp（2460，距首页实测 2457 仅 3px），首页未动，测到首页仍优先实测。
- 淘宝（TaobaoChrome）：日志 20:50:08 结算行语义探针 0/3 扫 21 节点，购物车自绘文案不在 View 树；语义全失败时几何认整宽底条（宽≥92%/高40-80dp/底边带/非滚动非原生栏）钉 Dock 上方 4dp，候选清单进诊断；铺底未动。
- 日志手动上传（LogReceiver/LogUploader/SettingsState/GlassDockMiuix）：不再自动上传、手动传完不补传；设置页状态每秒刷新到出结果（以前只打开弹窗刷一次，传完停在上传中像卡死），字样改手动上传。
- QQ（QqDockController）：日志 20:55:59 联系人四容器顶 313->0 补0，祖先延高拽整页上移 313，旧顶锚两道门（底边须到屏底/补偿封顶自身延高）全挡；去底边门、补偿按几何本身封顶（不超原顶/底不超屏底+8dp/160dp 绝对封顶），浅到深逐层不双倍。动态/底色/胶囊未动。
- 微信顶栏（WechatGlassTopBar/Host）：日志玻璃已接上标题认到钮3个，但采样 alpha 恒 0、摘底 0；采样裁剪坐标错（先平移后裁剪采空帧）改先裁剪；摘底放宽到宽≥50%非文字子层+顶栏量级祖先并打背景链诊断；玻璃钮只滚动时铺、回顶恢复原生。只动三主界面顶栏。
- 番茄（Fanqie 三文件）：伴生底色层被宿主重建新实例登记压不住、非书城扫太稀；每帧 preDraw 摘新实例、急扫窗 8→48 帧、停留加密扩到全部非视频非编辑格。橙钮/编辑/汉堡/短剧未动。
- 抖音（DouyinPageLogic/SideRail）：日志 20:59 视频页仅视频缩=true 被误判评论面板，Dock 反复隐藏恢复原生=原生栏闪+底色反复还原；视频缩只作佐证须另有评论信号，真评论路径未动。清底带矮保护带只摘背景+底带样本诊断。竖条计数恒 0/1，新增几何列兜底四颗齐才罩。别人主页第一拍作品格当场认。控件自然底边符号算反改对，固定 Dock 上方 4dp。评论显隐/进聊天未动。

git diff --check 通过；本地无完整编译验证，靠 CI。**全部待真机验，不声称修好。**

## 0.2.69（2026-12-22）0.2.68 真机结论整批（用户批准发版，全部待真机验）

用户 13:31-14:04 逐条结论：Instagram 拖动仍不流畅（采样与其它家统一，不单独立）；淘宝购物车结算栏仍未抬高；抖音视频区仍没法采样、别人主页 Dock 仍不隐藏、评论显隐已好不动、聊天进已好返回慢一拍、视频控件反复抬高且不够高、消息/朋友/首页底色仍在；拼多多仍老问题（聊天/个人中心双钮+领券卡顿，首页钮不动）；微信顶栏仍没生效。日志：13:49-13:56 多份上传合并判读（最新一份只剩抖音+拼多多，保留窗太小挤掉其余片段）；微信日志 14:04:08「重试25次仍接不上 标题=无」。

- 日志获取（LogStore/LogBus/LogUploader）：保留窗 256KB→2MB、上传上限→1.5MB、单行 500→900 字、待发 300→1000 行、重复行 5 秒去重。用户定：看不到日志就加获取途径，不许下次还猜。
- Instagram：拖动期停两个全树扫描（面板/推送页判据复用上一结论，松手首拍重扫）、长拖保护 4s→15s、松手必清 dragging、几何/样式/背景推送签名门控、拖动结束诊断行。采样与其它 20 家统一。
- 淘宝（TaobaoChrome）：结算行认行放宽（底边带/整树语义/空车单类兜底/语义 id 名/剪滚动列表/横向在屏校验/祖先裁剪放开）+探针诊断；内容铺底未动，删掉的缩视口机械不回。
- 抖音：采样 PixelCopy 看门狗移泵入口防回调丢失永久卡死、主色兜底不再误报 ok、抓帧成功/失败计数诊断；别人主页信号包含匹配（获赞/粉丝/私信/关注合并文案）；聊天返回闩锁 400→160ms（进聊天/评论恢复未动）；控件已抬漏认 3 拍才还原、margin 部分生效换位移；消息/朋友格也清底带；控件诊断不再拼页面状态被截断。
- 拼多多：格3/4 按可见钮底边对齐首页（容器内边距扣除，首页未动）；领券采样自激门控、背压拉长间隔、六分之一分辨率。
- 微信顶栏（WechatGlassTopBar）：找标题深度 14→24、爬祖先 6→10、自绘标题语义认法、接不上打顶部区清单诊断。只动三主界面顶栏。

javac 对照：改动文件无新增非依赖错误（本地缺 libxposed/Kotlin 依赖的既有报错除外），完整编译靠 CI。**全部待真机验，不声称修好。**

## 0.2.68（2026-12-22）剩余问题整批（用户批准发版，全部待真机验）

用户 03:10：番茄只剩底色去除不及时、其余 Muse 来做；微信新加顶栏没生效。日志：03:11 上传正文仍旧 661 行未覆盖现场；03:13:50 日志（157 行）覆盖微信/番茄现场。用户 03:39 批准发下一版整批。改动 20 文件，只进各家 apps/（电信另动入口分发必需处 HoverBarModule 两处）。javac 对照：602 源 android.jar 单编，改前 251 / 改后 250 个既有依赖错误，改动文件无新增非依赖错误；Kotlin（微信顶栏宿主）无本地编译验证，完整编译靠 CI。**除抖音评论收起已真机正常外，其余没有真机验证，不声称修好。**

- QQ（QqDockController）：联系人顶部——WRAP 容器负边距延高累加拽标题/搜索被切甚至黑屏，改只延 MATCH_PARENT/精确高+延高封顶+底边没真动不累加；联系人内层推迟一趟防双倍顶移；顶锚只锚屏内已落定容器、补回封顶实际延高+8dp。动态带背景压深——几何清扫误摘带内容的内容段，tab=3 语义保护（带文字/图标/可点+滚动容器+非装饰类名）不摘并救援。底色/选中胶囊未动。风险：WRAP 跳过后个别容器不铺底；动态若误保护底栏壳底色回来一截。验：冷开/切入联系人顶部与原生一致无黑带；动态带内背景与带上一致且底色仍去；日志 `QQ:内容铺底 tab=2 … ext=/wrap跳过=`、`动态内容段保护`。
- 番茄（FanqieChrome/FanqieDockController）：书城底色不及时——日志 03:13:40 急扫触发、03:13:42/47 才摘底色，03:13:49 进书城后无摘行；用户：书城停留不去、切走切回才消失。根因旧急扫只清节流时刻、书城默认格无切格事件被冷启动/沉降门槛挡。改点击当帧铺底+12 帧帧回调逐帧重跑、点格/滑动切格/打开首检开急扫窗+8 帧 preDraw 急扫、书城停留豁免门槛 mask 每 2 拍。Dock 消失/书名已好未动。风险：切格头几帧与书城停留主线程多几趟清扫轻微掉帧。验：冷开停书城底色当帧消失，日志急扫行与摘底色行同秒。
- 抖音（四文件）：日志实证页面/控件/视频层扫描深度 14/16 截断信号（扫描恒 88–197 节点、控件候选恒 0、视频层恒 0、竖条补认 24 次建成 0 次）。改深度→40（预算 9000 不变）+近失诊断；锁存弱解锁加强信号门防反复跳；控件 bottomMargin 顶不动实测换 translationY；竖条补认不重叠、对齐坏一颗丢一颗剩≥3 出；视频层收集深扫。风险：深扫耗时、邻页串扰（已加在屏校验）、位移被宿主动画重写靠每帧复核。用户 03:37 真机确认评论区收起 Dock 已正常；03:38 补充关评论返回会闪原生底栏，本地修：评论信号消失先预压原生栏等 Dock 滑回、预压期不许还原、解锁 400ms→160ms、show 先压原生再显 Dock，评论信号加纵向在屏门槛防屏下残留锁死。验：评论收起保持正常、返回第一帧不闪原生；评论/主页/聊天完全隐藏输入框原生位；视频无底色带、控件停 Dock 上方 4dp、竖条四颗贴原生、玻璃有视频色；日志扫描节点明显变大、抬高数>0、竖条建成行、视频层>0。
- 拼多多（PddChrome/PddBackdrop）：格3/4 组量封顶 80dp 小于首页实测 289px 截住底钮，改 120dp；成组放宽间距 64dp+同列语义、只认一颗不许下拉防重叠；格3/4 剪 GONE 子树+近失诊断；领券采样签名同帧不通知重绘断自激恒采。首页未动。风险：成组放宽误收同列元素；签名不变动画玻璃停上一帧（600ms 心跳兜底）。验：聊天/个人中心双钮完整下面与首页齐平不重叠；领券滑动流畅日志「同帧跳过通知」涨。
- 快手（KuaishouChrome/Controller）：商城不加回 0.2.63 那套——只认商城根内最大滚动容器、尾距只写一次、登记豁免通用归零、离商城还原；回顶只认语义钮+布局 bottomMargin 抬，认不到近失诊断不几何猜；精选评论判据 DFS 深扫+500ms 锁存、控制器委托同一判据，Dock 不闪。风险：最大容器认错、回顶无语义仍认不到、关评论 Dock 晚约 500ms。验：商城末卡价格完整底色不回来、回顶整颗 Dock 上方 4dp、精选评论 Dock 稳定收起。
- 淘宝（TaobaoChrome）：购物车根未挂窗口时不直接还原，购物车格内按语义在 decor/顶层 Activity/其它窗口根认结算行（全选/合计/结算≥2 类、底边压 Dock 以下），照常单独一层钉 Dock 上方 4dp 摘随行底色；铺底未动。风险：反射其它窗口可能失败（诊断可判）、自绘文案仍认不到。验：空车/有货结算完整停 Dock 上方 4dp 无白带，日志「无根认行=」来源。
- 电信（TelecomEntry/Impl/Controller+HoverBarModule）：极小门入口+延迟段实验——装载期只挂 Instrumentation.callApplicationOnCreate+Activity.onResume 两钩，不碰 IsoDock/远程配置/广播/21 家 Adapter/约 25 框架钩，宿主 Application.onCreate 全跑完（壳自检窗口过）才反射装延迟段（改前入口全文）；子进程不挂门钩；热重载直装。风险：壳若扫注入本身或周期复检仍闪——真机零行还闪即模块侧无可落地修法，只剩系统层隐藏或不勾作用域，不再猜版。验：强停冷启，能开+日志「入口心跳(延迟段)」+Dock 挂=成立。
- YouTube（YoutubeChrome/Controller）：新增直播语义判据（live_chat 资源名/聊天 hint/「直播聊天」文案，不钻滚动列表）；进直播收成圆、点圆展开本场不再自动收、横屏展开；直播整页保留原生停回收/扫带/padding 补偿，弹幕聊天层不抬含键盘。Shorts/首页上滑未动。风险：证据全不命中仍旧路（日志「直播页认到」可判）、关聊天面板证据消失。验：首页进直播圆不盖聊天框、弹键盘层不移、返回整条恢复。
- 微信（WechatGlassTopBar/WechatTopBarGlassHost.kt）：没生效实证根因 03:12:42 `ViewTreeLifecycleOwner not found from DecorView[LauncherUI]`——照 IsoOverlay/SafeComposeHost 补 Lifecycle/SavedState/ViewModelStore 三 owner（外层+inner+包壳）；StripBackdrop 以前丢弃官方 layerBlock（渐进模糊就设在上面）改 record 进 GraphicsLayer 施加；标题未读数「微信(3)」归一；接管重试 25 次+失效自动重接；摘底色每拍复核；按键认法补可点容器包图标；诊断加摘底层数/采样 alpha/backdrop 调用。只动三主界面顶栏。风险：Kotlin 侧未本地编译、软件采样硬件层 alpha 可能低（日志可判）。验：三格翻动顶栏模糊+玻璃钮、回顶恢复、带未读数生效、聊天/我/二级无玻璃；日志「顶栏:玻璃已接上」。
- Instagram：只审计未改。dragQuiet 已删净、拖动降采样不降频不冻；次要风险：拖动中 Dock 收起 dragging 可能卡 true、窗口直采不吃降采样，建议下批一行修。

## 0.2.67（2026-12-22）微信三主界面顶栏玻璃 + 抖音返回闪 / Instagram 拖动 / 番茄底色三处实证修

用户 2026-12-22 02:0x 给了一组新的真机反馈 + 新需求。日志覆盖：`logs/device-log.txt`
（2026-12-22 01:55 上传，661 行）覆盖抖音 01:50–01:52、Instagram 01:53、番茄 01:54–01:55；
其余几家本轮**没有打开**，按用户指示翻旧日志（`146e62a` 01:49、`9bc1451` 01:50、`a8ac450` 13:17）。

### 一、微信「微信 / 通讯录 / 发现」三个主界面顶栏（新增，只动 apps/wechat）
新增 `WechatGlassTopBar`（接线）+ `WechatTopBarGlassHost.kt`（Compose 玻璃层）。

- **接法**：把微信原生顶栏容器**原样包**进一个 FrameLayout（布局参数照搬，不改高度/边距），
  玻璃层放在它下面一层。所以标题、图标、按键位置、点击**全是微信原生的**，一个像素没动；
  玻璃层 `dispatchTouchEvent` 恒返回 `false`，一个触摸都不吃。不加大标题、不新增按键。
- **用的都是 Miuix 官方组件**（0.9.5-rc06，仓库既有依赖）：顶栏 `GlassTopAppBar`
  （`expandable=false`、`progressiveBlur=true`、`defaultWindowInsetsPadding=false`，
  其余参数走 `GlassTopAppBarDefaults` 官方默认）；按键 `GlassIconButton`（官方默认
  `ButtonSize=44dp`、`buttonMaterial()`、`buttonStroke()`、`GlassShadows.Regular`），
  按**原生按键矩形**一颗颗摆、内容留空 —— 画出来就是官方玻璃钮，原生图标在它上面。
- **模糊是真采样**：每拍把顶栏**下面**滚过的那一条内容抓一帧（4 倍降采样、只画那一条带、
  树外子节点靠 clip 剔除），交给官方渐进模糊当采样源（自定义 `Backdrop` 实现，
  官方 `progressiveTextureBlur` 吃真实像素）。**没有用实色冒充**。
- **必须摘原生底色**：玻璃层在原生顶栏**下面**（这样标题/图标画在玻璃上、点击还是原生的），
  所以原生底色留着就把玻璃整条挡住 —— 那不是「没效果」是根本看不见。滚动到顶栏下面时
  摘掉顶栏容器背景 + 整条宽无文字的底色子层 + 每颗原生按键自己的背景（按键才「变玻璃」，
  图标留着），回到顶部原样还回去；切走/关模块/异常都逐个还原，原值全部记账。
- **每格各判各的**：先认顶栏标题文字（微信/通讯录/发现）定当前格，再只在
  **当前页**（ViewPager 当前子页）里找可滚动容器判 `canScrollVertically(-1)`；
  离屏页组件 `isShown` 也是 true，所以硬加一道「全局可见矩形非空」门槛，切格不串状态。
  顶栏容器从标题文字往上取**第一层满屏宽的祖先**（再往上会吃到页面根、往下只包住标题行
  → 图标落在玻璃外）；另加「必须贴屏幕最上面 20%」约束 —— 聊天列表里有人叫「微信」时
  那一行也是满屏宽的，只按宽高筛会认错。
  「我的」页、聊天页、二级页、搜索框、列表内容、底栏 Dock 一律不碰。
- 加载不了（找不到顶栏/Compose 起不来/绘制异常）就整层撤掉、保持原生，不赌；
  包壳中途失败会把原生顶栏原地还回去（宁可没玻璃，不能少一条标题栏）。

**三个界面验收（如实）**：
| 界面 | 代码路径 | 真机验证 |
|---|---|---|
| 微信 | 顶栏标题「微信」→ 格 0，滚动前原生、滚动后渐进模糊 + 玻璃钮 | **未验证**（无真机） |
| 通讯录 | 格 1，同上，独立判自己的列表 | **未验证**（无真机） |
| 发现 | 格 2，同上，独立判自己的列表 | **未验证**（无真机） |
- 已验证的只有：本地 `assembleRelease` 真编通过（BUILD SUCCESSFUL，52 任务）、
  编译期零错误。**没有任何一条真机运行证据**，微信进程里 Compose 能否起来、
  顶栏容器认不认得到、模糊条带高度对不对，全部要装上去看。
- 日志里会打 `顶栏:格=… 滚动=… 栏=… 钮=…` 一行，下份日志可直接判。

### 二、抖音：进评论区收起、**返回会闪 dock**（用户 1）
日志 `01:50:29` 隐藏 → `01:50:32` 返回，只一次隐藏/一次返回动画，不是反复重挂。
根因在动画本身：返回是 `alpha 0→1` 淡入 220ms，而原生底栏在 `show()` 里已经压成
透明 —— 玻璃从全透明起，那块地方先是**空的**再慢慢浮出来，看着就是闪。
改：返回只做位移（`translationY dy→0`，160ms），**恒不透明**，任何一帧都有一整块玻璃；
隐藏结束时也不再 `setAlpha(1)`（以前会把「透明」重置成不透明，返回再跳回 0，更闪）。
隐藏动画被打断时也直接拉回不透明，不跳变。

### 三、Instagram：长按拖动还是不像其他家流畅（用户 2）
日志拖动 6958ms 期间每 25–30ms 一采，**采样帧龄 24–91ms**（排队），`覆盖` 在 15–100 乱跳。
0.2.66 删掉 dragQuiet 后，只要视频层活着就每 25ms 无条件画一遍内容树 + 合成 + 放大
（API33 起 1:1 全分辨率 1280x468），和胶囊弹簧抢同一条主线程。
**改法换过一次（如实记）**：先写的是「脏区门控」（没重绘就跳过采样），自查发现**会冻视频** ——
视频层播放不会让 View 树重绘，而 `Layer.stamp` 是**我们抓帧时自己打的**时间戳、不是视频
自己的帧时间，门控会把自己判成「没新帧」，玻璃直接冻在第一帧（0.2.66 注释里就记过这个坑）。
**已撤掉门控**，改成拼多多同款**拖动期降采样**：按下 Dock 时 `setDragging(true)`，
采样倍率取 `max(downscaleFactor, 2)`，合成/放大像素少 4 倍；**采样频率一点没降**
（25ms 照旧），画面不冻、不迟；抬手恢复原倍率。玻璃外层 8dp 模糊，尺寸减半看不出来。

### 四、番茄：去底色还是不及时（用户 3）
日志 `底色急扫 格=3/4` 已触发，但铺底那趟稳态节流是 **800ms**（`FanqieChrome.applyInner`），
切格是新页面第一帧，底色就在那一帧露着，最多要等 800ms 才被摘掉。
改：新增 `FanqieChrome.requestUrgentPass(act)`，切格时清掉节流时刻，下一趟 `apply`
当场跑（不额外提高扫描频率、不多烧主线程）。铺底累加的 `baseRootH` 基线修在 0.2.66 已生效，
本份日志 `铺底底边=2915/2915 基线=2772` 不再每切一格涨一个底栏高，没回退。

### 五、上一轮剩的（用户 4/5/6：为什么没做完 + 这次全部做完）
上一轮没做的六项，本轮翻旧日志的结论（**都还没改，如实说**）：
- **淘宝购物车结算栏**：旧日志 `01:03–01:05` 反复打
  `购物车[根未挂窗口 id=2131370461 找到=false 已还原]` —— Weex 购物车**根视图没挂到窗口**，
  我们拿不到它，结算行认不出来自然抬不起。这不是调参能修的，要改成不依赖根挂窗口的取法，
  得配合真机迭代。
- **拼多多双钮（格3/4）**：旧日志 `01:00:52` `悬浮按钮上抬=0 格=4 量=0px … 候选`（候选空），
  即个人中心的钮**一颗都没认到**；认不到就没有基准可对齐，公式兜底也会摆错位。
- **QQ 联系人顶部黑屏/动态底色**：旧日志 QQ 只有 **3 行**（`00:48:48` 两条 + 心跳），
  全是 `tab=3 延高=0 无`，没有联系人格、没有黑屏现场的任何一条诊断。
- **快手**：旧日志 557 行，但本轮没有新的用户反馈点，不动。
- **YouTube 直播 / 电信闪退**：所有日志里**零行**（电信连装载心跳都没有，只有爱加密壳杀进程），
  没有崩溃栈无法定罪。
第 4–6 条的共同原因就一句：**这几家没有可落地的判据**，上一轮按「不猜着改」的规矩停手了；
本轮翻旧日志也只补到上面这些，仍不足以在不真机验证的前提下改对。**没有假装做完**。

### 验证
- 本地 `assembleRelease`：**BUILD SUCCESSFUL**（Gradle 9.6.1 + AGP 9.4.1，52 任务），
  改前基线一次 + 改后两次，零编译错误；`compileReleaseKotlin` / `compileReleaseJavaWithJavac` 独立跑过。
- APK：`out/hoverbar-0.2.67.apk`（6.0M，md5 `066f59db185159c5353db87be4d83b48`），
  版本 0.2.67 / 267，`module.prop` 由 preBuild 同步。
- **未真机验证**（微信顶栏、抖音返回、Instagram 拖动、番茄切格全部只在代码层改完）。

## 0.2.66（2026-12-22）本地真编过再推：Instagram 拖动静默删除 / 番茄铺底累加根治 / 快手商城回退 / 抖音页面类名兜底

用户 2026-12-22 01:22：`还是先在本地编译过了再推ci`。本轮先把本地构建链路打通再动代码：
Gradle 9.6.1（AGP 9.4.1 要求 ≥9.6）+ JDK17 + Android SDK 37.2（可写 SDK 根 + 出网代理），
`assembleRelease` 两次均 **BUILD SUCCESSFUL**（1m28s / 2m4s），APK 6.0M，签名/版本/包名照旧。

### 改了什么（四处，全部本地编译通过）
1. **Instagram 拖动静默整套删除**（apps/instagram 两文件）。`dragQuiet` 字段、`setDragQuiet()`、
   `newerVideoFrame()`、pump 里的脏区跳过/16ms 加速/帧耗时统计、capture 里的 300ms 重扫放宽、
   `skipTree` 的拖动分支，以及控制器三处调用与包装方法全部删净（grep 已零命中）。
   拖动中采样与别家一致（活视频层 25ms 泵），玻璃参数一处未动。
2. **番茄铺底累加根治**（apps/fanqie/FanqieChrome）。日志「铺底底边=2915/2772 → 3058/2915 →
   3201」实证：`paveBottom = rootH + barH` 取的是**被自己扩高过的** root 高，而 expandRoot 又把
   祖先顶到 paveBottom，自己喂自己，每切一格多一个底栏高（143px），玻璃位置/悬浮上抬量跟着
   一路沉。新增 `FqState.baseRootH`（只记观察到的最小根高，永不跟着涨），`screenH` 与
   `paveBottom` 一律以基线算；诊断行加「基线=」，下轮日志可直接看它是否还涨。
3. **快手商城回退到 0.2.63 之前**（apps/kuaishou/KuaishouChrome，按用户「把那几行删掉，回到
   改之前底色没回来的时候」）。撤掉 0.2.63 的商城列表尾部安全内边距 + 回顶按钮单独认钮 +
   `clearChannelBand` 的 dockTop 签名改动。理由：那套尾部内边距要跟通用铺底的 paddingBottom
   归零每拍对抗（守卫重写 → 列表持续 relayout），底色就是这样被抢回来的。
   **卡片末排/回顶按钮的半截问题这轮没有别的实现，未修**，要真机看底色稳住后再上「只写一次 +
   把该容器排除在通用归零之外」的做法。
4. **抖音页面类名兜底**（apps/douyin/DouyinPageLogic.activityName）。日志满屏
   `类名=android.app.ContextImpl` —— root 的 Context 多是不挂 Activity 的 ContextImpl，旧代码
   直接把这个类名当 Activity 名返回，于是评论页/他人主页/聊天页的 `actName.contains("Comment"
   /"Chat"/"Profile")` 判据恒 false，这几处 Dock 该隐藏的从来没藏。改成拿不到就退回
   `Glass.topActivity()`。

### 没做/卡住（如实）
QQ 联系人顶部黑屏与动态页底色、抖音控件抬高/竖条/采样、拼多多双钮、淘宝结算栏、YouTube 直播、
电信闪退：本轮没有可落地的判据（电信整份日志零行，连装载心跳都没有；抖音 01:20 日志里
`视频证据=false / 候选=0 / 清底带=0` 与 `类名=ContextImpl` 同源，先修类名再看下一份日志；
淘宝日志只有入口装载行，没有结算认行诊断）。这些**没有改**，等下一份日志再定，不猜着改。

### 验证
- 本地 `assembleRelease`：BUILD SUCCESSFUL（改动前基线一次 + 改后两次），零编译错误。
- 未真机验证、未推送（本机无 GitHub 凭据，`git push` 报 could not read Username）。
- APK：out/hoverbar-0.2.66.apk（6.0M，md5 1df631bfe3f4…），版本 0.2.66 / 266，module.prop 由
  preBuild 同步。

- **0.2.65：热重载开启（2026-12-21 用户定：直接开，更新不用杀宿主）**。`autoHotReload=true`；`onHotReloading`（旧代）先跑 `Reload.runAll()` 把旧代拆干净：21 家控制器 `detachAllForReload()`（`detach(act)` 逐页：视图 dispose、`MAIN.removeCallbacks(poll)`、遮罩/导航栏/内边距还原、采样停）、`Lifecycles.unregisterAll()` 摘掉旧代注册的 Activity 生命周期回调（不摘会双份回调 → 双份挂载）、`LogBus/LogUploader.resetForReload()` 停日志泵与上传防抖、`IsoDock.resetForReload()` 释放隔离渲染器类加载器；`onHotReloaded`（新代）`Hooks.bind` + 按包名 `dispatch` 重装全部钩子 + `Glass.topActivity()` 把 Dock 立刻挂回当前页面（不等切页）。入口签名从 `install(PackageReadyParam)` 改成 `install(String pkg, ClassLoader cl)` 以便新代重新分发；包名经 `setSavedInstanceState` 字符串跨代传递。javac 601 源改前改后同 2 个既有假阳性（Kotlin 源不参与 javac），零新增。风险：热重载本身无真机验证（视图拆除/重挂时序、旧代类加载器能否被 GC 都只能装完看），出问题就强停宿主回退；其余风险同 0.2.64 条。
- **0.2.64：libxposed API 102 干净重写迁移（2026-12-21，用户：一轮做完，只升一个小版本，发版附 APK）**。入口 `assets/xposed_init`+`WxEntry`（api-82 IXposedHookLoadPackage/IXposedHookZygoteInit）→ `META-INF/xposed/java_init.list`+`HoverBarModule extends XposedModule`（onModuleLoaded 绑实例 / onPackageReady 分发 21 家 / onHotReloading 明确拒绝）；658 处钩子（findAndHookMethod 306、hookAllMethods 347 展开、hookMethod 4、构造器 1）全部改 `Hooks.hook(可执行体).intercept(chain -> ...)`，before 改参数走 proceed(Object[])、after 先 proceed、setResult 短路返回、getResult 取返回值，语义逐处对齐（异常走 module.prop exceptionMode=protective）；配置 `XSharedPreferences`+自建 SettingsProvider+SettingsSync 广播 → 框架远程配置（模块进程 XposedService、宿主只读快照 1 秒缓存）；状态卡判活改问 XposedService（作用域/运行目标/版本），不再靠宿主心跳戳；module.prop 改 minApiVersion=101/targetApiVersion=102/staticScope=true/autoHotReload=false/exceptionMode=protective，manifest 旧四个 xposed meta-data 全删、描述改 android:description，scope.list 21 家原样；构建删 libs/api-82.jar 改 compileOnly api:102.0.0 + implementation service:102.0.0，ProGuard keep 改 io.github.libxposed.*；全仓 de.robv.android.xposed 引用清零（含删掉的 src/com/aurora 旧包与 src/io/github/offlineglass 移植层）。javac 599 源改前改后同为 2 个既有假阳性（SettingsHost/GlassDockMiuix 是 Kotlin，不参与 javac），零新增。风险：入口时序 onPackageReady vs handleLoadPackage 的逐家影响、丢老 LSPosed 兼容（minApi 101）、热重载未开的原因见下条；本地无真机，全部静态+编译验证，真机表现以装完为准。
- Instagram长按拖动胶囊不流畅本地修（2026-12-21 19:17 用户：ins长按拖动还是不流畅；日志只到 13:17 无 Instagram 行未覆盖本次，按反馈+代码判推断标明；只改 apps/instagram/InstagramBackdrop 拖动采样，玻璃参数不变）：推断旧泵有活视频层时不看内容是否重绘、每 25ms 主线程同步画内容树（33+ 1:1 全宽条带）+合成，与胶囊弹簧抢主线程。改拖动脏区门控——内容没重绘（preDraw 计数没变）且无更新视频帧时 Dock 下方像素没变直接跳过零开销、玻璃保留上一帧位置不偏；内容重绘（跨格切页）或新视频帧到下一泵立刻采且间隔压 16ms 不迟拍，采样仍 Dock 正下方原位；拖动中有可用视频帧不画内容树（视频合成+painter 实时路够用，松手补）；视频层重扫放宽 300ms 保持。诊断松手打拖动采样采数/跳过未变数/单帧均峰耗时。javac 598 源改前改后同 17 既有依赖错误零新增、Instagram 零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：非 TextureView 视频页拖动中位图垫底帧可能停在拖动开始帧（painter 实时路不受影响），松手立刻恢复；内容重绘计数若被玻璃自身触发会多采（跳过数诊断可判）。真机验：长按拖胶囊跨格跟手流畅、玻璃背景位置准不偏不黑、松手采样恢复及时。
- 支付宝进页面/加载慢本地优化（2026-12-21 19:15 用户：进页面好慢、加载画面也好慢，不影响功能前提优化；日志只到 13:17 未覆盖本次，按代码审计判推断标明；只改 apps/alipay 性能，认栏显隐底色功能不变）：审计热点两处——窗口直采 33ms 无条件 PixelCopy 整条带+合成+亮度分析，页面静止/加载等待也每秒约30次抢主线程与合成器；底色急扫窗（挂载/切格后约3秒）每拍200ms全套重扫（让位+外壳+铺底全树+mask+purge）同 tick 叠满，正撞加载动画。优化不是单纯降频：①直采脏区门控——preDraw 计数没变=宿主画面没重绘=Dock 下方像素没变跳过零开销，画面一动计数立刻变、下一33ms拍就采，及时性/位置不变；有视频层/采样器不门控（视频帧不触发 preDraw），Surface 类600ms心跳兜底，首帧恒采。依据官方 PixelCopy/ViewTreeObserver 文档（PixelCopy 抓合成像素、OnPreDraw 树将绘回调）。②急扫重活奇偶拍错开——让位/外壳/mask 偶拍、铺底维护/purge 奇拍，每项急扫期仍400ms一轮（快于稳态800ms-1.6s），逐帧底色守卫与显隐判据每拍照跑，单拍峰值减半。诊断：心跳带 tick耗时/峰值ms，采样 desc 带直采/跳过未变数。javac 598源改前改后同17既有依赖错误逐字一致零新增、支付宝零错误、diff-check通过；本地未推送未发行未真机验证，完整编译靠CI。风险：玻璃自身重绘若涨 preDraw 计数会多采（内容根与玻璃层同树时），跳过数诊断可判；急扫每项400ms一轮，底色出现最迟慢200ms（逐帧守卫兜底）。真机验：进支付宝/切格/加载页不钝、底色即时去不回闪、Dock显隐认栏照常、玻璃背景跟手不迟不黑、日志 tick峰值与跳过未变数。
- 快手商城卡片信息被盖+回顶按钮半截本地修（2026-12-21 19:11 截图商城：Dock 上方卡片底部价格行只露上半、右边向上箭头回顶部按钮被 Dock 盖半截；日志只到 13:17 无快手行未覆盖本次，按截图+代码判推断标明；只改 apps/kuaishou 商城，精选规则不动）：推断卡片——内容铺到 Dock 后没问题，缺列表尾部安全内边距，通用铺底把滚动容器 paddingBottom 归零，末排卡片滚到底也停在 Dock 后出不来。改商城页滚动容器（整宽高层）尾部内边距补到 Dock 带高+4dp 并关 clipToPadding，内容照常从 Dock 后透过、末卡完整滚到 Dock 上方 4dp，守卫登记目标值防通用归零写回，进精选/评论走 extended 还原名单。推断回顶钮——住在滚动容器里被 isControl 列表排除挡在候选外，容器延伸屏底后锚底沉进 Dock 带。改商城页单独认右缘窄可点浮钮（无文字或语义含顶部/回顶，带文字领券浮钮不认），整颗钉 Dock 上方 4dp 完整可点。诊断商城列表尾部安全内边距容器数/padB/safe。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、快手零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：商城若多个整宽滚动容器（分类子列表）都补尾距，子列表尾部多一截空白；回顶钮若带文字且无顶部语义认不到（诊断候选可判）。真机验：商城滑到底末排卡片价格信息完整在 Dock 上方、回顶按钮整颗完整可点停 Dock 上方 4dp、内容仍从 Dock 后透过、精选不回归。
- 番茄简化+书城滚动/连接/底色/Dock消失本地修（2026-12-21 19:06-19:08 用户：书城往上划不动、没连在一起有时又没问题、底色每次打开都有有时又没了、Dock 有时消失，问是不是弄太复杂了；日志只到 13:17、番茄行停 05:40 未覆盖本次，按截图+反馈+代码审计判推断标明；只改 apps/fanqie）：审计结论确实太复杂——同一带三套铺底并行（FanqieChrome 页根扩高+insets、控制器 takeOverBand 负边距/补高/bleed/strip、LiquidTabPort 回收占位/扫带），互相写回打架。删：控制器通用让位整段停（takeOverBand 只还原旧铺底就返回）、LiquidTabPort 回收占位+扫底栏带整段删（470->161 行），铺底只留 FanqieChrome 一条路，去底色靠 SelfMask 压栏+suppressChrome 摘壳+maskBandLayers 带内清扫。保留核心：认栏、去底色、Chrome 铺底/insets/橙钮抬高、显隐（管理页/展开层/短剧）、角标采样。书城：只有 Compose 视口多扩栏高连内容，非 Compose 页根/祖先/pager 只扩到屏底不吃滚动范围，过扩的还原重扩；打架计数只数高度反复写回（clip/padding 不再凑满停手 30 秒，间歇断开竞态之一）。打开底色竞态：冷启动头 3 秒铺底节流 800->150ms，底栏没布局完的早趟不吃节流。Dock 消失：展开层判据选中格读不到时也在书城滚动内容上探、误收，改只在我的格/三横杠闩锁期判。诊断书城标记+铺底底边/屏高。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、番茄零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：删通用让位后个别页若 Chrome 候选漏认，底色/断开可能比以前明显（诊断候选/已扩可判）；书城 Compose 视口仍多扩栏高，滚动若仍卡说明锁在 Compose 视口本身。真机验：打开番茄底色不闪现、书城往上划顺畅加载新书、内容连 Dock 后无断层底色带、书城/书架/我的 Dock 不消失、编辑页顶部底部完整、短剧/橙钮不回归。
- 番茄书架编辑页操作行被切+顶部已选择被盖本地修（2026-12-21 19:03 截图全部书籍编辑：底部原生操作行找相似书/移动至分组/分享至广场/加入桌面/删除文字被手势条切、还没到原生位置；19:05 补报顶部已选择0本书被盖一点点。日志只到 13:17、番茄行停 05:40 未覆盖本次，按截图+代码判推断标明；只改 apps/fanqie 书架编辑）：推断底部——setManageMode 只还原 FanqieChrome 自己扩的页根/insets/悬浮抬高，takeOverBand 让位（内容负底边距/列表 paddingBottom 归零/容器补高/导航 strip）记在控制器表里，Dock 收起后 takeOverBand 不跑没人还原，编辑页容器比原生高一截、锚底操作行被顶进手势区。改 restoreManageLayout 进编辑同帧+tick 每轮还原让位/补高/负 topMargin 并清 strip 标记，退出 Dock 显示重新让位。推断顶部——clearTopClipBounds 旧判据要求 clip top 等于当前 paddingTop，编辑页 inset 变了等值对不上裁剪留着按旧顶边裁；且祖先链放过裁剪的层不全在 roots 记账。改认签名（left=0、右/底 100000）清裁剪，进编辑整树扫签名层清掉并恢复 clipToPadding。诊断操作行文案数/文字底边/屏高/导航 inset/距屏底，变了才打。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、番茄零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：退出编辑重新让位靠 show/takeOverBand，快速进出编辑铺底可能慢一拍；整树清裁剪只认签名、宿主自设同形 clipBounds 概率极低。真机验：编辑页顶部全部书籍/已选择完整不被盖、底部五操作图标文字完整原生位可点、Dock 收起、退出编辑 Dock 回来铺底照常。
- 抖音视频采样还是透出画面本地再修（2026-12-21 18:54 真机 0.2.62，182cace8 预模糊没生效；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明；只改 apps/douyin 采样）：推断预模糊帧被清晰路盖掉——位图合成优先只在抓到真视频帧(videoFrame)时成立，抓不到时 painter 把宿主树 TextureView 清晰纹理画在预模糊帧上面；停采/无帧清玻璃时只剩半透明表面透清晰真画面；帧 alpha 不满时透明部分同理直透。改：视频页 painter 不画树；视频页/采样区有视频面恒位图合成优先（Dock+竖条），painter 永不盖预模糊帧；停采前先推预模糊帧合成优先、视频面无帧不清玻璃保上一帧；视频面在且帧 alpha<230 垫不透明底、bitmap() 视频面恒给帧；预模糊加强缩 1/8 三遍。高级路子查官方：RenderEffect.createBlurEffect 只作用于 RenderNode/硬件画布、烘不进软件位图（developer.android.com RenderEffect 文档），故采样帧本身降采样预糊恒兜底+玻璃 blur8/vibrancy/lens。诊断采样路带合成优先+alpha。javac 598 源改前改后同 100 依赖错误口径逐字一致零新增、改动文件零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：视频页只走位图帧率低于 painter 实时路，翻页玻璃背景可能慢半拍；不透明垫底在抓不到帧时是主色糊面不是真视频色。真机验：视频 Dock+竖条玻璃画面模糊折射不直透、翻页不黑不清晰透出。
- 淘宝购物车结算栏没抬高本地再修（2026-12-21 18:51 真机 0.2.62 结算栏没抬高；日志只到 13:17、淘宝行停 13:06 未覆盖本次，按反馈+代码判推断标明；只改 apps/taobao 购物车结算认行，铺底/钉位/摘底色不动）：推断三处——整行认法不要求底边压 Dock 以下、单文案就认，可能认错行且缓存住只要挂着可见永不重认；扫描预算 3000 且不剪商品列表子树，预算耗尽在到达结算文案之前；整行是购物车根直子时爬升直接放弃。改：整行须底边压 Dock 上沿以下+同带至少两类文案（全选/合计/结算）才认、文案读不到读 contentDescription、预算 9000 并剪商品列表与不可见子树、直子行可认；散件命中件本身须压 Dock 以下才进组；缓存行/组每趟校验（根内+布局底边压 Dock 以下），不合格还原位移丢缓存重认。诊断整行探命中类/候选/扫数、散件探命中类/件数、行底/目标底/位移/底色已摘层数。开源借鉴只借机制不抄代码：HyperModifier（AritxOnly，LSPosed 底栏替换）内容延到悬浮栏后、撤固定预留、列表只给尾部安全内边距、禁用还原预留——对应本家内容铺底+列表下内边距补 Dock 截；WaEnhancer/WhatsPosed 悬浮底栏遮 FAB 的修法是给被遮控件做布局让位而非逐帧位移——对应结算栏单独一层钉位+守卫；LiquidTab（big-dictator，GPL-3.0）每家适配器分离——本家分类已同理。历史有效机制：0.1.73 Weex 视口 paddingBottom 抬结算栏、0.2.51 抬起不被盖（带白带），0.2.60 按用户定删缩视口/补边距/锚定只留铺底+语义认行钉位，本批不恢复旧机制。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、淘宝零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：结算文案若自绘无 TextView 无 contentDescription 仍认不到（诊断命中类=0/3 可判）；feed 若误认成含结算的容器剪子树会漏认（诊断扫数/命中类可判）；编辑模式行上移时缓存校验会丢缓存还原原生。真机验：空车/有货全选合计结算完整停 Dock 上方 4dp 可点、内容从结算栏与 Dock 下面透过无白带、铺底不变、切走还原。
- 抖音评论/主页/聊天隐藏+视频底色控件竖条历史恢复本地修（2026-12-21 18:44-18:49 真机 0.2.62：评论面板 Dock 收成左下圆盖评论输入框被抬、进别人主页/聊天 Dock 隐藏没生效、视频区底色还在控件没抬、竖条没了；用户：以前没问题的也弄过盯关键变化点恢复不要猜新判据、找更高级办法。日志只到 13:17 未覆盖本次，审计 git 历史+截图判）：只改 apps/douyin 两文件。审计结论——曾经生效：旧自研桥（0.2.38 前，1fdb2fb5 移植时删）深搜预算9000剪屏外判评论（Comment类面板/视频面缩40-85%/说点什么·留下你的精彩评论）、聊天（类名Chat/Conversation、发消息/按住说话、宽输入框hint）、主页（获赞+粉丝+关注钮形/裸关注+私信、编辑资料等否决、类名Profile）、底带清除（整宽带高12~max(160,2.6栏高)gap-16~栏高+48清背景前景、视频页绝不延伸容器）；控件 bottomMargin 路子（translationY 被宿主动画重写实证）；竖条频道读空放行。被改坏：95c25220 重写预算砍3000判据收窄、控件改 translationY；82c0afda 竖条/抬高加视频正证据门频道读空全停（竖条没了控件不抬同因）。恢复：预算9000+历史三判据（截图实证评论984/发条评论保留）、竖条/抬高门控回 82c0afda 前、控件改 bottomMargin+每帧复核、底带按历史参数清。高级路子（查官方文档）：AccessibilityDelegate 窗口内容变化/点击/焦点事件驱动重扫替代等轮询拍（链式原 delegate、50ms节流）、WindowInsets IME 可见佐证评论/聊天锁存不解锁、AccessibilityNodeInfo isEditable/getHintText 认自绘输入框；采样已是 PixelCopy+TextureView 不动，TextureView 帧回调会顶掉宿主 listener 不采用。javac 598源改前改后同17既有依赖错误逐字一致零新增、抖音零错误、diff-check通过；本地未推送未发行未真机验证，完整编译靠CI。风险：视频面收缩几何在长按菜单也会触发评论隐藏（历史同口径，长按 Dock 隐藏）；bottomMargin 对 ConstraintLayout 双约束容器效果待真机；无障碍事件在宿主关无障碍时可能不发（轮询兜底还在）。真机验：评论打开 Dock 完全隐藏输入框原生位关评论动画回来、主页/聊天隐藏返回显示、视频无底色带控件停 Dock 上方4dp、竖条四颗稳定出非视频撤。
- QQ 联系人黑屏+顶部/动态胶囊本地再修（2026-12-21 18:40-18:41 真机 0.2.62 截图：联系人整页黑只剩左上头像和 Dock、底色带分界，联系人/动态还是老样子 5a96e663 没生效；日志只到 13:17 无 QQ 行未覆盖本次，按截图+代码判推断标明；只改 apps/qq 联系人顶部+动态胶囊，底色频道不动）：黑屏推断顶锚旧写法每趟把差值累加到 translationY，windowRect 不含位移时逐趟累加把内容推出屏外。改绝对量硬锚——自然顶边=当前顶边-已施加补回，目标补回=原顶边-自然顶边，封顶 160dp，浅到深逐个校正（外层补后内层只补差的那截，不双倍不漏内层），只还原我们补过的容器不跟宿主 translationY 动画打架，原顶边只记合理范围。动态灰推断还有取样层内容色一层——capsuleSurfaceAlpha=0 时取样层内容色改品牌蓝，胶囊折射图标/文字透蓝不灰，默认 0.1 宿主不变。诊断顶锚原顶->当前顶+补回量+transY+alpha，胶囊 alpha 照旧。javac 598 源同 17 既有依赖错误零新增、QQ 零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：原顶边若首次延高前已被顶移锚的仍是错位顶（诊断原顶可判）；取样层改蓝后动态胶囊选中更蓝。真机验：联系人内容完整显示顶部搜索标题不被切不黑屏、动态胶囊透蓝、底色保持去除、频道不回归。
- 拼多多领券页卡顿本地修（2026-12-21 18:38 真机 0.2.62 点我领券界面好卡、用户判采样问题并纠正不能只降负担否则采样不及时/位置不对；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只改 apps/pdd/PddBackdrop 领券采样。推断旧路快泵 25ms 无条件内容根同步 draw，静态页也每秒重画 RN 树约 40 次全在主线程拖卡。新方式脏区门控——preDraw 计数没变=宿主画面没重绘=Dock 下方像素没变直接跳过零开销，画面一动计数立刻变、25ms 快泵拍内就采，只采 Dock 条带小图（四分之一分辨率 320x117、裁剪剔除条带外子节点），位置仍正下方原位不镜像；Surface 类不触发重绘靠 600ms 心跳兜底，首帧恒采帧间保留上一帧不黑不直透，认栏显隐不走此路。诊断每 20 帧打 fps/单帧耗时均峰/尺寸/跳过未变数。javac 598 源 100 依赖错误基线口径一致、PddBackdrop 零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：玻璃自身重绘也会涨 preDraw 计数多采一帧（签名门控防自激）；面板下 Surface 动画最迟 600ms 更新。真机验：领券页滑动流畅、玻璃背景跟手不迟、位置正下方对齐不黑不直透。
- 拼多多个人中心又不见+聊天双钮又高本地修（2026-12-21 18:37 真机 0.2.62；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只改 apps/pdd 格3/4，首页不动。个人中心推断祖先压暗/INVISIBLE 时旧救援只救钮自身，isShown=false 判据前淘汰救援轮不到——格4 先救再判扩到祖先（登记压暗还原+INVISIBLE 还原，不碰 GONE），救援几何放宽 200x220dp 认双钮容器，绘制前同帧救祖先。聊天又高推断首页基准被上钮/未抬候选量高或组内低误认元素带大组量——首页基准只记真抬过/贴目标线且最终底边在公式目标 24dp 内的候选，使用时偏离 24dp 以上弃用走公式；格3/4 组量封顶 80dp 防低元素带飞。双钮成组同步移、下面底边对齐首页、上面原生距离保持，裁剪放开整颗完整。诊断每颗 a/ty/vis/抬/底+祖a/祖vis+目标来源。javac 598 源同 17 既有依赖错误零新增、PddChrome 零错误；本地未推送未发行未真机验证。风险：祖先 INVISIBLE 若宿主本想藏整层会被救出（只格4右下钮量级+语义/可点才救）；组量封顶后自然底边离目标超 80dp 的钮对不齐首页（诊断底边可判）。真机验：个人中心双钮整颗完整可点、聊天下面底边与首页齐平上面原生距离不重叠、首页不动。
- QQ 联系人/动态再修（2026-12-21 15:19 真机 0.2.61：联系人顶部上移被切、动态选中胶囊灰压颜色，还是上一版问题，732aca59 没生效；日志只到 13:17 无 QQ 行未覆盖本次，按反馈+代码判推断标明；只改 apps/qq 两格+纯显示胶囊参数，底色不动、频道不动）：联系人推断顶锚从没登记——容器先在消息/频道/动态格延高登记，切到联系人底边已到屏底 stopsNearBar 不成立，旧写法只在 tab=2 记顶边永远记不上。改任何格首次延高前都记原顶边+挂监听，校正仍只联系人页；只校正最外层登记容器防嵌套双倍下移；延高后同趟再校正兜底；诊断带顶锚登记数+原顶->当前顶+补回量，顶锚=无时带已延高登记数。动态推断灰主要来自胶囊采样层容器色叠加，表面色 0.03 降太小——QQ 动态格推 alpha=0，渲染层采样层容器色与无模糊兜底胶囊色按 capsuleSurfaceAlpha/0.1 比例撤（默认 0.1 全宿主不变），透蓝色原图；诊断 QQ:胶囊alpha tab+alpha 变了才打。javac 598 源 100 依赖错误口径与此前一致、QQ 控制器零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：顶边若在首次延高前已被宿主其它机制顶移，锚的是错位顶边（诊断原顶可判）；胶囊采样层容器色撤掉后动态格胶囊更透，选中区分靠蓝色图标/文字。真机验：联系人顶部搜索标题完整不被切、动态选中胶囊透蓝不灰压、底色保持已去除、频道不回归。
- 抖音视频采样模糊本地修（2026-12-21 15:16 用户：视频采样直接透出画面没模糊；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只改 apps/douyin/DouyinBackdrop。推断直透两路——纹理实时路 painter 把清晰视频画进采样层、effects 没吃上就直透；采样 33+ 1:1 清晰帧位图直贴兜底也直透。改：对外恒报非纹理实时路，控制器走位图合成优先（videoComposite=true），采样帧进 layerBackdrop 由玻璃 blur8dp+vibrancy+lens 处理，Dock 与竖条同路；采样恒 4 倍降采样，合成帧再缩 1/6 放大两遍预模糊，effects 没吃上/alpha 直贴透出的也是糊画面。诊断 desc 带采样路=位图合成预模糊+玻璃blur8/vibrancy/lens。javac 598 源 100 依赖错误口径与此前一致、DouyinBackdrop 零错误、diff-check 通过；本地未推送未发行未真机验证，完整编译靠 CI。风险：位图路帧率低于纹理实时路，翻页玻璃背景可能慢半拍；竖条无真帧时推预模糊位图垫底，控件列 scrim 可能带暗带（诊断竖条采样路可判）；预模糊+effects 双重模糊可能偏糊。真机验：视频界面 Dock 与竖条玻璃里画面模糊不直透、翻页不黑不清晰透出。
- 抖音竖条识别+显隐及时性本地修（2026-12-21 15:15 用户：竖条识别还是不强、容易和 Dock 一样显隐不及时；日志只到 13:17 抖音行停 12:36 未覆盖本次，按反馈+代码判推断标明）：只改 apps/douyin 竖条认颗与显隐时机。识别增强——计数形态补亿/k，语义认 contentDescription 与短文案标签的点赞/评论/收藏/分享（含英文），计数格内查角色；成列改从每颗起链选最优列（颗数+角色齐评分，超 5 颗取最齐窗口），杂计数不再把真列跳过或整条放弃；缓存一颗失效只丢一颗剩>=3 照常出、计数变文案有角色不整组作废；缺颗空档门槛 80->64dp、补认带角色加分；全扫预算 3000->4500 且 90ms 节流防认不到烧帧。时机——页面扫描视频/消息格 200->80ms、切格同帧强制重扫、点击抬起清节流并 70/180ms 补帧重判，竖条几何 tick 间 40ms 快跟缓存坐标，认漏保持 800->240ms 且复核缓存控件仍在右列才保持、非视频撤时清保持，聊天/评论/主页弱恢复迟滞 800->400ms。诊断每颗命中来源（计数/语义cd/补认空档/缓存+角色）与竖条出现/撤掉显隐延迟。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、抖音文件零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：语义短文案可能误认同列非控件（成列评分与右列位置兜底，来源诊断可判）；页面扫描提频与点击补帧增加主线程扫描（全扫节流+缓存快跟兜底，真机看卡顿）；迟滞缩短后信号抖动可能闪一下（240/400ms 保持防闪）。真机验：视频竖条四颗稳定出、切评论/主页同帧撤、返回及时出、翻页跟随不拖拍不闪。
- 抖音控件抬高门控+竖条主页兜底本地修（2026-12-21 15:13 真机 0.2.61：控件抬高还是影响评论区、视频界面没抬高、竖条还是跑到别人主页；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只改 apps/douyin 抬高门控。推断三处——视频控件容器含评论入口 EditText 被整棵排除永远抬不起来，改只排除评论面板量级大容器；评论面板弱标题（评论/热门/最新）+回复信号补判，没打字没发送钮也认，打开抬高全停已抬还原；竖条/抬高必须有视频正证据（频道词或视频底部评论入口），主页任一信号在就撤竖条停抬高，频道为空不再默认放行，关注钮判据排除频道词「关注」本身、作品数认拆分 TextView。诊断带页面类型+视频证据+评论信号+抬高数+控件底边。javac 598 源 100 依赖错误口径（与此前同口径一致）、改动文件零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：频道与评论入口都认不到时视频控件/竖条不出（诊断视频证据=false 可判）；弱标题误判会把视频页当评论区停抬高（评论信号可判）。真机验：视频控件停 Dock 上方 4dp、评论区打开评论不被挪、别人主页无竖条。

- 拼多多双钮对齐基准纠正本地修（2026-12-21 15:07 用户：不知道是不是4dp，反正和首页对齐）：只改 apps/pdd 格3/4 目标线来源，成组同步移保持、首页不动。聊天/个人中心双钮组底边对齐首页按钮实际最终底边——首页格0 每轮记录认到按钮最下那颗最终底边（自然底边-已施加位移）为基准，格3/4 目标线用该实测值不写死4dp；冷启动还没进过首页量不到时公式兜底，进过首页自动切实测；栏位变化（旋转/分屏）旧基准作废。诊断带目标来源（首页实测/公式兜底）+首页底边。javac 598 源改前改后同 17 既有依赖错误零新增、拼多多零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：首页误认低元素会把基准带偏（诊断首页底边可判）；冷启动直进聊天/个人中心首轮仍公式兜底。真机验：先停首页看按钮底边，再切聊天/个人中心双钮组底边与首页齐平、间距原生不重叠。
- 拼多多聊天/个人中心双钮重叠+半截本地修（2026-12-21 15:05 真机 0.2.61 截图：个人中心搜索钮只露半截、顶部钮未见；聊天顶部/搜索双钮高一点且重叠。日志只到 13:17 未覆盖本次，按截图+代码判推断标明）：只动 apps/pdd 格3/4，首页不动。原理用户明确双钮同步一起移不然重叠——0.2.61 逐颗钉同一底边把原生上下间距压没。改整组同量绝对钉位：组量=组内最下自然底边-目标线（原生栏上沿上方4dp），正负都钉太高拉回太低抬起，每颗同量位移保原生间距，底钮底边停目标线、上钮不重叠。半截另放开格3/4 祖先 clipChildren/clipToPadding 并提层，整颗完整可点不被父级裁。诊断带每颗最终底边+父底+裁剪层数。javac Java 源改前改后同 0 错误零新增、拼多多零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：成组收进误认低元素会整组带偏（成组判据中心接近+间距≤20dp，诊断候选明细可判）；放开祖先裁剪可能让同容器溢出内容画出界。真机验：聊天双钮原生间距不重叠、底钮底边原生栏上沿上方4dp；个人中心搜索+顶部双钮整颗完整可点。
- 抖音显隐纠正本地修（2026-12-21 14:23 用户：聊天/评论/别人主页肯定是显隐，收成圆他会特意说）：只动 apps/douyin 显隐。聊天界面/评论区/别人主页 Dock 完全隐藏（淡出下滑后 GONE、挡板与采样停、竖条撤残留），锁存期稳定不跳、不套圆按钮、点圆展开在二级页直接拒绝；返回淡入滑回显示动画。视频区上滑收成圆/回滑/点圆展开保留不变。javac 598 源改前改后同 17 既有依赖错误零新增、抖音零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：隐藏/显示动画走玻璃层 View alpha+translationY，真机看是否与宿主转场打架、返回是否慢一拍。真机验：进聊天/评论/别人主页 Dock 完全不见不跳、返回动画显示、视频上滑仍收成圆点圆展开。
- QQ 三格点到点本地修（2026-12-21 14:15-14:19 对照截图；日志只到 13:17 无 QQ 行未覆盖本次，按截图+代码判推断标明；底色三格都不动）：联系人只顶部——铺底延高前记容器原顶边，延高把顶边顶上去（搜索框贴状态栏被切、感兴趣一行被切）就 translationY 补回原位，标题/搜索保持原生，底部铺底量不变，切走还原，诊断带顶锚原顶->当前顶+补回量。动态只选中胶囊颜色——胶囊表面色透明度加纯显示参数（默认 0.1 全宿主不变），QQ 只动态格选中推 0.03 透出蓝色图标原色，其它格恢复 0.1。频道只铺底误伤——铺底只填列表/页面容器本身，滚动列表内部帖子卡片跳过不延高，裁剪只放整宽页面容器，帖子保持原生排版不重叠不拉伸，只摘底栏底色，诊断带频道帖子跳过数。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、QQ 零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：联系人顶锚靠 translationY 补回，容器若宿主自己改顶边会被锚住（诊断顶锚可判）；动态胶囊变淡后选中区分靠图标/文字蓝色；频道若列表本体类名不含滚动关键词，卡片跳过不中（诊断跳过数=0 可判）。真机验：联系人顶部搜索标题完整不被切、动态选中胶囊透蓝不灰压、频道帖子排版原生不叠、内容铺到底、底色保持已去除。
- 抖音别人主页「刚刚看过」控件反复抬高本地修（2026-12-21 14:11 用户：别人主页有个刚刚看过的控件一直抬高抬下；日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只动 apps/douyin。漏停两处——主页锁存解锁门太松（主页顶栏关注钮本身是频道词，profilePage 一漏扫就被频道信号立刻解锁，锁存/解锁来回跳，抬高全停与 applyControls 交替），改主页任一信号还在不许频道解锁、profilePage 进 blockSampling、videoPage 显式排除 secondary/profilePage/chat/comment；抬高候选过滤用含位移的 bottom 判，抬到位恰停目标线被过滤掉、下一帧还原再抬，改按自然底边（扣我们加的位移）判候选。刚刚看过浮动控件（文案/contentDescription）永不进抬高候选不许被位移。诊断二级页全停行带主页判定+信号、抬高=0。javac 598 源基线零新增、抖音零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：主页信号全漏扫时仍靠 800ms 弱恢复解锁（诊断主页判定可判）；刚刚看过若自绘无文案则语义保护不中，靠主页锁存全停兜底。真机验：别人主页刚刚看过停原生位不跳、Dock 收起、返回视频控件抬高位稳定不反复。
- 抖音聊天/评论区 Dock 显隐+控件反复抬高本地修（2026-12-21 14:07-14:08 用户：消息点进聊天 Dock 收起、返回恢复、聊天内不反复跳；评论区同规则；评论区 Dock 上面评论反复抬高抬下。日志只到 13:17 未覆盖本次，按反馈+代码判推断标明）：只动 apps/douyin。聊天判据认会话本身（发消息/发送消息/输入消息输入框语义，或按住说话+发送语义，评论框说点什么不算），评论判据加全部/热门/最新/N条评论标题；认到当场收起 Dock 恢复原生并锁存，区内信号抖动不恢复，返回消息列表强信号（互动消息/私信助手/消息通知/搜索联系人）立刻恢复，弱信号消失满 800ms 才恢复，消息格页面扫描 200ms 提 80ms。控件抬高：评论/聊天锁存期全停、已抬还原、诊断抬高=0，带评论标题容器永不进候选，输入框不误伤；修抬高公式反复位移根因——bottom 已含当前 translationY，旧公式 orig+(target-bottom) 已抬到位算回 orig 下一帧再抬，改增量加当前位移。诊断带聊天判定信号/锁存/切换原因、评论收起恢复、抬高数。javac 598 源同 17 既有依赖错误零新增、抖音零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：聊天输入框 hint 若改文案认不到（诊断信号全 false 可判），消息列表强信号文案若变则靠 800ms 弱恢复、返回慢一拍。另修他人主页作品网格竖条黑胶囊（14:09 截图：搜索她的作品/作品70 网格页右侧长黑竖胶囊挡作品、Dock 在）：主页作品页语义识别（搜作品/作品数+关注钮/获赞粉丝），竖条只许视频界面、主页作品页/聊天/评论不出且立刻撤残留停竖条采样；别人主页二级页 Dock 同聊天/评论规则收起锁存不跳、返回视频频道立刻恢复弱信号满800ms恢复，诊断带页面类型与竖条显隐原因。收起带动画：视频界面上滑收成圆按钮/回滑展开/点圆展开（玻璃层 spring 柔和不跳，触摸旁观只看不拦），聊天/评论/别人主页同样动画收成圆、点圆手动展开不立刻再收、返回动画展开，收起态挡板缩到圆其余触摸穿透，诊断带收起状态切换原因。真机验：视频上滑收起动画点圆展开、进聊天 Dock 收起稳定不跳、返回列表恢复、评论区收起不跳关闭恢复、评论内容不被挪动、视频控件抬高位稳定不反复、他人主页作品网格无竖条 Dock 收起、返回恢复。
- 抖音竖条/底色/控件本地修（2026-12-21 14:04 真机 0.2.60：竖条时有时无位置偏移、视频区底色还在、控件没抬高；日志只到 13:17 抖音行停 12:36 未覆盖本次，按反馈+代码判推断标明）：按淘宝同原理——视频内容铺满屏底从 Dock 与控件下面透过，不拉伸不变形只露原本被底栏挡住部分；控件与竖条单独一层浮在内容上，抬高只挪控件本身摘容器底色不带底色层；底色只摘原生底栏层（栏本体+祖先壳背景+整宽底色带，带文字可点兄弟保护）；Dock 玻璃采样视频。竖条门槛四颗齐降三颗、抓图空该颗不罩其余照罩、认漏保持上次好竖条 800ms 防闪烁、锚定原生坐标删 railDy/dx 平移。控件门控改视频格+非停采页（频道名认错不连带不抬）、候选放宽宽35%/高260dp/含文案或可点，固定 Dock 上方 4dp。诊断带竖条颗数坐标、底色摘层数、控件底边到目标底。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、抖音零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：三颗罩玻璃时未认到的第四颗若在玻璃矩形内原生轮廓可能透出；祖先壳背景摘多可能露页面底；候选放宽可能多抬同带容器，诊断明细可判。真机验：竖条常驻位置贴原生控件可点、视频铺到 Dock 后无底色带不变形、控件停 Dock 上方 4dp 可点、评论框右侧窄轨页脚不误抬。
- 淘宝购物车结算栏抬高不带底色本地补修（2026-12-21 14:02 用户：以前结算栏抬高会带一层底色连在一起，要抬高同时底色不一起带上来）：只动 apps/taobao 结算一处，铺底/认行/钉位不动。整行抬高时摘整行容器自身背景+行内整宽无文案不可点底色子层（图片层淡掉）+只包结算带的矮父级背景；散件组抬高时摘整宽无文案底色散件+文案/勾选小件的中性纯色底+共同矮父级背景。橙色结算钮饱和色背景、勾选框、文案保护不摘。结算栏单独一层浮在铺到底内容上，结算栏与 Dock 之间透商品内容不连白带；原背景/alpha 记账，切走购物车完整还原。诊断带底色已摘层数。javac 598 源改前改后同 17 既有依赖错误逐字一致零新增、淘宝零错误；本地未推送未发行未真机验证，完整编译靠 CI。风险：底色若是自绘在同一 View 的 onDraw 里（非 background）摘不掉，诊断底色已摘=0 且真机仍连白带即此情况；矮父级若还包其它小件其背景一并透明。真机验：结算栏停 Dock 上方 4dp、橙钮颜色完整、结算栏与 Dock 间透内容无白带、切走还原原生底色。
- 淘宝购物车结算栏没抬高本地修（2026-12-21 14:00 真机截图：内容已铺到底确认正常，只剩结算栏整行贴屏底；日志只到 13:17 未覆盖本次）：只动 apps/taobao 结算认行，铺底不动。整行容器认法保留，新增散件组认法——空车 Weex 平铺无整行容器时按全选/合计/结算文案或 contentDescription 至少命中两类、底边压 Dock 上沿以下，同父级同带散件（勾选框/橙钮）收组一起钉；结算栏单独一层浮在铺到底内容上 bringToFront，钉 Dock 上方 4dp，不挤压内容，内容从结算栏与 Dock 下面穿过，底下无白带；切走整组还原。诊断区分整行/散件组/未认到+命中类/行底/目标底/位移。javac 598 源改前改后同 100 依赖错误逐字一致零新增、淘宝零错误（本机 classpath 口径，完整编译靠 CI）；本地未推送未发行未真机验证。风险：散件同父级收组可能多收同带小件或漏收异父级橙钮，日志件数/命中类可判。真机验：空车结算栏完整停 Dock 上方 4dp 可点、内容从结算栏与 Dock 下面透过无白带、铺底不变、切走还原。
## 当前版本
**0.2.63（versionCode 263）**，包名 `com.hoverbar.app`（原 Aurora Dock 改名 HoverBar），签名同一把钥匙。改包名须卸载旧版再装，设置/日志清零，LSPosed 重新启用并勾选 21 家作用域（分身同理）。

## 0.2.63（2026-12-21）八家整批（用户 20:01 批准整批发，包附聊天）
- 拼多多：个人中心祖先救援双钮完整、聊天下面底边对齐首页；领券采样脏区门控不卡及时位置准。
- QQ：联系人黑屏顶锚绝对量内容完整顶部不切，动态胶囊透蓝，底色频道不动。
- 抖音：评论主页聊天完全隐藏，历史判据恢复，视频无底色控件抬、竖条出、采样预模糊不直透。
- 淘宝：购物车结算栏认行再修停 Dock 上方 4dp 不带底色，铺底保持。
- 番茄：三套铺底简化一条，编辑页顶部底部原生位，书城滚动连接底色 Dock 稳定。
- 快手：商城末卡信息完整、回顶按钮整颗 Dock 上方 4dp，精选不动。
- 支付宝：进页面加载性能优化功能不变。Instagram：长按拖动脏区门控跟手。
- 电信已放弃未动。日志只到 13:17 根因多推断，真机待验全部，风险见上方各条。

## 0.2.62（2026-12-21）拼多多双钮+抖音控件竖条采样+QQ联系人动态（用户 15:22 批准整批发，包附聊天）
- 拼多多：聊天/个人中心双钮成组同步移，下面底边和首页按钮对齐，上面原生距离，不重叠不半截，首页不动。
- 抖音：视频控件抬 Dock 上方 4dp，评论区抬高全停评论不被挪；竖条识别增强显隐同帧，别人主页不出；视频采样预模糊走玻璃模糊折射不直透。
- QQ：联系人顶部不被切，动态选中胶囊去灰透蓝，底色频道不动。
- 电信已放弃，本批未动。本地 javac 基线零新增，完整编译靠 CI，真机待验全部。风险见上方各条记录。

## 0.2.61（2026-12-21）淘宝结算栏+抖音竖条底色控件显隐+拼多多按钮+QQ三格（用户 14:28 批准整批发，包附聊天）
- 淘宝购物车：内容铺到底已真机确认；结算栏散件组认行、单独一层钉 Dock 上方 4dp，抬高摘底色层不连白带，内容从下面透过。
- 抖音：竖条三颗起罩防闪锚原生坐标，视频铺底不拉伸只摘底栏底色，控件固定 Dock 上方 4dp 不带底色；聊天/评论/别人主页 Dock 完全隐藏返回显示不反复跳，评论不被抬高挪动，主页无竖条，视频上滑收成圆。
- 拼多多：格号按位置算，消息/个人中心逐颗钉原生栏上方 4dp 先救显示，首页不动。
- QQ：联系人只修顶部不被切，动态选中胶囊透蓝，频道帖子不叠，底色不动。
- 电信已放弃不勾作用域，本批未动电信。
- 本地 javac 基线零新增，完整编译靠 CI，真机待验全部。风险见上方各条记录。

## 0.2.60（2026-12-21）抖音重写+淘宝铺底+拼多多按钮+支付宝频道/兜底+电信实验+设置状态卡（用户 13:29 批准整批发，包附聊天）
- 整批清单与风险见下方五条未发行记录：抖音删移植重写、淘宝购物车内容铺到底、拼多多消息/个人中心按钮、支付宝频道遮挡与回前台兜底、电信最先分发实验、设置状态卡心跳改良。
- 本地 javac 基线零新增，完整编译靠 CI，真机待验全部六处。

## 未发行记录（2026-12-21 本地）设置状态卡心跳改良（不要勾自己）
- 用户 13:25 逻辑：去 LSPosed 关模块=禁止、开启=能用，状态卡要跟随；审计推荐自钩标记法，用户改主意不要作用域勾自己，自钩未落盘、作用域仍 21 家无自己。改做心跳三件，只动设置状态卡。
- 修：广播兜底宿主（Provider 查询读不到）收到设置请求补打判活戳（SettingsRequestReceiver，认 Hosts 清单才打）；判定窗口 120 秒缩到 20 秒；去掉 leftForeground 门，信号过期每秒重查当场翻回，分屏/小窗拨开关也翻。文案改最近运行口径：已激活/最近在运行/最近有应用在用，未激活显示「最近未运行 [LSPosed]·待打开应用·确认 LSPosed 已启用并勾选作用域，再打开任意应用」。
- 口径明说：测的仍是最近有宿主在用模块，不是 LSPosed 开关本身，拨开关不产生信号；启用后打开任意宿主约 1 秒翻已激活，关掉并杀宿主后 ≤20 秒翻回；宿主进程还活着时已注入代码仍打戳、仍显示已激活。本地未推送未发行未真机验证，完整编译靠 CI。

## 未发行记录（2026-12-21 本地）拼多多消息/个人中心按钮+支付宝首页频道遮挡/回前台兜底
- 日志覆盖：device-log 13:14:18 上传（1243 行）覆盖拼多多 13:03-13:06 与支付宝 13:08/13:14；13:17:58 上传覆盖 13:16 支付宝兜底实锤（13:16:28「玻璃层异常或没画出来（兜底=1）拆掉还原原生底栏」→「兜底渲染器已启动」后一直兜底点击，13:14 前采样 frame ok）。
- 拼多多（只动 apps/pdd/PddChrome，首页格 0 判据/成组量一像素不动）：日志首页组量 289px 底边停 2483 正常；聊天格 3 组量 211px 把上钮带到 2326（目标线 2483）=消息太高；个人中心格 4 认到同一组 ShadowFrameLayout 却不见。修：格 3/4 逐颗封顶、每颗最多抬到自己底边停原生栏上沿上方 4dp，不被组内低候选带高；格 4 alpha 救援放宽（被自家压过就救、原值记 0 也救）+认到的钮还原 alpha 并提回父容器最上层。诊断行加格号与每颗语义（搜索/顶部/无）/尺寸/alpha/抬量/最终底边。误伤面：只格 3/4 封顶与格 4 层级，首页/视频控件/角标不动。
- 支付宝频道遮挡（只动 apps/alipay/AlipayChrome 首页格 0）：日志格 0 铺底链一层 RelativeLayout 1280x2447 要 ext325 补屏底（其余层 ext65），拉长把整页往上顶、为你推荐/闪购外卖/秒杀商品钻到黄色顶栏底下，Dock 后采这层白底 luma240。修：格 0 延伸超底栏高+32dp 的层不扩、已扩还原，其余 ext65 层照常铺底内容从 Dock 后过；理财/视频/消息/我的口径与角标不动。
- 支付宝回前台兜底（只动 apps/alipay/AlipayDockController）：坏层判定原在暂停检查之前跑，切聊天打字超 8 秒玻璃不绘制被误判 hasDrawn=false→永久 FORCE_FALLBACK，兜底也被判坏拆掉、重装 Compose 加载失败又回兜底且永不重试；兜底 Canvas 不画选中胶囊、不用实心图标、图标文字间距另一套参数，故白底不透明/黑线框/无选中蓝/图标偏上文字偏下，角标独立推所以还在。修：暂停或失焦不判坏层；回前台 attach 发现兜底就清强制兜底重装玻璃；前台兜底满 15 秒清兜底重试 Compose 一次（失败以新挂载时刻再等 15 秒不循环）；选中读不到保留上一格推渲染层。共享 FallbackDock 未动（点到点只支付宝）。
- 验证：javac 全源码 598 源 17 个既有依赖错误（设置 10+鸣谢 7）与基线一致，改动三文件零错误；git diff --check 通过。本地未推送未发行未真机验证，完整编译靠 CI。风险：拼多多格号靠底栏直接子格 isSelected 读、读不到走原口径；格 3/4 逐颗封顶后双钮底边同线可能叠一颗（用户要消息降回同一条线，真机看搜索/顶部是否同显）；格 4 提层级/补 alpha 可能把宿主本想藏的钮提前露出；支付宝格 0 不扩 ext325 层后 Dock 后内容靠其余层、若那层是主内容根可能露白；Compose 回前台加载失败真因（类加载器/窗口状态）未定罪，靠重试恢复、日志看「清兜底重试」后是否回玻璃。真机验：拼多多首页钮原位、消息钮底边停原生栏上方 4dp、个人中心搜索+顶部都在且可点；支付宝频道行完整固定顶栏下、内容从下滚、Dock 透内容；切聊天打字一分钟回支付宝仍玻璃态、首页选中蓝、图标文字位置与玻璃态一致、角标 1 与视频红点在。

## 未发行记录（2026-12-21 本地）淘宝购物车按内容铺到底重写
- 用户 13:13「那个地方只是需要把内容铺到底，你搞出个这么复杂的东西出来了」，选定删复杂机制重写。只动 apps/taobao/TaobaoChrome 购物车段：删缩购物车根视口高、等量补 bottomMargin、顶锚定、原始高上限/地板、锚点两路取高、白带背景内缩/feed 宽层兜底整套（纯回退 0.2.51 未提交改动一并作废）。新做法只有铺底一件事：商品列表延伸到 decor 底边从 Dock 后过、下内边距补 Dock 那截末项停 Dock 上方；结算栏按全选/合计/结算文案认整行钉 Dock 上方 4dp（绘制前钉位，出现即抬高位）；根高度不改、页面不缩；切走完整还原列表高/内边距/结算位移。淘宝角标/逛逛收起/官方 iconfont/底色/领券横条保持现状。诊断行含根顶/根底/decor底/dockTop/feed高/结算行底/目标底/位移/已还原。
- 验证：javac 全源码 598 源 17 个既有依赖错误（设置 10+鸣谢 7）与基线一致、淘宝零错误；git diff --check 通过。本地未推送未发行未真机验证，完整编译靠 CI。风险：结算行若 Weex 自绘无原生文字则认不到（诊断行「结算行未认到」），届时不缩根兜底、需另议；列表延伸与宿主重排打架靠布局守卫登记。真机验：结算栏完整停 Dock 上方 4dp 可点击、Dock 后透商品内容无白带黑带、窗口不砍半、列表滚到底末项在 Dock 上方、切走还原、领券横条不受影响。

## 未发行记录（2026-12-21 本地）抖音删移植代码自己重写
- 用户 12:48「删掉它的然后自己重新写吧，因为他的有些东西我不需要」。删除整个移植层 src/io/github/offlineglass/（35 文件：抖音适配 26 + GlassShim/AppVideoBackdrop/config/compat/rendering），别家控制器里运行时走不到的 DouyinBridge 死引用块一并摘除（编译必需，不改别家逻辑）。
- 自家重写 apps/douyin/：新增 DouyinPageLogic（认栏语义打分预算4000/深度16、压底色、页面门控、控件固定抬 Dock 上方 4dp）；控制器单层 preDraw 节流驱动，删永久 200ms tick/双 25ms 快泵/竖条逐帧跟随；采样门控商城/团购/侧边栏/评论面板/消息输入/主页停采，评论面板/侧边栏恢复原生；竖条四颗全认到且抓图墨迹非空才罩玻璃，缺颗不罩。
- 本地未推送未发行未真机验证，完整编译靠 CI。真机验：冷启动封面不卡、Dock 挂载、五格图标完整背后不漏原生轮廓、竖条四颗齐、控件停 Dock 上方 4dp 可点、评论面板恢复原生、商城停采不卡。

## 未发行记录（2026-12-21 本地）电信最先分发实验
- 用户 06:16 问电信壳检测「怎么弄」。WxEntry 分发链电信改字面量包名 `com.ct.client` 最先分发，进电信入口前不求值任何别家 Assets.PKG；点到点只动分发（WxEntry）+本记录，未动 apps/telecom/ 逻辑、未抄别家。判读：能开=分发链别家类痕迹触发；还闪=与分发顺序无关，指向壳扫 LSPosed 注入本身，模块侧只能靠系统层隐藏或电信不勾作用域。口径：各家 PKG 是编译期常量、比较本就内联字面量，Assets 类未必真被装载；且电信入口/控制器经 Hosts 门面仍会碰 HostRegistry（21 家 Adapter 登记），本实验只排除分发顺序这一变量，不等于进程里零别家类。本地未推送未发行未真机验证，等用户点头再发。

## 0.2.59（2026-12-21）电信恢复 0.2.47 能用版+抖音淘宝拼多多按以前恢复+番茄三处+设置状态卡（用户 05:49 弄完直接发）
- 电信（只动 apps/telecom/，点到点不抄别家）：用户「恢复到很久以前能用的，就是完全去掉底色后的搁几版吧」。底色完全去掉约 0.2.41-0.2.44（用户 12-19 03:50 确认去除），搁几版取 0.2.47（ba60a0d0）电信逻辑恢复：入口/控制器/Chrome/Adapter/HostChrome/LiquidTabPort 回那版（包名改 hoverbar），二分极小入口与 TelecomEntryImpl 删除，Dock 正常挂钩子。图标保留现行官方位图（Glyphs/OfficialBitmaps/HostIcons/ShapeKit/Assets/DockIcons 不回退，用户已确认位图不是闪退因、打开过）。适配现行接口：删已移除的 setAccent 调用。javac 603 源 100 既有依赖错误、电信零新增。
- 抖音 layer.view() 挂载恢复、淘宝恢复等量补下边距、拼多多扫描跳自家玻璃层（898b728a）。
- 番茄点 tab Dock 不见、编辑少删除、书城连接处底色（e2abf3f9）。
- 设置状态卡判活信号+每秒重查（f45ae8f1）。
- 完整编译靠 CI，真机待验：电信能开 Dock 挂、抖音 Dock 出现、淘宝结算栏、拼多多三按钮、番茄五格/编辑五控件/书城连接、状态卡及时。

## 0.2.58（2026-12-21）抖音渲染器兜底看门狗+电信极小入口+QQ铺底+淘宝顶锚定+拼多多深扫+番茄书城/编辑页+预览比例（用户 05:02 批准发版）
- 抖音：渲染器抛异常切兜底、挂载后步骤隔离防 detach、重试耗尽 5 秒看门狗强挂、版本标记日志；04:54 日志实证两套渲染器都没起来。
- 电信：入口极小化、实现拆 TelecomEntryImpl，类装载/二分双写标记定罪；仍只装载不挂钩子、Dock 不挂。
- QQ 频道/联系人/动态：铺底下钻内层、祖先裁剪放开、paddingBottom 归零、门槛放宽，诊断加已延高底边。
- 淘宝购物车：根顶锚定结算栏停 Dock 上方，补 MarginLayoutParams 与 Relative 规则还原，诊断加 lp/根顶根底。
- 拼多多三界面右下钮：DFS 深扫、alpha 救援放宽纯图标钮、成组收紧回原生位置，诊断带候选。
- 番茄：书城只扩外层/视口不钉嵌套内容层（翻列表加载新书）、内容铺满 Dock 后面、书架编辑整段恢复原生高度与管理栏文字。
- 设置主题预览：关官方栏导航内边距、撤 54dp 硬锁，预览比例与实际一致。
- 发行标题/APK 前缀改 HoverBar（workflow 网页改 98ad126，build.sh 同步 hoverbar- 前缀）。
- 完整编译靠 CI，真机待验；以下未发行记录为本版内容来源。

## 未发行记录（2026-12-21 本地）番茄点tab Dock不见+编辑少删除+书城连接处底色
- 用户 05:40「点击tab的时候dock正常不见了/直接不见了」，截图 10084 书架编辑底部只剩四个、最右「删除」没了，补充书城底色出来连接处没像原生连起。最新日志 device-log 上传 2026-12-21 05:41:25、共 441 行，番茄仅 05:40:50 一条「底栏底色摘掉 底栏上方装饰 View 1280x65」，无显隐/心跳行——日志不能定罪，以下按代码审计修，真机为准。
- 点tab不见：选中格自绘常读不到/滞后，shownSelected 停在书架(3)/我的(4) 时点别格，manage/expand 格门槛按旧格放行在新页误判收 Dock，收起后 refreshTabs 不跑旧格刷不掉。修：onTab 当帧同步 shownSelected=点的格、清 manage/expand 闩锁与判据缓存、切页窗 1.8s 内 manage/expand 软判据不收（真进编辑/展开有按下闩锁同帧收）；coversBarHides 关掉——内容已铺 Dock 后面，底栏带采样摸到整页内容是正常态、结构性误判。
- 编辑少删除：manage 判据去掉 shownSelected==3 门槛（文案专属、400ms 节流，全格探），编辑期 tick 与进编辑同帧按操作文案（找相似书/移动至分组/分享至广场/加入桌面/删除）逐个还原控件及祖先 alpha/visibility/translation 并移出遮罩登记，五控件完整。
- 书城连接处：顶部 clipBounds 底边按扩高前旧高钉死，页根扩到屏底+栏高后内容被裁在旧底边、下面露底色；且已扩页根 padding 归零后不再进候选、clip 永不刷新。修：clipBounds 只裁顶部、右/底放开；已扩根每趟复核；Compose 视口本体不被滚动保护挡扩高（扩视口不扩滚动内容，书城加载新书的嵌套不钉保留）。
- 只动 apps/fanqie 三文件。javac 全源码 100 个既有依赖错误、番茄三文件零错误行；git diff --check 通过。本地未推送未发行未真机验证，完整编译靠 CI。真机验：逐个点五格 Dock 不消失、书架编辑五控件齐全含删除、书城 Dock 后内容连到屏底无底色带且翻列表能加载。

## 未发行记录（2026-12-21 本地）抖音不识别定罪：DockLayer 外壳被当 View 判死
- 用户 05:34「抖音还是不识别dock，怎么回事啊，没换以前都能识别」，0.2.58 已装。最新日志 device-log 上传 2026-12-21 05:33:32、内容 05:32:30-05:33:27 共 440 行（437 行抖音），覆盖本轮：入口心跳、主页 attach、认栏开始模块版本=0.2.58、2.2 钩子已装，随后每轮「Dock 挂载失败 两套渲染器都没起来 layer=com.hoverbar.app.IsoDock@...」，先挂载 tries=3、重试 40 次、看门狗强挂全走同一失败，无先挂载/已挂载行。
- 根因：IsoDock/FallbackDock 都是 DockLayer 外壳、本身不是 View，真正视图在 layer.view()（其余 20 家全用 layer.view()）。上游移植后的抖音控制器把 layer 当 View 用：挂载判据 !(layer instanceof View) 把建好的 IsoDock 当失败判死，layer 非空又轮不到 Canvas 兜底，看门狗强挂同一条路也死。没换以前双系统走通用控制器用 layer.view() 能挂，与用户对照一致。认栏 root_view 认不到不是主因——先挂载本就不等认栏，死在挂载判据。
- 修（只动 apps/douyin/DouyinDockController）：挂载判据改 layer==null||layer.view()==null（IsoDock view 为空先降级走兜底），layerView=layer.view()；同类误用全改 view()：onResume 孤儿检查、坐标转发跳自家层、tick 孤儿挂回/提层、isVisible/show/hide、detach 摘视图。抖音分类其它文件无同类误用（grep 核过）。
- 真机验：强停抖音打开，Dock 应先挂出现、五格能切；日志应见「Dock 先挂载」或「已挂载」，不再刷两套渲染器都没起来。本地未推送未发行未真机验证，完整编译靠 CI。

## 未发行记录（2026-12-21 本地）淘宝购物车恢复 3668c1a 等量补下边距（以前不压的口径）
- 用户 05:35 补充淘宝还是压结算栏，05:36 强调没问题的改坏了改不回去、淘宝以前不压、按以前能用的恢复不要绕新路。最新日志 05:33 上传无淘宝段（440 行里 437 行抖音），本条按 git 历史对照恢复、非新日志定罪。
- 历史对照：缩视口抬结算栏 1786cb83（0.2.49，padding 版 0.2.47 日志实证不认）；3668c1a（0.2.55）截图量测结算底边约 2456 正停目标线 2460、Dock 上沿约 2186 比公式 2473 高约 287px，根因只缩高不补占位父布局总高跟着缩、原生栏连带上移 Dock 跟随压结算栏，改等量补 bottomMargin。2026-12-21 02:19 用户取消该补偿（48b8cb6f），04:38 截图仍压——取消的正是防 Dock 被拉上去的那截；顶锚定（c08f6d57/031187fc）只管根底边上移，管不了父布局总高。
- 恢复（只动 apps/taobao/TaobaoChrome）：TB_CART_ORIG_MARGIN 锁存原下边距，applyCartHeight 写高同时等量补 bottomMargin（原边距+原高−desiredH，四处入口同走），切走购物车还原原边距，诊断行加补下边距；顶锚定保留。真机验购物车结算栏完整停 Dock 上方、Dock 停原生位、底部无黑带。本地未推送未发行未真机验证，完整编译靠 CI。

## 未发行记录（2026-12-21 本地）拼多多三界面按钮扫描跳自家玻璃层
- 用户 05:38 补充拼多多那几个按钮也还是。最新日志 05:33 上传无拼多多段（440 行里 437 行抖音），按代码审计+历史口径修、非新日志定罪。目标底边保持原生栏上沿上方 4dp（35d14800 原生位置口径不动）。
- 漏洞：悬浮钮 DFS 扫描不跳自家玻璃层，pollLast 从 decor 末子层（玻璃层）先钻，Compose 树烧掉 8000 遍历上限，宿主深层钮扫不到——与日志上抬 0/1/2 横跳同形。视频控件扫描早有 com.hoverbar.app 跳过口径，悬浮钮扫描漏了。
- 修（只动 apps/pdd/PddChrome）：扫描跳过 com.hoverbar.app 类子树。真机验首页/消息/个人中心三界面右下钮都在原生位，日志上抬数稳定不横跳。本地未推送未发行未真机验证，完整编译靠 CI。

## 未发行记录（2026-12-21 本地）设置状态卡不及时：判活改宿主活动信号+每秒重查
- 用户 05:30 截图（0.2.58 应用页）：明明启用模块状态卡还显示「未检测到运行 待勾选」；05:31 补充关了也会不及时。
- 根因：LspStatusCard 的 active=remember(log){日志非空} 只在进页面算一次、永不重查；且判据是日志文件有没有内容——改名重装日志清零/日志开关关着时启用了也报未检测，关掉后旧日志还在永远报已激活，两个方向都不及时。
- 修（只动设置：GlassDockMiuix/SettingsHost/LogBridge/SettingsProvider/DockPrefs/LogStore）：宿主经 SettingsProvider 读设置时 Provider 在模块进程打判活戳 last_host_seen_ms（外部 UID 才打防自证、5 秒节流、不 bump settings_rev）；状态卡信号取判活戳与日志 mtime 之新，2 分钟内算在跑，每秒轮询重查，进页面/回前台都及时；离开过前台后信号过期才翻回未检测，一直盯着设置页不自翻。日志清空回拨 mtime 防误报。
- 口径：LSPosed 里开关本身不产生信号，启用后打开任意一家宿主约 1 秒翻已激活；关掉后须重启宿主（旧进程里模块仍在跑本就不算关），信号过期（≤2 分钟）翻回未检测。完整编译靠 CI，未真机验证，本地未推送未发行。

## 未发行记录（2026-12-21 本地）番茄书城翻列表加载不出新书：嵌套内容层逐层钉高
- 用户 04:57「番茄书城翻列表老是加载不出来新书籍，是不是压住东西了，书架和我的都可以加载出来」，并要求重新看日志。最新日志 device-log 上传 2026-12-21 04:57:52、内容 02:25-04:57（1111 行），覆盖本轮：番茄段 04:54:53-04:55:34，QQ 末条 04:57:44，抖音末条 04:54:10「认栏重试 tries=39 失败=两套渲染器都没起来 layer=IsoDock」，淘宝末条 04:55:27 购物车诊断，拼多多末条 04:54:51 心跳，支付宝末条仍 02:33、电信/Instagram 本份无行。
- 番茄证据：书城（格0）诊断候选 46、已扩 1~17、跳过滚动内=0，BookMallCoordinatorLayout/FrameLayout 内容区补到 2620、DetectTouchEventFrameLayout padTop=425 高 2620；我的（格4）跳过滚动内=4~6、ParentNestedScrollView 被认。判读：书城滚动不在 View 滚动容器里（Compose/Coordinator），insideVerticalScroll 保护认不出，整宽高内层被 FanqieChrome 逐个扩高+FanqieLayoutGuard 钉死高度/paddingBottom，控制器 growContentToBottom 同样逐层补高钉守卫；宿主翻列表加载新书要把内容层长高，写回被守卫改回钉死值，新书进不来。书架/我的内容层在滚动容器里被跳过，所以能加载——和用户对照一致。压住的不是挡板（只盖原生栏一条、三页同有），是高度钉子。
- 修（只动 apps/fanqie/FanqieChrome+FanqieDockController）：两条铺底路都只扩最外层页根和 pager/Compose/滚动视口本体，嵌套在已扩外层里的非视口整宽高层不扩不钉、以前钉过的当场还原原高注销守卫；外层没扩成也算边界。诊断行加跳过嵌套数+已扩层类名，下份日志可判已扩层是否只剩外层/视口。顺带修 3760d288 在 applyInner 留的未定义变量 manage（改 st.manage），否则编译不过。
- 误伤面：内层固定高层不再被拉到屏底，书城 Dock 后面可能再现断开/底色（外层+视口扩高、MATCH_PARENT 内层自动填满应覆盖多数）；真机验书城翻列表新书能加载、Dock 后内容连不连、书架/我的照常、编辑页原生恢复。本地未推送未发行未真机验证，完整编译靠 CI。

## 未发行记录（2026-12-21 本地）04:50 上传日志逐家判读+淘宝顶锚定补漏
- 日志 device-log 上传于 2026-12-21 04:50:22，但内容 02:04-04:00 为主（1193 行在 02 时段、03:59-04:00 抖音重试/树转储），04:37-04:50 反馈只有一条 04:49:44 QQ 心跳。上传新不等于内容新：抖音强停后/电信/淘宝/拼多多/番茄/支付宝/Instagram 这轮都没有新行，不能拿这份日志定罪或报修好。
- 抖音：03:59-04:00 认栏重试多轮 tries 0→39、遍历恒 125 无 root_view 无底部候选行，无入口心跳/主页 attach/先挂载/兜底行，与旧进程跑旧代码一致（推测）。本地已改核对在：版本标记、tries=3 真因行、渲染器抛异常切兜底、挂载后隔离、耗尽 5 秒看门狗强挂（c08f6d57/04ec4d58）。下份日志先看版本行。
- 电信：整份零行，无类装载/二分行（0.2.57 二分行只写 LSPosed）。本地极小入口+双写标记在（c08f6d57），下版两行定罪。
- 淘宝：02:18-02:19 购物车诊断视口高 2486→2486、原底 2772、目标底 2460、补下边距 312、结算文字未认到——缩高没让底边上移，顶锚定对症（c08f6d57）。补漏（只动 apps/taobao/TaobaoChrome）：顶锚定旧版只认 Frame/Relative 布局参数，其它 MarginLayoutParams 类型静默不生效，现锁 topMargin=原顶边；Relative 贴父底/贴父顶规则原值锁存、切走还原（旧版 removeRule 不还原）；诊断行加 lp 类名+根顶/根底实际值，下份日志能判根到底停在哪。
- 拼多多：02:20-02:33 悬浮按钮上抬 0/1/2 横跳、量 211/289px、目标底边 2483 原生位。本地 DFS 深扫+alpha 救援放宽+成组收紧+候选诊断在（376eddc7/c08f6d57）。
- 番茄：整份零行。本地书城多扩铺底+编辑整段恢复原生在（3760d288），无日志证据。
- QQ：只有 04:49:44 心跳 显示=1 暂停=1 焦点=0 原因=原生底栏被宿主隐藏，是后台暂停态不是三界面前台证据。本地铺底后半段四漏洞修在（dabc78e3）。
- 支付宝：02:24:31 导航 inset 只归零一次、02:25:08 格=1（理财）底色摘掉后宿主写回。本地 inset 监听 2 秒重装+急扫延长在（376eddc7，已发 0.2.57），本日志是修前段。
- Instagram：02:12-02:14 拖动结束 5 次（2-21 秒长拖）是限时闸修前段；本地拖动清扫限时、采样不降速在（48b8cb6f，已发 0.2.57），无修后证据。
- 验证：git diff --check 通过；完整编译靠 CI，未真机验证。本地未推送未发行。

## 未发行记录（2026-12-21 本地）QQ 频道/联系人/动态三界面底色铺底后半段
- 用户 04:47「还有QQ那三个界面」「你到底查到原因没」。最新日志 device-log 上传 03:59:57、内容 02:04-03:59，QQ 进程整段零行（这轮没打开过 QQ），不覆盖本次反馈；上次实证是 2026-12-20 21:22 日志（频道延高0最近容器无、联系人 RecyclerView bottom2539/2772 已登记延高0、动态延高0），精确高同步+判据放宽已发 0.2.55，用户 0.2.57 仍报底色在。以下为代码审计定罪的铺底后半段漏洞，非新日志实锤。
- 根因链（只动 apps/qq/QqDockController fillContentBottom）：①外层容器填过就不再下钻（filledHere+已登记双挡），外层延高被挡时内层真正停在底栏上沿的容器永远够不着；②延高不放祖先裁剪，祖先停底栏上沿且 clipChildren 默认开，延出去那截被裁，量着到屏底画面还是底色带；③容器 paddingBottom 是给原生底栏留的位不归零，行停 Dock 上沿、带内露容器底色；④底边门槛 band 上方 64dp 贴线（联系人缺口 233px≈66dp），频道/动态容器停更高整条够不着，最近容器=无。
- 修：已延高/命中容器照常下钻，延高量自校正（期望=已施加+当前缺口，越过屏底下一趟缩回，防多层叠加）；祖先链 clipChildren/clipToPadding 放开记账、容器 paddingBottom 归零守卫 ownPaddingBottom 钉住，hide/detach 全还原；底边门槛放宽 band 上方 120dp（整宽+高>=35%屏+顶<=40%屏仍挡卡片），单趟上限 6→12；近失诊断宽门槛 92%→80% 免盲区，铺底诊断加「已延高底边」验延高是否真到屏底（到屏底还有带=裁剪/padding，没到=布局没延）。
- 验证：javac 全源码 604 源改前改后同 50 既有依赖错误、错误集一致 QQ 零新增；git diff --check 通过。本地未推送未发行未真机验证。真机验：频道/联系人/动态三页 Dock 后面内容连上无底色带，日志「QQ:内容铺底」每 tab 延高/已延高底边=2772；误伤面：祖先裁剪放开可能让溢出内容画出界、paddingBottom 归零让列表尾行沉到 Dock 后（铺底本意），切走/hide 还原。

## 未发行记录（2026-12-21 本地）抖音必须修好+电信极小入口+预览压扁+淘宝结算栏+拼多多按钮
- 用户 04:37-04:40：抖音还是不识别「必须给我修好」、电信闪退必须修好、主题预览 Miuix 栏压扁只剩一条线（9997 图）、淘宝购物车 Dock 压结算栏全选合计被挡（10050 图）、拼多多三界面右下钮个人中心不见/消息没到原生位置/首页不确定。日志仍是 03:59:57 上传、未覆盖这轮反馈，无新证据，按全链漏洞逐个堵。
- 抖音（只动 apps/douyin/DouyinDockController）：IsoDock/FallbackDock create 抛异常也切兜底（旧版只处理返回 null，抛错重试 40 次永不出现）；挂载后步骤逐个隔离不 detach 已挂 Dock；挂载显式 VISIBLE/alpha/bringToFront，tick 每 25 拍防宿主内容层埋 Dock；paused 焦点读不到但顶层是自己不卡死 hide，otherOnTop 排除 finishing/destroyed；重试耗尽 5 秒看门狗强挂绕过 Splash/活动名门槛；先挂载行带模块版本。
- 电信（只动 apps/telecom/）：TelecomEntry 极小化——只引用 XposedBridge+框架类，静态打类装载标记、install 打二分标记就返回不挂钩子；全部实现拆 TelecomEntryImpl 同分类，本类不直接引用、类验证不连带装载几十个被引用类（0.2.57 只装载还闪、崩在装载日志前，疑类验证连带）。topActivity 反射转 Impl。能开后下版反射装载 Impl 逐段加回。
- 预览（GlassDockMiuix）：官方 GlassNavigationBar 自带导航栏底部内边距，预览缩放密度 0.445 下按 px 放大成双倍高，硬锁 54dp 又压扁。预览传 defaultWindowInsetsPadding=false 并撤高度锁/圆角裁剪，栏高=官方 54dp×0.445 与实际高宽比一致；实际底栏内边距不变。
- 淘宝（只动 apps/taobao/TaobaoChrome）：购物车根改顶锚定（FrameLayout gravity TOP+锁存 topMargin / RelativeLayout 贴父顶），只写 lp.height 时底锚定父布局缩高底边钉屏底、结算栏沉 Dock 下方；不恢复已取消的下边距补偿。切走还原 gravity/topMargin/高度。
- 拼多多（只动 apps/pdd/PddChrome）：alpha 救援放宽——被自家登记压过+右下几何+钮量级就救（个人中心纯图标红钮无语义旧版救不回）；扫描改 DFS 上限 8000（广度 4000 深层钮扫不到、上抬 0/1/2 横跳）；成组收紧中心距≤24dp 间距≤20dp 防误认低元素带真钮过抬（消息没到原生位置）；诊断行带候选类名@左,底边。目标底边仍原生栏上沿上方 4dp。
- 本地未推送未发行未真机验证，完整编译靠 CI。真机验：抖音强停后 Dock 出现否+版本行、电信能开否+类装载/二分两行、预览四格完整、淘宝结算栏完整在 Dock 上方、拼多多三界面按钮在原生位。

## 未发行记录（2026-12-21 本地）电信二分再砍+抖音版本标记
- 日志 device-log 上传 2026-12-21 03:59:57 覆盖这次反馈：电信整份零行（二分行只写 LSPosed 日志，device-log 无、用户搜不到，install 跑没跑分不清）；抖音 03:59 只有认栏重试（遍历125无root_view）+树转储，无入口心跳/主页 attach/先挂载/兜底行——0.2.57 03:53 发布后抖音进程没重启，跑的还是旧代码，兜底先挂载不在进程里（推测，版本标记下版实锤）。
- 电信（只动 apps/telecom/TelecomEntry）：静态初始化第一件事直发 device-log「[电信] Dock:类装载（静态初始化）」，install 二分行改双写 LSPosed+device-log；直发改字面量包名不加载 Glass。判读：类装载+二分行都有还闪=install 已跑、崩在宿主侧（宿主更新后与模块装载共存问题）；类装载行无=崩在本类初始化之前（WxEntry 分发/类验证/装载本身）。仍只装载不挂钩子、Dock 不挂。
- 抖音（只动 apps/douyin/DouyinDockController）：重试链开始 writeAlways 打模块版本（60 秒节流），tries=3 先挂载未成打真因行。真机须强停抖音再打开才跑新代码。
- diff-check 通过，完整编译靠 CI，未真机验证。本地未推送未发行。

## 0.2.57（2026-12-21）电信二分+抖音兜底先挂载+Instagram拖动限时+淘宝取消裁切+拼多多按钮+支付宝底色导航+设置预览开关行链接（用户 02:35 批准发版，02:36 对账无漏）
- 电信二分定位：入口只装载写 LSPosed 日志不挂钩子，电信 Dock 本版不挂原生底栏原样；能开=崩在钩子段下版逐个加回，还闪无行=崩在装载/类加载。
- 抖音：IsoDock 玻璃层建不起来立刻切 Canvas 兜底先挂 Dock，挂载失败/异常打 writeAlways 日志。
- Instagram 长按拖胶囊：拖动中清扫按设计节拍限时不停扫、采样不降速，治信号连打抢帧不流畅。
- 淘宝购物车：取消 0.2.55 裁切补偿恢复只写视口高，Dock 不再压结算栏。
- 拼多多三界面右下方按钮：带语义悬浮钮判据放宽，个人中心/消息/首页回原生位置。
- 支付宝：理财底色急扫延长（2400ms/深扫8趟），首页下滑导航 inset 监听 2 秒重装治导航底色跑回。
- 设置：主题预览 Miuix 栏高锁定 54dp 等比与实际一致；总开关行与分类行同高、图标文字对齐；关于仓库/协议/更新日志链接与日志上传仓库名改 x59420/hoverbar。
- 对账：发版前逐项核对九项都在本地栈，另发现并修支付宝 INSETS_HOOKED 泛型 Long/Boolean 不匹配一处编译错误。完整编译靠 CI，真机待验。

## 未发行记录（2026-12-21 本地）拼多多悬浮钮/支付宝底色导航/设置预览开关行/仓库链接
- 日志 hoverbar-log-1221-0227（02:04-02:25）：抖音认栏恒遍历125无root_view（先挂载兜底已本地修）；电信零行（二分已本地）；淘宝购物车补下边距诊断在（裁切补偿已本地取消）；Instagram拖动结束5次（限时闸已本地）；拼多多悬浮按钮上抬0/1/2每几秒横跳、量211/289px目标底边2483=原生栏上沿上方4dp，个人中心不见=带语义按钮漏认从没抬起沉Dock后；支付宝理财格底色层02:25:08-09反复摘又被宿主写回、导航inset只02:24:31归零一次。
- 拼多多（只动apps/pdd/PddChrome）：带搜索/回顶部语义的悬浮钮判据放宽——宽度上限120→160dp、位移阈值40→120dp、滚动容器父级不再排除（个人中心搜索钮在滚动页里）、语义深查64→256节点。目标底边仍原生栏上沿上方4dp不动。
- 支付宝（只动apps/alipay）：content导航inset监听2秒节流重装（宿主滚动覆盖监听后首页下滑导航底色跑回，旧版装一次永远返回）；点格急扫0/60/150/300→加600/1000/1600/2400ms，底色急扫窗1500→3000ms深扫4→8趟（理财白底建出来晚于300ms）。
- 设置（GlassDockMiuix）：主题预览Miuix栏高度锁定54dp等比缩放+27dp圆角裁剪，预览高宽比与实际栏一致；总开关行与分类行同高56dp、图标24dp、文字起点52dp对齐（旧行高66dp文字起点68dp）；关于页仓库/协议/更新日志链接与日志上传仓库名改x59420/hoverbar（仓库已改名）。
- 验证：git diff --check通过，完整编译靠CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-21 本地）淘宝购物车取消裁切补偿+Instagram 拖动限时闸
- 淘宝：用户 02:19 图 Dock 压购物车结算栏，「把那版加的裁切取消掉」。取消 0.2.55（3668c1a）加的等量下边距补偿，恢复那版之前只写视口高的口径（applyCartHeight 只写高、原边距记账/还原/诊断全删）；缩视口抬结算栏是更早机制保留。只动 apps/taobao/TaobaoChrome。
- Instagram：用户 02:14 长按拖胶囊还是不流畅。查拖动路径：清扫分频（tick%2/4/5/6/8）按 200ms 轮询设计，但信号 tick 最小间隔 16ms，跨格切页信号连打把 tick 计数加速，清扫实际每 32~128ms 多趟全树遍历抢弹簧帧；barCheckDue 整树扫 findTabLayout 同样被连打；applyGeometry+refreshTabs 每信号拍全跑。改（只动 apps/instagram/InstagramDockController）：拖动中六趟清扫按设计节拍限时（400/1600/1600/800/1200/1000ms，照常跑不停、底色不冒），底栏节点复查拖动中延后（due 保留松手补查），applyGeometry+refreshTabs 拖动中 100ms 限频（选中同步最多晚 100ms，胶囊由触摸层驱动）；采样泵/pushBackdrop 不经闸不降速（用户定过），不拖动时行为不变。
- 验证：javac 全源码 603 源 49 个既有依赖错误与改前基线错误集完全一致、两文件零新增；git diff --check 通过。本地未推送未发行未真机验证，完整编译靠 CI。真机验：淘宝购物车 Dock 不再压结算栏（若底部黑带回来说明边距补偿不能撤、需另议）；Instagram 长按拖胶囊跨格流畅度、拖动中底色不冒、松手选中/角标补齐。

## 未发行记录（2026-12-21 本地）抖音先挂载没出现：IsoDock 失败静默重试不切兜底
- 用户 02:08 发 0.2.56 抖音日志：入口心跳、主页 attach、2.2 钩子已装、认栏重试 tries=9 上游+标签都没认到遍历 125 无 root_view，无「先挂载」行；02:09 Dock 没有出现。
- 判读：先挂载条件本身满足（MainActivity、tries>=3、decor 1280x2772 就绪），install 后半段失败被盖住——抖音是唯一一家 IsoDock.create 返回 null 就 return false 静默重试的，FORCE_FALLBACK 只在 tick isBroken 置位永远走不到；其余 20 家 IsoDock null 立刻切 FallbackDock。且 lastFail 停在 findBar 旧文案、挂载异常 warnOnce 只打一次，日志只见认栏失败不见挂载失败。
- 改（只动 apps/douyin/DouyinDockController）：IsoDock null 立刻切 Canvas 兜底并 writeAlways 打行；两套都没起来写 lastFail+writeAlways；install 异常写 lastFail+writeAlways（tries+异常），半挂 shield/layer 摘掉（已 ALL.put 走 detach 停 poll 防孤儿挂回），防全屏可点 shield 留 decor 挡触摸、重试叠加。
- 验证：git diff --check 通过，完整编译靠 CI。本地未推送未发行未真机验证。真机验：抖音打开 Dock 应出现（可能是 Canvas 兜底样式），日志看「Compose 玻璃层没起来改用兜底/先挂载/挂载异常」哪行。

## 未发行记录（2026-12-21 本地）电信二分定位：入口只装载不挂钩子
- 用户 02:02-02:08：电信不会出日志、LSPosed 日志无装载行、作用域肯定勾选、关掉作用域不闪退开着闪；问确定能获取到日志吗，同意二分定位（先只装载不挂钩子，能开再逐个加）。
- 改（只动 apps/telecom/TelecomEntry）：install 只写一行 LSPosed 日志「[电信] Dock:二分装载（只装载不挂钩子）进程=...」就返回，不调用 installInner——不挂崩溃 handler/Application.attach/onCreate/Activity 生命周期/内容信号/触摸/startActivity/窗口颜色/弹层等任何钩子，不跑心跳直发/文件开关/专属 hook/IsoDock 模块路径，电信 Dock 本版不挂、原生底栏原样。installInner 及全部钩子代码原样保留，下版逐个加回不用重写。
- 判读：能开且日志有二分装载行 = 崩在钩子段，下版逐个加回；还闪且无二分装载行 = 崩在装载本身/类加载（WxEntry 分发链或 TelecomEntry 静态初始化之前）；还闪但有二分装载行 = 装载后宿主自崩或与模块装载共存问题，再看 LSPosed 栈。
- 验证：git diff --check 通过，完整编译靠 CI。本地未推送未发行未真机验证，等用户点头再发。

## 0.2.56（2026-12-21）改名 HoverBar+新图标+电信加固+抖音恢复先挂载（5 个本地提交）

### 改了什么
- 改名 HoverBar（悬浮栏）：显示名、包名 com.hoverbar.app、代码路径、keystore 名全改，旧名零残留（仓库地址与 CI secret 名除外）。必须卸载旧版再装，LSPosed 重新启用勾 21 家。
- 应用图标换黑底白色极光弧（纯色背景），磁铁图标删净。
- 设置主题预览 Miuix 底栏照 Liquid 算法对齐比例，不再显高。
- 电信闪退：入口 install/attach 整体全包异常不拖崩宿主、八钩子逐个隔离、装载第一行写 LSPosed 日志分清没装载还是装载后崩；心跳与里程碑同步写 LSPosed 日志。
- 抖音不识别：恢复换上游前先挂载口径，挂载不等 root_view，认不到原生栏也先几何挂 Dock、点击五格坐标转发，后认到再压原生；补旧结构兜底与其它窗口根搜索；入口心跳直发不静默丢。

### 验证
- 本地 git diff --check 通过；完整编译靠 CI。真机待验：卸载旧版装 HoverBar 后勾作用域，抖音打开约 1 秒 Dock 出现且五格能切页，电信打开是否还闪退，设置主题预览比例。

## 未发行记录（2026-12-21 本地）电信入口加固+抖音恢复先挂载
- 用户 01:41「以前都能正常，现在不正常盯到关键点就好了」、01:45 电信位图肯定不是崩因（他打开过）、问电信怎么办。关键点：抖音换上游前先几何挂载、root_view 只压原生栏，换上游后 root_view 认到才挂，41.6.0 的 root_view 不在搜的树里（遍历恒 125 无底部候选行）永远挂不上；电信 0.2.50 能开、0.2.52 首报闪退、日志整份零行，崩点在 Application 建好之前或模块没装载，位图排除。
- 电信（只动 apps/telecom/TelecomEntry）：install 装载第一行先写 LSPosed 日志（不依赖 Context/广播/文件开关），下份日志分清没装载还是装载后崩；install 与 attachToApplication 整体全包 try，模块异常不拖崩宿主（之前 install 本体没包，钩子安装抛错冒泡到分发层且其余钩子全跳过）；八个钩子安装逐个隔离；崩溃 handler 交回原 handler 全包、无原 handler 时按默认行为杀进程防僵尸。启动路径审计：电信分类无 static 初始化块，Application 前只跑心跳直发/文件开关读/专属 hook（默认空实现）/框架类钩子，全部已 try 或本次全包。
- 抖音（只动 apps/douyin/DouyinDockController）：恢复先挂载——MainActivity 重试 3 次（约 0.9 秒）上游/标签/结构都认不到原生栏也先按几何挂 Dock（bar=null，Splash 不先挂免盖启动页），tick 继续找栏、后认到再压原生并打 writeAlways 日志；原生栏被摘回先挂状态不摘 Dock；先挂状态 shield 盖底部条、格子点击按五格坐标派发给 decor 下层子 View、选中态先跟手指。认栏补旧口径纯结构兜底（整宽贴底恰 5 格、至少 4 可点、每格约五分之一宽，等宽约束防误认控件行）；decor 认不到再搜其它窗口根（限频 2 秒）。
- 误伤面：抖音先挂状态显隐只跟主页活动+无其它活动压顶，原生栏隐藏的同活动页面（评论/直播间）Dock 可能多显示，后认到原生栏即恢复跟原生显隐；坐标转发若原生栏不在 decor 子树则无人消费、日志可见。电信全包只吞模块自身异常，宿主崩溃栈照常捕获交回。
- 验证：javac 全源码 603 源 100 既有依赖错误与基线错误集完全一致、两文件零新增；git diff --check 通过。本地未推送未发行未真机验证，完整编译靠 CI。真机验：抖音打开约 1 秒 Dock 应出现、点五格能切页，日志看「先挂载/后认到/坐标转发」；电信打开看 LSPosed 日志「装载」行与 device-log 心跳/栈，闪退是否还在。

## 未发行记录（2026-12-21 本地）电信闪退/抖音不识别：最新日志无栈无树，诊断存活补强
- 用户 01:15 报电信还是闪退（之前没问题突然闪退）、抖音还是不识别 Dock（之前都可以，换上游 LiquidTab 后一直不行），01:16 让看最新日志。拉 logs/device-log.txt：上传于 2026-12-21 01:15:43 是这次的，但内容 12-20 21:04 至 12-21 00:44 为止，00:44 后无新行进日志。电信整份零行（无入口心跳/attach/Application已建/首个 Activity/崩溃栈），抖音整份一行（12-20 22:42:33 非主页活动 FlowPageActivity），无入口心跳/主页 attach/认栏重试/抖音树。0.2.55 两家诊断都没进这份日志，根因不能定罪，不猜修判据。
- 推测（未证实）：两家进程可能没在日志窗口内冷启（旧进程跑旧代码）、或模块没装载进电信进程（作用域）、或心跳广播没送达。抖音 22:42 那行证明当时模块在抖音进程内且日志通道通，但主页 attach 没出现。
- 改（只动 apps/telecom、apps/douyin）：抖音入口心跳照电信 0.2.55 口径借 system context 直发（旧路装载时无 Context 静默丢）；抖音主页 attach/认栏耗尽/抖音树开始转储标记改 writeAlways，verbose 同步失败也不吞；电信心跳与 Application attach 里程碑同步写 LSPosed 日志，广播丢了也能证明装载没有。
- 验证：git diff --check 通过，完整编译靠 CI。本地未推送未发行未真机验证。下次真机：强停电信和抖音后分别打开（抖音停主页等 15 秒），再打开 HoverBar 设置触发上传，看电信心跳/栈与抖音树。

## 未发行记录（2026-12-21 本地）改名 HoverBar（原 Aurora Dock）
- 用户 2026-12-21 01:07 选定新名 HoverBar（悬浮栏），要求包名也改、该改的地方都改、别漏地方；01:08 确认继续改完。显示名 HoverBar，新包名 `com.hoverbar.app`。
- 改：代码包路径 `src/com/aurora/dock/` → `src/com/hoverbar/app/`，keystore `aurora.jks` → `hoverbar.jks`（同一把钥匙，签名不变）；全仓文本替换包名与旧名（含 namespace/applicationId、Manifest、广播 action、Provider authority、LSPosed 入口、proguard keep、反射类名字符串、app label、设置/关于标题、日志 tag 与上传头、module.prop、注释与文档、构建脚本与 CI 配置、工具脚本）；README 用已定稿 28 行版改名落入。
- 保留残留（外部/历史）：仓库地址 `github.com/x59420/aurora-dock` 与日志上传仓库名常量（仓库名不改）、CI secret 名 `AURORA_KEYSTORE_PASSWORD`（GitHub 仓库 secret，workflow 已映射到新环境变量名）、STATUS 历史发行记录。
- 注意：改包名后下一版真机必须卸载旧版再装，旧版设置和日志清零，LSPosed 里重新启用模块并勾选 21 家作用域（分身空间同理）。
- 验证：全仓残留审计（aurora/Aurora/com.aurora，上述保留除外）与 git diff --check 见提交说明。本地未推送未发行未真机验证，完整编译靠 CI。

## 0.2.55（2026-12-20）0.2.54 真机问题批量修复+抖音/电信诊断（17 个本地提交）

### 改了什么
- 抖音不识别：认栏耗尽转储下四分之一视图树诊断（判据不变，抖音 41.6.0）。电信闪退：心跳装载当刻直发+Application.attach 里程碑，崩在 Application 建好前也能留栈。
- 设置：主题预览 Miuix 底栏改扁贴近实际比例；底栏拖动高亮按覆盖比例（照一半显一半，Miuix/Liquid 实际栏+预览）；总开关文字改回分类行大小。
- 淘宝购物车底部被裁：缩视口等量补下边距，结算栏高度不动。快手五件：商城领券条不透明+白底摘除、精选采样双缓冲防错位、评论 Dock 收起、非全屏视频/图文不延伸防拉伸；精选整页恢复原生只不动采样。拼多多多多视频底部黑带：内容铺满屏底+控件回原生位，采样不动。
- 番茄我的往上滑不动、书架筛选标签被书盖、书城顶部连成一体被拆。QQ 频道/联系人/动态三界面底色铺底。YouTube 点搜索残留闪：手指落下当帧预收。Instagram 长按拖胶囊卡：清扫降频不停、采样不降速；首页＋创作页 Dock 经常跑出来修复。

### 验证
- 本地 git diff --check 通过；完整编译靠 CI。真机待验：上述各家问题（用户 2026-12-20 21:43 批准发版）。

## 未发行记录（2026-12-21 本地）应用图标换极光弧
- 用户 00:30 选定 v12 的 1 号（黑底白色极光弧，纯色背景；00:31 说看着像眼睛、随即说不用避开，原样落地），替换磁铁图标。
- 改：五档密度 ic_bg 纯色 #111318、ic_fg 白色极光弧整幅放进 108dp 画布中央 72dp 可见区（弧形按选定预览图原样提取，桌面遮罩下与预览一致）、旧式 ic_launcher 同图直缩；磁铁资源与 tools/gen_magnet_icons.py 删净，换 tools/gen_app_icons.py base64 还原 15 个 PNG，build.sh 同步改指向。STATUS 历史条目里的磁铁字样是已发行版本记录、保留。
- 验证：实际显示合成图与选定预览并排回读一致（workspace/scratch/app-icon-aurora-arc-actual-preview.png）；还原脚本跑后 15 文件 md5 全同；除 STATUS 历史外全仓 grep 磁铁/magnet 零命中；git diff --check 通过。本地未推送未发行未真机验证。

## 0.2.54（2026-12-20）0.2.53 真机问题批量修复（21 个本地提交）

### 改了什么
- 丝目「我的」最后一行滑不上来。YouTube 首页上滑改收起成按钮、页脚隐私权政策消失。快手商城底色/精选采样/频道切换导航栏跳/商城卡片保持抬高不透明、评论区变窄/细长/输入框消失/半截全恢复原生。抖音仍不识别 Dock 认栏放宽+失败诊断。阿里云盘＋、联通红按钮抬高固定 Dock 上方 4dp。电信点开闪退捕获补齐+位图容错。
- 番茄书城/我的滑动 Dock 消失、橙钮三页对齐、三横杠同帧收起、书架编辑原生操作栏恢复、闪退（ViewPager2 页面精确高）修复。拼多多右下钮恢复原生位+个人中心恢复显示、领券采样提速、首页滑动隐藏导航栏底色、多多视频整页恢复原生+评论能点开。京东逛原生胶囊轮廓压掉。淘宝购物车窗口砍半、首页抬高横条切回变透明。

### 验证
- 本地 git diff --check 通过；完整编译靠 CI。真机待验：上述各家问题（用户 2026-12-20 14:43 批准发版）。

## 未发行记录（2026-12-20 本地）Instagram 拖动底色清扫不停：降频照常跑
- 用户 21:41「还是别停吧」——拖动期间底色清扫别停，怕底色冒出来（a683ed8 停急扫、22a63b7 采样不降速之后）。撤掉停扫，拖动卡改降频治：拖动中只压 baseUrgent（急扫窗每拍豁免分频多趟全树遍历是抢帧主因），reclear/takeOver/suppress/maintain/mask/purge 六趟改走平时分频 tick%2/4/5/6/8 照常跑（沉降窗内也跑，门加 dockDragging），底色不会冒；deep 深扫拖动中不跑、deepLeft 不消耗，松手恢复 800ms 急扫 deep 2 拍补上。
- 误伤面对账：底色——清扫不停只降频，松手急扫补深扫；采样——泵不降速，且 perfSettling 不再含拖动，backdrop pump/barCheck 不再被拖动误停；点格急扫——只压按下 Dock 本体 4 秒内，点格切页急扫窗照常（松手即恢复）；角标——refreshTabs 拖动中沿用缓存/图标不重建保留，松手恢复逐格扫。视频层不健康重扫放宽 300ms 保留（非采样非清扫）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版长按拖胶囊跨格看跟手是否顺、拖动中底色是否冒、松手底色是否补清；日志对「Instagram Dock拖动结束 清扫降频不停」行。

## 未发行记录（2026-12-20 本地）Instagram 首页＋创作页 Dock 经常跑出来：容器指纹续收
- 用户 21:37「首页左上角+收dock还记得吧，现在能收但是经常跑出来」（0.2.54 真机）。最新日志 21:37:52 上传覆盖：21:36:56/21:37:00/21:37:02/21:37:25/21:37:26/21:37:31 反复「点击同帧收起 top=true opener=true y=152」，1~2 秒后「点击未开面板，自愈摆回」，间杂「显隐在抖，5 秒内保持显示」「被页面判据卡住放回来」；面板近失 bottom_sheet_camera_container 1280x2620@152 geo=true content=false，「创建页开着续收」从没打过。
- 根因：0a9fdd4 的续收只认 camera 容器有内容，内容闸恒 false（不可见祖先整棵剪+预算 600，相机内容挂包装层下/树深认不到），1.2s 复查必摆回；自愈 reviveIfStuck 不认点击锁存、抢着放回，flips 攒满抖锁，三路打架 Dock 就在创作页上跑出来。
- 改法只动 apps/instagram 两文件：点＋当刻（宿主监听器之前）记相机容器子树指纹基线，复查三证据任一续收——容器有内容（内容检测改深搜不剪不可见祖先、预览面整宽算内容、预算 8000）/指纹异于基线（内容进来了）/原生底栏已被宿主藏掉；指纹变回基线且底栏在位才摆回，返回键/左上关闭走 showFromBack 清账。awayStillTrue 认点击锁存、自愈不抢放；点击同帧收起不计 flips 不点亮抖锁。60s 上限不变。
- 验证：git diff --check 通过；本地 javac 全源码 603 源 100 个既有依赖错误同基线、Instagram 零新增；完整编译靠 CI。本地未推送未发行未真机验证：下版点首页＋看 Dock 是否一直收着、关创作页是否当场回来；日志对「创建页开着，Dock 续收（…）」证据行。

## 未发行记录（2026-12-20 本地）Instagram 拖动静默复核：采样泵不降速
- 用户 21:39「我就怕又会有延迟那些了呀」，怕 a683ed8 拖动期间采样降速 25ms→120ms 又带来采样延迟/位置不对。复核结论：拖动卡主因是跨格急扫（每格触发 1.5s 急扫窗、信号 tick 50ms 每拍多趟全树遍历 reclear/takeOver/suppress/maintain/mask/purge）+ refreshTabs 角标图标重建；采样泵 25ms 是 IG 可见时恒定背景负载（画条带+合成，YouTube/快手/番茄/抖音快泵也有），不是拖动独有，且 IG 玻璃背景主要靠 TextureView painter 实时带纹理、位图泵只垫底。日志里拖动时采样帧龄涨到秒级是层认丢/sampler 无帧，泵速降不降都出不了新鲜帧。
- 改法只动 apps/instagram 两文件：撤掉采样泵 gap 降速（拖动中照常 25ms 一泵，采样速度和平时一模一样）；只保留视频层不健康重扫放宽并从 600ms 收紧到 300ms（重扫是层认丢时找视频层的 8000 节点全树扫，不是采样本身；松手立刻恢复 100ms，层重认最多晚一拍）。停急扫、角标缓存、松手补 800ms 急扫不变。
- 验证：见提交说明。本地未推送未发行未真机验证：下版长按拖胶囊看跟手是否顺、采样帧龄是否不再秒级；若仍卡，日志拖动静默行对帧龄再分清。

## 未发行记录（2026-12-20 本地）Instagram 长按拖胶囊有点卡：拖动期间停急扫+采样泵降频
- 用户 21:35「Instagramdock长按拖动的时候有点卡」，补充「也不知道是不是卡」（不确定卡顿还是跟手/弹簧手感）。最新日志 21:35:08 上传覆盖拖动：21:34:12–21:34:40 选中格 0→4→3→4→3→2→1 连续切格，每格一条底色急扫，采样帧龄从 159ms 单调涨到 6467ms 才重置。
- 实锤（日志+代码）：拖动跨格每格触发切格急扫窗 1.5s（tabSwitchUntil 1.8s），急扫期间每拍（轮询 200ms+信号 tick 50ms）豁免分频跑 reclear/takeOverBand/suppressShellChrome/LiquidTabPort.maintain/maskBandLayers（deep 前 4 拍）/purgeBandCompanions 等全树遍历；同时 TextureView 实时路采样泵 25ms 自驱一泵（1:1 1280x468 画树+合成+推帧，层认丢时 100ms 一趟 8000 节点重扫，右侧竖条采样器同节拍）。主线程被这两路占满，拖动弹簧动画抢不到帧——卡和不跟手同根。嫌疑（未实锤）：采样帧龄秒级说明泵在切格期间没出新鲜帧（层重建/sampler 无帧），玻璃背景滞后也会显得跟手差；弹簧参数本身在共享显示层、这次没动。
- 对照别的宿主（用户 21:36「拖动的时候和别的都不一样」）：急扫窗多数宿主都有、25ms 快泵 YouTube/快手/番茄/抖音也有，单项不独有；IG 是组合最重——textureLive+fastPump 双开且每格页面底带都有活 TextureView（首页/搜索/Reels/主页全是视频面，泵恒 25ms 满速，别的宿主非视频页泵自动降 120ms）、右侧竖条第二采样器同节拍、末格头像重试+角标逐格扫子树在 refreshTabs 每拍跑、拖动跨格宿主整页重建。refreshTabs 沉降门此前只看 perfSettleUntil（松手后才置），拖动中不生效。
- 改法只动 apps/instagram 两文件：触摸旁观按下在 Dock 本体记 dockTouchDownAt，tick 判拖动中（4 秒内）压住 baseUrgent 并置沉降门，急扫重活全停，refreshTabs 角标沿用缓存/图标不重建；backdrop 新增 dragQuiet，采样泵 25ms→120ms、视频层不健康重扫 100ms→600ms，Dock 与右侧竖条两采样器同静默，不停采；松手（UP/CANCEL/多指，Dock 中途收起也结账）恢复快泵并补 800ms 急扫（deep 2 拍）把停掉的底色清扫补回来。长按拖动 ≥400ms 留诊断行「Instagram Dock拖动静默结束 时长= 格=」，下轮日志把拖动窗口与采样帧龄对上分清卡/跟手。
- 验证：见提交说明。本地未推送未发行未真机验证：下版长按拖胶囊跨格看跟手是否顺、松手底色是否补清、点格切页急扫是否照常；日志对拖动静默行与采样帧龄。

## 未发行记录（2026-12-20 本地）YouTube 点搜索画面残留闪：手指落下当帧预收
- 用户 21:32「YouTube点搜索的还是会有画面残留闪一下」（0.2.54 真机）。最新日志 21:30:05 上传，YouTube 段 21:23:54–21:29:55 只有评论弹层收放、搜索判据零命中，点搜索那下不在这份日志里。
- 根因（代码实锤）：708c9b1 锁存只防搜索证据命中后翻转，防不了命中前窗口——搜索页挂载后要等 200ms 轮询+sheetOpen 200ms 扫节流才收，最坏约 400ms Dock 带着首页/Shorts 采样帧挂在搜索页上，就是残留闪一下。
- 改法只动 apps/youtube/YoutubeDockController：触摸旁观 ACTION_DOWN 命中顶栏搜索图标（顶部 15% 屏高内小层 cd=搜索/Search 或 search 资源名可点，点位包含剪枝）当帧 hide 预收 900ms；显隐门桥接期间照常跑 sheetOpen 武装证据锁存、命中交接长期收，轮询不许提前放回；过期没证据自动放回并留日志「搜索预收过期没认到搜索页」分清误点/判据漏认。诊断行「点搜索手指落下，Dock 当帧先收防残留闪」。
- 验证：git diff --check 通过；本地 javac 全源码 603 源 49 个既有依赖错误（与基线同数），YouTube 文件仅既有 DouyinBridge 一处、零新增；完整编译靠 CI。本地未推送未发行未真机验证：下版点搜索看残留闪是否消失、误点顶栏别处 Dock 不误收、搜索返回 Dock 正常回来；日志对预收行与过期行。

## 未发行记录（2026-12-20 本地）番茄书架筛选标签被书盖住+书城顶部连成一体被拆
- 用户 21:18 图（9740 书架页）：顶部筛选标签（全部/阅读/听书）被书封面盖住一半；21:19「原生是书本从它下面过去」。21:20 图（9741 书城推荐页）：「还有这里原生也是连着的」——顶部搜索/频道标签/榜单卡和下面书籍列表原生连成一体一起滚动，现在也被拆开/钉住（和我的页滑不动同类，d6f4f11 只盖了扩高/补高/悬浮抬高三条路）。
- 日志未覆盖：最新 logs/device-log.txt 21:14:43 上传，番茄段末条 21:14:42 我的页，21:18 书架/21:20 书城截图不在日志里。判读靠截图+代码。
- 根因（代码实锤、真机未验）：①放开裁剪是全方向的——expandRoot 祖先/unclipAncestors 把滚动容器自己的 clipChildren 也放开，relax/bleed/pull 等多处 setClipToPadding(false) 把列表顶部 padding（给筛选标签留的位）那道裁剪一并放开，书滚上去就盖到标签上。②还有几条路钻进滚动容器里面改布局：relaxScrollInsets 遍历子树改任意层 paddingBottom、bleedContent 找嵌套滚动容器、pullContentUnder/根层让位给滚动内层负底边距、scanReserve 改滚动内层边距/padding，reapply 每拍把误记的负边距/padding 钉回去——连成一体的内容被拆开。
- 改法只动 apps/fanqie 三文件：新增 relaxClipToPaddingBottom 只放底部裁剪、paddingTop>0 时用 clipBounds 只裁顶部一条（宿主已有别的 clipBounds 不碰），番茄全部 setClipToPadding(false) 入口改走它，还原时清我们设的 clipBounds，诊断行「番茄保留顶部裁剪只放底部 类 padTop」；expandRoot 祖先/unclipAncestors/LiquidTabPort 外壳不再放开滚动容器自己的 clipChildren。relax/bleed 不钻进滚动容器、不动嵌套内层，pull/根层让位/scanReserve 跳过滚动内层，reapply 里误记的滚动内层负边距/padding 还原注销不再每拍钉。滚动视口本体扩高/铺底/橙钮抬高照常。
- 验证：git diff --check 通过；本地 javac 全源码 603 源 49 个既有依赖错误（与 d6f4f11 基线同数），番茄仅既有 DouyinBridge 一处、零新增；完整编译靠 CI。本地未推送未发行未真机验证：下版看书架筛选标签完整在上、书从标签下面滚过，书城顶部搜索/频道/榜单卡和列表连成一体一起滚，我的页照常能滑，底色不回来、橙钮仍在 Dock 上方；日志对「番茄保留顶部裁剪只放底部」行。

## 未发行记录（2026-12-20 本地）番茄「我的」往上滑不动：滚动内容不扩高钉死、连卡片元素不抬高
- 用户 21:15 两图：我的页往上滑那个东西不动了；21:16 补充卡片和那个东西原生死连在一起的。日志 logs/device-log.txt 21:14:43 上传覆盖截图前操作：21:14:36 点第 4 格进我的、诊断页根候选 28 已扩 6~7、右下悬浮上抬 143x143 量 312px。
- 根因（代码实锤、真机未验）：页根扩高/内容补高判据只看整宽高个底边近底栏，滚动容器里面的整宽内容层、WRAP_CONTENT 内容块也中招，扩成精确高并登记布局守卫钉死，等于把和卡片连成一体的内容底边锚在屏底；reapply 每拍按屏高减 top 重钉，目标比现高小也照写截断。右下悬浮抬高同理：滚动树里和卡片连着的元素被抬高量每拍重算钉在目标线，和卡片拆开。
- 改法只动 apps/fanqie 两文件：扩高/补高/祖先扩高跳过滚动容器内部层（ViewPager2 内部 RecyclerView 除外）、番茄不补 WRAP_CONTENT、目标比现高小不写不钉，已误扩的按记账原值还原注销守卫当场松开；滚动视口本体照常扩到屏底铺底不变。悬浮候选在滚动树里量到未抬底边随滚动大幅移动的，判定和卡片死连，立刻还原位移注销守卫拉黑，之后跟卡片一起滚；底边不动的原生悬浮（书架橙钮）照常抬高对齐。诊断加跳过滚动内计数与随卡片滚动不抬高行。
- 验证：git diff --check 通过；本地 javac 全源码 49 个既有依赖错误，番茄改动文件仅既有 DouyinBridge 一处、零新增；完整编译靠 CI。本地未推送未发行未真机验证：下版我的页卡片和下面列表连成一体能一直往上滑、连卡片的元素跟卡片一起走、橙钮仍在 Dock 上方 4dp、底色不回来；日志对番茄诊断跳过滚动内与随卡片滚动不抬高行。

## 未发行记录（2026-12-20 本地）快手精选整页恢复原生
- 用户 21:07 问精选是不是按多多视频口径（整页恢复原生、只不动采样）做的，核查结论只做到一半：控件/评论原生、采样不动，但频道延伸/摘底色/占位回收还在跑（快手没声明 videoPageKeepNative）。21:08 用户决定「恢复原生」，已知代价 Dock 后可能露出原生底色带，用户已接受。
- 只动 apps/kuaishou/ 三文件+STATUS：KuaishouAdapter 声明 videoPageKeepNative（精选判定走既有探针 onFeedCollapsePage，与收起同一证据）；控制器各入口（底色清扫/让位补高/伴生回收/逐帧守卫/占位回收/外壳摘底）本来就挂 h.videoKeepNative 闸，进精选 restoreVideoNativeOnce 还原背景/alpha/让位/补高；Chrome.scan 精选分支挪到 clearChannelBand 之前整段停扫，新增 restoreFeedNative 把已延伸（高度/边距/padding/clip）、bandWrappers 登记摘背景、已抬控件按原值还原并注销登记（绘制前直摘一并停）。采样一字不动；评论恢复原生与 Dock 收起（sheetOpen）不碰；商城/首页/消息/我的页路径不变，商城透明/白底修复保留。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版看精选画面/控件/评论原生、Dock 后底色带是否如预期露出、采样跟手、切回商城/首页延伸摘底色恢复，日志对「快手精选整页恢复原生不延伸不摘底色 还原=N」与「视频区保留原生（快手）」。

## 未发行记录（2026-12-20 本地）拼多多多多视频底部黑带
- 用户 21:03（0.2.54）：「拼多多的多多视频也怎么加了一层底色啊」；21:05 两图（9737/9736）「自己看高度」——评论栏下面一大段灰黑带、Dock 收起圆在黑带里、画面没铺到屏底；「这个界面的东西恢复到原生」「只不动采样」。
- 日志 21:02:16 上传覆盖：21:02:07 进视频让位还原兜底占位=276px，21:02:11 状态主内容底 2496/底栏上沿 2496、父=MainFrameContainerView/#ff1a1a1a。截图量测灰带约 271 设备 px，与占位 276 对上：949510c 缩内容换控件原生位，原生栏被 Dock 替换压掉后占位条露出父容器底色成黑带。
- 只动 apps/pdd/ 三文件：内容改铺满屏底（MATCH_PARENT+下边距 0+下内边距 0 守卫登记，不留占位盖住父容器底色）；底部控件层（评论栏/文案/右侧栏/进度条，几何+语义判据、不含视频面、自家玻璃层不碰）整组上移 reserve 回原生位，相对位置不变，没沉不抬自校准，离开视频整组还原；诊断行「拼多多视频控件回原生位 层=N 量=… 类=…」。采样一字不动。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版看多多视频画面铺满屏底、评论栏/控件停原生位、底部无黑带，日志对控件回原生位诊断层数/类名。

## 未发行记录（2026-12-20 本地）快手精选图文拉伸
- 用户 21:00（0.2.54）：「还有图的那种也会拉伸」——精选图文帖图片同样纵向拉长，不止视频（20:59 图 9734 横屏视频拉长）。f7219be 只守了含视频面容器，图片层不在判据里，频道延伸改 MATCH_PARENT 与控制器补高照样把填满容器的图片撑高。
- 只动 apps/kuaishou/ 两文件：整宽大图判据（宽≥75%屏、高≥35%屏的 ImageView/自定义图片控件，商品图/头像/双列卡片图够不着）；Chrome 延伸分支含大图容器不改高/边距/padding、已延伸还原、只摘背景并打诊断行，贴底分支含大图不清 padding/不关 clip；控制器补高含大图同样跳过并还原已补高。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）快手商城抬高透明+白底、精选采样
- 用户 20:52（0.2.54）：商城抬高的东西变透明（abd7783 修过）、白色底色还在；20:53 补充精选采样有些延迟位置不对、有的采样不到；20:54 点开评论 Dock 没收（没接 sheetOpen，精选保留 Dock 直接返回）；20:55 画面还是拉伸（video=1 播放器容器 h=2629 gap=143 被延伸改高）。最新日志 20:52:26 上传覆盖：商城领券条上抬=1 量=312 本体bg=0 高=124，MallRootListContainer h=2226 gap=124 近失清带=0；精选采样帧龄涨到秒级、停采=true、luma 冻住。
- 透明根因（代码）：abd7783 只在抬高处还原，绘制前 bandWrappers 直摘/enforceFrame/reclear 三条路只有评论闸没有领券闸，还原下一帧又摘且直摘不记原值，之后无原值可还。白底：列表容器底边停 Dock 带中间，它与父链高容器白底未摘。采样：worker 直接往已发布 frame 重画（撕裂/位置错）、PixelCopy 超时复用同一 dest（迟到写入旧页画面）、crop 未算祖先缩放。
- 只动 apps/kuaishou/ 六文件：领券条整棵保护登记（本体+子树+等高背板），摘背景/压 alpha 所有入口同闸救援并移出 bandWrappers；商城高容器只摘背景登记守卫（卡片照常画）；采样双缓冲、超时弃图、crop 累计缩放、失败诊断行（探针/轮/失败轮/超时/帧龄）；评论面板接 sheetOpen（CommentSlide/输入层在屏几何）Dock 收起、关闭回来；含视频面容器不延伸改高、已延伸还原、只摘背景；20:55 补充非全屏视频也被拉伸、不是所有、偶尔有（只有视频面填满容器的才被改高拉长，定比例居中的不拉；加触发诊断行），控制器补高同样跳过含视频面容器并还原已补高。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）电信还是闪退、日志仍零行
- 用户 20:44（0.2.54）：电信还是闪退。最新日志 logs/device-log.txt 20:42:03 上传、末条 20:41:59 微信，整份电信零行、无崩溃栈；0.2.54 装上后日志里只有抖音/微信，电信这次打开没进这份日志（上传在报告前两分钟）。
- fdde848 捕获为什么还没生效（代码）：心跳排队等 attachToApplication 补发，崩在 Application 建好之前队列随进程没；崩溃栈广播同样要 currentApplication，之前只有 LSPosed 日志那份。作用域声明没问题（scope.list/Manifest 都有 com.ct.client），电信无专属 hook，装载期只挂框架钩子。
- 只动 apps/telecom/TelecomEntry.java：always() 装载当刻借 ActivityThread system context 直发广播入队（发送 uid 仍是宿主，ReceiverGuard 照常放行，进程马上死也不丢），拿不到才排队；新增 Application.attach 钩子，宿主 attachBaseContext/onCreate 之前用 base context 补发队列+打 attach 里程碑+重包崩溃 handler。下轮日志应至少有入口心跳/attach/Application已建/首个Activity 里程碑链，崩在哪一步之后一目了然；Java 崩溃栈也走同一条直发。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）淘宝购物车窗口砍半+首页抬高横条变透明
- 用户 14:39-14:40 两图（9701 购物车 Dock 在屏幕中间下面一大片黑、9702 后台卡片窗口只剩上半截）：「你删底色删错东西了吧」；14:42 补充首页抬高的东西从别的页面切回首页有时变透明。最新日志 14:40:11 上传，淘宝段 14:39:00-14:39:58 覆盖两图。
- 购物车根因（日志实锤）：14:39:35 玻璃 Rect(78,2161-1202,2369) 原生栏 (0,2031-1280,2213)，同秒原生栏 (0,1368-1280,1550)、(0,1589-1280,1771)；抬高诊断视口高 2733→2343（dockTop=2395）、1409→1474（dockTop=1526）、1524（dockTop=1576）。dockTop() 两路取 min，缩购物车视口把底栏连带拉上去、bandTop 跟着上移、min 跟着走、desiredH 地板按当前 cartH 算跟着降，正反馈把窗口越砍越小。不是删底色删错，是缩视口锚点自反馈。
- 横条透明根因（代码）：领券横条抬高后仍在底带几何里，切页清扫 clearBackground/mask 把横条/子层背景摘掉登记，enforceFrame 逐帧压住，切回首页就透明没人还。
- 只动 apps/taobao/ 两文件：dockTop() 以窗口可见底边公式 visibleTop 为锚（屏底一带才采信，量偏退回 bandTop），不再取 min；dockTop<0.65屏高这轮不缩视口保持上一轮；want 上限/desiredH 地板改按原始高算（0.45/0.55 origH）。领券：adjust 整棵 restoreCouponPaint 还原背景/alpha 不透明（诊断「淘宝领券横条背景已恢复不透明 还原=N」），pinCouponBottom 绘制前还本体；TaobaoSelfMask clearBackground/guardBackground/mask 中央闸 isRaisedCouponTree，抬高中的横条本体/子层不许再摘压。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版购物车 Dock 贴底、下面不黑、后台卡片整窗，结算栏停 Dock 上方；切回首页领券横条不透明。下轮日志对抬高诊断 dockTop/视口高稳定在 2473/2421 一带与横条还原行。

## 未发行记录（2026-12-20 本地）京东逛原生胶囊轮廓露着
- 用户 14:37 图（9700）：京东逛 Dock 收起成按钮后原生底栏胶囊轮廓还露在画面下半截。最新日志 14:40:11 上传，京东段 14:34:54-14:38:14 覆盖 14:36 截图（14:36:29 视频流收起）。日志里 a/JdBlurView 1098x169/NavBoxContainer/TNViewGroup 1280x169 只在非逛格被伴生清扫压掉；14:37:53/14:38:08 进逛「视频区保留原生」后无伴生压掉行，「京东底栏外壳压掉」全日志只有 NavBgBlur 1098x169+View 1280x65 两层。
- 根因（日志+代码）：进逛 restoreVideoNativeOnce 把非底栏层 alpha/背景全还（含胶囊外壳伴生层），逛页 purgeBandCompanions/maskBandLayers 整条停，suppressBarShell 判据（祖先4层/宽>=0.8栏宽/高<=2.2栏高/底差<=栏高/内容卡排除）认不回那几层，外壳容器 elevation 投影也没压，轮廓就露着。
- 只动 apps/jd/ 两文件：restoreVideoNativeOnce 同带几何伴生层（宽>=半屏/高<=3栏高/底差<=1.5栏高/非内容控件）还原后立刻重压保留登记，诊断「京东逛保留原生但底栏外壳不还 重压=N」；suppressBarShell 祖先放宽6层、整宽层也认、高<=3栏高、底差<=1.5栏高、blur/nav/tab/shadow/decor 类名不被内容卡判据挡，外壳容器与兄弟层 elevation 逐帧压0，近失打「京东外壳近失 类 WxH 底差 卡」。视频控件/内容底色保留原生口径不变。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版逛页 Dock 收起后原生胶囊轮廓应完全不见；下轮日志对重压=N 与外壳近失行。

## 未发行记录（2026-12-20 本地）拼多多多多视频整页下沉+评论闪一下收起来
- 用户 14:33（0.2.53）：多多视频不是恢复原生了吗怎么还是下沉；14:34 补充不止控件、画面也下沉；评论点不开、点一下立马闪一下收起来。最新日志 logs/device-log.txt 14:32:49 上传，拼多多段最后一条 14:32:43，覆盖 14:32 的视频/评论操作（报告前一分钟）。
- 下沉根因（日志+代码）：14:32:09「视频区保留原生」已触发，但状态行主内容底 2772/底栏上沿 2634、h=2772、padB=0——主内容让位写的高 MATCH_PARENT/下边距 0/下内边距 0 还留着。进视频只 release 注销布局守卫、值没人写回原值，整页画面+控件沉一个底栏高到原生底栏下面。
- 评论根因（日志+代码）：14:32:11/31/34/35/39/41/43 多次「宿主弹层打开」同秒「宿主弹层关闭」，弹层是被宿主当场 dismiss 的。打开时 hide() 挡板 GONE+收起圆复位+几何重算触发 decor 整棵重排，锚在页面控件上的评论 PopupWindow 被顶掉；弹层期间 tick 的页面规则/清扫与绘制前压底色/导航栏窗口位还在写宿主。
- 只动 apps/pdd/ 三文件：PddLayoutGuard 新增 restoreOriginals（登记字段写回首次原值并注销）；PddDock 新增 restoreContentInset（进视频整套还原主内容高/下边距/下内边距，原值无底栏占位时按原生底栏高补下边距兜底，没让位过不动，幂等，诊断行「拼多多视频主内容让位已还原 原高/原下边距/原下内边距/兜底占位」），contentInset 视频分支与 restoreVideoNativeOnce 都走它，离开视频按还原值重新登记让位。评论：视频保留原生时弹层打开走 hideForPopup 最小收起（玻璃+挡板只置 INVISIBLE，不改布局、不复位收起圆、不动窗口位），弹层期间 tick 停 LiquidTabPort maintain/带内清扫/伴生清扫，绘制前停 enforceFrame/导航栏守卫/底栏压 alpha；关弹层 show 照常放回、收起圆状态保留。
- 验证：git diff --check 通过；本地 javac 全源码 49 个既有错误（Kotlin DouyinBridge/androidx 不在源集），改动三文件只有既有 DouyinBridge 引用一处、零新增；完整编译靠 CI。本地未推送未发行未真机验证：下版多多视频画面+控件停原生位置不下沉、评论能点开停住；下轮日志对「主内容让位已还原」诊断与弹层打开后不再同秒关闭。

## 未发行记录（2026-12-20 本地）拼多多首页滑动隐藏时系统导航栏底色
- 用户 14:31：首页原生滑动时 Dock 会隐藏，现在也是这样，但隐藏的时候系统导航栏底色出现了。最新日志 logs/device-log.txt 仍是 14:30:53 上传、拼多多段最后一条 14:30:52，未覆盖 14:31 这次报告；日志里 14:22-14:30 多次「Dock 收起（原生底栏不在原位）」+「补上画到导航栏下面窗口位」反复，证明隐藏/显示翻转时窗口位被反复还原又补。
- 根因（代码）：拼多多未声明 keepNavTransparentOnHide，hide() 每回收起就 restoreNavBar 把原导航栏色/对比度/窗口 attrs/systemUiVisibility 整套还回去；轮询 applyNavBar 只在 Dock 可见时跑，隐藏整段没人守，系统就按原底色画导航栏那一条。入口钩子虽还在（live 且未 paused 时截颜色/分隔线/对比度/flag 常规写法），但还原走的 setAttributes 不经钩子，窗口位一还底色照样露。
- 只动 apps/pdd/ 两文件：PddAdapter 声明 keepNavTransparentOnHide（收起不还原、恒透明到拆除，detach 照常还原）；PddDockController 既有绘制前守卫新增 enforceNavBarFrame，Dock 显示/隐藏都每帧复查导航栏色/分隔线/对比度/LAYOUT_HIDE_NAVIGATION/窗口 attrs，被宿主刷回当帧经 applyNavBar 压回透明，值都对零写入，纠正项打「拼多多导航栏绘制前纠正 … 显示=0/1」诊断（同签名只打一次）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版首页滑动 Dock 隐藏时底部不露导航栏底色、滑回显示不闪；下轮日志对绘制前纠正诊断行看隐藏期宿主刷的是哪一项。

## 未发行记录（2026-12-20 本地）拼多多右下悬浮钮恢复原生位置+个人中心按钮消失+领券采样延迟
- 用户 14:28-14:30 三图原生界面（首页顶部/个人中心搜索+顶部/聊天搜索+顶部）：先恢复原生位置；个人中心（我的界面）那组现在消失了要恢复显示；点我领券采样还是延迟。最新日志 logs/device-log.txt 14:30:53 上传，拼多多段最后一条 14:30:52「悬浮按钮上抬=1 量=75px 目标底边=2460 dockTop=2473」，覆盖三件。
- 位置差（日志+图）：原生底栏上沿 barTop=2496，原生钮底边约 2483（栏上沿上方约 4dp）；旧目标停 Dock 上沿上方 4dp=2460，比原生位高约 23px。且 dockTop 在 2473/2538 间跳、14:22:23 还误算 1475（量封顶 390px 按钮抬飞）。个人中心消失：上抬=0/1/2 每秒反复横跳，瞬时漏认即还原，按钮沉回铺底后原始底边 2694~2772 藏到 Dock 后面；被清扫误压 alpha 后判据 alpha<=0.02 也认不回来。
- 只动 apps/pdd/ 两文件：PddChrome 目标底边改 barTop-4dp（原生位），几何误算轮次（barTop/dockTop<0.6屏高）不扫不还原，瞬时漏认保持抬高位（挂窗口不沉、脱离窗口 3 秒后还原），带搜索/顶部语义且被自家压 alpha 的救援还原，诊断行加 barTop。视频页保留原生、领券判据不动。
- 领券采样延迟（单独）：14:29:51 进领券首帧即出，但 14:30:01~14:30:39 诊断 luma 冻在 188（诊断行本身 5 秒节流，不能当采样间隔）；代码上 SDK>=33 downscaleFactor=1，内容根 1280x468 全分辨率同步 draw+三张全尺寸位图合成全在主线程，快泵还是泵完再等 25ms，单泵耗时全叠进间隔。改领券采样半分辨率（dest/ui/vid/out 一半，内容 draw 缩放画，窗口 PixelCopy 回落同 dest 缩放），快泵改固定 25ms 节拍（扣单泵耗时）。离开领券常规采集按尺寸不符重建全尺寸。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版三页钮底边停原生栏上沿上方 4dp、个人中心搜索+顶部一直在、领券滑动采样跟手；下轮日志对悬浮按钮上抬目标底边/barTop 与领券诊断 luma 是否随滑动变。

## 未发行记录（2026-12-20 本地）番茄闪退：ViewPager2 页面精确高切页重挂抛异常
- 用户 14:21：番茄小说老是莫名其妙闪退（0.2.53），说看最新日志。日志 logs/device-log.txt 14:21:00 上传（最新一份），番茄段最后一条 14:21:00「Dock 收起（上面压了另一页 DiskCleanActivity）」。
- 崩溃栈实锤三次：14:00:20 / 14:20:18 / 14:20:48「番茄未捕获异常 IllegalStateException: Pages must fill the whole ViewPager2 (use match_parent) | ViewPager2$d.onChildViewAttachedToWindow | RecyclerView.dispatchChildAttached…」，每次崩完入口心跳重新出现（进程重启），与用户「老是闪退」对上。崩前均在切格/滑动后（14:20:48 点第 3 格同秒崩）。
- 根因（栈+代码）：页根扩高（FanqieChrome.expandRoot 页根+祖先）、内容铺底（growContentToBottom+growSaved 复apply）把整宽高层 LayoutParams.height 写成精确像素并登记 LayoutGuard 守住；其中 ViewPager2 页面层（父=内部 RecyclerView、祖父=ViewPager2）宿主在页面挂回窗口时硬校验宽高必须 MATCH_PARENT，精确高在切页/回收重挂时抛异常带崩宿主。守卫分发点还把宿主写回的 MATCH_PARENT 改回精确高，躲不掉。
- 只动 apps/fanqie/ 三文件：FanqieLayoutGuard 新增 isViewPager2Page/isViewPager2Inner 识别，ownHeight 目标强制 MATCH_PARENT，enforceEntry/enforceLpFields 对页面层宽高一律改回 MATCH_PARENT；FanqieChrome 页根/祖先扩高、restoreExpandedRoots，FanqieDockController 铺底/reapply/restoreGrow 对页面层目标全改 MATCH_PARENT（铺底靠 pager 本体扩高+页面填满 pager，不靠精确高）。崩溃捕获原已生效（栈就是它打的），不另加。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版番茄切格/滑动不再闪退，日志不应再出现 Pages must fill the whole ViewPager2；若底色因页面改 MATCH_PARENT 回来，看 pager已撑诊断再单独治 pager 本体。

## 未发行记录（2026-12-20 本地）番茄书架编辑状态：Dock 同帧收起、原生操作栏恢复
- 用户 14:07：书架右上方有「编辑」，长按书本也会进编辑状态，那时要收起 Dock 并把原生一排东西恢复，现在进编辑原生东西没了（图 9693 书架页）。日志 logs/device-log.txt 14:07:13 上传覆盖 14:06 图，但番茄段无管理页判据行（这段没进编辑或判据从没认到）。
- 根因（代码）：①带内清扫（maskBandLayers/purgeBandCompanions/LiquidTabPort.maintain）不看 Dock 显隐、每轮 tick 都跑，管理页判据还原一次，下一轮清扫又把原生操作栏压回去，enforceFrame 逐帧守住——原生栏必然没了。②旧判据三条全中才认（操作文案>=3 且五格<4 且全选/全部书籍/已选择），BFS 预算 1500 在书架大树里可能走不到底部操作栏。
- 只动 apps/fanqie/ 两文件：编辑期（判据或闩锁）整段停 maintain/带内清扫/伴生清扫，每轮还原带内登记层（FanqieSelfMask.restoreBandIn 按底带还原 alpha/背景，底栏本身与挡板不碰），退出编辑清扫自动恢复；判据只在书架格探、DFS 预算 6000，顶部「全选+完成」或「已选择」单独成立；点右上「编辑」按下同帧收起、长按书本 450ms 未抬手未滑动同帧收起，2.5 秒闩锁桥接判据确认，闩锁将到期未确认打近失行（操作文案/五格/全选/完成/已选择计数）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版书架点编辑/长按书本，Dock 立刻收、原生操作栏完整显示，退出编辑 Dock 回来；下轮日志对「番茄书架点编辑/长按书本，Dock 同帧收起」与管理页判据=1。

## 未发行记录（2026-12-20 本地）番茄「我的」右上三横杠按下 Dock 同帧收起
- 用户 14:05：我的界面点击右上角三条横杠按钮后 Dock 应该收起来，不能有延迟（图 9691 我的页）。日志 logs/device-log.txt 14:05:36 上传覆盖：番茄段展开层判据/收起行齐全，选中格读数可靠（底色急扫格 0~4 都有）。
- 延迟来源（代码）：旧路等展开层动画起来→展开判据 400ms 节流认到→200ms 轮询 tick 才收，最坏慢大半秒；判据还要层 alpha>0.3、几何达标，动画中途更晚。
- 只动 apps/fanqie/FanqieDockController.java：触摸旁观（宿主收到触摸之前）在「我的」格（shownSelected=4）按下点落右上角三横杠落点带（x>=88% 屏宽排除左侧月亮钮、y 4%~11% 屏高状态栏之下顶栏带内）时同帧 hide，不等展开层/判据/轮询；闩锁 1.2 秒桥接动画与判据确认，判据确认到真层清闩锁转正常判据管关闭，始终没确认（误触滑开）闩锁到期判据翻 0、tick 放回，不永久消失。664696a 滑动误认收紧（只在我的格判/滚动容器排除/右锚不对称）原样保留，真展开层照常认。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版我的页点右上三横杠，手指按下 Dock 就收；下轮日志对「番茄我的右上三横杠按下，Dock 同帧收起」行与随后展开层判据=1。

## 未发行记录（2026-12-20 本地）番茄右下橙钮三页对齐高度
- 用户 14:03 三图：右下角橙色创作钮把书城的和书架/我的对齐高度。图量（945x2048 截图换算 1280x2772）：书架/我的钮底边约 2456，书城约 2405，书城高约 55px。日志 logs/device-log.txt 14:03:14 上传覆盖 14:02 三图：番茄右下悬浮上抬目标底边=2460（Dock 上方 4dp），量每颗 312px、命中 3~4 颗（ViewPager 邻页副本）。
- 根因判断（图+日志+代码）：书架/我的原生底边在屏底一带，抬 312px 正好落目标线 2460；书城原生高 55px，旧分组把种子量 312px 整组套过去，高差原样保留。且旧判据底边已在目标线上方就不认，单颗圆钮也对不齐。
- 只动 apps/fanqie/FanqieChrome.java：与种子尺寸相近且纵向大半重叠的邻页同形副本各按自己底边对齐目标线，纵向错开的叠放控件仍用组量保相对间距；右下方形圆钮（36~72dp、宽高差<=1/4）原生底边在目标线上方 32dp 内也认，往下对齐到同一条线（量可为负、封顶下压 32dp，LayoutGuard 同样守住固定不跳），其它控件不下压。诊断行带候选尺寸/底边/量，下轮日志直接对三页。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版书城/书架/我的橙钮底边都停 Dock 上方 4dp 同一高度；下轮日志对右下悬浮上抬候选底边/量。

## 未发行记录（2026-12-20 本地）番茄书城/我的滑动 Dock 消失：展开层判据误认滚动内容块
- 用户 14:02：番茄小说书城/我的界面只要一滑动 Dock 就会消失（0.2.53）。日志 logs/device-log.txt 14:01:23 上传覆盖：番茄段 13:59-14:01 反复「番茄展开层判据=1 右上菜单 1202x1226@39,183 / @39,-532、1202x921@39,-599」→「Dock 收起（我的页展开层打开）」，判据=0 又恢复，显隐抖动守卫也触发。不是滚动隐藏、不是大弹窗，是「我的」页右上展开层判据误伤。
- 根因（日志+代码）：旧判据②贴右缘+顶<=15%屏+宽40%~98%屏+高15%~75%屏+>=3可点+非基线，滚动内容块左右等边距 39px、宽 1202（94%屏）、滑进顶带全中；新滑上来的卡不在基线，每滑一次就误认一次。判据还没限定只在「我的」格，书城照样判。
- 只动 apps/fanqie/FanqieDockController.java：展开层只在「我的」格判（shownSelected 读得到且 !=4 直接放行）；抽屉/菜单两型都排除滚动容器里的层（insideScrolling 祖先深度 8→16，Litho 树深）；菜单须右锚不对称（左空 > 右空+24dp，等边距内容块排除）且顶不许为负（滑出屏顶内容块排除）；诊断行带层类名。短剧收起、书架编辑隐藏、「我的」右上真展开收起口径不变（真展开层不在滚动容器、右锚，照常认）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版书城/我的滑动 Dock 不消失；下轮日志不应再出现展开层判据=1 右上菜单 1202x…，真点右上展开仍应判据=1 收起。

## 未发行记录（2026-12-20 本地）电信点开闪退：日志无电信段无栈，捕获通道补漏
- 用户 13:58：电信还是点开就直接闪退（0.2.53，含 d21d77d 崩溃守卫+栈捕获）。日志 logs/device-log.txt 13:58:32 上传覆盖时刻，但整份只有快手/联通/贴吧/阿里云盘/抖音，电信段零行、崩溃栈零行，末条 13:56:51 快手。无栈根因不能定罪。
- 捕获没生效原因（代码）：入口心跳与崩溃栈都走 LogBus.writeAlways 广播，广播要 Context；装载时 Application 还没建、currentApplication 为空就静默丢弃。普通日志 1.2 秒缓冲合并，点开就崩、没等到 flush 全丢。作用域 scope.list/Manifest 含 com.ct.client 没问题；电信 0.2.50 还能开（慢认/底色报告），闪退 0.2.52 首报，中间电信换官方位图（389670a，0.2.51）是嫌疑之一但无栈不算实锤。
- 只动 apps/telecom/ 两文件：TelecomEntry 心跳改 always()——Context 没有先排队、attachToApplication 补发，并打 Application已建/首个Activity 里程碑心跳，下次崩能看出崩在哪一步之前；崩溃栈先同步写 XposedBridge.log（LSPosed 日志，进程被杀不丢）再走广播分段。TelecomOfficialBitmaps.draw 全包 try，解码/绘制异常只丢一格图标不带崩宿主。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：下版装上点电信，若还闪退，日志应有电信入口心跳/里程碑/崩溃栈，或 LSPosed 日志有栈，按栈定根因。

## 未发行记录（2026-12-20 本地）联通右下角红色药丸钮抬高 Dock 上方 4dp
- 用户 13:54 截图：联通首页右下角 Dock 下面压着红色「切换全开封」药丸钮只露一截，说老规矩（控件抬高 Dock 上方 4dp、固定高度、出现即在抬高位、可点击，同阿里云盘 + 口径）。日志 logs/device-log.txt 13:56:44 上传覆盖截图：联通段 13:53-13:54 已有悬浮按钮上抬=1 量=156px 目标底边=2438 dockTop=2452 与上抬=0 反复（那是既有回顶部圆钮一类），红色药丸钮不在已抬之列、截图里仍压在 Dock 下。
- 漏认原因（截图+代码）：既有 isFab 按回顶部圆钮量级——高≥32dp、宽≤120dp、中心在右四分之一、无语义不进滚动树；药丸钮宽扁（高不足 32dp 量级）、中心偏左、文字「切换全开封」不在回顶部语义里，三处都可能被判掉。
- 只动 apps/unicom/UnicomChrome.java：新增药丸语义判据（文字含全开封，或短标签含切换）+ 药丸几何放宽（宽 48~160dp、高 18~64dp、宽>高×1.8、中心线放宽到右三分之一、带语义可进滚动树），认上后走既有同一套上抬：translationY 绝对设定底边停 dockTop-4dp、LayoutGuard 登记守住、布局监听同帧扫描出现即在位、绘制前压回上跑、不再命中还原。不误抬内容卡片：卡片容器宽超 160dp 判不中，只有药丸钮本体/等宽包装层命中。诊断行带已抬候选类名+几何，带药丸文字却没认上的打近失几何，下轮日志直接对。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：药丸钮底边停 Dock 上方 4dp 固定可点；下轮日志对悬浮按钮上抬诊断行候选几何/药丸近失。

## 未发行记录（2026-12-20 本地）阿里云盘右下角 + 抬高固定 Dock 上方 4dp
- 用户 13:52 截图：阿里云盘文件页右下角蓝色圆形 + 还抬高一点、固定高度，现在点它会往上跳一下；补充老规矩高于 Dock 4dp。推翻 2026-12-18「恢复原生位置不改这个+」，以这句为准。日志 logs/device-log.txt 13:51:03 上传覆盖截图时刻，但整份日志无阿里云盘段（只有快手/贴吧/抖音），+ 钮几何没覆盖，靠截图+代码判读。
- 现状（代码）：+ 在 state_overview_bar 里 bottom 锚 tabBarContainer 上沿，此前只打几何日志不动它，下沿压着 Dock 上沿；点时宿主重排/改 translationY 就跳一下，没人守。
- 只动 apps/aliyun/AliyunChrome.java：logFabGeometry 改 liftFab，认钮判据不变（右侧下半截 40~76dp 方形可点、非底栏子树）；dockTop 走 Glass.dockTop 实际定位，targetBottom=dockTop-4dp，rawBottom（当前底边减自身 translationY）算抬高量，translationY 写入并登记 AliyunLayoutGuard.ownTranslationY 分发点守住——宿主点击/动画改 translationY 在 setter 分发点改回目标，跳不起来；每轮 apply 按 rawBottom 重算，宿主布局挪钮当轮补回同一高度。已在 Dock 上方 4dp 之上不下压；状态条不动。诊断行「阿里云盘+钮抬高固定 … rawBottom/dockTop」。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：+ 底边停 Dock 上方 4dp、点前点后同一高度不跳；下轮日志对抬高固定诊断行。

## 未发行记录（2026-12-20 本地）快手评论打开只有半截
- 用户 13:45：评论打开只有半截了。对照图：正常评论面板占下六成（9682，输入框在底部），半截那张只占下四成（9686，13:43，输入框没了）。日志 logs/device-log.txt 13:43:55 上传覆盖 13:43 图；评论列表延伸记录 13:36:16/13:37:15 CommentSlideOptRecyclerView 与装它的 FrameLayout 一起被频道延伸 h=1313 gap=123/173，13:40:05 h=1430 gap=173。
- 根因判断（日志+代码）：评论面板容器（装 CommentSlide 的 FrameLayout，类名通用不在 Comment 永不延伸闸内）被延伸改 MATCH_PARENT 并登记 LayoutGuard；守卫原值只记首次登记，滑动动画中途登记记下的是半截高度，评论开着 restoreOrig（abd7783）/控制器 restorePullForComment（4407570）把半截原值写回去，面板就钉在半截、输入框被挤出底部。宿主动画逐帧想写的高度被守卫改回目标、从没记账。
- 只动 apps/kuaishou/ 六文件：LayoutGuard 改回目标前把宿主想写的高度/上下边距记进 orig（动画终值，我们自己写的 target 不记），restoreOrig 写终值不写半截；新增 origHeight/origBottomMargin，控制器 restorePullForComment 用守卫终值不用 growSaved/marginSaved 首次登记值；Chrome 延伸跳过直接子层是评论层的面板容器（永不延伸，不误伤 feed 祖先链）；评论开着诊断行带评论列表高/顶，下轮日志直接对面板高度。
- 验证：git diff --check 通过；本地 javac 全源码 49 个既有错误与改前同数、快手零新增；完整编译靠 CI。本地未推送未发行未真机验证：评论打开面板高度与原生一致能完整展开、输入框在底部；下轮日志对「评论区开着恢复原生不延伸 评论列表高=」与面板顶位置。

## 未发行记录（2026-12-20 本地）抖音还是不识别 Dock
- 用户 13:42：抖音还是不识别 dock？日志 logs/device-log.txt 13:43:18 上传覆盖本次：13:42:35「全部钩子已装」+「主页活动 attach MainActivity」，开关/注入/活动判据都通；但之后 43 秒无挂载行、无标签兜底行、无重试耗尽行、无挂载失败行。且入口心跳/设置已同步 20 秒内重复 7 次、设置广播反复进来。
- 根因判断（日志+代码）：认栏每轮失败且零诊断——上游判据 root_view+5 格全可点、标签兜底子层 4~6+TextView 精确标签，任一不合就全灭且不留痕；重试链还可能被重复 Application 回调的设置洪水饿慢（每次 attachToApplication 多注册一个设置接收器+发设置请求），或开关被广播翻掉时静默死链。旧诊断只有耗尽一行，43 秒没等到就分不清卡哪步。
- 只动 apps/douyin/ 两文件：标签兜底放宽（子层 4~12、宽≥0.8、高 30~140dp、贴底容差 170dp，标签认 TextView 前缀+contentDescription，仍要≥3 格）；不可见子树整棵剪掉减遍历；认栏失败记近失候选（root_view 格数/可点数、最佳底部候选几何+标签数、遍历量），重试每 10 次/单轮>800ms 打进度行，耗尽行带失败原因，开关翻掉死链打行并清记账；applySettings 未挂上时补触发 top 活动认栏；DouyinEntry attachToApplication 进程内只全量挂一次，后续只补挂当前活动，止设置洪水。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证：装上进抖音看 Dock 挂不挂；若还不挂，下轮日志「认栏重试/失败=」行直接给出 root_view 与最佳候选卡在哪一项。

## 未发行记录（2026-12-20 本地）快手精选评论区画面细长 + 评论框有时消失（abd7783 补漏）
- 用户 13:41-13:44 三张对照图：同一评论区一张有输入框（9682）、一张没有（9685，视频只占中间一条人变细长）、13:43 又复现（9686，评论占下半屏、无输入框、画面压缩）。日志 logs/device-log.txt 13:40:31 上传覆盖 13:40 截图：13:27:23 与 13:39:44 两次「底栏伴生层压掉 底栏整条 CommentBottomEditorRelativeLayout 1208x125」（连同装它的 FrameLayout 1208x125、LinearLayout 1280x172 一起压），13:39:53 表情条 EmojiQuickSendRecycleView 一串也被压。
- 评论框根因：输入框正贴屏底、整宽、矮、无背景，几何与原生底栏伴生层一模一样，wipeBand 整条清扫 alpha 压 0、SelfMask 逐帧守卫守住不让回来；落在带外或没走 wipeBand 那轮就正常，所以有时消失。abd7783 没覆盖这条（只停了 Chrome 频道延伸）。
- 画面细长根因补漏：abd7783 只还原 Chrome extended 一份；控制器 growSaved（补高钉屏底）/marginSaved/padSaved 三份没闸，reapplyContentPull 每轮把高度/边距/padding 顶回去、LayoutGuard 分发点守目标值，宿主开评论横向 scaleX 缩了、纵向被钉死，人就细长。另 Chrome extended 只记 changed 的层（首轮已 MATCH_PARENT 的守卫登记了却不在还原名单）、贴屏底分支 padding 漏记。
- 只动 apps/kuaishou/ 六文件：SelfMask 新增 isCommentInputLayer 中央闸（自己/祖先是 CommentBottomEditor/CommentEditor/EmojiQuickSend 类名，或矮容器子树装 EditText/评论编辑层；高容器整块面板不算），mask/clearBackground/guardBackground 三条路一律放行并救援已压/已摘的，enforceFrame/reclear 误登记注销还原；控制器 maskOnce/maskBgOnly/muteBarWrappers 同闸；Chrome 绘制前 bandWrappers 直摘同闸、评论开着注销误登记。控制器新增 commentPanelOpen 探测（250ms 缓存）：评论开着 grow/bleed/pull 全停，reapply 第一次认到时把 grow/margin/pad 三份一次性还原原值+注销守卫（诊断行「快手评论区开着铺底补高还原原生」），动画期间不碰，关掉重新钉。Chrome extended 无条件记（守卫登记即进还原名单）、贴屏底 padding 补记。
- 验证：git diff --check 通过；本地 javac 全源码改前改后同 49 个既有错误、快手零新增（唯一快手错误为既有）；完整编译靠 CI。本地未推送未发行未真机验证：评论开/关画面与原生一致不变形、输入框每次都在原生位置；下轮日志对「评论输入层不压/误压已救援还原/评论区开着铺底补高还原原生」三行，且不再出现「压掉 CommentBottomEditor」。

## 未发行记录（2026-12-20 本地）快手精选评论区画面变窄 + 商城卡片保持抬高恢复不透明
- 用户 13:38：精选界面点开评论区画面会变窄，恢复到原生。日志 logs/device-log.txt 13:36:51 上传覆盖评论区打开：13:36:16 CommentSlideOptRecyclerView h=1313 gap=123 被频道延伸改高；此前 feed 链含 ScaleHelpView h=2629 gap=143 被延伸改 MATCH_PARENT 并登记 LayoutGuard 守卫。根因：ScaleHelpView 是宿主评论滑动时缩放画面的层，高度被钉死、守卫不许宿主改，缩放计算带偏，画面比原生窄；评论 recycler 本身也被延伸。
- 只动 apps/kuaishou/：clearChannelBand 先收集全树认页，评论层（CommentSlide/CommentBottomEditor）在屏时整段不扫、已延伸的层按首次登记原值还原（LayoutGuard 新增 restoreOrig 写回高度/边距/padding，clip 原值单独记账还原），画面恢复原生，关评论后扫描重新延伸；ScaleHelp/Comment 层永不延伸（不带内容铺底，播放器链照常延伸）。诊断行「快手评论区开着恢复原生不延伸 还原=N」。
- 用户 13:39：商城那个卡片保持抬高，但是会变透明，原生是不透明的。上一轮 f8504d4 商城整页不抬撤回，卡片照常抬；透明根因：抬高逻辑把抬起控件容器+整宽矮祖先 guardBackground 摘背景、底带清扫摘带内容卡片层背景，卡片本体 bg 本就是空（日志领券条本体 bg=0）、不透明底是子层/背板画的，摘了就透。改：商城页抬起的卡片本体+子层+祖先不摘背景、已摘的还原（SelfMask 新增 restoreBackgroundsUnder 还原子树登记）；领券条子树背景一并还原、等高祖先背板还原不摘（高出一截的包装层白底照摘）；底带清扫商城页带文字/可点内容层不摘、带内容 ShapeView 不摘，无内容底板照摘，商城底色照去。
- 验证：git diff --check 通过；本地 javac 全源码改前改后同 49 个既有错误、快手三文件零新增；完整编译靠 CI。本地未推送未发行未真机验证：精选评论区开/关画面与原生一致不变窄不跳、商城卡片保持抬高且不透明、商城底色仍去除。

## 未发行记录（2026-12-20 本地）快手商城底色/精选采样/频道导航栏跳/商城误抬
- 用户 13:34-13:35 报四件：商城底色还是没去除；精选采样有些正常有些延迟或采样不到；关注/发现/同城/热门切换频道时系统导航栏底色跳一下；商城界面好像有个东西被抬高。日志 logs/device-log.txt 13:35:03 上传覆盖（快手段 13:27-13:35 共 888 行）。
- 商城底色根因：商城页每轮近失=SelectShapeView gap=0 h=2350 w=1280 bg=true 从未被清——整宽高层已贴屏底带纯底色，旧分支只关 clip/清 padding。只动 apps/kuaishou/KuaishouChrome：贴屏底整宽高层的纯底板（ShapeView 类名或无真内容且非内容卡片）只摘背景/前景+预登记逐帧守卫，子 View 照常画，领券条本体不摘。
- 商城误抬根因：日志商城页控件上抬=12 候选=21 量=320——商城 RN 商品流列表不是 RecyclerView/ScrollView，底部商品卡被当视频控件整组抬。认商城根（MerchantHome/MallRoot）整页不抬控件、已抬还原，领券条照旧抬 Dock 上方 4dp；抬高诊断行加候选类名。
- 精选采样根因：纹理层恒 false（实际 SurfaceView），全靠抓帧；视频页 132 次诊断里帧龄 >500ms 57 次、超 2500ms 宽限停采 28 次。采样器三处：待跑任务只保留一个（看门狗再投不再排队积压、帧越抓越旧）、探针重叠不到最优 2/3 切当前页视频面（不粘邻页暂停帧）、PixelCopy 超时 150→90ms 且一轮总时长 160ms 封顶。
- 频道导航栏跳根因：颜色/flag 入口钩子截不住宿主切频道的其它写法，applyNavBar 200ms 轮询+450ms 沉降中间几帧露底色。Chrome 绘制前每帧复查导航栏色/分隔线/对比度/LAYOUT_HIDE_NAVIGATION，值不对当帧压回，纠正项打诊断行（快手导航栏绘制前纠正）。
- 验证：git diff --check 通过；本地 javac 全源码 100 个既有错误同数、快手两文件零新增；完整编译靠 CI。本地未推送未发行未真机验证：商城 Dock 后透商品流且领券条不透明在 Dock 上方、商城商品卡不被抬、精选帧龄日志不再破宽限停采、切频道导航栏不跳且纠正诊断对得上。

## 未发行记录（2026-12-20 本地）YouTube 你页隐私权政策一行消失
- 用户 13:23 截图纠正口径：你页两行小字本来就能滑出来、滑动没问题，不补留白；真正问题是左边隐私权政策消失、服务条款还在（＋号底下黑影即服务条款透过 Dock）。日志 13:23:06 上传覆盖：页脚两行 alpha 均 1.0，但 13:22:29 起反复「中间那颗原生按钮已去掉 ComponentHost 195x52 / 外层 253x78」。根因：YouTube 的＋在底栏里面，中间＋去除逻辑跳过底栏子树后在页面里按几何找中线带可点层，你页页脚链接容器正中判据被当原生＋压 alpha，整行消失；文字层 alpha 正常所以旧救援没触发。
- 只动 apps/youtube/：findCenterAction 候选、中间按钮外层链、maskCenterBlock 全加「滚动列表里不碰」闸，insideScrolling 判定 8→16 层（Litho 树深）；缓存误认的 centerAction 当场还原注销；页脚救援扩到祖先链 alpha 遮罩，诊断行加横向位置。滑动/留白/两行位置全不动。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）YouTube 首页上滑改收起动画
- 用户 13:21：YouTube 首页不要直接隐藏了，也改为收起来的动画。只动 apps/youtube/YoutubeDockController.java：首页上滑（28dp 累计位移，口径不变）由 hide/show 直接消失改走 Shorts 同一套 setFeedCollapsed 收成小圆按钮，下滑展开；点圆也能展开并清首页记账。
- 状态不串：显隐主路径收起态保留圆不 hardHide，切格/停顶作废展开，频道主页/搜索评论/换页清记账，updateFeedCollapse 不许把首页圆误判切走视频格展开，横屏展开清记账；⋮菜单、历史/赞过/稍后观看口径未动。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）丝目我的页最后一行滑不上来
- 用户 13:15 截图：丝目「我的」页底部「设置」一行被 Dock 挡住、往上滑也露不出来。日志 logs/device-log.txt 13:15:24 上传覆盖本次：选中格=4 页面根 ScrollView 1280x2772、滚动容器=1、背景同步=0、补内边距=0。根因：旧口径取不到整页纯色背景就不补内边距，整链无背景的我的页从未补过；且旧 reserve=247px 按可见区底算、container 已拉满物理屏底，补了也差导航条那截露不全。
- 只动 apps/simu/SimuChrome.java：我的格（选中格=4，深色页与窗口底 #ff100e1c 同色、内边距带透明不多出底色）强制给滚动容器补 paddingBottom，量按窗底实测 need=窗底-(可见区底-reserve)=312px，滚到底最后一行底停 Dock 上沿上方 4dp；clipToPadding 放开、滚动中内容从 Dock 后过，不整体抬高。其它格维持取不到背景不 pad。诊断行 reserve 改报实测 need。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 0.2.53（2026-12-20）各家问题修复 + 选中品牌色 + 设置图标统一

### 改了什么
- YouTube：搜索闪画面、首页点 Shorts 不收起、别人频道主页留 Dock 且状态不串、页脚两行回原生位置。Instagram：首页＋新页隐藏、Reels 抬高底色回原生、返回 Dock 本来就在。支付宝：Dock 首帧在顶部、理财白底跳出、首页滑动导航栏底色。拼多多领券采样延迟。抖音认栏修复，上游顶栏/评论等玻璃全删只留 Dock 与右侧竖条。电信闪退崩溃捕获与异步回调加固。
- 选中品牌色（官方色）：腾讯先锋文字绿、小红书红、快手橙、抖音红、贴吧官方主色蓝紫、YouTube 官方红、微信官方绿、Instagram 官方图标渐变；原图同步换色，未选中不变。
- 设置：分类图标统一全线框、底栏主题实心刷子、工具 Backup、总开关放大卡框原大小、预览长按拖动恢复、立即上传一行、悬浮底栏选项改名 Liquid、查看日志倒序；应用图标磁铁恢复原图观感。

### 验证
- 本地 git diff --check 通过；完整编译靠 CI。真机待验：上述各家问题、品牌色、设置与图标。

## 0.2.52（2026-12-19）21家慢一拍全恢复 + 各家问题修复 + 设置删液态玻璃风格

### 改了什么
- 慢一拍全恢复：审计性能等待/限频碰过全部21家，已恢复5家（支付宝/电信/小红书/闲鱼/淘宝）外这次补齐16家——冷启动/切格底色立刻消失不再等，认栏/去底色/铺底急扫窗豁免沉降分频；微信进出聊天同帧信号接上（此前被聊天页挡在外面从未触发）、QQ频道/联系人/动态内容铺底救活（此前遍历空转从未跑）。
- 各家问题：支付宝认底栏慢/视频图标缺半截/翻动导航栏底色跑回，淘宝购物车结算栏下白底去掉，Instagram返回慢/不出现/首页＋/Reels盖画面，YouTube你页页脚两行/进别人频道主页收Dock，拼多多中间文字对不上/领券采样改采正下方，闲鱼底色慢一拍。
- 图标：未选中21家跟随画面深浅只翻黑白灰、彩色保留（选中不动），微信/QQ补深浅判定；应用图标换磁铁。
- 设置：删液态玻璃风格只留Miuix，悬浮底栏可选Miuix/玻璃，点弹窗闪退修复，分类图标/鸣谢标题/弹性拖压，主题预览长按拖Dock不滑页、预览跟随底栏选项。

### 验证
- 本地 git diff --check 通过，各批 javac 既有错误同数零新增；Kotlin 靠 CI 编译。真机待验：21家冷启动/切格底色即时消失、微信聊天进出同帧、QQ三页底色、上述各家问题与设置改动。

## 未发行记录（2026-12-20 本地）微信绿/贴吧紫官方色复核
- 用户 01:28 觉微信绿/贴吧紫不对。深挖官方原生：微信官方包底栏选中图标色 TabBar_Button_Icon_Active_FG 分量 (0.027,0.757,0.376)=#07C160，与现用一致不改（官方选中文字为近黑，绿文字按用户图标文字同色保留）；贴吧现用 #7559FF 是官方包 AI 紫 ai_color_*、非贴吧主色，官方主色 color_bg_primary/color_text_primary 为蓝紫 #4070FF，图标原图+文字改 #4070FF（原生选中位图本是近黑 #000212，预览已列明）。位图 alpha 逐像素不动、内嵌与源文件一致已核。
- 验证：对照预览 workspace/scratch/wechat-tieba-color-verify.png 回读；git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）查看日志倒序
- 用户 01:27 定：设置日志页查看日志改为倒序，最新在最上面。只动 GlassDockMiuix 日志弹窗显示顺序（日期分组随倒序），导出/复制仍按原时间顺序输出。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）电信直接闪退：崩溃捕获+异步回调加固
- 用户 01:25 报 0.2.52 真机电信直接闪退。日志 logs/device-log.txt 01:23:32 上传、末条 01:20:37 贴吧、全篇无电信段，未覆盖本次闪退、无崩溃栈，根因不能定罪（电信代码 0.2.52 晚间批次未动）。
- 代码审计：入口钩子/生命周期/认栏重试/轮询均有 Throwable 保护；未保护的是延时/帧/动画回调（延时压导航栏、采样帧推送、顶部锚点校验、竖条逐帧、延时点击/补点、点圆展开、动画收尾），这些在主线程抛异常会直接杀宿主。只动 apps/telecom 两文件：上述回调全包 try/catch+warnOnce 诊断；TelecomEntry 加崩溃栈捕获（装载时+Application 建好后各装一次防宿主 handler 覆盖，子进程也装，栈分段进日志后原样交回原 handler 不吞崩溃），下次闪退能拿到栈定根因。
- 验证：git diff --check 通过、括号平衡；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）设置悬浮底栏选项改名 Liquid
- 用户 01:17 定：设置悬浮底栏选项「玻璃」改名为上游的「Liquid」。只改 GlassDockMiuix 主题页下拉显示文字，floating_bar_style 取值与行为不变。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）Instagram 选中官方图标渐变
- 用户 01:19 定：Instagram 按官方图标渐变（黄橙→粉红→紫）做选中实心图标+文字渐变。色标 #FEDA75/#FA7E1E/#D62976/#962FBF/#4F5BD5 左下→右上，只换颜色不改形状，未选中不变，头像格真实头像不动（个人主页实心字形渐变、真头像照片不染）。icons-svg/instagram 五格 fill 源文件同步渐变定义；标签渐变走新增纯显示通道（DockLayer/IsoDock/IsoOverlay/FallbackDock，默认空、仅 Instagram 推），accent 保持 0 免单色染色。
- 验证：git diff --check 通过；预览按源文件路径真实渲染回读 workspace/scratch/instagram-gradient-preview.png；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）YouTube/贴吧/微信改官方品牌色核对
- 用户 01:18 定：三家不要自选颜色，看官方的。核对结果：微信绿 #07C160 与腾讯 WeUI 官方 --weui-BRAND-100 一致，保留；YouTube 现行官方红为 #FF0033（Google Partner Marketing Hub YouTube Red，旧纯红 #FF0000 已被 2024 偏冷红取代），图标原图+文字由 #FF0000 改 #FF0033；贴吧紫官方包 22.15.5.0 颜色资源 ai_color_bg_primary/ai_color_text_primary 为 #7559FF（包内主色 color_bg_primary 为蓝紫 #4070FF），图标原图+文字由自选 #7859FF 改 #7559FF，位图 alpha 逐像素不动、内嵌与源文件一致。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）贴吧紫 / YouTube 红 / 微信绿 + Instagram 候选预览
- 用户 01:15 定：百度贴吧原图改贴吧紫、YouTube 原图改红、微信改绿，问 Instagram 改什么颜色好。三家只换颜色不改形状/清晰度、未选中不变，各自分类：贴吧五格选中官方位图源文件与内嵌副本只换 RGB 为贴吧紫 #7859FF、alpha 逐像素不动（无损 WebP，内嵌与源文件逐字节一致已核），accent/selectedLabelColor 同紫控制器推送；YouTube 实心填充红 #FF0000、微信实心填充绿 #07C160（官方路径只换填充色），accent/selectedLabelColor 同色，icons-svg 两家 fill 源文件同步换色。
- Instagram 未改代码，只做实际图标候选预览：候选1 粉红 #E1306C、候选2 紫色 #833AB4、候选3 粉紫渐变，等用户挑。
- 预览按实际源文件真实渲染回读：workspace/scratch/tieba-youtube-wechat-recolor-instagram-candidates.png。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）支付宝 Dock 首帧在顶部 / 理财白底跳出 / 首页滑动导航条
- 用户 01:10 报（截图 workspace/user/files/9671_1_189e.jpg，Dock 贴在状态栏处、底部一条白带）：认底栏速度已好；一开始 Dock 在顶部立马恢复；每次点理财白色底色跳出来再消失；首页滑动列表有一条系统导航栏底色、回顶部没有。日志证据：logs/device-log.txt 上传于 01:04:08，早于 01:07 截图与反馈，且全篇无支付宝段，未覆盖三件，靠截图+代码判读。
- 首帧在顶部：挂载时底栏/覆盖层未布局完，band 量在顶部就推几何且层 alpha=1。改（只动 apps/alipay/AlipayDockController）：挂载 alpha=0，首帧几何门——覆盖层已量高而胶囊顶在上半屏不推几何不显形，量到下半屏才放行并打日志；show() 未就绪不许 alpha=1。就绪后不再拦，换页量歪仍 fromBand 兜底。
- 理财白底：切格新页根/壳层点后几十毫秒才建，200ms tick+铺底 200ms 节流晚一拍。改：点格后 0/60/150/300ms 逐帧急扫（applyNavBar+reclearBackgrounds+LiquidTabPort maintain force+maskBandLayers 深扫），白底建出当帧压住。
- 首页滑动导航条：宿主滚动中写导航栏色/壳层底色，tick 压回晚几帧、滑动全程露。改：onPreDraw 每帧 applyNavBar（值不对才写，不触发重排），视频格保留原生不压。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）拼多多领券采样延迟修 + 选中文字色写明原生红
- 用户 01:03 报拼多多点我领券界面采样有延迟、文字怎么是默认红色。日志证据：logs/device-log.txt 上传于 00:49:40，早于反馈且全篇无拼多多段，未覆盖这两件，靠代码判读。
- 采样延迟根因：点格当帧失效领券文案探针缓存后立刻扫，面板文案还没上屏扫到阴性，阴性再缓存整整 1 秒，采样门晚开约 1 秒；另领券直采 40ms 节流只有 25fps、内容根 draw 不裁剪整棵 RN 树每帧全遍历。改（只动 apps/pdd/）：点领券格记时刻，点后 3 秒窗口内探针阴性只缓存 100ms 重扫（阳性仍 1 秒、窗口外仍 1 秒不加常态扫描）；直采节流 40→16ms；内容根 draw 裁到采样条带。
- 文字色：选中红不是默认色，是原生选中红 #E02E24（官方位图选中态同色，未选中灰 #666666 跟图标主色）；此前没声明 selectedLabelColor、靠显示层从图标位图算主色，来源不写明像默认。改：PddAssets.selectedLabelColor=accent 原生红，Adapter 覆写，控制器推给显示层，未选中不变。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）抖音不识别 Dock 修 + 上游玻璃全删
- 用户 00:53 报抖音现在还是不识别 Dock，并定把上游顶栏玻璃取消、其它地方玻璃也取消。日志证据：logs/device-log.txt 上传于 00:49:40，抖音段只有入口心跳、设置已同步、2.2 全部钩子已装（00:49:34-39），无认栏/挂载/诊断行——日志在进抖音约 6 秒时上传、重试 12 秒未跑完，未覆盖认栏结论；但无任何控制器行说明 attach 可能根本没进（主页活动全限定名写死、生命周期注册时主页已 resumed 都会静默不挂）。
- 认栏修（只动 apps/douyin/）：主页判据改 Splash/Main 简单名不限包名，非主页/主页活动各打一条诊断日志；入口 onActivityStarted 也 attach，生命周期注册后反射补挂已 resumed 活动；认栏加标签兜底（底部整宽行 4~6 格、后代文字含首页/朋友/消息/我至少三格，认到打日志）；显隐改看已认底栏在位不再每拍深扫 rowReady；重试链卡死 15 秒自愈。
- 上游玻璃全删零残留：顶栏玻璃（DouyinTopBar/Binding/Contract/TopTabMotion、hook/topbar 三件、顶栏频道配置字段与键）、首页/详情评论玻璃（Home/DetailCommentGlass）、玻璃材质垫片 GlassHostLayout、上游导航渲染（NavigationState/Renderer/IconArtwork/IconLayout）、收起状态机（hook/navigation 四件）、渲染策略（PostureGlass 等四件）、TargetAdapter 接口与标签本地化、TargetSpec/AppCatalog/NavigationCandidate。DouyinAdapter 瘦身为认栏+压 chrome+钩子安装；评论布局钩子只留评论层检测与导航栏外观，列表页频道身份改由可见列表根判定。保留：Aurora Dock 本身、右侧竖条、页面判据/几何（PageController/侧边栏/资料/列表/消息视口）、视频采样与纹理钩子、直播/长按/Seek 遮罩、启动兼容。
- 验证：git diff --check 通过；上游 io 子集本地 kotlinc 全量编译通过（75 个抖音适配类产出，桩仅 Glass/DockPrefs/HiddenApiBypass）；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）抖音选中图标和文字改红
- 用户 00:52 问抖音是红色还是啥，答原生选中白、品牌红蓝错影，问改红用户同意。改：只动 apps/douyin/ 图标色，不动 LiquidTab 上游逻辑——DouyinGlyphs 四格实心填充抖音红 #FE2C55（Remix 路径只换填充色，形状/分辨率/alpha边缘不动清晰度一致），DouyinAssets accent/selectedLabelColor=#FE2C55，Adapter 覆写，控制器推选中标签色；icons-svg/douyin 四格 fill 源文件 fill=currentColor→#FE2C55，line 与中间＋官方双色不变，未选中不变。
- 预览按实际 SVG 源文件路径真实渲染回读：workspace/scratch/douyin-selected-red-preview.png（未选中+选中实心逐格对照）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）快手选中改橙 + 小红书预览核查修正
- 用户 00:49 报小红书改红预览图标对不上。核查：旧预览 workspace/scratch/xhs-selected-red-preview.png 把购物袋提手画成实心圆顶（实际是 1.9 描边拱形提手、中间镂空）、纵向比例压扁（横向约10px/单位、纵向约8.5-8.9px/单位）、漏中间＋；且代码改红本身有一处漏：袋身变红后整图判彩色保留原色不再着色，提手原走黑笔会留黑。改：XhsGlyphs 提手选中同走红描边；icons-svg/xhs 四格 fill 源文件 #000000→#FF2442（提手 stroke 同红），line 不变。
- 用户 00:49-00:50 定快手实心图标和文字都改橙、原图也改橙不只是运行时染色。改：只动 apps/kuaishou/——KuaishouGlyphs 四格实心填充快手橙 #FF4906（Remix 路径只换填充色，形状/分辨率/alpha边缘不动），KuaishouAssets accent/selectedLabelColor=#FF4906，Adapter 覆写，控制器推选中标签色；icons-svg/kuaishou 四格 fill 源文件 fill=currentColor→#FF4906，中间＋本就是橙块，line 不变。未选中不变，其它家不动。
- 预览全部按实际代码路径/官方位图原图真实渲染、统一24网格同比例回读：workspace/scratch/xhs-selected-red-preview-correct.png、kuaishou-selected-orange-preview.png、three-hosts-icons-original.png（小红书/快手/腾讯先锋三家未选中+选中实心逐格对照，腾讯先锋位图与代码内嵌 base64 逐文件 md5 一致）。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）小红书选中图标和文字改红
- 用户 00:47 定：小红书实心（选中态）图标和文字都改为红色，问原图改红不影响清晰度。答：能——四格实心本是官方矢量路径（ic_xhs_*_selected 转换），只换填充色 #FF2442，形状/分辨率/alpha 边缘全不动，清晰度与原图一致；中间＋本就是红底白加号不变，未选中线框不变。
- 改：只动 apps/xhs/——XhsGlyphs 实心填充 selectedRedFiller 换小红书红，XhsAssets accent/selectedLabelColor=#FF2442，XhsAdapter 覆写，控制器推选中标签色（复用腾讯先锋那条指定色通道）。其它 20 家不动。
- 验证：git diff --check 通过；对照预览 workspace/scratch/xhs-selected-red-preview.png 回读，黑/红同 alpha 蒙版逐像素一致。完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）腾讯先锋选中文字统一先锋绿
- 用户 00:44 定：腾讯先锋实心（选中态）文字都改为绿色。根因：选中文字跟实心图标主色，首页/社群主色先锋绿 #CDFF50、游戏/我的主色黑 #222，所以那两格文字发黑。
- 改：该家 TxfAssets.selectedLabelColor=accent 先锋绿 #CCFE4F，五格选中/拖动取样层标签统一绿；未选中不变、图标原图不动。显示层加指定色通道（HostAdapter 默认 0=跟主色、DockLayer/IsoDock/IsoOverlay/FallbackDock 同口径），只有腾讯先锋控制器推非零值，其它 20 家行为不变。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）磁铁图标恢复原图观感
- 用户 00:15-00:22 定：设置图标图案太大，预览图啥样实际显示就啥样。根因：自适应图标前景制作时把图案居中放大，图案占可见区 86%（原图 66.7%、中心在高度 39% 偏上），关于页取系统图标显示的正是可见区，所以又居中又太满；图标文件尺寸本身规范（前景/背景 108dp、旧式 48dp）。
- 改：五档 ic_fg 重做——原图整幅放进 108dp 画布中央 72dp 可见区（图案相对旧前景约缩到 77% 并上移），底色层同色无缝；旧式 ic_launcher 本就是原图直缩、关于页取系统图标，三处一致不用改。tools/gen_magnet_icons.py base64 同步重生成。
- 验证：可见区合成图与原图逐像素差 0，图案占可见区高 67.0%、中心高度 38.9%；还原脚本跑后 15 文件 md5 全同。本地未推送未发行未真机验证。

## 未发行记录（2026-12-20 本地）设置图标统一：分类全线框 + 底栏主题实心刷子
- 用户 00:00-00:09 定（只动 GlassDockMiuix 设置页）：分类图标线框实心混搭要统一，全线框——社交 Reply 空气泡（选 S2）、视频 Video、购物 Store 保留、工具先定 FreezePanes 四分格（保留 T7）后 00:10 改选第三批 T6 Backup 层叠；底栏主题选 1 号实心刷子 SystemPersonalization，关于保留原线框 Info 不换（库里无实心感叹号/i，问号圆被否）。
- 改：catIconVector 社交 Messages→Reply、工具 Item→Backup；tabIconVector 主题 Theme→SystemPersonalization，关于 Info 不动；无用 import（Item/Messages/Theme/FreezePanes）删净。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-19 本地）设置总开关卡框恢复原大小
- 用户 23:49 定：总开关卡框还是原来的大小（只动 GlassDockMiuix 设置页）。
- 改：行高下限 64→56dp 恢复原样；原卡高约 72.7dp（0.2.52 截图量：上下内边距 16+16 + 两行文字约 40.7dp，分类行 56dp 定标），按钮 40dp 不撑高，撑高的是放大后的两行文字（约 46dp），上下内边距 16→13dp 抵掉文字变高，卡框回到原高；电源按钮 40/32dp、标题 20sp、副标题 15sp 放大保留。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-19 本地）设置总开关放大
- 用户 23:48 定：不用独特开关方案、不要太大、不用和分类行对齐，把现在的开关按钮放大、文字再大点即可（只动 GlassDockMiuix 设置页）。
- 改：电源触摸盒 28→40dp、图标 24→32dp，标题 17→20sp、副标题 14→15sp，行高下限 56→64dp，图标文字间隔 10→12dp。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证。

## 未发行记录（2026-12-19 本地）设置三件：预览长按拖动/立即上传折行/开关行对齐
- 用户 23:40-23:42 真机 0.2.52 截图（只动 GlassDockMiuix 设置页）：主题预览图 Dock 长按拖动没了、两种底栏都要；日志自动上传弹窗「立即上传」折两行；应用页开关行与分类行没对齐。
- 预览拖动根因：d194afa 锁页在预览区 Initial pass 消费移动事件，Miuix 官方 GlassNavigationBar 拖动循环 Main pass 见 change.isConsumed 立刻退出，长按拖动被吃；玻璃胶囊自定义拖动容忍已消费位移。改移动只在 Main pass 消费（自下而上底栏先处理、预览区后消费挡上层），down 仍 Initial 回调锁 Pager/LazyColumn、松手放开，两种预览统一。
- 立即上传：GlassDialogButton 官方 insideMargin 左右各 24dp，三等宽按钮装不下四字+48dp 内边距折行；三钮统一 insideMargin 左右 8dp + 文字 maxLines=1/softWrap=false。
- 开关行对齐：电源图标 28dp 触摸盒居中 24dp 图标 + padding 16dp，图标左缘 18dp、文字 56dp，分类行图标 16dp、文字 52dp；改左内边距 14dp + 间隔 10dp，图标左缘 16dp、文字 52dp 与分类行同列。
- 验证：git diff --check 通过；完整编译靠 CI。本地未推送未发行未真机验证，真机待验两种预览长按拖动且页面不滑、立即上传一行、开关行与分类行左缘对齐。

## 未发行记录（2026-12-19 本地）21家慢一拍审计恢复（性能等待/限频）
- 起因：用户 21:28 得物认底栏慢一拍+底色消失慢一拍，21:30 要求审计之前性能改动改了哪些、已恢复哪些、还慢的全部恢复，并定大改动先问（已记 AGENTS.md）。目的替代原生底栏，慢一拍目的就没了。
- 审计：bc2aff8 全宿主性能优化给 21 家加沉降期（挂载1.8s/切格450ms延后全树扫/采样泵/角标/图标）+同构18家降频（mask1.2s/takeOver与suppress1.6s/purge1s/LiquidTab维护800ms/底栏复查与设置同步5s），QQ清扫1.2s+切页延后450/900ms，微信/抖音采样泵隔拍+沉降延后。已恢复急扫窗的5家：支付宝3eab3d6、电信7259a14、小红书36cb133、闲鱼3cf9d3f、淘宝954214d。没改的：无（21家全被bc2aff8碰过）。
- 这次恢复16家：同构13家（阿里云盘/得物/番茄/Instagram/京东/快手/陌陌/拼多多/丝目/腾讯先锋/贴吧/联通/YouTube）照支付宝/淘宝补底色急扫窗——挂载2.5s/切格1.5s（含tabSwitchUntil）内reclear/takeOver/suppress/LiquidTab维护/mask/purge豁免沉降与分频每拍200ms跑、mask deep前4拍强制、LiquidTabPort扫带节流急扫600→200ms，番茄冷启动2.5s宽限急扫窗内一并豁免；阿里云盘Chrome铺底节流800→500ms、联通800→400ms（恢复bc2aff8前）。QQ：挂载2.5s/切格1.5s急扫窗清扫豁免沉降每拍400ms、切页当帧先扫+450/900ms补扫。微信/抖音：采样泵取消沉降延后（隔拍400ms保留，抖音只动接线未碰上游文件）。稳态节流/角标缓存/图标延后/设置同步5s保留。
- 验证：git diff --check 通过；javac全量改前改后同2291个缺依赖既有错误（-Xmaxerrs口径）零新增。本地未推送未发行未真机验证，真机待验得物等16家冷启动/切格底色即时消失、番茄冷启动卡顿、日志「<家>底色急扫 格=」。

## 未发行记录（2026-12-19 本地）淘宝底色慢一拍 + 购物车结算栏下白底
- 日志 20:41 上传、无淘宝段，未覆盖 21:25 反馈，截图+代码审计（只动 apps/taobao）。
- 底色慢一拍消失：淘宝此前没有底色急扫窗，摘底色/铺底整条链被沉降期（挂载 1.8s/切格 450ms）+ takeOver 每 8 拍 + mask 每 6 拍 + purge 每 5 拍挡住。照支付宝/闲鱼口径补：挂载 2.5s/切格 1.5s 急扫窗豁免沉降与分频每拍跑，mask deep 前 4 拍强制，LiquidTabPort 扫带节流急扫时 600→200ms；稳态节流不变。
- 购物车白底（截图：结算栏抬高后下方整片白到屏底）：feed 认不到时旧版直接 return，祖先/整页容器白底整块留着；且 Weex feed 未必带 scroll/recycler 类名。改：feed 认法加宽幅高层兜底、高度门 0.3→0.2；feed 仍认不到也先把购物车祖先链（到 decor）与宽子层背景内缩到结算底边线、线以下不刷色（登记还原，切走恢复），内容铺到底等 feed 认到补，结算高度保留不变。
- 验证：git diff --check 通过；javac 全量 54 既有错误同数零新增（淘宝那条既有 DouyinBridge 符号）。本地未推送未发行未真机验证，真机待验切格底色即时消失、购物车 Dock 后透内容不透白带，日志「淘宝底色急扫」「淘宝抬高诊断 feed」。

## 未发行记录（2026-12-19 本地）支付宝认栏慢/视频图标缺半截/翻动导航栏底色跑回
- 日志 20:41 上传、无支付宝段，未覆盖 21:21 反馈，截图+代码审计（只动 apps/alipay）。
- 视频未选中图标右半截缺：Living 字形轮廓互相重叠（外框+斜置内形），旧版 EVEN_ODD 把重叠区抵消（采样点环绕数 2、奇偶 0 实证）；改 WINDING 非零环绕，两态同改。
- 认底栏慢好几秒（11929a1 未生效）：TabWidget 直达仍要过 looksLikeBottomBar 几何闸，未布局完宽/高=0 时恒过不了、要等首页数据；改子数>=3 且未量出尺寸的 TabWidget 先接管（等分兜底、轮询换真格子），已量出尺寸不贴底的不收；认栏失败原因带 TabWidget 子数/尺寸诊断。
- 首页翻动系统导航栏底色跑回：wantsTransparentNav 旧版 paused 放行且 Window context 反解不出 Activity 就不拦，翻动/切页时宿主写回颜色的口子；改按窗口本身对 holder、Dock 活着就拦（视频格保留原生黑底除外）。
- 验证：git diff --check 通过；javac 全量 54 既有错误同数零新增（支付宝那条既有 DouyinBridge 符号）。本地未推送未发行未真机验证，真机待验认栏耗时日志「支付宝认栏装上 第N次」、视频图标完整、翻动导航栏不露底色。

## 未发行记录（2026-12-19 本地）微信返回同帧信号扩聊天 Activity + 返回宽限锁存
- 审计实锤（只动 apps/wechat，公众号 articleOnTop 路径未碰）：同帧返回信号 0 次触发——WechatEntry 返回键/点击钩子硬过滤 LauncherUI，聊天是独立 ChattingUI Activity 进不了；poll 退场期 otherOnTop/strongBlocked 把已摆回 Dock 再 hideNow 重置 HIDDEN_AT+150ms 锁，900ms 宽限要求 !otherOnTop 退场期失效，主标题恒认不到 warm 恒假，只剩 900ms 自愈+200ms 轮询≈1050ms（日志 hiddenMs 中位 1062）；看门狗不查 otherOnTop/窗口可见后台振荡；进聊天点击覆盖窄、布局探针误摆回闪回。
- 修法：①返回信号扩到聊天 Activity（Entry 点击/返回键 isBlockedPage 放行、聊天类自家重写也挂钩；箭头分支 resolveHost 摆回，箭头判定移到 visible 分支前，可见时点箭头只摆回不收，重复信号去重）；②返回宽限锁存 latchBackReturn（pause 退场/resume/leave/原生底栏摆回/返回信号都写 BACK_RETURN_AT+RETURN_AT），宽限期 poll 不许 hideNow 不重置计时（聊天页真在前台未退场/大弹层仍保护，top finishing 退场期强摆回），自愈（poll/看门狗/点击误收）写 RETURN_AT 防振荡，preDraw/焦点延迟收也尊重宽限，摆回统一清 CHAT_HIDDEN 防 preDraw 打掉；③decor 窗口不可见时 poll/看门狗只续排不 hideNow 不重置不自愈，看门狗补 otherOnTop/NON_HOST 闸；④主标题降级：负判据全无（无聊天输入框/添加朋友/明确二级标题/已知二级页）+底栏可见即确认首页，清 SUB_PAGE/NON_HOST，poll/tryShowAfterChat/看门狗/点击自愈同口径；⑤进聊天 Dock 不可见也登记 CHAT_HIDDEN（点击/原生底栏让位），探针返回分支要求先真见过聊天节点。诊断日志补信号被拒原因（2s 节流，含被拒闸名）。
- 验证：git diff --check 通过；javac 全量改前改后同 54 既有错误零新增、微信文件零报错。本地未推送未发行未真机验证，真机待验聊天返回键/箭头同帧摆回、hiddenMs 是否降到宽限内、进聊天不闪回、后台回来不振荡，日志看「返回同帧摆回 source=back-key-chat/back-arrow-click-chat」与「显隐信号被拒 reason=」。

## 未发行记录（2026-12-19 本地）QQ 内容铺底/底带清扫 BFS 救活 + 救援补 bandShell 豁免
- 审计实锤（只动 apps/qq）：fillContentBottom 与 sweepBottomStrip 两处 BFS 根节点 continue 跳过、子节点入队在循环末尾够不着，整棵树一个节点没扫——频道/联系人/动态三页内容铺底从未跑过、底带清扫从未真扫，铺底诊断又要求延高>0 或最近容器非空才打，BFS 死时恒假、日志永远没证据。救援判据缺 bandShell 豁免，底带壳被救援还原后下一扫重摘、tab3 行循环计数净 0。
- 修法：两处 BFS 根节点只跳处理照常入队子节点（底栏分支/挡板/玻璃层/不可见/视频面不下钻）；救援两处补 !bandShell 与 QqSelfMask/QqLayoutGuard 同口径；铺底诊断无条件打、限频按 tab（切 tab 立刻打、同 tab 20s 一条，含延高/最近容器/已登记数/遍历数）；同分支只填最外层命中容器、已延高容器不下钻，防多层负边距叠加顶过屏底。sweepBottomStrip 救活后 preDraw 32ms 节流真扫，判据不放宽，带内容页面容器靠 maskBgOnly 中央保护闸兜底。
- 验证：git diff --check 通过；javac 全量改前改后同 54 既有错误零新增、QQ 文件零报错。本地未推送未发行未真机验证，真机待验三页底色是否铺满、底带清扫是否误摘页面容器背景、日志「QQ:内容铺底」每 tab 是否出现。

## 未发行记录（2026-12-19 本地）未选中图标跟随深浅方式2 + 微信/QQ 补深浅判定
- 用户 21:17 选方式2、同步所有软件、只动未选中态：渲染层（iso/IsoOverlay 主层/扇形球 + FallbackDock 兜底，纯显示共用件）逐像素只翻黑/白/灰（通道差<=24），彩色保留，只翻和玻璃同侧看不清的一侧（深色玻璃偏暗灰翻亮、浅色玻璃偏亮灰翻暗，已看得清不动），alpha 原样；文字跟翻完后主色同色。选中/拖动实心图完全不动。例外保留原色：头像（IG/YouTube 末格）、keepLine 标记格（拼多多中间活动格、抖音/快手中间＋、腾讯先锋全格）、plusInline 中间按钮格（闲鱼黄圆等完整按钮图）。
- 微信/QQ 补深浅判定（此前只看系统夜间模式，历史遗漏）：各自分类内补 hostDark 同其它 19 家——原生底栏文字色优先、采样帧灰区防抖兜底、底栏纯色底、系统栏标志、系统夜间模式最后，700ms 缓存。21 家现全部 hostDark + setAppearance。
- 验证：git diff --check 通过；javac 全量改前改后同 54 既有错误零新增、改动 Java 文件零报错；Kotlin 本地无编译器靠 CI。真机待验：深/浅画面下未选中图标与文字、彩色图标不变、微信/QQ App 内单独切深色时 Dock 跟随。

## 未发行记录（2026-12-19 本地）设置主题预览锁滑动 + 预览跟随悬浮底栏选项
- 主题页预览图长按拖 Dock 时界面跟着滑（用户 21:07 真机）：按住预览底栏期间锁页面——预览区 Initial pass 消费移动事件（down/up 不消费，点按切格照常，玻璃胶囊拖动照常），同时回调上层禁 HorizontalPager 翻页与 LazyColumn 滚动，松手放开；只锁预览底栏区域，其它地方滑动不受影响。
- 预览图接上悬浮底栏选项（用户 21:08）：选 Miuix 预览显示官方 GlassNavigationBar，选玻璃显示真 LiquidBottomTabs，跟随 floating_bar_style 即时切换，同四格标签/选中态，Miuix 预览采样预览壁纸（RuntimeShader 不支持时不透明，同设置底栏门控）。
- 验证：git diff --check 通过；完整编译靠 CI，真机待验拖预览 Dock 页面不动、两种预览切换观感。

## 未发行记录（2026-12-19 本地）拼多多中间文字对不上 + 领券采样不是正下方
- 真机截图（0.2.51，21:00）：中间元旦灰圆直径约 Dock 高、图内「点我领券」压在圆底被裁，与其它四格文字对不上。根因两层：原生中间浮起圆钮不在底栏里、中间按钮遮罩只对发布键宿主跑，拼多多没压掉它，整圆压在玻璃上；抓到的宽活动图又放大到 28-38dp，图标+标签竖排把中间标签顶低。日志 20:41 上传、无拼多多段，未覆盖本次反馈。
- 修法（只动 apps/pdd）：中间活动图恒进 24dp 图标盒与其它四格同基线（宽图墨迹占盒宽约 22dp），原生整图带标签行时只裁标签上方图标部分、标签用 Dock 自己文字；借中间按钮遮罩压掉原生浮起圆钮（判据收紧 36-96dp 近方形/贴中线 48dp/跨底栏上沿，底板几何清扫不跑防误压卡片），点击仍转发原生中间格。
- 领券采样：上一版窗口直采把玻璃拍进来、玻璃区上下翻折镜像填充，用户指出采的不是正下方。改内容根视图（android.R.id.content）PixelCopy 只采它自己的层，正下方领券内容原位进玻璃、Dock 是 decor 兄弟节点不回授不用镜像；内容根连败 3 次回落窗口镜像保底。首帧日志分「内容根正下方/窗口镜像」判读。
- 验证：git diff --check 通过，javac 全量改前改后同为 100 既有错误（本地缺依赖口径）零新增、改动三文件零报错；对齐预览图 scratch/pdd-center-align-preview.png 五格基线齐。完整编译靠 CI，真机待验中间圆钮是否压净/文字对齐、领券玻璃是否糊正下方内容。

## 未发行记录（2026-12-19 本地）Instagram 返回慢一拍/不出现 + 首页＋没收 + Reels 盖画面
- 真机结果（0.2.51，20:37）：九件里不跳了，其它照旧——分享/评论/≡/搜索框/爱心/头像页＋/搜索收藏/别人主页返回慢一拍或不出现，首页左上角＋点开 Dock 没收；20:38 追加 Reels 底色与控件抬高一点盖住画面。日志 20:33:48 上传覆盖今晚 IG 操作（20:27-20:30）。
- 日志实锤两处：①20:28:49 分享面板关了 Dock 恢复显示，同秒 startActivity「提前收」置 paused，心跳暂停=1 挂到约 20:29:20（旧复查 1.6s 只查一次、焦点没回来就放弃，paused 锁死）；②20:30:29 推入页放回同秒底栏在位=false，20:30:32 才恢复显示（放回被底栏几何继续按住）。
- 修法（只动 apps/instagram）：点击/返回同帧信号同微信口径（performClick before：顶栏＋/爱心/收藏/分享评论更多当刻收、左上角返回箭头当刻摆回；返回键当刻摆回，输入法开着不摆；误点 1.2s 自愈）；返回宽限 700ms（面板/推入页放回转移、弹层 dismiss、返回信号后轮询不许再收，另一 Activity 不受宽限）；提前收复查 400ms 重试约 6s 且栈顶是本页即解暂停（不只认焦点）；收着期间信号 tick 快复查不等 200ms；面板/推入页关闭提前放阈值放宽（下滑 35%→18% 屏高、alpha 0.35→0.55、推入右移 12%→6% 屏宽、顶部菜单收缩 50%→65%）。
- Reels 盖画面：窗口链拉伸此前进 Reels 只停跑不还原，首页拉满的祖先链（height=MATCH_PARENT/paddingBottom 归零/内容容器补高）+ LayoutGuard 强制登记残留，画面底边被拉到 Dock 后面；现进 Reels 按原值还原全部动过的层并注销守卫，离开重新拉伸。bleedContent 清掉的列表 paddingBottom/clipToPadding 进 Reels 同步还原。控件补偿 raise 本就关闭、延伸链本就还原，核对无残留。
- 验证：git diff --check 通过，javac 全量 53 既有错误与改前同数零新增；完整编译靠 CI，真机待验九件返回时序、首页＋收起、Reels 底边不再盖画面。

## 未发行记录（2026-12-19 本地）设置删液态玻璃风格 + 悬浮底栏选项 + 弹性过滚
- 设置页只留 Miuix 一种风格：界面风格选项删，液态玻璃专属代码（Kyant 选项/日志弹窗悬浮层、渐进顶栏+自绘大标题、LiquidToggle、玻璃卡/行分支、单色主题分支）整套删，ui_style 配置不再读取（旧值升级后直接落 Miuix，不崩）；宿主 Dock 玻璃与手机预览 Dock 不动。
- 悬浮底栏选项（主题页）：默认 Miuix 官方 GlassNavigationBar（KernelSU 3.3.2 同款参数：左右 24dp、最大宽 400dp），可选「玻璃」= Aurora 自己的 Kyant 玻璃底栏；持久化 floating_bar_style，切换即时生效。
- 弹性过滚对齐 KernelSU：每页独立 MiuixScrollBehavior + overScrollTopAppBar（overScrollVertical 偏移喂顶栏），内容不足一屏也能上下拖压回弹；此前四页共用一个 behavior、未接 overScrollTopAppBar。鸣谢独立窗口同接法，返回箭头换 miuix Symbol ChevronBackward（28dp，同 KernelSU）；鸣谢页加「鸣谢」大标题顶栏（官方 GlassTopAppBar 同设置四页：expandable 大标题滚动收起、渐进模糊，返回箭头进顶栏 navigationIcon 玻璃圆钮），此前只有返回箭头无标题。
- 应用图标换磁铁（本地 1379846）随下一版带上。
- 应用页分类标题加 miuix Symbol 图标（同底栏/鸣谢箭头风格，24dp 颜色跟随主题）：社交 Messages、视频 Video、购物 Store、工具 Item（百宝箱，用户选定）。
- 修 0.2.51 设置页点弹窗闪退（真机 2026-12-19 20:12 报告，日志未覆盖：仓库日志还是 0.2.50、17:15 上传）：miuix 弹窗打开时要 LocalNavigationEventDispatcherOwner，旧挂载是手动 ComposeView 挂原生 Activity 只补 Lifecycle/SavedState 两个 owner，弹窗一开抛「No NavigationEventDispatcher was provided」。设置/鸣谢 Activity 改 ComponentActivity + setContent 正规挂载（新增 activity-compose 1.13.0，同 KernelSU），手动 owner 删除；设置进程加崩溃捕获落 host.log。真机待验：Miuix 悬浮底栏观感/安全距、两种底栏切换、弹性拖压、删风格后各页无残留异常。

## 0.2.51（2026-12-19）0.2.50 问题修复 + 13 家官方图标 + 角标镂空圆环 + 原图原色 + 设置 KernelSU 对齐

### 改了什么
- 问题修复：丝目首页跳/消息动态角标选中才显示、QQ 动态红点误报数字/QQ 三界面底色内容铺底、日志上传失败重试补传、支付宝识别慢直达 TabWidget、抖音认栏/顶部控件点击、闲鱼卖闲置慢消失、京东消息角标/原生轮廓、拼多多领券透明采样镜像填充/首页角标、小红书冷启动底色急扫。
- 图标：QQ Lottie 真路径，淘宝/支付宝官方 iconfont 真矢量，YouTube experimental 真矢量含圆形＋，闲鱼/京东/拼多多（中间活动运行时抓原生）/贴吧/丝目/联通/电信/腾讯先锋/得物官方位图原图；图标存档说明同步贴吧/丝目。
- 全局：角标改镂空圆环红色透明模糊玻璃；21 家图标原图原色不重染、文字跟随图标原色。
- 设置：按 KernelSU 3.3.2 代码参数/官方组件对齐（卡片/排版/安全距/整页翻滚/大标题顶栏滚动模糊/弹窗位置/Symbol 图标），Dock 玻璃保留 Aurora 自己的 Kyant，状态卡改「已激活」，液态玻璃版排版与 Miuix 版一致。

### 验证
- 本地 git diff --check 通过，各批 javac 既有错误同数；Kotlin（角标圆环/设置 miuix-glass/Symbol）本地无完整编译，靠 CI。真机待验：上述问题修复、13 家图标清晰度大小、角标圆环观感、原图原色、设置对齐与切换不位移。

## 0.2.50（2026-12-19）显隐/返回时序一批 + 角标上移 + 支付宝/电信急扫

### 改了什么
- 微信：显隐逻辑重做，点击同帧收、返回同帧摆回（performClick/返回键/返回箭头信号，不等页面动完），返回不出现自愈放宽；＋菜单不隐藏、添加朋友隐藏、文章页安静不变。
- Instagram：分享/评论面板翻动不跳、返回立马出现（首页/Reels）；「≡」更多面板、搜索框、左上角＋、右上角爱心、头像页＋、搜索收藏、别人主页返回同口径修。
- YouTube：首页/Shorts 评论返回、搜索返回慢一拍+跳一下修（关闭中提前放、自愈不抢、搜索证据不盲粘）。
- 角标：全局位置上移，顶边高出图标墨迹顶 6dp（原 2dp），大小 15/8 不变。QQ 消息角标自绘数字反射读（原生 19 不再显示红点），频道/联系人/动态三界面底色修。丝目首页抬高不跳、消息角标扩扫+诊断。
- 支付宝：认底栏底色慢+底色跳修（底色急扫窗）。电信：原生底栏偶尔跑出来、好久才识别、底色跳修（退役旧底栏继续压+冷启动门收紧+急扫窗）。拼多多：领券采样位置原位直采、切格即采样不跳。

### 验证
- 本地 git diff --check 通过，javac 597 源 38 既有错误同数。真机待验：微信进出聊天同帧/返回不缺席、Instagram 各面板返回、YouTube 评论/搜索返回、角标高度/QQ 数字 19/三界面底色、丝目首页/消息角标、支付宝/电信识别与底色、拼多多领券采样。

## 0.2.49（2026-12-19）全宿主性能优化 + 角标固定/位置/墨迹锚点 + QQ/Instagram/YouTube/电信/支付宝/淘宝/拼多多一批

### 改了什么
- 性能：21 家冷启动/切格沉降期延后全树扫、采样、角标扫、图标重建，显隐/底色守卫/选中同步不降频；同构降频、DEX 扫描后台化。刚进软件卡、点 Dock 切 tab 钝重点优化。
- 角标：优先级统一数字>红点>文字>图片；大小固定（红点 8dp、数字/文字/图片高 15dp，QQ 原生比例）；位置压住图标右上角一点点，锚点跟每张图标实际墨迹右上角走（右上角空的形状不飘）。
- QQ：消息角标数字优先，频道/联系人/动态底色占位层豁免。Instagram：显隐同帧、分享翻动 Dock 不冒。YouTube：页脚两行完整、更多菜单不抖、搜索页收 Dock、频道/历史等不收、首页上滑消失下滑出现。电信：冷启动误认门、降频、消息角标。支付宝：降频、视频角标、视频底部回原生高度/无白带/收起圆不压搜索条。淘宝：结算栏抬到 Dock 上方 4dp、底色去除、两处抬高不跳。拼多多：视频评论框稳定出现、视频直切领券无底色、领券窗口直采采样。含 0.2.48 微信显隐同帧/丝目首页按钮/丝目消息角标。

### 验证
- 本地 git diff --check 通过，javac 597 源 38 既有错误同数，Kotlin 检查过。真机待验：冷启动/切格卡顿、各家角标大小位置、QQ 底色、Instagram 显隐分享、YouTube 五件、电信冷启动/角标、支付宝视频底部、淘宝结算、拼多多评论/领券底色采样、微信显隐、丝目首页。

## 未发行记录（2026-12-19 本地）角标固定大小：21 家统一尺寸

- 用户 04:09 全局问题「角标固定一下大小」。审计：渲染只有共享显示层三处（iso/IsoOverlay 主层+扇形、FallbackDock Canvas 兜底），识别不动；此前红点 8dp、数字/文字药丸高 15dp 已固定，但图片角标 18dp 高于药丸、玻璃层字号 9sp 随各宿主字体缩放变（兜底 9dp 定值，两层不一致）。
- 统一固定尺寸（两文件同名常量 BADGE_*_DP，改一处同步另一处）：红点直径 8dp；数字/文字/图片高一律 15dp、最小宽 15dp，位数/字数只变宽不增高（数字每多一位 +6dp、文字每多一字 +9dp）；字号 9dp 定值（dp 转 sp 不随宿主字体缩放），单行不换行。
- 验证：git diff --check 通过；全仓 javac 597 源 38 既有错误同数。未真机验证、未发行。

## 未发行记录（2026-12-19 本地）微信 Dock 显隐慢一拍深挖+返回不出现自愈

- 用户 0.2.47 重报：进聊天隐藏慢、返回首页慢一拍有时不出来。只动 apps/wechat/WxDockController。
- 砍延迟：POLL 400->200ms、信号 tick 合并 100->16ms、聊天布局探针节流 32->16ms、返回确认节流 35->8ms、显示锁 500/700->150ms、kickShow 第二档 80->16ms、退场检查档加密（0/16/32/60/120/240/450/700）。
- 先显隐后验证：原生底栏摆回/首页 resume 即硬证据，当帧用上一帧玻璃摆回，不等 tryShow/homeReadyNow 全扫；poll 内 refreshTabs 移到显隐之后，角标全扫不挡摆回。
- 返回不出现自愈：首页主标题在+原生底栏可见+无聊天输入框而 Dock 藏超 600ms，强制摆回并打诊断（lock/strict/warm/active/front/blocked/NON_HOST/SUB）；host-watch 600ms 看门狗兜 poll 死掉。
- 诊断：进聊天 hideCost、原生摆回/resume showCost+elapsed。
- 验证：git diff --check 通过；全仓 javac 597 源 38 既有错误同数，微信零新增。未真机验证、未发行。

## 未发行记录（2026-12-19 本地）角标判据整体收紧：误报过滤+漏识别补形态+诊断补全

- 用户真机 0.2.44：角标红点有的识别不到、有的识别错误。21 家 badgeOf 同步收紧（每家在各自 apps 分类）：位置门 cx>=0.52/cy<=0.55（强名字放宽一档）、标签区/图标本体/选中指示排除、数字必须红底/红字/强名字/未读文案（小字号 alone 不再认）、文字必须红底或强名字且运营文案过滤、红点必须红色或强名字（弱提示 dot/msg/red 删除）、候选按特征打分取最高不取最大数字、橙色角标色认。
- 漏识别补：contentDescription/stateDescription 未读数（格本身+子层，Compose 语义）、Material BadgeDrawable overlay 反射读数/红点、自绘强名字（badge/reddot/unread/msgview/optindicator）无红色也可认红点、扫描预算 80->120。
- 诊断：每格识别日志变化时打（含拒绝候选类名/几何/文字/拒绝原因），无变化 60s 限频；打开一圈日志可逐家判漏/错。落点清单不变。
- 验证：git diff --check 通过；全仓 javac 38 既有错误同数（与基线逐条 diff 相同）。未真机验证。

## 未发行记录（2026-12-19 本地）微信 0.2.44 点击闪退重启防御修复（未定罪）

- 用户装 0.2.44 后点击微信就重启闪退，日志不覆盖、无崩溃栈。审计 0.2.43->0.2.44 微信三批（＋菜单/显隐慢一拍/角标）：钩子与角标扫描均有 try/catch，未找到能定罪的未捕获异常。最可疑三处：①新 View.setVisibility/addView 显隐信号处理中改 Dock 显隐重入钩子、非主线程直接碰 View；②startActivity 包装 Context 新路径 activityOfContext 无深度上限，base 自引用即主线程死循环；③聊天退场信号无去重（performPause/onPause/事务 hide 连发），每条打日志+排 6 档检查，洪泛堵主线程。
- 防御（只动 apps/wechat/WechatEntry+WxDockController，不回退角标/显隐功能）：显隐/addView 信号 ThreadLocal 重入守卫、非主线程转投主线程；Context 链深度上限 20+自引用断开；聊天进/退信号全身 try/catch+warnOnce 诊断、退场 250ms 去重；角标扫描异常改 warnOnce 留痕。
- 验证：git diff --check 通过；全仓 javac 38 个既有错误同数、微信零错误。未真机验证、未发行；若仍闪，日志应有 wx-vis-signal/wx-chat-enter/wx-chat-leave/wx-badge-scan 或崩溃栈定罪。

## 未发行记录（2026-12-19 本地）微信 ReaderAppUI 崩溃收窄：非首页不碰布局

- 0.2.44 真机崩溃栈（02:56 日志）：发现页进 BizFlutter 后启动 ReaderAppUI，onCreate initView 里 MMPullDownView 为 null NPE，relaunch 同崩。审计未找到 Aurora 直接摘除该 View 的路径（钩子均只读/只认底栏聊天类），但非首页 Activity 启动时 Aurora 仍会挂 decor 监听、setContentView/fragment 弱信号扫树判首页。收窄：ReaderAppUI 纳入文章安静页（轮询/守卫/看门狗只续排）；弱框架信号只服务首页（类名 LauncherUI 或已登记首页），非首页不挂监听不扫树、只收 Dock；isHost 对文章/阅读页不扫树。只动 apps/wechat，未真机验证。

## 未发行记录（2026-12-19 本地）丝目首页/动态 + QQ 消息页背景色

- 用户 03:03-03:04 真机（0.2.44）：丝目首页布局没恢复原生、动态界面背景色被影响，QQ 消息页背景色也被影响。日志无丝目段、QQ 只有心跳，无截图，代码审计。
- 丝目：此前无真列表身份保护，清扫按几何摘背景/压 alpha，动态列表行滚进底带被误摘。补 SimuSelfMask.insideContentList 中央拒绝+还原（clear/guard/mask/enforce/reclear/stripGuard）；背景同步收窄为整页纯色才复制到滚动容器（旧口径把内层卡片/渐变背景拉满整页改页面色）；首页抬高改实测闭环（只补卡片底超出 Dock 上方 4dp 目标的那截、卡片层不够高不 pad 免压缩内层布局）。诊断：真列表背景保护/背景同步跳过/首页卡片顶高 padB。
- QQ：真列表保护漏三处——insideContentList 不含列表本体、reclearBackgrounds 无检查（重绑刷回再摘/升级压 alpha）、LayoutGuard 登记后回收进列表仍拦宿主重绑。补本体+类名提示+深度、reclear 还原、守卫登记/分发点遇真列表解除登记放行。诊断：QQ真列表背景保护限频行。
- 验证：javac 38 既有错误同数（见提交说明）。未真机验证：丝目首页卡片位置/动态背景、QQ 消息页背景。

## 0.2.48（2026-12-19）微信显隐同帧 + 丝目首页按钮 + 丝目消息角标

- 微信：先显隐后验证同帧摆回，砍轮询/合并/显示锁延迟，返回不出现 600ms 自愈。
- 丝目：首页卡片整层抬高按钮不再露头，消息角标位置门放宽+高饱和品牌色+父层 overlay。
- 验证：javac 38 既有同数；真机待验微信进出聊天、丝目首页/消息角标。

## 0.2.47（2026-12-19）微信添加朋友收 Dock + 丝目/QQ 背景 + 角标判据收紧（含 0.2.46 看一看崩溃收窄）

### 改了什么
- 微信：添加朋友页 Dock 立刻收（类名/Fragment/标题带三路），＋菜单打开仍不收；含看一看 ReaderAppUI 崩溃收窄。
- 丝目：首页抬高实测闭环恢复原生布局，动态真列表背景保护，背景同步只整页纯色。QQ：消息页真列表保护补漏。
- 角标：判据收紧挡误报，补 contentDescription/BadgeDrawable/自绘强名字漏识别，诊断每格打拒绝候选。

### 验证
- 本地 git diff --check 通过，javac 38 既有同数。真机待验：看一看不闪、添加朋友收 Dock、丝目首页/动态、QQ 消息背景、角标漏/错（打开一圈看日志诊断）。

## 0.2.46（2026-12-19）微信看一看 ReaderAppUI 崩溃收窄 + 0.2.45 防御

### 改了什么
- 崩溃栈：ReaderAppUI.onCreate initView 里 MMPullDownView 为 null。未找到 Aurora 直接摘 View 路径，收窄越界：非首页 Activity 不挂 decor 监听不扫树只收 Dock，弱框架信号只服务首页，ReaderAppUI 纳入文章安静页，启动诊断行。含 0.2.45 三处防御。

### 验证
- 本地 git diff --check 通过，javac 38 既有同数、微信零错误。真机待验：发现页进看一看不再闪退。

## 0.2.45（2026-12-19）微信点击闪退防御

### 改了什么
- 微信 0.2.44 点击重启闪退，日志未覆盖无崩溃栈，未定罪。防御三处最可疑：显隐/addView 信号重入守卫+非主线程转投主线程、Context 链深度上限防死循环、聊天退场信号去重防日志洪泛；进退/角标异常 warnOnce 留痕。只动 apps/wechat，不回退角标/显隐。

### 验证
- 本地 git diff --check 通过，javac 38 既有错误同数、微信零错误。真机待验：微信点击不再闪退；若仍闪看新日志 warnOnce/崩溃栈。

## 0.2.44（2026-12-19）角标实时跟随原生 + 丝目首页下沉 + 微信＋菜单/显隐慢一拍 + 支付宝理财视频底色

### 改了什么
- 角标：实时跟随原生，数字/文字/红点/图片自动识别同形态，原生出现/变化/消失 Dock 同步。落点按用户清单：消息格保证，微信微信/通讯录/发现、QQ四格、番茄我的/赚钱、闲鱼同城、得物探索、联通我的、快手首页、丝目动态，支付宝理财/视频不接，没念到的格不加。
- 丝目：首页画面下沉修（抬高补 container 伸进导航条那截），其它四页底色口径不动。
- 微信：右上角＋菜单不再隐藏 Dock；进聊天隐藏/返回首页显示慢一拍修（早信号+返回锁+列表行误读），目标与公众号/服务号一致同帧。
- 支付宝：理财/视频底色修（视频保留原生只保留控件位置、铺底照跑；WebView/RN容器作链内叶子补高；多候选根各扩链）。

### 验证
- 本地：git diff --check 通过；全仓 javac 38 个既有错误同数、角标/微信文件零新增；完整构建靠 CI。
- 真机待验：各家角标出现/变化/消失与形态、丝目首页卡片位置且其它页无底色、微信＋菜单不收 Dock 且进出聊天同帧、支付宝理财/视频无底色且视频控件原生位置。

## 未发行记录（2026-12-19 本地）角标定稿：实时跟随原生 + 用户清单落点 + 数字/文字/红点/图片四形态

- 原则（用户确认）：自动识别原生形态同形态显示，原生出现/变化/消失 Dock 同步，不残留不延迟。每轮刷新（各家 poll/信号）逐格重扫原生格，签名含编码+文字+图片身份，变了才推渲染层，消失清零。
- 落点（用户清单，没念到的格不加）：有消息 tab 的保证消息格（消息/私信/聊天/Messages/Chats/Direct/Inbox）；微信 微信/通讯录/发现；QQ 消息/频道/联系人/动态四格；番茄 我的/赚钱；闲鱼 同城+消息；得物 探索（+消息如有，规格标签现为社区、探索靠原生读名）；联通 我的；快手 首页+消息；丝目 动态+消息；支付宝只消息、理财/视频明确不接。阿里云盘/YouTube/腾讯先锋无消息格且未点名，不接。
- 形态：编码 0 无/-1 纯红点/-2 文字/-3 图片/1~99/100=99+；文字读原文字照画（右上小字号短文本+红底/红字/角标名，过滤价格折扣券金币等运营文案）；图片复制原生 Drawable（constantState 新实例+mutate 转 Bitmap，同对象同尺寸缓存），复制不到/自绘无 Drawable 退红点。通道 DockLayer 并行 setBadgeTexts/setBadgeImages，IsoOverlay 与 FallbackDock 都画；每家识别逻辑在各自 apps/<app>/ 控制器内。
- 验证：git diff --check 通过；全仓 javac 38 个既有错误同数（Kotlin 桥不在源集）、角标文件零新增。未真机验证：21 家角标出现/变化/消失同步、各形态识别准确率、运营文案误报、得物探索读名、图片角标观感；诊断日志「<宿主>:角标识别」待真机对。

## 0.2.43（2026-12-19）微信公众号文章闪退：文章页前台主进程全面安静 + 崩溃捕获重装

### 改了什么
- 微信：0.2.42 子进程已摘干净，但进公众号文章页后主进程仍冷重启且无崩溃栈。文章/WebView 页在前台时主进程全面安静（首页 poll、suppress guard、host watch 只续排，不扫树不泵采样，不给文章页 decor 挂监听）；崩溃捕获在 Application.onCreate 后重装并包住微信自家 handler，栈同步有序广播送达；子进程诊断改到 Application 后发；文章页 resume/pause 诊断。

### 验证
- 本地：git diff --check 通过；全仓 javac 38 个既有错误同数、apps/wechat 零错误；完整构建靠 CI。
- 真机待验：公众号文章不再闪退重启；若仍闪，日志应有带 process= 的崩溃栈或 resume 后无 pause 的死亡框定。

## 未发行记录（2026-12-19 本地）微信公众号文章仍闪退：文章页前台主进程全面安静 + 崩溃捕获重装

- 0.2.42 真机日志（上传 00:25:09）：子进程已摘干净（00:24 段 appbrand/push 只剩设置同步、无生命周期回调行），但主进程仍死——00:24:40 MMWebViewUI 启动，00:24:47 Splash 冷重启，00:24:54 进 BrandServiceTimelineUI，00:24:56 又冷重启；全程无 Java 崩溃栈。子进程诊断行也没出现：装载时还没有 Application，writeAlways 拿不到 Context 直接丢。
- 改法（只动 apps/wechat/）：①文章/WebView 页在前台时首页 poll 只续排不扫树不泵采样，suppress guard/host watch 同样只续排，不给文章页 decor 挂监听、框架信号直接放行——xweb 渲染期间主进程活动降到零；②崩溃捕获在 Application.onCreate 后重装（装载时装的会被微信自家 handler 覆盖），把当前 handler 包起来，栈改同步有序广播等回执送达；③子进程诊断改到 Application.onCreate 后发；④文章页 resume/pause 诊断行，框定死亡时点。
- 验证：git diff --check 通过；全仓 javac 38 个既有错误同数、apps/wechat 零错误。未真机验证：文章是否还闪退；若还闪，日志应有带 process= 的崩溃栈（native 崩溃仍抓不到）或 resume 后无 pause 的死亡框定。

## 0.2.42（2026-12-19）QQ 背景修复 + 抖音更正到 LiquidTab v2.2.0 全移植 + 微信子进程摘钩子

### 改了什么
- QQ：0.2.41 真机消息/动态背景色仍消失、联系人系统导航栏带、频道底色延迟盖上。日志证页面背景保护闸从未触发（列表行高/位置够不到门槛）。改真列表身份中央保护与救援（列表内层不摘背景不压 alpha、误摘误压还原）、晚到容器每帧守卫、底带扫描预算放宽。
- 抖音：此前移植的是 LiquidTab v2.1.0（克隆没拉最新标签），更正到公开版最新 v2.2.0 全量：抖音适配 36 文件原样搬入（顶栏/评论玻璃/侧边栏/列表/资料页/直播长按 Seek 遮罩/启动兼容等），Dock 仍 Aurora Kyant 玻璃+Remix 图标+右侧竖条，顶栏/评论材质面为 Aurora 面板 shim（无上游折射模糊）。纹理钩子装载失败修复。认栏判据 2.2 与 2.1 相同、真机认不到，本批不放宽、埋认栏诊断（抖音版本/候选 root_view 几何），等真机数据定放宽口径。
- 微信：点公众号文章闪退，日志停在闪退前无栈，文章走 xweb 子进程。子进程摘钩子只留设置同步（钩子全限主进程），崩溃捕获扩到全部子进程带进程名，文章页启动诊断。

### 验证
- 本地：抖音移植层 Kotlin 全量编译 0 错误；全仓 javac 既有错误同数无新增；git diff --check 通过；完整构建靠 CI。
- 真机待验：QQ 四页背景完整/频道底色不再延迟/联系人导航带消失；抖音钩子装载日志、认栏诊断数据、顶栏评论 shim 观感点击、纹理采样、竖条；微信公众号文章不再闪退（若还闪看带进程名的崩溃栈）。

## 未发行（2026-12-18 本地）抖音移植更正到 LiquidTab v2.2.0 公开版全量

- 此前移植的是 v2.1.0（本地克隆没拉最新标签），用户 19:45 解除抖音冻结令「把 2.2 全部移植过来」。抖音适配 36 文件原样搬入（顶栏/评论玻璃/侧边栏/列表/资料页/直播长按 Seek 遮罩/启动兼容/导航状态与渲染器/图标 artwork 等），框架依赖 compat/config/topbar/navigation 等小文件原样搬；TargetAdapter/AppCatalog 只抽接口数据类、注册表不搬；GlassHostLayout/HookConfigReader/GlassInstaller 同签名 shim（上游 15k 行自绘渲染器不搬，Dock 仍 Aurora Kyant 玻璃+Remix 图标+右侧竖条，顶栏/评论材质面为 Aurora 面板 shim：圆角半透明面+选中胶囊+上游状态前景绘制+槽位点击 performTap+每帧 onHostFrame/preDraw，无上游折射模糊/backdrop 合成）。
- 纹理钩子装载失败根因修复：旧接线反射伪造 de.robv 混淆 LoadPackageParam 无参构造必炸；现用上游 compat POJO 参数，bootstrap 提前装、onConfigurationReady 先于 installHooks、进程内 once、开关迟开补装。
- 认栏判据 2.2 与 2.1 逐字相同、真机已证认不到，本批不放宽判据，埋诊断：重试耗尽打一条（抖音版本/活动/decor 尺寸/全部 root_view 候选深度宽高宽比子格可点向量），等真机数据再定放宽口径。
- 验证：移植层 Kotlin 全量本地编译 0 错误（android-37+api-82，androidx/hiddenapibypass 用桩、真依赖 Aurora 已有）；全仓 javac 只剩 SettingsHost 2 个既有错误（Kotlin 设置页不在 javac 源集）；36 文件与上游逐字节一致核对通过。未真机验证：认栏诊断数据、顶栏/评论玻璃 shim 材质面、启动兼容钩子、全部钩子装载日志。本地提交，未推送未发行。

## 0.2.41（2026-12-18）抖音只留公开版基础 + 17 家真机问题整批修 + 审计遗漏补齐

### 改了什么
- 抖音：Aurora 自家抖音代码全部删除，只留上游 LiquidTab 公开版基础代码，Dock 换成 Aurora 液态玻璃 Dock，多一个右侧竖条；收起圆圈/停留自动收起/显隐排除/频道绑定/显隐动画一并删除，显隐跟原生底栏走。净删约 1.9 万行。
- 底色/白带：丝目（除我的外底色）、电信（白色底色）、支付宝（白色底色）、快手商城（白色底色）——内容真铺到屏底，内边距带不再透窗口底/白底，滚动容器保留底部补偿。
- 番茄：冷启动卡/闪退嫌疑（Texture 锚点改后台安装、冷启跳清扫、崩溃栈诊断）、书架编辑态收 Dock 还原原生操作栏、我的页右上角展开层收 Dock。
- 采样：Dock 一半盖视频一半盖静态图时的透明分界，20 家改统一模糊（覆盖不足改 painter+位图垫底）；抖音按用户决定未动此项。
- 控件/点击：淘宝购物车结算栏压 Dock+白底连片、拼多多多多视频评论点不开、得物底排按钮被挡滑不动白卡背景被压、小红书侧边栏关闭 Dock 慢一拍、阿里云盘 + 恢复原生位置、贴吧 +管理点击上跳、联通回顶部钮被盖、陌陌三界面右下控件统一 Dock 上方 4dp、快手精选取消抬高、快手我的页原生内容消失、快手商城领券条恢复原生不透明。
- YouTube：页脚隐私权限政策行消失、头像出现不及时、Dock 有时候会消失。
- QQ：消息/动态背景色被消失、频道下面底色、联系人系统导航栏底色。
- 腾讯先锋：点中间 + 弹窗后系统导航栏透明，弹窗时恢复原生。
- 审计遗漏补齐：删共享层 setFeedCollapseProgress 死代码；Instagram/YouTube/番茄/淘宝/京东/支付宝 6 家保留原生视频区挡板只盖胶囊（同拼多多口径）；小红书/闲鱼/淘宝/贴吧/腾讯先锋/番茄/京东/联通/电信/陌陌/丝目/支付宝 12 家内容卡片保护，清扫不摘卡片背景。

### 验证
- 本地每件 javac 既有错误同数（Kotlin Bridge 不在源集、无新增），git diff --check 通过；完整构建靠 CI。
- 真机待验：整批逐家冷启/切格，重点抖音公开版基础+Dock+竖条、丝目/电信/支付宝五格无底色、番茄冷启不卡不闪退编辑态操作栏、采样分界消失、快手精选不抬高我的页资料完整、YouTube 页脚两行头像及时 Dock 不消失、QQ 四页背景与底色、腾讯先锋弹窗导航栏；另 0.2.40 遗留 21 家冷启、QQ/YouTube 无 VerifyError、鸣谢新窗口、快手拉伸 video= 诊断。

## 未发行（2026-12-18 本地）补审计三处遗漏：死代码删除 + 6 家挡板只盖胶囊 + 12 家内容卡片保护

- 用户 15:17 选「先补遗漏再发行」。三路只读审计后实施，不动抖音（冻结），每家只动自己 apps/<app>/ 分类，共享层只删死代码。
- ①死代码：setFeedCollapseProgress（抖音收起进度直驱）抖音收起删除后零调用方，状态恒 -1f 分支永假。DockLayer 接口默认方法、IsoDock 反射桥、IsoOverlay 状态/setter/GlassSurface 参数整链删除，collapseProgress 简化为布尔收起动画一行，行为逐帧等价；全仓 grep 零残留，setFeedCollapsed 布尔链保留。
- ②挡板：Instagram/YouTube/番茄/淘宝/京东/支付宝 6 家保留原生视频区与拼多多修前逐字同病（展开态整宽挡板吃胶囊外点击），逐家按拼多多口径加 videoKeepNative 分支，展开态挡板只盖胶囊、胶囊外穿透，收起态只盖圆、非视频页整宽不变。实际哪颗控件点不开取决于控件是否落带内胶囊外，代码层同病、真机逐家验。
- ③内容卡片保护：逐家审计 17 家——微信/YouTube/Instagram/拼多多等价保护无风险（onlyOwnBar/五重跳过/身份判据），阿里云盘基本等价；小红书/闲鱼/淘宝/贴吧/腾讯先锋/番茄/京东/联通/电信/陌陌/丝目/支付宝 12 家有风险，照得物/快手口径在各自 maskBgOnly/maskOnce/LiquidTabPort.sweepBand 三处加 isContentCard（>72dp+文字/图标/可点子项+非底栏祖先），navStrip 直达旁路同闸；额外路径腾讯先锋 TxfDock.clearBarTwin、京东 JdChrome.suppressBarShell、电信 TelecomChrome.clearBandLayers、阿里云盘 guardShell 子项、番茄/联通/电信/丝目/支付宝 stripGuard 容器支路、闲鱼/贴吧/腾讯先锋 maskCenterBlock 同判据。存量登记被 reclear 升级压 alpha 一层得物/快手现版也未做，本批未加救援。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集、无新增），git diff --check 通过。未真机验证：布尔收起动画手感、6 家视频区胶囊外控件可点且无误切格、12 家卡片背景不被摘且底色仍去除。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）腾讯先锋中间＋弹窗系统导航栏透明

- 用户 15:08 截图：点中间＋弹出「发现更多精彩玩法」底部弹窗，系统导航栏那一条透明了，应恢复原生。日志 13:39:10 上传、内容到 13:38:56、腾讯先锋零行，不覆盖反馈，以下为截图+代码审计。
- 根因：导航栏强制透明不分场景——wantsTransparentNav 只看 holder 存活未暂停，弹窗若是 Dialog，它自己窗口的导航栏色也被钩子改成透明；弹窗若是页内层，它盖住 Dock 但 Dock 还在下面「显示」，每轮 applyNavBar 照样把导航栏压透明。
- 修（只动 apps/tencentpioneer/，不动抖音）：①wantsTransparentNav 只认宿主主窗口，且 Dock 显示中、无弹层记账、页内弹窗未开才强制透明，Dialog 窗口一律原生。②页内底部弹窗结构判据（整宽≥98%、高30%~80%、顶边25%以下、底边贴导航栏上沿、带可点/文字子项，排除底栏/玻璃/挡板）：认到当轮 restoreNavBar 还原原生并停 applyNavBar，关掉自动恢复透明。诊断行「腾讯先锋底部弹窗开/关，导航栏还原原生/恢复透明」。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，腾讯先锋一处为既有 DouyinBridge 引用行、无新增），git diff --check 通过。未真机验证：中间＋弹窗导航栏恢复原生不透明、关弹窗 Dock 下导航栏恢复透明、普通页底色不回、弹窗判据不误伤信息流底卡。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）QQ 消息/动态背景色消失 + 频道底色 + 联系人导航栏底色

- 用户 15:04 四张截图：消息和动态背景色被消失了，频道下面还有底色，联系人系统导航栏还有底色。截图量色：原生页底淡蓝 (240,244,253)；消息/动态下半截变灰 (240,240,242)；频道淡蓝带从 Dock 上沿一带到屏底；联系人只有最底导航条一截淡蓝。日志 13:39:10 上传、内容到 13:38:56（QQ 段到 13:38:56），不覆盖 15:04 反馈，以下为截图+代码审计。
- 根因：几何清扫两头漏——maskBgOnly/maskOnce 与 LiquidTabPort.sweepBand 按整宽贴底摘容器背景/压 alpha，页面内容容器（高过 72dp、带文字图标、上沿伸到底栏上方）无保护，消息/动态原生页底被摘露灰底；反过来频道底带容器（238px≈88dp、模糊包装 313px≈116dp）与联系人导航条占位层又常漏扫（底带扫描 BFS 预算先花在整棵树、高度/宽度上限卡住、无背景素叶子不收）。
- 修（只动 apps/qq/，不动抖音）：①页面背景中央保护闸——maskBgOnly/maskOnce 与 LiquidTabPort.sweepBand 三处，页面内容容器（>72dp、带真内容、上沿在底栏上方 48dp 以上、非底栏祖先、类名无装饰语义）不摘背景不压 alpha，误摘误压过的当场还原并注销守卫；文字/图标/可点叶子不压 alpha，SelfMask 薄层守卫同步保护。②纯装饰底带放宽——底部条/导航条扫描高度上限放宽到 160dp、宽度放宽到 0.80 屏宽，导航条无背景素叶子也收；底带扫描只入队压到底带的子层，预算不再被整棵树吃掉。诊断行「QQ:页面背景保护 tab= 类 宽x高 top= 还原=」，底带近失行加 tab/top/带内容标记。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无 QQ 新增），git diff --check 通过。未真机验证：消息/动态原生淡蓝背景完整、频道 Dock 下无底色带、联系人导航栏无底色、四页切格底色不回。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）YouTube 页脚隐私行消失 + 头像出现不及时 + Dock 有时候会消失

- 用户 15:00 截图：「你」界面底部只剩服务条款、隐私权限政策那行没了；追加头像出现不及时、Dock 有时候会消失。日志 13:39:10 上传、内容到 13:38:56、YouTube 段在 00:47，不覆盖反馈，以下为截图+代码审计。
- 页脚：清扫闸门审计 maskBgOnly/maskOnce/navStrip 都认 onlyOwnBar，页脚不该被压 alpha；补偿侧有两处漏——youPagePad 按列表底边算补偿量（占位回收后列表底边停在屏底上方时补不够，末项滚到底仍压 Dock 后），clipToPadding 只在改 padding 那轮关（宿主重绑刷回 true 后末项被 padding 盒裁掉）。修（只动 apps/youtube/）：补偿量按屏底算、clipToPadding 每轮关、「你」页证据补媒体库；加页脚救援+诊断行「YouTube页脚 dockTop= [服务条款/隐私行 几何 alpha]」，真被压 alpha 当场还原并点名。
- 头像：抓空退避 1→2→4→8→10 秒、切格后 800ms 才重抓、失败缓存 800ms，头像异步加载完也要等下一轮退避。修：退避 250ms 起翻倍 2s 封顶、切格 200ms 重抓、失败缓存 300ms、缓存命中记 fresh 不反复重建；失败不覆盖好头像口径不变。
- Dock 消失：显隐熔断 deepDisabled 只在帧级分支被读，YouTube 不是帧级宿主，熔断后 sheetOpen/contentSwap 照样每轮收 Dock；且 sheetOpen 推入页证据不分列表内外，信息流卡片标题含「搜索/通知/历史记录」+频道「订阅」能凑齐误收。修：熔断期底栏几何在原位按显示走（另一页压上来照收）；推入页证据排除滚动列表内节点。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无 YouTube 新增），git diff --check 通过。未真机验证：页脚两行完整可滚到 Dock 上方、头像冷启动/切格及时出现、Dock 不再间歇消失且评论/别人主页仍收。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）快手商城白底 + 领券条恢复不透明

- 用户 14:59 截图：商城频道 Dock 后还有白色底色；底部「领190元…立即领取」一条原生不是透明的、现在被弄成透明。日志 13:39:10 上传、内容到 13:38:56、快手零行，不覆盖反馈，以下为截图+代码审计。
- 根因：①领券条透明——liftCouponStrip 把横条本体连同矮祖先一起 guardBackground 摘背景/前景，逐帧守卫持续摘，横条原生不透明底被摘成透明、文字压商品图。②商城白底——内容没真铺到 Dock 后：频道延伸把整宽高容器改 MATCH_PARENT 后 paddingBottom 还留着，非滚动容器那截 padding 带里只有容器白背景（丝目/电信同病）；装领券条的高包装层白底又被内容卡片保护（高过 72dp 带可点文字）挡住摘除，三处清扫都放过。
- 修（只动 apps/kuaishou/，不动抖音）：①领券条本体中央保护——KuaishouSelfMask 新增 hasCouponText/isCouponStrip（领券语义+整宽矮条），clearBackground/guardBackground/mask 三路放行并还原已摘背景；liftCouponStrip 不再摘本体与等高背板，只摘比横条高出一截的包装层白底，诊断行加「本体bg=/高=」。②白底——非滚动 tall 容器延伸/贴底时清 paddingBottom 让内容真铺屏底，真滚动容器保留 padding+clipToPadding=false；装领券条且高≤280dp 的包装层不受内容卡片保护（Chrome 底带、控制器 mask、LiquidTabPort sweep 三处），只摘包装层背景。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无快手新增），git diff --check 通过。未真机验证：商城 Dock 后白底消失透商品流、领券条恢复原生不透明且仍在 Dock 上方 4dp 可点击、其它频道底色/精选不抬高/我的页不受影响。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）快手精选取消抬高 + 我的页原生内容消失

- 用户 14:55 问快手精选现在还有抬高吗，答有（右侧竖列整组/底部信息区/进度条抬到 Dock 上方 4dp）；14:55 报告我的界面会影响消失原生内容；14:56 决定「精选不要抬高了」并给截图：我的页顶部只有用户名 ItMustBeYou 和搜索/菜单，头像、关注/粉丝/获赞资料区整块消失，只剩你可能认识的人和完善信息卡片，中间大片黑、卡片间距被拉大。日志 13:39:10 上传、内容到 13:38:56、快手零行，不覆盖反馈，以下为截图+代码审计。
- 根因（我的页）：KuaishouChrome.scan 无条件跑频道延伸（整宽高容器改 MATCH_PARENT+清父 paddingBottom/clip）+ 底带 guardBackground 预登记逐帧摘背景/前景 + 控件抬高，资料页滚动容器/卡片正中几何判据，内容被拉伸错位、卡片背景被摘；控制器 maskBgOnly/maskOnce 与 LiquidTabPort.sweepBand 同样按几何整宽贴底摘背景/压 alpha 且 maskOnce 无顶部闸，内容卡片无保护（得物 2026-12-18 同病）。
- 修（只动 apps/kuaishou/，不动抖音）：①精选取消抬高——scan 用选中探针认页（精选=1，与收起判定同一证据），精选不进 liftControls/liftCouponStrip、已抬控件当场还原原生位，精选抬高逻辑删除而非关开关；频道底色带清除保留，其它频道（首页/发现/商城/消息）抬高照常。②我的页（探针=3）整段不扫不抬、只还原已抬，底栏底色仍由控制器外壳清扫。③内容卡片保护（高过 72dp、带文字/图标/可点子项、非底栏祖先）：Chrome 底带/lift 祖先、控制器 maskBgOnly/maskOnce、LiquidTabPort.sweepBand 三处都不摘背景不压 alpha；maskOnce 补顶部闸（底在屏高 12% 内不压）。诊断行「快手精选不抬高/快手我的页不扫不抬 probe=」。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无快手新增），git diff --check 通过。未真机验证：精选竖列/信息区/进度条回原生位且不被 Dock 盖住点不到（用户决定取消抬高后原生位与 Dock 重叠属预期）、其它频道抬高不受影响、我的页资料区完整恢复/卡片间距正常/底色不回、探针认页准确（精选/我切换日志 probe 值）。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）陌陌三界面右下控件位置不一致

- 用户 14:52 报告陌陌右下方三个界面控件位置还是不一致，追问参数都一致了？都在 Dock 上方 4dp 吗。日志 13:39:10 上传、内容到 13:38:56、陌陌零行，不覆盖反馈，以下为代码审计。
- 回答：此前参数并不一致，也不是三页都在 Dock 上方 4dp。只有小宇宙页双向对齐目标线（Dock 上沿 − 4dp，底边高了下移、低了上抬，候选窗目标线以上 80dp）；直播/消息只在底边压过目标线（>目标线+2dp）时上抬，原生底边停在目标线之上的那页留在原生高度，三页底边不在同一条线。另量测用 loc+height，缩放时量不到视觉底边；候选是包裹层时按包裹层底边对齐，三页包裹层透明 padding 不同 pill 视觉底边也差一截。
- 修（只动 apps/momo/MomoChrome.java，不动抖音）：直播/消息/小宇宙三页统一同一参数——同一目标线（Dock 上沿 − 4dp）、同一候选窗（目标线以上 80dp 内进候选）、双向精确对齐（下移只给最下那颗 pill 本体、不成组拖带，叠放组同量间距不变口径保留）；量测改视觉底边（pivot+scaleY）；候选是包裹层时按大子层（占宽≥60%/高≥50%，pill 本体）底边对齐。诊断行加「对齐后底边」，下轮日志可核三页（页=1/2/3）对齐后底边是否等于目标底边。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无陌陌新增），git diff --check 通过。未真机验证：三页 pill 底边同在 Dock 上方 4dp、切页出现即在位、直播/消息下移对齐不误拖其它控件、更多页仍不抬。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）联通右下回顶部钮被 Dock 盖住

- 用户 14:49 截图：联通首页右下回顶部悬浮钮被 Dock 盖住大半、只露一角。日志 13:39:10 上传、内容到 13:38:56、联通只有 12:13 入口心跳，不覆盖反馈，以下为截图+代码审计。
- 根因：联通分类此前没有任何悬浮按钮抬高逻辑（UnicomChrome 只做内容铺底/占位条，控制器无 raise/lift）。内容铺到屏底后回顶部钮停在原生锚位（贴原生底栏上沿），Dock 64dp+8dp 间距比原生栏高，钮下大半落进 Dock 带。
- 修（只动 apps/unicom/UnicomChrome.java，不动抖音）：按拼多多/陌陌同口径写联通自家右下悬浮钮抬高——几何扫描（32~96dp、右下、底边落 Dock 带、带回顶部语义放宽叠放上钮、无语义不碰滚动容器内列表项），translationY 单次实测绝对设定抬到 Dock 上沿上方 4dp（幂等不棘轮，守卫登记），叠放双钮同量上抬间距不变；布局监听同帧扫描（滚动出现即在位）+120ms 节流，绘制前压回点击上跑，不再命中的还原，诊断行「联通悬浮按钮上抬」。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无联通新增），git diff --check 通过。未真机验证：回顶部钮完整停 Dock 上方 4dp 可点击、滚动出现不先沉后跳、切格/二级页不误抬、AI 客服 pill 不受影响。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）贴吧消息页「＋管理」点击往上跳

- 用户 14:46 报告：贴吧消息界面 +管理 点击时还是往上面跳一下，问到底什么原因。日志 13:39:10 上传、内容到 13:38:56、贴吧最后一段是 12-17 23:32，不覆盖这次点击，以下为日志旧段证据+代码审计。
- 原因：抬升目标线不稳。Glass.dockTop 按窗口可见区底边算，点「＋管理」开面板/宿主改窗口时可见区底边瞬时跳变，dockTop 跟着跳；旧锁存只容 dockTop ±2px，跳变即失效重算 lift/target，按钮当场往上跳。日志旧段实证：12-17 23:32:15 dockTop=2538 target=2506，23:32:16 dockTop=2473 target=2441（一秒移 65px），23:32:21 lift=320，23:32:23 钉底修正 diff=-65 bottom=2376 target=2441——目标线自己在动，钉底再准也跟着跳。另按压缩放时视觉底边按 scaleY 收缩、loc+height 量不到，也会看着上跳。
- 修（只动 apps/tieba/TiebaChrome.java，不动抖音）：dockTop 迟滞——中等跳变（≤48dp）先按旧 dockTop 钉住目标线，持续 800ms 还在新值才认（导航栏真显隐），大跳变（旋转/改设置）立刻认，跳变打「dockTop 跳变先稳住」诊断行；绘制前钉底按视觉底边（pivot+scaleY）算。按钮固定 Dock 上方 10dp、出现即在位口径不变。
- 本地 javac 既有错误同数（见提交说明），git diff --check 通过。未真机验证：点 +管理不跳、开/关面板位置恒定、旋转后位置正确、导航栏显隐后 800ms 内跟上。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）阿里云盘 + 按钮恢复原生位置

- 用户 14:43 截图：文件页右边蓝色 + 跑到屏幕约 55% 高、远高于 Dock，且有时消失；14:44 纠正「恢复原生位置就可以，不改这个+」——不抬高、不改 + 本身，撤掉把它弄偏的干预。日志 13:39:10 上传、内容到 13:38:56、阿里云盘零行，不覆盖反馈，以下为截图+代码审计。
- 根因（残留干预）：AliyunSweep 已声明平台机制全关、只留自家三件（Chrome 改锚 fragment_container + 壳层守卫 + zeroNavInset），但 AliyunLiquidTabPort.maintain 此前仍跑通用三手里的 suppressChrome（清外壳背景/放裁剪）与 releaseReserve（回收整宽容器 bottomMargin/paddingBottom）；AliyunWindowChain 还把底栏前一个兄弟高度补到屏底——官方结构里 tabBarContainer 的前兄弟正是装着圆形创建钮的 state_overview_bar，给它写显式大高度把 + 抬离原生位、甚至顶出可视区消失。
- 修（只动 apps/aliyun/，不动抖音）：LiquidTabPort 对 onlyOwnBar/noContentPull 只转发自家 applyChrome，通用三手整段不跑；WindowChain 撤掉「前兄弟补高」整段，不再动任何兄弟节点；AliyunChrome 加 + 几何诊断行（只记录类/id/底边/父层/alpha，不改它任何属性），下轮日志实证回没回原生位。内容铺底仍走 Chrome 改锚，底色口径不变。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，阿里云盘一处为既有 DouyinBridge 引用行、无新增），git diff --check 通过。未真机验证：+ 回原生位置且不消失可点击、文件页底色不回、切格 + 位置正常。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）小红书侧边栏关闭 Dock 恢复慢一拍

- 用户 14:41 报告：小红书我的界面点左上角展开按钮 Dock 收起可以，返回时 Dock 出现慢一拍。日志 13:39:10 上传、内容到 13:38:56、小红书零行，不覆盖反馈，以下为代码审计。
- 根因：收起与恢复不对称——收起走绘制前（preDraw）每 32ms 复核 leftSheetOpen 当帧收，恢复只走 200ms 轮询 tick（注释原写「关抽屉后的恢复仍走轮询」），抽屉关完还要等下一轮轮询才摆回来，就是慢的那一拍。
- 修（只动 apps/xhs/XhsDockController.java，不动抖音）：新增 Holder.sheetHidden 记「这次收起是左侧侧边栏引起的」（preDraw 收与 tick 收两路都记，show() 清除）；绘制前复核改为对称——因侧边栏收着时每 32ms 查抽屉是否已关，关了且无别的硬理由（未暂停、无弹层、非聊天、底栏几何正常、本页仍在前台）就在这一帧画出来之前 show() 当帧摆回，诊断行「左侧侧边栏关闭，当帧回」。防从抽屉点进二级页闪一下靠前台/暂停/几何三道确认；抽屉滑出动画期间 8% 探针仍被抽屉盖住，不会提前压在抽屉上。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无小红书新增），git diff --check 通过。未真机验证：关抽屉 Dock 同帧出现不慢一拍、展开收起仍当帧、从抽屉点进二级页不闪 Dock、反复开关不抖。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）得物底排按钮被挡/滑不动/卡片背景被压

- 用户 14:32 报告得物影响原生内容，14:34 对比截图（Dock 开/原生），14:35 确认底部一排按钮（0元抽奖/领70元券/尖货直补/得物特价）被 Dock 挡住，14:36 补充滑到这滑不动、背景色被压很明显。日志 13:39:10 上传、内容到 13:38:56、得物零行，不覆盖反馈，以下为截图对比+代码审计。截图对比：原生下半页（省钱神券/申请卖家/底部入口）是白卡在灰底上，Dock 开时白卡背景没了、图标直接落在灰底上，顶部卡片（想要/钱包）白底还在；顶部耳机/菜单位置两图一致、得物代码不碰顶部 inset，订单卡顶被裁是用户滑动位置（用户 14:35 已确认是自己滑的）。
- 根因一（滑不动/底排被挡）：DewuLiquidTabPort.releaseReserve 把页面根原生底栏占位（bottomMargin/paddingBottom≈底栏高）回收归零，内容铺到屏底，但滚动容器没了底部补偿，滚动到头最后一行正压在 Dock（64+8dp，比原生栏高）后面。挡板只盖底栏一条、不锁滚动，锁住的是滚动范围。
- 根因二（背景被压）：底栏带清扫（LiquidTabPort.sweepBand 直达摘背景 + 控制器 maskBgOnly/maskOnce 中央路径）按几何整宽贴底判据，白色卡片滚进底栏带被当底色层摘掉背景，滚回去不恢复。
- 修（只动 apps/dewu/，不动抖音）：新增 DewuChrome，applyChrome 接线——只给真纵向滚动容器（RecyclerView/NestedScrollView/ScrollView/ListView，横向/ViewPager 不算，嵌套只补最深层）补 paddingBottom 到末项可滚到 Dock 上方 4dp，clipToPadding=false 条目照样从 Dock 后过、Dock 后透真内容；非滚动容器不 pad（防透明带），原值记账、不再符合判据的可见容器还原，诊断行「得物滚动补偿」。内容卡片保护：高过 72dp、带文字/图标/可点子项、非底栏祖先的层，maskBgOnly/maskOnce/sweepBand 三处都不摘背景不压透明，卡片背景恢复原生；底栏外壳（底栏祖先）照常清底色。先前未提交的容器只摘背景中央闸已退回（可能放出原生栏子层），改用此定向判据。
- 本地 javac 既有错误同数（见提交说明），git diff --check 通过。未真机验证：末行按钮能滑到 Dock 上方看全可点、滚动不卡、白卡背景恢复、Dock 后透内容无压色带、切格/二级页 padding 还原。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）拼多多多多视频评论区点不开

- 用户 14:31 报告多多视频评论区点不开。日志 13:39:10 上传、内容到 13:38:56、拼多多零行，不覆盖反馈，以下为代码审计。审计排除：触摸旁观只看不拦、玻璃层只胶囊可点、视频区清扫/让位/LiquidTabPort 均已按 videoKeepNative 门控停跑。嫌疑实锤（代码）：挡板（盖原生底栏带吃触摸的整宽透明层）展开态恒铺满整条底栏带，视频页宿主已把原生底栏藏掉、底栏带是页面自己的控件（评论入口/评论条/操作栏下沿），落在带内胶囊外的点击被挡板吃掉，评论点不开；收起态挡板本就只盖圆、其余穿透，展开态没跟上保留原生口径。
- 修（只动 apps/pdd/PddDockController.java，不动抖音）：videoKeepNative 且展开态挡板只盖胶囊本身（防点穿看不见的原生 tab），胶囊外触摸穿透回页面控件；Dock 显隐/上滑收起/保留原生口径不变。进视频格诊断行加「挡板只盖胶囊」。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无拼多多新增），git diff --check 通过。未真机验证：评论区能点开、胶囊外带内控件可点、点胶囊外不误切原生 tab、切出视频格挡板恢复整宽。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）淘宝购物车结算栏压 Dock + 白色底色连片

- 用户 14:29 截图淘宝购物车：结算栏（全选/合计/结算）底边贴 Dock 上沿略有重叠，且结算栏下方白色底色与结算栏连成一片。日志 13:39:10 上传、内容到 13:38:56、无淘宝行，不覆盖反馈，以下为截图量测+代码审计。截图量测（945x2048 缩放图）：结算按钮底边距 Dock 上沿约 22 设备px，白色带即结算栏以下整块。
- 根因：①抬高量迟滞旧法差 <6px 一律用锁存值，want 真涨也被压回，结算栏差几 px 压进 Dock；Dock 上沿只认可见区一路公式，量低一路就压住。②白带是 padding 带刷色：购物车根下 padding 约 Dock 高+间隙，根/feed/中间祖先层背景默认填满含 padding 的整块，白底与结算栏连片，延伸 feed 内容被盖在白背景下，Dock 后透不出内容。
- 修（只动 apps/taobao/TaobaoChrome.java，不动抖音）：迟滞只挡变小、变大立刻接受；Dock 上沿取可见区公式与底栏带实测两路更靠上者，结算栏底边停其上方 4dp，出现即抬高位（preDraw/布局守卫不变）；购物车根、feed 及两者之间祖先层背景改 InsetDrawable 内缩到结算栏底边线为止，下 padding 带不刷色、透延伸 feed 内容，不刷猜测色；原背景记账，restoreCartPadding 还原。诊断行不变（内边距/dockTop）。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无淘宝新增），git diff --check 通过。未真机验证：结算栏底边与 Dock 间距、白色连片消失且 Dock 后透 feed 内容、滚动末项、切格还原背景、领券横条不受影响。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）20 家部分视频覆盖采样分界修复（抖音未动）

- 用户 14:22 截图淘宝「我的淘宝」：Dock 左半盖视频有模糊、右半盖图片透明直透原图无模糊，中间竖分界；14:23/14:25 澄清其它 app 同样、视频采到了是非视频部分回退透明。日志 13:39:10 上传、内容到 13:38:56、无淘宝行，不覆盖反馈，以下为截图+代码审计。
- 根因：有可用视频帧时 pushBackdrop 无条件位图优先（videoComposite），painter 被停；位图合成里视频区挖空后填真视频帧，非视频区靠软件画内容树，硬件图片画不进软件画布而透明，玻璃右半只剩半透明材质直透原图，左半视频帧照常模糊，分界即视频面边缘。21 家同机制（19 家同构控制器+抖音最小接线同判据；QQ/微信本就 painter+垫底，但 painter 画 Surface 区会被暗容器盖住垫底视频帧）。用户 14:27 明确「现在不许动抖音」，抖音那部分（DouyinBackdrop/DouyinDockController）已退回 7535200 全删后状态，本修复只保留其余 20 家，之后不再动抖音任何文件。
- 修（逐家 apps/<app>/ 各自副本同步，无新增平台通用逻辑）：各家 Backdrop 加 videoCoverage()/surfaceWindowRects()；19 家 pushBackdrop/pushRailBackdrop 位图优先只在视频覆盖>=92% 采样区时，部分覆盖改 painter+位图垫底同一图层统一模糊（视频帧垫底、非视频 painter 真采样）；Texture 层且无 Surface 层时 painter 实时带纹理不再受 textureLive 能力位门控；painter 画树挖掉 Surface 视频区防暗容器盖垫底真帧（QQ/微信 painter 同步挖区；抖音已退回未动）。采样路日志加覆盖率。
- 本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集），git diff --check 通过。未真机验证：淘宝左视频右图片分界消失且两半都模糊、其余 19 家同场景（抖音未动、混合场景仍为原行为）、整屏视频仍位图优先不回退、painter 挖区后视频帧不被盖。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）番茄「我的」页右上角展开按钮收 Dock

- 用户 14:19 补充：我的界面点击右上角展开按钮 Dock 要收起来（按番茄处理；日志 13:39 上传无番茄行、不覆盖，展开层形态无日志/截图证据，存疑待真机日志核对）。
- FanqieDockController 加 fanqieExpandLayerOpen 结构判据（400ms 节流、不猜类名）：①右侧抽屉型贴右缘宽>=45%屏高>=50%屏盖底栏带；②右上菜单型贴右缘顶<=15%屏宽>=40%屏高15%~75%屏且>=3 可点行且非基线常驻层。命中硬收 Dock，关闭后判据翻回自动恢复；awayStillTrue 同步复查防自愈放回；判据翻转打「番茄展开层判据」诊断行带形态尺寸。
- 只动 apps/fanqie/ 一文件。本地 javac 36 个既有错误同数、无番茄新增，git diff --check 通过。未真机验证：展开层实际形态（抽屉/菜单/整页）、点开收 Dock、关闭恢复、我的页常态不误收。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）番茄闪退/冷启动卡/书架编辑态

- 用户 14:12 报告番茄又闪退、刚打开好卡；14:13 截图书架管理页（全部书籍/全选/完成/已选择0本书）Dock 盖住原生操作栏，14:14 确认操作栏是点「编辑」后出现、要恢复原生。日志 13:39:10 上传、内容到 13:38:56、无番茄行，不覆盖闪退时段，无崩溃栈，以下为代码审计，不宣称闪退根因已实证。
- 冷启动重活实锤（代码）：FanqieTexture.install 由 installOwnHooks 在 handleLoadPackage 与 Application.onCreate 主线程同步调用，DexContract 已知名落空时枚举全 DEX（预算 4 秒/契约、两契约串行）能堵主线程数秒（卡/ANR 闪退嫌疑）；改整段后台守护线程安装 + 耗时日志，锚点晚挂不影响短剧页。tick 全树清扫（maskBandLayers/purgeBandCompanions，十来趟 900 节点遍历）冷启动头 2.5 秒跳过，避首屏布局风暴。入口加未捕获异常诊断（记栈 12 行到日志再交回原 handler，不吞崩溃），下次闪退日志能定因。
- 书架编辑态：同 Activity 内五格底栏换操作栏（找相似书/移动至分组/分享至广场/加入桌面/删除），底栏 View 还在原位几何判据全过故 Dock 不收。hostShowsDockSimple 加结构判据（400ms 节流、1500 节点预算）：操作文案>=3 且五格标签<4 且有全选/全部书籍/已选择* -> 管理页，硬收 Dock 并还原带内被清扫压过的层（原生操作栏完整可点），判据变化打诊断行；退出编辑回书架判据自动翻回、Dock 恢复。
- 只动 apps/fanqie/ 三文件。本地 javac 36 个既有错误同数（Kotlin Bridge 不在源集，无番茄新增），git diff --check 通过。未真机验证：冷启动不卡/不闪退、编辑态操作栏完整可点、退出编辑 Dock 恢复、短剧 Texture 锚点后台安装后仍切成。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）支付宝白色底色修复

- 用户 14:02 报告支付宝白色底色。日志（13:39:10 上传、内容到 13:38:56、无支付宝行）不覆盖反馈时段，以下为代码审计：`AlipaySweep.noContentPull()=true`，控制器 takeOverBand 里 pullContentUnder/bleedContent/growContentToBottom 整条被 !noContentPull 门控跳过，`bandFill=true` 也够不着（同一分支内）；AlipayChrome 此前只有壳层背景预登记守卫 + zeroNavInsets，zeroNavInsets 只挂 android.R.id.content，支付宝自有 inset/死高度容器不受它管。0.2.37 日志曾证原生栏 TabWidget 1280x192@0,2515 底边 2707/屏高 2772、伴生壳 1280x257、内容停在底栏上沿、窗口短 65px、采样 luma 240 纯色——壳摘干净后 Dock 后无真内容像素，透窗口/页面白底。
- 只动 apps/alipay/（AlipayChrome 为主，AlipayLiquidTabPort/AlipayHostChrome/AlipayAdapter 只做 videoKeepNative 最小接线，此前门控传不到 Chrome）：AlipayChrome 内加自家 expand 内容链铺底（同丝目/电信口径，不翻 noContentPull 避免平台 pull/bleed 叠加，不刷猜测色）。单链选择：整宽、底边停在底栏上沿附近、根高过半屏的容器链上限 8 层，避开底栏子树/Dock 层/覆盖层，粘性选择；切页还原不在链内/离树/隐藏/底边被宿主收回的。非滚动容器只补高到屏底不加 padding（子内容真铺），真滚动容器（RecyclerView/NestedScrollView/ScrollView/ListView，ViewPager2 除外）补高+paddingBottom+=ext+clipToPadding=false。RelativeLayout ABOVE 底栏/薄壳规则摘除记账还原（ABOVE 别家控件不摘）；weight 子项收下方纯占位条。锚底控件下沉进 Dock 区的只抬控件本身到 Dock 上方固定 4dp、切页还原、无升起过程。视频格保留原生时停 expand 并还原全部记账。诊断行「支付宝铺底链」带格号/窗口底/栏上沿/每层类名原底补底 ext pad 滚动与否 ABOVE 摘除/锚底抬明细，签名变化才打。
- 本地 javac 36 个错误与改前同数（均为 Kotlin Bridge 类不在 javac 源集，无新增），git diff --check 通过。未真机验证：五格（首页/理财/视频/消息/我的）白带、锚底控件位置、滚动末项可达、视频格原生保留、切页还原不串格。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）抖音只留公开版基础 + Aurora Dock + 竖条

- 用户定最终形态：「我自己抖音全部不要了，在上游的公开基础代码上把它的 dock 换成我的 dock，然后多一个竖条」「全部不要」。新版无公开代码、不靠猜，只用公开版，有问题后续再修。
- 删：收起圆圈整套（移植层 hook/navigation/ 五件、自动收起、点圆）、显隐四排除判据与顶栏绑定频道识别（DouyinNavigationExclusions）、显隐动画给抖音的启用（公开版直接显隐）、通用清扫整套（maskBandLayers/purgeBandCompanions/suppressChromeStructural/maskCenterAction/maskCenterBlock、LayoutGuard、revive 探针）、点击合成触摸与两次补点（改公开版 performClick 主路、格内可点后代兜底）、门控死簇与零引用簇、命名残留（QQ:/qq-/pdd/他家名注释）。整文件删 20 个（apps/douyin 14 个通用复制件 + navigation 五件 + 排除判据）。
- 留三样：上游公开版基础代码本体（认栏/压栏/页面几何/控件避让/视频采样/纹理钩子，未改本体）、Aurora Kyant Dock（Remix 图标/中间官方加号/角标/选中同步）、右侧竖条（共用上游采样）。控制器重写为最小接线（挂载只认 Splash/MainActivity、显隐跟原生行逐拍真判、几何固定、采样推送、竖条、导航栏透明、开关）；普通 detach 只摘不还原，设置开关关掉还原原生行 alpha 与导航栏。设置开关与日志只留运行必需接线。
- 本地 javac 36 个错误（既有 38 个均为 Kotlin 类不在 javac 源集，Bridge 引用减少后少 2 个，无新增非 Bridge 错误），git diff --check 通过，残留搜索零结果。未真机验证。本地提交，未推送未发行。下方「抖音全部用上游逻辑」一节的收起/排除/动画内容已被本节取代。

## 未发行（2026-12-18 本地）电信白色底色修复

- 用户报告电信一直有白色底色。0.2.40 日志（13:26–13:28 电信段五格都切过）实证：几何已扩满 2772、原生栏已压、窗口底已同步同色（首页 #ffffff 看看/逛逛 #f6f6f6 消息/我的 #f8f8f8），白带不是原生栏/导航栏/decor 两色。根因：TelecomChrome.expand() 给链上每一层补高 ext 同时 paddingBottom+=ext，178px 延伸带只有白色背景、真内容钉在 2594 上方，Dock 后纯白空带；历次改法都在给空带刷色，从没让内容真铺进去。
- 只动 apps/telecom/：expand() 只对滚动容器（RecyclerView/NestedScrollView 等）保留 paddingBottom 补偿+clipToPadding=false，非滚动容器（ViewPager2/FrameLayout/RelativeLayout/SmartRefreshLayout）只补高不加 padding、子内容真铺屏底，旧全链补偿的 pad 还原注销；锚底控件下沉到 Dock 后的只抬控件本身到 Dock 上方固定 4dp、无升起过程，切格/离树还原防串格；删 syncWindowBg 刷窗口色、保留诊断行，不刷猜测色；诊断补每层 pad 与内容盒底边。
- 本地 javac 无新增错误（38 个既有 DouyinBridge Kotlin 不在源集错误同数），git diff --check 通过；未真机验证：五格白带、卡片不被摘背景、滚动末项可点、锚底控件位置。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）丝目底色修复

- 用户报告除我的外都有底色，之前没有，首页控件抬高后另外几格一直有。0.2.40 日志（13:19:46 上传，丝目段 13:18:24–13:19:46）实证：内容链已拉满（直播/我的 container底=2772/2772）、底栏本体已压掉、整链 bg 全无、decorBg=#ff100e1c；每格加 247px 底部内边距，内边距带透明没人画页面底色，透深色窗口底在 Dock 后方；我的页深色同色看不出。消息/动态日志未覆盖，同路径推断。
- 只改 apps/simu/SimuChrome.java：静态页撤销页面根 pad、内容真铺底；滚动容器只保留 clipToPadding=false 的滚动 pad，pad 前把宿主自己的页面背景 drawable 同步到被 pad 层，取不到不 pad，不刷猜测颜色；首页只 pad 卡片子层（固定 Dock 上方 4dp、无升起过程），页面背景层铺满，搜索页不抬高；切格写回原 padding 并注销 LayoutGuard、还原背景/clip 防串格；逐格应用诊断补消息/动态。窗口链拉伸不动，其它 20 家不动。
- 本地 javac 全量无新增错误（38 个既有错误均为 Kotlin 类 DouyinBridge 不在 javac 源集，改动前后同数，SimuChrome 零错误），git diff --check 通过；未真机验证：五格底色、首页卡片可点不被 Dock 挡、滚动末项、切格不串。本地提交，未推送未发行。

## 未发行（2026-12-18 本地）抖音全部用上游逻辑、只换 Dock 呈现

### 改了什么
- 用户定：抖音全部用上游 LiquidTab 逻辑，只把最后画出来的 Dock 换成 Aurora 的（Kyant 玻璃/Remix 图标+文字/中间官方两色加号/拖动选中胶囊不变）；接线只传话（上游显隐/选中/收起进度递给 Dock 显示、点击递回去），设置开关和日志保留。其它 20 家不动。
- 认底栏/显隐/压原生栏/页面几何/视频采样只用上游：挂载认栏改上游 root_view 五格行单判据，删 Aurora 类名/几何认栏整套；显隐只跟原生行（自愈兜底不许推翻上游判据）；页面几何/压 chrome/采样/纹理钩子继续移植层原样。
- 收起换上游新版 v3.0.1：上滑收成左端小圆、下滑展开、点圆展开、停留 30 秒自动收起（15–120 秒钳制，默认按上游）；删 Aurora 自家收起手势、紧凑缩放、翻页探针。v3.0.1 无公开源码，FeedNavigationCollapse/FeedCollapsePage/FeedCollapseMotion/EdgeNavigationCollapse 按反编译逻辑重写进移植层 `hook/navigation/`。
- 显隐动画用上游整条缩小/下沉/淡出（1/3 宽、0.72 高、300ms，展开 overshoot+settle），移植层 BarVisibilityAnimation 按公开版原参数，作用在 Aurora Dock 层上。
- 右侧竖条保留 Aurora 自家，抓画面改共用上游采样器，删竖条单独采样器 DouyinSurfaceVideoSampler；删 apps/douyin 零引用死副本 DouyinDexContract、DouyinChromeKit。不补原生底栏背景还原（用户定他怎么样就怎么样）；不加 v3.0.1 顶栏/评论玻璃/聊天页等额外功能（用户没选）。
- 显隐判据与首页频道标识已按用户 2026-12-18 决定与上游 v3.0.1 对齐：pageAllowsNavigation 四排除（消息输入框 msg_et 探针/别人主页/侧边栏/评论层登记判据，只搬判据不搬顶栏/评论玻璃/聊天页功能）；停留页标识读顶栏绑定状态（EzHomePage.getTopTabAbility 契约校验后 currentShowTab，只读状态不搬顶栏显示），读不到沿用上次采样同上游。消息判据注：上游另一路 ChatInsets 会话与聊天玻璃绑定未搬，聊天页靠原生行被宿主藏收掉显隐。
- 偏差（如实）：收起几何由 Aurora 玻璃层按上游 progress 插值（50dp 圆/选中图标滑圆心），不搬上游 AdapterBarLayout；点圆判定由 Aurora 渲染层/挡板确认，展开与停留重启在上游状态机；自动收起恒开（上游默认开，Aurora 设置无此开关）；原生行 alpha 遮罩保留（玻璃半透明，不遮原生图标透出）；采样合成仍经 Aurora backdrop 把上游视频帧与内容树合成进玻璃（呈现接线）。
- 惰性桩二清（2026-12-18 用户对第 9 点说删，同批本地）：删 LiquidTabPort 通用三手不可达实现（清外壳/回收占位/扫底栏带，抖音 skipLiquidTabPort 恒不执行，只留 applyChrome 转发）；删控制器 if(false) 未声明桩（onPromoPage/onFrozenPage/takeOverBand 三处）及 coupon 字段/restoreCouponPage、takeOverBandLegacy/takeOverBand55（legacyLayout 恒假/零引用）、painter 的 RenderNode/paintMainContentFirst 分支（policy 恒假）及 pddNode 等字段、零引用方法（barSpotHits/diagDrawer/isStaticTab/findIconByShape/iconByDrawingCell/scrollSig/onVideoTabOf/dumpBandHitChain/onDramaTab 等）与零引用字段（pdd*/ytSheet*/txfPageKey 等）、policy 无用方法（clipPainter/paintMainContentFirst/maskBarOnce/skipPainterOnPromo/usesRenderNode/popupSlot）。净删约 1400 行，行为不变；本地 javac 38 个既有错误同数。控制器仍有按抖音声明恒假门控的通用分支（如 minimalSweep/bandHardClear/forceBandClear/stripGuard/zeroBarHeight 门后的清扫段）未整段删除，见完整偏差审计。
- 惰性残留清理（同批本地）：删控制器 fan 扇形模式恒关残留（fanUi/fanOpen/fanOpenAt/fanAnchorRect 字段、pushFan/onFanToggle、几何与同步里的 fanHost 恒假分支、Backdrop shiftEnabled 恒真开关）与 videoKeepNative 恒假分支（字段从不赋值，抖音排除在七家视频区保留原生之外；含 LiquidTabPort keepNativeVideo 参数与因此无引用的 insetInPreDraw/insetEveryTick policy 方法、videoNativeRestored 死字段）。均为不可达/恒值分支，行为不变；其它 20 家与移植层未动。

### 验证
- 本地 javac 全量干净（600 源+2 桩）；移植层 Kotlin 编译除既有 hiddenapibypass 依赖缺失外无新错误，IsoOverlay 改动无语法错误（Compose 依赖未解析）；本地 Gradle 跑不了，完整构建靠 CI。
- 未真机验证：冷启认栏挂载（只认 root_view 后）、显隐动画、收起四路（上滑/下滑/点圆/停留 30 秒）、切格/频道/商城/聊天、竖条共用采样画面、采样模糊。本地提交，未推送未发行。

## 0.2.40（2026-12-18）R8 关优化修图标类 VerifyError + 21 家兜底 + 鸣谢独立窗口

### 改了什么
- R8 关优化（日志实证）：0.2.39 真机 21 家打开没有 Dock；日志 12:01:15 上传、内容停在 01:35，凌晨段 QQ/YouTube 出现 `VerifyError`，Verifier 拒绝 `com.aurora.dock.apps.qq.QqHostIcons` / `youtube.YoutubeDockIcons`（寄存器类型 Canvas vs Float），Dock 已挂上且玻璃已绘制，但同步导航状态（图标/选中态推送）失败，观感就是没有 Dock。审计 release 原用 `proguard-android-optimize.txt` 且无 `-dontoptimize`；21 家图标类 bell/fire 等方法签名与方法体逐家一致，无源码层类型问题，判断为 R8 优化改写寄存器。默认规则保持 `proguard-android-optimize.txt`（AGP 已拒绝旧的 `proguard-android.txt`），在 proguard-rules.pro 明示 `-dontoptimize`，只收缩不优化，keep 规则与不混淆不变；包体可能略增，待 CI/真机确认。
- 21 家玻璃兜底（代码审计，日志未覆盖 11:44 后时段）：各家控制器新增本家 FORCE_FALLBACK，玻璃异常或没画出来第一次切 Canvas 兜底重装，兜底也坏只还原原生底栏不循环；此前无条件重装同一套 Compose 隔离玻璃，画不出来会每 8 秒拆装。微信兜底标记不再被 install 立刻清掉、看门狗超时切兜底重装；QQ 新增自愈且 Dock 收着时不再清扫底带改原生内容（用户报 QQ 影响内容）。此项不是 VerifyError 的对症修复，但无害保留。
- 快手拉伸画面：日志未覆盖、审计无实锤，不猜修；KuaishouChrome 植入频道延伸诊断日志（被延伸容器类名/原高/底部空档/是否含视频面 video=0/1/padB），下轮日志对证。
- 鸣谢改独立新窗口：点关于页鸣谢行新开 CreditsActivity 窗口，窗口内无底部 Dock、无顶栏，只有返回键加五家鸣谢（Kyant0 / big-dictator（LiquidTab）/ aikavvak12una（贴吧）/ YuKongA（Miuix）/ LSPosed，名单顺序不变）；返回键液态玻璃版玻璃圆钮、Miuix 版纯箭头，返回回设置关于页；主题/风格/强调色与设置页共用一份计算。

### 验证
- 本地 javac 全量编译干净（603 源+2 桩）；Kotlin 靠 CI 最终确认（CI 首跑因 AGP 拒绝 `proguard-android.txt` 失败，已改回 optimize 默认文件加自定义 `-dontoptimize`）；R8 关优化包体待 CI 出包对比 0.2.39 的 4,935,839 字节。
- 真机待验：21 家冷启 Dock 出现、切格导航状态同步正常，重点 QQ/YouTube 日志不再出现 VerifyError；鸣谢点开是新窗口且无 Dock、返回回关于页；快手拉伸时看延伸诊断日志 video= 值；确认设置里「记录日志」开关开着（上一轮 11:44 打开 21 家的日志没有落盘）。

## 0.2.39（2026-12-18）分类拆分完成 + 抖音完全移植上游 + 设置对齐 KernelSU + 电信阿里云盘修

### 改了什么
- 分类拆分完成（用户定：不能有通用、宿主逻辑全进各自分类，liquid 纯显示件不动）：21 家各有自家入口+控制器，平台通用入口/控制器删除；宿主运行时机制件 19 类（采样/遮罩/布局守卫/图标选择等）逐家复制进各自 `apps/<app>/` 共 399 份，平台原件删除；微信入口逻辑搬回 `apps/wechat/`，平台只剩按包名分发。仍共用的只有纯显示件（liquid/iso/Dock 渲染）+ 设置页/日志/配置基础设施 + 枚举门面与能力位基类，不含单家判据。
- 抖音删自家逻辑、完全移植上游 LiquidTab（单独归类 `src/io/github/offlineglass/`，不进 apps 分类；玻璃和图标保留自家 Kyant+Remix，收起圆钮和竖玻璃条保留）：认栏/页面控制器/专用采样器/纹理钩子/遮罩六件与上游逐字节一致，接线四项对齐上游（每帧压原生 chrome、认栏 DFS 预算 4000 深度上限、dispose 接上、删自家熔断锁）。抖音 Dock 连环闪根因（认到隐藏行+锁只写不读）随移植消除。
- 设置两版对齐 KernelSU：Miuix 版背景改 `scheme.surface`（深纯黑/浅 #F7F7F7）、卡面回默认 `surfaceContainer`、顶栏采样色同步；液态玻璃浅底改 #F7F7F7；选项触发器去自绘方框改无框灰字，Miuix 版上下双箭头、液态玻璃版右箭头打开时 spring 转下。
- 关于页：顶部图标名称下不显示版本；鸣谢行右边不显示名称，子页普通淡入淡出切换、保留 Dock，返回键液态玻璃版玻璃圆钮、Miuix 版纯箭头；鸣谢五家 Kyant0 / big-dictator（LiquidTab）/ aikavvak12una（贴吧）/ YuKongA（Miuix）/ LSPosed，头像名称齐。
- 电信底色+消息图标（日志实证）：窗口底同步页面实色切 tab 跟随、清底带只认近整宽层不再摘内容卡；消息/看看/逛逛运行时抓原生原图，抓取加强（门槛 12dp、无 ImageView 整格渲染裁图标区）。
- 阿里云盘影响原生内容修（日志实证）：关平台重复机制（负边距/bandFill/硬扫强清），只留自家改锚+壳层守卫，文件行滚过 Dock 不再被摘。

### 验证
- 本地 javac 全量编译干净（602 源+2 桩）；Kotlin 靠 CI 最终确认。
- 真机待验：21 家冷启认栏/切格/采样/图标/设置开关与拆分前一致（重点微信入口分发、抖音竖条采样）；抖音推荐 Dock 稳显不闪、切频道/商城/直播/聊天显隐跟原生行、原生栏不露出；设置两版背景/选项箭头/关于鸣谢；电信无底色带且消息图标风格一致；阿里云盘底色不回且内容不被影响。

## 0.2.38（2026-12-17）0.2.37 真机反馈十二处修：微信闪退/QQ时有时无/采样回退/各家底色误删

### 改了什么
- 微信闪退（日志17:19：无异常栈，进聊天约10秒主进程两次重启）：重钩子只挂主进程（子进程摘守卫/content/addView钩子）、信号tick改投下一拍不在布局遍历中改树、守卫热路径无锁快门；新增崩溃栈捕获（记录后交原handler不吞），下轮日志可定点。
- QQ Dock时有时无（日志17:23：挂上时底栏0x0基线未记上，首页层被误判整页盖住当帧收起且自愈被挡）：基线校验底栏几何、布局完补记、补记前不启用遮挡判据、自愈不被误判挡。
- 支付宝图标文字缩小（字形0.85、标签11sp）+底色：壳层整棵预登记守卫、导航inset归零内容铺物理屏底、bandFill补高。
- 采样回退没模糊（淘宝/番茄/京东日志实证视频层每2~3秒翻、帧过期回退纯色；用户定不要回退兜底、采样必须成功）：认层迟滞活层不误杀、最后一帧2.5s宽限、探针同轮重试；21家审计定点修——采样器与层抓帧双通道并行、认层剪枝防预算被屏外页吃光、面积门槛改重叠判据、瞬时失败保留旧帧立刻重试、区域尺寸变不清帧、拼多多门控读空不关门、QQ位图补泵、painter异常5s重试、陌陌/丝目直播补采样器。
- 京东逛原生模糊栏露出：逛页逐帧只压底栏自己外壳（祖先底色+同宽兄弟装饰），控件保留原生不变。
- 丝目除我的外底色：祖先链含rootView拉满+container拉满、导航inset监听器防顶掉重装、逐格诊断；不刷任何颜色。
- 联通导航栏闪一下消失：收起不还原导航栏（恒透明、拆除才还原）+占位条绘制前收回取消闪帧。
- 电信14.0.0底色+图标：五格改名首页/看看/逛逛/消息/我的，包内无看看/逛逛新图资源（运行时下发）改运行时抓原生原图、抓不到回落官方旧字形；底色开导航inset归零防顶掉、内容铺屏底。
- 快手商城/各页Dock闪现+商城底色+精选控件底色：抽屉判据收紧（宽92%+叠层+持续100ms确认）、带层预登记守卫同帧摘、精选控件容器底色按抖音视频区方法逐帧摘（叶子图标不动）。
- Instagram帖子下方误删+别人主页Dock未隐藏：只动底栏自己那一支（onlyOwnBar）关硬扫强清、滚动误登记救援还原；推入页返回键判据进显隐主路径（别人主页/详情收、根页不误收）。
- YouTube「你」页隐私政策/服务条款被删+末格头像空盘：onlyOwnBar关逐帧守卫；头像占位盘（近纯色中性）拒认、等真头像加载重试，不再抓空盘锁死。

### 验证
- 本地 javac 全量编译干净（181~182源+2桩）；Kotlin 靠 CI 最终确认。日志未同步到的几家（丝目/联通/电信/快手/IG/YouTube/拼多多）为代码审计推断，已埋诊断行下轮对证。
- 真机待验：微信进聊天不再闪退（若闪看崩溃栈行）、QQ冷启Dock不消失、支付宝图标大小与无白带、淘宝/番茄/京东/拼多多采样持续模糊不回退不延迟、京东逛无原生栏、丝目各格无深色带、联通导航栏不闪、电信无白带且看看/逛逛新图标、快手商城Dock不闪无底色精选控件无底色块、IG帖子下方不删且别人主页Dock收起、YouTube页脚不删且头像显示。

## 0.2.37（2026-12-17）第5/7/15项对齐 LiquidTab（21家全改）+ 抖音竖条采样 + 丝目电信底色根因 + 设置关于tab

### 改了什么
- 第5项信号认栏（21家）：setContentView/addContentView/焦点/decor layout+attach/底栏 attach-detach、微信/QQ Fragment 信号多路汇入即时发现，删首次固定等待与布局节流，200ms poll 只兜底——页面一变就认，不再定时扫慢半拍。
- 第7项布局守卫避让（21家）：新增 LayoutGuard 登记表（原值+目标值），setter/requestLayout 分发点赋值前改回、preDraw 兜底；平台通用让位/铺底/占位与各家 Chrome 写入全登记，微信/QQ 各一份守卫（分类不共用）。控件出现即在正确位，宿主改回也被守住，不再事后扫描抬高时好时坏。
- 第15项 DEX 契约抗版：已知名快路零扫描，落空才枚举宿主 DEX 类名（只读名字不加载），结构门控多信号打分、低分/歧义拒选回落；抖音/番茄/快手/Instagram/YouTube 播放器锚点与贴吧 ABTest 共 6 处写死类名改契约，宿主改版不容易失效。
- 抖音：竖条黑根因是 painter 自裁 Dock 条带画不出视频纹理——去自裁、纹理路不推黑 scrim 垫底；收起画面不见改停采只针对 Surface 层、收起动画不冻结采样、停采保留上一帧模糊；竖条 Choreographer 逐帧跟随不延迟；图片帖画面放大钳高自愈；采样泵提速。商城/团购/精选/热点/经验底色门控修（非视频频道确证放行延伸、频道打分改对比度），竖条只视频频道（推荐/关注/同城/直播/热点/朋友）；朋友页竖条门控与控件抬高改 padding 守卫路子、insets 只归零导航底。
- 丝目/电信底色根因修（日志逐行判读）：丝目停刷窗口色（此前改了页面背景），改内容铺物理屏底；电信渐变随容器铺满不钳 bounds、停刷窗口、关 forceBandClear 不再摘页面底部内容卡片。
- 设置：Miuix 补卡框与液态玻璃排版对齐（切换不位移）；弹窗/应用抽屉开合动画平滑（spring 缩放淡入、抽屉展开收起、箭头旋转）；新增关于 tab（四格应用/主题/日志/关于，真应用图标+版本/仓库/作者/协议，更新日志开浏览器，鸣谢点进头像名称列表，顶上无标题）。

### 验证
- 本地 javac 全量编译干净（182源+2桩）；Kotlin 靠 CI 最终确认；DEX 契约 JVM 自测 6/6。
- 真机待验：21家认栏/避让是否像原生不跳动、抖音竖条透画面带模糊/收起有画面/跟随跟手/各频道底色与竖条范围、丝目电信无底色且页面背景不变、设置卡框对齐/动画/关于tab。全局钩子热路径开销、守卫锁位与键盘 inset 需日志对证。

## 0.2.36（2026-12-17）设置弹窗真玻璃 + 液态玻璃强调色整页 + 丝目电信底色闪现

### 改了什么
- 液态玻璃选项弹窗改真玻璃：原走独立 Dialog 窗口采不到页面 backdrop、浅色近实色白面板与 Miuix 撞脸；改页面内悬浮层采样内容 backdrop，按 Kyant DialogContent 原参数（colorControls、blur 浅 16/深 8、lens 24/48 depthEffect、Highlight.Plain、容器浅 #FAFAFA α0.6/深 #121212 α0.4、40dp 大圆角），透出下面内容真模糊。方向口径不变：下方够朝下、不够朝上，不限高不滚动。
- 日志页查看日志/日志自动上传两弹窗同改真玻璃（液态玻璃版）；Miuix 版保留实色面板，查看日志配色走 scheme 不再恒深色。
- Miuix 选项触发器补同款右边方框（圆角底+描边+下箭头）与液态版一致；顶栏高斯带混合色/采样底/兜底统一 scheme.background，与页面底同色无一截异色。
- 液态玻璃版强调色扩到整页控件（原只有 Dock 图标吃种子色）：Monet 开时取 scheme.primary 生成色扩到行图标、LiquidToggle 开启色、触发器、弹窗选中色、总开关/启用点、分类计数、玻璃卡面与顶栏带轻染；背景保持深/浅单色，状态卡保持 KernelSU 绿，关 Monet 回中性+Kyant 蓝绿原样。
- 主题页手机预览 Dock 可拖：选中胶囊横拖切格同真机，整条容器不缩放不位移、页面界面不动。
- 丝目底色闪现/电信底色还在（日志 0.2.35 判读）：根子是底色守卫当下无底色不登记、宿主切 tab 后写上的底色只能等轮询摘；新增预登记，丝目/电信底栏整棵子树预登记，写回底色绘制前同帧摘不上屏。丝目窗口底加子树最大实色块认色；电信渐变 bounds 钳回原生高、窗口底同步渐变尾端色。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：液态玻璃浅/深选项与日志弹窗真玻璃透模糊、Miuix 选项方框与顶栏无异色截、液态玻璃强调色整页同色系背景仍单色、预览 Dock 可拖页面不动、丝目切 tab 底色不闪现、电信 Dock 下方与页面同色。

## 0.2.35（2026-12-17）抖音画面/竖条 + 采样加强 + 丝目电信底色 + 设置分版打磨

### 改了什么
- 抖音画面消失修：频道底带延伸只在确证非视频页放行（频道读空按视频页、含视频面判据深搜失败安全、一趟延伸上限 12），进视频页还原已延伸容器；他人主页底色改显式高度顶出父层 + 放开祖先裁剪，离开还原。
- 抖音竖玻璃条：去位置锁存贴原生控件列走（翻页不重影），评论缺颗几何补认四颗齐全，四边距加大（宽 50dp、最小边距 7dp 等距）；竖条采样新帧即推、Texture 实时优先、黑帧清旧帧不变黑。
- 视频采样加强（经常没有/延迟）：采样器 PixelCopy 回调独立线程（原每帧等满 250ms 超时锁死 ~4fps）、目标位图复用、超时 150ms；视频层按 View 身份保留帧不反复回收、无帧 250ms 重扫不停泵、看门狗作废丢回调、视频页不上移取景空转、帧龄用真实抓取时刻。
- YouTube：第四格头像直取原图（硬件位图拷贝绕开渲染异常、跳过 ViewStub 逐 View 隔离）；「你」页主滚动容器补底部内边距，末项停 Dock 上方能看能点，离开还原。
- 丝目/中国电信底色：丝目首页抬高改页面根内边距背景自然铺底不刷猜测纯色、选中格判首页防翻转；两家底栏底逐帧守卫摘除、窗口底同步页面实色。
- 设置分版不混：Miuix 版顶栏 JMComicX 高斯模糊（miuix-blur）、开关 miuix Switch、下拉无框值+上下箭头、整套颜色走 scheme 强调色真生效；液态玻璃版顶栏 Kyant 渐进模糊、背景去彩色改单色；弹窗不限高不滚动，下方够朝下、不够朝上打开。
- 主题换回右边方框弹窗选项（删三按钮）；应用分类默认全部收起只记展开的；主题页手机预览 Dock 等比缩渲染不变形、按住不位移。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：抖音收起画面不消失/竖条四颗贴控件不重影不变黑、他人主页无底色带；各视频区采样立刻跟上不延迟不纯色；YouTube 头像与「你」页末项；丝目/电信无底色块；设置两版顶栏/弹窗方向/强调色/预览 Dock/应用列表收起。

## 0.2.34（2026-12-17）设置界面打磨：顶栏滚动标题 + 界面风格两版 + Monet 调色盘

### 改了什么
- 顶栏：内容进采样层真模糊，滚动渐变模糊展开、大标题缩小居中进顶栏（标题覆盖层在模糊带之上不裁剪）；大标题副标题删。
- 状态卡按压改 KernelSU Tilt 3D 倾斜（触摸角沉、对角不动、±8°尺寸衰减、spring 0.6/400、遮罩 α0.10）。
- 总开关：删全部启用/关闭按钮，改按电源图标开关（28dp 图标、绿开灰关、无背景底框），文字「启用液态玻璃 Dock / 关掉恢复原生底栏」靠图标排；分类名简化社交/视频/购物/工具。
- 卡片改回 miuix 风格（miuix Card、深 #242424/浅白、无描边）；开关换 Kyant 原版 LiquidToggle（日志页运行日志，点按/拖动切换）。
- 主题页按 KernelSU 主题设置布局：居中手机预览（真 Dock 在手机底部、壁纸深浅随主题）+ 跟随系统/浅色/深色三按钮；界面风格液态玻璃/Miuix 两版切换（液态玻璃=彩色渐变底+Kyant 真玻璃卡，Miuix=纯色底+miuix Card 默认），右边方框弹悬浮窗（整页变暗、点外关闭、选中主色字打勾无蓝底；Miuix 版对齐 KernelSU GlassDropdownPreference，液态玻璃版对齐 Kyant DialogContent）。
- Monet 调色盘（同 KernelSU）：开关默认关，开了才出强调色（15 色），选非默认色才出色彩风格/色彩标准；整页与 Dock 强调色跟随。
- 设置图标改 KernelSU 式无背景 Material 图标（主题调色盘 Palette、界面风格 DisplaySettings）。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：顶栏滚动标题不裁剪、状态卡 Tilt、总开关图标、主题页手机预览与三按钮、风格两版与弹窗、Monet 显隐与变色、LiquidToggle。

## 0.2.33（2026-12-17）设置三格定型 + 七家视频区保留原生 + 采样延迟统一修 + 多家底色控件显隐

### 改了什么
- 设置定型：应用/主题/日志三格（删其它 tab 与版本信息，版本在应用页 LSPosed 状态卡）；应用页 KernelSU 式状态卡 + 分类网格（贴吧改社交），卡片改实色不再玻璃；Dock 四格预览 + 主题右边方框弹玻璃胶囊移主题页；日志页删大标题；顶部空白删、背景纯深/浅色；显示文字标签、玻璃透明度设置全删（标签恒显示、玻璃表面固定 α0.4）。
- 七家视频区保留原生（Instagram Reels/YouTube Shorts/番茄短剧/淘宝逛逛/京东逛/拼多多视频/支付宝视频）：取消控件抬高、底色不去、不延伸铺底，靠 Dock 上滑收起不挡东西；抖音/快手排除不动。Dock 显隐、收起动画、采样照常。
- 视频采样延迟统一修：Texture 五家（番茄/抖音/快手/YouTube/Instagram）painter 实时带视频纹理优先、位图垫底，位图泵自驱 40ms；淘宝/京东/拼多多/陌陌/支付宝快泵，支付宝补采样器，抖音竖条同口径。
- YouTube：他人主页/搜索/通知/历史/媒体库/Shorts 音频推入页收 Dock，第四格头像抓取修复。
- Instagram：评论翻动 Dock 不闪现、分享收 Dock、搜索/首页点入视频不抬（只 Reels 抬——后随视频区保留原生一并取消抬高）。
- 快手：中间＋放大 34dp 不裁圆、消息标签修复、选中重影、精选/商城底色、关注/消息误抬、左上角抽屉收 Dock、精选控件整列同量抬。
- 支付宝：假底栏（MultiTabBarLayout）识别拒绝、底色逐帧守卫、视频格（视频/生活双名）收起逻辑。
- 淘宝两抬高跳动防抖 + 购物车内容铺到底结算保留高度；京东购物车结算抬高；拼多多点我领券采样开门、评论条不抬。
- QQ 动态/联系人导航栏底色 + 频道底色；微信进聊天 Dock 显隐提前到事务构建同原生；电信底色（摘 ABOVE 锚）；贴吧管理按钮点击不跳；丝目底色块/图标文字对齐/首页保留抬高；陌陌更多页不抬、小宇宙高度对齐、直播控件固定。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：设置三格与状态卡、七家视频区原生位与收起、各视频区采样不慢半拍、支付宝五格稳定、快手＋/消息/精选、淘宝京东结算、QQ/电信底色、微信聊天显隐。

## 0.2.32（2026-12-17）修设置闪退

### 改了什么
- 设置页一开闪退：顶栏渐变模糊用 RectangleShape + Kyant lens()，lens 只支持圆角形状抛 UnsupportedOperationException。改零圆角 RoundedCornerShape(0.dp)，视觉不变、玻璃参数不变。

### 验证
- 本地 javac 全量 + Kotlin 真实依赖全量编译通过。
- 真机待验：设置页打开不闪退，顶栏渐变模糊正常。

## 0.2.31（2026-12-16）设置 iOS 重构 + 新增支付宝 + 全页模糊/Texture + 多家底色控件大修

### 改了什么
- 设置页 iOS 规范重构：三格 Dock（应用/日志/其它），大标题 Aurora Dock，Dock 实时预览移应用页顶部，应用图标网格（绿点启用），顶栏渐变模糊，卡片/按钮 Kyant 真玻璃；尺寸调整设置、恢复默认、隐藏桌面图标全删，几何固定（高 64dp、四格留白 40dp、五格 24dp、离底 8dp）。
- 新增支付宝宿主（五格首页/理财/生活/消息/我的，官方包图标），共 21 家，scope.list 补漏丝目。
- 全页 Dock 模糊（误判视频页停采修复）；抖音/快手/番茄/YouTube/Instagram 视频面切 TextureView 活画面模糊，失败回落帧捕获。
- 番茄/抖音/快手上 Remix 图标（精选 sparkling-2），拼多多领券细线图标；拖动只选中胶囊（Kyant 原版）；得物/联通图标视觉调齐，贴吧选中原生蓝，先锋中间＋放大。
- 多家底色/控件/显隐大修：抖音缩放/点我消失/竖条等距固定/频道底色/收起关联画面丢，番茄闪退熔断/漫剧条/书架抬高，淘宝跳动底色，京东结算，拼多多采样与视频控件，快手底色忽隐与＋，IG 跳动首条消失与面板收 Dock，YouTube 主页收/控件/底色/进度条，QQ 底色抽屉，微信聊天显隐对齐，电信底色，陌陌三处抬高，小红书抽屉当帧收，丝目深色灰板/导航底色/卡片沉底。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：设置页三格与预览玻璃、支付宝五格、Texture 五家日志切成、番茄不闪退、各家底色控件显隐。

## 0.2.30（2026-12-16）抖音聊天/长按评论/竖条采样 + 番茄收起控件 + 淘宝防抖 + 角标清除

### 改了什么
- 抖音聊天框：输入栏不再被抬到顶部，聊天判据认「发消息/按住说话」不限位置，键盘锁存防误判退出，进聊天还原已抬 margin、Dock 隐藏布局不动。
- 抖音长按/评论区画面一直缩放到没有：评论/长按菜单展开时冻结布局写入，含视频面容器不再延伸，不与宿主缩小动画打架。
- 抖音画面变窄+竖条：Dock 条带与竖条分开采样，竖条独立 backdrop 真模糊、宽恒 44dp、控件居中。
- 点 tab 不再误触发视频收起：Dock 本体几何实测、点格后抑制武装、阈值恢复 2 倍 slop。
- 番茄收起只短剧（赚钱格不再误收），短剧控件抬高量锁存固定防漂移，书城/赚钱/书架/我的右下悬浮固定抬到 Dock 上方 4dp。
- 淘宝结算底带扩清、两抬高防抖动；角标看完后清掉（跳过隐藏子树）。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：抖音聊天/长按/评论/竖条模糊居中、点 tab 不误收、番茄赚钱不收与控件固定、淘宝底色跳动、角标清除。

## 0.2.29（2026-12-16）视频区模糊 + 抖音竖玻璃条 + 多家判据重做 + 统一大小

### 改了什么
- 视频区 Dock 模糊：SurfaceControl/PixelCopy 抓真视频帧进 backdrop 合成模糊（抖音/YouTube/Instagram/快手/番茄/淘宝/拼多多/京东），停采全删，抓不到帧透明兜底透真实视频、不出黑块灰板分层。
- 抖音右侧竖玻璃条：iPhone Duo 式竖胶囊罩点赞/评论/收藏/分享（48dp 宽、Kyant 同参数、控件玻璃内重绘、触摸穿透原生）；热点/精选/团购/朋友底色判据扩大，商城/团购透顶栏修复，他人主页判据放宽（获赞+粉丝+关注，不再要求私信）。
- 番茄闪退守卫（布局监听全包+节流、扫描预算封顶、insets 防自链）；短剧控件单次实测统一抬高，删两套机制叠加越抬越高。
- 收起圆图标按 24dp 真尺寸画（不再被 8dp 格宽压小），点圆展开（顶层触摸面接点击）。
- Instagram/拼多多/贴吧抬高改单次实测幂等（固定 Dock 上方 4dp，不再高低不一/越抬越高/点击上跑）；淘宝两抬高去升起过程、结算底色带清除；京东选中标签色探针、结算栏文字命中爬祖先抬高。
- 快手重做：选中探针按标签名认精选、精选/商城底色判据同步放宽、控件抬高去 pager 排除、抽屉/顶部菜单判据放宽、商城领券条抬高清底色、精选收起灵敏度修复、＋放 Dock 中间（官方橙块白十字，右边独立球取消）。
- 图标文字统一大小：图标恒 24dp、标签恒 12sp，删自适应探测（例外：闲鱼中间 60dp、抖音中间宽形＋、纯文字三家大字号）；五格左右留白默认 24dp。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：视频区 Dock 模糊无分层、抖音竖玻璃条与他人主页、番茄不闪退与控件高度、收起圆图标与点圆展开、IG/淘宝/京东/拼多多/贴吧抬高、快手选中/底色/控件/抽屉/领券条/收起/中间＋。

## 0.2.28（2026-12-16）抖音他人主页底色带清除（0.2.27 内容同批）

### 改了什么
- 抖音进别人主页 Dock 隐藏后残留的底色带清除：他人主页时照跑频道几何清除（内容延伸到屏底+清纯底色带），聊天/抽屉仍不碰布局。
- 0.2.27 已先行构建出包但不含本修复，故升 0.2.28 同批发行，0.2.27 全部内容（新增丝目、抖音/快手大修、抬高统一）都在本版。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：抖音他人主页无底色带、丝目五格、抖音/快手收起与隐藏、Shorts 分层进度条、各家抬高位置。

## 0.2.27（2026-12-16）新增丝目 + 抖音/快手大修 + 抬高统一

### 改了什么
- 新增宿主丝目（com.wuhui.magpie）：五格首页/动态/直播/消息/我的，官方包图标轮廓追踪，分类全套。
- YouTube Shorts 分层/底色/进度条修复：视频格停采透真实视频，进度条实测抬到 Dock 上方 4dp；抬高量统一，8 家 Dock 上沿改实际定位公式。
- 番茄原著条/分享钮、淘宝领券/结算栏、京东结算栏、贴吧管理按钮抬高生效；闲鱼中间图标 60dp；腾讯先锋文字先锋绿、游戏图标放大对齐。
- 抖音：Dock 消失防抖、99+ 角标归消息、中间官方双色＋、直播卡分层停采、消息/频道/朋友底色去除、聊天框/抽屉/菜单/他人主页 Dock 隐藏不动布局、朋友/推荐/关注/同城/直播/热点视频流收起动画。
- 快手：选中态按标签颜色认精选、商城/发现/同城/精选底色去除、控件固定抬高、精选收起动画、首页/我展开菜单 Dock 收起来。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：丝目五格与底栏识别、抖音/快手收起与隐藏、Shorts 分层进度条、各家抬高位置。

## 0.2.26（2026-12-16）选中态/控件固定抬高/头像与多家修复 + 死代码清理

### 改了什么
- 选中态跑到中间修复：收起平移量乘 collapse，展开态选中格留在自己格；纯＋格不作选中判定。
- YouTube Shorts 控件固定抬高到 Dock 上方 4dp（含进度条），原生底栏底色逐帧守卫防重现；YouTube 头像圆形头像 View 优先抓取，拒纯色圆冒充。
- Instagram Reels 左侧头像/名称/简介固定抬高，出现即在位、无升起过程；番茄短剧收起触发修复，控件固定抬高。
- 淘宝购物车结算栏抬够并去 Dock 后白带，领券横条抬高；中国电信底色去除重开（只摘包装容器背景）。
- 贴吧管理＋、京东购物车结算栏上抬真正生效（hasLiquidTabRules 门票全扫）；Dock 上沿公式全扫，拼多多搜索/聊天双钮固定抬高。
- 收起圆图标 24dp；图标栅格高清化；闲鱼中间卖闲置去文字图标放大 36dp，闲鱼/贴吧文字颜色对标图标。
- 番茄/抖音/快手纯文字恢复，纯文字标签改原生字号；删死代码约 3450 行，分类归位，新增 CODEMAP.md；icons-svg 全量存档 19 家图标并删 html 预览页。

### 验证
- 本地 javac 全量编译干净；Kotlin 靠 CI 最终确认。
- 真机待验：各家选中态位置、Shorts/Reels/番茄控件固定高度、YouTube 头像、淘宝结算栏与领券横条、电信底色、贴吧/京东/拼多多按钮上抬、番茄纯文字与收起。

## 0.2.25（2026-12-16）组件 Kyant 原版 + 视频收起/控件上抬/多家修复

### 改了什么
- 组件层换 Kyant LiquidBottomTabs 原版，删除 KernelSU 的 ksu 目录与 NOTICE-KERNELSU.md，全仓零残留。
- 图标自适应原生大小：运行时探测原生底栏图标尺寸，探测不到用各家规格兜底 24dp，不再固定 28dp。
- 六家直接全屏视频界面 Dock 收起成按钮：Instagram Reels、YouTube Shorts、番茄短剧、京东逛、淘宝逛逛/视频、拼多多视频上滑收成左下角圆按钮，回滑/点圆/切格展开；微信/抖音/快手/小红书不开。
- 控件高于 Dock 可点击：IG/YT/番茄操作栏/文案/进度条回原生锚点；陌陌/拼多多/贴吧悬浮按钮、淘宝领券横条与购物车结算栏、京东购物车结算栏上抬到 Dock 上方 4dp，只挪控件本身不带底栏底色。
- 阿里云盘/中国联通底色去除，中国电信底色去除不再消失元素；番茄短剧控件回原位、书城/书架/我的顶栏不再被内容穿透。
- YouTube Shorts 控件回位、头像整栏渲染抓取；Instagram Reels 轻微跳动修复。
- 闲鱼中间卖闲置图标恢复黄圆黑字原图与标签；腾讯先锋未选中保留官方灰阶、中间固定黑圆绿＋。
- 京东打开选中格与内容页一致；选中格判定恒 0 全仓修复（平台/淘宝/拼多多/YouTube 改按中心位置算格号）。

### 验证
- 本地 javac 全量编译干净，整批核对 21 个提交全部落地、工作区干净；Kotlin 靠 CI 最终确认。
- 真机待验：六家视频收起、控件上抬位置、YouTube 头像、Shorts/Reels 控件、三家底色、番茄顶栏、京东选中、闲鱼/腾讯先锋中间格。

## 0.2.24（2026-12-16）Instagram Reels/首页修复 + YouTube 头像/Shorts 铺满

### 改了什么
- Instagram Reels 控件跳动/顶部消失修复：overlay 补偿改布局同帧生效，不再先下沉后跳回或反复跳；延伸加防挤守卫，顶部控件不被挤出。
- Instagram 首页元素消失修复：Reels 补偿只作用 Reels 专属组件，不再误伤 feed 头像/名称/简介。
- YouTube 头像整格渲染新路径：原 drawable 直绘、整格渲染几何裁方、顶栏账号头像兜底，抓不到打诊断日志。
- YouTube Shorts 视频铺满：视频延伸到屏底无黑带，操作栏/文案/进度条同帧抬回原生位置，离开 Shorts 全还原，认不到结构宁留黑带不下沉。

### 验证
- 本地 javac 全量编译干净，靠 CI 最终确认。
- 真机待验：Reels 控件不跳不消失、feed 元素不消失、YouTube 第 4 格头像、Shorts 无黑带控件原位。

## 0.2.23（2026-12-16）换 Kyant 官方 backdrop 库 + 轮廓/拖动/头像/Reels 修复

### 改了什么
- 玻璃库换 Kyant 官方 `io.github.kyant0:backdrop:2.0.2`，去掉 miuix-blur 与本地移植件（Lens/Vibrancy/Shadow/InnerShadow/CombinedBackdrop），drawBackdrop 恢复原样写法，容器轮廓靠库默认 Highlight.Default + Shadow.Default，白底不再隐形。
- 拖动帧率优化：拖动期间冻结 backdrop 重录保留最后一帧，采样裁剪到 Dock 条带，修 progressState 写目标值导致高亮与胶囊脱节，手势防 clickable 消费中断拖动。
- YouTube 头像判定放宽：嵌套 drawable 递归解包、实心圆（字母头像）判据、候选 View 扩到格内全部，抓不到打结构诊断日志。
- Instagram Reels 下沉补偿：overlay 上移回原生位置，视频仍铺屏底无黑带；补偿只作用贴底组件，不误伤 feed 帖子简介。

### 验证
- 本地 javac 全量编译干净；Kotlin 签名经官方 aar javap 核实，靠 CI 最终确认。
- 真机待验：白底容器轮廓、拖动顺滑度、YouTube 第 4 格头像、Reels 操作栏位置与帖子简介显示。

## 0.2.22（2026-12-16）拖动手感与玻璃全面对齐 Kyant0 + 头像/Reels 修复

### 改了什么
- 拖动手感改回 Kyant0 LiquidBottomTabs 原样：去掉 rawProgress 刚性跟手旁路，胶囊全程弹簧滞后追赶；按下不跳格，拎起滑过去；拖动期间背景每帧重录，折射不跳帧；去掉边界门控，边缘橡皮筋；点按切页靠 clickable，重复点当前格仍回调宿主。
- Instagram/YouTube 头像两态显示与抓取修复：IG 第 5 格未选中也原色显示头像、选中加描边环；YouTube 第 4 格全格扫描照片型头像、挡掉矢量占位图、失败退避主动重试抓取。
- Instagram Reels 黑带与灰板修复：内容链延伸到屏底，视频铺到 Dock 背后不留黑带；视频页停采黑帧，玻璃透出真实视频；五格留白对齐 Kyant 36dp。
- 玻璃与 Kyant 全面对齐：按下泛光、胶囊按下阴影、图标 28dp/文字 12sp、容器固定 64dp/胶囊 56dp、velocity 弹簧过渡、RTL 位移公式、取样层与胶囊宽度、Item 裁剪、两段式手势；宿主品牌色保留，容器无常驻阴影。

### 验证
- 本地 javac 全量编译干净；Kotlin 改动核对，靠 CI 最终确认。
- 真机待验：拖动液态感、点按切页无回滚、IG/YouTube 头像、Reels 无黑带无灰板、玻璃观感与 Kyant0 演示一致。

## 0.2.21（2026-12-16）Instagram/YouTube 头像与布局修复 + 玻璃对齐 Kyant0

### 改了什么
- Instagram 画面放大/Reels 下沉修复：宿主布局一个像素不动（zeroBarHeight/legacyLayout 关、noContentPull 开），原生栏靠 alpha 遮罩隐藏，Dock 盖在原生栏带上；信息流图片不再被拉伸，Reels 内容原位不下沉。
- Instagram 第 5 格、YouTube 第 4 格显示原生用户头像：抓原生底栏末格头像位图居中裁圆、保留原色，抓不到退回内建 person 图标；头像缓存 60 秒，底栏重建/切 tab 时作废刷新。
- 玻璃参数与 Kyant0 LiquidBottomTabs 完全对齐（19 家一致）：blur 8dp、容器折射 24/24dp、表面色 #FAFAFA/#121212 alpha 0.4、取样层折射随 pressProgress 0→24dp 涨并加高光、胶囊色散 1.0、去掉容器常驻阴影/高光与自研 BloomStroke 双光源/重力旋转高光，胶囊与取样层高光换 Highlight.Default（alpha=pressProgress）。

### 验证
- 本地 javac 全量编译干净；Kotlin 改动逐项核对，Highlight.Default 符号经 miuix-blur 0.9.4 aar javap 确认存在。
- 真机待验：IG 首页图片尺寸正常、Reels 不下沉、IG/YouTube 末格头像显示、玻璃观感与 Kyant0 演示一致。

## 0.2.20（2026-12-16）移除已移除机制宿主及平台代码

### 改了什么
- 移除七家已移除机制宿主及虚拟平台代码，全仓清理（代码、设置、LSPosed 作用域、README、注释），剩 19 家真实底栏（含 Instagram）。
- 语义探测、绘制裁剪、insets 铺底、盖带等仅已移除机制使用的平台代码整体删除；真实底栏路径不受影响。

### 验证
- 本地 javac 全量编译干净，复查已移除宿主痕迹零残留。

## 0.2.19（2026-12-16）格数写死规格 + 探测只定位 + 不盲显 + insets 归零/padding 保护 + 显隐滞回

### 改了什么
- 格数写死：已移除机制格数恒为各家规格（（已移除应用） 5 / （已移除应用） 5 / （已移除应用） 4 / （已移除应用） 5 / （已移除应用） 3 / （已移除应用） 4 / （已移除应用） 5），探测只定位行/点击目标/选中回读；探到格数不符只记日志，不改 Dock 格数，格数迟滞采纳与学到的格数停用。规格格与探测格按标签优先、几何最近对齐，点击/选中/标签都走映射。
- （已移除应用） 可选格：Premium 缺席（会员版探到 4 格且无 Premium 标签）时隐藏该格，规格恒 5 格，其余格顺序与点击不变。
- 不盲显：定位不到原生底栏行不挂载 Dock，只记诊断日志，定位到再挂（（已移除应用） Tab节点=0 不再盲画）。
- insets 改归零 + padding 保护：navigationBars/systemBars bottom 改 0 不用负值；滚动容器 bottom padding 清零并 Hook View.setPadding/setPaddingRelative 拦宿主写回（只拦已登记容器），收起/拆除注销并还原。绘制裁剪删栏保留。
- 显隐滞回：页面判据连续 3 次探测周期一致才切换显隐；IME/全屏/另一页强信号立即收。
- 选中态：以点击格为基准，回读对齐可信才校正（点击后 1.2 秒内矛盾回读先忽略），回读不到不闪回。

### 验证
- 本地 javac 全量编译干净。
- 真机待验（发版后）：各家格数恒为规格、（已移除应用） 未定位时无 Dock、内容铺底、显隐不抖、点格选中不闪回；日志看「格数写死」「未定位到原生底栏行，不挂载」「insets 已归零」「padding 保护拦截」「显隐滞回切换」「选中态回读校正」行。

## 0.2.18（2026-12-16）修 Dock 被自家裁剪误删 + 去掉盖带 + insets 抵消底栏占位内容铺底

### 改了什么
- Dock 消失修复：findCanvasViews 不再登记自家玻璃 ComposeView，NativeBarEraser 裁剪排除 com.aurora.dock 祖先链，探针不再把自家格子当宿主 Tab。
- 已移除机制盖带 VirtualCoverView 不再挂载：原生栏只靠绘制裁剪删除，玻璃采样下方真实内容，不再盖一层。
- 内容铺底：hook View.dispatchApplyWindowInsets，对 decor/content/宿主画布把 navigationBars/systemBars bottom 改为 -bandH，抵消 Scaffold/自定义布局的底栏占位 padding，滚动内容铺到物理屏底滚进 Dock 背后；锚底控件 navigationBarsPadding 对负值按 0，输入框/迷你播放器不下沉；IME inset 不动；Dock 收起/拆除停用并还原。
- View 滚动留白清理扩大到 LithoView/ComponentHost/NestedScroll，paddingBottom 清到 0 并放开 clip，收起还原。

### 验证
- 本地 javac 全量编译干净。
- 真机待验：Dock 正常显示、内容滚到 Dock 背后、输入框原位可点、原生栏消失；日志看「内容铺底 insets 已抵消底栏占位」行。

## 0.2.17（2026-12-16）内容铺到底不动布局：清滚动留白 + 原生栏绘制删除 + 采样真实内容

### 背景（0.2.16 真机画面 + 用户要求）
- 0.2.16 玻璃胶囊里折射出上下翻转的输入框（镜像延伸把镜面上方内容翻进胶囊），图标被盖住。
- 用户要求：内容铺到底这是关键，采样就是下方的内容；但不能动布局，输入框/迷你播放器下沉了没法点击。镜像、边缘拉伸、容器拉伸三种填充/移位方案均被否。

### 改了什么
- 回退 content 负 margin 拉伸与镜像/边缘拉伸填充：锚底控件位置和点击原样，玻璃 painter 与盖带直接画宿主内容树，采样 Dock 下方真实内容。
- 内容铺底只清滚动留白：扫描大滚动容器，清 paddingBottom 到导航栏 inset、clipToPadding=false，列表内容滚进 Dock 背后；原值记录，Dock 收起/拆除还原，轮询补清。
- 原生底栏删除保留 NativeBarEraser 绘制裁剪，只删底栏那一条像素，节点与点击派发不动。
- 整屏 Compose 画布宿主（（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用））列表 contentPadding 在画布内部清不掉时日志明说，不用动布局凑。

### 验证
- 本地 javac 全量编译干净。
- 真机待验：内容是否滚到 Dock 背后、输入框/迷你播放器原位可点、原生栏是否消失、胶囊内无镜像文字。

## 0.2.16（2026-12-16）已移除机制删除原生底栏：绘制裁剪替代盖带遮盖

### 背景（0.2.15 真机画面 + 日志）
- 用户画面：已移除机制原生底栏图标透过玻璃 Dock 露出并错位成双影。根因：原生栏画在整屏 Compose/Litho 画布里、没有独立 View 可藏，旧版靠盖带+玻璃镜像遮；镜像裁剪坐标错误（画布已平移 -region，clipRect 用了采样区高度），镜像从没画出来，玻璃直接采到原生图标。
- 用户明确要求：和其它软件一样的效果，删除原生、Dock 直接替代，不再遮盖。

### 改了什么
- **NativeBarEraser**：hook 承载底栏的画布 View（Compose 画布 + LithoView/ComponentHost，与底栏带相交的最多 6 块）的 draw，绘制前裁到原生底栏上边（镜面 Y），底栏那一条像素根本不画，与真实底栏 alpha 归零同一效果；独立小块底栏画布整块在镜面以下等于整块删除。
- 点击通道保留：语义/Provider 节点与触摸分发不走 draw，已移除机制照常派发。Dock 收起（二级页/输入法/播放页）时停用裁剪并 invalidate，原生栏立刻回来；拆除时注销；校准后镜面 Y 变化重新登记。
- 盖带/镜像降为兜底填充，并修两处裁剪坐标（painter 第一遍只画镜面以上、镜像裁剪改窗口坐标；盖带第一遍裁到镜面线）。
- 真实底栏宿主未动（本来就是 alpha/高度归零删除，0.2.15 日志里 Instagram 归零生效）。

### 验证
- 本地 javac 全量编译干净。
- 真机待验：日志应出现「原生底栏已删除（绘制裁剪 N 块画布 · 镜面Y=…）」；（已移除应用）/（已移除应用）（Litho）、（已移除应用）（小画布）、（已移除应用）/（已移除应用） 是否还露原生图标，点格子是否照常切页；Dock 收起时原生栏是否回来。

## 0.2.15（2026-12-15）已移除机制按真机截图定规格：tab 集合 + 广播设置通道 + 迟滞记忆

### 背景（0.2.14 真机日志 + 用户已移除的几家原生底栏截图）
- 0.2.14 日志：（已移除应用）/（已移除应用）/（已移除应用） 已校准但点击后选中回读恒 -1（回读坏还是没切页分不清）；（已移除应用） 格数 4/5/6 跳变、显隐拉扯；（已移除应用） 仍未校准；（已移除应用）/（已移除应用）/（已移除应用） 只有入口心跳「设置同步=读不到 日志=关」，冷启动读不到设置。
- 用户截图定版已移除的几家原生底栏（与旧规格多处不符）：（已移除应用） 免费版 5 格（主页/搜索/音乐库/Premium/创建）；（已移除应用） 纯图标 5 格（主页/搜索/（已移除功能）/通知/消息气泡）；（已移除应用） 4 格带字（主页/Inbox/探索/（已移除功能））；（已移除应用） 纯图标 5 格（主页/私信纸飞机/发帖/动态爱心/个人主页）；（已移除应用） 3 格（游戏/应用/搜索）；（已移除应用） 纯图标 4 格（首页/Dots 云朵/图片/探索四圆）；（已移除应用） 纯图标 5 格（对话/动态文档/构想灯泡/目标勾选框/资料库图形）。

### 改了什么
- **广播设置通道**：宿主冷启动发显式广播请求设置，模块进程回推（新 SettingsRequestReceiver）。修 （已移除应用）/（已移除应用）/（已移除应用） 冷启动读不到设置、日志恒关（包可见性挡 Provider、SELinux 挡文件，显式广播不受限）。
- **规格按截图定版（tab 集合，不写死数量）**：已移除的几家 Assets 更新标签/图标/兜底格数；新增图标 SEND/BOT/CLOUD/BULB/CHECKBOX/FEED/SHAPES/MUSIC_NOTE/TRAY/TELESCOPE/DOTS4/PLUS_PLAIN/CHAT_PLAIN，全部按原生形状画线框+实心两套（（已移除功能）=斜线圆、（已移除应用） 探索=望远镜、（已移除应用） 探索=四圆圈、（已移除应用） 创建=纯加号、（已移除应用）/（已移除应用） 气泡无三点）；各家标签→图标覆盖表（同名不同图）。标签跟随应用语言：探测标签优先，读不到用规格中文兜底（用户 2026-12-15 定）。
- **图标改规格绑定（用户定：靠识别不靠谱）**：图标选择顺序改为 本家覆盖表 → 规格 tab 集合按名对号 → 文字语义（只收规格集合内的图标）→ 规格槽位 → 文字兜底 → 下标兜底，不再让通用文字识别压过规格。
- **图标复核修正（对着真机截图逐颗复查后）**：（已移除功能） 改为两段断弧+冲出弧外的斜切（旧版整圆+斜线像禁止符号）；（已移除功能） 改猫头鹰脸（竖椭圆双眼+眼下两道竖缝，旧版是带天线机器人）；Dots 改花边云团+两道小弧；（已移除应用） 图片改叠照片（新 PHOTO_STACK，旧版单相框）；（已移除应用） 动态改叠文档（后张露书脊）、资料库改左上菱形/右上三角/左下圆/右下方块；（已移除应用） 私信纸飞机改朝右、发帖改纯加号（原生是浅底胶囊+加号，不套方框）；（已移除应用） Premium 改实心圆盘（原生 logo 未选中也是实心）；（已移除应用） 望远镜补分节线+三脚。
- **图标换原生字形（手画坐标始终有差距，改用原版路径）**：（已移除应用）、（已移除应用） 自安装包提取原版矢量（ic_vector_* / encore_icon_*，含选中/未选中双态）；（已移除应用） 用 Octicons 原版路径、（已移除应用） 用 Material 原版路径；（已移除应用）、（已移除应用）、（已移除应用） 图标为编译格式（Meta ikon / Compose 编译），自真机截图描摹原生轮廓生成双态字形。原生纯图标的四家（（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用））Dock 同步隐藏文字标签。
- **图标形状按应用拆分（分类补完）**：此前规格表在各家文件夹、形状却集中存放（NativeGlyphs 大文件分段 + HostIcons 手绘）。现把每家专属形状拆回 `apps/<应用>/<应用>Glyphs.java`（（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用） 提取描摹字形，番茄/闲鱼/微信/小红书/YouTube/QQ/拼多多/阿里云盘的单家手绘形状）；NativeGlyphs 只剩多家共用的通用字形与共享笔刷（6526 行 → 713 行）。8 家内建矢量仍在 res/drawable（Android 资源结构不允许按应用分子目录），靠文件名前缀区分、由各家 Assets 登记。
- **8 家内建矢量转各家 Glyphs（去共用第一阶段）**：得物/拼多多/QQ/淘宝/贴吧/小红书/YouTube 的内建矢量与 PNG 资源逐路径转换/描摹为各家 `apps/<应用>/<应用>Glyphs.java` 字形（淘宝/拼多多官方真矢量含 group 变换；QQ 蓝底白图、淘宝橙、拼多多红、贴吧紫、小红书红加号等品牌色保留，选中态保色判据与内建矢量同一条）；微信按用户点名换 iPhone Duo 适配版图标（自用户截图描摹：气泡/通讯录人形加横线/指南针/人形，选中态实心）。`app/res/drawable` 只剩设置页 tab 图标，内建资源通道（NativeAssets）对这 8 家关闭。javac 全量编译通过。
- **第二阶段逐家原生图标（去共用）**：京东（官方 PNG 描摹，Joy 狗首页、京东红）、番茄（按形状对号：书城房子/书架书本/短剧播放方块橙青双色/我的）、闲鱼（官方 ic_tabbar_* 描摹，黄底卖闲置圆钮）、联通（官方 main_tab_* 描摹，选中联通红、中间联通结）、电信（官方 ic_main_* 描摹，电信蓝，第三格按现行版更正为「生活」）、腾讯先锋（Flutter MaterialIcons 字体提取）逐家转成各家 Glyphs 并出对照图。微信 Duo 图标改走官方 iOS 包提取：逆向 wesvg.vmsvg 编译矢量格式（Murmur3 索引 3082 条），取 tabbar 线框 + filled 实心两套原值路径，替换截图描摹版。
- **分类补完（通用形状归位）**：（已移除应用） 的托盘/望远镜/（已移除功能）、（已移除应用） 的游戏/搜索原借通用编号，现归位为 （已移除编号）/（已移除编号）/（已移除编号）、（已移除编号）/（已移除编号）（形状不变）；（已移除应用） 地区变体格 图书/我的、（已移除应用） 变体格 项目/（已移除功能） 新增本家字形（（已移除编号）/（已移除编号）、（已移除编号）/（已移除编号），变体格形状待真机确认）；（已移除应用）/（已移除应用）/（已移除应用）/（已移除应用） 的标签覆盖表全部认回本家字形，修掉 （已移除应用） 探索/图片在标签路径借通用 DOTS4/PHOTO_STACK、（已移除应用） 主页借 HOME_SOFT 的不一致。已转各家不再引用通用形状；通用形状只剩抖音/快手/阿里云盘/陌陌（待截图与阿里云盘方案决定）与未知宿主兜底。
- **格数迟滞 + 规格记忆**：校准后格数变化要连续 3 轮一致才采纳（治 （已移除应用） 4/5/6 跳变）；采纳后格数与标签存进宿主 prefs，冷启动探不到先认学到的规格（会员增减 tab 自动跟随）。
- **选中回读四路认**：a11y/Provider 节点认 isSelected/isChecked/祖先选中标记/stateDescription；语义节点补 ToggleableState=On。点击后复探 600ms + 1600ms 两次；整行无选中标记时日志明说「回读不可用，不能断定没切页」，不再误报未切换。
- **（已移除应用） 签名再放宽**：带标签的可点语义节点也算 Tab 候选（行几何过滤兜底），治 （已移除应用） Tab节点恒 0。
- **胶囊底边扣导航栏 inset**：原生格子矩形包住导航栏时胶囊底边停在导航栏上沿（治 （已移除应用） 胶囊贴屏底）；盖带仍到物理屏底。

### 验证
- 本地 javac 全量编译干净。
- 真机待验：三家日志段是否出现；已移除的几家格数/图标/标签与原生一致；点击是否真切页（回读日志 + 画面）；（已移除应用） 不再跳格；（已移除应用） 是否校准。
- **陌陌补齐（去共用收尾）**：官方包 vector + SVGA 选中态原图（首页/直播/消息/小宇宙/更多，逐格官方选中色），选中弹跳动画按 SVGA 关键帧复刻（iconBounce 能力位，陌陌/QQ/闲鱼/联通/贴吧开启）。
- **全宿主图标核对修正（2026-12-16，用户逐家核对）**：QQ 改四格（消息/频道/联系人/动态）；YouTube 改四格纯图标（首页/Shorts/＋/你）；阿里云盘改三格（首页/文件/我的）；番茄/抖音/快手暂时纯文字（textOnly 能力位）；贴吧中间格标签改回「小卖部」（＋已移到右上角）。手绘图标全部换官方原图提取：贴吧四格+小卖部店铺、联通权益（13.3 官方包）、闲鱼中间黄圆（main_post 原图）、京东整套换 16.2.50 官方 AI 版、拼多多四格与官方核对一致（中间领券服务端下发、包内无原图，如实标注）；电信消息铃铛同为服务端下发、包内无原图。腾讯先锋五格换 7.10.0.7012001 官方原图（中间黑圆绿＋专属字形）；社群选中绿气泡为远程下发、包内无原图，经用户同意用官方气泡轮廓按真机配色。
- **新增 Instagram（第 26 家，真实底栏非已移除机制）**：com.instagram.android，底栏五格纯图标（主页/Reels/私信/搜索/个人主页），apps/instagram/ 独立分类（Assets/Pages/Sweep/Adapter/Glyphs），作用域/queries/README 同步 26 家；原生无文字标签 Dock 同步隐藏，选中纯黑。页面/让位开关按同类信息流应用起步，真机待验。

## 0.2.14（2026-12-15）已移除机制探测深修：遍历预算/剪枝、签名放宽、多画布、Provider 子节点、真实底栏防抖

### 背景（0.2.13 自动上传日志 12:53–13:00）
- 日志通道已通：（已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） 四家有日志段（（已移除应用） / （已移除应用） / （已移除应用） 未出现）；四家 Dock 都挂上了、盖带 325px 正常、点击都派发了，但探测全部未校准（Tab节点=0、a11y=0/0、语义=0/0）。
- （已移除应用） 出现真实底栏误接管抖动：12:56:56 认到内容区 ConstraintLayout 当底栏接管，底栏随滚动移出屏幕后被打回已移除机制，十几秒内来回切两次。

### 改了什么
- **语义遍历**：预算 8000→30000 并加带外子树剪枝（子树底边 <76% 屏高直接跳过，信息流大子树不再吃光预算，底栏走得到）。
- **签名放宽**：Tab 候选增加 Role.Button + OnClick（自定义底栏常用 clickable+Button 而非 selectable+Tab）；Role 数值修正（Tab=5，旧版写成 4=RadioButton，靠 toString 兜底才没全错），读取改 getValue()+非 public 字段反射。
- **多画布探测**：所有 AndroidComposeView（面积降序、≥1%、最多 4 块）都探再合并，底栏不在最大画布上也不漏（（已移除应用） 安装时主画布只占 9%）。
- **Provider 子节点**：mChildNodeIds 是 android.util.LongArray，旧版按 long[]/List 读全落空、已移除机制遍历在根就断；改为 size()/get(i) 反射读。Provider 获取改走公开 API View.getAccessibilityNodeProvider()。
- **细诊断日志**：未校准日志带上语义访问/有界/带内计数、a11y 计数、Provider 数、已移除机制访问数、带内节点样本（bounds/Role/Selected/OnClick/文案，最多 8 个）和首个异常类名——下一次日志能直接定位卡点。
- **真实底栏防抖**：安装时真实底栏必须在底带内（或该 Activity 已接管过）才走接管；tick 切换要求连续 3 轮稳在底带内，单轮探到只计数。
- **点击后验证**：已移除机制派发后 600ms 再探选中态并记日志（已切换/未切换/探不到），派发成功≠页面切了能直接看出来。
- **入口心跳**：（已移除应用） / （已移除应用） / （已移除应用） 在 0.2.13 里 Dock 出现了却没有日志（模块已装载、通道断）。入口与设置同步结果改走心跳广播（绕过本地开关、接收端仍按开关落盘，开关关着不记录），下一次日志能直接定位通道断点。
- **显隐修复（「去哪个界面 Dock 都还在」）**：未校准时不再永远显示——底带曾有节点、之后连续约 3.2 秒全空就收起（宿主没在显示底栏），底带恢复自动显示；输入法打开、全屏页面直接收起。真实底栏误认收紧：子项排底边必须贴屏幕最下沿 72dp 内、顶边在 78% 以下，不再把详情页按钮排认成底栏。
- **玻璃取景改镜像延伸（「上面的画面移到下面了」）**：旧版取景把上方内容整体平移一个带高填进玻璃，和周围对不齐。现在以原生底栏上边为镜面，镜面以下用上方内容镜像填充（Backdrop 位图采样、玻璃图层实时绘制、盖带三处一致），分界连续对齐，原生图标不透重影。

### 验证
- 本地 javac 全量编译干净。
- 真机待验：四家是否校准（日志出现「首次校准」）、点击后选中是否切换、（已移除应用） 不再抖动；（已移除应用） / （已移除应用） / （已移除应用） 日志段是否出现。

## 0.2.14（未发布，本地已完成，待确认推送）已移除机制探测三修 + （已移除应用） 接管防抖

### 背景
0.2.13 首份自动上传日志（2026-12-15 12:57 上传，覆盖 （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用））：
日志通道与自动上传已通（四家都有日志段、设置已同步），盖带 325px 正常，（已移除应用） 5 格正确；
但四家全未校准（Tab节点=0、a11y=0/0、语义=0/0），点击全走 ComposeView 派发；
（已移除应用） 认到真实 View 底栏接管后底栏随滚动移出屏幕，十几秒内已移除机制/接管来回切两次。

### 改了什么
- **Provider 遍历根因**：`mChildNodeIds` 在 AOSP 里是 `android.util.LongArray`，旧版只认
  `long[]`/`List`，已移除机制层级遍历在根节点就断了，a11y 永远 0/0。改按 `size()`/`get(i)` 反射读；
  Provider 获取改走公开 API `View.getAccessibilityNodeProvider()` 优先、委托反射兜底。
- **语义遍历**：预算 8000→30000 并加带外子树剪枝（父界底边 <76% 屏高整棵跳过），
  信息流大子树不再吃光预算饿死底栏；Role 数值修正（Tab=5，旧版写 4=RadioButton，
  且只找 public 字段）；签名放宽接受 Role.Button+OnClick（行几何过滤兜底）。
- **细诊断**：「已移除机制探测未校准」日志新增遍历计数（语义访/有界/带内、a11y访/带内、
  Provider 数、已移除机制访、异常类名）与带内节点样本（界/Role/Sel/Click/文案，最多 8 个），
  每 25 轮再记一条——下一次日志能直接定位卡点，不再只有总数 0。
- **（已移除应用） 接管防抖**：已移除机制→真实接管切换要求真实底栏连续 3 轮稳在底带内；
  安装时真实底栏须在底带内才接管，该 Activity 接管过则保持接管偏好。

### 验证
- 本地 javac 全量编译干净（Kotlin 仍由 CI 验证）。未推送，待用户确认发 0.2.14。

## 0.2.13（2026-12-15）修复 0.2.12 设置白屏

### 改了什么
- 0.2.12 的 SettingsProvider 在组装返回行时调用了 `DockPrefs.logEnabled`；日志开关关着时这条路会反过来 query 自己这个 Provider，无限递归把模块进程拖崩，表现就是打开设置白屏。Provider 改为直接读本地 `verbose_log` 值；`moduleLogEnabled` / `syncFromProvider` 在模块自己的进程里直接短路，不再自查。
- 本地 javac 全量编译干净。

## 0.2.12（2026-12-15）日志通道：冷启动读不到开关 + 日志自动上传仓库

### 改了什么
- **根因**：宿主冷启动读「记录日志」开关靠 XSharedPreferences 读模块 prefs 文件，文件写入是「临时文件 + rename」，权限会丢，冷启动的宿主经常读不到——用户明明开了日志，（已移除应用） / （已移除应用） / （已移除应用） 等已移除机制一行日志都没有（设置广播只送得到当时正在运行的宿主）。
- **Provider 设置通道**：新增只读 ContentProvider `com.aurora.dock.settings`（Binder，不依赖文件权限、不含令牌）。`syncFromModule` 先走 Provider、文件作兜底；`logEnabled` 跨进程判断也先走 Provider（3 秒缓存）。GenericEntry / QqEntry / WxEntry 在 Application 起来后立刻同步一次，日志从第一页就有。
- **日志广播防丢**：LogBus 显式广播加 `FLAG_INCLUDE_STOPPED_PACKAGES`，模块应用刚更新完还没打开过设置页时日志也不会被系统丢掉。
- **日志自动上传**：设置新增「日志自动上传」。填一次 GitHub 细粒度令牌（只存本机模块配置，不进仓库、不广播给宿主），之后打开软件产生的运行日志会在 15 秒防抖后自动同步到仓库 `logs/device-log.txt`，不用再手动导出发送。设置里能看最近上传状态、能立即上传。Manifest 新增 INTERNET 权限（仅模块进程上传用）。

### 验证
- 本地 javac 全量编译干净（Kotlin 仍由 CI 验证）。
- 真机待验：冷启动 （已移除应用） / （已移除应用） / （已移除应用） 后设置页应出现对应日志段；填令牌后仓库 `logs/device-log.txt` 应自动更新。

## 0.2.11（2026-12-15）已移除机制三修：原生栏露出 / tab 识别 / 点击无反应

### 改了什么

真机截图（（已移除应用） 宿主）定位三个问题，全部在已移除机制共用逻辑里：

- **原生栏露出**：盖带高度塌陷。装载首帧替身 bar 还没布局（高 0），
  applyGeometry 从 bar 高度反推盖带顶，整带被压成 1px 且再也长不回来；
  取景偏移跟着变 1，原生图标透过玻璃全露。改：盖带高装载/校准时定死
  存入 Holder，几何一律认它，不再读未布局的 bar。
- **tab 识别不对**：Litho 宿主（（已移除应用）/（已移除应用））的无障碍已移除机制子节点在
  进程内用 node.getChild 解析不出来，探测永远探不到格子，只能盲显；
  （已移除应用） 兜底表还写着 3 格（原生是 5 格），格子全错位。改：新增
  AccessibilityNodeProvider 已移除机制层级遍历（收集 + performAction 点击）；
  （已移除应用） 兜底表改 5 格（对话/动态/发现/目标/我的），图标文案映射补
  目标/构想。
- **点击没反应**：坐标派发打 android.R.id.content 外壳，部分宿主
  中间层会拦；合成事件没标触摸屏来源，Litho 分发会丢。改：派发打
  命中点最深的宿主 View，事件标 SOURCE_TOUCHSCREEN；每次点击记
  路径日志（语义OnClick/Provider/命中派发），日志能直接看出卡在哪。

### 怎么验证

- （已移除应用） / （已移除应用）：5 格对齐、原生栏不露、点每格切页。
- （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用）：同前，另看日志「已移除机制」行路径。
- 导出日志：已移除机制应出现「首次校准」；点击行路径应为语义OnClick
  或无障碍Provider（Compose/Litho），坐标派发只应出现在探不到的宿主。

## 0.2.10（2026-12-15）已移除机制重构：（已移除应用） / （已移除应用） / （已移除应用） 等 Compose 宿主

### 改了什么

对照 LiquidTab 复盘后重构已移除机制（它的 Compose 先例 bilibili_in 靠专用
tab_host View + 固定格数 + 自记选中态 + 比例坐标点击，不做通用探测；
（已移除应用）/（已移除应用）/（已移除应用） 是整屏单块 ComposeView，没有专用 tab View 可压，
旧版「通用探测认行」太脆：找错画布、无障碍已移除机制层级进程内读不到、
探不到就把 Dock 藏死）。新逻辑已移除的几家已移除机制共用：

- **找画布**：取面积最大的 AndroidComposeView（旧版撞第一块，
  （已移除应用）/（已移除应用） 页面里的小块 ComposeView 会把探测带偏）。
- **认格子**：语义 Tab 节点优先（Role.Tab / Selected+OnClick 签名），
  再退无障碍树（decor 根）、语义通用几何。诊断行带 Tab 节点数与画布面积。
- **显隐解耦**：探不到信号不再等于藏 Dock。装载门槛 = 探到 Tab 行
  或当前是宿主启动 Activity；校准过的宿主信号消失才收起（二级页），
  没校准过的保持显示。二级 Activity 探不到不装。
- **盖带**：新增盖带把底栏上方内容移位画满整带（到物理屏底），
  原生栏一像素不露；胶囊改按原生格子真实高度画，不再拉满整带。
  修正 applyGeometry 把整带上移一个导航栏 inset 的旧矛盾。
- **点击三级**：语义 OnClick 直接调用 → 无障碍 ACTION_CLICK →
  合成触摸打主 ComposeView 格中心（y 取胶囊中心，不再被导航栏条拉低）。
- （已移除应用） / （已移除应用） / （已移除应用） 补 forcedTabs（4/3/3），探不到时格数不乱。
- **根跳过 bug（番茄/联通/电信底色老样子的真因）**：三家的内容扫描都是
  `stack.add(root)` 后先判 `v == root` 就跳过，root 的子节点永远没入栈，
  整趟扫描只看了 root 一个节点——诊断全零、修复从没触发过。改：先入栈
  子节点再跳过 root 本身；联通/电信同步改广度优先 + 预算 5000。

### 怎么验证

- （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用）：
  主页 Dock 显示、原生栏不露、点格子能切页、高亮跟手；
  进二级页（播放页/详情/设置）Dock 收起，返回恢复。
- 日志看「已移除机制首次校准」或「未校准·启动Activity保持显示」诊断行。

## 0.2.9（2026-12-15）按真机日志修：四家底色 + 已移除机制探测

### 改了什么

真机日志（aurora-log-1215-0906）定位：

- **阿里云盘**：改锚已生效（候选 5、改锚 4），但平台「铺底会把顶部控件挤走，
  已还原高度」把补好的高度还原了，文件/我的页底色回来。改：阿里云盘豁免
  锚点校验；改锚后沿祖先链把停在底栏带上方的整宽容器逐层扩到屏底。
- **番茄小说**：诊断 pager已撑=0、页根候选=0——深度优先 1200 预算在 Compose
  大树里没走到 pager 就耗尽；平台只把内容铺到 2620（屏底 2772），带内 152px
  仍是底色。改：广度优先 + 预算 5000；扩页根时祖先链同步补高到屏底。
- **（已移除应用）**：语义行始终探不到 + 自愈看门狗把收起的 Dock 反复放回（闪）。
  改：行过滤改按底边聚类取最大簇（带内混进低底边按钮不再全灭）；看门狗对
  已移除机制认「语义行不在」为成立原因，不再强行放回；探测失败记诊断计数。
- 联通/电信本轮日志未覆盖（未打开），0.2.8 的诊断行已在，下轮日志可见。

### 怎么验证

- 阿里云盘：首页/文件/我的三页底栏带都透出列表行。
- 番茄小说：书城/书架/消息/我的底栏带透出内容（诊断 pager已撑≥1）。
- （已移除应用）：Dock 稳定显示不闪（或诊断行给出探不到的原因计数）。
- 联通/电信：打开后看诊断行（候选/已扩/底边差）。

## 0.2.8（2026-12-15）已移除机制修：原生栏露出 + 显隐闪烁

### 改了什么

真机反馈：新加的 Compose 宿主原生底栏还在、Dock 一下出现一下消失。核对代码后三处根因：

- **原生栏露出**：已移除机制玻璃沿用了「76dp×格数居中胶囊」版式，原生 Compose 底栏
  压不掉 alpha，胶囊两边和底边（导航栏 inset 带）整条露出。改：已移除机制玻璃整宽 +
  全高盖满底栏带（替身带下沿延到物理屏底、顶边上探 4dp），格子整宽均分。
- **混合宿主误判**：（已移除应用） 等 RN/原生混合宿主的底栏其实是 View，却被 needsVirtual
  直接送进已移除机制路径（从不遮罩）。改：已移除机制先认真实 View 底栏，认到就走正常接管；
  已移除机制运行中语义行持续探不到而真实底栏冒出来时，自动切换接管；已移除机制路径每 2 秒
  顺手遮罩带内真实底栏作双保险。
- **显隐闪烁**：语义探测 800ms 一次、连续 2 次探空就收起，滚动/动画/输入法期间
  语义树间歇探空 → Dock 反复出现消失。改：400ms 一探、连续 5 次（约 2 秒）才收起。
- **四家底色二轮补强 + 诊断日志**（0.2.7 的四家修复真机未生效，且日志开关默认关、
  无从定位）：阿里云盘改锚扫描从「底栏父/祖父层」扩到全树；番茄新增撑 pager 本体
  （页根高度会被 pager 量测吃掉）；联通/电信内容根判据放宽（宽 80%、高 25%、容差 32dp）。
  四家都加诊断日志：候选数、已改数、最近底边差、扫描节点数，命中未命中都记。
  设置页日志弹窗新增「复制」按钮，可直接粘贴发送。

### 怎么验证

- （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用）：原生底栏带整条被玻璃盖住（两边和最底下都不露原生色带）。
- 滚动列表、切 tab、弹出输入法时 Dock 不闪；进二级页 Dock 收起、返回展开。
- （已移除应用）：若底栏是 View 形态，应走正常接管（原生栏被遮罩、内容铺底）。

## 0.2.7（2026-12-15）残留问题清仓：四家底色 + 抖音对齐原版

### 改了什么

- LSPosed 模块介绍精简为一句「用液态玻璃 Dock 替换应用的原生底栏」。
- 设置页「检测更新」改为「版本信息」：仓库私有后发行页不可达，
  改为离线弹窗显示版本 / 版本号 / 支持应用数量，不联网、不跳转。
- **阿里云盘底色**：根因是列表子项被 ConstraintLayout 的 bottom 约束钉在
  底栏上沿，容器补高了列表也不进底栏带。新增 `AliyunChrome` 把该子项的
  bottom 锚点改到父容器底边（反射改约束，失败退回负边距）；平台
  `growContentToBottom` 的可补判据纳入 0dp 子项。
- **番茄小说底色**：非赚钱页是 Compose 自绘底色（无 drawable，清扫结构性盲视），
  且 Compose 内部按 navigationBars insets 留底部 padding。`FanqieChrome` 重写：
  给 content 装 insets 监听归零导航栏下 inset（短剧页除外），页根改多根管理
  （切页重找、padding 无条件归零），不再只认第一个页根。
- **联通 / 电信底色「去掉又恢复」**：铺底的顶部锚点校验被首页轮播误触发
  （每轮还原 + 三振黑名单 15 秒）。新增 `growAnchorExempt` 能力位豁免这两家；
  平台 `reapplyContentPull` 补齐 padding 与补高高度的重写；
  `pullTargetsAlive` 改逐项剔除离树条目（不再全有全无整表还原）；
  两家各加布局监听，宿主重设布局的同一帧把铺底写回去。
- **抖音对齐 LiquidTab 原版**：
  - 视频采样移植 SurfaceControl 层捕获通道（`DouyinSampler`，探针轮转 +
    holder 回调重置 + PixelCopy/TextureView 降级），解决「有的画面获取不到」；
  - 不再整页关背景：首页各频道（商城 / 团购 / 直播 / 精选 / 经验）恢复采样，
    只有商城页停视频采样（照原版 `blocksBackdropSampling`）；
  - 显隐改帧级：preDraw 泵每帧复核原生行挂载/尺寸/祖先可见性并复压 chrome，
    不再 200ms 轮询 + 两轮确认，进出直播间不再慢半拍；
  - 新增收起动画（原版场景动画参数：缩到 1/3 宽、0.72 高、下沉、300ms，
    展开 overshoot + settle），翻视频时收成紧凑态、停稳展开。
- README 重写：结构收紧，补工作原理与日志反馈说明，构建/发版描述与 CI 现状对齐。
- **新增 7 家 Compose 宿主（共 25 家）**：（已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） /
  （已移除应用） / （已移除应用） / （已移除应用）。已移除机制照 LiquidTab 的 Compose 模式重做：
  无障碍语义树读每格矩形、文案、选中态（语义反射兜底）；玻璃自绘图标与标签
  （不再把原生底栏像素当背景采样，「盖一层玻璃」作废）；取景上移一个底栏高；
  navigationBars insets 归零让内容铺到玻璃下；点击走无障碍 ACTION_CLICK
  （合成触摸兜底）；显隐看语义底栏行是否还在（二级页/播放页自动收）。
  （已移除应用） 迷你播放器条在底栏上方、（已移除应用） 发帖按钮在带外，玻璃只占底栏带不重叠。
  已移除的几家各自独立分类（apps/（已移除）、apps/（已移除）、apps/（已移除）、apps/（已移除）、
  apps/（已移除）、apps/（已移除）、apps/（已移除）），作用域/manifest/README 全同步。

### 怎么验证

- 阿里云盘：文件列表滚到底，底栏带内应透出文件行而非纯色。
- 番茄小说：书城 / 书架 / 赚钱 / 消息 / 我的逐页看底栏带，短剧页视频控件不贴底。
- 联通 / 电信：切 tab 多次 + 静置 20 秒，底色不再回闪。
- 抖音：首页各频道玻璃里有真实画面；直播预览与视频同层无分层；
  翻视频时 Dock 收成紧凑态、停稳展开；进直播间 Dock 立刻收起、返回立刻展开。
- （已移除应用） / （已移除应用）：玻璃里是自绘图标+标签（非原生糊影），选中态跟随宿主切页；
  （已移除应用） 迷你播放器条不被玻璃盖住；（已移除应用） 发帖按钮可点；进二级页 Dock 收起。
- （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用） / （已移除应用）：底栏换成玻璃 Dock，
  点击切页正常；没有底栏的页面（对话页等）Dock 不出现。
- 设置页「版本信息」显示 0.2.7 / 207 / 25 个；LSPosed 里模块介绍为一句话。

## 0.2.6（2026-12-15）分类收尾补丁：最后三处尾巴搬完

### 改了什么

- `TiebaPublish`（贴吧发布键实验开关 hook）从平台层搬进 `apps/tieba/`，
  入口改走 `installOwnHooks` 分派（`ownHooks` 能力位删除）。
- 设置同步不再直引微信 / QQ 控制器：改走 `applySettings` 分派，
  `Hosts.isWechat` / `isQq` 身份判断删除。
- `Glass.HOST` 微信包名常量删除，WxEntry 改用注册表常量 `Hosts.WX`。
- 至此平台层对各家的引用只剩注册表门面（`Hosts` 常量取自各家 Assets）
  与微信 / QQ 的专用入口壳；全仓审计：包名分支 0、宿主专属方法名 0、
  直引各家 Dock/Chrome 类 0。
- 行为不变：方法体逐字搬运，调用节拍与门控未动。

### 怎么验证

- 全部 Java 源码本地 `javac` 编译通过；搬家方法体与搬家前逐字对比一致
  （仅参数改名）。
- 真机重点：贴吧发布键在右上角、微信/QQ 改设置立刻生效。

## 0.2.5（2026-12-15）图标表搬家收尾：平台层按包名分支 39 → 0

### 改了什么

- `HostIcons` / `NativeAssets` 里最后 39 处按包名的分支全部搬进各家 `Assets`，
  「按 App 分目录」重构到此收尾：平台层现在不认识任何 App 的名字。
  - 自绘图标顺序表（17 家的显式档 + 兜底表）→ `Assets.iconKinds(count)` / `iconKindTable()`，
    平台层只剩「显式档直接取、对不上按比例映射」的通用算法。
  - 内建原生图标资源（8 家的线框/实心 `R.drawable` 数组）与格子数映射（槽位表）
    → `Assets.nativeIconLine()` / `nativeIconFill()` / `nativeIconSlots(count)`，
    平台层只剩渲染、缓存与官方包资源加载。
  - 文字特例 8 处（闲鱼 5、小红书 2、微信 1）改成 8 个能力位
    （`shopIconIsCart`、`cityIconIsPin` 等），仍在通用语义链的原位置判，
    顺序与搬家前一致。
- 形状编号抽成独立的 `IconKind`（编号只增不改，位图缓存按编号下标）。
- 一处刻意的行为收紧：越界下标（`index >= count` 或负数）旧实现显式档直接
  `arr[index]` 会抛异常；现在返回 -1 并落到文字/下标兜底。调用方从不传越界下标，
  正常路径不受影响。
- 陌陌仍没有图标顺序表（保持搬家前的 -1 行为，靠文字语义与下标兜底）：
  补表需要真机抓它的真实标签与顺序，单独做。
- CI 发版说明改从本文件抽（以前从 README 抽，更新日志搬走后 0.2.4 的 Release 说明是空的）；
  升版提交推上 main 后，若该版本还没有 Release，CI 会自动发版，不用再手动打 tag。
- 等价性检查工具留在 `tools/`：`check_icon_equivalence.py`（表级全空间对比）与
  `EquivalenceDump.java`（运行时枚举），以后改图标表先跑一遍。
- 平台层最后一批宿主专属实现也搬回各家（发版前审计补的）：闲鱼的外壳像素压制与
  直发点击（`XianyuChrome`）、YouTube 的评论弹层判据与 Shorts 保留判据
  （`YoutubeChrome`，弹层扫描节拍状态改按 Activity 记账）、拼多多的领券页冻结 /
  让位 / 内容确认 / 大促页 / 每帧清扫等 6 处身份判断改走 Adapter 分派，
  `HostPolicy.isPdd()` 身份位删除；腾讯先锋的让位同样走分派。平台层不再直引
  任何一家的 Dock/Chrome 类，方法体逐字搬运、调用节拍与门控不变。
- 删三处死代码：`hostShowsDockLegacy`（0.1.51 起无调用方的回退参考，git 历史即参考）、
  番茄启动落位整段（0.1.72 已按用户要求停用，`autoLandIndex` 一并删，
  0.2.4 对它的「修复」实际落在死代码上、从未生效）、拼多多三个无引用的死常量。
  三处删除均无行为变化。

### 怎么验证

- 表级枚举（包名 × 格子数 0–7 × 下标 × 100+ 标签语料）与运行时枚举
  （127,009 行）双重对比：与 0.2.4 零真实差异；唯一差异是旧代码会崩溃的
  越界下标现在安全兜底（见上）。
- 全部 Java 源码本地 `javac` 编译通过；Kotlin 侧不引用本次改动的接口。
- 分类审计复跑：平台层包名分支 0、宿主专属方法名 0、直引各家类 0；
  18 家 scope / Manifest / 注册表三处一致。
- 真机验证仍待做：18 家逐家看图标形状与选中态与 0.2.4 一致（预期无任何可见变化）。

## 0.2.4（2026-12-14）修 0.2.3 自查里发现的一处行为不等价

只改一行逻辑，其余不动：

- 番茄启动落位。0.2.3 把它收进 `autoLandIndex` 时，兜底下标被我写成了 **1**，
  而原来「文字读不到时按五格布局兜底」是 **3**（书城 / 短剧 / 赚钱 / **书架** / 我的）。
  也就是说：一旦读不到 tab 文字，0.2.3 会落到第 2 格而不是书架。
  现在 `FanqieAdapter#autoLandIndex()` 返回 3，`maybeFanqieLanding` 也恢复成
  「先按文字找 → 找不到且五格才用 autoLandIndex」，与 0.2.2 完全一致。

另外这一版把 README / NOTICE / REFERENCES 按规范重写了（来源与致谢、许可边界），
补了 `licenses/GPL-3.0.txt`，并清掉了文档里不该出现的本机路径。文档改动不影响 APK 行为。

## 0.2.3（2026-12-14）「按 App 分目录」重构推进：平台层按包名分支清零

用户要求：把上一版留下的未完成项尽量多推进，并且做完自查。

### 进度（结论先行）

| 位置 | 0.2.2 剩余 | 0.2.3 剩余 |
|---|---|---|
| `GlassDockController`（平台主控制器） | 35 处 | **0** |
| `LiquidTabPort`（移植层入口） | 4 处 | **0** |
| `GenericEntry`（LSPosed 入口） | 2 处 | **0** |
| `HostIcons` / `NativeAssets`（图标 / 资产表） | 39 处 | 39 处（下一轮） |

也就是说：**行为分支已经全部收进各家的 `HostAdapter` 能力位，平台层不再认识任何一家是谁**。
剩下的是两张「包名 → 图标/资产对象」的查表，属于数据而不是分支逻辑，下一轮搬进
`apps/<app>/<App>Assets` 里收尾。

### 本轮新收的能力位（15 个，都只落在各自 Adapter）

`tapRealCellOnly`（闲鱼/番茄：只点真实控件一次）·
`looseGrow`（番茄：铺底判据放宽 + 顶部锚点位移放行）·
`keepsIconFill` / `brandAccentFirst`（贴吧：实心态保留紫、强调色直接用品牌紫）·
`popupSlot`（小红书 / YouTube / 闲鱼 / 拼多多：中间那颗是弹出型）·
`slowPushConfirm`（YouTube：返回键一闪而过要多验一轮）·
`contentSwapCollapses`（YouTube：频道页 / 别人主页压住 Dock）·
`selectionSelfDrawn`（闲鱼/番茄：`isSelected` 读不出来也不能放弃补点）·
`leftSheetHides`（小红书：左上角抽屉）·
`hasDramaPage` / `autoLandIndex`（番茄：短剧页不让位、启动落到书架）·
`directTapCell` / `shellChromeAlpha` / `keepsPlusName`（闲鱼）·
`separateBandPath`（腾讯先锋：底栏带走自己的流程）·
`keepsBarPadding`（淘宝 / 拼多多 / 闲鱼 / YouTube）·
`layoutSensitive`（拼多多：不走回收占位 / 扫底栏带）·
`ownHooks`（贴吧：自己的发布键 hook）·
`liquidTabPort`（抖音：把胶囊高度喂给移植层控制器）

### 顺手清掉的三处死代码（都不改行为）

1. `adjustTaobaoCart` / `restoreTaobaoCart` + 两个静态表（3.9KB）：0.1.76 起调用点已经注释掉，
   结算栏只由移植层写；`teardown` 里还留着一次 `restoreTaobaoCart()` 调用 —— 函数定义一删就是
   编译错误，本轮把这处调用也一起去掉。
2. 二级页文字判据里那条「YouTube 认订阅」：外层已经排除了 YouTube，永远进不去。
3. 两个 legacy 流程里的「YouTube 不动」：YT 的 `legacyLayout` 是 false，根本到不了那里。

### 自查（编译前手动过的）

- 全量扫 `apps/**` 有没有重复方法定义 → 抓到 1 处：`XianyuAdapter` 里
  `centerPlusAlways()` 被我新加了一条、跟原来的 `XianyuPages.centerPlusAlways()` 冲突。
  已改成把值写回 `XianyuPages`（true），Adapter 只留一条转发。
- 删死代码后全量搜引用：`restoreTaobaoCart` 只剩 teardown 那一处，已处理；`TAOBAO_CART_*` 无引用。
- 括号平衡：`GlassDockController` 的 `(` 比 `)` 多 1，这是**改之前就有的**（在一段注释/字符串里），
  和本轮改动无关（对 HEAD 版本比过，数值一样）。
- 所有新能力位都在 `Hosts` 里有同签名包装，`Hosts.XXX(pkg)` 全量可解析。

### 核对
断言：`versionCode 203 / versionName 0.2.3`、签名与前几版同一把、包内含新逻辑。
没有真机，实际观感要装机看。

## 0.2.2（2026-12-14）抖音黑屏 + 让位自抵消 + 五家底色

用户 3 条：①按上一版的代码分类查未完成项并继续；②番茄 / 腾讯先锋 / 联通 / 电信 /
阿里云盘底色；③抖音黑屏（有声音、几个界面全黑），要和 LiquidTab 一模一样。

### ① 抖音黑屏 —— 根因在**调用侧**，不在移植的那三份文件

`DouyinPageController` / `DouyinControlMarginGuard` / `DouyinFeedCornerMasks` 三份
跟 `big-dictator/LiquidTab` 逐字节 `diff` 一致（本轮又核了一遍，没漂）。

问题出在 `DouyinBridge.apply` 把**外层容器**（`MainBottomTabContainer`）交给了
`suppressNativeBottomChrome`。上游传给这个函数的是它自己 `findNavigation` 找出来的
**五格行**（`resourceEntryName == "root_view"`、5 个可点子 View、宽 ≥ 90% 根宽），
它的祖先链只有两层 chrome。我们传外层容器，同一个函数往上走两层就已经到「装整页」的
那层了 —— 里面宽 ≥ 80% 底栏、高 ≥ 80% 底栏的兄弟正是整块内容区，`alpha = 0f` 一压：
**声音照放、界面全黑**，跟用户描述完全对上。

- 新增 `findNavigationRow()`：照上游判据先找 `root_view`，找不到用纯结构兜底
  （5 个可点子 View + 宽 ≥ 90% 底栏宽）；**都找不到就一个 alpha 都不碰**。
- `suppressNativeBottomChrome` 加一道硬闸：**页面级（高 > 4× 底栏高）的层永远不压 alpha**。
  上层结构再怎么变，也不会再出现「整页黑」。
- 清除线口径 0.2.1 已经是胶囊高度（= 上游 `glassHostHeightPx`），本轮未动。

### ② 五家底色 —— 让位被自己每轮还原掉

日志（`aurora-log-1214-1033.txt`，阿里云盘 10:25:49~10:25:52）是决定性证据：

```
10:25:49 内容铺到底栏下面（负底边距 163px，第 2 层）
10:25:49 内容让位已生效
10:25:50 内容铺到底栏下面（负底边距 163px，第 2 层）   ← 又铺一次
10:25:52 这一页反复重建内容层，暂停铺底 8 秒（避免页面闪）
```

`takeOverBand` 每轮先 `restoreLayoutPulls(h)` 再让位：**一还原就把刚铺的
bottomMargin + contentPulled 一起清掉**，于是「铺 → 还原 → 再铺」自激三轮，
触发 8 秒冷却 —— 底栏那一带又只剩宿主底色。从 0.1.30 报到现在的「改不掉」，
一半是它。

- 允许让位的宿主（`noContentPull == false`）**不再每轮还原**；只有「只做透明」的宿主才还原。
- 跨轮保留的前提是「盯住的那几层还在树上」：新增 `pullTargetsAlive()`，
  宿主换页把内容层换掉时清掉旧边距重新找，不会把边距挂在已离树的 View 上。
- 五家新增能力位 `HostAdapter#bandFill`（番茄 / 腾讯先锋 / 联通 / 电信 / 阿里云盘）：
  它们的底栏是自绘 / Compose / 整屏 ConstraintLayout，**没有背景可摘**；内容容器高度
  又是宿主写死的「屏高 − 底栏高」，铺不上时那一带一个像素都没有。打开这一位之后
  平台层调 `growContentToBottom(h)` 把这个死高度**按几何补回屏底**
  （只改 `LayoutParams.height`，原值记进 `growSaved`，换页 / 拆 Dock 原样还原，
  改完 140ms 校验顶部锚点有没有被挤走）。

### ③ 上一版留下的未完成项（按分类过了一遍）

- 平台层还有 **35 处按宿主的 `Hosts.XX` 分支**（闲鱼 14 / 番茄 10 / YouTube 8 / 贴吧 3），
  全是点击派发、翻页兜底、页面判据这类**有状态**的逻辑，需要逐条设计能力位 ——
  这部分本轮没动（改了没有真机验证就是回归风险），下一轮继续。
- 快手没有 `applyChrome` 是**正确的**：0.1.155 的旧分派表里也没有 KS，它本来就不吃页面规则，
  不是 0.2.1 说的「漏派」。这条核对结论记在这里，免得下次又被当成 bug 改一遍。

### 核对
本地 JDK 的系统 `java.security` 悬空（`/etc/java-17-openjdk` 不存在），`gradle` 起不来，
所以本轮编译与出包走 GitHub Actions（CI 环境 JDK 21 + Gradle 9.7.1）。
断言：`versionCode 202 / versionName 0.2.2`、签名与前几版同一把、包内含新逻辑。
没有真机，黑屏 / 底色 / 闪烁的实际观感要装机看。

## 0.2.1（2026-12-14）重构收尾 + 五家底色 + 抖音对齐原版

用户 3 条：①按上一版（0.2.0）的代码分类查未完成项并继续；②番茄 / 腾讯先锋 / 联通 /
电信 / 阿里云盘底色；③抖音黑屏，且要和 LiquidTab 一模一样。

### ① 0.2.0「按 App 分目录」没收尾的地方（已补）

1. **页面规则是按「日志短名」分派的**，两处直接错：
   联通短名是 `LT`、switch 里写的是 `UNICOM`（那条永远进不去）；
   快手 `KS` 根本没写进 switch（掉到 default）。现在改成每家自己实现
   `HostAdapter#applyChrome`，平台层只问一句，不再认识任何一家的短名 / 类名。
   同时给 9 家（小红书 / 贴吧 / 阿里云盘 / 联通 / 电信 / 陌陌 / 京东 / 得物 / 腾讯先锋）
   显式接上通用页面规则 —— 它们的 `hasLiquidTabRules` 是 false，走默认实现会漏掉（会回归）。
2. **平台层还留着 38 处 `Hosts.XX.equals(pkg)`**（「平台层去掉所有按包名分支」没做完）。
   这一版把 6 处纯开关型的收成能力位：`frameEnforce` / `skipStructuralChrome` /
   `plusSquareGlyph` / `fourTabsWithoutPlus` / `dumpsBand`。**还剩 32 处**（闲鱼 14、
   番茄 10、YouTube 7、小红书 2、贴吧 2、淘宝 1、腾讯先锋 1、抖音 1），
   全是点击派发 / 翻页兜底 / 页面判据这类有状态的逻辑，需要逐条设计能力位，下一轮继续。
3. 注释里还写着 `hosts/<app>/<App>Profile.java`（旧路径旧类名），全改成 `apps/<app>/<App>Adapter.java`。

### ② 五家底色

这五家从 0.1.73 起就被一刀切成「页面零改动（noContentPull=true）」，只能靠摘背景去底色；
可它们的底栏是自绘 / Compose / 整屏 ConstraintLayout 画的，**没有背景可摘** —— 所以
从 0.1.30 报到现在的「底色一直没去掉」一直在原地打转。

现在改成和已经修好的小红书 / 闲鱼 / 贴吧 / 淘宝同一条路：**给内容让位**，
玻璃背后有真像素。

- 番茄 / 腾讯先锋 / 阿里云盘 / 联通 / 电信：`noContentPull` 改 false（只动这五家）。
- **关键一步**：0.1.73 撤掉让位之后，`takeOverBand` 的通用分支只剩「把改过的布局还回去」，
  挂着 `noContentPull=false` 也走不到铺底那一行（那四个宿主的 `legacyLayout` 都是 false）。
  所以这一版把让位接回通用分支（只对 `noContentPull=false` 的宿主）：
  底栏尺寸 / 位置 / 点击一个字节不动，只给内容一个负 bottomMargin，再加一次 bleedContent
  （两秒节流）和 navStripPerPage。
- 阿里云盘另加一条：它的窗口比屏幕短 85px（底栏底 2687 / 屏 2772），那一截里宿主
  **一个像素都不画**，摘谁都没用。现在把 content 的「导航栏下内边距」归零
  （`HostAdapter#zeroNavInset`，只有它开），宿主自己把内容铺到屏底。
  这条以前在 `GenericChrome` 里写好了但没接上 —— 也是 0.2.0 留下的半截活。

### ③ 抖音

1. **黑屏的闸**：用户从 0.1.52 起就要求「抖音只替换 dock，别的全交官方」，但我们的
   清扫一直在动它的页面树（日志里「底栏底色摘掉 MultiSegmentMaskView」「压掉
   FlareUIHostView」「底栏伴生层压掉 FpsControlFrameLayout」都在视频区那一带）。
   新增 `HostAdapter#onlyOwnBar`（只有抖音开），闸放在两个清扫总入口
   （`maskBgOnly` / `maskOnce`）：目标不在底栏子树里就直接返回，页面一个节点都不碰。
2. **清除线口径对回上游**：上游传的是 `glassHostHeightPx` = **胶囊自己的高度**；
   我们 0.1.77 折算成「窗口底 − 玻璃上沿」，那个数里含着底部留白 + 系统导航栏
   （日志里 299px，胶囊实际 208px），控件被多抬了近 100px。
   现在 `DouyinBridge` 直接收胶囊高度，和上游一个语义。
3. 抓不到视频帧（日志「抓视频画面失败 code=1」）时不再把那张发暗的整屏图喂给玻璃 ——
   一有视频层但没有可用帧，就只用玻璃材质（`Backdrop#videoOnlyWithoutFrame`）。

### 核对

本地 Gradle 9.7.1 + JDK17 + SDK 37 从零 `assembleRelease` 通过（1m44s）；
aapt2 验 `com.aurora.dock / 201 / 0.2.1`；apksigner 验签名 34d880…E37D（同一把，可覆盖）；
包内 `META-INF/xposed/module.prop` = 0.2.1/201、`scope.list` 18 家齐。
没有真机，让位 / 归零的实际观感要装机看。

## 0.2.0（2026-12-13）代码按 App 分目录 + 回归修复

结构：`apps/<app>/{Assets,Pages,Sweep,Adapter}.java`，平台层只问 `HostAdapter`，
`HostPolicies` 不再自己存表（拼多多的脾气搬进 `apps/pdd/PddPolicy.java`），
`HostChrome` 只按包名分派一行。

核对方式：把 0.1.155 的 `Hosts.java` 单独编译成对照程序，逐家逐项比 44 个开关，
差异清零后才收工。修掉的回归：

- 阿里云盘 / 番茄 / 联通 / 电信：`zeroBarHeight` 与 `noContentPull` 被写反（底色去不掉的根）；
- 腾讯先锋：多开 `stripGuard`（0.1.155 没有，会把自绘底栏刷回来）；
- 十家丢了 `accent`（长按高亮退默认色）；淘宝丢了 `selfDrawn`；YouTube 丢了 `hasLiquidTabRules`；
- `xposedscope` 漏了 `com.immomo.momo`。

陌陌（9.23.7）接入；联通 / 电信日志走 `DockPrefs.moduleLogEnabled()`（跨进程读模块设置）。

验证：本地 Gradle 9.6.1 从零构建通过；aapt2 验 `com.aurora.dock / 200 / 0.2.0`；
apksigner 验签名同一把；包内 18 家 adapter 类逐个确认在 dex 里；scope.list / module.prop 解包核对。

## 历史

## 本轮（0.1.58）改了什么

用户 7 条 + 一份日志（`aurora-log-1212-0404`）。微信 / QQ、玻璃参数、图标、圆角、模糊、
设置页、作用域清单、其它宿主一行没动。

1. **底栏底色（番茄 / 闲鱼 / 拼多多 / 阿里云盘 / 抖音消息页）—— 换打法了。**
   日志把根因说清楚了：我们确实摘过（`底栏底色摘掉 … View 1280x143`），但**宿主过一两秒
   就把那一层重新 new 一个**（新实例不在 `SelfMask` 的登记表里），而清扫是 600ms / 1.8s
   一轮，永远慢半拍 —— 所以「摘了又回来」。
   新增 `SelfMask.stripGuard()`，挂在已有的 onPreDraw 上，**每个绘制帧**按几何认一遍：
   整宽（>= 屏宽 85%）+ 很薄（<= 底栏高 1.4 倍）+ 落在底栏这一带 + 叶子层（无子 View，
   或空容器）+ 自带背景 / 前景 → 当场摘掉并登记。新实例第一帧就被摘，不再有「回来」。
   只摘背景 drawable，不动 alpha、不动子 View、不改布局；视频 / 列表 / 滚动 / 输入 / ImageView
   一律跳过；只沿「压到底栏这一带」的分支往下走，每帧只碰几十个节点。
   覆盖名单 `Hosts.stripGuard()`：番茄 / 闲鱼 / 拼多多 / 阿里云盘 / 快手 / 抖音（抖音只在她
   点名的「消息」那一格跑，首页 / 朋友是视频流，一个节点都不碰）。
2. **拼多多三个 tab 的底色**：`minimalSweep` 那条「底栏以外一个层都不碰」把叶子层也挡住了。
   现在补了一刀 `killBandLeaves`（只碰叶子：没有子 View、整宽、很薄、自己带 ColorDrawable，
   不重排页面 —— 「一直闪」是改布局造成的，不是这一刀）。领券页仍整页冻结，一次都不碰。
3. **多多视频点进去就收起 Dock**（用户第 3 条）：0.1.57 把它从 `hidesInVideo` 拿掉了，
   现在放回来，`videoTabIndex(PDD) = 1`（名字读得到时仍以「多多视频」为准）。
   恢复走的就是「回到别的 tab → 不在视频格 → 显示」，和用户说的一致。
4. **快手右边那颗＋太大**：按钮（那颗圆）尺寸按原生底栏等高算，没动；大的是里面那道笔画。
   加号从 0.46 倍直径 / 0.115 粗收到 0.34 / 0.095，圆和位置一个像素没动
   （抖音走的是相机图标那条分支，完全不受影响）。
5. **抖音消息页底色**：抖音整体仍按 0.1.52 那条「只替换 dock、其它交官方」执行
   （`maskBandLayers` / `purgeBandCompanions` 对它仍然整段跳过），只有新的逐帧守卫在她
   点名的「消息」那一格生效。

## 本轮没有动的地方（用户第 7 条）

微信 / QQ 的全部逻辑、玻璃参数、图标、圆角、模糊、折射、设置页、作用域清单（14 家）、
其它宿主（YouTube / 小红书 / 淘宝 / 得物 / 贴吧 / IG / 腾讯先锋）一行没改。

## 历史版本
**0.1.57（versionCode 57）**，包名 `com.aurora.dock`，签名 34D880…E37D（同一把，可直接覆盖安装）。

## 历史（0.1.57）改了什么

用户 7 条 + 一份日志（`aurora-log-1212-0333`）。玻璃参数、图标、圆角、设置页、其它宿主一行没动。

1. **闲鱼 / 番茄切 tab 还是没反应**（第五次报）——这次找到真根因了：
   `unzeroForTap` 里算还原高度是 `barOrigLpHeight != MIN ? barOrigLpHeight : barOrigH`，
   而这两家宿主给底栏写的 `LayoutParams.height` 是 MATCH_PARENT(-1)，归零那一刻记进去的就是 -1，
   于是 `want <= 0` → **直接 return false**。调用方 `tapTabRobust` 见 `ok == false` 也直接 return
   —— 这一下点击就凭空消失了：不还原高度、格子量出来 0、触摸落到视图外、日志一个字都没有。
   现在：高度依次退回「归零前真实高度」「当前高度」；还原失败也不再吞掉这一下，
   走 `tapNoLayout`（格子 performClick + 直接翻 ViewPager2）；三条路都试过还没切过去，
   第三轮也走 `pagerJump`。每次点格子都会打一行日志（还原成功/失败 + 当前高度）。
2. **番茄短剧页不下沉**：短剧是一整屏竖版视频，那一页不再跑铺底/让位/负边距，
   之前铺过的全部还回去，只保留「底栏归零」；离开短剧页自动恢复原流程。
   判据：选中格名字含「短剧」，读不到名字就看整屏视频表面。
3. **拼多多底色**：0.1.56 是全局只铺一次，换页之后宿主重建内容层就再没人管了。
   现在按「这一页的内容容器实例」记账：换页铺一次，同一页一个像素不动（1.2 秒内不重复）。
4. **多多视频 Dock 一直收着**：拼多多的原生底栏被压得只剩玻璃，Dock 一收就没有任何出口。
   这一家退出「视频格自动收起」，淘宝照旧。
5. **抖音 / 拼多多 / 阿里云盘的导航栏那一条**：新增 `navStripPerPage` ——
   只处理「底栏底边 → 屏底」这一小条（<=140dp）：把完全落在这条里的整宽层摘掉背景（可还原），
   每页打一次这一条的层级（类名/尺寸/背景类型），并把内容按页补铺一次。
   抖音 / 拼多多那条「导航栏透明」的轻量路径补上 `LAYOUT_STABLE | LAYOUT_HIDE_NAVIGATION`
   （只设一次，记原值，收起时还回去）——以前光设颜色、窗口没允许画到系统栏下面，所以永远透不过去。
6. **小红书「我」点左上角菜单 Dock 不收**：左侧抽屉判据用的是底栏实时矩形，可小红书底栏被归零了，
   矩形贴在屏幕最上面，「有没有盖住底栏」永远判不成立。现在用归零前记下的底边还原出原矩形再判。

## 历史版本
**0.1.56（versionCode 56）**，包名 `com.aurora.dock`，签名 34D880…E37D（同一把，可直接覆盖安装）。

## 本轮（0.1.56）改了什么

用户 6 条 + 一份日志（`aurora-log-1212-0307`）。玻璃参数、图标、圆角、模糊、折射、设置页、显隐判据一行没动。

1. **闲鱼 / 番茄切 tab 没反应**（第四次报）：日志里闲鱼底栏是 `MainNavigateTabIndicator`（自绘），
   装页面的却是 `MainNavigateTabViewPager`（ViewPager2）。触摸派给底栏容器后宿主有时不接手，
   页面一个都不动。现在两条路一起走：① `tapRatio` 分帧派发后补一次 `tab.performClick()`；
   ② 第一下没切成，第二下直接找分页容器 `setCurrentItem`（`pagerJump`，反射调用，
   中间那颗「卖闲置 / 发布」不参与翻页，右侧格子下标自动减一）。找不到分页容器就退回拍底栏坐标。
2. **小红书顶部小控件**：0.1.55 那条 `fullScreenTop` 排他判据删掉了 —— 它没生效
   （`getSystemWindowInsetTop` 在 edge-to-edge 宿主上常常返回 0，而那个容器的 top 是状态栏高度，
   条件永远不成立），副作用是把该铺的一处漏掉，所以「顶部没变好、底色倒回来了」。
   现在换成**改完校验**：照常补高度（底色保持 0.1.54 的状态），补完 140ms 后比一次顶部锚点位置，
   真被挤走了就还原高度、把这个容器拉进 `growTopBad` 永久跳过。
3. **拼多多**：0.1.52 为了不闪把整条让位关掉了，底色就回来了。现在改成**只铺一次**
   （`pddPulledOnce`）：铺成之后宿主写回也不再改 —— 反复改布局才是「一直闪」的来源。
   另外退出 `applyNavBar` 的跳过名单，只做导航栏透明（见第 5 条）。
4. **阿里云盘那一小条**：它底栏没贴到物理屏底（日志 2687 / 屏 2772，差 85px），
   那一截没有任何页面像素，内容铺到屏底也没用。现在 `pullStripUnder` 支持「底栏已被归零」
   （用 `barZeroBottom` 还原底栏原矩形），对这条带只补一次（`stripPulled`）。
5. **抖音 / 拼多多导航栏**：`applyNavBarLight` —— 只做三件不改布局的事（导航栏色透明、
   分隔线透明、关掉系统对比度保护）+ 补 `FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS`，
   **完全不碰 systemUiVisibility**。页面不下沉、不重排。

## 本轮（0.1.55）改了什么

用户 5 条 + 一份日志（`aurora-log-1212-0228`）。玻璃参数、图标、圆角、模糊、折射一行没动。

1. **闲鱼 / 番茄点 tab 没反应**（连报三版）：日志里这两家底栏都是自绘的
   （闲鱼 `MainNavigateTabIndicator`），格子那层不接点击，真正处理触摸的是底栏容器。
   以前第一下把 DOWN/UP 派给「格子」，而且 `tapRatio` 把 DOWN 和 UP 放在同一帧里发 ——
   自绘底栏按真实帧算位移，直接当无效触摸丢掉，不报错也不切页。现在：
   `tapRatio` 改成真的分帧（DOWN → 70ms → UP，时间戳取真实时间）；
   这四家第一下直接按等分坐标派给底栏容器；选中态读不出来（cur=-1，自绘底栏常态）
   也继续补点，不再第一下没中就彻底放弃。
2. **阿里云盘底色**：两处。① `growContentToBottom` 的「短了一截」判据以前只按底栏高算，
   可阿里云盘底栏下面还有 85px 系统导航栏 —— 永远差一点点，于是**一次都没铺过**；
   现在把 `rootWindowInsets` 的真实导航栏高度算进去。② 新增 `muteBarWrappers()`：
   底栏外面那层「整宽 + 只有底栏高 + 里面只装底栏」的纯包装容器，底色画在它身上，
   摘背景会被宿主每帧写回来（看着闪），改成压 alpha（宿主管不到），拆 Dock 时还原。
3. **小红书首页顶部那排小控件挤到最上面**：根因是 0.1.54 放宽的
   「MATCH_PARENT 容器也补显式高度」—— 小红书首页那个从 top≈0 开始、height=-1 的整页容器
   被写成死高度，它内部按父高算位置的顶部小控件就全往上挤了。现在这种「贴屏顶 + 几乎整屏」
   的 -1 容器不再改高度（只对小红书收紧，其它宿主不动）。顺带去掉
   `relaxScrollInsets` 里的 `setClipChildren(false)`：放开它等于允许列表把子项画到边界外，
   滚起来会盖到顶部那排控件上（0.1.45 修过祖先层，这一处漏了）。
4. **拼多多**：按用户给的 PddLG 源码（`lengroo/pdd-LiquidGlass`）核了一遍做法 ——
   认主界面按类名、不动窗口与页面、皮肤重绘时重剥背景。0.1.54 已经是这条路线，本轮未改。

## 本轮（0.1.54）改了什么

用户 7 条。核心思路这一轮换了：**不该碰的地方一个字节都不碰**，能靠我们自己的渲染解决的
不往宿主布局里伸手。

1. **拼多多（按 PddLG）**：`applyNavBar` 对它直接 return —— 窗口 / insets / 系统栏一律不动
   （PddLG 的 README：不动窗口与页面）。页面一个节点不碰（`minimalSweep` 早就在），
   底栏之外的清扫一股都不跑；`SelfMask.clearBackground` 改成「已经干净就直接返回」，
   以前每 200ms 无条件 `setBackground(null)` 会 `invalidate + requestLayout`，
   等于一直把宿主那一支标脏重绘 —— 「点我领券一直闪」有很大一部分是它。
2. **抖音（只替换底栏）**：`coversBarHides` 对抖音返回 false（内容本来就铺满全屏，
   几何判据每页都成立）；`maskBandLayers` 整趟跳过（以前会压底栏同一条的兄弟层）；
   `applyNavBar` 跳过（不改系统栏 / 窗口 flag）。现在它只做三件事：认底栏、把底栏自己
   弄透明、把玻璃画上去。
3. **贴吧系统导航栏**：0.1.52 为了「偶尔隐藏状态栏」整段跳过 flag，结果导航栏虽然颜色透明、
   窗口却没有「画在系统栏下面」，系统仍按窗口底色填那一条。现在恢复
   `LAYOUT_STABLE | LAYOUT_HIDE_NAVIGATION`（只 OR、不清位，状态栏 flag 原样保留）。
4. **闲鱼 / 番茄点 tab 没反应**：根因是底栏高度被归零之后格子的宽高一直是 0，
   触摸按「格子中心点」派发，直接落在视图外面。新增 `forceLayoutBar()`：
   点之前**同步** `measure` + `layout` 一次，格子在那一瞬间就有真实坐标，
   派发延迟从 100ms 降到 16ms（不再 4×70ms 轮询等宿主重排）。
5. **小红书中间那颗＋**：固定「圆角方块 + 白色加号」，不再跟抓到的图标走
   （以前抓到图标就画成「圆形 + 图标」，看着是个怪圆点）。渲染层新增 `setPlusSquare`。
6. **四家底色（小红书 / 闲鱼 / 番茄 / 阿里云盘）**：`growContentToBottom` 判据放宽两处 ——
   以前要求「差的正好是一个底栏高度」，这四家常常差的是「底栏 + 系统导航栏」，
   于是**一次都没铺过**；另外 `MATCH_PARENT` 的容器以前整条跳过，现在照样补显式高度。
   叠加第 1 条（不再每轮 `setBackground(null)`）与背景采样 4 帧即上移（以前 10 帧）。
7. 其它没动：玻璃参数、圆角、模糊、折射、图标、点击转发、微信 / YouTube 一律没碰。

## 本轮（0.1.53）改了什么

只修版本元数据，功能和 0.1.52 一致。

- 线上包（v0.1.52-build.105）拆开核对时发现 `META-INF/xposed/module.prop` 还是
  `version=0.1.51 / versionCode=51` —— 0.1.52 漏同步了，LSPosed 模块页会显示错版本。
  已改成 0.1.53 / 53。
- `build.sh` 加了一段：打包前从 `app/build.gradle.kts` 读出版本写回 `module.prop`，
  以后只改 gradle 一处，不再出现「装的版本和显示的版本不一致」。

### 0.1.52 六条的实现位置（本轮逐条在代码里核过，未改）
1. 拼多多：`Hosts.noContentPull` 含 PDD；`stickyDisplay` / `ignoresBarVisibility` 均改回
   false；`hidesInVideo` / `videoTabIndex` 里去掉 PDD；新增 `clearBarHairlines()`（1~8px
   全宽细线，扫描起点扩到同框父容器）。
2. 闲鱼 / 番茄点击：`unzeroForTap` + `tapAfterLayout`（70ms × 4 按真实尺寸派发，
   量不到退 performClick），rezero 延时 1500ms。
3. 闲鱼「卖」：`Hosts.accent` = `#FFB300`，渲染层 inline 格画圆形色块 + 白色图标。
4. 四家底色：`growContentToBottom()`（内容容器补到屏底）+ `restoreZeroBar` 按原值还原。
5. 抖音：`bandHardClear` / `forceBandClear` / `swapsInContent` 等退出；plus 尺寸 = pill
   （不是 0.86），表面 alpha 与胶囊同为 0.22 / 0.14。
6. 贴吧状态栏：`applyNavBar` 对 TIEBA 直接 return（不再改 systemUiVisibility）；
   `maskBgOnly` 最底层加「bottom ≤ 屏高 12% 一律不碰」的闸，所有清扫路径都过。

## 本轮（0.1.52）改了什么

用户 6 条 + 一份日志（`aurora-log-1211-2159`）。

### 0. 日志先说结论
- 抖音 130 条心跳全是「显示=1 原因=底栏没有尺寸」，同时伴随「1280x2 的纯色 View 被摘掉」——
  那一条 2px 全宽层就是用户说的「很长的细线」来源；
- 闲鱼 / 番茄的底栏是「高度归零」状态（日志里 `原生底栏已从布局里拿掉（高度归零 163px）`），
  点击转发按格子中心派发，高度 0 → 点在视图外，这就是「点 tab 没反应」；
- 拼多多在「内容铺到底栏下面（负底边距 276px）」—— PddLG 明确不做这件事；
- 四家日志里都有 `底栏祖先带底色 DecorView 1280x2772`，说明底栏归零后内容容器没跟着变长。

### 1. 拼多多 —— 完整按 PddLG（第 1 条）
`Hosts.noContentPull` 加入 PDD（不让位、不 bleed）；`stickyDisplay` 取消；
`ignoresBarVisibility` 取消（不再忽略底栏可见性）；`hidesInVideo` / `videoTabIndex` 去掉 PDD；
新增 `clearBarHairlines()` 专摘底栏内部 1~8px 的全宽细线。

### 2. 闲鱼点 tab / 番茄点 tab（第 2、4 条）
`unzeroForTap` 加 requestLayout；新增 `tapAfterLayout()`：按真实尺寸派发，
70ms 一次最多 4 次，量不到退 `performClick`。rezero 延时 900 → 1500ms。

### 3. 闲鱼中间「卖」固定黄（第 2 条）
`inlinePlus` 加 XIANYU；控制器不再改它的名字；渲染层 inline 格有图标时画「圆形色块 + 白色图标」。

### 4. 四家底色（第 3 条）
新增 `growContentToBottom()`：把「屏高 − 底栏高」的固定高度容器补到屏底，
`restoreZeroBar` 里按原值还原；重压间隔 2000 → 800ms。

### 5. 抖音（第 5 条）
退出 `bandHardClear` / `forceBandClear` / `swapsInContent` / `backMeansPushed` / `sheetsHide`；
`purgeBandCompanions` 对抖音不跑；`noContentPull` 分支不再 bleedContent；
plus 尺寸 `pill * 0.86` → `pill`；渲染层 plus 表面色与胶囊统一（0.22 / 0.14）。

### 6. 贴吧状态栏（第 6 条）
`applyNavBar` 对 TIEBA 不改 systemUiVisibility；`maskBgOnly` 最底层加「顶部 12% 不碰」保护。

### 没动的
玻璃参数、微信 / QQ、其余宿主识别与显隐、作用域。

### 已知未验证
本地 assembleRelease 通过（Gradle 9.7.1 / JDK 21 / SDK 37），产物待核验；真机表现仍需确认。

## 本轮（0.1.51）改了什么

用户 6 条（闲鱼点 tab 没反应 / 番茄点 tab 卡 / 抖音相机太大+东西被盖住+逻辑太乱 / 四家底色 /
拼多多领券一直闪 / 别动其它）。核心不是打补丁，是**把显隐逻辑砍掉重做**。

### 0. 一句话：显隐交还原生
用户原话：「逻辑简单一点，就是替换 dock，然后其它的全部还是交于原生的逻辑（比如显隐等等等）」。
这句话是对的 —— 前面十几版一直在加判据，判据之间互相打架，用户看到的
「该收不收 / 不该收乱收 / 收放来回抖」全是这么来的。

`hostShowsDockSimple()` 只留三条原生事实：
1. 上面真的压了另一个 Activity（系统栈是准的）；
2. 原生底栏自己不见了 / 不在原位（宿主藏了它、重建了它、挪走了它）；
3. 底栏那一条被一整页盖住（纯几何 5 点采样，拼多多例外）。

**删掉**：内容区换页指纹、顶部返回键 / 订阅 / 作品的识别、视频格判据、底部弹层、
分享面板、弹层记账、左侧抽屉、窗口失焦、显示保持（holdUntil）、抗抖动锁（flapLock）、
「刚摆出来不许收」（showGuard）。旧实现整段留在 `hostShowsDockLegacy()` 里，不再调用。

### 1. 闲鱼点 tab 没反应（第 1 条）
根因是上一版自己埋的：为了让内容铺到屏底，把闲鱼 / 小红书 / 番茄 / 阿里云盘的
底栏 `LayoutParams.height` 改成了 0 —— 格子跟着量成 0 高，而点击转发是按
「格子现在的中心点」派发触摸的，高度 0 直接落在宿主视图外，一下都点不进去。
- 新增 `unzeroForTap()` / `rezeroAfterTap()`：点之前临时还原真实高度，布局落定（90ms）
  再派发，900ms 后归零。只在用户点格子时发生，不会每帧抖布局。

### 2. 番茄点 tab 卡顿（第 2 条）
`maskBandLayers` 以前每 400ms 一轮，一轮里串着十来趟全树遍历（每趟预算 900 节点）。
- 整条降到 600ms 一轮；
- 最贵的那几趟（sweepBand ×3 / sweepAboveBar / sweepNavStrip / sweepBottomStrip /
  killBandLeaves / killBandHard / nukeBottomStrip / maskBarTwins / wipeBand /
  clearBandBgsUnder / sweepBlurEverywhere）单独分频到 **1.8 秒一轮**（`deep` 标志）。
- `purgeBandCompanions` 从每轮改成隔一轮。

### 3. 抖音（第 3 条）
- **相机图标太大**：按钮直径从「等于胶囊高」收到 0.86 倍并垂直居中；线稿比例 0.72 → 0.56。
- **好多东西被盖起来 / 逻辑太乱**：跟第 0 条同源。以前「底栏被整屏盖住 5/5」判出来了，
  却被抗抖动锁拉回显示（日志里就写着「显示=1 原因=底栏被整屏页面盖住（FrameLayout 5/5）」），
  于是玻璃压在权限页、二级页、菜单上面。锁删掉后，判出来就收。

### 4. 阿里云盘 / 番茄 / 小红书底色（第 4 条）—— 换了做法
以前是「把底栏高度归零，等宿主自己重新布局」。宿主很多是按**父容器**的高度布局的：
父容器还占着那一条，内容照样停在上沿。
- 新增 `barParentOf()` / `zeroBarParent()` / `unzeroBarParent()`：只包着这一条底栏的父容器
  （高度和底栏差不多、孩子 ≤4 个）也一起归零，内容才能真正长到屏底。
- 拆层 / 换节点 / 关闭 Dock 时一起还原。
- 明确没做的事：不再拿「上方一行像素往下拉一条」垫假画面（用户 0.1.45 说过那样太假）。

### 5. 拼多多「点我领券」一直闪（第 5 条）—— 这次不动它了
前面十条路（关整页盖住判据、关底栏隐藏判据、关内容换页、显示优先、只做底栏透明、
不让位、节流改 padding、收紧整屏视频、走选中格、连续 4 轮才认没了）都在治「收放判据」，
可闪的源头是：那一页是 RN(Yoga) 渲染，宿主每帧成批重建实例，我们每 600ms 去它的树里
摘一次 / 压一次，它就要重排重绘一次。
- `Hosts.minimalSweep()` 现在**对拼多多返回 true**：整棵页面树一次都不碰，只摘底栏
  自己的背景、把底栏压透明。

### 6. 没动的
玻璃形状 / 模糊 / 折射 / 圆角 / 尺寸 / 手势；微信 Dock、QQ 整条链路；
淘宝 / 得物 / YouTube / 快手的图标逻辑；作用域 14 个照旧。

## 本轮（0.1.50）改了什么

用户 8 条 + 一份日志（`aurora-log-1210-2105`）。只动点名的地方，玻璃几何 / 模糊 / 折射 / 圆角 / 尺寸一律没碰。

### 0. 日志先把两件事钉死了
- 抖音整份日志里只有「收起（内容区换成了新的一页）→ 显隐在抖，5 秒内保持显示 → 恢复 → 收起 → 6 秒内不再收放」这一串。
  也就是说：**它一进聊天就要收，却被自己的抗抖动锁按住不放**。
- 拼多多那一段的心跳一直是 `显示=0 暂停=1 原因=切到了视频那一格`，说明收放判据本身没在闪；
  闪的是我们每轮「刷回就再摘一次」的动作让 RN 页面重绘。

### 1. 抖音（第 1 条）
- **进聊天不收 / 输入框被玻璃压住**：两个根因，一起修。
  ① `contentPageSwapped`（内容区换页）在视频流宿主上永远误报 —— 抖音每一屏都是新的整屏容器，
     指纹一直在变。`Hosts.isVideoHost` 直接不走这条判据。
  ② **抗抖动锁不许压过硬判据**：`hardHide`（聊天输入框 / 整页盖住底栏 / 侧栏抽屉 / 分享面板）
     现在绕过 `holdUntil` 和 `flapLockUntil`。以前「显隐在抖」一锁 5~6 秒，这期间进聊天就是不收。
  ③ 聊天页快判据（`fastChatLayer`）以前只对微信 / QQ 开，抖音 / 快手现在也走 —— 判据本身要求
     「下半屏 EditText + 长得像聊天输入框」，评论区不会命中。
- **右边相机太大 / 与胶囊不等高**：独立那颗＋的边长改成**等于胶囊高度**（以前取 40~56dp 的一个值，
  和 64dp 的胶囊对不上）；相机线稿再按按钮的 72% 画（加号保持原比例）。
- **消息 / 商城 / 团购 / 精选 / 经验底色**：这几页列表内容到原底栏上沿就结束，剩下的是页面底色。
  抖音 / 快手不再按 `videoPage` 跳过，统一走 `bleedContent`（节流 2 秒）：
  只把滚动容器**自己**的 `paddingBottom` 归零 + `clipToPadding` 关掉，
  不动外框高度、不碰视频表面、不套负边距 —— 内容自己画到底栏下面。
- **首页左上角菜单 / 我页右上角菜单不收**：这两块是半屏侧栏，`barCoveredByFullPage` 本来就认
  （宽 ≥50% 屏、高 ≥70% 屏、不在基线上、真的画东西，5 点里命中 ≥4 点），以前是被上面那把抖动锁
  按住了 —— 第 ② 条修完这两处自然恢复。

### 2. 贴吧中间那颗「＋」不是小卖部（第 2 条）
根因不是图标表：贴吧底栏中间那格是宿主自己画的蓝色圆＋（没有文字、没有 contentDescription），
被判成「发布键」→ 文字被改成「＋」、图标跟着画＋，把「小卖部」顶掉了。
- 新增 `Hosts.noCenterPlusSlot()`（只贴吧）：**永远不认中间发布键**，五格就是五个真 tab。
  它那颗浮动＋由 `centerPlusAlways` 单按几何压掉，跟以前一样。
- 文字走 `fixedLabels`（首页 / 进吧 / 小卖部 / 消息 / 我的），图标走 `HostIcons`（房子 / 列表 / 购物袋 / 气泡 / 人像），
  两边现在同源，不会再对不上。

### 3. 小红书 / 闲鱼 / 番茄 / 阿里云盘底色（第 3 条）—— 换了一条完全不同的路
以前试过的：摘底栏背景、摘外层容器、摘同框兄弟、摘底栏带叶子、压 alpha、内容负边距让位、
放开父容器裁剪、每帧拦截重画 —— 全都只是「在一条没有像素的地方做表面文章」。
- 新增 `Hosts.zeroBarHeight()` + `applyZeroBar()`：把原生底栏的 `LayoutParams.height` **直接改成 0**，
  它不再占布局，宿主当作「这一页没有底栏」重新布局，内容区自己长到屏幕最底。
- 玻璃几何用归零前记下的矩形（`barZeroTop/barZeroBottom`）还原 —— 番茄那种「底栏底边离屏底还有 65px」
  的宿主，玻璃位置不会被带跑。
- 宿主换页会把高度写回去：只在「高度不是 0」时重压，且至少隔 2 秒，避免每帧重排。
- 拆层 / 换节点 / 取消设置时都还原（`restoreZeroBar`）。

### 4. 拼多多「点我领券」还闪（第 4 条）
上一版只是「这一页不扫」，但之前扫过的层还挂在 SelfMask 登记表里，`onPreDraw` 每帧继续压 ——
页面被我们每帧改一次，宿主就跟着重绘一次。
- 新增 `restoreCouponPage()`：进这一页就把我们动过的东西**全部还回去**（背景 / alpha / 边距 / 裁剪 / 高度），
  登记表清空，页面回到 100% 原生；之后这一页一次都不碰（`couponFrozen`）。

### 5. 设置页分类折叠记不住（第 5 条）
折叠状态以前是 `remember { mutableStateOf(...) }`，切 tab / 重开设置就归零。
- `DockPrefs` 新增 `KEY_HOSTS_COLLAPSED` + `collapsedCats()` / `setCollapsedCats()`；
- `SettingsModel` / `SettingsState` 接上 `collapsedCats` 与 `setCatCollapsed()`，改一下就落盘。

### 6. 贴吧两套 tab 图标（第 6 条）
ForbidAd4TieBa 本身不提供图标（它的做法是「不动原生图标」），官方包在国内镜像全部拉不到
（返回的是验证页）。所以按贴吧原生底栏的形状**手绘**一套，网格 / 描边和官方一致：
- 交付 `tieba-icons-svg-0.1.50.zip`：首页 / 进吧 / 小卖部 / 消息 / 我的 × 线框 / 实心 = 10 个 SVG，
  24×24、stroke 1.7、实心带白负形，另附 preview.html 与说明。
- **新增「小卖部」购物袋**（以前只有发布＋，没有这一格）。

### 7. apkstart 真机体验（第 7 条）—— 试过了，这条路在我这边走不通
- 你给的两个项目（RoutineMiku / yuchen0x1）本质都是「下发 Android 模拟器运行时 + adb 装 APK」。
- 我这台机器没有 `/dev/kvm`，CPU 已移除机制化扩展也不可用 —— 只能纯软件模拟（TCG），
  Android 起不来，更别说跑抖音 / 微信这种要视频解码、还带反模拟器检测的 App。
- 就算跑起来：LSPosed 需要 root（Magisk/Zygisk），模拟器上装机极折腾；
  ARM-only 的包要靠 native bridge 转译，测出来的表现也不代表你手机。
- 所以这一条改成「日志 + 你的截图」这条路继续走，模块这边尽量把判据写成自解释日志。

### 8. 没动的
微信 / QQ / 淘宝 / 得物 / YouTube / 荣耀系一切的显隐判据；玻璃参数（模糊 / 折射 / 圆角 / 高度 / 留白）；
点击转发；作用域 14 个照旧。

### 已知未验证
没有真机。本轮是本地 `assembleRelease` 通过 + 产物核验（versionCode 50 / 签名 34D880…E37D 与上一版逐字节一致 /
dex 里新代码全在）。底色与显隐的真实表现仍需装上确认，日志里现在会多这几行：
`Dock:原生底栏已从布局里拿掉` / `Dock:拼多多领券页已整页退回原生`。


## 当前版本
**0.1.49（versionCode 49）**，包名 `com.aurora.dock`，签名 34d880…e37d（同一把，可直接覆盖安装）。

## 本轮（0.1.49）改了什么

用户 9 条 + 两条追加（拼多多视频、设置页分类/排序）+ 一份日志（`aurora-log-1210-1649`）。

### 1. 抖音 dock 顺序（第 6 条）
日志里 `Dock:图标 5 格` —— 说明中间那颗发布键**没被认出来**，五格全画了出来；
兜底表是按四格写的，于是第 4 格（消息）拿到了「我」，就是用户说的「消息显示的是我」。
- 抖音 / 快手：中间那格只要不是明确的 tab 词，一律按发布键拆出去（不再只认「空格 / 拍摄」）。
- 抖音 / 快手 / 贴吧：顺序**写死**（`Hosts.fixedLabels`），不再靠读出来的文字兜底。
- 抖音右边那颗独立按钮 = 纯相机线稿、无文字（`setPlusCamera` 已接通）。

### 2. 贴吧（第 1 条）
上一版把贴吧中间那格当发布键拆了 → 一排 4 格 + 右边凭空一颗＋。
用户这版说清楚：「不需要右边那个＋，顺序是 首页 / 进吧 / 小卖部 / 消息 / 我的」。
- 贴吧从 `splitPlus` 里拿掉 → 五格原样画。
- 图标表改成 房子 / 列表（进吧）/ 购物袋（小卖部）/ 气泡（消息）/ 人像（我的）。
- 顺手修了贴吧那条 `Software rendering doesn't support RuntimeShader`：
  画内容树采样时没把自己那颗玻璃层排除，软件画布上 Compose 着色器直接抛异常 →
  玻璃层被拆掉重挂 = 闪一下没了。现在采样排除玻璃层。

### 3. 拼多多的「多多视频」（追加第 2 条）
用户原话：淘宝的视频显隐没问题，要的是多多视频也这样。
根因：拼多多 `stickyDisplay = true`，视频格那条判据对它一次都没跑过。
- 只给拼多多摘掉 sticky 这个闸，判据本身和淘宝完全一致；**淘宝那条一个字没动**。
- 拼多多那一格改成「文字优先」，避免转场时下标读成上一格。

### 4. 拼多多「点我领券」一直闪（第 2 条）—— 一共试过这些
1. 关掉「底栏被整屏页盖住」判据（`coversBarHides`）
2. 关掉「原生底栏被宿主隐藏」判据（`ignoresBarVisibility`）
3. 关掉「内容区换页」判据（`noContentSwap`）
4. 显示优先 `stickyDisplay`：页面级软判据全部不参与
5. 只做底栏自身透明 `minimalSweep`（试过，底色会回来，最终没启用）
6. 不让位 `noContentPull`（会让聊天 / 个人中心的底色回来，最终只留给抖音）
7. 让位动作里改列表 padding 那条 `bleedContent` → 按时间节流
8. 整屏视频判据收紧到「贴顶 + 盖住底栏中心点」+ 连续两轮 + 粘滞
9. 领券页顶部那块自动播放的预览视频：改走「选中格」判断，不再按几何
10. 连续 4 轮（约 800ms）底栏量不到才认「底栏没了」
**这一版：** 领券这一页**一个字节都不碰** —— 跳过所有底色清扫（`onCouponPage`）。
那页是 RN（Yoga）渲染，宿主每帧成批重建实例，我们每 200ms 摘一次底色它就要重绘一次，
这才是闪的源头；不碰它反而彻底不闪。

### 5. 四条底色：闲鱼 / 番茄小说 / 小红书 / 阿里云盘（第 3 条）—— 一共试过这些
1. 摘底栏自身背景 `clearBarSelfBg`
2. 底栏外层容器摘背景 `maskStripAncestors`
3. 和底栏同框的兄弟层 `maskBarTwins`（只在「没让位」分支跑，这四家几乎每页都让位）
4. 底栏带里的叶子纯色层 `killBandLeaves`
5. 胶囊下沿到屏底那一条 `nukeBottomStrip`
6. 底部整宽薄层 `clearBottomBandBgs` / `sweepNavStripUnder` / `clearThinLines`
7. 绘制前拦截 `SelfMask.enforceFrame`（宿主刷回底色也在画之前压住）
8. 「每帧刷回」判定 → 改压 alpha（`SelfMask.reclearBackgrounds`）
9. 内容铺到底栏下面 + 逐层放开父容器裁剪 `unclipUpward`（0.1.48）
**这一版：** 新增 `killBandHard()` —— 只按几何认，不再看类名 / 是不是在列表里：
- 和底栏同框的纯色叶子 → 摘背景；宿主刷回来就压 alpha（一劳永逸）
- 底栏这一带里的普通叶子 → 只摘背景
- 容器 → 只摘背景，子 View 一个不碰
名单写死为用户点名的四家（外加快手首页 / 抖音消息页），其它宿主不受影响。

### 6. 快手（第 7 条）
- 首页底色：同上（进 `bandHardClear`）
- 「精选」图标：上一版画的是放大镜，换回罗盘（和「发现」同一颗），文字语义也补上「精选」

### 7. 小红书图标（第 10 条）
用户重新给了一套 SVG。核对后发现**首页 / 消息 / 我 / ＋ 和仓库里那套是同一条路径**，
真正不一样的是**市集**：仓库里还是两张 PNG（所以怎么调都发虚）。
这一版全部换成矢量，市集那两张 PNG 删掉。

### 8. 设置页（追加要求）
- 宿主按分类归组：社交聊天 / 视频内容 / 购物二手 / 工具其它
- 每个分类上面一条小标题，点一下展开 / 收起（默认展开），右边显示「已开/总数」
- 分类内按拼音首字母排序（A→Z）：
  阿里云盘 → 百度贴吧 → 得物 → 抖音 → 番茄小说 → 快手 → 拼多多 → QQ →
  淘宝 → 腾讯先锋 → 微信 → 小红书 → 闲鱼 → YouTube

### 8.5 抖音评论区输入框（用户追加）
- 评论区展开后底部那条「留下你的精彩评论」原来压在玻璃上。
- 用**同一套**抬法（LiquidTab 的 bottomMargin + requestLayout 守卫）：找输入框所在的
  整宽底部条，抬到「玻璃上沿 − 3dp」，只碰这一条。
- 日志：`Dock:抖音评论区输入框已抬到玻璃上方（下边距 Npx）`。

### 8.6 逐条复核时补的三处
- **闲鱼「卖」**：`isPopupSlot` 那条分支原本排在前面，导致我新加的真点击走不到。
  现在闲鱼 / 番茄的弹出格也在那里走 `tapRealCell`（`post_wrapper` 的 performClick），
  全程只有一次点击。
- **拼多多玻璃高度**：PddTabView 一直铺到物理屏底（276px，含 65px 导航栏带），
  我们按「减掉导航栏」算高度，玻璃只盖到 211px，底下那 65px 露的是它自己的底色。
  这一家改成按整条算，玻璃盖满。
- **番茄页根内边距**：Compose 页面把 insets 落在页根 `paddingBottom` 上，
  光补高度底下还是一条色。现在扩页根时把下内边距也归零，切页还原。

### 9. 没动的
微信 / QQ / 淘宝的显隐判据、玻璃参数（模糊 / 折射 / 圆角 / 尺寸）、点击转发、
图标取图链路（除贴吧顺序 / 快手精选 / 小红书资源）、作用域清单（14 个照旧，静态声明）。

### 已知未验证
没有真机。上面都是静态改 + 编译验签（aapt2 验包名 / 版本、apksigner 验签）+
图标逐个核对路径。底色若还有残留，需要 `Dock:底栏硬扫` / `Dock:底栏带层` 那几行日志。

## 上一版（0.1.47）

## 本轮（0.1.47）改了什么

用户 8 条需求 + 两份日志（`aurora-log-1210-1153` / `aurora-log-1210-1247`）+ 六张画圈截图。
核心是**先止住上一版自己引入的问题**，再修没修完的。

### 0. 先认账：0.1.46 引入的两处新问题
1. **小红书顶栏 / 底栏一片黑** —— 0.1.46 在 `clearBarSelfBg` 里把「比底栏高很多的整宽祖先」
   也压成了透明，小红书那层是 `IndexView 1280x2772`（整页的底），摘掉之后整页只剩窗口底色，
   就是全黑。现已整段撤销：整屏根容器**永远不摘**，只记日志。
   底栏那条色本来就不是它画的（是「和底栏同框的叶子层 / 底栏自己的背景」），
   那两类由 `killBandLeaves` / `clearBottomBandBgs` 处理。
2. **抖音形状变了 + 视频画面被拽长** —— `fanDock(抖音)` 改回 false（不再扇形，
   回到一排玻璃胶囊 + 右边一颗独立＋）；`noContentPull(抖音)` 改为 true，
   并且 `takeOverBand` 里原来那句 `bleedContent(h)` 一并去掉 —— 那才是「画面下沉」的手。

### 1. 微信：顶栏胶囊 / ＋面板 / 长按浮层 全部撤回
用户点名取消。`WxTopGlass.sync` 整条停用（已挂上的先摘掉，之后不新建不重算），
`WxEntry.hookPopups` 里的 `WxGlassPanel.restyle` 调用删除。三处视觉全部回到微信原生，
底栏 Dock / 显隐判据 / 图标一行没动。

### 2. 底色为什么清不掉：清扫写错了分支（这一条是根因，不是参数）
`killBandLeaves`（底栏带里的叶子纯色）和 `nukeBottomStrip`（胶囊下沿 → 屏底那条）
只写在「没让位」那个分支里，而小红书 / 闲鱼 / 阿里云盘 / 番茄几乎每页都是
`contentPulled = true` —— 这两段一次都没执行过。现在补进让位分支。

### 3. 底栏贴不到屏底的那一截（阿里云盘 / 闲鱼 / 番茄）
这三家的底栏底边到物理屏底还有 60~85px，那一截是**窗口自己的底色**（DecorView 画的）：
摘掉整页会发黑，摘不得；内容又不会画到那一条下面，所以永远露一条纯色。
新增 `pullStripUnder()`：整条让位铺不成时，只把那一截（strip 高度）补上负底边距，
幅度小、不改页面结构，原值记账、收起/拆掉时还原。

### 4. 拼多多「点我领券」一直闪：停掉唯一还在改布局的那条路
0.1.46 的 `noContentPull` 分支里还留着 `bleedContent(h)`（每轮改列表 paddingBottom /
clipToPadding）—— 那一页的内容层本来就在重建，我们每次改参数它就要重排一次，
用户截图上连排版都是散的。现在这一家彻底不动布局，只做透明。

### 5. 贴吧：原生＋压不掉的真因 + 图标改取原生
- 真因：`looksLikeContentWidget` 把类名里含 `indicator` 的层一律当内容跳过，
  而贴吧底栏那一格叫 `MainTabBottomOptIndicator` —— 中间那块底板每一轮都被挡在门外。
  现在只有「视频 / 播放器 / 进度」类的 indicator 才算内容。另外贴吧中间格不再因为
  「有文字」被跳过（`centerPlusAlways`）。
- 图标：参考 ForbidAd4TieBa 的做法（它压根不动原生图标，底栏格子是
  `MainTabBottomOptIndicator` + `getContentTv`，图标 / 文字 / 红点全由宿主自己画）。
  新增 `Hosts.nativeFirst(贴吧)`：先抓宿主原生那一格（含未选中 / 选中两套状态），
  抓不到才用自绘。

### 6. 没动的地方
玻璃参数 / 模糊 / 折射 / 圆角 / 尺寸 / 手势 / 点击转发 / 图标取图链路（除贴吧那条顺序）
一律没碰；微信底栏、QQ 整条链路、YouTube、淘宝、得物、腾讯先锋没有改动。

### 已知未验证
仍然没有真机：本地只做到 javac 语法/引用级检查（全部 Java 源文件零语法错误，
唯一未解析符号是 Kotlin 那边的 `SettingsHost`），真正打包交给 CI。
抖音形状、贴吧＋、四家底色、拼多多闪这几点都要装上实测。

---

## 上一版（0.1.45）

## 本轮（0.1.45）改了什么

用户点名 10 条 + 两份日志（`aurora-log-1210-0504` / `aurora-log-1210-1104`）。

### 0. 底色为什么「改了十几版一点变化都没有」—— 这次找到的是逻辑错，不是参数错

上一版干了两件互相抵消的事：
1. 把底栏背后那层的**底色摘掉**；
2. 紧接着又把**同一个颜色照搬到窗口根**（`sinkToWindowRoot`，日志：`Dock:底色下沉到窗口根 #ffffffff`）。

等于原地铺了一遍。用户看到的当然永远是一条一样的色带。
第 2 步已整段删除（`sinkToWindowRoot` 现在是空方法），只在「内容真的铺到了底栏下面」时
才摘祖先底色 —— 摘掉之后玻璃背后是页面内容本身，不是一个同色块。

另外「拿上方画面拉一条补进底栏带」（`BandFill`，日志 `Dock:底栏补底层已挂上`）也整段删了：
那是假画面，颜色对不上、滑动不跟手，用户说的「太假」就是它。文件已删除。

### 1. 那条纯色条到底是谁画的（小红书 / 闲鱼 / 贴吧 / 番茄 / 阿里云盘）

日志里三家是同一个形状，一直是漏的：
```
小红书  View 1280x211@2561,2772  bg=ColorDrawable  子=0
闲鱼    View 1280x163@2609,2772  bg=ColorDrawable  子=0
贴吧    View 1280x141@2631,2772  bg=ColorDrawable  子=0
```
和底栏同框、没有子 View、也不是底栏的父子 —— 宿主单独拉的一条纯色，压在已经铺到底栏下面的内容上。
以前只有 `wipeBand` 认这种层，而 `wipeBand` 在「内容已让位」时整段跳过，所以它永远留着。
新增 `killBandLeaves()`：每轮只扫「叶子层」（`childCount == 0`），完全落在底栏带里、整宽、
自己带底色 —— 不可能装着内容，压掉不会误伤。压掉后交给 `SelfMask.enforceFrame` 每帧顶住。

### 2. 强行清扫不再按名单
`Hosts.forceBandClear()` 以前是已移除的几家点名；名单外的（淘宝 / 拼多多 / 得物）那条色带
只有普通清扫，宿主一刷回来就留着。现在凡是走通用识别、又要底栏透明的宿主一律走强行清扫。
（微信 / QQ / YouTube 仍排除，各有自己的控制器。）

### 3. 让位（内容铺到底栏下面）补两条
- **底栏被拽上去那一支不再认输**：`offBottomHits >= 3` 以前直接 `bleedSkip = true`（日志
  `这家让位会把底栏挪走，只保持透明`）—— 阿里云盘 / 番茄就是这种：父容器是竖排，
  但底栏自己不带 weight，让出来的空间没人接。现在先退回 `pullContentUnder()`（给内容兄弟
  负底边距），成了就有真画面，不成才认输。
- **新增 `relaxScrollInsets()`**：外层拉下去之后，里面那层列表自己的
  `paddingBottom` / `clipToPadding` 还卡着，内容就停在原底栏上沿 —— 露出来的还是底色。
  现在顺着内容子树把带下内边距的容器一起放开。

### 4. 拼多多「点我领券」还是闪
新增 `Hosts.noContentPull(pkg)`（只拼多多）：那一页的内容层每轮重建，我们每次套负底边距
都要重新测量一次，页面就抖一下。底色清扫照跑，只不做布局改动。

### 5. 贴吧原生那颗「＋」—— 换思路，不压了
参考用户给的 ForbidAd4TieBa：它不是把「＋」压掉，而是**让宿主自己搬走**。
贴吧有一个实验开关 `22.12_publish_button_right_top`，打开后发布键从底栏中间挪到屏幕右上角。
新增 `TiebaPublish.java`：只 hook `com.baidu.tbadk.abtest.ABTestDisableConfigManager`
的 `isHit` / `isHitOnce`，只认这一个 key，返回 false（= 该实验没被禁用 = 发布键去右上角）。
类名对不上就什么都不做，不会把宿主弄崩。

### 6. 新增抖音 / 快手两个宿主
`com.ss.android.ugc.aweme`（抖音 41.5.0）、`com.smile.gifmaker`（快手 14.11.10.51626）
回到 `Hosts.ALL`（14 家），`scope.list` + 清单 `queries` + `HostIcons.byHost` + 日志短名同步。
抖音：首页 / 朋友 / ＋ / 消息 / 我；快手：首页 / 发现 / ＋ / 消息 / 我。
两家都走 `splitPlus`（四格胶囊 + 右边一颗＋）；抖音另走 `fanDock`（扇形）与视频不采样。
**装完要在 LSPosed 作用域里手动勾上这两个包。**

### 7. 微信顶栏胶囊（只这三个界面）
- 几何重算：以前「两颗图标各外扩 8dp / 5dp」，微信两版图标间距不一样，套出来有时候一头挤一头空。
  现在按等高胶囊 + 均分两格定：高度 ≥ 34dp，右沿对齐最右那颗 + 12dp，左沿等宽退两格。
- 两颗字形改成胶囊内 1/3、2/3 的均分位置，中间加一条极淡的竖线（iOS 那种双格胶囊）。
- 依旧只挂 首页 / 通讯录 / 发现，「我」、聊天页、二级页一律不挂。

### 8. 微信长按浮层：玻璃底 + 长按能拖着走
`WxGlassPanel` 以前只把面板换成一整块圆角，这一版：
- 面板底换成真玻璃（`GlassDrawable` + 背后那块真画面的模糊采样），采不到才退回素面板；
- 内容外面套一层 `DragHost`：按住 300ms 进入拖动，直接挪 `PopupWindow` 的位置（带 8dp 边距
  夹取），拖动时面板微放大 + 抬起阴影，松手落回；拖动结束那一下不传给菜单，松手不会误点中某一行。
- 之所以套一层：菜单每一行都是可点 View，事件会被它们先吃掉，直接给面板挂 onTouch 收不到。

### 9. 没动的地方
玻璃形状 / 模糊 / 折射 / 圆角 / 尺寸 / 手势 / 点击转发 / 图标取图链路一律没碰；
微信 Dock、QQ 整条链路、YouTube 除随第 0 条外都没有改动。

## 当前版本
**0.1.43（versionCode 43）**，包名 `com.aurora.dock`，签名 34d880…e37d（同一把，可直接覆盖安装）。

## 本轮（0.1.43）改了什么 —— 只递增小版本，不碰外观

0.1.42 已经把这一轮 10 条需求落完。0.1.43 是三件事的收口：

1. **闲鱼五格校准**（用户截图核对）：底栏是「闲鱼 / 同城 / 卖闲置 / 消息 / 我的」，
   `Hosts.tabLabels()` 之前写的是「闲鱼 / 会玩 / 消息 / 我的」（4 格），既少一格、第 2 格名字也不对。
   现在两处（tabLabels + HostIcons.byHost 的 5 格映射 `XY_HOME/CITY/SELL/BUBBLE/FACE`）对齐。
2. **修一个会崩模块的越界**（图标自检发现的真 bug，不是外观改动）：
   `HostIcons.byHost()` 里得物那条写的是 `if (count >= 4) return new int[]{4 项}[index]`，
   宿主底栏要是出到 5 格，`index == 4` 直接 `ArrayIndexOutOfBoundsException` —— 在真实宿主里
   就是模块线程崩一次、图标整排不出来。改成 `count == 4` 才直接取下标，其它格数走按比例映射兜底。
3. **图标全部离线自检**：12 家宿主 × 各自格数 × 线框/实心 = 120 张，逐张渲染 + 拼图核对，
   形状与原生底栏语义一一对上（房子/购物袋/气泡/人、写字的书/书架/播放/人、首页/视频/＋/消息/人等）。

设置页这一轮**没有**加分组、也没动任何外观参数：上一版之后一度试过给设置页的宿主列表做折叠分组，
和「不要动其它地方」冲突，已整段回退（`Hosts.groups()` / `groupOf()` 与对应 Compose 改动全部撤掉）。

## 本轮（0.1.42）改了什么

用户 10 条需求 + 5 张标注图 + 日志 `aurora-log-1210-0238.txt`（2201 行）。

### 0. 底色为什么「改了十几版一点效果都没变」—— 一句话：真正那层被一条高度上限挡住了
日志里 `Dock:底栏祖先带底色但太高没摘 IndexView 1280x2772 上限 548` **重复 151 次**。
小红书带底色的不是底栏控件，是**整屏页面根容器 `IndexView`（1280×2772）**；
`clearBarSelfBg` 里有一条保险：比「底栏高 2.6 倍」（这台机器=548px）高的层一律跳过
（怕摘掉整屏底色后底下没兜底露黑）。于是真正该摘的那层每一轮都被跳过 ——
看起来「说修了但一点没变」，其实是**一次都没摘过**。
另外找底色是按「底栏附近」扫的，各家画底色的位置各不相同（整屏根容器 / 底栏容器 /
底栏外框 / 中央板 / 底栏下沿），参数一调就「修好一家坏一家」。

### 1. 改成「强制压透明 + 底色下沉」（第 3/4/6 点：小红书 / 阿里云盘 / 番茄）
- `clearBarSelfBg`：**删掉高度上限**，改成「底栏的祖先 + 整宽（≥90% 屏宽）+ 落在屏幕下半截
  + 自己带背景/前景」就摘。爬升深度 8 → 12 层（IndexView 中间夹了分页容器，8 层差一层）。
  日志新文案：`Dock:底栏整屏祖先底色已压透明 <类名> <宽x高>`。
- 新增 `sinkToWindowRoot()`：摘之前先把这一层的**底色颜色照搬到窗口根**上
  （`Dock:底色下沉到窗口根 #ff…`）。整页还是原来那个颜色，但那块实心色不再压在玻璃背后，
  玻璃背后是页面内容本身 —— 既是「强制压透明」，也不会露黑。
- 宿主会定期重置窗口根背景：`onPreDraw` 每帧补一次（`h.rootSunk`）。
- `sweepBarGapStrip`：以前「底栏本来就贴屏底」直接 return，阿里云盘 / 番茄那条正好压在
  底栏下半截（底栏把系统导航栏一起吃进来了），于是永远扫不到。改成扫描窗口从
  **底栏的上半截一直到屏幕最底**，不再提前跳过。

### 2. 淘宝「视频」tab 点了不收（第 1 点）
新增 `onVideoTabOf(pkg, h)`：按宿主自己给的「当前选中第几格 / 这一格叫什么」判，
不再等「整屏视频连续两轮」。淘宝 / 拼多多都在第 2 格（下标 1，名字「视频 / 逛逛 / 多多视频」）。
选中视频格 → 立刻收，`Dock:切到了视频那一格(…)`；别的格不碰（`Dock:视频判据跳过(当前第 N 格…)`）。
几何临时的 `videoSurfaceFullscreen` 不再作为主判据 —— 它才是「领券页自动播放的预览视频」
把 Dock 收起来又放回去（一直闪）的来源。

### 3. 拼多多「多多视频」不下沉（第 7 点）
`takeOverBand` 开头：视频那一格直接 `restoreContentPull(h)` 后 return，不给内容负底边距。
全屏视频时 Dock 本来就收起来了，再让位会把画面拽长、底部露一条。

### 4. 贴吧中间那颗「＋」（第 5 点）
贴吧的＋不在 tab 列表里、选中格经常读不出来 → `h.centerPlusSlot` 判 false 就整段不跑。
新增 `Hosts.centerPlusAlways(pkg)`（只贴吧），true 时无条件按几何去清中央那块板
（`maskCenterAction` / `maskCenterBlock` 两处闸门都放行）。

### 5. 闲鱼（第 8 点，7.29.50）
`com.taobao.idlefish` 已进 `ALL`（12 家）、`scope.list`、清单 `queries`、
`tabs()`（闲鱼/会玩/消息/我的）、品牌色 `#FFB300`、日志短名 `XY`。
**装完要在 LSPosed 作用域里手动勾上「闲鱼」**（新增作用域模块不会自己勾）。

### 6. 其它
- 拼多多领券页闪：0.1.41 的 `enforceFrame` 每帧压 + 只认两条硬信号的策略保留不变。
- 微信 / YouTube 仍然不跑 `enforceFrame`，外观、玻璃参数、圆角一个都没动。

## 上一轮（0.1.41）改了什么

用户 5 张标注图 + 日志 `aurora-log-1209-2254.txt`（311 行）对着查，只动下面这几处。

### 0. 共用根因：200ms 轮询只能「发现」，拦不住「刷回 → 立刻画出来」
新增 `SelfMask.enforceFrame()`，挂进 `onPreDraw`：这一帧还没画，先把登记过的层
（`ORIGINAL_BG` / `ORIGINAL` / `ALPHA_KILLED`）的 background / foreground 再摘一遍、
alpha > 0 的再压回 0。宿主下一帧又刷回来也无所谓，下一帧还在同一位置压住。
用复用缓冲（`FRAME_BG` / `FRAME_ALPHA`）逐帧跑，不 new 列表。
**微信 / YouTube 不加这一刀**（`ensureGuard` 里按包名排除）—— 这两家上一版已经很好，
不去压它们的还原时机。
→ 拼多多的整页闪、清洁后被刷回来的底色，根子都是这里。

### 1. 拼多多「点我领券」一直闪
`reclearBackgrounds` 里删掉「认输」这条路径（`GIVE_UP` 不再登记）：
以前连续两次刷回就永久放弃摘 ---------- 底色留着；现在整宽的一条改压 alpha，
其余交给 `enforceFrame` 每帧压住。日志新文案：
`SelfMask:这一层每帧刷回底色，改压透明（不闪了）` / `改成绘制前压住`，同一层只打一次。

### 2. 小红书 / 番茄 / 阿里云盘 底部那条底色
- `clearBottomBandBgs`：高度上限 `band*2.6 / 110dp` → `band*3.2 / 140dp`；
  budget 900→4000、名额 12→40（小红书那条 211 高的纯色条排在一堆祖先层后面，
  以前名额被前面几层吃光，压根轮不上）。
- 新增 `bareStrip` 判据：没有子 View、整宽的一条，不管类名里带 `list/player/video`
  都认（内容区必有子节点）—— 小红书 `View 1280x211@2561,2772 子=0` 就是它。
- 番茄小说并进 `forceBandClear`（底栏及以下整条一起清）。
- 番茄在日志里一行 `[番茄小说]` 都没有 = 宿主没被注入，需在 LSPosed 作用域勾上
  「番茄小说」（设置页「我的应用」里也能看到它进没进）。见「待用户确认」。

### 3. 贴吧中间那颗「＋」
日志里几十行 `中间那颗原生按钮已去掉 TbImage 42x42`，外面那块板一次没被碰过。
根因：`if (effectiveAlpha(action) <= 0.02f) return;` —— 图压住之后整段清扫就 return 了，
外层链和「中间底板」只在第一次跑，而第一次布局还没稳、矩形量不准。
- 改成：图压住了也继续跑外层链 + 底板清扫，只是不重复压它。
- `maskCenterBlock`：minSide 40→34dp、maxSide 170→230dp（贴吧那块蓝板比里面 42 的图大得多）、
  budget 900→3000、名额 6→10；命中后往上再找 2 层外壳（≤1.9 倍、同中线、仍在窗口内）一起压，
  免得留一圈阴影淡边。

### 4. 删掉三个宿主
（已移除应用） / （已移除应用） / （已移除应用） 从 `Hosts.ALL` + `LABELS` 摘掉，`needsVirtual()` 恒 false，
`tabs()` 里三条分支删掉，`queries` / `xposedscope` / `scope.list` 同步移除 3 行，
设置页与图标顺序表跟随 `ALL` 自动少三个（常量与 `（已移除应用）.equals(pkg)` 分支留着避免连锁编译错误）。
当前 11 个宿主：微信 / QQ / YouTube / 小红书 / 淘宝 / 拼多多 / 得物 / 百度贴吧 / 阿里云盘 /
腾讯先锋 / 番茄小说。

### 5. 交付物：iOS 微信 8.0.81 新版底栏图标（自绘）
`wechat-8.0.81-tab-icons.zip`：微信 / 通讯录 / 发现 / 我 各两套（线框 + 实心），24 网格、
描边 1.85、圆头圆角、实心版挖空用 mask，附深色底预览。App Store 包是加密的，没法直接从
IPA 里抠图，这 8 个是按 iOS 新底栏的设计语言一比一自绘的。

### 待用户确认
- 番茄小说（`com.dragon.read`）日志里零行 = 没注入。请在 LSPosed 里确认作用域勾了它，
  再打开一次抓日志。
- 阿里云盘是「让位宿主」（底栏会被宿主挪走），只保持透明；本轮没有新的几何改动。

### 已排除过的方向（0.1.41 追加）
- 不是「名额/预算不够」导致小红书漏扫 —— 是上限 2.6 倍 + 名额 12 一起吃掉了，两条都改。
- 不是 `bandSane` 拦掉了 211 那条（它在 `contentPulled` 分支里也走）。
- 贴吧「＋」不是 `maxSide` 单条限制 —— 真正原因是最外层那句 early return。

## 上一版（0.1.40）改了什么

日志两份（`aurora-log-1209-0938`、`aurora-log-1209-1235`）对着代码查的，只动下面这几处。

### 1. 小红书「还有一层底色」
- 日志铁证：`SelfMask:这一层每帧刷回底色，这一页不再摘（避免页面一直闪）（TabBarView）`。
  以前遇到宿主每帧刷回底色就**认输**，这一页再也不摘 —— 底色就永远留着。
- 现在：整宽的一条不再摘背景，直接 `alpha → 0`（宿主重设 background 管不到 alpha），
  并且每轮复查 alpha。
- 新增 `maskBarTwins`：和底栏**同一个矩形**的兄弟层（日志 `View 1280x211@2561,2772`）直接认，
  不再逐层猜谁画的。
- 让位（contentPulled）时补一条：只压底栏自身的 alpha（内容在下面一层，动不到）。
  安全阀：底栏高度 ≤ 屏高 32%、不是滚动容器、子树里没有视频表面；玻璃收起时还原。

### 2. 小红书 / 贴吧中间「＋」不触发原生逻辑
- 根因：以前只点「认到的那颗」，日志里是 `AppCompatImageView 65x65` —— 装饰图。
  小红书的发布逻辑在 TabBarView 自己那条触摸链上。
- 现在：先点底栏中间那一格（原生路）→ 420ms 没反应再点被压掉的那颗 → 还不行按比例送
  按下 / 抬起。
- 贴吧原生＋残留：外层判据 2.4 → 2.8 倍、高度上限 1.6 → 2.2 倍；新增 `maskCenterBlock`
  按几何压「屏幕中线附近、四四方方、带底色」的底板（最多 6 层）。

### 3. 拼多多「点我领券」一直闪
同 1 的根因：以前摘背景 → 刷回 → 认输。现在改压 alpha，不来回。

### 4. 阿里云盘底色
- 日志 `View 1280x163@2524,2687 bg=ColorDrawable` 与底栏完全同框 → `maskBarTwins` 命中。
- 让位宿主压底栏自身 alpha（以前 `wipeBand` 在 contentPulled 时整段跳过）。

### 5. 新增三家宿主
（已移除应用） `（已移除包名）` 50.2.11 / （已移除应用） `（已移除包名）` 458.0.0 /
（已移除应用） `（已移除包名）` 1.287.0。三家整屏 Compose → 已移除机制（ComposeProbe 读语义树）。
`Hosts.java` / `scope.list` / `xposedscope` / `queries` / 设置页 / README 同步 14 个。

### 已排除过的方向（别重复走）
- 拼多多的闪不是「判据误收 Dock」：`stickyDisplay` / `noContentSwap` / `coversBarHides` 早就关了。
  日志里收 / 放是干净的，闪来自底色清扫那一路。
- 小红书不是「底栏自身遮罩没压」：wipeBand 在 contentPulled 时根本不跑，所以压不到。

## 本轮（0.1.37）改了什么

用户点名 8 条，只动这 8 条相关的地方，其它（玻璃参数 / 模糊 / 折射 / 圆角 / 手势 / 点击转发 / 微信 / YouTube）一行没碰。

### 1. 百度贴吧
- **中间那颗＋**：以前是画在玻璃**上面**的一块 0.96 格宽 × 0.94 玻璃高的大实色方块（日志里
  `玻璃位置 Rect(78,2538-1202,2746)` → 一块 216×195px 的块）。现在它就是一格：26dp 圆角块 +
  白加号，画在这一格的内容里（`IsoOverlay` 的 item 里），和图标同一个位置，不再是浮层。
- **原生＋**：`maskCenterAction` 原来只压「可点的那颗图」，而贴吧的＋是「可点容器 + 图片 +
  阴影层」，1.8 倍的尺寸限制又刚好卡住外层 → 用户看到「原生＋还在」。现在从这颗按钮往上
  连压四层（每层都要求还在这一格中间、不超过上一层 2.4 倍、不超过半屏宽）。
- **位置太低**：贴吧把内容画到物理屏底，导航栏 insets 读出来是 0，于是「离底部 8dp」变成离
  **屏底** 8dp（日志 Dock 底边 2746 / 屏底 2772；小红书同一时刻 2681）。现在 insets 为 0 时
  按手势条高度（≤20dp）兜底，并且可见区底边与「屏底 - 导航栏」取小 —— 和其它宿主同一个高度。
- **三个 tab 的实心「填充满」**：以前没内建矢量的宿主会去抓宿主底栏那一格，抓到一套时另一套由
  `ShapeKit` 把轮廓内部灌实 → 整块实色、孔洞全糊掉。现在**能自绘就一律自绘**（HostIcons 一套
  线框一套实心，同一份几何），不再灌色。

### 2. 小红书
- 中间那颗＋同上：改成一格里的 26dp 圆角块，不再是一整块盖在玻璃上的红方块。
- 底色：`clearBottomBandBgs` 的「低」判据从「底边 ≥ 屏高 90%」改成「贴着底栏自己的底边」；
  新增 `sweepBarGapStrip`：底栏底边到屏幕底那一条（导航栏 / 手势区）上的整宽底色；
  铺底分支下这两条都会跑。

### 3. 拼多多「点我领券」一直闪
日志现场：
`SelfMask:这一层每帧刷回底色，暂停摘除 8 秒（View）`，每 14 秒一轮 —— 停手 8 秒后接着摘，
所以闪完一阵又闪。现在按「我们摘完它多快回来」判：1.5 秒内又刷回来 = 它在逐帧重设，
连续两次就**永久认输**（这一页不再碰这一层），只闪一下就停。

### 4. 腾讯先锋
- 新增手柄形状（`HostIcons.GAME`），第二格「游戏」不再借用播放框；线框 / 实心同一份几何。

### 5. 阿里云盘底色
- `clearBottomBandBgs` 底边判据放宽（见上）；新增 `sweepBarGapStrip`：
  阿里云盘底栏 `Rect(0,2524-1280,2687)` 没贴屏底，底下 85px 是宿主自己铺的色，现在单独扫。

### 6. 新增番茄小说（7.4.7.32）
包名 `com.dragon.read`。作用域 / 清单 queries / xposedscope / 设置页 / 图标顺序表全同步：
书城 / 书架 / 短剧 / 我的（真实文字优先）。新增 `HostIcons.BOOK`（两套几何一致）。

### 7. 「获取日志」开关没用
两个真问题：
- 落盘端 `LogReceiver` 不认开关 —— 宿主进程里还留着上一轮打开时的 verbose，日志照样写进文件；
  现在关了直接丢弃。
- 关掉开关时不清文件 —— 再点「获取日志」读到的还是上一轮那一整份；现在关掉就清空。
- QQ 控制器以前没有 `DockPrefs.syncFromModule`（只有微信有），冷启动时设置读的还是旧值；
  现在 QQ 也每 2 秒同步一次。

### 8. 其它
没动。

---

## 本轮（0.1.36）改了什么

只动用户点名的五件事 + 新增三个宿主，其余一律没碰（玻璃参数 / 模糊 / 折射 / 圆角 / 透明度 / 图标取图链路）。

### 1. 淘宝点「视频」tab 后不收
`tick()` 里 `if (h.paused) { … return; }` 这一支：主界面被 pause 掉之后直接 return，
玻璃就留在压上来的那一页上。日志现场是「心跳 显示=1 暂停=1 原因=原生底栏被宿主隐藏」。
现在补 `sameAppPageInFront()`：压在上面的是**同一个 App 的另一页**就收起；
回桌面 / 最近任务（别的包在最上面）不收起 —— 任务卡片还要用这一帧。

### 2. 拼多多「点我领券」一直闪
`Hosts.stickyDisplay(PDD)` = 显示优先：
- 几何判据失败（底栏被重建 / 高度瞬间 0）→ 保持当前状态，不收
- `barCoveredByFullPage` / `leftSheetOpen` / `contentPageSwapped` / `contentReplaced` /
  `hasShareSheet` / `bottomSheetOpen` 全部不参与
- 只剩「最上面是另一个 Activity」「整屏视频（多多视频那一格）」两条硬信号

### 3. 小红书底色
- 铺底（`contentPulled`）分支以前整段跳过模糊层清扫 / 层清单，现在补上 `sweepBlurEverywhere`
  与 `dumpBandLayers`
- 新增 `punchBandTopPaint()`：底栏这一带取 15 个点，看每点最上面那层；如果是「贴住这一带底部、
  宽 ≥85% 屏、带背景、不是内容/视频/图片/文字/滚动容器」就把背景摘掉（只摘 drawable）
- `clearBarSelfBg()` 补一条：高度超过上限、但确实是底栏祖先在自己画纯色底的（日志里的
  `IndexView 1280x2772`）也摘；窗口根 / 根的直接子层 / 高过 98% 屏的不碰

### 4. 小红书中间那颗＋
- 点击：`tapMaskedCenter()` —— 先把被压成 alpha=0 的原生红圆＋临时还原，再按最深命中点送
  DOWN/UP，点完 400ms 再压回去（宿主命中检测会跳过 alpha≈0 的层，这是 0.1.30 那轮踩过的坑）
- 画法：`inlinePlus` 加入小红书 → 渲染层画成「整块实色圆角块 + 白加号」，颜色固定品牌红
  （贴吧那颗＋同款画法，替换掉 0.1.35 的玻璃材质 + 染色加号）

### 5. YouTube 显隐
- `Hosts.ignoresBarVisibility` 里去掉 YouTube：PivotBar 在播放页 / 频道页 / 搜索页是真的 GONE，
  以前当「转场闪一下」于是 Dock 硬留着。转场抖动交给 `hostShowsDock` 的连续 4 轮（≈800ms）去抖
- `contentPageSwapped` 增加 `isPlayerLayer()` 过滤：`InlineTimeBarWrapper` / player / surface /
  timebar 这类播放器层不再算「内容区换成了新的一页」（日志里那条 4/4 就是它）
- `GenericEntry.hookPopups`：show 那一帧量不到尺寸不再无条件记账（YouTube 小气泡误报源），
  改成等两帧再量；判定也收紧成「整宽 + 够高」或「又宽又高」

### 6. 新增三个宿主（强行替换）
官方包解析确认：

| App | 包名 | 版本 | 底栏 |
| --- | --- | --- | --- |
| 百度贴吧 | `com.baidu.tieba` | 22.15.5.0 | 五格，中间＋是实色块 |
| 阿里云盘 | `com.alicloud.databox` | 6.22.0 | `menu/bottom_nav_menu`（服务端下发，格数不固定） |
| 腾讯先锋 | `com.tencent.gamereva` | 7.9.0.7001506（用户装 7.10.x） | 自绘 LinearLayout（TextView + ImageView + MsgView 角标） |

同步的地方：`Hosts.ALL/LABELS/tabLabels/tabs/accent/desc/shortName/forceBandClear`、
`app/resources/META-INF/xposed/scope.list`、清单 `queries` 与 `xposedscope`、设置页（由 Hosts 生成）、
`HostIcons.byHost`（新增 FOLDER / PHOTO 两种自绘形状 + 文件/相册/游戏的文字语义）。
三家都进 `forceBandClear`：原生底栏 + 底栏及以下底色一起清。

## 已知未验证
- 仍然没有真机：本轮是本地 `assembleRelease` 通过 + 产物逐项核对
  （versionName 0.1.36 / versionCode 36、十个作用域、dex 里三家新包名都在、签名同一把 34d880…e37d）。
- 小红书底色这轮加的是「点位法 + 高个祖先」两道，如果还在，日志里现在会多出
  `Dock:底栏带层 …`（铺底状态下也会打）和 `Dock:底栏压着的纯色层 …`，按类名就能直接点杀。

## 0.1.39（2026-12-09）
- 番茄小说图标：新增 SHELF（书架）、COIN（赚钱/福利，硬币 + ￥）、DRAMA（短剧，竖屏 + 三角）；
  byText 增加「短剧/剧场/追剧」「赚钱/福利/金币/红包/领钱/奖励/任务」；byHost 番茄兜底改为
  BOOK / SHELF / DRAMA / PERSON（5 格再加 COIN）
- 0.1.38：purgeBandCompanions() 每轮把和底栏同几何的伴生层 alpha 压 0（快手/淘宝/贴吧/阿里云盘/拼多多
  那条闪的深色底）；两颗「+」从 Text 改成 Canvas 绘制（十字居中）
- 构建：本机 gradle 是 8.13，AGP 9.4.1 要 ≥9.6，改用自带 .toolchain/gradle-9.6.0 编译
- 验证：assembleRelease 通过；versionName 0.1.39 / versionCode 39；签名证书与旧版同一把
  （34d880...e37d，DER 逐字节比对一致）；dex 内 短剧/赚钱/福利/书城/书架 均在
- 未验证：图标观感、底栏那条底色在各家真实页面上的表现，仍需真机

## 0.1.69（2026-12-12）

用户要求：「把 big-dictator/LiquidTab 的逻辑移植过来。抖音 / 淘宝 / 拼多多 / 闲鱼 / YouTube
保留我的 dock，其它全部照他的来（包括去除底色、显隐逻辑等等）；新增 （已移除应用） 也按他的来，
但 dock 要做我的样式；不要动其它的东西。」

### 分组（`Hosts.keepsOwnDock` / `Hosts.liquidPorted`）
- 保留原样：抖音 / 淘宝 / 拼多多 / 闲鱼 / YouTube（用户点名）+ 微信 / QQ（专用控制器，多轮要求不动）。
- 走移植层：小红书 / 得物 / 百度贴吧 / 阿里云盘 / 腾讯先锋 / 番茄小说 / （已移除应用）。

### 新增 `LiquidTabPort`（照 LiquidTab 源码搬的三手）
1. 清原生 chrome —— 对应 `GlassInstaller.install`：
   底栏背景 / backgroundTintList / 底部 padding 归零；底栏往上 4 层内「高度 ≤196dp 且宽度过半屏」
   的外壳背景一并摘掉、放开 clipChildren / clipToPadding；内容容器放开裁剪。
2. 回收原生底栏占位 —— 对应 `removeNativeTabInset` / `removeTiebaNativeTabInset` /
   `XianyuPageChrome.update`：整宽的页根 / 分页容器上，等于底栏高度的 bottomMargin、
   以及「整宽 + 够高」页根上等于底栏高度的 paddingBottom，归零并放开 clipToPadding。
   只在几何签名变化时做结构改动（LiquidTab 注释里就写了每帧改边距会让玻璃上下跳）。
   已被我们 `applyZeroBar` 归零过高度的四家（小红书 / 闲鱼 / 番茄 / 阿里云盘）跳过。
3. 底栏带内几何扫底 —— 对应 `TiebaNavigationState.clearBottomBlock`：
   600ms 一轮，窗口根往下扫，整宽 + 落在「底栏上沿往上一个底栏高度 → 屏幕底」+
   底边贴屏底 + 高度不超过 3 个底栏，带背景 / 前景的装饰层摘掉背景；
   视频 / Surface / Texture / WebView / Recycler / Compose 一律跳过。

显隐**没有重写**：0.1.51 起通用宿主就是 `hostShowsDockSimple`（另一个 Activity 压上来 /
原生底栏不在原位 / 被整页盖住），和 LiquidTab「玻璃跟着原生底栏走」是同一条原则。

### 补搬（用户要求「其它所有东西都要搬」）
- 新增 `LiquidTabDouyin`，把 `DouyinPageController` 里**跟布局有关**的全搬了：
  ① 精选流铺底（`bottom_space` 压掉、兄弟 `viewpager` 扩到屏底，RelativeLayout 走 ALIGN_PARENT_BOTTOM）；
  ② pager 里每个整宽页根铺到底（「视频能到底、图文不能」的根因）；
  ③ 图片页（`mia` / 最大整宽 ImageView）沿父链扩到屏底 + CENTER_CROP；
  ④ 消息页（`tv_title=消息` + `zny`，`p0+` 宿主，带下拉刷新保护）；
  ⑤ 团购页（`ehh` 内容与同底边整宽层铺到底，`jwn` 返回顶部抬到玻璃上方 8dp）；
  ⑥ 领券页（`0wNK`，高度收到玻璃上沿往上 21dp）；
  还有 `dir / i=+ / s+i / s3m / i=-` 这几层原有的归零（`NearbySkyLightTouchEventFrameLayout` 那条页内例外照搬）。
- 拼多多补 `adjustFloatingActions`：首页「返回顶部」浮标抬到玻璃上沿往上 10dp（带几何兜底）。
- 淘宝补 `adjustCoupon`：首页 `homepage_pop_view` 领券横条只挪 translationY，底边停在玻璃上沿往上 4dp，
  放开 6 层祖先裁剪；认不到 id 时按「整宽 + 28~100dp + 底边贴底栏顶」几何兜底。
- **没搬的**：LiquidTab 的玻璃渲染本身（`GlassHostLayout` 1.4 万行、光学采样、视频取景、
  图标绘制）—— dock 和玻璃是用户自己那套，按他的要求保留；淘宝秒杀页（`adjustFlashSaleControls`）
  依赖它自己的场景判定（`TaobaoScene`），会牵进另一套识别，这轮没动。

### 第二轮补搬（用户：「包括闲鱼的去除底色逻辑等等都搬过来」）
- **闲鱼去除底色**：补 `XianyuAdapter.suppressNativeBottomChrome` —— 从底栏往上找到
  `id_indicator` / `MainNavigateTabIndicator` 那一层壳，整层 alpha 归零（记原值）、
  elevation / translationZ 归零，再摘掉 `home_indicator_root` / `indicator_item_container` /
  `indicator_bg` / `indicator_itmes` 的背景与前景。以前只压内层，壳上那张背景图一直在。
- **YouTube 显隐**：补 `YouTubeNavigationState.retainNavigationWhenNativeRowHidden` ——
  Shorts 页（`reel_watch_fragment_root` 可见）保留 Dock；Home 那一格只要
  `next_gen_watch_layout_no_player_fragment_container` 不可见就保留。watch 页照常跟着原生收。
- **番茄小说**：
  · 底色：「我的」那一格把页面根高度还给屏底（`LiquidTabHosts.fanqie`，同闲鱼页根思路，
    不清背景、不压 alpha），切走即还原；书城 / 赚钱两页本来就干净，不动。
  · 卡顿：`sweepBand` 对番茄把扫描周期从 600ms 放到 1.5s、节点上限从 1500 砍到 700。

### 百度贴吧图标（用户提供的「贴吧底栏图标_保形曲线版」）
- 用户提供的 5 格 × 线框/实心（`vd/*.xml`，24×24 网格，过点三次贝塞尔重建）落到
  `app/res/drawable/ic_tb_{home,bar,shop,msg,me}_{line,fill}.xml`。
- `NativeAssets` 新增 `TIEBA` 资源表 + `slotFor` 映射（5 格一一对应，4 格/3 格保住首页、消息、我的）。
- 实心态是贴吧紫 `#7859FF`，按原色保留（`keepColors`）；线框态纯黑，继续由渲染层着色。
- 旧的 `ic_tb_cart / message / mine / video` 资源保留不动（不影响）。

### 自检（0.1.70 交付前）
- 抖音扫描合并成一遍（原来主扫描 + 通用归零两遍 3000 节点），周期 200→300ms，上限 2500。
- 修：番茄的专用钩子原先没被调用 —— `hasLiquidTabRules` 里没有 `FANQIE`，已补。
- 修：番茄进这条名单后，底栏 padding 归零那一步会被误跳过；改成只对这五家跳过
  （`keepsNativeBarPadding`）。
- `aapt2 compile --dir app/res` 通过（含新增的 10 个贴吧矢量）。

### （已移除应用）（`（已移除包名）`）
新版整屏 Compose，底栏不是 View → 走已移除机制（`installVirtual`）：ComposeProbe 读语义树定位
与格数，玻璃仍是我们这套（IsoDock / FallbackDock），点击按坐标转发。
新增：`Hosts.tabs/tabLabels/accent(0xFF1DB954)/category/sortKey/desc/shortName/needsVirtual`、
`HostIcons` 三格（HOME / SEARCH / LIBRARY）、scope.list、manifest queries 与 xposedscope。

### 验证
- 本地从零构建通过（Gradle 9.6.1 + AGP 9.4.1 + JDK 17，SDK Platform 37 / Build-Tools 37）。
- aapt2：`com.aurora.dock` / versionCode 69 / 0.1.69。
- apksigner：`34d880…e37d`，和 0.1.68 同一把。
- dex 内 LiquidTabPort 存在；scope.list 与 manifest xposedscope 都是 15 个包名。
- 未验证：真机。移植层的三手都是静态改，实际效果要看各家真实页面。

## 0.1.70（2026-12-12）

用户要求：「上一版的意思是这几个也要按照那个仓库做，只是 dock 依旧是我的 dock，
其它逻辑按照它的（big-dictator/LiquidTab）—— 抖音 / 淘宝 / 拼多多 / 闲鱼 / YouTube；
（已移除应用）根本没按照它的做；不要动其它的。」

### 分组反过来（`Hosts.liquidPorted` / `Hosts.keepsOwnDock`）
- 0.1.69 是「五家排除、其余走移植层」，正好和用户要的相反。
- 0.1.70 起 `liquidPorted` = 全部宿主（微信 / QQ 仍因各自的专用控制器不进），
  `keepsOwnDock` 变成空名单（方法名保留，以后要加回排除项不必改调用点）。
- 新增 `Hosts.hasLiquidTabRules(pkg)`：这五家另外走宿主专用页面规则。

### 新增 `LiquidTabHosts`（逐条对 LiquidTab 各适配目录）
1. 拼多多 —— `pdd/PddNavigationState.kt#suppressNativeChrome`：
   `PddTabView` 外面是 `MainFrameContainerView`；把底栏正上方 1~2dp 的整宽分隔线压掉；
   兄弟里整宽且占七成高以上的 `FrameLayout` 记为主内容；只在**聊天页（3）/ 点我领券（2）**
   把它的 height 设 MATCH_PARENT、bottomMargin 归零，离开这两页原样还原。
   选中格是从原生底栏里按 isSelected + 水平中心算出来的（LiquidTab 用 adapterResolvedSelection）。
2. 闲鱼 —— `xianyu/XianyuPageChrome.kt`：
   `indicator_item_container` 取原生底栏、兄弟 `id_pager` 取页面容器；
   页根 bottomMargin == 底栏高 → 归零；整宽页根 paddingBottom == 底栏高 → 归零；
   消息页（FlutterSplashView / FlutterTextureView）把视口下边距设成 -底栏高，占位移出屏幕；
   首页 `home_container` / `home_swipe_refresh` 顺着系统导航栏那一段再延一点（不超过系统栏高）。
   300ms 一轮（LiquidTab 也是按几何变化才动布局，避免重排回环）。
3. YouTube —— `youtube/YouTubeShortsLayout.kt`：
   `reel_watch_fragment_root` 找 Shorts 根；祖先里的 `pane_fragment_container` paddingBottom
   归零；再按「内容区底 - 页面底」的差额把 Shorts 根下边距往下延（上限内容区 1/4），
   只放开宿主内容那一侧祖先的裁剪。
4. 抖音 / 淘宝：只走 `LiquidTabPort` 的通用三手。它们在 LiquidTab 里的专用代码和那边的
   视频层 / 光学采样 / 浮层让位绑得太深，硬搬会缺画面，按用户「不要动其它的」没有引入。

### 补搬（用户要求「其它所有东西都要搬」）
- 新增 `LiquidTabDouyin`，把 `DouyinPageController` 里**跟布局有关**的全搬了：
  ① 精选流铺底（`bottom_space` 压掉、兄弟 `viewpager` 扩到屏底，RelativeLayout 走 ALIGN_PARENT_BOTTOM）；
  ② pager 里每个整宽页根铺到底（「视频能到底、图文不能」的根因）；
  ③ 图片页（`mia` / 最大整宽 ImageView）沿父链扩到屏底 + CENTER_CROP；
  ④ 消息页（`tv_title=消息` + `zny`，`p0+` 宿主，带下拉刷新保护）；
  ⑤ 团购页（`ehh` 内容与同底边整宽层铺到底，`jwn` 返回顶部抬到玻璃上方 8dp）；
  ⑥ 领券页（`0wNK`，高度收到玻璃上沿往上 21dp）；
  还有 `dir / i=+ / s+i / s3m / i=-` 这几层原有的归零（`NearbySkyLightTouchEventFrameLayout` 那条页内例外照搬）。
- 拼多多补 `adjustFloatingActions`：首页「返回顶部」浮标抬到玻璃上沿往上 10dp（带几何兜底）。
- 淘宝补 `adjustCoupon`：首页 `homepage_pop_view` 领券横条只挪 translationY，底边停在玻璃上沿往上 4dp，
  放开 6 层祖先裁剪；认不到 id 时按「整宽 + 28~100dp + 底边贴底栏顶」几何兜底。
- **没搬的**：LiquidTab 的玻璃渲染本身（`GlassHostLayout` 1.4 万行、光学采样、视频取景、
  图标绘制）—— dock 和玻璃是用户自己那套，按他的要求保留；淘宝秒杀页（`adjustFlashSaleControls`）
  依赖它自己的场景判定（`TaobaoScene`），会牵进另一套识别，这轮没动。

### 第二轮补搬（用户：「包括闲鱼的去除底色逻辑等等都搬过来」）
- **闲鱼去除底色**：补 `XianyuAdapter.suppressNativeBottomChrome` —— 从底栏往上找到
  `id_indicator` / `MainNavigateTabIndicator` 那一层壳，整层 alpha 归零（记原值）、
  elevation / translationZ 归零，再摘掉 `home_indicator_root` / `indicator_item_container` /
  `indicator_bg` / `indicator_itmes` 的背景与前景。以前只压内层，壳上那张背景图一直在。
- **YouTube 显隐**：补 `YouTubeNavigationState.retainNavigationWhenNativeRowHidden` ——
  Shorts 页（`reel_watch_fragment_root` 可见）保留 Dock；Home 那一格只要
  `next_gen_watch_layout_no_player_fragment_container` 不可见就保留。watch 页照常跟着原生收。
- **番茄小说**：
  · 底色：「我的」那一格把页面根高度还给屏底（`LiquidTabHosts.fanqie`，同闲鱼页根思路，
    不清背景、不压 alpha），切走即还原；书城 / 赚钱两页本来就干净，不动。
  · 卡顿：`sweepBand` 对番茄把扫描周期从 600ms 放到 1.5s、节点上限从 1500 砍到 700。

### 百度贴吧图标（用户提供的「贴吧底栏图标_保形曲线版」）
- 用户提供的 5 格 × 线框/实心（`vd/*.xml`，24×24 网格，过点三次贝塞尔重建）落到
  `app/res/drawable/ic_tb_{home,bar,shop,msg,me}_{line,fill}.xml`。
- `NativeAssets` 新增 `TIEBA` 资源表 + `slotFor` 映射（5 格一一对应，4 格/3 格保住首页、消息、我的）。
- 实心态是贴吧紫 `#7859FF`，按原色保留（`keepColors`）；线框态纯黑，继续由渲染层着色。
- 旧的 `ic_tb_cart / message / mine / video` 资源保留不动（不影响）。

### 自检（0.1.70 交付前）
- 抖音扫描合并成一遍（原来主扫描 + 通用归零两遍 3000 节点），周期 200→300ms，上限 2500。
- 修：番茄的专用钩子原先没被调用 —— `hasLiquidTabRules` 里没有 `FANQIE`，已补。
- 修：番茄进这条名单后，底栏 padding 归零那一步会被误跳过；改成只对这五家跳过
  （`keepsNativeBarPadding`）。
- `aapt2 compile --dir app/res` 通过（含新增的 10 个贴吧矢量）。

### （已移除应用）
- 0.1.69 要等五次常规识别（约 1.5 秒）才转已移除机制，而且这五轮里只要认到一个假 View，
  玻璃就贴错地方。现在 Compose 宿主（`Hosts.needsVirtual`）第一轮失败后直接走已移除机制，
  位置 / 格数仍由 `ComposeProbe` 读语义树定，玻璃仍是 IsoDock（FloatingBottomBar + lens /
  innerShadow / vibrancy），取景偏移 0（直接取原生那一排像素）。

### 验证
- `javac -cp android-35/android.jar` 单文件语法检查：`LiquidTabHosts` 通过。
- 本机 java 的 `/etc/java-17-openjdk/security/java.security` 缺失（镜像裁剪），
  已补回标准文件；本地 Gradle 仍连不上依赖源，出包由 CI 做。
- 未验证：真机。三家的页面规则都是静态改布局，实际效果要看各自真实页面。

## 0.1.72（2026-12-12）

用户 8 条 + 一份日志（`aurora-log-1212-1542`）。**这一轮的主线是照 LiquidTab 搬**，
不再是自造判据。微信 / QQ / YouTube / 小红书 / 贴吧 / 得物 / 腾讯先锋 / 快手 一行没动。

### 1. 抖音：控件抬不上去（第 1 条）—— 换成 LiquidTab 的 bottomMargin 方案
- 上一版用 `translationY` 抬控件。抖音每帧动画（点赞、进度条、切页）都会把它重写回去，
  所以「控件根本没移到 dock 上面」。
- 照 `douyin/DouyinControlMarginGuard.kt` + `liftDouyinControlByMargin`：
  · 改成写 `LayoutParams.bottomMargin`；
  · 装一层 `View.requestLayout` 的 hook（照同一个类），宿主重排前把我们的边距写回去；
  · 认法补上 `i-6`，并去掉「只抬 ≤40% 屏高」这条 —— 那一刀把整屏控件根（i7 / ja）
    全排除了，而它才是真正装着所有控件的那一层；
  · 仍然跳过「容器里有视频 Surface」的整屏层（抬了会把视频一起拽上去）。
- 日志：`Dock:抖音视频页控件已按玻璃上沿抬高（下边距，N 个控件根）`。

### 2. 抖音：显隐不再自造（第 1 条后半）
- 照 LiquidTab：抖音的 `pageAllowsNavigation` 恒为 true，显隐只有一条依据 ——
  **原生底栏自己在不在**。我们额外加的「聊天页 EditText」判据只在布局回调里算，
  而 tick 每轮把它清成 false：日志里那串
  「Dock 收起（聊天页已铺开）」→「Dock 恢复显示」的来回抖就是它。
- 现在抖音 / 快手不再走这条，只跟原生底栏。别的宿主不受影响。

### 3. 番茄小说：动作回官方默认（第 2 条）
- 删掉「启动默认落到书架」整段（0.1.71 的 `maybeFanqieLanding` 不再调用）。
- 点 tab 改成 **真点击一次**：照 LiquidTab `dispatchNavigationTap` 的做法，
  找格子里真正接点击的 View 调 `performClick`，一次就结束。
  不再派合成触摸、不再 240ms 后 `setCurrentItem` 强翻页 ——
  日志里「触摸没切页，已直接翻到第 3 页」那种两次动作不会再出现。
- 底色：`fanqie()` 不再拿「选中格 == 3/4」当门票（Compose 页面读不到选中态，
  书架 / 我的永远轮不到）。改成只看几何：页根底边在底栏上沿附近、又没到屏底才补。

### 4. 阿里云盘：撤掉「玻璃拉到屏底」（第 3 条）
- 0.1.71 让 Dock 底边落到物理屏底，用户看到的是「把 dock 移下去」。
  这条整段撤掉，位置回到和别家一致；底色仍走「底栏归零 + 内容铺底 + 逐帧清扫」。

### 5. 闲鱼：中间「卖」点一次只触发一次（第 4 条）
- 照 LiquidTab `XianyuAdapter`：中间那颗找 `post_wrapper` 调 `performClick`，其它格找
  格子里第一个接点击的 View；**一次，不补点、不翻页**。
- 抽成 `tapRealCell()`，闲鱼 / 番茄共用；`tapNoLayout` 里那两条 `pagerJump` 也一并删掉。

### 6. 淘宝：购物车「结算」抬到 Dock 上方（第 5 条）
- 门票从「选中格 == 3」改成「`icart_weex_root_view` 在屏上」——
  淘宝的底栏选中态常读不到（sel = -1），于是那段一次都没执行过。
- 处理本身照 LiquidTab `TaobaoPageChrome.adjustCart`（给 Weex 视口设下内边距），
  已有实现没改；新增日志 `Dock:淘宝购物车结算栏已抬到玻璃上方（…px）`。

### 7. 拼多多：不再动布局（第 6 条）
- 照 LiquidTab `pdd` 适配：它一帧都不改页面布局，只压原生底栏。
- 我们以前每页调一次 `pullContentUnder`（负底边距 + 改高度），拼多多每页成批重建实例，
  一动就重排一次 —— 「点我领券」「错过等一年」的闪就是这么来的。
- 现在这条整段停用：`LiquidTabHosts.pdd()` 的 removeInset 段和
  `takeOverBand` 里的 PDD 分支都不再改布局，只保留「压分隔线 + 抬顶部按钮 + 逐帧清扫」。
- 日志：`Dock:拼多多这一家不动页面布局（只压底栏 + 逐帧清扫底色）`。

### 8. （已移除应用）：照 LiquidTab 的版式（第 7 条）
- 以前已移除机制「高度 = 原生底栏高、左右铺满」—— 那是自创。
- 照 LiquidTab 默认值：底栏高 56dp（原生更矮时取原生）、单栏 76dp、整条居中。

### 9. 没动的
微信 / QQ 全部逻辑、YouTube / 小红书 / 贴吧 / 得物 / 腾讯先锋 / 快手的判据、
玻璃参数（模糊 / 折射 / 圆角 / 透明度）、设置页、作用域清单（15 家）。

### 验证
- `bash build.sh` 全量通过（Gradle 9.6 / JDK 21）。
- 产物核验：`versionCode 72`、`versionName 0.1.72`、签名 `34d880…e37d`（同一把，可覆盖装）、
  dex 里能查到 `liftVideoControls / installMarginGuard / tapRealCell / pddNoLayoutLogged`。
- **未做真机验证**：抖音控件位置、番茄点击、闲鱼卖、淘宝结算栏高度、拼多多是否还在闪，
  都要装上确认。

## 0.1.71（2026-12-12）

用户 10 条 + 追加 1 条（番茄启动默认页）。只动点名的位置。

### 1. 贴吧 tab 文字蓝 → 紫（第 1 条）
- `Hosts.accent(TIEBA)`：`0xFF3A7BF7` → `0xFF7859FF`（和图标实心态同一支紫）。
- `hostAccent`：贴吧**先给品牌色**，不再去读原生那一格里的文字色 ——
  它原生选中态就是蓝的，先读的话文字永远是蓝的（用户看到「图标紫、文字蓝」两套色）。

### 2. 淘宝首页实心图变紫（第 6 条前半）—— 资源名撞车
- 0.1.70 给贴吧新增的那套矢量里有 `ic_tb_home_line/fill`，和淘宝原有的同名，
  **把淘宝首页那颗覆盖成了贴吧紫**（`ic_tb_home_fill.xml` 里是 `#FF7859FF`）。
- 处理：贴吧那 10 个资源统一改名 `ic_tieba_*`，`NativeAssets.TIEBA` 同步；
  淘宝的 `ic_tb_home_line/fill` 从 0.1.69 那一版（9cd869f^）原样取回。
- 淘宝其它四格（video / message / cart / mine）本来就没被动过，仍然原样。

### 3. 淘宝购物车「结算」抬到 Dock 上方（第 6 条后半）
- 照 LiquidTab `TaobaoPageChrome.adjustCart`：购物车是整屏 Weex 场景，结算栏钉在
  Weex 视口底边，平移子 View 无效 —— 给 `icart_weex_root_view` 设
  `paddingBottom = 购物车底边 − (底栏顶 − 4dp)`（上限 45% 视口高），Weex 自己会把
  原生结算栏摆在玻璃正上方。原内边距记在 `TB_CART_PAD`，切走那一格不动它。

### 4. 闲鱼中间「卖」点一次触发两次（第 7 条）
- 根因：`isPopupSlot` 里没有闲鱼。中间那颗是弹出型（弹发布页、不切 tab），
  第 0 轮派完触摸后，240ms 的「没切页 → 直接翻页兜底」照样执行 —— 于是
  「发布页弹出来 + 底栏顺手翻到第 3 页」= 两次动作。
- 现在 `isPopupSlot(XIANYU, 2) = true`：点一次就结束，不补点、不翻页。

### 5. 小红书左上角菜单侧边栏（第 3 条）
- `hostShowsDockSimple` 里给小红书接上 `leftSheetOpen`（本来就是按几何认：
  贴左边、宽过半屏、高过六成、盖住底栏那一条）。侧边栏一开就收起，关了回去。
- 只对小红书开，其它宿主显隐一行不动。

### 6. YouTube（第 2 条）
- **Shorts 不再下沉**：`LiquidTabHosts.youtube()` 里「pane_fragment_container
  paddingBottom 归零 + Shorts 根下边距往下延」两条整段停用，只保留还原；
  `restoreYt` 补上 bottomMargin 的还原，热更新时旧值会被还回去。
- **评论区 / 别人主页不许压在 Dock 下面**：
  · 新增 `ytSheetOpen()`：资源名带 `engagement_panel` / `bottom_sheet`、或类名带
    `BottomSheet`，可见、≥85% 屏宽、≥15% 屏高、底边压在屏幕下部 → 判定评论区开着；
    200ms 一轮、认到粘 1.5 秒（Litho 树大，不每帧扫）。
  · 频道页 / 别人主页：复用 `contentPageSwapped`（YouTube 走 `pagedPushCounts`，
    频道页塞在同一个分页容器里也能认出来）。
  · 两条都放在 `youtubeRetain` **之前**：以前 retain 无条件把「Shorts 根还在」
    当成「还在主页」，所以评论区、别人主页都压不住。

### 7. 拼多多（第 5 条）
- **格数**：`Hosts.tabs/ tabLabels` 4 → 5（首页 / 多多视频 / 点我领券 / 聊天 / 个人中心）。
  以前写 4，读不到文字时兜底标签整体错位一格。
- **底色（错过等一年 / 聊天 / 个人中心）**：`LiquidTabHosts.pdd()` 改成
  「下标 + 选中格文字」两条一起认（`PddTabView` 的选中标记常读不到，sel 恒 -1，
  这一整段以前一次都没跑过）；并且连续两轮同一结论才动布局 ——
  换页那两帧下标会跳，一改一还原就是「闪」。
- **闪**：`LiquidTabPort.maintain` 对拼多多停掉 `releaseReserve`（每轮改边距）和
  `sweepBand`（每 600ms 扫树摘背景）。这两条是唯一还在动它页面的地方；
  它的页面结构现在只由 `pdd()` 管（和 LiquidTab 那份 pdd 适配做的事一致）。

### 8. 番茄小说（第 8 条 + 追加）
- **书架 / 我的 底色**：`fanqie()` 原来写死 `selectedIndex == 3`，而五格里 3 是书架、4 是我，
  且下标经常读不到。现在「下标 3/4 + 选中格文字含 书架/我的」都算。
- **卡顿**：`fanqie()` 遍历从 400ms → 800ms、节点 900 → 600；
  `LiquidTabPort.sweepBand` 对它 1.5s → 2.2s、节点 700 → 500。
- **启动默认页**：新增 `maybeFanqieLanding()` —— 首屏摆稳 1.2 秒后，如果当前还停在
  「书城」（下标 0）就按一次「书架」那一格，只做一次；用户自己停在别的页一律不抢。
  按选中格文字找「书架」，读不到按五格兜底 index 3；8 秒还认不出就放弃。

### 9. 抖音（第 9 条）
- **视频页控件**：新增 `liftVideoControls()`（照 LiquidTab `liftDouyinControl`）：
  认 `i7` / `ja`（控件根）、`wje` / `xw_` / `cez` / `v5j` / `progress_bar`（进度条），
  把底边抬到「玻璃上沿 − 3dp」，最多 220dp。只抬**定高**控件（≤40% 屏高），
  整屏覆盖层不碰（那种一平移整页跟着走）。用 translationY，不触发宿主重排。
- **显隐**：没再动。LiquidTab 的抖音 `pageAllowsNavigation` 恒为 true ——
  它的「显隐逻辑」就是「原生底栏在就显示、二级页跟底栏一起走」，
  这正是我们 0.1.51 起的 `hostShowsDockSimple`。再叠一套页面判据就会回到
  以前「该收不收 / 乱收」的老路（0.1.54 已经踩过一次）。

### 10. 阿里云盘底色（第 4 条）—— 换了一种做法
- 前面十版都在「让页面内容盖住系统导航栏那一条」，而那一带宿主**根本不画像素**。
- 这一版让**玻璃自己盖到物理屏底**：`applyGeometry` 对阿里云盘跳过
  「屏幕底 − 导航栏」那道收尾（`extendToBottom`），Dock 底边落到 2772。
  那 85px 从此是玻璃，不再是纯色。只对阿里云盘开，其它宿主位置一个像素不动。

### 11. 没动的
微信 / QQ 的全部逻辑、玻璃参数（模糊 / 折射 / 圆角 / 透明度）、图标取图链路
（除淘宝被覆盖的两张资源恢复）、作用域清单（15 个照旧）、其余宿主的显隐判据。

### 验证
- `aapt2 compile --dir app/res` + `aapt2 link`（生成 R.java）通过。
- `javac`（android-35 android.jar + libs/api-82.jar）全量通过（SettingsActivity 除外，
  它引用的 Kotlin `SettingsHost` 不在 javac 范围）。
- 未验证：真机。控件上抬 / 评论区收起 / 贝壳那一条的实际观感都要装上确认。

### 附：`aurora-log-1212-1515` 复核（这版改完、包出来之后收到的）
日志证实了三件事，和这版的改法对得上：
1. **番茄是五格**（`BottomTabBarLayout 1228x143 tabs=5`）—— 所以「书架 = 下标 3、我的 = 下标 4」
   是对的；原来 `fanqie()` 只认 `== 3`，我的那一页永远轮不到。
2. **闲鱼点中间那颗会被「翻页兜底」再补一下**：日志里 `点第 3 格 → 触摸没切页 → 直接翻页 → 3`
   这一串就是二次动作的来源；中间那颗（下标 2）现在按弹出型处理，不会再落到这条兜底。
3. **抖音的显隐是跟着原生底栏走的**：`Dock 收起（聊天页已铺开）` 之后一直
   `原因=底栏没有尺寸`（暂停=1），这正是 LiquidTab 那套「底栏不在就不显示」，不用再加判据。
4. 番茄那几页（书架 / 我的）的树里有 `SafeComposeHost / ComposeView / AndroidComposeView` ——
   页面是 Compose 画的，那条色带很可能是 Compose 自己按 insets 留出来的，不是某个 View 的
   background；本版先用「页根还到屏底」这一手，若还留着，下一步要按 insets 那条路走。

## 0.1.73（2026-12-12）

用户 8 条 + 「评论框不是抬高，是压掉背景」「按 LiquidTab 源码全搬」。

### 结构变更

| 改动 | 位置 | 解决 |
| --- | --- | --- |
| `zeroBarHeight()` 恒 false | `Hosts` | 阿里云盘/番茄/小红书/闲鱼不再下沉 |
| `noContentPull()` 恒 true | `Hosts` | 所有宿主不再改内容边距 |
| `takeOverBand()` 只做还原 | `GlassDockController` | 负边距/padding/补铺全停 |
| 删「pill = 原生底栏高（≤96dp）」 | `applyGeometry` | 拼多多变高、抖音/淘宝遮结算栏与评论框 |
| 新增 `suppressChromeStructural()` | `GlassDockController` | 逐层清外壳背景（照 DouyinAdapter.suppressNativeBottomChrome） |
| 新增 `adjustTaobaoCart()` | `GlassDockController` | 淘宝购物车结算栏排在玻璃上方 |
| 新增 `xianyuShell()` / `suppressXianyuChrome()` / `xianyuTapDirect()` | `GlassDockController` | 闲鱼点一次弹两次 + 外壳底色 |

### 闲鱼（照 XianyuAdapter / XianyuNavigationState 搬）

- shell 定位：向上找 `id_indicator` 或 `com.taobao.idlefish.maincontainer.MainNavigateTabIndicator`
- 压制：`shell.alpha = 0`、elevation/translationZ 归零，
  `home_indicator_root` / `indicator_item_container` / `indicator_bg` / `indicator_itmes` 摘 background/foreground
- 点击：index==2 → `post_wrapper`；否则 `indicator_itmes` 第 index 子 View；单次 `performClick`

### 淘宝购物车（照 TaobaoPageChrome.adjustCart 搬）

`icart_weex_root_view` 的 paddingBottom = `cartBottom - glassTopOnScreen`，
上限 45% 视口高，`clipChildren/clipToPadding = false`，离开购物车即还原。
`h.glassTopOnScreen` 由 `applyGeometry()` 写入。

### 未搬 / 未做

- LiquidTab 的渲染管线（GlassHostLayout 369KB、Miuix、RenderNode 光学层）未搬：
  它和本模块的 KernelSU 渲染派生实现不同，硬搬等于重写整个模块。
- 淘宝优惠券条 / 闪购控件调整（TaobaoPageChrome.adjustCoupon/adjustFlashSaleControls）未搬：
  用户本轮未点名，按「没说到的地方不要动」处理。
- 抖音页面规则（DouyinPageController 2760 行）未逐条搬：本模块已有自己的显隐判据，
  本轮只补了 chrome 压制与几何。
- 拼多多领券页仍整页不碰（止闪优先）。

### 验证

本地 `assembleRelease`（Gradle 9.7.1 / JDK 21 / SDK 37）通过；
versionName 0.1.73 / versionCode 73；真机未验证。

## 0.1.74（2026-12-12）

新增三个宿主。

| App | 包名 | 依据 | 底栏 |
| --- | --- | --- | --- |
| 京东 | `com.jingdong.app.mall` | LiquidTab `jd/TargetSpec.kt`（activityHints `MainFrameActivity`、idHints `tg`/`fl`、textHints 首页/逛/消息/购物车/我的、accent `0xFFE2231A`） | 五格 |
| 中国联通 | `com.sinovatech.unicom.ui` | 无参照，通用几何识别 | 五格（首页/服务/发现/商城/我的） |
| 中国电信 | `com.ct.client` | 无参照，通用几何识别 | 五格（首页/服务/商城/消息/我的） |

同步点：`Hosts`（常量 / ALL / LABELS / tabs / tabLabels / accent / categoryOf / sortKey /
desc / shortName）、`HostIcons.byHost`（京东 HOME·VIDEO·CHAT·CART·PERSON；
联通 HOME·LIST·DISCOVER·BAG·PERSON；电信 HOME·LIST·BAG·CHAT·PERSON）、
`app/resources/META-INF/xposed/scope.list`（18 行）、清单 `queries` 与 `xposedscope`。

三家自动继承 0.1.73 的统一路线：只压原生底栏像素、页面零改动、结构化清外壳 chrome。

验证：本地 `assembleRelease` 通过；`module.prop` = 0.1.74 / 74；
包内 `scope.list` 18 行且含三家包名；签名同上一把（34d880…e37d）。真机未验证 ——
三家底栏的真实文字 / 格数 / 图标形状需要装上确认。

## 0.1.75（2026-12-12）
用户第 1、2 条（第九次问「为什么老是不搬完」）。这次先查了「到底搬了几家」：
`LiquidTabHosts.apply()` 只有 PDD / XIANYU / YT / DOUYIN / TAOBAO / FANQIE 六家，
用户点名的九家里 **XHS / TIEBA / ALIYUN / TELECOM / UNICOM 五家从未进过移植层**。

改动：
1. `LiquidTabHosts` 新增 `genericHost()`（五家共用）：
   - `zeroNavInsets()`：照 `xhs/XhsAdapter.kt#prepareContentForInstall`，把 `android.R.id.content`
     的 navigationBars inset 置 0（只动这一种，状态栏/IME 不碰），宿主自己把内容铺下去。
   - `stretchChain()`：照 `tieba/TiebaNativeChrome.kt#removeTiebaNativeTabInset`，
     沿底栏祖先链拉满（paddingBottom/bottomMargin/height），**只在几何签名变化时做一次**，
     避免每轮改布局喂出重排回环（这是前几版「改→闪→回退→底色回来」的死循环根源）。
   - 内容补高只动「底栏上面那个兄弟」，不会再把顶部控件挤走。
2. `Hosts.hasLiquidTabRules()` 补进这五家（否则 maintain 根本不会调 apply）。
3. 抖音：控件抬升基准从「底栏上沿」改为「玻璃上沿」（`LiquidTabDouyin.glassTopWindow`，
   由 `GlassDockController` 每 2 tick 写入）。日志证据：玻璃 top 2538 / 底栏 top 2613。
4. `onLeaving()` 抖音直接 return，去掉「提前收 → 自愈」那一闪。

验证：javac（android-35 + Xposed API 82）全量通过，改动文件零告警级错误。
未验证：无真机，观感与是否真的透需要用户装上确认。

## 0.1.76（2026-12-12）

用户 9 条，逐条落到代码：

1. 百度贴吧回 0.1.70：退出 0.1.75 的通用移植层（`isGenericHost` / `hasLiquidTabRules` 去掉 XHS/TIEBA），
   并重新走 0.1.70 的让位入口。
2. 淘宝回 0.1.71：`LiquidTabHosts.taobao()` 恢复 `selectedIndex(bar) != 3` 门票；
   停用 0.1.73 在 `GlassDockController#adjustTaobaoCart` 里的第二份同功能实现（重复写 padding）。
3. 闲鱼回 0.1.70：恢复让位（`zeroBarHeight` + `takeOverBandLegacy`）。
4. 小红书回 0.1.70：同上，且不再进 0.1.75 的 inset 归零 / 窗口链拉伸。
5. 京东只有 3 格：`Hosts.forcedTabs()` 固定 5 格补齐；`refreshTabs` 按补齐格数画；
   点击按 `tabMap` 长度转发比例；`fixedLabels` 补京东五项文案。
6. 阿里云盘 / 中国电信 / 中国联通 / 番茄小说 底色：电信/联通进 `bandHardClear` + `stripGuard`；
   `SelfMask.stripGuard` 允许「只装底栏的包装容器」（≤4 子 View、高 ≤1.4×底栏）参与摘背景。
7. （已移除应用） 全删：常量 / ALL / LABELS / tabs / tabLabels / accent / category / desc / shortName /
   HostIcons / scope.list / queries / xposedscope / module.prop，现 17 个宿主。
8. 抖音：删掉我们那份 `LiquidTabDouyin.java`（1033 行）；把 LiquidTab 的
   `DouyinPageController.kt` / `DouyinControlMarginGuard.kt` / `DouyinFeedCornerMasks.kt`
   逐字节拷进 `src/io/github/offlineglass/hook/adapters/douyin/`，用 `DouyinBridge.kt` 调它
   （对方是 `internal`，Java 直接调会撞 Kotlin 的字节码改名），并照 `DouyinAdapter` 把
   `suppressNativeBottomChrome` 原样接上。我们自己的抖音适配全部删除：
   splitPlus / fixedLabels / splitLabels / stripGuard / LiquidTabPort / 显隐特判 / 扇贝相机键。

验证：Gradle 9.7.1 + JDK21 + SDK37 编过 debug 与 release；三份抖音源码与上游 `diff` 完全一致。

## 0.1.77（2026-12-12）

用户三条：①抖音「搬过来了却没效果」②闲鱼 消息 / 我的 tab 底色回到 0.1.69 ③抖音之外，闲鱼中间「卖」点不动。
本轮只动这三条相关的地方，玻璃参数 / 图标 / 作用域（17 家）一行没碰。

### 1. 抖音：控制器被真正驱动起来
- 新增 `DouyinBridge` 的每帧入口：挂宿主窗口 `OnPreDrawListener` → `DouyinPageController.update`。
  上游是 `GlassHostLayout#onPreDraw` 每帧调（`DouyinNavigationState:72`），我们以前只有
  `LiquidTabPort.maintain` 里 400ms 一次（`POLL_MS=200`、`tick%2`），抖音每帧的动画写入追不上。
  控制器内部 32ms 节流不变。
- 高度语义修正：控制器算 `clearanceTop = root.height - barHeightPx`，上游传
  `glassHostHeightPx()`（配置的玻璃高度）。我们以前传 `origBarH`（原生底栏，矮 20~30px）。
  现在 `GlassDockController` 每轮把 `h.glassTopOnScreen` 写进桥接层，桥接层按
  「窗口底 − 玻璃上沿」折算，越界（不在屏幕下半截）才退回底栏高度。
- 日志：`Dock:抖音控制器已挂上每帧回调` / `Dock:抖音控制器 清除线=Npx 屏高=… 玻璃顶=…` 変化时一条 /
  每 150 次泵一条心跳 / 异常 `warnOnce` 一次。为此 `Glass` 新增 `logPublic` / `warnOncePublic`
  （`log` / `warnOnce` 是包内可见的，`io.github.offlineglass.*` 的 Kotlin 调不到 —— 这也是以前整段静默的原因）。

### 2. 闲鱼 消息 / 我的 底色
真因：0.1.76 让闲鱼回到 `zeroBarHeight` 后，`applyZeroBar` 每轮把底栏 `lp.height` 写成 0，
`LiquidTabHosts.xianyu()` 里 `st.nativeRow.getHeight()` 与 `bar.getHeight()` 都是 0 →
`if (reserve <= 0) return;` 直接返回，`releaseXy()` 全套（Flutter 视口 −底栏高、页根 padding
归零、首页列表边界下延）一次没跑。0.1.69 能去底色，是因为那版底栏还有真实高度。
- 修：`xianyu(act, bar, origBarH)` 增加原高度入参，`reserve` 依次取 nativeRow → bar → origBarH → 56dp。
- `releaseXy` 的 padding / bottomMargin 比较加 2px 容差（归零值常有 1~2px 误差）。
- 新增日志 `Dock:闲鱼占位高度=Npx（原生底栏 … / 归零前 …）`。

### 3. 闲鱼中间「卖」
真因同 2：底栏压扁后只在壳子树里找 `post_wrapper` 拿不到 → 返回 false → 落到
「按原生格子点中间那一格」，而发布键不在格子里，于是什么都不发生。
- `xianyuTapDirect`：壳里找不到 → 从 `bar.getRootView()` 整棵树里找；
- 命中后 `performClick`，返回 false（宿主挂的是 `OnTouchListener`）时补一次本地坐标 DOWN/UP；
- 仍认不到 → `xianyuFloatingTap()`：从根视图往「卖」那一格中心发一次（底栏压成 0 高时用
  `barOrigH` / `barZeroBottom` 折算位置），交给宿主自己的命中检测。依旧只发一下。

### 验证
- 本地 `gradle assembleRelease`（Gradle 9.7.1 / JDK 21 / SDK 37）通过。
- versionName 0.1.77 / versionCode 77 / module.prop 同步；签名与 0.1.76 同一把（可覆盖安装）。
- **未做真机验证**：抖音控件抬升与铺底、闲鱼两页底色、「卖」的实际响应都要装上确认。
  抖音现在有日志可查：`Dock:抖音控制器 清除线=…`（没有这条 = 桥接没被调到）。

## 0.1.78（2026-12-12）

用户两条：①拼多多底色回到去掉的那一版 ②「错过等一年」那一页一直闪。

### 1. 底色
- `Hosts.bandHardClear` 加入 PDD：按几何认「和底栏同框、整宽、带底色」的层，只摘背景。
- `Hosts.bandColorFix` 加入 PDD：放行「只装着底栏的包装容器」（≤4 子 View），只摘背景 drawable。
- 两条都不动子 View / 不改布局，避免喂 RN 页面重排。

### 2. 「错过等一年」一直闪
真因：冻结只挡了 200ms 轮询那一路（`maskBandLayers` 里的 `couponFrozen`），
**没挡 `onPreDraw` 里的逐帧守卫**。`SelfMask.stripGuard` 每两帧按几何把底栏那一带
整宽薄层背景摘一次；这一页是 RN 渲染、每帧重建实例 → 摘一次宿主重绘一次 = 一直闪。
- 修：`stripGuardOn()` 对「拼多多 + 领券页」直接返回 false，冻结覆盖到逐帧守卫。
- 冻结判据加固（原来只认文字含「券」，读不到退 `shownSelected == 3`，而那是聊天）：
  ① 选中格文字含券/领券 ② 五格第 3 格（下标 2）③ 页面出现「错过等一年」文案（1 秒探测一次，600 节点预算）。
  冻结日志带上判据来源。
- 领券页也不再走 `pullContentUnder` 铺底（改边距 = 重排 = 闪）。

### 验证
- 本地 `gradle assembleRelease` 通过（aapt2 走 `tools/aapt2-qemu/aapt2` 的 qemu 包装）。
- 0.1.78 / versionCode 78，签名同 0.1.77。
- 未做真机验证：其它页面的底色、领券页是否真的不闪，都要装上确认。日志关键字：
  `Dock:拼多多领券页已整页退回原生（…；判据=…）`。

## 0.1.79（2026-12-12）

用户追问「底色你恢复到 0.1.69 了？」—— 复核后确认 0.1.78 那一条对拼多多是空转：

- `maskBandLayers` 里 `Hosts.minimalSweep(pkg)`（= 拼多多）先 return，只做
  `clearBarSelfBg` / `clearBarHairlines` / `killBandLeaves`；
- `killBandHard` 的两个调用点都在这个 return 之后 —— 把 PDD 加进 `bandHardClear` 没有任何效果。

修：在 minimal 分支里补
`if (h.tick % 5 == 0) { killBandHard(h, bandP, sw0, sh0); clearBottomBandBgs(...); }`
（1 秒一次，只摘背景，不动布局 / 子 View）。领券页由 `couponFrozen` 在前面整页返回。

未验证：真机上拼多多各页底色是否真的去掉、领券页是否还闪。

### 0.1.79 补充（用户：「0.1.69 是解决底色了的」）

翻 0.1.69（65ab83f）源码对比确认：
- 0.1.69 的 `minimalSweep` 里也含拼多多，`bandHardClear` 也不含它 —— 所以底色**不是**清扫解决的；
- 0.1.69 拼多多走的是 `takeOverBand` 里的「按页铺一次底」：`pullContentUnder(h.bar, h, true)`
  （0.1.56/0.1.57 的做法），内容层铺到底栏下面 → 底栏那一带是真像素；
- 0.1.73 撤掉让位后，这段只剩在 `takeOverBandLegacy`（只有 `legacyLayout` 四家进得去），
  拼多多从那一版起**一次都没跑过** —— 这就是底色回来的真因。

本版：
1. `takeOverBand` 对拼多多直接调 `pddTakeOverBand()`（0.1.69 原样：pageKey + 1200ms 节流 + navStripPerPage，领券页跳过）；
2. `LiquidTabHosts.pdd()` 开头补 `suppressPddChrome(frame, bar)`：bar alpha=0 / bg / tint / foreground 全摘，frame 及其父层背景摘掉；
3. 0.1.78 的 `killBandHard` / `clearBottomBandBgs` 真正接进 minimal 分支（之前那条分支提前 return，名单改了等于没改）；
4. 逐帧守卫对领券页停跑（止闪），冻结判据三条。

## 0.1.80（2026-12-12）

用户：「核对一下拼多多有没有回退到 0.1.69 的逻辑」。逐句对完（0.1.69 = 65ab83f）：

- `pullContentUnder(force=true)` 本体：两版**逐字节相同**（6003 字符，diff 空）。
- `restoreLayoutPulls` / `pddPageKey` / `navStripPerPage` 的调用参数：一致。
- 差两处，都在拼多多这一条路上：

1. **视频格拦截**。0.1.69 的 `takeOverBand` 顶部有
   `hidesInVideo(pkg) && onVideoTabOf(pkg,h) → restoreContentPull + return`；
   0.1.79 只把 PDD 分支搬进了 `takeOverBand`，这道拦截留在了 `takeOverBandLegacy`，
   拼多多进不去 → 多多视频页被铺底、画面被拽长。已在 `pddTakeOverBand` 开头补回，
   并清 `pddPulledOnce`（退回首页常常是同一个 pageKey，不清账就不补）。
2. **还原顺序**。0.1.69 每 4 拍先 `restoreLayoutPulls` 再判断铺不铺；还原会把
   `contentPulled` 清成 false，而 `pddPulledOnce` 已是 true → 铺一次就被还回去、再也不补。
   0.1.80 明确**不**照抄：拼多多不进那条还原，只在视频格 / 领券页（`restoreCouponPage`）还原。

改：`GlassDockController.pddTakeOverBand`（+15 行）+ 两处注释；版本号 0.1.80 / 80。
未做真机验证。

## 0.1.81（2026-12-12）

用户实测：0.1.80 装上，拼多多底色还在。复盘 0.1.80 的说法，两处话说满了：

1. 「完全回退到 0.1.69」—— 只核对了铺底那一条路径（`pullContentUnder` 逐字节相同），
   清扫 / 遮罩 / 外壳压像素这些 0.1.69→0.1.80 全改过，没有逐条对齐，不能算完全回退；
2. 更要紧的是：`pullContentUnder` 只是给内容层套负 `bottomMargin`，宿主每次重排都会写回。
   `pddPulledOnce` 一旦为 true，同一页就不再补 —— 从 0.1.56 到 0.1.80 的「铺一次」
   都是铺上几帧后静悄悄失效。0.1.69 里那条 `restoreLayoutPulls → 判断铺不铺` 的顺序
   让这件事更彻底（铺一拍就被还原）。

改（`pddTakeOverBand`）：
- 每轮 `reapplyContentPull(h)`：只在值不同时写 `setLayoutParams`，不重排、不闪；
- `!contentPulled` 时按 1.2 秒节流重试铺底（内容层被换新 / 上次没铺成都能自愈）；
- 新增 `pddDiagAt` / `pddPullFailLogged`：10 秒一行 `拼多多铺底状态 已铺=… 记账层数=…`，
  铺不成单独报一行。

版本 0.1.81 / 81。未真机验证，等日志。

## 0.1.82（2026-12-12）

用户三条：①错过等一年/消息/个人中心底色「出现一下再消失」；②点多多视频 Dock 该消失、
翻视频保持消失、只有返回才回来；③一起改完再发行。

改：
1. `pddVideoLockStep` 状态机（进锁 / 读不到保持 / 明确回到别的格连续 2 拍才解锁 /
   进锁 800ms 不看解锁条件）；锁定期内不喂 `noteFlip`，熔断不会再放回 Dock。
2. `SelfMask.stripGuard(..., everyFrame)`：拼多多每帧扫（同帧摘），别家仍隔帧；
   同时给「允许容器」加回 `band.top - topSlack` 的上沿限制。
3. 撤回 0.1.78「错过等一年页停逐帧守卫」：录屏实测 127 帧显示那一页在守卫停着时
   仍 15~30Hz 整页翻（彩色 34% ↔ 0%），所以频闪不是守卫造成的；恢复守卫才有底色可摘。
4. 新增 `bandPaintState()` 探针（10 秒一行）：bar alpha / bar 背景 / 父层 / 祖父层 / rootSunk，
   用来定位那条「恒定纯白」。

未做真机验证。日志关键字：`Dock:多多视频 —— 进入即锁定隐藏`、
`Dock:多多视频 —— 已回到第 N 格`、`Dock:拼多多铺底状态 …`。

## 0.1.83（2026-12-12）

用户：「先确保闪没了，然后底色也要去除」。20:57 日志给出两条硬证据：

1. `底栏底色摘掉 底栏硬扫·容器 YogaLayoutV8 1280x159` 每 2~5 秒重来 —— 我们在摘 RN 节点的背景。
   Yoga 节点样式在 JS 线程，摘了会被重新套回来，而 RN 页整块提交 → 整页重绘 →
   录屏里 15~30Hz、每帧 ~45% 像素在变的频闪。
   修：`isProtected` 加 `yoga` / `react` / `hippo`。
2. `页=IsoOverlay` + `已铺=true` 但底色还在 —— 铺底选中了覆盖层，不是内容层。
   修：跳 `overlay` 类名；优先只认子树里有滚动容器的那块（`hasScrollableIn`）；
   补边距 400ms 节流（RN 页每帧写布局=每帧重绘）。

版本 0.1.83 / 83。未真机验证。

## 0.1.84（2026-12-12）

用户：「还是闪，而且底色偶尔会去不掉，去掉底色太慢了」。21:07 日志两条证据：

1. `底栏硬扫·容器 YogaLayoutV8` / `底部整宽底色 YogaLayoutV8` 仍在刷 —— 0.1.83 只保护了 stripGuard，
   killBandHard 与 clearBottomBandBgs 另有各一份实现。
   修：`SelfMask.rnLike()` 接进这两条路径。
2. `内容铺到底栏下面 … 第 1 层` 每 2~5 秒重来 —— 宿主换掉内容容器 → 重新铺 → relayout → 整块重绘。
   修：同一页最多铺 3 次，之后停手等换页。

版本 0.1.84 / 84。未真机验证。

## 0.1.85（2026-12-12）

21:15 日志：RN/Yoga 那几条已消失，只剩 `拼多多底栏外壳背景已摘 MainFrameContainerView`
每 1~3 秒重来。判定：摘整页大容器的背景 → invalidate → 整页重绘 → 剩下的闪；
而且摘掉露出白底、宿主写回变深 → 底色忽有忽无。

修：`suppressPddChrome` 不再摘 frame 及其父层背景，只压底栏自己。

版本 0.1.85 / 85。未真机验证。

## 0.1.86（2026-12-12）

用户点名参照实现 LiquidTab（big-dictator/LiquidTab）的拼多多。读过它的
`adapters/pdd/PddNavigationState.kt` + `PddAdapter.kt` + `TargetSpec.kt`：

- 它**不做任何页面背景清扫**；只压 PddTabView（alpha/bg/tint/foreground），
  外壳 MainFrameContainerView 不碰；
- 主内容只在 index 2（大促狂降价）/ 3（聊天）改成 MATCH_PARENT + bottomMargin 0，切走还原；
- `retainNavigationWhenNativeRowHidden(selectedIndex) = selectedIndex == HOME_INDEX`；
- 背景采样只取 mainContent；图标是自己截的原生位图。

我们的问题就是「一直在扫」：三条路径给 RN 节点摘背景 → 整块重绘 → 闪；铺底每次 relayout → 又闪。

改（0.1.86）：拼多多全部清扫关闭；pddTakeOverBand 不再铺底，改 pddContentInset（2/3 格让位一次）；
显隐加「原生底栏不在原位时只有首页保留」。

版本 0.1.86 / 86。未真机验证。

## 0.1.87（2026-12-12）

21:28 日志：`内容让位 开(2/3) ↔ 关(4/1)` 每 1~2 秒翻一次，`shownSelected` 抖动。
后果：每次翻转 = setLayoutParams + 2×requestLayout = 整页重绘（闪），让位也存不住（底色回）。

修：照 LiquidTab `PddAdapter.usesCommittedSelection` 加「稳定选中格」（连续 3 拍同值才认）
+ 两次改动间隔 ≥1.2s。

版本 0.1.87 / 87。未真机验证。

## 0.1.88（2026-12-12）

0.1.87 的「连续 3 拍同值」仍不够：21:29 日志里 shownSelected 0/2/3/4 乱跳，让位跟着开/关。

改：让位改成一次性幂等（找到就设 MATCH_PARENT + bottomMargin 0 + paddingBottom 0，
之后只在值不同时写，不还原、不看选中格）。多多视频判据改 name-only。

版本 0.1.88 / 88。未真机验证。

## 0.1.89（2026-12-12）

21:41 日志：`内容让位 … 只做这一次` 8 秒内打了 5 遍 —— 宿主每 2 秒写回布局，我们每 2 秒重写，
每次都是一次整页重绘。另有一条 `Dock 收起（…不在首页（第 1 格））` 是 0.1.86 那条判据误收。

改：让位按实例记账（WeakHashMap，一个容器只写一次，宿主改回也不再抢）；撤回「不在首页就收」；
恢复 10 秒探针并带上玻璃采样状态（stateNote：有帧/无帧、亮度、上移级数、是否已放弃）。

版本 0.1.89 / 89。未真机验证。

## 0.1.90（2026-12-12）

21:50 日志：`采样=无帧 亮度=255 说明=换区域 1280x468 / 1280x429` 交替。
判定：采样区每拍抖动 → setRegion 反复 releaseBitmaps + force → 永远采不到帧 →
玻璃画回退色（纯白）= 用户看到的「底色」。不是页面底色摘不干净。

修：setRegion 加容差（位置 <3px、尺寸 <8px 视为未变）。

版本 0.1.90 / 90。未真机验证。

## 0.1.91（2026-12-12）

21:55 日志：`采样=无帧 说明=换区域 1280x429` 一直不变成 ok —— 采集从未跑过。
查代码：pump() 只有 WxDockController 在调，原生宿主无人驱动 capture() →
玻璃永远无帧 → 画回退色 #EFF1F5（近白）= 用户看到的「底色」。

改：tick 里对原生宿主调 pump()；pump() 在无帧时强制采一次（静态页 drawCount 不变）。

版本 0.1.91 / 91。未真机验证。

## 0.1.92（2026-12-12）

22:02 日志：第一次 `采样=有帧 亮度=39 说明=ok`（1280x468），15 秒后变 `无帧 说明=换区域 1280x429`。
采样区底边在 468/429 间跳，每次跳都 releaseBitmaps + uiValid=false → 已采的帧被扔掉 → 回退白。

改：setRegion 不再扔位图；只差底边且 <60px 的抖动忽略、钉住旧值。

版本 0.1.92 / 92。未真机验证。

## 0.1.93（2026-12-12）

22:08 日志：`采样=有帧 亮度=39 说明=ok` 稳定 30 秒 —— 帧保住了，但采的是一片深色（外壳 #1a1a1a）。
原因：noteFrameFlatness（纯色就上移取景）只挂在 captureLive 回调里，画树路径没调用。

改：capture() 末尾调 noteFrameFlatness()，note 带「取景上移 N」。

版本 0.1.93 / 93。未真机验证。

## 0.1.94（2026-12-12）

用户：0.1.92 帧稳了但还在闪。判定：闪来自采样方式 —— content.draw(软件 Canvas) 会让
带硬件图层的 RN 页整块重绘，采一次闪一次。

改：拼多多改窗口直采（PixelCopy），取景上移一个底栏高度；修 setWindow 在 active 下不重启 liveTick 的 bug。

版本 0.1.94 / 94。未真机验证。

## 0.1.95（2026-12-12）

实测截图：底栏背后已经是页面自己的深色（没有白带），所以「底色」= 页面被重建时那一帧浅色空页。
最后一处每拍动页面的操作是 navStripPerPage（每 3 拍摘背景 + 补让位），参照实现没有这一步。

改：navStripPerPage 对拼多多直接 return。至此拼多多整条路「一个字节都不动」。

版本 0.1.95 / 95。未真机验证。

## 0.1.96（2026-12-12）

用户：只有首页去除了底色。根因：captureLive 只应用 autoShift，漏了 shiftY ——
0.1.94 给拼多多设的取景上移一直没生效，采的还是底栏那一条（纯色）。

改：窗口直采取景 = autoShift + shiftY。

版本 0.1.96 / 96。未真机验证。

## 0.1.97（诊断版，2026-12-12）

用户指出「几个小时了还没明白闪是什么」。停止修修补补，做一次对照：
拼多多只保留 bar alpha=0 + 静态玻璃；停掉让位、采样、逐帧压、导航条补给、所有摘背景。

判定：还闪 → 与清扫/采样无关；不闪 → 范围锁在采样/逐帧压，逐个加回。

版本 0.1.97 / 97。

## 0.1.98（2026-12-12）

用户：「那个仓库底色也去除了，也不闪，你不能照它的做？」。查实：SDK31+ 我们本来就走
「实时画进玻璃画布」（painter），但每帧画整棵内容树 → RN 页掉帧闪。

改：painter 先 clipRect 到玻璃矩形；恢复内容让位（0.1.97 诊断版关掉了）。

版本 0.1.98 / 98。未真机验证。

## 0.1.99（2026-12-12）

0.1.98 止闪（painter 每帧重画整页 → clipRect）。底色仍在：那几页列表没铺到底栏后面。
改：painter 对拼多多取景上移一个底栏高度（纯取景，不动页面）。

版本 0.1.99 / 99。未真机验证。

## 0.1.100（2026-12-12）

用户：首页也取不到背景了。原因：0.1.99 对首页也上了取景上移。
改：按投票取多数的格子判定，首页(0) 不上移，其它格(>=2) 上移。

版本 0.1.100 / 100。

## 0.1.101（2026-12-12）

用户：dock 也取不到背景了。原因：取景位移 276px > 玻璃高度 → 可见区域落到内容上方，画空。
改：位移归 0；状态行加 insets 几何（主内容底 / 底栏上沿 / 是否覆盖）。

版本 0.1.101 / 101。

## 0.1.102（2026-12-12）

日志坐标：主内容 h 2620→2395，底 2772→2547 —— 宿主改回高度，只盖住底栏 51px。
0.1.89 的「一个实例只写一次」导致不再补 → 底色回来。

改：去掉一次性限制，每轮发现不对就补（幂等写）。

版本 0.1.102 / 102。

## 0.1.103（2026-12-12）

用户：底色能去了，但顿一下才去、不闪、要把透明度恢复。
改：让位每拍确认（原来 4 拍一次）；painter 画完内容后叠薄雾面（深 8% 黑 / 浅 10% 白，只 PDD）。

版本 0.1.103 / 103。

## 0.1.104（2026-12-12）

用户：玻璃能不能恢复到以前那种。撤掉 0.1.103 的雾面叠加（那是我自己加的），玻璃回到 0.1.98 观感；
保留让位每拍确认（去延迟）。

版本 0.1.104 / 104。

## 0.1.105（2026-12-12）

用户：底色消失还要快一点。让位从 tick（200ms）搬到 onPreDraw（每帧），
延迟降到一帧；写入仍是「值不同才写」。

版本 0.1.105 / 105。

## 0.1.106（2026-12-12）

用户：玻璃还是不透明。原因：0.1.97 关了拼多多背景采集，只剩 painter；RN 页 content.draw 静默失败 →
层空 → 玻璃显示表面色。改：接回窗口 PixelCopy（位移 0），painter 与位图双路。

版本 0.1.106 / 106。

## 0.1.107（2026-12-12）

用户：以前 painter 能画上背景，别用会影响闪/底色的那条。撤回 0.1.106 的 PixelCopy，
拼多多只走 painter（实时画 + 裁剪）+ 每帧让位。

版本 0.1.107 / 107。

## 0.1.108（2026-12-12）

用户：还是获取不到背景。加诊断：painter 调用次数/失败次数进状态行。

版本 0.1.108 / 108。

## 0.1.109（2026-12-12）

日志 `画=8/失败0` 但玻璃纯色 → content.draw 静默失败。改为画 h.pddMainContent（照参照实现），
退回 content 兜底。

版本 0.1.109 / 109。

## 0.1.110（2026-12-12）

用户：以前的获取背景方法能不能用。可以 —— 以前就是位图采集（日志里 采样=有帧 亮度=39）。
改：拼多多 painter 置空，改回 backdrop 位图；采集重新打开（setActive + pump）。

版本 0.1.110 / 110。

## 0.1.111（2026-12-12）

用户：所有软件 dock 都取不到背景。原因：0.1.98 的 clipRect 是全局的，只在拼多多验证过。
改：裁剪只对拼多多生效。

版本 0.1.111 / 111。

## 0.1.112（2026-12-12）

用户要求：拼多多不要走通用路径。新增 PddPolicy.java，把拼多多的所有决策点集中到一处
（painter 与否、裁剪、画源、背景采集方式、让位、清扫跳过、alpha 节奏、取景位移）；
通用路径里 17 处内联判断全部改为询问 PddPolicy，行为不变。

版本 0.1.112 / 112。

## 0.1.113（2026-12-12）

用户要求：把所有软件分开。第一步落地：引入 HostPolicy / HostPolicies 注册表，
拼多多策略独立成 PddHostPolicy；通用路径 19 处内联判断改为询问策略，行为不变。

版本 0.1.113 / 113。

## 0.1.114（2026-12-12）

用户：为什么拼多多不能像闲鱼那样透明。差别是闲鱼走 painter 实时绘制，拼多多被我改成位图。
改：PddHostPolicy.usesPainter=true（画 mainContent），bitmapBackdrop=false。

版本 0.1.114 / 114。

## 0.1.115（2026-12-12）

用户：怎么还是获取不到背景，和闲鱼还有什么差别。差别只剩 clipRect。
改：PddHostPolicy.clipPainter=false，与闲鱼完全一致。若闪回来，再按玻璃窗口矩形重算裁剪。

版本 0.1.115 / 115。

## 0.1.116（2026-12-12）

用户：又闪了，哪个改动引起的。是 0.1.115 去掉 clipRect。painter 在这家两头不讨好（不裁=闪，裁=空）。
回到位图路径（0.1.110~113 实测有背景且不闪）。

版本 0.1.116 / 116。

## 0.1.117（2026-12-12）

用户：有个屁的背景。真因：位图模式无条件 setWindow → 窗口 PixelCopy 把玻璃自己拍进去。
改：仅 SDK<31 才走窗口直采，其余走画内容树（排除玻璃层）。

版本 0.1.117 / 117。

## 0.1.118（2026-12-12）

用户要求：保持背景的同时解决闪。
改：拼多多回到 painter（硬件画，不重绘页面）；裁剪按 windowRect(bar)（窗口坐标），
修掉 0.1.114 裁错导致「没背景」；用 painter 时不再 pump 位图采集。

版本 0.1.118 / 118。

## 0.1.119（2026-12-13）

用户：每个软件都独立。第一家搬拼多多：10 个 pdd* 方法从 GlassDockController 移到 PddDock.java，
纯搬迁不改行为；PddDock 自带 windowRect；通用类只剩接管/量几何/画玻璃。

版本 0.1.119 / 119。

## 0.1.120（2026-12-13）

拼多多最后两处通用类分支（videoTabByNameFirst / popupSlot）改走策略；
GlassDockController 里 Hosts.PDD.equals 归零。

版本 0.1.120 / 120。

## 0.1.121（2026-12-13）

用户选方案 A：背景保留、闪基本消失。让位从「每帧确认」降为低频：
未覆盖持续 800ms 才补一次，补完 1.5s 内不再写；onPreDraw 调用整段删除。

版本 0.1.121 / 121。

## 0.1.122（2026-12-13）

定论：闪 = painter 把页面实时画进玻璃。0.1.98 不闪是裁错了没画。
拼多多回位图路径（0.1.117 配置）+ 0.1.121 低频让位。

版本 0.1.122 / 122。

## 0.1.123（2026-12-13）

方案 A 落地：拼多多关闭所有画面采集（painter/位图/pump），玻璃用自身磨砂色；
让位恢复每拍即时确认。这是实测不闪的稳定态，代价是玻璃不透内容。

版本 0.1.123 / 123。

## 0.1.124（2026-12-13）

用户要求做 GPU 纹理改造。painter 改为 RenderNode 显示列表缓存：
内容变化（getDrawingTime 变化）才重录，其余帧只 drawRenderNode。
SDK<29 或异常时退回直接绘制。

版本 0.1.124 / 124。

## 0.1.125（2026-12-13）

RenderNode 缓存仍闪 → 结论：把宿主页面画进玻璃这件事本身就会让拼多多整页重绘。
退回方案 A（不采画面、磨砂玻璃、让位即时）。透内容与不闪二选一，定稿。

版本 0.1.125 / 125。

## 0.1.126（2026-12-13）

用户反馈 0.1.124「有内容没底色」，只剩闪。给 RenderNode 重录加 600ms 节流。

版本 0.1.126 / 126。

## 0.1.127（2026-12-13）

换方法：拼多多玻璃自身半透明（≤55%），不做任何采样/绘制。靠窗口合成透出页面。
不重绘 → 不闪；代价是没有磨砂模糊。

版本 0.1.127 / 127。

## 0.1.128（2026-12-13）

0.1.127 的 55% 不透明度把图标也变透明了，撤销。
改用低频位图采集（每 2 秒一次）提供背景；闪约 0.5Hz，画面最多旧 2 秒。

版本 0.1.128 / 128。

## 0.1.129（2026-12-13）

0.1.128 低频位图无画面且偏灰；0.1.127 的 55% 让图标变淡。两者撤销，回到 0.1.123 稳定态。
透出内容需改 IsoOverlay（表面/图标分离 + 纹理采样），另行安排。

版本 0.1.129 / 129。

## 0.1.130（2026-12-13）

用户要求把让位速度改回 0.1.105（每帧 onPreDraw 确认）。策略加 insetInPreDraw，
拼多多 true；contentInset 仍只在值不同时写布局。

版本 0.1.130 / 130。

## 0.1.131（2026-12-13）

照 LiquidTab：RenderNode 只录一次 + 挂 GPU 模糊效果 + 每帧只重放。
替代之前「每帧重画页面」的做法。

版本 0.1.131 / 131。

## 0.1.135（2026-12-13）

按页分流：错过等一年那页不画内容（不闪）；其余页走闲鱼的直接绘制（无 RenderNode/裁剪/effect）。
多多视频保持状态机隐藏。

版本 0.1.135 / 135。

## 0.1.152（2026-12-13）

腾讯先锋按 0.1.55 恢复：原样搬 takeOverBand55；删掉所有单独改动；比对出的唯一多余步骤
suppressChromeStructural 对该家跳过。

版本 0.1.152 / 152。
- 2026-12-26 只修 Muse 0.2.122（versionCode 322，本地未推送）：第5格没反应根因
  疑原生 tab 可自定义/置顶 space，固定枚举下标对不上；改格号认栏内 compose 顺序，
  A04 space 格按原样构造原生点击 lambda（X/2Lz）记下、点 Dock 直接 invoke，
  标签按原生实测同步。底色：导航栏色钩 Window.setNavigationBarColor 拦宿主写回
  不透明色、几何重算时重压透明、窗口背景清透明。对话框抬高 4dp：钩 testTag
  modifier（hatch-message-input）链尾追加原生 offset(0,-4dp)，只移位形状不变。
  其它家不动。真机未验，逐家6项仍未勾。
- 2026-12-26 只修腾讯先锋内容原生位置 0.2.123（versionCode 323，本地未推送）：
  四个界面滑到底最后一截滑不上来根因=藏栏高度归零后 ViewPager 伸到屏底、
  页下内边距又被清，内容末尾停在 Dock 后面。改 Pager 伸屏底+下内边距补回
  原生栏高56dp（页高/滑到底与原生一致）+Pager背景页面底色延伸，页根下内边距
  保留原生；日志加 Pager下内边距/页底原生位置验真。其它家不动。真机未验，逐家6项仍未勾。
- 2026-12-26 只修腾讯先锋中间+弹层导航栏填色 0.2.124（versionCode 324，本地未推送）：
  用户真机截图：中间+弹层「发现更多精彩玩法」底边停在导航栏上沿，导航栏
  那条透明透出后面页面；要求把上面的颜色填充下来、不改变弹层位置。新增
  TxfSheetNavFill 钩 Dialog.show，贴底全宽、缺口约等于导航栏 inset 的弹层
  才处理（居中对话框不碰），颜色取弹层底部实测背景色（纯色/渐变最底色，
  取不到记警告不编色），弹层窗口导航栏色设该色+decor 最底层同色带盖缺口，
  弹层位置/尺寸/边距不碰；每弹层实测一行日志。build.sh 白名单加该文件。
  其它家不动。真机未验，逐家6项仍未勾。
- 2026-12-26 只修丝目底色/Dock位置 0.2.125（versionCode 325，本地未推送）：
  用户真机：底色还是没去除、Dock位置下移。Dock下移根因=上一版丝目
  dockAtPhysicalBottom贴物理屏底，Dock压进导航栏那截；删该开关及
  UnifiedDock几何分支，Dock回全宿主统一位置。底色按旧版生效路子：
  content导航栏下内边距归零（监听器认身份防宿主顶掉重装）+祖先链
  下内边距清掉，宿主内容自己铺到物理屏底；container背景改用当前
  页根自己的背景drawable延伸、不再刷纯色（纯色条就是看到的底色），
  下内边距补55dp卡片原生位置不变；日志加内容底/屏高实测，没铺满
  明说没去净。其它家不动。真机未验，逐家6项仍未勾。
- 2026-12-26 只修 Instagram 认不到栏 0.2.127（versionCode 327，本地未推送）：
  根因=锚点写错类。拆官方包 460.0.0.45.74 主布局 layout/tab_bar 核对：
  底栏是 TouchInterceptorLinearLayout#tab_bar（横向贴底、格子程序添加）；
  FixedTabBar 是带文字和指示条的通用页签控件（fixed_tabbar_layout），不是
  底栏，旧锚点认它所以底栏永远认不到。改 InstagramSpec 锚点为
  TouchInterceptorLinearLayout + anchorId=tab_bar；原生只有图标没文字，
  noLabels=true 不拿无障碍描述顶标签。只动 Instagram，其它家不动。
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修腾讯先锋中间+弹层导航栏填充 0.2.128（versionCode 328，
  本地未推送）：用户真机底色又来了，位置就是+弹层填充导航栏那块。
  根因两处：填充带加在 decor 最底层，被弹层容器遮罩盖住；颜色取渐变
  drawable 最后一色，方向反时取到顶部色。改弹层底部实测像素取色（每弹层
  采样一次，采不到退回 drawable 且按方向取底色）、填充带放 decor 最上层
  只盖缺口不盖弹层、弹层到 decor 底时也设导航栏色、补窗口
  DRAWS_SYSTEM_BAR_BACKGROUNDS。弹层位置不动。其它家不动。
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse 三处 0.2.129（versionCode 329，本地未推送，
  叠在未推的 0.2.128 之上）：①底色还在——pill 背景只剥栏内一层，宿主
  容器（X/19G.A00 / X/10V.invoke）那层背景和渐变带没剥；背景剥除范围
  扩到宿主两层，纯色 X/2UG.A03 和渐变 X/2UG.A02 都剥，认方法带名字+
  首参 Modifier（同类 A00 第三参也是 long，只按参数个数会钩错）。日志
  分开报 pill/宿主/渐变剥的次数。②点第5格先跳第1格再到第5格——宿主
  切页前拿旧选中重画一轮把高亮拽回去；点格先乐观选中，900ms 确认窗口
  内只认目标格选中信号。③对话框没抬高没玻璃、中间消息抬高——offset
  放链尾只抬框内文字，改放链最外层整框抬 4dp；玻璃：对话框容器
  X/1Go.A01 期间纯色背景 alpha 改到 40%（sRGB 打包色才改），形状不变，
  框内按钮/附件背景同范围一起半透明。只动 Muse，其它家不动。
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修丝目底色/Dock上边缘颜色 0.2.130（versionCode 330，
  本地未推送，叠在未推的 0.2.129 之上）：用户真机底色还是在、首页
  卡片左右滑 Dock 上边缘有颜色。根因三处：①祖先链清理在 content
  就停，content 上面那层留的导航栏内边距没清，内容链短一截透窗口
  深色底 #100e1c（旧版日志实证的同一条，旧版靠祖先链拉满到 decor
  +导航 inset 归零生效）；②页根没背景时按系统深浅猜纯色刷条（丝目
  深色应用、系统浅色猜白），还读 container 上一页刷的色串页；③采样
  垫色全页都垫，首页滑卡时 Dock 上边缘带垫色。改：祖先链一路拉满
  到 decor（UnifiedDock 新增本家拉伸入口，记账拆时还，其它家不调用
  不受影响）；container 背景只认实测来源——页根背景→页根里整页
  背景层→窗口底实测色，猜色和串页读色删干净；采样垫色只垫动态/
  我的（视频面黑洞），首页不垫。日志加 container/root/content 底、
  decor 高、可见区底、导航 inset、背景来源、垫色与否，decor 没到
  物理屏底明说，不假报铺满。只动丝目。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube 首页评论被连带隐藏 0.2.131（versionCode 331，
  本地未推送，叠在未推的 0.2.130 之上）：用户真机：首页评论之前正常，
  上一版修 Shorts 评论隐藏后首页也和 Shorts 一样藏。根因：评论面板
  engagement_panel 首页普通视频和 Shorts 共用同一个，只认面板必然两边
  一起藏。改：Spec 加 hideSignalTab 本家口（默认 -1 哪格都算，其它家
  不受影响），YouTube 限定 Shorts 格(1)——选中 Shorts 开评论 Dock 全藏、
  关掉回圆；首页(0)开同名面板不藏，Dock 跟原生走恢复之前正常样子，
  首页+Shorts 收圆、无文字、第四格头像都不动。日志改报实测选中格和
  限定格、这次藏不藏，不再无条件报「Dock 全藏」。如实说明：从首页
  点进 Shorts 时选中格是否切到 Shorts 没真机实证，日志选中格一看便知。
  只动 YouTube。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube Shorts 控件抬高 0.2.132（versionCode 332，
  本地未推送，叠在未推的 0.2.131 之上）：用户点名 Shorts 界面控件
  抬高到 Dock 上方 4dp、包含最底部进度条，头像名称也抬高（覆盖此前
  七家视频区取消抬高口径，只覆盖 YouTube Shorts）。新增
  YoutubeShortsLift：锚点核对官方包 21.51.370 resources.arsc，
  进度条 reel_time_bar 在 reel_watch_fragment_root 内才处理，同页
  子树按 id 找头像/名称/操作/右侧控件容器（reel_player_info_panel、
  reel_right_byline_container(_row)、reel_player_footer_container、
  reel_bottom_action_bar(_container)、reel_control_group），不扫页面。
  抬高量实测：进度条自然底边量到展开 Dock 上沿（高64+离底8）上方
  4dp，同页控件同量抬、嵌套只抬最外层、整屏容器不抬；attach 后
  有界90帧、布局变化/切 Shorts 格有界复查，不轮询；原 translationY
  记账，detach/拆除还原。日志实测一行：抬高量、自然/目标底边、实际
  抬的容器、头像名称容器认到没有，认不到记警告。build.sh 白名单加
  YoutubeShortsLift.java。只动 YouTube。改动文件 javac 无自身错误
  （18 个报错全是既有 libxposed 依赖缺失）。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Instagram 弹层 Dock 隐藏 0.2.133（versionCode 333，
  本地未推送，叠在未推的 0.2.132 之上）：用户真机：首页/Reels 点评论区、
  分享、更多 Dock 都在，左上角+ 也一样。原生弹层盖住底栏，Dock 应跟
  原生全藏、不收圆，关掉回来（首页回 Dock、Reels 回圆）。改
  InstagramSpec.isHideSignal 认官方包 460.0.0.45.74 resources.arsc 核对
  存在的弹层容器 id（bottom_sheet_container(_view)、
  bottom_sheet_background_container、bottom_sheet_content_container、
  clips_bottom_sheet_fragment_transaction_view、compose_bottom_sheet_container、
  transparent_bottom_sheet_container），走 UnifiedDock 现有
  attach/visibility/detach 隐藏信号机制，不扫页面。UnifiedDock
  hideSignalVisible 加空容器排除（ViewGroup 无子 View 不算，防常驻空
  容器误藏；YouTube 评论面板开着必有子 View，不受影响），隐藏信号日志
  改报实测 id 名，不再写死「评论面板」。如实说明：弹层容器 id 是拆包
  核对存在、但哪几个在评论/分享/更多/+ 时真正出现没真机实证，日志
  「Instagram:隐藏信号出现 id=…」一看便知；若某弹层走别的容器，日志
  无此行就说明没认到。只动 Instagram。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Instagram Reels 底色去除+控件抬高 0.2.134
  （versionCode 334，本地未推送，叠在未推的 0.2.133 之上）：用户点名
  Reels 底色去除、控件都抬高（覆盖此前七家视频区取消抬高/不去底色
  口径，只覆盖 Instagram Reels）。根因：Reels 原生栏藏掉收圆时统一
  机制导航栏透明只在原生栏可见时压，宿主写回黑色导航栏色没人拦；
  页面里还有 clips_bottom_space_filler 留位层和 tab_bar_shadow 阴影条。
  新增 InstagramReelsLift + Spec 开 transparentNavOnCollapse（默认关，
  其它家不变）：收圆期间导航栏透明、写回不透明色改透明；每页清
  filler/footer_mask/navigation_bar 容器背景（拦截写回、拆除还原），
  filler 设不可见留位不画，tab_bar_shadow 清背景，内容容器底边没到
  屏底时拉满。控件：锚点核对官方包 460.0.0.45.74 resources.arsc，
  同页子树按 id 找进度条/作者/文案/媒体信息/UFI 右侧操作/回复栏/
  页脚容器，不扫页面；最低控件自然底边量到展开 Dock 上沿上方 4dp，
  同量抬、嵌套只抬最外层、整屏容器不抬；attach 有界90帧、布局变化/
  切 Reels 格有界复查，不轮询；原值记账 detach/拆除还原。日志实测
  一行：导航栏色、filler 高/背景、底色层、内容底边、抬高量、实际抬
  的容器、UFI/作者认到没有；锚点一个没认到记警告。build.sh 白名单
  加 InstagramReelsLift.java。只动 Instagram。真机未验，逐家6项未勾。

- 2026-12-26 只修 Instagram Reels 文案展开 Dock 隐藏 0.2.135
  （versionCode 335，本地未推送，叠在未推的 0.2.134 之上）：用户点名
  控件位置不变、文案展开 Dock 隐藏。InstagramReelsLift 认
  clips_caption_component 高度比收起基线长出 32dp 以上或超过 96dp、
  或 clips_expanded_author_info_component 出现为展开，文案挂布局监听
  高度变就复查；展开时经 UnifiedDock.setExternalHiddenExternal 全藏
  Dock（不收圆、挡板同藏），控件 translationY 原样不动、不重算抬高；
  文案收起高度回基线 Dock 按正常显隐回来（Reels 回圆），离开 Reels
  格/拆除解除隐藏。日志记展开/收起实测文案高和基线。只动 Instagram。
  真机未验，逐家6项仍未勾。

- 2026-12-26 删除腾讯先锋中间+弹层导航栏填充 0.2.136（versionCode 336，
  本地未推送，叠在 0.2.135 之上）：用户真机指出填充色块比底色
  还高，明确说不填充了。整套弹层填充删除：填充类文件删掉、腾讯先锋
  入口不再安装、构建白名单同步移除；腾讯先锋主界面去底色不动，其它家
  不动。真机未验，逐家6项仍未勾。

- 2026-12-26 只修腾讯先锋图标高亮跟随+首页/社群文字原生 0.2.137
  （versionCode 337，本地未推送，叠在 0.2.136 之上）：用户真机指出
  高亮没跟着走、文字有的绿有的不绿。拆官方包 8.0.0.7029501 核对：
  GamerBottomTabLayout extends CommonTabLayout，从不调
  View.setSelected，选中只在 mCurrentTab（getCurrentTab 可读），切格
  m(int,boolean) 里 q() 设 tv_tab_title 文字两态色+图标两态资源/APNG
  选中动画；统一机制扫 isSelected 永远扫不到，高亮停旧格，文字色按
  图标主色猜。新增 apps/tencentpioneer/TxfHighlight：选中读
  getCurrentTab 实测、钩 m 切格完成通知 Dock 同步+逐帧取图标两态、
  文字两态色读 tv_tab_title 当前色实测（首页/社群同口径，不写死不
  猜，+格没文字沿用上一份实测）；UnifiedDock Spec 加
  selectedIndex/labelColors 本家口（默认 -1/null 其它家不变），
  DockLayer/IsoDock/IsoOverlay/FallbackDock 加未选中文字色口（默认
  0 不推的家不变，拖动取样层走选中色）。build.sh 白名单加
  TxfHighlight.java。日志实测：切格 getCurrentTab 值、文字两态色值，
  读不到记警告。只动腾讯先锋行为。真机未验，逐家6项未勾。

- 2026-12-26 只修丝目首页卡片与底色区分 0.2.138（versionCode 338，
  本地未推送，叠在未推的 0.2.137 之上）：用户真机说把首页的卡片和
  底色区分好。根因：首页整屏卡片，页根直接子层里覆盖整页带背景的
  那层就是卡片层，上一版 resolvePageBg 把它当「整页背景层」复制到
  container 当底色，卡片底色刷满屏底、卡片边界和底色混成一层；整个
  container 一起垫 55dp，卡片底还进 Dock 后面。改法按旧版实证区分：
  首页底色只认页根背景/窗口底实测色，整页子层不再算底色来源；
  container 下内边距归零，页面根/背景层铺满物理屏底；卡片层单独认
  （页根里整宽够高、底边贴底的最小子层，最多下钻三层，不扫页面）
  加下边距，卡片底停 Dock 上沿上方 4dp，锚底按钮行跟着走，Dock 后
  只透页面底色；切走首页/换层/拆除还原卡片层原下边距，缺口超过
  220dp 判定认错层不硬抬。日志每页加报首页卡片层类名/下边距、卡片
  底与目标底实测，认不到或卡片底没停到目标上方记警告不假报。只动
  丝目，其它格口径不变。javac 改动文件零自身错误（仅既有 libxposed
  依赖缺失），完整编译/真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube 别人主页收圆 0.2.141（versionCode 341，
  本地未推送，叠在未推的 0.2.140 之上）：用户点名别人主页也要收成圆，
  并确认首页和 Shorts 有区分、一起修。首页上滑/Shorts 全屏仍按选中格
  0/1 收圆，Shorts 评论和首页搜索仍按专属 id 全藏、首页普通评论不藏，
  这套区分不动；别人主页可从任意格点进去，选中格不在 0/1 时旧判据
  原生藏栏只会让 Dock 消失。UnifiedDock 新增默认关的本家收圆信号口
  （登记/显隐/detach 复查，隐藏信号优先），YoutubeSpec 只认频道页头/
  频道导航祖先里面的订阅按钮（channel_subscribe_button(_container)/
  subscribe_button(_container)，id 核对官方包 21.51.370 resources.arsc），
  普通视频页订阅按钮无频道页祖先不算，自己主页编辑按钮不进；信号在场
  且原生栏藏掉时收圆，日志报实测 id 和选中格。只动 YouTube 判据，
  其它家默认无收圆信号。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse 底色/对话框/第五格 0.2.142（versionCode 342，
  本地未推送，叠在未推的 0.2.141 之上）：用户真机 0.2.135 后仍报
  Muse 老样子（底色在、对话框没抬高没玻璃、点第5格先跳第1格）。
  拆官方包 21.0.0.28.138 核对：底栏宿主 X/19G 与整条栏 X/1Fu.A05
  的 modifier 是父层建好传进来的，链里背景元素 X/39r 建链时不在
  IN_HOST/IN_BAR 范围内、范围剥除剥不到；新增 rebuildChain 用
  foldIn 收集元素摘掉背景元素重建链，进宿主/进栏前先摘，日志报
  链背景摘数量。对话框：testTag=hatch-message-input 是输入框里面
  文字层，旧版抬的是中间消息、框不动，已删 testTag 抬高钩子；改钩
  通用 Box X/11v.A03 只认内容 lambda=X/1E0（对话框整列），offset
  放链最外层整列抬 4dp、形状不变，链里背景元素换 alpha40% 拷贝；
  玻璃范围从 X/1Go.A01 扩到整列 X/1E0 与父 lambda X/1E1 的 invoke，
  框体背景在整列 compose 时建、旧范围圈不到。第五格：点格确认窗口
  原来目标格信号一到就清，宿主随后报的中间态第1格信号把高亮拽回
  第1格再到第5格；改窗口走满 900ms、期间只认目标格，SpaceTab
  key 按 space 格位置认。日志挂载行加链背景摘/对话框整框抬实测次数，
  窗口内忽略中间信号逐条记。只动 Muse 两个文件。javac 改动文件零
  自身错误（仅既有 libxposed 依赖缺失），完整编译/真机未验，逐家
  6项仍未勾。

- 2026-12-26 只修 Instagram 首页左上角+ Dock 隐藏 0.2.143
  （versionCode 343，本地未推送，叠在未推的 0.2.142 之上）：用户
  真机 0.2.135 后仍报首页左上角+ 时 Dock 还在。根因：+ 菜单不是
  评论/分享/更多那套 bottom_sheet 容器，拆官方包 460.0.0.45.74
  resources.arsc 核对，+ 是 universal creation menu
  （layout_universal_creation_menu），装在 action sheet
  （action_sheet_fragment/action_sheet_container）里，菜单内 id 有
  universal_creation_menu_instants/universal_creation_menu_story_
  highlight，上一版一个都没认。InstagramSpec 隐藏信号补认这三个
  id；UnifiedDock 隐藏信号实测改 isShown（连祖先看，预挂隐藏祖先
  里不误藏）、祖先显隐变化也复查、attach 日志报实测显示中与否
  不假报全藏。只动 Instagram 判据，其它家信号口径不变（isShown
  更严、只会少误藏）。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube/Instagram 长按拖动高亮跟手指 0.2.144
  （versionCode 344，本地未推送，叠在未推的 0.2.143 之上）：用户
  真机指出 YouTube 和 Instagram 长按高亮都没有跟手。根因与腾讯
  先锋/丝目同理：渲染层默认只拖选中胶囊那一格，手指落在别的格子
  长按拖时高亮纹丝不动；两家 Spec 之前没开 longPressDragWholeBar。
  YoutubeSpec/InstagramSpec 各开本家开关，整条 Dock 任意一格长按
  后高亮先跟到手指落点、再按手指位移走，松手切落点格（回调点
  原生格子、宿主自己切页），胶囊上同套手势、即时拖停用防打架，
  点按切页不变；YouTube 首页/Shorts、Instagram Reels 收成圆时
  不拖，评论/搜索/弹层全藏口径不动。UnifiedDock 注释同步四家
  点名。挂载日志记「长按拖动高亮=整条Dock跟手指」。只动这两家
  开关，其它家默认关行为不变。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse 图标不对/没有文字 0.2.145（versionCode 345，
  本地未推送，叠在未推的 0.2.144 之上）：用户真机指出 Muse 图标不对、
  没有文字。根因：图标按位置套固定顺序 aura_tab_*_outline_24，只有线框
  版、选中不换实心，且原图不带色直接画是黑的（原生靠 Compose tint），
  文字色跟着黑图标主色走，深色玻璃上黑图标黑字看不见。拆官方包
  21.0.0.28.138 核对：tab 枚举 X/1DA 每格自带 selectedIconRes/
  unselectedIconRes。改法只动 Muse：noteCell 读每格自己的两态图标
  资源 id（自定义 tab/置顶顺序不再错位，字段读不到退回按 tab 名拼
  官方资源名，space 格无图标资源只显文字不套错图标）；未选中线框、
  选中/拖动实心（setTabFills）；图标按玻璃深浅着色（选中全色、未选中
  七成），文字色显式推选中/未选中两色；每格图标文字签名变了才重推，
  日志逐格报 tab/标签/线框图/实心图实测 id，挂载行报五格标签。
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse Dock 没有文字 0.2.146（versionCode 346，
  本地未推送，叠在已发的 0.2.145 之上）：用户真机装 0.2.145 后仍报
  Muse Dock 没有文字。上一版只在挂载时推一次外观、文字色靠 pushTabs
  一次推送，attach 已有 Dock 时直接 return 不再重推，pushTabs 失败还
  被静默吞掉，文字没推上无从判读。改法只动 Muse 一个文件
  MuseDockController：labelsSnapshot 每格文字不许为空（原生标签没记到
  退回默认五格标签，渲染层空标签整格不画文字）；pushTabs 每次都带
  深浅外观、12sp 字号、选中/未选中两态文字色一起推，失败记警告不静默，
  文字签名变了记一行实测日志（标签/深色/两态色值/选中格）；挂载验真
  通过后再推一遍图标文字；回前台 attach 已有 Dock 时重推不直接 return。
  其它宿主不动。本机无 Java 无法编译验证，完整编译靠推送后 CI，
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse 原生没文字删文字+对话框抬高玻璃 0.2.147
  （versionCode 347，本地未推送，叠在未推的 0.2.146 之上）：用户真机
  纠正 Muse 原生底栏没有文字（0.2.145/0.2.146 误加文字），且对话框
  还是没抬高、没玻璃。删文字：Dock 只推五格空标签+原生图标，删
  MuseAssets.tabLabels、标签同步/文字色/字号推送，挂载日志报
  「文字=无（原生没文字）」。对话框没抬根因拆官方包 21.0.0.28.138
  实测：Box X/11v.A03 的内容 lambda 被 Compose 包装成 X/84W，真实
  对话框 X/1E0 在其 A01 字段里，上一版直接认 args[2] 类名永远认不到；
  改为解包装认 X/1E0/X/1E7（简化版），offset 仍放链最外层整框抬 4dp、
  形状不变。玻璃补齐背景路径：对话框范围内渐变背景 X/2UG.A02 色标
  alpha 压 40%、X/18J.A04 与 X/001.A0E 纯色背景 alpha 压 40%，范围扩到
  X/1E7/X/1EA 简化版，形状参数不动，日志计数只报真改到次数。
  只动 Muse 三个文件。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Muse 底色日志识别 0.2.148（versionCode 348，
  本地未推送，叠在未推的 0.2.147 之上）：用户真机报 Muse 底色
  还是没去除，并定「实在不行弄个日志识别」。改法只动 Muse 一个
  文件 MuseBarHook：①补剥之前没覆盖的两条背景路径——栏内/宿主
  期间 X/18J.A04（background+clip）与 X/001.A0E 纯色背景一并剥，
  不只剥 X/2UG.A03/A02；②日志识别：范围外每种背景（路径+颜色
  #AARRGGBB+调用方 X 类帧）只记一行「Muse:底色识别 路径=…
  颜色=… 范围=栏/宿主/对话框 调用方=…」，最多 40 种防刷屏；
  宿主/底栏 modifier 链元素类名也记一行，底色若不在 X.39r 里
  日志直接报出链里有什么。下一份日志即可定位底色到底哪条路径、
  哪个类画的，不再猜范围。真机未验，逐家6项仍未勾。

- 2026-12-26 只修丝目/腾讯先锋/YouTube/Instagram 长按拖动高亮
  跟手指 0.2.149（versionCode 349，本地未推送，叠在未推的
  0.2.148 之上）：用户真机装 0.2.145 后报四家长按还是没有高亮
  跟手。根因不在开关（四家 Spec 都已开 longPressDragWholeBar），
  在手势检测：整条 Dock 用 detectDragGesturesAfterLongPress，
  它等没被消费的按下，而每格 clickable 先把按下消费掉，长按
  永远触发不了，胶囊上那套同理被选中格 clickable 挡掉。改法
  只动渲染层手势（开关仍只开这四家，其它家默认关行为不变）：
  LiquidBottomTabs 整条长按拖改自写检测，Initial pass
  （clickable 消费之前）看事件，按下先不抢、普通点按照常切页，
  手指停够系统长按时间且没滑出 touchSlop 才接管，之后移动和
  松手在 Initial pass 消费，clickable 不补发点击（同格 300ms
  去重保留）；高亮起点按手指落点格、按累计位移走、松手切落点
  格、取消回原格，口径不变。胶囊上重复挂的那套长按拖删掉，
  只留主 Row 一处覆盖整条，免得两套同时拖、双重回调；胶囊
  即时拖对这四家仍停用。IsoOverlay 注释口径同步四家。本机无
  Java/Kotlin 无法编译验证，括号配平和接口签名对过现有代码
  （awaitFirstDown/PointerEventPass/viewConfiguration 均有现成
  用法），完整编译靠推送后 CI，真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube 首页/Shorts 点开评论 Dock 收成圆
  0.2.150（versionCode 350，本地未推送，叠在未推的 0.2.149
  之上）：用户真机装 0.2.145 报首页和 Shorts 点开评论 Dock
  都收成圆，首页一开始是对的、被改坏了改不回去。根因查清两层：
  ①上一版认的 reel_engagement_panel_overlay / search_fragment /
  search_results_chip_bar 按 aapt dump resources 核对根本不是
  :id/ 类型（只是布局名/字符串），永远认不到；engagement_panel
  又要求在 reel_ 祖先里面，评论面板不在 reel 层级里，信号
  永远不触发。②首页和 Shorts 共用同一套评论面板，靠选中格/
  祖先区分必然一边错，之前改了几回都是这个坑。改法不再区分
  首页/Shorts：UnifiedDock 加默认关闭的本家面板信号口
  isNoCollapseSignal（只有 YouTube 开，其它家行为不变），面板
  开着 Dock 不收圆、跟原生走——首页原生栏在 Dock 显示，
  Shorts/播放页原生栏藏 Dock 全藏，关掉评论恢复收圆/显示；
  隐藏信号（搜索/Shorts 评论层）仍优先全藏。YouTube 判据认
  四个真 id 并查过布局出处：app_engagement_panel_wrapper /
  app_engagement_panel（主界面 engagement_panel_layout 根层
  与内层，初始 GONE 打开才显示）、engagement_panel /
  engagement_panel_wrapper（播放页 NextGenWatchLayout 的
  engagementPanelId/WrapperId，初始 GONE）；全藏信号只留真 id
  reel_engagement_panel_overlay_root 和 search_edit_text，假 id
  和 hasReelAncestor 删干净；别人主页祖先假 id
  channel_header_v2_layout 改真 id
  channel_header_v2_layout_inflated。日志报实测：面板信号出现
  id/选中格/显示中/子View 数，面板开/关转换一行报原生栏
  显示/藏和选中格，不假报。只动 YouTube 判据和统一层默认关
  的信号口。真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube 别人主页/首页进 Shorts 逻辑 + 四家
  长按灵敏度 0.2.151（versionCode 351，本地未推送，叠在未推的
  0.2.150 之上）：用户澄清别人主页不是一进去就收圆，而是进去后
  Dock 逻辑和首页/Shorts 一样；首页里的 Shorts 入口点进去不是
  切 tab，逻辑也要和 Shorts 界面一样。拆官方包 21.51.370 布局
  核对：PivotBar 在 bottom_bar_container 父层里，宿主藏栏可能
  只藏父层，旧钩子只看 PivotBar 本身 setVisibility 就收不到；
  reel_watch_fragment_root 是 layout/reel_watch_fragment 根层，
  reel_watch_pager_view_pager 是播放页 ViewPager；subscribe_button
  在 channel_header_info(_v2/_with_sponsorship) 里，
  channel_navigation_container 是普通视频页 slim_owner 的层。
  改法：UnifiedDock 加默认关的本家口 followBarAncestors（只有
  YouTube 开，hostVisible 按 bar.isShown() 连父层实测，父层
  setVisibility 也同步）和 isForceCollapseSignal（只有 YouTube
  Shorts 根层开，根层实测显示中就收圆，不看选中格、不等原生栏
  变藏；评论/搜索仍优先全藏，关评论回圆，退出根层消失恢复）。
  别人主页信号补 channel_header_info 系列祖先、删普通视频页
  channel_navigation_container 祖先误认；信号在场不立即收圆，
  原生栏在 Dock 显示、滚动藏栏才收圆。显隐转换记一行实测日志
  （Dock 状态/原生栏/选中格/Shorts 根层/别人主页信号/评论面板），
  不假报。四家长按灵敏度（腾讯先锋/丝目/YouTube/Instagram，
  开关仍只开这四家）：整条 Dock 长按接管从系统长按时间降到
  180ms，横向拖出一小段立刻接管不再取消，纵向滑出才不抢；
  胶囊按手指绝对位置 snapValue 直跟、不走弹簧滞后，落点按手指
  最后位置算，快拖快松不丢格；普通点按不变，其它宿主不变。
  Java 改动文件 javac 无自身错误（18 个既有 libxposed 依赖缺失），
  Kotlin 本地无 Compose 依赖未完整编译，完整编译靠推送后 CI，
  真机未验，逐家6项仍未勾。

- 2026-12-26 只修 Instagram 首页左上角+ 日志识别 0.2.152
  （versionCode 352，本地未推送，叠在未推的 0.2.151 之上）：
  用户真机装 0.2.145 后首页左上角+ 时 Dock 还是在，问「没找到？」。
  上一版认的 action_sheet_container/universal_creation_menu_*
  三个 id 用 aapt dump resources 按 :id/ 类型核对官方包
  460.0.0.45.74 都是真 id、不是布局名冒充，但菜单实际容器可能
  不是这三个（可能换成 Compose/其它 sheet 容器）。改法按用户定的
  日志识别：新增 apps/instagram/InstagramPlusProbe.java（build.sh
  白名单同步），已认隐藏信号扩到官方包核对存在的同类 sheet 容器
  与 action sheet 行 id（sc_action_sheet_container、
  action_sheet_row_text_view、design_bottom_sheet、bottom_sheet、
  stacked/basel/custom/profile bottom sheet 容器、
  cds_bottom_sheet_screen_data 等），任一实测显示中且非空 Dock
  全藏；同时 attach 进来的候选容器（id/类名带 sheet/creation/
  menu/dialog/popup/modal，或无 id 的 Compose/Litho 层）记一行
  「Instagram:加号识别」日志（已认/候选未认、id、类名、显示中、
  子View、父链，布局后再记实测位置尺寸），同一种只记一次、
  最多 80 种防刷屏。候选日志只记账不参与显隐，不扫页面、不拿
  几何猜。只动 Instagram，其它宿主不变。真机未验，逐家6项仍未勾；
  装上后点首页左上角+ 再手动上传日志，看「加号识别」几行定位
  菜单实际容器。

- 2026-12-26 Dock 长按恢复默认 0.2.153（versionCode 353，本地未推送，
  叠在已发布的 0.2.152 之上）：用户说 Dock 弄成默认、问什么时候恢复。
  整条 Dock 长按拖机制整套删除（不是关开关）：四家 Spec
  （腾讯先锋/丝目/YouTube/Instagram）的 longPressDragWholeBar 开关、
  UnifiedDock.Spec 入口与挂载推送/日志、DockLayer/IsoDock/IsoOverlay
  的 setter 与状态、LiquidBottomTabs 的自写长按检测（180ms 接管/
  横拖接管/绝对位置直跟/松手去重）和 DampedDragAnimation.snapValue
  全部删干净，src 内零残留。恢复默认口径：所有宿主和 Muse 一样，
  只拖选中胶囊那一格（Kyant 原版 dampedDragAnimation 手势，按住
  胶囊直接拖、不用等长按，松手落最近格），普通点按切页不变，
  收成圆时不拖。本地无 Java/Kotlin 编译器，只做了括号配平和
  残留检查，完整编译靠推送后 CI，真机未验，逐家6项仍未勾。

- 2026-12-26 只修腾讯先锋底色 0.2.154（versionCode 354，本地未推送，
  叠在未推的 0.2.153 之上）：用户真机日志（0.2.152）导航栏透明、
  根背景已清、原生栏背景无，底色还在；实测 Pager 底 2644/2772、
  页底 2453、Pager 下内边距 56dp。根因：根容器停在导航栏内边距
  上沿，旧铺底 paveContentWithPaddingExternal 把下边距归零，屏底
  128px 没人盖、露窗口底色。改法只动腾讯先锋判据：TxfBaseColor
  改走新入口 paveContentToDecorBottomExternal，按实测缺口负下边距
  把 Pager 背景延伸到物理屏底、下内边距补回 56dp 加延伸量保页底
  原生位置不变、祖先链关裁剪防延伸段被根底切掉；缺口按已延伸量
  加当前实测算、逐帧自校正不累加。原边距/内边距/背景/裁剪记账，
  拆除还原。复查日志加报背景延伸 px，页底/内边距口径同步，没铺到
  屏底仍报没去净不假报。中间「+」弹层填充已删不恢复，内容原生
  位置、高亮/文字色、Dock 默认长按都没动，其它宿主不变。本地无
  Java 编译器，只做括号配平/残留检查，完整编译靠推送后 CI，
  真机未验，逐家6项仍未勾。

- 2026-12-26 看新日志修丝目卡片/Muse链背景 0.2.155（versionCode 355，
  本地未推送，叠在未推的 0.2.154 之上）：新日志（0.2.152 真机，
  05:06-05:07）只有丝目、Muse 两家。丝目首页底色复查没去净：
  首帧卡片层没认到，切回首页认到卡片层 t、下边距设 96dp，但
  60 帧后卡片底仍 2772、目标 2460，父层不吃下边距。改法只动
  丝目：首页复查帧数 60 延到 180 等卡片层出现；边距设满仍贴
  屏底时改高度让位（顶不动、底停 Dock 上沿上方 4dp），原边距/
  原高度记账、切走/拆除还原；复查日志加报父层类名和原高/现高，
  没到位仍报没去净。其它格口径不变。Muse 日志：对话框整框抬
  2 次、玻璃 4 次、pill/宿主背景已剥，但 modifier 链 fold 方法
  找不到、链背景摘 0 个，底色识别行全是范围外。改法只动 Muse：
  链元素收集从 fold 签名改字段遍历（外/内层字段递归展开到叶子），
  背景元素照旧摘除/玻璃拷贝，链元素类名日志保留，遍历为空记
  警告不假报。本地无 Java 编译器，只做括号配平/残留检查，完整
  编译靠推送后 CI，真机未验，逐家6项仍未勾。

- 2026-12-26 Instagram Reels 控件恢复原生位置 0.2.156
  （versionCode 356，本地未推送，叠在未推的 0.2.155 之上）：
  用户真机问 Reels 控件为什么抬高了、后面说了不要动，要求恢复
  原生位置。控件抬高整套删除（不是关开关）：InstagramReelsLift
  改名 InstagramReels，删控件容器清单/抬高量实测/translationY
  写入与记账还原，进度条/作者/文案/右侧操作/回复栏全部停原生
  位置、模块不碰；build.sh 白名单同步改名。只保留此前点名的
  Reels 底色去除（导航栏透明、filler/遮罩/导航容器清背景、
  内容铺屏底）和文案展开 Dock 全藏，日志改报「控件=原生位置
  未动」。其它宿主/其它界面没动。本地无 Java 编译器，只做
  括号配平/残留检查，完整编译靠推送后 CI，真机未验，
  逐家6项仍未勾。

- 2026-12-26 腾讯先锋底色恢复老办法 0.2.157（versionCode 357，
  本地未推送，叠在已发布的 0.2.156 之上）：用户真机说毫无变化、
  腾讯先锋之前去除过底色，问为什么不用老办法。0.2.154 的负下
  边距延伸新入口 paveContentToDecorBottomExternal 整套删除
  （UnifiedDock 方法本体删、TxfBaseColor 调用与背景延伸日志删，
  src 零残留，不是关开关）；恢复之前生效的清根容器背景 +
  paveContentWithPaddingExternal：Pager 下边距归零伸到屏底、
  下内边距补回原生栏高 56dp 保页底/滑到底原生位置、Pager 背景
  设页面底色。复查日志口径同步（Pager 底到屏底、页底原生、
  Pager 下内边距 56dp、根背景已清、导航栏透明才报通过，没到
  仍报没去净不假报）。中间「+」弹层填充已删不恢复，内容原生
  位置、高亮/文字色、Dock 默认长按都没动，其它宿主不变。
  本地无 Java 编译器，只做括号配平/残留检查，完整编译靠推送
  后 CI，真机未验，逐家6项仍未勾。

- 2026-12-26 丝目底色恢复老办法 0.2.158（versionCode 358，
  本地未推送，叠在未推的 0.2.157 之上）：用户真机说毫无变化、
  腾讯先锋之前去除过底色、丝目也是，要求用老办法。0.2.138
  首页单独 container 内边距归零+卡片层下边距、0.2.155 边距
  不生效改高度让位、首页复查延到 180 帧，整套删除（卡片层
  认层/边距/高度记账与日志卡片字段零残留，不是关开关）；
  恢复之前生效的五格统一口径：导航 inset 归零防顶掉重装、
  祖先链一路拉满到 decor、container 下边距归零伸到物理屏底、
  下内边距补回原生栏高 55dp 保页面/首页卡片原生位置、背景
  只认实测来源（页根背景→整页背景层→窗口底）延伸到 Dock
  后面、不猜纯色不串页，首页不单独处理。采样垫色只垫动态/
  我的、首页不垫不变；复查日志报 container/root/content 底
  与屏高、背景来源，没铺满仍报没去净不假报。其它宿主不变。
  本地无 Java 编译器，只做括号配平/残留检查，完整编译靠
  推送后 CI，真机未验，逐家6项仍未勾。

- 2026-12-26 只修 YouTube 首页/Shorts 收圆时机 0.2.159
  （versionCode 359，本地未推送，叠在未推的 0.2.158 之上）：
  用户把规则说清楚：首页和 Shorts 同一套，正常点 tab 切换进入
  首页或 Shorts 时 Dock 保持展开，不能一进去就直接收成圆；人在
  界面里上滑才收成圆。展开只有一个首页特例：Shorts 下滑展开
  恢复，首页下滑不自动展开，只有首页视频列表真正滑回最顶部才
  自动展开；点圆手动展开只是当下能用展开的 Dock，手动展开后
  只要下滑浏览就又收成圆（下滑滑到顶部时按顶部规则展开、不在
  到顶时收圆），上滑也照常收圆。首页点进 Shorts 和别人主页不受首页特例
  影响，刚进去不直接收圆，进去以后上滑收圆、下滑展开。根因
  两层：Shorts 播放根层一显示就强制收圆的旧判据，加上原生栏在
  Shorts 藏掉后按选中格收圆。改法：强制收圆判据整套删除
  （isForceCollapseSignal 入口、登记表、显隐分支，src 零残留，
  不是关开关）；恢复以前扫描时期的触摸方向信号，新增
  apps/youtube/YoutubeScrollCollapse.java 钩 Activity
  dispatchTouchEvent 只看不拦（旧 onHostTouch 同一条路，累计
  28dp 阈值，横滑占优放弃，按下点在 Dock 本体不判定），方向
  结果交给 UnifiedDock 默认关闭入口 scrollDirectionCollapse /
  isScrollCollapseSurfaceSignal / isScrollTopSignal，只有
  YouTube 开，其它宿主行为不变。Shorts 根层只认界面不收圆；
  切 tab/进出 Shorts/进出别人主页清滑动状态先展开；首页下滑
  只实测已登记的首页列表（候选 id results_recycler_view /
  results / results_view，按 :id/ 类型核对官方包 21.51.370）
  能不能再往上滚，到顶才自动展开，抬手后惯性到顶有界复查
  150/400/800ms，实测不到列表信号记警告不假装到顶。评论例外
  不变：首页评论 Dock 不收圆跟原生，Shorts 评论 Dock 全藏，
  关评论恢复打开前的圆或展开；首页搜索全藏不变；Shorts 控件/
  进度条抬高 4dp 没动；日志分开记点圆手动展开、手动展开后
  下滑收圆、滑到顶部自动展开三种实测状态。build.sh 白名单加
  YoutubeScrollCollapse.java。
  真机未验，逐家6项仍未勾；装上后重点看日志「滑动方向/首页
  下滑未到顶部/首页手动展开后下滑收圆/首页滑到顶部自动
  展开/点圆手动展开/首页列表
  信号出现」几行，核对认到的列表 id 是不是首页视频列表。

- 2026-12-26 只修 Instagram 首页/我的左上角+ 创建菜单 Dock 全藏
  0.2.160（versionCode 360，本地未推送，叠在未推的 0.2.159 之上）：
  用户要求把 Instagram 那个+也加进这一版：首页左上角点+打开创建
  菜单时 Dock 完全隐藏（不收圆），菜单关闭恢复打开前状态；我的
  页面同套+菜单同口径。旧路失败证据：0.2.143 认
  action_sheet_container/universal_creation_menu_*、0.2.152 扩充
  同类 sheet id 加日志探针，真机仍不隐藏。官方包 460.0.0.45.74
  布局是 Litho 二进制规格（layout 资源值 "L|..."，不是 XML），
  创建菜单实际容器没有可核对布局证据，继续猜 id 没用；被否定的
  universal_creation_menu_* 三个 id 已从 InstagramPlusProbe 已认
  信号删除（action_sheet/通用 bottom_sheet 保留给评论/分享/更多，
  不再冒充+菜单判据），加号识别日志探针保留定位实际容器。改认
  加号按钮本身点击信号，恢复以前扫描时期生效过的路：旧控制器
  onHostClick 钩 View.performClick before、靠描述含
  create/创建/新建认创建入口顶栏同帧收 Dock。新增
  apps/instagram/InstagramPlus.java（build.sh 白名单同步）：只看
  不拦 performClick/触摸/返回键，id=creation_entrypoint（官方包
  按 :id/ 核对存在）或描述含 create/创建/新建，且在顶栏里（祖先
  id 以 action_bar 开头或顶栏区 y<110dp，旧口径）才算+，底部
  中间创建格不在顶栏不误认；点+当刻 Dock 全藏。恢复靠实测菜单
  证据消失：已认 sheet 容器新出现、候选容器新挂上/新显示、
  bottom_sheet_camera_container（官方包真 id）有内容、主窗口
  失焦、原生栏被宿主藏掉，任一成立续藏并记证据；返回键/菜单后
  触摸/切 tab 提前复查，120 秒上限防锁死；点+后 3 秒一个证据
  都没实测到记警告并恢复避免误藏，靠加号识别日志行定位。只改
  Instagram 分类文件，未动共享层；其它界面底色、Reels 控件原生
  位置、Reels 收圆、评论/分享/更多弹层隐藏、文案展开隐藏都没动。
  真机未验，逐家6项仍未勾；装上后点首页和我的+看 Dock 是否全藏、
  关菜单是否恢复，日志看「加号点击实测/加号菜单实测开着证据=/
  加号菜单关闭 Dock恢复/加号识别」几行。

- 2026-12-26 Muse 对话框玻璃核查 0.2.161（versionCode 361，
  本地未推送，叠在未推的 0.2.160 之上）：用户问对话框玻璃是不是
  和 Dock 不太一样，并要求加进这一版、形状还是原来的。核查结论
  如实记：确实不一样，而且这一版没做到一样。Dock 是 Kyant 液态
  玻璃（独立类加载器覆盖层 drawBackdrop 采样宿主画面，vibrancy+
  blur 8dp+lens 24dp+容器色 alpha 0.4）；对话框此前只是把原有
  纯色/渐变背景 alpha 压到 40%，只有半透明，没有背景采样/模糊/
  折射/高光。卡点：对话框在 Muse 自己的 Compose 树里（类名全
  混淆 X.*，背景元素 X.39r/节点 X.39q），文字/按钮/输入都在宿主
  那一层；玻璃面板盖上去会盖住文字按钮，垫到宿主下面被整页内容
  盖住，模块 Kyant Modifier 也插不进宿主 modifier 链。这一版不
  擅自改形状、不套 Dock 胶囊：对话框外形/圆角/宽度/高度/内部
  布局保持原样，整框抬高 4dp 保留，背景仍原形状半透明；日志改
  说真话（「改半透明（不是Dock液态玻璃）」），新增原形状类名
  实测行和「液态玻璃未挂上」警告行，认到/抬高/半透明次数照旧
  记。下一版要做到一样得走宿主背景绘制节点那条路（节点绘制时
  按原形状画采样模糊），需要先定准节点坐标/形状裁切并真机验证，
  不能盲套。Muse Dock 五格无文字、底色、第五格、侧栏右移都没动。
  真机未验，逐家6项仍未勾；这一项不能算做完。

- 2026-12-26 Instagram 加号漏点补齐 0.2.162（versionCode 362，
  本地未推送，叠在未推的 0.2.161 之上）：讨论审 0.2.160 实现
  指出五处漏点，逐项核对都成立。①新鲜候选证据原来要求子 View
  数大于 0，Litho/Compose 叶子层会被空容器排除误杀后 3 秒误
  恢复；改只要求点击后新挂上/新显示、显示中且宽高大于 0，
  尺寸只记日志，常驻空容器靠点击前基线区分。②externalHidden
  原来加号和 Reels 文案共用一个开关，一边恢复会误放另一边；
  新增 apps/instagram/InstagramHidden.java 按来源记账（加号菜单/
  Reels文案），只放自己那份、都放掉才恢复，共享层口径不变、
  其它宿主不变，build.sh 白名单同步。③点菜单选项进创建页原来
  菜单证据消失立刻恢复会闪一下，120 秒上限还会打断长创作；
  改菜单证据消失先留 1500ms 交接宽限，宽限内相机容器有内容/
  原生栏被藏/新 Activity/已认 sheet/创建行任一出现换创建页
  证据继续全藏，退出以原生栏恢复显示且相机容器清空恢复；
  强证据不设上限，弱候选上限 30 秒记警告。④Litho/Compose
  点击不走 performClick 时触发会漏；加触摸兜底，attach 登记
  顶栏加号按钮本身，dispatchTouchEvent 只看不拦、落点命中已
  登记按钮实测 bounds 才触发，日志标触发来源，同一次点击
  performClick 与触摸兜底去重。⑤探针同一种只记一次可能点 +
  那刻没新行；加号点击后候选新挂上/布局实测按 t=+毫秒记行，
  证据行带 id/类名/父链/子 View 数/宽高/新挂上或新显示或
  常驻填内容区别。官方包调查合并：菜单本体是
  UniversalCreationMenuFragment 装进 BottomSheetFragment 呈现，
  根层 TouchInterceptorFrameLayout 无专属 id、子树 recycler_view
  找列表；universal_creation_menu_* 只是可选行 id 已删，
  action_sheet_container 与加号无关，creation_entrypoint 是
  QuickSnap 预览页入口不是首页加号、触发判据已删，触发只靠
  顶栏位置加 create/创建/新建描述认按钮本身，触摸兜底登记的
  也是这个顶栏按钮。菜单强证据收窄为 BottomSheet 候选层新
  出现/新显示且子树 recycler_view 有帖子/Reels/快拍等创建行，
  bottom_sheet_container/_container_view/_content_container 及
  prism 变体 bottom_sheet_content_view/bottom_sheet_contents/
  bottom_sheet_compose_view/bottom_sheet 作候选，sheet chrome
  常驻时复查内容从空变有/从隐藏变显示。混淆类 LX/0VT1 不钩
  当判据。只改 Instagram 分类文件，未动共享层；Reels 控件
  原生位置、其它界面底色、评论/分享/更多弹层规则没动。
  真机未验，逐家6项仍未勾；装上后点首页和我的+、点菜单选项
  进创建页再退出，日志看「加号点击实测/加号候选新挂上/
  加号菜单实测开着证据=/加号交接创建页证据=/全藏记账/
  加号菜单关闭 Dock恢复」几行。
  0.2.162 时序补记：加号隐藏是同帧触发，performClick before
  命中顶栏加号先全藏 Dock 再放行 Instagram 点击打开菜单，
  触摸兜底手指落下命中已登记按钮 bounds 就提前全藏、滑开/
  外抬起/取消恢复；菜单证据复查只维持和决定恢复，不做第一
  次隐藏，日志记隐藏时机=同帧触发，复查才藏记警告。
  0.2.162 钩子主路补记：加号改钩子为主、点击同帧预藏为辅。
  钩 BottomSheetFragment onViewCreated/onDestroyView 生命周期，
  命中后核对子 Fragment 原始名/子树 recycler_view/创建行，
  强证据成立才认定加号菜单开着，评论/分享/更多同类 bottom
  sheet 不误认；点顶栏加号同帧预藏防慢一拍，钩子命中确认
  维持，钩子销毁进交接宽限再恢复。LX/0VT1 只在原始名标注
  核对通过且不与主钩子重复时作辅助。钩子没挂上/类找不到/
  身份核对失败记警告退回点击加证据复查兜底，日志分开记
  点击预藏/钩子命中菜单开/钩子销毁/兜底恢复。

- 2026-12-26 长按拖动高亮跟手恢复扫描时期/设置页底栏手感
  0.2.163（versionCode 363，本地未推送，叠在未推的 0.2.162
  之上）：用户纠正他说的长按拖动高亮跟手是以前扫描时期那种，
  和 HoverBar 设置页自己的底栏（应用/主题/日志/关于四格）一样，
  不是 0.2.153 恢复默认的只拖选中胶囊，也不是主题预览 Dock。
  旧机制核查：扫描时期整条 Dock 可拖是 dampedDragAnimation
  手势挂容器 Row（旧克隆 8ca7b35d 删除整条拖之前），
  inspectDragGestures 按下即开始、无长按等待，拖动位移驱动
  胶囊；8ca7b35d 后改只挂选中胶囊。设置页底栏默认 Miuix
  官方 GlassNavigationBar（MiuixCoverageNavigationBar 镜像）：
  按下任意一格指示器先滑到那一格，横移过 touchSlop 后按
  grabOffset 跟手指绝对位置，松手按手指所在格切页；指示器
  边缘弹簧 leading 0.7/247、trailing 0.75/158、跟随
  1/1755、按压缩放 0.9。宿主 Dock 此前差在手势只挂选中
  胶囊（任意格按下不拖）、且 0.2.149/0.2.151 四家自写长按
  检测被格子 clickable 消费挡住/180ms 接管不灵敏。
  这次共享液态玻璃层 LiquidBottomTabs 统一恢复整条拖动：
  Initial pass 旁观按下任意一格、高亮先滑到按下格，横移过
  系统 touchSlop 接管并消费移动/抬起、按 grabOffset 跟手指
  绝对位置，松手按手指所在格走原生格点击同一回调切页
  （中间加号/头像格同理），300ms 内吞掉格子 clickable 的
  重复触发防切两次；普通点按不消费仍走每格 clickable；
  取消/抬起滑出按下格高亮回原选中格；收起成圆不拖、整颗
  圆只点开。胶囊层只绘制不再单独接手势，无模糊兜底同样
  整条拖。日志经 IsoOverlay onLog 记触发/落点格/松手切页/
  取消恢复。Muse 核对：Muse 宿主 Dock 与四家共用同一
  IsoDock/LiquidBottomTabs，此前 Muse 可以、四家不行不是
  选中格同步问题，而是四家被单独打开的自写整条长按检测
  被 clickable 消费挡住/接管不灵敏，Muse 没开那个开关、
  走默认选中胶囊拖所以按住选中格能拖；恢复后所有宿主
  统一任意一格按住拖、高亮跟手、松手切落点格，Muse
  已好的选中格拖动不改坏（按下选中格同样跟手）。
  只改共享液态玻璃显示层和 IsoOverlay 日志透传，宿主各自
  切页/显隐/底色/角标逻辑没动。真机未验，逐家6项仍未勾；
  装上后任意一格按住横拖看高亮是否跟手、松手是否切落点
  格、普通点按是否只切一次，日志看「长按拖动高亮跟手
  触发/落点格/松手切页/取消恢复」几行。

- 2026-12-26 底色压透明不动高度原则 + Muse 对话框玻璃垫底
  0.2.164（versionCode 364，本地未推送，叠在已发布 0.2.163
  之上）：山口定准所有宿主底色都按把底色层完全压透明处理，
  不动布局高度、不动内容位置；内容本来就在底色后面过去，
  去底色不靠改高度、缩卡片或延伸铺底猜。逐家仍按各自分类
  和点到点改，保护已确认没问题的地方；其它宿主后面逐家按
  这个原则审计，本批不顺手改所有宿主底色。
  本批只做 Muse 对话框：背景从 40% 不透明完全压透明（0%），
  底下垫和 Dock 同一套 Kyant 玻璃面板（vibrancy/blur 8dp/
  lens 24dp/表面 alpha 0.4），面板垫在宿主 ComposeView 下面，
  位置大小圆角按背景节点 X.39q.AEO 实测矩形与原形状 outline
  半径重建，形状还是原来的、不套 Dock 胶囊，整框抬高 4dp
  保留，文字按钮输入留在上面。挡住玻璃的页面底色层只压
  透明、不动高度位置，日志登记压的是哪几层。面板没确认
  画出/矩形偏差非零/实测过期一律回退原形状 40% 半透明并
  记警告，不拿半透明冒充液态玻璃。键盘弹起和多行变高靠
  节点每帧实测跟随。Muse Dock 五格无文字、底色去除、
  第五格直达、侧栏右移未动。真机未验，清单未打勾；装上后
  看「Muse:对话框实测/玻璃面板已垫/压完全透明层/回退」几行。

- 2026-12-26 丝目+腾讯先锋底色压透明不动高度 0.2.165
  （versionCode 365，本地未推送，叠在 0.2.164 Muse 对话框
  玻璃之上）：山口装 0.2.163 真机报告丝目和腾讯先锋底色还是在，
  并上传新日志（06:49–06:50，腾讯先锋五格/丝目五格/Muse）。
  腾讯先锋日志实测五格根背景已清、Pager 底 2644/2772、页底
  2453、Pager 下内边距 56dp、导航栏透明，2644 以下露的是祖先链/
  decor/窗口背景；丝目五格 container 拉满 2772、下边距 0dp、
  下内边距 55dp、背景来源=窗口底 0xff100e1c，动态/我的采样垫色
  也是窗口底色，涂的那条就是底色。两家删干净改高度/延伸铺底：
  腾讯先锋删 Pager 延伸+补内边距+刷页面底色，丝目删导航 inset
  归零+祖先拉满+container 边距内边距改写+涂窗口底色到 container
  和采样垫色。改按压透明不动高度：底色层逐层完全压透明（根/
  container/Pager/色带/祖先链/decor/窗口背景，登记拦截写回），
  原生栏只压背景和 alpha、栏高不归零，内容不延伸、边距内边距
  原生，页根背景是页面自己的不压只记日志。共享层只加默认关的
  pressTransparentBase 开关，丝目/腾讯先锋开，其它宿主行为不变。
  保护：腾讯先锋内容原生位置/高亮跟原生当前页/原生文字色/中间
  加号弹层不填充未动；丝目首页卡片原生位置/五格 Dock 位置/
  采样模糊未动（采样不垫色）。真机未验，清单未打勾；装上后看
  「丝目:底色复查通过(压透明不动高度)/腾讯先锋:底色复查通过
  (压透明不动高度)」两行，里面有压透明层清单和高度没改对账，
  没去净会记警告。

- 2026-12-26 Instagram 日志整段没有 + 加号返回恢复延迟 + Reels 底色
  0.2.166（versionCode 366，本地未推送，叠在 0.2.165 之上）：
  山口真机确认 Instagram 日志什么都没有、不是有段没加号行；点进
  左上角加号菜单 Dock 已隐藏，但返回后好久 Dock 才出现；随后追加
  Reels 底色，并提醒视频区压透明应该不行、不要盲目压。
  日志根因代码定准：作用域、包名分发、LogReceiver、ReceiverGuard
  和落盘名单里都有 Instagram；但入口/挂载/加号/探针行大多是 I 级
  流水，受记录总开关和按家名单过滤，入口安装在 Application 建好前、
  开关同步只在统一 Dock 认到原生栏后才跑，安装成功行同步前被吞；
  重写后 LogBus.writeAlways 入口心跳没有调用方。新增 Instagram
  自家 InstagramLog：入口有限重试发心跳（进程/总开关/按家名单是否
  含 Instagram），原生栏实测、加号隐藏/证据/恢复、探针和 Reels
  底色关键行绕过 I 级详细/按家过滤，总开关仍由接收端把关；10 秒
  没实测到原生栏记警告。探针不再先消费去重名额再记日志。
  加号恢复延迟根因：菜单钩子销毁和证据消失此前一律进 1500ms
  创建页交接宽限，再加 250/700ms 复查，普通返回被误伤；返回键
  还要等 400ms、触摸关闭等 550ms。改普通关菜单/返回即时恢复：
  钩子销毁、证据消失、候选层 detach/隐藏、返回键和触摸关闭都
  立刻复查；只有实测点过菜单选项或创建页证据已出现才允许交接
  保持隐藏。日志记隐藏/关闭返回/恢复时刻和延迟，超过 350ms 警告。
  Reels 底色不盲目压透明：先量视频/内容层底边、decor 底和底色层
  顶/底/高；视频铺到 Dock 后面才把 filler/footer_mask/
  navigation_bar/tab_bar_shadow 背景完全压透明，不动高度、内容和
  控件位置，删内容容器拉满和 filler 设不可见。视频没铺到 Dock
  后面时不压、不拉高，日志警告明说压了会露窗口黑底/空白。
  其它 Instagram 界面原生没底色不碰；Reels 收圆、文案展开隐藏、
  评论/分享/更多弹层隐藏口径未改。真机未验，清单未打勾；装上后
  打开 Instagram、点左上角加号、返回，再进 Reels，手动上传看
  「Instagram:入口心跳/原生底栏已实测/加号点击预藏/加号菜单关闭
  Dock恢复/Reels底色」几行。

- 2026-12-26 YouTube Shorts别人主页顶部展开 + Shorts停留30秒自动收圆 + Shorts控件抬高
  0.2.167（versionCode 367，本地未推送，叠在未推的 0.2.166
  之上）：山口定从 Shorts 进别人主页也改为划到顶部才展开；
  Shorts 界面本身展开停留 30 秒自动收成圆；真机 Shorts 控件都
  没有抬高。只改 YouTube Shorts 这三处，首页、非 Shorts 来源
  别人主页、评论和搜索口径未改。
  Shorts别人主页：刚进入 Dock 展开，上滑收圆，下滑没划到别人
  主页列表顶部不自动展开，划到顶部才展开，点圆手动展开后下滑
  又收圆（到顶除外）。来源按 Shorts 根层在场、选中 Shorts 格、
  或 Shorts 界面触摸落下后 3 秒内别人主页信号出现锁存；首页进
  别人主页不误认。顶部实测优先选与别人主页信号共同祖先最深的
  results 列表，canScrollVertically(-1)=false 才算到顶；列表没
  实测到记警告、不假报到顶。日志记来源 Shorts别人主页、方向、
  列表 id/共同祖先深/能上滚/到顶和 Dock 结果。
  30秒自动收圆：只在 Shorts 界面本身（Shorts 格或首页信息流点
  进 Shorts，日志分开记来源）Dock 展开时计时；离开 Shorts、进
  评论全藏、进别人主页、回首页、已收圆都取消不触发。Shorts
  上滑/下滑、点圆手动展开、刚进入、关评论恢复展开都重新计时。
  日志记计时开始/重置原因/取消原因/自动收起时刻。
  Shorts控件抬高：官方包 21.51.370 核对 reel_time_bar、
  reel_watch_fragment_root、footer/info/byline/bottom_action/
  control_group/right_dyn_bar 等 id 都是 :id/ 类型；footer 容器
  高 184dp。旧法只从单页子树 findViewById 首个候选、整屏容器
  静默跳过、抬完就停，宿主写回 translationY 或候选晚 attach/
  相邻页首个候选都会让真机看起来没抬。改 attach 登记全部控件
  候选，按同 Shorts 根、显示中、当前页纵向重叠筛选，嵌套只抬
  最外层，整屏 overlay/interactions 跳过并记原因；进度条底边
  目标为展开 Dock 上沿上方 4dp，头像/名称/文案/右侧操作栏/
  右下角同量抬、相对位置不变。宿主 setTranslationY 写回按原值
  加抬高量拦截；detach/离开 Shorts/Dock 拆除还原。日志记认到/
  跳过容器及原因、自然底边、目标底边、抬高量，抬高量 0、头像
  名称或右侧栏没认到记警告。真机未验，清单未打勾；装上后看
  「别人主页进入 来源=Shorts别人主页/Shorts别人主页下滑未到顶部/
  滑到顶部自动展开/Shorts自动收圆计时开始/停留30秒自动收圆/
  Shorts控件已抬高/没抬/抬高不全」几行。

- 2026-12-26 YouTube 首页划到顶部展开慢一拍
  0.2.168（versionCode 368，本地未推送，叠在未推的 0.2.167
  之上）：山口真机报告首页划到顶部了 Dock 展开有点慢一拍。
  只改 YouTube 首页顶部展开时机，Shorts、Shorts别人主页、首页
  上滑收圆、手动展开后下滑收圆、评论搜索、Shorts控件抬高、
  30秒自动收起未改。慢一拍来源代码定准：到顶判定此前只在
  下滑跨过 28dp 阈值时查一次，且触摸观察在宿主处理本帧滚动
  前触发、量到的是滚动前状态，列表在这一帧到顶也要等下一段
  位移；抬手惯性到顶则等 150/400/800ms 延迟复查（顺序排队
  实际约 150/550/1350ms）。改首页即时判定：下滑每一帧宿主
  分发完触摸后立刻量列表到顶，抬手后惯性逐帧量，列表一到
  顶部同帧展开；没到顶部仍不展开。Shorts别人主页仍走原抬手
  后有界复查，首页延迟复查只作兜底、走了兜底记警告。日志记
  首页下滑开始/到顶/展开时刻、触发到判定延迟、到顶到展开
  延迟，延迟超过 50ms 记警告。真机未验，清单未打勾；装上后
  看「首页下滑开始/首页滑到顶部自动展开/首页到顶展开延迟
  明显/走了抬手后延迟复查兜底」几行。

- 2026-12-26 YouTube 首页别人主页顶部识别不准确
  0.2.169（versionCode 369，本地未推送，叠在未推的 0.2.168
  之上）：山口澄清首页的别人主页顶部识别有点不准确，往下滑
  了一点还是识别的顶部。共用关系：首页与别人主页共用
  UnifiedDock.scrollTopMeasured 顶部量测；首页进别人主页此前
  根本不走顶部判定、下滑直接展开，列表离开顶部一点也像识别
  到顶部。只改首页进入别人主页这一处：接严格顶部判定，下滑
  没严格到顶不自动展开；Shorts 别人主页共用同一严格量测，
  首页本身仍只认能不能再往上滚、判据不变，其它来源别人
  主页下滑展开不变。严格口径：当前别人主页列表第一项位置
  为 0、第一项顶边贴住列表顶边加顶部 padding（差 2px 内）、
  且 canScrollVertically(-1)=false，三样齐才算到顶；只看
  canScrollVertically 在页头/顶部 padding/横向分类栏下会把
  离开顶部一点误判到顶。选列表优先与别人主页信号共同祖先
  最深且包含别人主页信号的列表，免拿底层首页列表误判。
  第一项位置/顶边量不到记警告并按没到顶处理，不假报顶部。
  日志记列表 id、第一项位置、第一项顶边、列表顶边、期望
  顶边、顶边差、能不能上滚和判定到顶/没到顶。真机未验，
  清单未打勾；装上后看「首页别人主页下滑未到顶部/滑到顶部
  自动展开/别人主页顶部严格实测没量到第一项位置/第一项没
  贴顶」几行。
- 2026-12-26 YouTube 首页别人主页顶部阈值按初始状态修正
  0.2.170（versionCode 370，本地未推送，叠在未推的 0.2.169
  之上）：山口发两张截图澄清，第二张刚进入的初始状态就是
  真正顶部（顶栏无小频道名，横幅、头像、左為大标题、订阅
  按钮、分类栏都在，Dock 展开）；第一张已经滑到横幅头像
  大标题订阅都上去、顶栏出现左為小频道名、只剩分类栏和
  为你推荐，Dock 收成圆。他说就是第二张滑到第一张那个
  样子才不会识别到顶部，等于初始就是顶部，下滑一点就已
  离开顶部。核对 0.2.169 不够：只量结果列表第一项位置 0、
  顶边贴列表顶、不能上滚；官方包 21.51.370 appbar_layout
  显示 channel_header 在 MainCollapsingToolbarLayout 的
  collapsing_header_container 里、结果列表外，页头滑离
  初始顶部一点时内层列表仍可能三样齐。只改首页进入别人
  主页顶部阈值：刚进入记 channel_header/
  collapsing_header_container 页头初始顶边/底边/高度作
  基准，下滑后页头顶边差超过 2px、底边或高度比初始少
  超过 2px、页头没贴父层顶部、或 action_bar_title 顶栏
  小频道名出现，就判定没到顶；回到初始位置才重新算顶部。
  日志记页头初始/当前顶边底边高度及差、父层顶边差、第一
  项位置、顶栏小频道名出现与否和判定结果；页头/基准量
  不到记警告按没到顶。首页本身顶部判据不变（山口：首页
  就是这样的没问题，只是返回到顶部慢一拍，0.2.168 已改
  时机）；Shorts、Shorts 别人主页展开规则不变，页头基准
  只开首页来源别人主页。真机未验，清单未打勾；装上后看
  「首页别人主页页头初始基准/首页别人主页下滑未到顶部/
  滑到顶部自动展开/页头顶边差/顶栏小频道名」几行。

- 2026-12-26 腾讯先锋/丝目窗口背景没拿到 + 一直闪
  0.2.171（versionCode 371，本地未推送，叠在已发 0.2.170
  之上）：山口上传 07:18 日志并补充一直闪。日志实测两家
  根容器/Pager/container/祖先/decor 都已压透明，但都写
  “窗口背景(没拿到Window 没压掉)”、底色复查没去净；腾讯
  Pager 底 2581/2772、丝目 container 底 2528/2772，内容
  原生位置没改。根因代码定准：旧 windowOf 只从 decor 的
  Context 链找 Activity，decor 的 Context 不是 Activity，
  两家恒拿不到。只改这两家各自 BaseColor/Entry：依次从
  原生栏、祖先链、decor 的 Context 链找 Activity，最后
  前台 Activity 兜底且 decor 必须同一对象才认；拿到后压
  窗口背景透明，日志记来源/原背景/压后复查，没拿到记
  每条尝试的 Context 类和原因。闪烁根子一并处理：旧复查
  60 帧逐帧对已透明层重复 setBackground(null)、导航栏/
  采样开关逐帧重写，反复 invalidate/重绘采样；改已透明
  层跳过重复压、窗口已透明跳过重设、导航/采样只首帧和
  每30帧重申。写回拦截：本家钩 Window.setBackgroundDrawable，
  宿主写回不透明窗口底色改透明并记次数和调用来源；层背景
  真被写回才重压并记层名，背景钩子吞掉的写回记增量次数。
  高度/内容位置不动，其它宿主不动。真机未验，清单未打勾；
  装上后看两家“窗口背景(拿到Window 来源=/窗口写回=/层写回=/
  背景钩子吞写回=/重复压跳过=/最近写回来源=”和底色复查行，
  并看还闪不闪。

- 2026-12-26 Muse 对话框没看见玻璃
  0.2.172（versionCode 372，本地未推送，叠在未推 0.2.171
  之上）：山口报告 Muse 玻璃没反应、没看见玻璃，指对话框
  位置根本看不到玻璃效果。没有新日志，按代码能定准的断点
  只改 Muse：①实测可能先于 underlay 监听就绪，静态页面
  节点不再重画时旧实测没人推、面板一直没画，监听挂上改
  重放新鲜实测；②面板确认画出后宿主不自动重组，背景工厂
  钩子不再跑，已 compose 的外框 40%/页面不透明底色盖住
  垫底玻璃，改绘制节点实测时节点级把外框/整屏页面底色
  节点颜色 alpha 压 0（原色记账过期还原，渐变 brush 压不
  了记警告明说可能被盖）；③外框认领只认同一 Shape 对象
  会漏（重组新对象），改同类+颜色一致也认；④面板已推后
  新 compose 页面底色也压透明。分段日志补齐：监听挂上/
  重放、矩形被闸挡下数值、coordinator 为空、屏幕未登记、
  面板已推、推了 1.2 秒没画出回报警告（underlay 在窗口/
  可见/尺寸）、采样已挂、压透明层逐层。形状原样、抬高
  4dp、文字按钮输入在玻璃上、Dock 无文字/第5格/侧栏未改。
  真机未验，清单未打勾；装上后看“监听挂上重放实测/对话框
  实测/面板已推给underlay/玻璃面板已画出/采样已挂/压完全
  透明层”几行，哪段断日志直接指出。
  同批修导航栏拦截：07:18 日志 Window.setNavigationBarColor
  是抽象方法钩不上（IllegalArgumentException），改钩具体
  实现类 PhoneWindow 同名方法，挂不上明说并靠控制器直接
  设透明加布局复查重压、记写回次数，不假报拦截已挂。

- 2026-12-26 Instagram 加号返回原生效果 0.2.173
  （versionCode 373，本地未推送，叠在未推 0.2.172 之上）：
  山口真机说加号返回这样做不到原生效果。07:24 日志证据：
  Instagram 日志已有，加号同帧预藏，关闭到恢复延迟
  31–32ms，但恢复方式=即时恢复、证据消失后 Dock 无动画
  跳出，所以不原生。只改 Instagram 加号返回：钩
  BottomSheetFragment onPause 和返回键按下作菜单关闭开始，
  关闭开始就让 Dock 淡入+从下方 28dp 上移 300ms，和菜单
  关闭同过程恢复；关闭开始信号没实测到时证据消失动画恢复
  兜底。点菜单选项/新 Activity 不提前恢复，动画后菜单
  证据还在超过 900ms 重新全藏防误露。日志记关闭开始、
  Dock 恢复开始、菜单消失和延迟。Reels 控件原生、Reels
  底色、caption 隐藏、评论/分享/更多弹层未改。真机未验，
  清单未打勾。
  同日志 Reels 底色卡住明说：视频/内容底边 2525、decor
  2772，filler 没认到，底色层位置为空，视频没铺到 Dock
  后面，压透明会露窗口黑底/空白，本批不假报修好。Muse
  日志对话框背景半透明回退、没有面板已画行，玻璃仍卡住，
  本批未改 Muse。

- 2026-12-26 YouTube Shorts控件没有抬高（0.2.170真机）
  0.2.174（versionCode 374，本地未推送，叠在未推的 0.2.173
  之上）：只改 YouTube Shorts 控件抬高，首页/别人主页/30秒
  收起/评论搜索未改。断点代码定准：旧法首帧几何没落定时算出
  偏小抬高量、容器认全就提前停，父层移动不触发进度条布局
  监听，抬高量冻结在小值，真机看起来没抬。改 attach 同步先
  抬一次（出现即在抬高位）、有界120帧逐帧还原重测重抬不
  提前停、Shorts根层布局变化也触发复查；目标仍是进度条底边
  停展开Dock上沿上方4dp，头像/名字/文案/右侧操作/右下角
  同量抬、相对位置不变，收圆按展开上沿算，离开Shorts/detach/
  拆除还原。日志逐容器记自然底/目标底/抬高量/抬后实测底，
  抬后没到位、没认到头像名称或右侧栏记警告。真机未验，清单
  未打勾；装上看「YouTube:Shorts控件已抬高/没抬/抬后底边
  没到位/抬高不全」几行。

- 2026-12-26 YouTube 首页别人主页还是上一版情况
  0.2.175（versionCode 375，本地未推送，叠在未推的 0.2.174
  之上）：山口真机报告首页进别人主页往下滑一点仍识别顶部。
  只改首页进别人主页顶部识别，首页本身判据、Shorts 别人
  主页、Shorts 控件、30 秒收起未改。官方包 21.51.370 核对
  channel_header/collapsing_header_container/action_bar_title
  都是 :id/ 类型，appbar_layout 里 collapsing_header_container
  collapseMode=none 在 MainCollapsingToolbarLayout 里。代码
  断点：旧法页头选择不看 isShown 可能量后台静态页头；订阅
  信号随页头折叠闪断时会掉回首页判据/普通别人主页下滑直接
  展开；基准重试无界可能晚记到已离开顶部的位置。改首页
  别人主页会话锁存（页头还在场就仍按首页别人主页严格顶部，
  不掉回首页/普通展开）、页头只认显示中且优先含显示中订阅
  信号、基准只在进入 2 秒内且没滑过方向时有界 30 帧记，
  晚记/认不到记警告按没到顶。日志记基准原因/进入后毫秒/
  重试帧/会话锁存/页头差值/小频道名/判定。真机未验，清单
  未打勾。

- 2026-12-26 YouTube Shorts 采样直接透出画面
  0.2.176（versionCode 376，本地未推送，叠在未推的 0.2.175
  之上）：山口报告 Shorts 采样有些时候会回到透明，纠正为
  直接透出画面，即 Dock 玻璃没模糊没折射、直接透出后面
  视频原画面。只改 YouTube Shorts 采样，首页别人主页判据、
  Shorts 控件抬高口径、30 秒收起未改。代码断点：painter
  换视频/页面回收时抛错后旧法停 5 秒，且采样区 drawWithContent
  在 painterOk=false 时不读 frameTick、重录不再触发，直透
  无模糊的那帧被钉住。改只给 YouTube 开采样保活：失效后
  120ms 重试重新挂采样，失效期间继续读 tick 触发重录，
  日志记「Shorts采样失效（玻璃直透无模糊，重新挂采样重试）」
  和「Shorts采样恢复」。其它宿主默认关、采样行为不变。
  真机未验，清单未打勾。

- 2026-12-26 YouTube 首页没在顶部下滑保持展开 0.2.177
  （versionCode 377，本地未推送，叠在未推的 0.2.176 之上）：
  山口真机报告首页没在顶部时下滑 Dock 还是保持展开。只改
  YouTube 首页下滑没到顶部这一处，首页顶部判据本身、别人
  主页、Shorts 未改。断点代码定准：下滑没到顶旧法只在
  展开原因=点圆手动时收圆，刚进入/滑到顶部等原因展开后
  下滑没到顶走保持展开分支。改首页没到顶下滑一律收圆/
  保持圆、不看展开原因；到顶仍自动/保持展开。日志记方向=
  下滑、是否顶部、Dock 前后状态和展开原因前；量不到列表
  记警告、是否顶部=未知且 Dock 前后不变，不假报。真机未验，
  清单未打勾。

- 2026-12-26 YouTube 首页手动展开后下滑不要收圆 0.2.178
  （versionCode 378，本地未推送，叠在未推的 0.2.177 之上）：
  山口纠正首页口径，收成圆后手动点圆展开再下滑保持展开、
  不要重新收圆；与上一条非手动展开没到顶下滑保持展开不对
  区分。只改 YouTube 首页这一处，修正 0.2.177 一律收圆过头：
  手动展开后下滑保持展开并保留展开原因（下滑到顶也不改掉
  手动原因），非手动展开没到顶下滑收圆/保持圆，到顶展开；
  首页上滑重新收圆后旧手动原因作废。别人主页/Shorts 未改，
  别人主页手动展开后下滑收圆口径不变。日志记方向、是否顶部、
  Dock 前后状态和展开原因前/后。真机未验，清单未打勾。

- 2026-12-26 Instagram Reels 底色按 Shorts 视频区办法
  0.2.179（versionCode 379，本地未推送，叠在已发 0.2.178
  之上）：山口决定 Instagram 也按 YouTube Shorts 视频区办法
  做。真机实测 Reels 视频/内容底边 2525、decor 底 2772，
  视频没铺到 Dock 后面，压透明透黑。只改 Instagram Reels
  底色这一处：单页子树认最大视频面（SurfaceView/TextureView），
  固定高加高、match_parent 负 bottomMargin 二选一拉到屏底
  到 Dock 后面（画面不变形、放大裁切，山口已接受），祖先
  裁剪关掉让视频面画过原页面底边，filler/footer_mask/
  navigation_bar/tab_bar_shadow 背景压透明，导航栏透明。
  只拉视频面不拉整页，控件保持原生位置不抬高；其它
  Instagram 界面不动。日志记拉前视频/内容底边、缺口、目标
  底边、拉后复查底边和是否到 Dock 后面、底色层和压透明层；
  没认到视频面记警告不假报。原值记账，Dock 拆除还原。
  真机未验，清单未打勾。

- 2026-12-26 Instagram 加号误伤其它两个界面 0.2.180
  （versionCode 380，本地未推送，叠在未推 0.2.179 之上）：
  山口真机报告 Instagram 那个 + 影响到其它两个界面的 +，
  其它两个本来好好的，现在也会跟着慢一拍。代码断点：旧判据
  只认顶栏位置加创建描述、不认界面，performClick、触摸登记
  和菜单钩子都会扩到其它界面顶栏加号，触发预藏和 300ms
  恢复动画。只改 Instagram 加号范围：收窄到首页格0和个人页
  格4顶栏左上角 action_bar_left_button，选中格、左按钮 id、
  左上角位置、顶栏位置、创建描述五重同时成立才触发；其它
  界面加号不登记、不预藏、不走恢复动画，保持原生同帧显隐。
  日志记界面、选中格、加号位置、按钮 id、是否触发隐藏。
  Reels 底色、弹层、文案展开未改。真机未验，清单未打勾。

- 2026-12-26 Instagram 加号影响面审计 0.2.181
  （versionCode 381，本地未推送，叠在未推 0.2.180 之上）：
  山口补充加号好像影响到了不少地方、不知道是动了其它地方
  还是怎么回事。逐文件对账 0.2.171-0.2.180：171 只腾讯先锋/
  丝目，172 只 Muse，173 Instagram 加号返回（InstagramPlus/
  InstagramHidden/UnifiedDock 动画恢复入口），174-178 只
  YouTube（共享 UnifiedDock 的 YouTube 门控逻辑），179 只
  InstagramReels 底色，180 只 InstagramPlus 收窄。没有证据
  显示 171-180 改了 Instagram 其它界面逻辑；影响面扩大来自
  加号逻辑本身：全局 performClick/attach/触摸/返回键旁观、
  BottomSheetFragment 全生命周期钩子、候选/已认 sheet 证据、
  300ms 恢复动画。0.2.180 收窄后仍定准误伤：菜单钩子先覆盖
  登记再判界面、后来弹层可顶掉已确认菜单；其它界面 bottom
  sheet 仍做身份核对；返回键/无关点击/候选显隐在全藏期间
  无条件触发复查或恢复；触摸落下每家界面都扫加号登记表；
  attach 对每个 View 做描述查找；加号描述认祖先、二级页左
  按钮可能误认；紧急复查会被已排晚复查挡住。只改 Instagram
  加号影响面收窄以上各处，首页/个人页加号同帧预藏和关闭
  动画恢复保留，Reels 底色/弹层/文案未改。仍定不准：选中格
  0/4 下二级页同 id 左按钮是否真机出现、已认 sheet 强证据
  会不会把评论/分享/更多维持成加号菜单、候选弱证据范围，
  靠新日志界面/选中格/按钮 id/父链和证据行对账，不猜。
  真机未验，清单未打勾。

- 2026-12-26 Instagram 加号只用精确钩子 0.2.182
  （versionCode 382，本地未推送，叠在未推的 0.2.181 之上）：
  山口判断 Instagram 那边只能用钩子，并担心不知道还能不能
  恢复以前的样子。审计结论：能靠删猜测恢复的是其它界面加号、
  其它弹层、返回路径和全进程旁观开销；不能靠删猜测恢复的是
  首页/个人页加号点击同帧预藏（钩子在 Fragment 生命周期才
  触发，点击到事务执行间隔由 Instagram 决定）和点选项进
  创建页的选项点击实测（改靠创建页证据交接）。只改
  InstagramPlus 整文件重写：删 performClick/触摸分发/返回键/
  attach/detach/setVisibility 全进程旁观，删加号按钮登记、
  点击位置/顶栏区/按钮 id/描述判据，删候选弹层/已认 sheet/
  创建行文字证据。只钩 BottomSheetFragment 与创建菜单本体
  X.0VT1（原始名 UniversalCreationMenuFragment 核对通过才钩）
  生命周期，BottomSheet 只认子 Fragment 本身是创建菜单；
  首页格0/个人页格4 原生选中格闸门保留，其它界面打开同一
  菜单不触发。onAttach/onCreate/onCreateView 执行前判定藏
  Dock（菜单 View 创建/绘制之前），最晚 onViewCreated；
  onPause 关闭开始动画恢复，onDestroyView 记消失。日志记
  钩子阶段/隐藏时刻/身份/是否触发隐藏。Reels 底色/弹层/
  文案未改。真机未验，清单未打勾。

- 2026-12-26 腾讯先锋+丝目底色恢复老办法 0.2.183
  （versionCode 383，本地未推送，叠在未推的 0.2.182 之上）：
  山口决定腾讯先锋和丝目压透明不行、用以前老办法。老办法
  证据：腾讯先锋 0.2.157 清根背景+Pager 下边距归零伸屏底+
  下内边距补 56dp 保页底原生+Pager 背景页面底色，旧扫描
  时期 takeOverBand/growContentToBottom 同为内容延伸铺底；
  丝目 0.2.158 祖先链拉满 decor+container 下边距归零伸屏底+
  下内边距补 55dp 保卡片原生+背景实测来源延伸，旧扫描时期
  SimuChrome/SimuWindowChain 窗口链拉伸+container 铺底，
  背景只同步整页实测纯色、取不到不涂窗口底色。只改两家：
  Spec 删 pressTransparentBase，入口删窗口背景钩子安装，
  两家 BaseColor 重写老铺底，压透明/窗口背景写回/祖先压色
  残留零（注释历史说明除外）；祖先拉满防根停导航内边距
  上沿。丝目首页卡片、腾讯内容靠补内边距保持原生位置；
  丝目采样只垫实测页色。其它宿主未改。日志记老铺底
  Pager/container 底、页底、下内边距、背景来源。真机未验，
  清单未打勾。
- 2026-12-26 Muse 底色 0.2.184（versionCode 384，本地未推送）：
  日志定准 pill/宿主背景已剥、导航栏透明，剩下栏/宿主/对话框
  范围外页面底部底色层旧代码只识别不压（找到没压掉，不是找不到、
  无写回证据）。按绘制节点实测几何压整宽贴边 Dock 带底色层
  （纯色/渐变，只压 alpha 不动高度），复查仍透明/被写回重压记日志；
  整页大层不乱压只记候选。回前台重压导航/窗口底色。
  对话框玻璃形状/抬高、五格图标、侧栏右移未改。真机未验，清单未打勾。
- 2026-12-26 YouTube 首页别人主页按 Shorts 别人主页同方式
  0.2.185（versionCode 385，本地未推送，叠在未推的 0.2.184
  之上）：山口真机确认 Shorts 别人主页已达到要求、保护不动，
  并确认首页进别人主页按 Shorts 别人主页现在方式做。只改首页
  进别人主页：删除初始位置严格认顶部整套（页头初始基准、
  顶栏小频道名否决、首页别人主页会话锁存及页头/小标题信号
  登记），首页/Shorts 来源别人主页统一量结果列表顶部——
  进入不收、上滑收圆、下滑没到列表顶部不展开、到顶部展开、
  手动展开后下滑再收。Shorts 别人主页、首页本身、Shorts
  本身未改。清单只 Shorts 别人主页画勾，首页别人主页真机
  未验不打勾。
- 2026-12-26 Muse 对话框玻璃整套删除+背景80%不透明
  0.2.186（versionCode 386，本地未推送，叠在未推的 0.2.185
  之上）：山口报告 Muse 对话框画玻璃不行，弹审批时对话框
  位置又多一层；先定背景80%不透明，后决定画的玻璃删掉。
  删除对话框玻璃面板整套：MuseComposerGlass 状态机、控制器
  underlay 第二玻璃层/采样/推送/过期检查、DockLayer/IsoDock/
  IsoOverlay 玻璃面板接口与绘制、build.sh 白名单项，残留
  grep 为零。审批叠层随玻璃面板删除应消失（面板采样含宿主
  审批 UI、宽下层背景节点可覆盖对话框实测矩形是叠层来源）。
  只保留对话框原形状、整框抬高4dp、背景保留80%不透明：
  纯色/渐变色标/modifier链背景元素/18J/001 五条路径统一
  原 alpha 的80%，不再完全压透明、不再40%回退；页面底色层
  不再为露玻璃压透明。底部底色带压透明、五格无文字、侧栏
  右移未改。日志记背景80%次数与路径。真机未验，清单不打勾。
- 2026-12-26 拖动高亮除 Muse 外其它软件不行修复
  0.2.187（versionCode 387，本地未推送，叠在未推的 0.2.186
  之上）：山口报告拖动高亮除了 Muse、其它软件还是不行。
  对照差别：Muse 控制器格数固定5、不频繁刷新、挂载时玻璃层
  bringToFront；其它宿主走 UnifiedDock，宿主 setSelected/
  setText/setImage/布局变化频繁 refreshSoon 推新图标列表触发
  重组，LiquidBottomTabs 整条手势 pointerInput 带
  tabsCount/isLtr/density 键、拖动动画 remember 带
  tabsCount/density 键，键变化重启手势/动画，外部旧选中同步
  还会把高亮拽回。修复只改拖动：手势 pointerInput 改稳定键、
  最新格数/方向/密度走 rememberUpdatedState，拖动动画不因
  格数/密度重建且范围可更新，拖动中外部选中先记下、取消才
  同步、松手以落点为准；拖动状态回调到 UnifiedDock，拖动中
  defer refresh/setTabs、结束补刷，几何不变不重推，挂载时
  玻璃层 bringToFront 与 Muse 一致，验真日志记渲染器类名。
  兜底 FallbackDock 此前只有点按、无拖动高亮，一并补整条
  按住横拖高亮跟手指、松手切落点格、取消恢复。设置页 Dock
  同 LiquidBottomTabs 口径：任意格按住、高亮先滑到按下格、
  过 touchSlop 跟手指绝对位置、松手切落点格、普通点按只切
  一次、收起圆不拖。各家底色/显隐未改。真机未验，清单不打勾；
  日志看长按拖动高亮跟手触发/落点格/松手切页/取消恢复。
