# Stage 6（5.72 / 微信主题 5.0.0）：任务中心 / 消息中心 / 插件中心 / 存储中心整页接管

微信主题从「首页 + 底栏 + 五个页签」扩展到四个系统中心：任务中心（JobCenterActivity）、消息中心
（InboxActivity）、插件中心（PluginCenterActivity）、存储中心（StorageCenterActivity）全部换成
WeUI / 微信风格页面。宿主扩展了插件扩展系统（页面接管名单、整页接管宿主、数据与操作桥），
插件仍是一个 zip，停用即全部回落原生。

## 1. 宿主：页面接管扩展（PluginPages）

- `PROTECTED` 移出 `PluginCenterActivity`：插件中心允许被主题包接管。
  兜底链条：插件停用 / 卸载 / 云控下架 / 入口文件缺失 / 页面主文档加载失败 → 立即回落原生；
  插件页右上角保留「原生」按钮（`hostOpenNative("plugins")`）；停用或卸载微信主题自身时，
  宿主关闭当前插件页并打开原生插件中心。
  `PluginHostActivity` 仍在保护名单内，防止插件页接管宿主自身造成递归。
- 新增目标别名归一化 `canonicalTarget`：`jobs / job / jobcenter` → `JobCenterActivity`，
  `inbox / message / messages / messagecenter` → `InboxActivity`，
  `plugin / plugins / plugincenter` → `PluginCenterActivity`，
  `storage / storagecenter` → `StorageCenterActivity`。规则 target 与查询入参都按它归一化
  （全类名 / 简单类名 / 去 Activity 后缀 / 别名均命中）。
- 新增 `PluginHostActivity.openNative(Context, target)`：只放行上述四个原生页面（白名单），
  直接 `startActivity` 不经过 `MainActivity.startActivity` 的 override 拦截，不会形成循环。

## 2. 宿主：整页接管模式（PluginHostActivity）

`EXTRA_OVERRIDE` 非空即整页接管模式（`contributes.pages` 的 override 走这里）：

- 不画宿主顶栏与来源条，WebView 直接铺满；状态栏 / 导航栏染成当前主题背景色
  （`MwViews.bg`），图标深浅跟随 `MwViews.isDark`；页面自绘 48px 微信导航栏（返回 / 标题 / 右侧动作）。
- 返回键：`web.canGoBack()` 时后退，否则 `finish()`；桥 `hostBack()` / `hostFinish()` 同语义。
- 主文档加载失败（`onReceivedError` 主框架）：记一次崩溃计数后反射启动 `EXTRA_OVERRIDE` 指向的原生页面并
  `finish()`；普通插件入口（非接管）直接关闭。
- `onResume` 复核插件仍启用：被停用 / 卸载 / 云控下架时整页接管回落原生、普通入口关闭。
- `pushThemeNow()`：桥切主题后立刻把最新 `__AFF_THEME__` 推给当前插件页并派发 `affthemechange`。

## 3. 宿主：桥接口（PluginBridge，5.72）

通用：`hostBack()`、`hostFinish()`、`hostOpenNative(target)`（打开后关闭插件页）。

| 中心 | 读 | 写 |
|---|---|---|
| 任务 | `hostJobs()`（列表 + running/queued/history） | `hostJobCancel(id)` `hostJobRetry(id)` `hostJobRemove(id)` `hostJobClear()` `hostJobSelftest()` |
| 消息 | `hostInbox()`（公告 + 未读 + 最近 12 条任务 + 更新状态） | 只读，不改已读标记；`openUrl` 打开原文 |
| 插件 | `hostPlugins()`（插件 / 主题包 / 接管条数 / 下架与黑名单） | `hostPluginToggle(id,on)` `hostPluginUninstall(id)` `hostPluginSettings(id)` `hostPluginImport()` `hostThemeSelect(pid,file)` `hostThemeClear()` |
| 存储 | `hostStorage()` `hostStorageRescan()`（后台扫描，缓存 15s） | `hostStorageClear()`（后台清理缓存） |

权限（插件 `manifest.permissions` 声明，桥二次复核）：`jobs.read`、`jobs.write`、`inbox.read`、
`plugins.read`、`plugins.manage`、`storage.read`、`storage.write`。

- `hostPluginImport()`：阻塞桥线程等待系统文件选择器（`REQ_PLUGIN_IMPORT=4203`）与后台安装结果
  （`PluginManager.install`），最长 600s；取消返回 `CANCELLED`。
- `hostPluginToggle` / `hostPluginUninstall`：操作的是当前插件自身且结果为停用 / 卸载时，返回后
  UI 线程调用 `fallbackToNativeCenter()`（关闭当前页 + 打开原生插件中心）。
- `hostThemeSelect`：后台准备背景图 → UI 线程 `PluginThemes.select` + `applyFestival` → `pushThemeNow()`。
- 存储：`hostStorage()` 首次 / 过期 / 清理后返回 `scanning=true` 并后台扫描，页面轮询到 `ready=true`；
  `hostStorageClear()` 清理完成后清空缓存，页面下次轮询自动重扫。
- 消息数据聚合放在新类 `com.mineways.InboxData`（`AnnouncementCenter.Notice` 字段是包级可见，
  插件桥在 `com.mineways.plugin` 包读不到）。

## 4. 宿主：启动拦截顺序（MainActivity）

`startActivity(Intent, Bundle)`：先做 `PluginPages.overrideIntent`（命中直接 `super.startActivity` 并返回），
再做共享元素转场；`PluginHostActivity` 自身不参与共享元素转场。这样关于页 / 首页顶栏 / 快捷入口 /
本地功能层等所有 `startActivity` 入口都能被页面接管命中。

## 5. 插件：微信主题 5.0.0

- `manifest.json`：新增 `contributes.pages`（四个中心，`mode=override`，`priority=10`）与 `permissions`。
- 新页面（WeUI 官方组件 + 自绘微信导航栏，带返回按钮）：
  - `pages/jobs.html`：统计、运行自检 / 清空已完成、进行中（进度条 + 取消）、历史（重试 / 移除）、
    任务详情半屏弹层（weui-half-screen-dialog）、1.2s 轮询。
  - `pages/inbox.html`：摘要、更新状态 + 查看发布页、任务动态（点击跳任务中心）、公告（未读 / 已读标签 +
    详情半屏弹层 + 打开原文）、4s 轮询。
  - `pages/plugins.html`：安装数 / 接管条数、导入 zip、主题包使用 / 取消（含节庆提示）、插件卡片
    （设置 / 停用启用 / 卸载 / 内置）、云端下架与黑名单、WeUI 居中确认对话框、右上角「原生」。
  - `pages/storage.html`：占用总览（两段占用条 + 图例 + 可用空间）、清理缓存 / 重新扫描、
    缓存与产物清单、扫描中 / 清理中轮询。
- `assets/wx.js`：`WX.back` / `WX.openNative` / `WX.fmtTime` / `WX.dialog` / `WX.confirm` / `WX.alert`。
- `assets/wx.css`：`wx-tag`、`wx-prog`、`wx-mini-btn`、`wx-usage`、`wx-overview`、`wx-cdialog` 等子页面样式。
- `verify.py`：校验四个页面存在、WeUI 组件与桥调用、`contributes.pages` 四个目标、权限声明、
  插件中心页含原生入口。

## 6. 红线与兜底

- 更新闸门 / 云控闸门 / 协议 / 登录 / 插件宿主自身仍不可接管。
- 插件停用即全部失效：四个中心入口立刻回到原生页面，主题也失效。
- 页面加载失败、入口缺失、插件被云端下架：整页接管自动回落原生页面。
- 插件中心被接管后仍可恢复：插件页「原生」按钮、停用自身自动回落、插件页加载失败自动回落。


## 7. Stage 6.1（5.73）：资源广场自动安装 + 微信主题新年适配

- 资源广场新增条目类型标签 `plugin` / `auto-theme`：下载并校验 sha256 后由 `PlazaPluginInstall`
  自动调用 `PluginManager.install` 安装；带 `auto-theme` 的还会自动选中该插件的第一个主题包并应用
  节庆覆盖。三条下载入口（Compose 广场、旧版广场、插件桥 `hostPlazaDownload`）与「打开资源」路径全部接入。
  普通地图 / 模型 / 纹理条目不受影响。
- 微信主题 5.0.1：主题 JSON 新增 `festival` 对象，深色用 `accent/gilt`、浅色用 `accentLight/giltLight`，
  选中主题即接管新春节庆；`wx.css` 的节庆态在浅底与深底分别加朱砂 / 鎏金点缀，微信布局不变。
- 微信主题不再随 APK / Release 发布：v5.73 Release 只含 APK；主题包在资源广场仓库
  `151shi23/MinewaysMobile-Resources` 的 `res-theme-wechat-v5.0.1` Release 下，目录条目 id `wechat-theme`。
