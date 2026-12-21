# 主题系统 Stage 3 · 插件页签整页接管（宿主扩展）

Stage 2 只能改原生界面的「皮肤」（令牌 + 9 个样式槽位 + 底栏配置），页面骨架仍是宿主的。
Stage 3 让插件页签可以**整页顶替**内置页签：宿主不画标题条、底栏换成扁平通栏、插件页用
WeUI HTML 画整页，并通过新增的数据桥拿宿主数据、把点击交回宿主 `run()` 放行。

> 硬边界不变：插件停用 / 云控关闭后页签立即回到原生页面，`UpdateGateActivity` 仍是启动第一入口。

## 1. 页签：`contributes.tabs[]` 新增字段

| 字段 | 说明 |
|---|---|
| `fullBleed: true`（或 `chrome: "none"`） | 不画宿主「页签名 + 插件来源」标题条，WebView `MATCH_PARENT` 铺满页签区域，由插件页自己画顶栏 |
| `replace` | Stage 2 已有：顶替内置页签（`all` / `free` / `whitelist` / `about` / `plaza` / 内置标题 / 索引） |

`PluginTabs.MAX_TABS` 4 → 8（内置 5 个页签全部可被顶替，再加 3 个余量）。

`PluginTabView`：

- 两种模式都挂 `window.AFFPlugin`（`PluginBridge`），`onPageFinished` 推送主题令牌
  `window.__AFF_THEME__` 并派发 `affthemechange` 事件；
- `load()` 给页面附加查询参数 `?tab=<顶替的内置索引>&title=<页签名>`（按标题匹配 全部/免费/白名单功能/关于/资源），
  多个页签共用一个页面模板（首页三档）时由页面按 `tab` 取对应档位数据；
  同时 `bridge.setTabInfo(baseIndexOf(tab), tab.title)` 把页签身份写进桥，页面优先调 `AFFPlugin.hostTab()` 读取
  （WebView 复用同一 URL 时 query 可能滞后，桥值始终是当前页签的真实身份），`?tab=` 只作回退；
- `LIVE` 弱引用表 + `PluginTabView.dispatchResume()`：`MainActivity.onResume` 调用，对所有存活页签
  派发 `window.__affResume()` / `affresume` 事件（登录态 / 云控 / 主题变化后重取数据）；
- `onDetachedFromWindow` 清理 bridge / web / LIVE。

## 2. 数据桥（`PluginBridge`，Stage 3 新增）

全部在 UI 线程同步执行（`onUiSync` + `CountDownLatch` 4s），返回 JSON 字符串：

| 接口 | 返回 |
|---|---|
| `hostTab()` | `{ok:true, tab:<顶替的内置索引>, title:<页签名>}`；非页签场景 `tab=-1` |
| `hostHome(tabIndex, categoryIndex)` | `{ok, tab:{index,title,heroTitle,hint,stats,searchHint,categories[]}, blocks[], labels:{allTools,searchResults,clear,empty,emptySearch,askAi,search}, ai, aiSearch, aiCard, update}`；`tabIndex` 仅 0/1/2，数据已按档位 / 云控 / 登录过滤 |
| `hostAbout()` | `{ok, meta:{title,hint,stats}, sections:[概览,社区,诊断,鸣谢], blocks[]}`，每块带 `section` 0..3（与 `MwScreens.aboutSectionOf` 同规则） |
| `hostRun(action, key, url)` | 把点击原样交回 `MwUiHost.run(action, item, url)`；`action=1`（打开条目）时用 `HomeIndex.find(key)` 解析 item，找不到 `NOT_FOUND` |
| `hostAi(text)` | `AiAccess.allowed` 通过才 `MwAiBus.prefill` + `MwAiBus.open=true`，否则 `AI_LOCKED` |
| `hostApp()` | `{ok, name, version, versionCode, dark, accent}` |
| `hostPlaza()` | `{ok, enabled, submitUrl, count, featuredTitle, featured[≤6]{id,title,summary,author,cover,typeLabel,sizeText}}` |

`MwCell` 序列化（`cellJson`）：`title, sub, badge, badgeColor, value, paragraph, note, noteColor,
actionLabel, primary, action, url, key, index, icon, tint, row`（`row = iconRes != 0`，用于关于页工具行判定）。

## 3. 底栏：扁平通栏（`styles["nav.bar"]`）

- `GlassBottomBar` 新增 `flat / flatBg / flatHairline` 参数：`flat=true` 时整条贴底、纯色底 + 顶部 0.5dp 发丝线，
  不画玻璃胶囊 / 滑块，图标文字直接按 `TabItem` 画（微信 / WeUI tabbar）。
- `LiquidGlassNav` 新增 `setFlat(flat, bgArgb, hairline)` / `isFlat()`；扁平模式不抓帧、`modifier` 去掉左右 16dp 与上下边距。
- `MainActivity.applyNavBarStyle()` 读 `nav.bar`：`style`（`flat` / `wechat` 或 `fullWidth: true`）、`bg`（缺省跟随页面底色）、`hairline`（默认 true）。
- 页面底部让位：`pad = 栏高 + (isFlat() ? 0 : 28dp)`，扁平模式正好让到栏上沿，不留缝。

## 4. `MainActivity` 其它改动

- `selectTab(index)` 开头把内置索引经 `navPlan.replaced` 映射到顶替它的插件页签（`ACTION_ABOUT` / `selectTab(3)` 等内部跳转落到插件「关于」页，不会跳回被隐藏的原生页）。
- `onResume()` 调 `PluginTabView.dispatchResume()`。
- `onDestinationChanged` 写 `MwAiBus.pluginActive = (idx >= BASE_TAB_COUNT)`。

## 5. 全局 AI 浮层（插件页签也能用 AI）

原生 AI 面板只画在 `MwHomeScreen` 里；页签被插件整页接管后原生首页不在屏上，`hostAi()` 会「开了但看不见」。

- `MwAiBus.pluginActive`（`ui/MwAiPanel.kt`）：当前是否插件页签。
- 新增 `ui/MwAiHost.kt`：`MwAiGlobalOverlay()`（复用 `MwAiOverlay` + 同一份 `MwAi.chat` 会话状态）与
  `MwAiHost.createOverlayView(context)`（`ComposeView`，不可见时 `GONE` 不拦触摸，显示时 `VISIBLE`，退出动画播完 260ms 再收）。
- `MainActivity.buildRoot()` 把浮层加到内容层最上面；显示 / 隐藏走 `ACTION_AI_OPEN`（url `"1"`/`"0"`）隐藏 / 恢复底栏。
- 原生页签仍由 `MwHomeScreen` 自己画浮层（`pluginActive=false` 时全局浮层不显示），两者不重叠。

## 6. 插件侧（微信主题 v2.0.0）

`scratch/wechat-theme/`：

- `build.py`：主题 JSON 增 `styles`（9 槽位）+ `navIcons`；manifest 增 `contributes.tabs` 5 项
  （全部 / 免费 / 白名单功能 / 关于 / 资源，`replace` 对应 all/free/whitelist/about/plaza，`fullBleed: true`）；
  生成 `pages/home.html`、`pages/about.html`、`pages/plaza.html`（注入内联 WeUI 图标精灵 + 图标映射）。
- `assets_src/wx.css` / `wx.js`：微信导航栏、8px 圆角白卡 cells、分类胶囊、分段、空态、骨架、吐司；
  `WX.api/run/ai/openPlaza/cellIcon/badge/onResume/readTheme`（深浅色跟随 `__AFF_THEME__` / `theme()` / `affthemechange`）。
- 页面逻辑与原生一一对应：`filterBlocks`（title+sub contains，trailing 重算「N 项」）、分组折叠（>8 项先露 6 项 + 展开）、
  空态文案与「让 AI 帮我找」（`aiSearch` 放行才出）、长按功能卡问 AI（`contextmenu` + `aiCard`）、
  关于页四分区 + 折叠（expandable 且 >5 项先露 4 项）、资源页「资源广场 / 官方精选 · 每周更新 · N 个资源 / 本周精选 / 全部资源」。
- `pages/home.html` 取档位：先 `WX.api('hostTab')`（桥值），失败/非页签再回退 `WX.param('tab')`，并钳制 0..2。
- 关于页点击语义：工具行（`c.row`，`iconRes != 0`）带 `weui-cell_access wx-click`（WeUI 原生箭头，可点）；
  纯文字行只带 `wx-click` 不画 `weui-cell_access`，外链用自绘 `↗`，避免双箭头。
- `verify.py`：校验 tabs（数量 / 页面 / 图标 / replace 合法且不重复 / fullBleed）、styles 槽位、pages 引用与占位符，输出 `微信主题-2.0.0.zip`。

## 7. 验证

- `full-repo`：`gradle :app:compileDebugJavaWithJavac --offline` 通过（含 Kotlin `compileDebugKotlin`）。
- 发布构建（5.64 / 574）：
  ```bash
  export FETCHCONTENT_SOURCE_DIR_ASSIMP="C:/Users/admin/Downloads/MinewaysMobile/neteasemc/.cmake-cache/assimp-src"
  export FETCHCONTENT_SOURCE_DIR_ZSTD="C:/Users/admin/Downloads/MinewaysMobile/neteasemc/.cmake-cache/zstd-src"
  gradle :app:assembleRelease --offline -Pabi=arm64-v8a \
    -PgameDexDir=C:/Users/admin/Downloads/MinewaysMobile/wkdump/dedup
  ```
  - 两个 `FETCHCONTENT_SOURCE_DIR_*` 必须设：否则 CMake 会去 GitHub 克隆 assimp / zstd，离线环境卡死在 `assimp-populate-gitclone.cmake`（且 daemon 不会继承新环境变量，需先 `gradle --stop`）。
  - `-Pabi=arm64-v8a`：不传会带上 armeabi-v7a / x86_64 的预编译库（+17MB）。
  - `-PgameDexDir=.../wkdump/dedup`：游戏 dex 用去重版（classes13-16 合计 ~8.7MB，原始版 ~20MB）。
  - 产物：`app/build/outputs/apk/release/app-release-unsigned.apk`（16 个 dex，含 `META-INF/magicloader-dex.txt` 与 `META-INF/game-dex.txt`），zipalign + apksigner 后为 `产物/AshenFlameFoundry-5.64.apk`。
- `python build.py && python verify.py` → 0 错误；构建产物内联脚本 `node --check` 全部通过。
- 无设备连接，未做真机冒烟；真机验证点见交付说明。
