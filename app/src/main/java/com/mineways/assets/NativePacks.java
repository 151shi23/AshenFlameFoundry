package com.mineways.assets;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.widget.Toast;

import java.io.File;
import java.util.List;

/**
 * 原生库 / 模型类资源包的下载门禁。
 *
 * <p>与 {@link PackAssets} 的区别：这类包没有 {@code index.html}，就绪判断改为
 * 「某个关键文件存在」（例如 {@code libphotocraft_android.so}），下载、校验、
 * 解压、续传全部复用 {@link AssetPacks}。
 *
 * <p>安装目录约定：{@code filesDir/assets/<packId>/}，zip 顶层目录必须是 packId。
 */
public final class NativePacks {

    private NativePacks() {
    }

    /** filesDir/assets/<id> */
    public static File dir(Context c, String id) {
        return PackAssets.dir(c, id);
    }

    /** 在安装目录（含 lib/ 子目录）里找文件；找不到返回理论路径。 */
    public static File file(Context c, String id, String name) {
        final File base = dir(c, id);
        File direct = new File(base, name);
        if (direct.isFile()) return direct;
        File inLib = new File(new File(base, "lib"), name);
        if (inLib.isFile()) return inLib;
        return direct;
    }

    /** 关键文件是否已就绪（含内置版：库在 nativeLibraryDir、模型在 assets 根目录）。 */
    public static boolean ready(Context c, String id, String requiredFile) {
        if (file(c, id, requiredFile).isFile()) return true;
        try {
            File nativeDir = new File(c.getApplicationInfo().nativeLibraryDir, requiredFile);
            if (nativeDir.isFile()) return true;
        } catch (Throwable ignored) {
        }
        try (java.io.InputStream in = c.getAssets().open(requiredFile)) {
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 确保资源包就绪：已装直接回调；否则弹确认 → 下载 → 校验 → 解压 → 回调。
     * 用户取消 / 下载失败会结束当前 Activity（由调用方决定是否重来）。
     */
    public static void ensure(final Activity activity, final String packId,
                              final String requiredFile, final String title,
                              final Runnable onReady) {
        if (ready(activity, packId, requiredFile)) {
            onReady.run();
            return;
        }
        new Thread(() -> {
            final String[] mirror = new String[1];
            List<AssetPacks.Pack> packs;
            try {
                packs = AssetPacks.fetchManifest(mirror);
            } catch (Throwable t) {
                activity.runOnUiThread(() -> error(activity, "拿不到资源清单", t.getMessage(),
                        () -> ensure(activity, packId, requiredFile, title, onReady)));
                return;
            }
            AssetPacks.Pack found = null;
            for (AssetPacks.Pack p : packs) {
                if (packId.equals(p.id)) {
                    found = p;
                    break;
                }
            }
            if (found == null) {
                activity.runOnUiThread(() -> error(activity, "资源清单里没有 " + packId, "",
                        () -> ensure(activity, packId, requiredFile, title, onReady)));
                return;
            }
            final AssetPacks.Pack pack = found;
            activity.runOnUiThread(() -> confirm(activity, pack, requiredFile, mirror[0], onReady));
        }, "native-pack-manifest").start();
    }

    private static void confirm(final Activity activity, final AssetPacks.Pack pack,
                                final String requiredFile, String mirror, final Runnable onReady) {
        String msg = "「" + titleOf(pack) + "」不随安装包分发，需要单独下载一次。\n\n"
                + "体积：" + pack.sizeText() + "（解压后约 " + AssetPacks.unpackedMb(pack) + " MB）\n"
                + "来源：" + (mirror == null ? "GitHub" : mirror) + "\n\n"
                + "下载一次就够了，之后不用联网。";
        new AlertDialog.Builder(activity)
                .setTitle("需要下载组件")
                .setMessage(msg)
                .setPositiveButton("下载", (d, w) -> download(activity, pack, requiredFile, onReady))
                .setNegativeButton("返回", (d, w) -> activity.finish())
                .setCancelable(false)
                .show();
    }

    private static String titleOf(AssetPacks.Pack p) {
        return p.name == null || p.name.isEmpty() ? p.id : p.name;
    }

    private static void download(final Activity activity, final AssetPacks.Pack pack,
                                 final String requiredFile, final Runnable onReady) {
        final boolean[] cancel = {false};
        final PackProgressDialog progress = PackProgressDialog.show(activity,
                "正在下载" + titleOf(pack), () -> cancel[0] = true);

        new Thread(() -> {
            try {
                AssetPacks.install(activity.getApplicationContext(), pack, new AssetPacks.Progress() {
                    @Override
                    public void onProgress(String stage, long done, long total) {
                        activity.runOnUiThread(() -> {
                            if (activity.isFinishing() || activity.isDestroyed()
                                    || !progress.isAlive()) return;
                            progress.update(stage, done, total);
                        });
                    }

                    @Override
                    public boolean isCancelled() {
                        return cancel[0];
                    }
                });
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    progress.dismiss();
                    if (!ready(activity, pack.id, requiredFile)) {
                        error(activity, "组件包结构不对",
                                "解压完成，但没有找到 " + requiredFile + "。\n目录：" + dir(activity, pack.id),
                                () -> download(activity, pack, requiredFile, onReady));
                        return;
                    }
                    onReady.run();
                });
            } catch (Throwable t) {
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    progress.dismiss();
                    String m = t.getMessage();
                    if (m != null && m.contains("已取消")) {
                        activity.finish();
                    } else {
                        error(activity, "下载失败", m, () -> download(activity, pack, requiredFile, onReady));
                    }
                });
            }
        }, "native-pack-dl").start();
    }

    private static void error(final Activity activity, String title, String detail, Runnable retry) {
        new AlertDialog.Builder(activity)
                .setTitle(title)
                .setMessage(detail == null || detail.isEmpty() ? "请检查网络后重试" : detail)
                .setPositiveButton("重试", (d, w) -> retry.run())
                .setNegativeButton("返回", (d, w) -> activity.finish())
                .setCancelable(false)
                .show();
    }

    /**
     * 按顺序加载包内 native 库（绝对路径 System.load）。
     * 同 soname 重复加载是幂等的；依赖库要先于使用方加载。
     */
    public static void load(Context c, String id, String... names) {
        for (String name : names) {
            File f = file(c, id, name);
            // 没有单独下载的包文件 → 说明库仍内置在 APK 的 nativeLibraryDir，
            // 交给系统加载器即可，这里不要抛错。
            if (!f.isFile()) continue;
            try {
                System.load(f.getAbsolutePath());
            } catch (UnsatisfiedLinkError e) {
                throw new UnsatisfiedLinkError("加载失败 " + f + "：" + e.getMessage());
            }
        }
    }

    /** 给 UI 用：包未就绪时提示一句并返回 false。 */
    public static boolean warnIfMissing(Context c, String id, String requiredFile, String title) {
        if (ready(c, id, requiredFile)) return true;
        Toast.makeText(c, title + " 组件尚未下载，请重试", Toast.LENGTH_LONG).show();
        return false;
    }
}
