package com.mineways.plaza;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import com.mineways.plugin.PluginInstaller;
import com.mineways.plugin.PluginManager;
import com.mineways.plugin.PluginPackage;
import com.mineways.plugin.PluginThemes;

import java.io.File;
import java.util.List;

/**
 * 资源广场下载后的插件自动安装。
 *
 * <p>只对 tags 带 {@code plugin} / {@code auto-theme} 的条目生效：下载完成（sha256 已校验）后
 * 直接调用插件安装器，带 {@code auto-theme} 的还会自动选中该插件的第一个主题包并应用节庆覆盖。
 * 普通地图 / 模型 / 纹理条目完全不走这里；插件被停用 / 云控下架时插件系统自身会拒绝。
 */
public final class PlazaPluginInstall {

    private PlazaPluginInstall() {
    }

    public static boolean isPlugin(PlazaItem it) {
        if (it == null || it.tags == null) return false;
        for (String t : it.tags) {
            if (t == null) continue;
            String s = t.trim().toLowerCase(java.util.Locale.ROOT);
            if ("plugin".equals(s) || "auto-theme".equals(s)) return true;
        }
        return false;
    }

    private static boolean wantsAutoTheme(PlazaItem it) {
        if (it == null || it.tags == null) return false;
        for (String t : it.tags) {
            if (t == null) continue;
            if ("auto-theme".equals(t.trim().toLowerCase(java.util.Locale.ROOT))) return true;
        }
        return false;
    }

    /** 下载完成后调用（可在任意线程；内部切后台安装、UI 线程提示结果）。 */
    public static void afterDownload(final Context c, final PlazaItem it, final File f) {
        if (!isPlugin(it) || f == null || !f.isFile()) return;
        final Context app = c == null ? null : c.getApplicationContext();
        if (app == null) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean themeOk = false;
                String result;
                try {
                    Uri uri = androidx.core.content.FileProvider.getUriForFile(
                            app, app.getPackageName() + ".fileprovider", f);
                    PluginInstaller.Result r = PluginManager.get(app).install(app, uri, false);
                    if (r.ok && r.pkg != null && wantsAutoTheme(it)) {
                        try {
                            List<PluginThemes.Theme> themes = PluginThemes.listThemes(app);
                            for (int i = 0; i < themes.size(); i++) {
                                PluginThemes.Theme th = themes.get(i);
                                if (th == null || th.pluginId == null || !th.pluginId.equals(r.pkg.id)) continue;
                                PluginThemes.prepareBackground(app, th);
                                PluginThemes.select(app, th);
                                PluginThemes.applyFestival(app, th);
                                themeOk = true;
                                break;
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                    result = r.ok
                            ? "已自动安装 " + (r.pkg == null ? "插件" : r.pkg.name)
                                    + (themeOk ? "并启用主题" : "，可在插件中心启用")
                            : "插件安装失败：" + (r.message == null ? "未知错误" : r.message);
                } catch (Throwable t) {
                    result = "插件安装失败：" + (t.getMessage() == null ? "未知错误" : t.getMessage());
                }
                final String msg = result;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            Toast.makeText(app, msg, Toast.LENGTH_LONG).show();
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        }, "plaza-plugin-install").start();
    }

    /** 详情页「打开资源」：插件条目改为自动安装，返回 true 表示已接管。 */
    public static boolean openOrInstall(Context c, PlazaItem it, File f) {
        if (!isPlugin(it)) return false;
        afterDownload(c, it, f);
        return true;
    }
}
