package aff.api;

import android.content.Context;
import android.view.View;

/**
 * 原生页面 SPI：插件用 Java / Kotlin 继承本类，返回一棵原生 Android View 树来接管宿主的原生功能页。
 *
 * <p>插件在 {@code manifest.json} 的 {@code contributes.pages} 里声明：
 * <pre>
 * {
 *   "target": "JobCenterActivity",
 *   "type": "native",
 *   "class": "com.example.theme.JobsPage",
 *   "dex": "classes.dex",
 *   "mode": "override",
 *   "priority": 20
 * }
 * </pre>
 *
 * <p>约定：
 * <ul>
 *   <li>实现类必须有公开无参构造函数；本接口类由宿主类加载器提供（插件 dex 无需打包 {@code aff.api}）。</li>
 *   <li>页面直接依赖 {@code android.*} / {@code java.*} / {@code org.json.*} 与本包 {@code aff.api} 编写，
 *       宿主操作数据一律通过 {@link NativeBridge} 调用（权限由宿主 manifest.permissions 二次复核）。</li>
 *   <li>插件停用 / 卸载 / 云控下架 / dex 加载异常时，宿主自动移除插件 View 并恢复原界面，插件无需自己处理回退。</li>
 * </ul>
 */
public abstract class NativePage {

    /** 构建插件原生界面根 View。返回 null 视为接管失败，宿主立即保留原生页。 */
    public abstract View onCreateView(Context context, NativeBridge bridge);

    public void onResume() {}

    public void onPause() {}

    /**
     * 当前宿主主题令牌发生变化时回调。实现类可以在这里更新颜色、尺寸和窗口内容；
     * 不实现时保持旧行为。宿主会在原生页仍挂载期间调用，因此插件无需重建 Activity。
     */
    public void onThemeChanged(String tokensJson) {}

    public void onDestroy() {}

    /** 返回键：返回 true 表示插件已消费（如关闭自己的弹层/详情页）；false 走默认返回。 */
    public boolean onBackPressed() {
        return false;
    }
}
