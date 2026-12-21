# 主题 / 插件界面扩展（Stage 2：结构控制）

> 适用版本：v5.64+（Stage 2）。Stage 1 的 167 个主题令牌见 [theme-tokens.md](theme-tokens.md)。
> 本文覆盖：组件样式钩子、底栏可配置、弹层覆盖、统一文案引擎，以及对应的调试接口。
> **红线**：云控总开关、单插件停用、远程下架优先级最高；所有扩展停用即失效。

---

## 1. 组件样式钩子（`styles`）

主题包 JSON 或插件 `manifest.json` 的 `contributes.styles` 里按**槽位**写覆盖参数。
合并顺序：按插件安装顺序合并 `contributes.styles` → 叠加当前主题包 JSON 的 `styles`（主题优先）；
主题 JSON 的 `light` / `dark` 子对象里也可以写 `styles`，按当前深浅色再叠一层。

```json
{
  "name": "WeUI",
  "styles": {
    "home.card":   { "radius": 12, "fill": "#FFFFFF", "alpha": 92, "border": 1, "gap": 10,
                     "rowHeight": 56, "showArrow": true, "showSub": true, "showDividers": true,
                     "titleAlign": "left", "iconSide": "left" },
    "home.topbar": { "height": 52, "titleSize": 18, "align": "center", "actions": "both",
                     "replace": { "title": "微信" }, "add": [{ "text": "WeUI" }] },
    "home.search": { "height": 44, "style": "round", "hint": "搜索", "showIcon": true },
    "nav.bar":     { "height": 64, "iconSize": 22, "labelSize": 100, "labels": "labels" },
    "dialog":      { "radius": 14, "bg": "#FFFFFF", "alpha": 96, "width": 84 },
    "button":      { "height": 44, "radius": 8, "textSize": 14 },
    "sectionBar":  { "style": "dot" },
    "empty":       { "title": "这里空空的" },
    "badge":       { "scale": 100 }
  }
}
```

### 槽位与字段

| 槽位 | 字段 | 说明 |
|---|---|---|
| `home.card` | `radius` `fill` `alpha` `border` `rowHeight` `showArrow` `showSub` `showDividers` `titleAlign` `iconSide` `gap` | 首页分组卡片 / 工具行。`radius` dp（0–40），`fill` `#RRGGBB/#AARRGGBB`，`alpha` 0–100（不透明度），`border` dp（0–4），`rowHeight` dp（40–110），`titleAlign` left/center，`iconSide` left/right。优先级高于同名主题令牌（`card_radius` / `row_height` 等）。 |
| `home.topbar` | `height` `titleSize` `align` `actions` `replace.title` | 顶栏。`height` dp（40–72），`titleSize` 0.1sp（120–200，例如 18sp 写 180），`align` left/center，`actions` more/search/both/none。 |
| `home.search` | `height` `style` `hint` `showIcon` | 搜索框。`height` dp（36–72），`style` pill/round/flat，`hint` 占位文案，`showIcon` bool。 |
| `nav.bar` | `height` `iconSize` `labelSize` `labels` | 底栏。`height` dp（56–88），`iconSize` dp（16–30），`labelSize` 0.1sp（90–140），`labels` labels/icons/text。 |
| `dialog` | `radius` `bg` `alpha` `width` | 弹层卡片。`radius` dp（0–40），`bg` 颜色，`alpha` 0–100，`width` 屏宽百分比（50–100，默认 86）。作用于 Compose 弹层（新年祝福、二维码弹窗等）。 |
| `button` | `height` `radius` `textSize` | `MwGlassButton`。`height` dp（30–64），`radius` ≥50 为胶囊，否则圆角 dp，`textSize` 0.1sp。 |
| `sectionBar` | `style` | 分组标题左侧强调条：bar / dot / none。 |
| `empty` | `title` | 搜索无结果 / 空列表文案（支持 `replace.title`）。 |
| `badge` | `scale` | 语义徽标缩放百分比（50–200），与主题 `badge_scale` 相乘。 |

### 受控子键（每个槽位通用）

| 子键 | 形态 | 作用 |
|---|---|---|
| `remove` | `true` | 隐藏该组件（顶栏 / 搜索框 / 按钮 / 分组标题条 / 空态）。 |
| `replace` | `{ "title": "…", "text": "…" }` | 替换组件文案：顶栏标题、空态标题。 |
| `add` | `[{ "text": "徽标" }]` 或字符串 | 在组件固定位置追加最多 3 个文本徽标：顶栏右侧、分组卡片标题行、分组标题。 |

> 组件只在固定位置读表，插件不能往宿主组件里注入任意 View；这是「受控」的边界。

---

## 2. 底栏可配置（`nav*`）

底栏由「内置 5 个 + 已启用插件页签」组成，内部索引不变；配置只决定**显示哪些、什么顺序、叫什么、用什么图标**。
页面栈、返回键、`selectTab(3)` 这类内部跳转不受影响；被隐藏的页签仍可通过内部跳转打开。

### 配置来源（后写覆盖前写）

1. 已启用插件 `manifest.json` 的 `contributes.nav`：`navHidden` / `navOrder` / `navTitles` / `navIcons`。
2. 已启用插件 `contributes.tabs[]` 每项：`replace`（要顶替的内置页签）、`hidden: true`、`order: 数字`。
3. 当前选中主题包 JSON：顶层或 `nav` 子对象里的 `navHidden` / `navOrder` / `navTitles` / `navIcons`
   （`light` / `dark` 子对象同样支持）。

### 页签标识 token

- 内置索引：`0` 全部、`1` 免费、`2` 白名单功能、`3` 关于、`4` 资源；
- 别名：`all` / `free` / `whitelist` / `about` / `plaza`；
- 内置标题：`全部` / `免费` / `白名单功能` / `关于` / `资源`；
- 插件页签：标题（如 `我的面板`）或 `插件id:标题`。

### 字段写法

```json
{
  "navHidden": ["about", "plaza"],
  "navOrder": ["free", "whitelist", "我的面板", "all"],
  "navTitles": { "free": "聊天", "whitelist": "通讯录" },
  "navIcons":  { "free": "icons/chat.svg", "whitelist": "https://example.com/contacts.png" }
}
```

- `navHidden` / `navOrder`：数组或逗号分隔字符串；未列出的项按默认顺序补在后面。
- `navTitles` / `navIcons`：对象，或 `["free=聊天", "about=我"]` 数组/字符串。
- `navIcons` 的值是**图标规格**：SVG 源码、`data:` URI、http(s) URL、插件/主题包内相对路径、内置 drawable 名。
- 全部隐藏时自动回退默认底栏（防呆）。

### 「微信四 tab」示例

```json
// manifest.json
{
  "contributes": {
    "tabs": [
      { "title": "聊天", "page": "weui/chats.html", "icon": "icons/chat.svg", "replace": "all" },
      { "title": "通讯录", "page": "weui/contacts.html", "icon": "icons/contacts.svg", "replace": "free" },
      { "title": "发现", "page": "weui/discover.html", "icon": "icons/discover.svg", "replace": "whitelist" },
      { "title": "我", "page": "weui/me.html", "icon": "icons/me.svg", "replace": "about" }
    ],
    "nav": { "navHidden": ["plaza"] }
  }
}
```

内置页签被 `replace` 后隐藏，插件页签占据它的位置；插件停用或云控关闭后底栏立刻恢复默认 5 个内置页签。

---

## 3. 弹层覆盖

### View 弹层（AlertDialog / Dialog / PopupWindow）

弹层有独立 Window，不在 Activity 的 decorView 树里。宿主在 `onResume` 时会扫描所有非 Activity 根视图
（`WindowManagerGlobal` 的根视图表）并套用 `contributes.ui` 规则；扫描失败静默跳过，不影响业务。
需要精确控制时可显式调用 `PluginUi.applyToDialog(dialog)`。

规则写法与普通 `ui` 规则一致，`page` 新增两个值：

- `"dialog"`：只匹配弹层；
- `"*"`：Activity 页面与弹层都匹配；
- 具体 Activity 类名（如 `MainActivity`）：匹配该 Activity 弹出的弹层。

```json
"ui": [
  { "page": "dialog", "find": { "text": "确定", "match": "exact" },
    "set": { "text": "好的", "textColor": "#07C160", "corner": 8 } },
  { "page": "dialog", "find": { "text": "取消" }, "remove": true },
  { "page": "dialog", "find": { "tag": "slot:dialog-title" },
    "add": { "text": "WeUI", "where": "after", "textColor": "#07C160" } }
]
```

`find.text` 的匹配语义统一为 `exact`（默认）/ `contains` / `regex`；`find.tag`、`find.id`、`find.cls` 保持不变。
`set` 支持：text / textColor / bgColor / corner / visible / enabled / alpha / textSize / padding / width / height / tint / rotation / scale / elevation / click；
`add` / `replace` / `remove` / `move` 见 `PluginUi` 类注释。

### Compose 弹层

宿主在 Compose 根（`MwHost`、`SkinActivity`、`NewYearDialog`）通过 `LocalPluginStyles` 注入当前样式表；
Compose 弹层读取 `dialog` 槽位（`radius` / `bg` / `alpha` / `width`）。
未注入的 ComposeView（如资源广场）会退回按槽位直读 `PluginUi.style(ctx, "dialog")`，同样生效。

---

## 4. 统一文案覆盖引擎（`MwStrings`）

View 页与 Compose 页共用同一套规则，入口：

```java
MwStrings.t(ctx, original);                 // 不限页面（兼容旧 PluginUi.text）
MwStrings.tPage(ctx, "MainActivity", text); // 指定页面作用域
```

### 来源与优先级

1. 当前选中主题包 JSON 的 `strings`（优先级最高）；
2. 已启用插件的 `contributes.strings`；
3. 已启用插件 `contributes.ui` 里的 `find.text` + `set.text`（按插件与规则顺序）。

规则字段：`find`（原文或正则）、`replace`（新文案）、`match`（exact / contains / regex，默认 exact）、`page`（Activity 类名 / 别名 / `*`）。

```json
// 主题 JSON 或 manifest.contributes
"strings": {
  "全部": "聊天",
  "工具箱": { "replace": "微信", "match": "exact", "page": "MainActivity" },
  "共 {0} 项": { "replace": "共 {1} 项", "match": "regex" }
}
```

也支持数组写法：

```json
"strings": [
  { "find": "全部工具", "replace": "通讯录", "match": "exact", "page": "MainActivity" },
  { "find": "^共 (\\d+) 项$", "replace": "共 {1} 项", "match": "regex" }
]
```

### 变量占位

| 占位 | 含义 |
|---|---|
| `{0}` | 原文（或 `contains` 时替换后的文本） |
| `{1}`–`{9}` | `regex` 模式的第 1–9 个捕获组；exact/contains 时等同原文 |
| `{key}` | 调用方传入的语义键（可空） |

### 已接入的文案点

- 底栏 5 个页签标题（`MainActivity` 作用域，先走 `strings`/`ui` 再叠 `navTitles`）；
- 首页大标题、页面标题、说明、统计行、搜索占位、工具条目标题 / 副标题、分组标题 / 副标题 / 计数、分类名；
- 首页静态文案：`搜索结果`、`全部工具`、`清除`、`展开`、`让 AI 帮我找`；
- 关于页：`关于`、版本说明、状态行、分组标题、条目名 / 副标题、`概览 / 社区 / 诊断 / 鸣谢`；
- View 页（`contributes.ui` 的 `find.text` + `set.text`，`match` 已统一）。

### 冲突报告

同一原文命中多条规则时取优先级最高的一条（主题 > 靠前的插件 > 靠前的规则），被遮蔽的规则记入
`MwStrings.report(ctx)`；调试面板（`AFFPlugin.uiDebug()`）可见每条规则的 `hits` 与 `shadowed`。

---

## 5. 调试接口（`window.AFFPlugin`）

| 方法 | 返回 |
|---|---|
| `themeSchema()` | 令牌表（167 个令牌的键、类型、可接受字段、范围/枚举） |
| `themeDebug()` | 当前深浅、选中主题、生效令牌覆盖表 |
| `uiSchema()` | 样式槽位列表、每个槽位可用字段、底栏 token 与字段、文案匹配语义 |
| `uiDebug()` | 当前生效样式表、文案规则报告（hits / shadowed）、规则总数 |

缓存失效：主题切换时 `PluginThemes.select` 会清图标 / 主题 JSON / 文案 / 样式缓存；插件启停与云控状态
变化由各缓存的签名键自动失效；`MwSkin.bump` 触发界面重建。
