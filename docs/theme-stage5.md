# Stage 5（5.67）：隐藏水印字段 / 公告弹窗微信风格 / 新年主题兼容 / 崩溃修复

## 1. 崩溃修复（Stage 4.2，也在 5.67 内）

真机日志 12-21 / 12-22 反复出现 `IllegalStateException: Restoring the Navigation back stack failed:
destination 1/2/4/5 cannot be found from NavGraph`，启动即崩。

- 根因：Stage 4 的 `addPluginDestinations()` 用 `View.generateViewId()` 在运行时给插件页签分配目的地 id
  （每次冷启动从 1 递增），导航到这些动态目的地后写进 NavController 的 back stack 存档。进程重建 /
  `recreate()` / 配置变化时，`NavController.setGraph()` → `onGraphCreated()` 先从存档恢复 back stack，
  但此刻 `addPluginDestinations()` 还没执行（它在 `buildRoot()` 里），graph 只有 XML 的 5 个静态目的地，
  `findDestination(id)` 找不到 → 直接抛异常。
- 修复：`MainActivity.onCreate()` 调用 `super.onCreate(cleanNavSavedState(savedInstanceState))`，
  `cleanNavSavedState()` 从保存状态里移除 `android:support:fragments`（FragmentManager 的 fragment /
  NavController back stack 存档）。MainActivity 的 FragmentManager 只承载 `nav_host` 一个容器，页面本体
  都是普通 View，清掉它不丢用户状态；NavController 每次从 `startDestination` 干净起步，再由
  `redirectInitialDestination()` 落到插件首页、`onDestinationChanged()` → `syncPluginLayer()` 同步可见 WebView。

## 2. 插件字段：是否隐藏背景水印

- `PluginManifest` 新增 `hideWatermark`（`"hideWatermark": true` 或 `contributes.hideWatermark: true`）。
- `PluginUi.hideWatermark(Context)`：任一已启用插件声明即 true；插件停用 / 云控关闭插件系统后立即失效。
- `WatermarkView.attach()` 开头检查：`PluginUi.hideWatermark(activity)` 为 true 时不再挂水印
  （`MainActivity` 与 `ExportActivity` 都走这里）。
- 微信主题 v4.0.2 manifest 写 `"hideWatermark": true`，默认隐藏。

## 3. 公告弹窗微信风格

- 主题 JSON `styles["dialog"].style = "weui"`（微信主题 v4.0.2 默认写入；旧宿主忽略）。
- `AnnouncementCenter.show()` 检测到 `weui` 时按 WeUI dialog 风格绘制：
  - 12dp 圆角卡片，白底 `#FFFFFF` / 深色 `#191919`，无描边；标题居中 17sp 粗体、正文 15sp 灰
    （`#808080` / `#A0A0A0`），左右 24dp；
  - 底部发丝线 + 文字按钮：≤2 个横向并排（中间竖发丝线），≥3 个纵向堆叠；主按钮微信绿 `#07C160` 加粗，
    次按钮深色文字，ripple 按压态；
  - 正文超过 45% 屏高才滚动；窗口宽 `min(屏宽×0.8, 320dp)`、高度自适应；
  - 保留原公告能力：标题链接、正文可选中 + Linkify、内嵌视频 WebView、`copy:` 复制按钮、`url:` 打开链接、
    默认「知道了」、关闭后标记已读并排队弹下一条；
  - 不调用 `MwViews.styleDialog()`（避免 `adaptDialogTexts` 把灰正文改黑），只套 `MwDefaultFonts.applyTree`。

## 4. 兼容新年主题（节庆）

- `PluginBridge.themeJson()` 新增 `festivalAccent`：主题包 accent 覆盖 accent 时，节庆原始强调色单独保留。
- `PluginTabView.refreshThemeNow()`：宿主主题 / 新年主题切换时主动把 `__AFF_THEME__` 推给常驻插件页；
  `MainActivity.refreshThemeViews()` 遍历 `pluginPageViews` 调用。
- 微信主题 `wx.js`：
  - `WX.applyFestival(tok)`：`tok.festival=true` 时用 `festivalAccent || accent`、`bg`、`text`、`gilt`
    覆盖 `--weui-BRAND / --weui-LINK / --weui-BG-0..4 / --weui-FG-0..3 / --weui-FG-HALF / --wx-gilt`
    （同时写在 html 与 body 内联样式上，优先级高于 WeUI 变量块），并打 `data-wx-festival`；非节庆移除覆盖恢复微信绿；
  - `WX.readTheme(tok)` 支持直接传令牌，`affthemechange` 事件带 `detail` 时整包重读（深浅色 + 节庆一起生效）；
  - `wx.css`：节庆下 tabbar 发丝线用鎏金色半透明、顶栏底部细线。
- 微信主题 `styles["nav.bar"]` / 主题 accent 保持微信绿（非节庆默认），节庆期间页面自动换朱砂 / 鎏金 / 宣纸 / 玄黑。

## 5. 5.68：真机日志遗留崩溃加固

日志里 12-10 ~ 12-20 的历史崩溃在当前源码已大多重构/修复（LocalPlayerActivity 已改 Compose；
ExportActivity 两页已补 `R.id.page_export / page_convert`；`MainActivity.startActivity` 已做 file:// → FileProvider），
5.68 再做三处防御性加固，杜绝同类崩溃：

- `MainActivity.startActivity()`：`ACTION_VIEW` 的 `file://` Intent 若文件不存在或 FileProvider 转换失败，
  直接吞掉这次跳转（不再「catch 后原样放行」——Android 7+ 即使文件不存在也会在 `prepareToLeaveProcess` 抛
  `FileUriExposedException`）。
- `ExportActivity.rebuildModelAndConvertPages()`：改为**先 build 新页、成功后再移除旧页**；build 抛异常时旧页仍在，
  不会留下 `pageExport / pageConvert == null`。`showPage()` 对所有页面字段判空（null 时退回 `pageWorld`），
  任何一页缺失都不会再 NPE。
- `MwSharedView.playReturn()`：缩略图 `BitmapDrawable` 的 bitmap 若已被回收（内存预警 / 新一次截图替换），
  直接放弃反向动画返回 false（调用方安全 finish），不再让 `ViewPropertyAnimator` 画到 recycled bitmap。

## 6. 5.69：修正 Navigation back stack 恢复清理（5.67/5.68 清理 key 不对）

真机 5.68 日志仍出现 `Restoring the Navigation back stack failed: destination 1 cannot be found`，位置
`MainActivity.onCreate` → `super.onCreate(...)`。原因：AndroidX Fragment 1.6 的 `FragmentManager` 把
fragment 状态注册成 **`SavedStateRegistry` 的 provider**（key `android:support:fragments`），实际数据存在
Activity savedInstanceState 的 `androidx.lifecycle.BundlableSavedStateRegistry.key` 子 Bundle 里，
而不是 savedInstanceState 顶层 —— 5.67/5.68 只 `remove("android:support:fragments")` 顶层 key 等于没删。

5.69 的 `cleanNavSavedState()` 改为：复制 `SavedStateRegistry` 子 Bundle，移除其中的
`android:support:fragments`（以及 `android-support-nav:fragment:navControllerState`），再写回。
这样 `FragmentManager` 恢复时 `consumeRestoredStateForKey` 返回 null，NavHostFragment 全新创建，
NavController 没有 back stack 可恢复，不会再抛该异常。

## 7. 5.70：微信主题资源广场入口打通

微信主题资源页（plaza.html）点「本周精选 / 全部资源」调用 `WX.openPlaza()`：
`openTool('plaza')` 优先、`hostRun(1,'plaza')` 兜底。但「plaza」不是 HomeIndex 条目
（`HomeIndex.find("plaza")` 返回 null，HomeIndex 条目 key 是中文标题归一化值），
于是两个路径都失败，资源广场打不开。

- `PluginBridge`：新增 `isPlazaKey(key)`（plaza / 资源广场）与 `openPlaza(ctx)`（按
  `PlazaFlags.on()` / `legacyUi()` 打开 `PlazaActivity` 或 `PlazaLegacyActivity`）。
- `openToolStatic()`：命中 plaza key 时直接打开资源广场，返回 `{ok:true}`；云控关闭返回 DISABLED。
- `hostRun()` / `hostRunAsync()`：`action=1` 且 `HomeIndex.find` 为 null 时，plaza key 走 `openPlaza()`。

## 8. 5.71 / 微信主题 4.0.4：资源广场改为微信主题

资源广场原先点击后跳原生 PlazaActivity（Compose 深色界面），破坏微信主题观感。改为插件页内
用 WeUI 组件完整呈现资源广场（搜索 / 分类 / 列表 / 详情弹层 / 下载 / 收藏 / 打开）。

- 宿主 `PluginBridge` 新增桥：`hostPlazaCats()`（大分类）、`hostPlazaItems(query,category,page)`（每页 30 条、
  只读磁盘缓存，支持搜索与分类过滤）、`hostPlazaItem(id)`（详情）、`hostPlazaFav(id)`（收藏）、
  `hostPlazaDownload(id)`（后台下载后立即返回）、`hostPlazaOpen(id)`（FileProvider 打开已下载资源）。
- 微信主题 `pages/plaza.html` 重写：WeUI 搜索栏（weui-search-bar）+ 分类 tab（wx-tabs）+ 资源列表
  （weui-media-box_appmsg）+ 详情半屏弹层（weui-half-screen-dialog，含下载 / 收藏 / 打开）+ 自绘 tabbar。
- `wx.css` 增补弹层样式；`verify.py` 的 plaza 页面组件要求同步为实际使用的 WeUI 组件。
