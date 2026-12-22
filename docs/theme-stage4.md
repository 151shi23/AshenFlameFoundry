# 主题系统 Stage 4 · 首页重定向 / 插件自绘导航栏 / 性能修复（宿主扩展）

Stage 3 让插件页签可以整页顶替内置页签，但真机使用暴露了三个问题：

1. **首页没有被替换**：`nav_graph` 的 `startDestination` 是 `page_all`，冷启动 / 进程恢复时页面仍由原生
   `buildPage(0)` 渲染；底栏虽然高亮插件「全部」，首屏内容却是原生首页。
2. **导航栏没有被替换**：底栏仍是宿主的 `LiquidGlassNav`（只是换成扁平样式），插件无法画自己的
   WeUI `weui-tabbar`。
3. **已替换页面容易卡死、点击不跟手**：切页时 Fragment 重建 → `PluginTabView.onDetachedFromWindow()`
   在主线程 `loadUrl("about:blank") + WebView.destroy()`，回到该页再新建 WebView 重载页面；
   回前台时 5 个存活页签同时 `hostHome()`（主线程同步算 blocks）+ 整页重绘；点击走同步 `hostRun`，
   WebView 的 JS 线程要等主线程跑完宿主动作；`hostPlaza()` 在桥线程里可能联网（连接 15s + 读取 25s）。

> 硬边界不变：插件停用 / 云控关闭后页签立即回到原生页面与原生底栏，`UpdateGateActivity` 仍是启动第一入口。

## 1. 首页重定向（`MainActivity`）

- `buildPage(index)`：内置页签若被插件页签 `replace`（`navPlan.replaced`），一律渲染顶替它的
  `PluginTabView`（按内部索引缓存）；即使导航落到 `page_all` 也不会出原生首页。
- `buildRoot()` 在 `addPluginDestinations` + 目的地监听之后调用 `redirectInitialDestination()`：
  当前目的地是被顶替的内置页签时，立即 `navigate` 到对应插件目的地（`popUpTo(nav_graph, inclusive=false)`，
  不把原生页留在返回栈）。
- `onDestinationChanged()` 用 `effectiveTabIndex()` 把被顶替的内置索引换算成插件索引：
  `currentTab`、`MwAiBus.pluginActive`、底栏选中位置都按插件页签处理（AI 全局浮层正常显示）。

## 2. 插件自绘导航栏

### 配置（任一命中即开启）

- manifest：`contributes.nav.bar = "plugin"`（或 `owner: "plugin"` / `pluginBar: true`）；
- 主题 JSON：顶层或 `nav` 子对象的 `bar: "plugin"`（`PluginNav.readConfig` 读取，`Plan.pluginBar`）；
- 主题 `styles["nav.bar"].mode = "plugin"`（或 `owner: "plugin"`，`MainActivity.pluginOwnsNavBar()` 读取）。

`PluginNav.signature()` 已包含 `pluginBar`，所以启停插件 / 换主题后 `onResume` 的签名比对会触发 `recreate()` 热切换。

### 宿主行为

- `applyNavBarStyle()`：开启时 `glassNav.setVisibility(GONE)`，`pageBottomPad = 0`、
  `MwInsets.bottomNavDp = 0`（WebView 铺到屏幕底部，由插件页自己给 tabbar 留位）；不跑图标解码线程。
- `setNavHidden()`：开启时保持原生底栏隐藏，不被 AI 面板的显示 / 隐藏重新显示。
- `navState()`（`MwUiHost` 新方法，返回 JSON）：
  `{ok, bar:"plugin"|"host", current, currentBase, items:[{index, base, token, title, icon, selected, plugin}]}`；
  `items` 就是 `navVisible()` 的可见页签顺序，`token` 取 `PluginNav.BASE_KEYS`（all/free/whitelist/about/plaza）。
- `navSelect(index)`：切页签，内部仍走 `selectTab(index, true)`（与原生底栏同一条路径）。

### 新数据桥（`PluginBridge`）

| 接口 | 说明 |
|---|---|
| `hostNav()` | 返回 `navState()` 的 JSON；插件页据此自绘 `weui-tabbar` |
| `hostSelectTab(index)` | 异步投递主线程后立即返回 `{ok:true,queued:true}`，不阻塞 JS 线程 |
| `hostRunAsync(action, key, url)` | `hostRun` 的异步版：主线程解析 `HomeIndex.find(key)` 后调 `host.run()`，立即返回；动作执行前后清宿主数据缓存 |

## 3. 性能 / 响应修复

| 位置 | 改动 |
|---|---|
| `PluginTabView` | `onDetachedFromWindow` 只 `web.onPause()`，不再 `about:blank + destroy()`；`onAttachedToWindow` 调 `web.onResume()/resumeTimers()`；新增 `destroy()` 由 `MainActivity.onDestroy()` 统一销毁；关闭多窗口 / 过度滚动 / 滚动条 |
| `MainActivity` | `pluginPageViews` 按内部索引缓存 `PluginTabView`：切页回来复用同一个 WebView（不重建、不重载、保留滚动位置）；`onDestroy()` 统一 `destroy()` |
| `PluginTabView.dispatchResume()` | 只通知 `isAttachedToWindow()` 的当前页签（不再 5 个页签一起重取数据）；通知前 `invalidateHostCache()` |
| `PluginBridge` | `hostHome` / `hostAbout` / `hostPlaza` 结果按 `home:tab:cat` / `about` / `plaza` 缓存；`hostRun` / `hostRunAsync` 执行后清缓存；`hostPlaza` 改调 `PlazaCatalog.loadCached()`（只读磁盘，不联网） |
| `PlazaCatalog` | 新增 `loadCached(ctx)`：只读磁盘快照，不联网、不写盘 |
| 插件页（微信主题 v4） | 点击用 `hostRunAsync`；自绘 tabbar 用 `hostSelectTab`；回前台数据 JSON 未变则不重绘整页；按压态用 `WX.press` 显式加 `weui-cell_active` |

## 4. 兼容性

- 旧宿主（≤5.64）不认识 `nav.bar=plugin` / `hostNav` / `hostSelectTab` / `hostRunAsync`：
  主题里 `styles["nav.bar"]` 仍保留 `style: flat`，旧宿主继续用扁平通栏底栏；插件页 `WX.refreshNav()`
  拿不到 `hostNav`（`NO_BRIDGE`）就不画 tabbar，`WX.run` 退回同步 `hostRun`。
- 新宿主（5.65+）加载旧版微信主题（v3）：`nav.bar=plugin` 不存在，走原扁平底栏，行为不变。

## 5. 验证

- `full-repo`：`gradle :app:compileDebugJavaWithJavac --offline` 通过。
- 微信主题 v4：`python build.py && python verify.py` → 0 错误（`微信主题-4.0.0.zip`，66 文件）；
  新增校验 `contributes.nav.bar=plugin`、主题 `nav.bar=plugin`、`styles["nav.bar"].mode=plugin`、
  三页含 `weui-tabbar`、`wx.js` 含 `hostNav/hostSelectTab/hostRunAsync/renderTabbar`。
- 无头浏览器（CDP 真 390 视口，浅色 + 深色）截图：首页 / 关于 / 资源页底部自绘 `weui-tabbar` 正常贴底、
  选中态为微信绿、内容不被遮挡；点击 cell 走 `hostRunAsync`、点击 tabbar 走 `hostSelectTab`、`affresume` 不重绘。
- 无设备连接，未做真机冒烟。

## 6. Stage 4.1（5.66）：插件页常驻层，切页零重载

### 问题
5.65 只是把 `PluginTabView` 按索引缓存、切页时不销毁，但插件页仍由 `NavHost` 的 `PageFragment`
承载：每次切页 `FragmentNavigator` 都会 `replace`，旧 Fragment 的 view 被摘出容器（`onDetachedFromWindow`
→ `web.onPause()`），新 Fragment 再把同一个 WebView 挂回去（`onAttachedToWindow` → `web.onResume()`）。
真机上 WebView 一旦 detach/attach 就会释放并重建渲染表面、整页重新栅格化，于是每次切页都白屏 1~3 秒、
按钮响应发卡。

### 修复
| 位置 | 改动 |
|---|---|
| `MainActivity` | 新增常驻层 `pluginLayer`（`FrameLayout`，位于 `nav_host` 之上、底栏/悬浮条/AI 浮层之下），插件页 WebView 全部 `addView` 到这里，始终 attached 在窗口上 |
| `MainActivity.buildPage()` | 插件页签目的地只返回透明占位 `View`，不再把 `PluginTabView` 交给 Fragment，WebView 不随 Fragment 生命周期 detach/attach |
| `MainActivity.onDestinationChanged()` | 新增 `syncPluginLayer(idx)`：插件页签只切 `visibility`（目标 `VISIBLE`、其余 `GONE`），内置页签整层 `GONE`；切页后调 `PluginTabView.onShown()` 通知页面刷新底栏选中态 |
| `MainActivity.preloadPluginPages()` | 当前页稳定显示后每 350ms 预热一个其余插件页（GONE 状态加载），首次切过去零等待 |
| `MainActivity.onDestinationChanged()` | 原生底栏 GONE（插件自绘）时不再写 `glassNav` 的 Compose 状态 / `refreshBackdrop()`，省掉每次切页的重组 |
| `PluginTabView.dispatchResume()` | 改为 `isShown()` 判断当前可见页签（常驻后所有 WebView 都 attached） |
| `PluginTabView.onShown()` | 新方法：`evaluateJavascript` 派发 `affshown` 事件（`window.__affShown()`），只刷底栏选中态，不重取数 |
| 微信主题 v4.0.1 | `wx.js` 新增 `WX.onShown`；`renderTabbar` 记录页签表 key，表未变时只切 `weui-bar__item_on` class、不重建 `innerHTML`；三页注册 `WX.onShown(renderNav)` |

### 验证
- `gradle :app:compileDebugJavaWithJavac --offline` 通过；`python build.py && python verify.py` → 0 错误（`微信主题-4.0.1.zip`）。
- 无设备连接，未做真机冒烟；真机验证点：切页无 loading、无白屏，点击 cell 立即出现按压态并触发动作。

## 7. Stage 4.2（5.67）：修复 Navigation back stack 恢复崩溃

### 问题
真机日志（12-21 / 12-22）反复出现启动即崩：
`IllegalStateException: Restoring the Navigation back stack failed: destination 1/2/4/5 cannot be found from NavGraph`。

Stage 4 的 `addPluginDestinations()` 用 `View.generateViewId()` 在运行时给插件页签分配目的地 id
（每次冷启动从 1 递增，正好对应日志里的 1/2/4/5），并导航到这些动态目的地、写进 NavController 的
back stack 存档。进程重建 / `recreate()` / 配置变化时，`NavController.setGraph()` → `onGraphCreated()`
先从存档恢复 back stack，但此刻 `buildRoot()` 里的 `addPluginDestinations()` 还没执行，graph 只有
XML 的 5 个静态目的地，`findDestination(id)` 找不到 → 直接抛异常。

### 修复
- `MainActivity.onCreate()`：调用 `super.onCreate(cleanNavSavedState(savedInstanceState))`，
  新增 `cleanNavSavedState()` 从保存状态里移除 `android:support:fragments`（FragmentManager 的
  fragment / NavController back stack 存档）。MainActivity 的 FragmentManager 只承载 `nav_host`
  一个容器，页面本体都是普通 View，清掉它不丢用户状态；NavController 每次从 `startDestination`
  干净起步，再由 `redirectInitialDestination()` 落到插件首页、`onDestinationChanged()` →
  `syncPluginLayer()` 同步可见 WebView。
- 从根上断绝「存档里的动态目的地 id 在新进程里找不到」这一类崩溃（含 5.65/5.66 遗留的坏存档）。

### 验证
- `gradle :app:compileDebugJavaWithJavac --offline` 通过；release 构建见 5.67 产物。
- 无设备连接，未做真机冒烟；真机验证点：反复杀进程 / 切深浅色 / 装插件触发 recreate 后不再崩溃。
