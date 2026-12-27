package aff.api;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/**
 * 原生插件页的宿主桥（宿主实现，插件调用）。所有数据与写操作都经过宿主 manifest.permissions 权限复核，
 * 未声明权限时返回形如 {@code {"ok":false,"code":"PERM_DENIED"}} 的 JSON。
 *
 * <p>{@link #call(String, String)} 的 {@code method} 对应宿主插件桥公开方法名（与 WebView 插件页的
 * {@code window.AFFPlugin} 同名），例如：
 * <ul>
 *   <li>{@code hostJobs()} → {@code call("hostJobs", "[]")}：任务列表</li>
 *   <li>{@code hostJobCancel(String)} → {@code call("hostJobCancel", "[\"id\"]")}：取消任务</li>
 *   <li>{@code hostJobRetry(String)} / {@code hostJobRemove(String)} / {@code hostJobClear()} / {@code hostJobSelftest()}</li>
 *   <li>{@code hostInbox()}：公告 / 动态 / 更新状态</li>
 *   <li>{@code hostPlugins()} / {@code hostPluginToggle(String,boolean)} / {@code hostPluginUninstall(String)}
 *       / {@code hostPluginSettings(String)} / {@code hostThemeSelect(String,String)} / {@code hostThemeClear()}</li>
 *   <li>{@code hostStorage()} / {@code hostStorageRescan()} / {@code hostStorageClear()}</li>
 * </ul>
 * 完整方法集以宿主 {@code PluginBridge} 的公开 @JavascriptInterface 方法为准（新增桥方法原生页自动可用）。
 */
public abstract class NativeBridge {

    public interface Callback {
        /** 在 UI 线程回调结果 JSON。 */
        void onResult(String json);
    }

    public abstract Context context();

    public abstract String pluginId();

    /**
     * 同步调用宿主桥方法；{@code argsJson} 为 JSON 数组形式的参数（如 {@code "[]"} 或 {@code "[\"a\", true]"}）。
     * 查询类方法可在 UI 线程直接调用；会等待用户选择的阻塞方法请改用 {@link #callAsync} 或专用异步接口。
     */
    public abstract String call(String method, String argsJson);

    /** 异步调用：始终在宿主工作线程执行，结果回调投递回主线程。 */
    public abstract void callAsync(String method, String argsJson, Callback cb);

    /**
     * 当前主题令牌 JSON。所有原生插件共用这份协议：基础色包括 bg / surface / surfaceHigh /
     * text / text2 / text3 / accent / onAccent / hairline / ok / warn / danger / info；
     * 通用尺寸包括 radius / cardRadius / gutter / panelPad / rowHeight / topbarHeight /
     * topbarTitleSize / topbarButtonSize / navHeight / navIconSize / navLabelSize / fontSize /
     * fontScale；样式槽位放在 styles 对象中（例如 styles.dialog、styles.button）。
     * 颜色统一为 #RRGGBB 或 #AARRGGBB，dark 表示当前深色模式，statusBarPx 是状态栏像素高度。
     * 未声明的令牌始终由宿主提供安全默认值，插件可以按需读取并兼容旧宿主。
     */
    public abstract String themeTokens();

    public abstract void toast(String msg);

    /** 关闭当前页（结束宿主 Activity，回到上一页）。 */
    public abstract void closePage();

    /** 触发一次返回（等同按返回键）。 */
    public abstract void back();

    /**
     * 打开原生页面（绕过本插件接管，仅在本次打开的实例上生效，之后入口再次进入仍走主题页）。
     * target 支持中心别名 {@code jobs} / {@code inbox} / {@code plugins} / {@code storage} / {@code skin}，
     * 或宿主原生 Activity 的简单类名 / 全类名（受保护页面拒绝）。
     */
    public abstract void openNative(String target);

    /** 打开系统文件选择器选择单个文件（异步，不阻塞 UI）。回调 JSON：{"ok":true,"uri":"...","name":"..."}。 */
    public abstract void pickDocument(String mime, Callback cb);

    // ---------------------------------------------------------------- 原页面控件桥（宿主默认空实现，NativeHostBridge 覆盖）
    // 用于「整页替换为原生 WeChat UI」：原 Activity 的业务 View 树保留在 content 中（GONE），
    // 插件原生界面通过这些方法读取真实状态、点击原按钮、写入原输入框、切换原开关，
    // 因此选文件回调 / TextWatcher / 转换导出线程全部由宿主原逻辑真实执行。

    /** 返回原页面隐藏子 View 树中的控件列表 JSON 数组：[{"key","type","text","hint","checked","enabled","progress","max"}] */
    public String uiSnapshot() { return "[]"; }

    /**
     * 含隐藏控件的全量快照（折叠面板里的设置项也在其中，每条带 {@code visible} 布尔标记）；
     * 隐藏项可用其 {@code key}（如 {@code "seq:57"}）或 {@code seq|文本} 选择器操作。默认退化为 {@link #uiSnapshot()}。
     */
    public String uiSnapshotAll() { return uiSnapshot(); }

    /** 取原页面 ImageView（二维码 / 预览图）位图，返回 PNG 的 Base64；selector 传 "image" 取首个有位图的 ImageView。 */
    public String uiImageBase64(String selector) { return ""; }

    /** 按 key（"id:xxx" / "seq:N" / "text:全文" / 纯文本子串）点击原页面控件，返回是否命中并触发。 */
    public boolean uiClick(String selector) { return false; }

    /**
     * 按 selector 执行真人式长按（DOWN → 等待 holdMs → UP → performClick），
     * 供带按压时长校验的确认按钮使用；holdMs 建议 1200ms 以上。
     */
    public boolean uiLongClick(String selector, int holdMs) { return false; }

    /** 按 selector 给原页面输入框写入文本（触发原 TextWatcher），返回是否命中。 */
    public boolean uiSetText(String selector, String text) { return false; }

    /** 按 selector 切换原页面 Switch/CheckBox 状态（触发原监听），返回是否命中。 */
    public boolean uiSetChecked(String selector, boolean checked) { return false; }

    /** 按 selector 拖动原页面 SeekBar 进度，返回是否命中。 */
    public boolean uiSetProgress(String selector, int progress) { return false; }

    /** 读取原页面下拉框（AutoCompleteTextView / Spinner）的候选文案 JSON 数组，如 ["a","b"]。 */
    public String uiOptions(String selector) { return "[]"; }

    /**
     * 选择原页面 Spinner 的一项（触发原 OnItemSelectedListener）。
     * value 支持：{@code "#2"} 按索引、{@code "text:文本"} 按精确文本、普通字符串先精确后包含匹配。
     */
    public boolean uiSelect(String selector, String value) { return false; }

    // ---------------------------------------------------------------- 原页面显示容器借用（为所有原生页插件提供）
    // 用于把原页面的相机预览容器 / 骨骼预览画布 / 时间轴 / 图片预览等「自绘或 Surface 容器」原样嵌进插件原生界面。
    // 借用期间原 View 脱离原父容器进入插件 View 树，宿主记录原位置；returnOriginal / returnAllOriginals / 插件回退与销毁时自动归还原位。

    /**
     * 借出原页面中的显示 View：selector 支持 {@code "id:资源名"} / {@code "class:类简单名"} /
     * {@code "parentOf:子View类名"}（借它的直接父容器，连带覆盖层一起搬走）/ {@code "desc:contentDescription"}。
     * 重复借出同一 selector 若目标 View 已在插件树中则直接返回该实例；找不到返回 null。
     */
    public android.view.View borrowOriginal(String selector) { return null; }

    /** 归还先前 borrowOriginal 借出的 View 到原父容器原位置。 */
    public boolean returnOriginal(android.view.View view) { return false; }

    /** 归还本页借出的全部原 View（宿主在页面销毁/回退时也会兜底调用）。 */
    public void returnAllOriginals() {}

    /** 调用当前原页面声明的无参方法（或单参为 String / View 的方法，View 参数按 id 资源名解析）。 */
    public boolean uiInvoke(String methodName, String arg) { return false; }

    /** 当前被接管的原生 Activity 简单类名（通用自适应页用来判断页面身份）。 */
    public String targetName() { return ""; }

    /** 在主线程执行 runnable（插件自建 Handler 也可用）。 */
    public void runOnUi(final Runnable r) {
        if (r == null) return;
        new Handler(Looper.getMainLooper()).post(r);
    }
}
