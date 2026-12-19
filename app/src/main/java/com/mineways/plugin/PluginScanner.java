package com.mineways.plugin;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 原生代码（dex / so）静态扫描：命中黑名单字符串直接拒装。
 *
 * <p>扫描方式：把 dex / so 字节按 ASCII 子串搜索（dex 字符串表是 MUTF-8，类名/方法名以明文出现）。
 * 这是「拒装级」检查，不是反编译；配合运行时 {@link PluginClassLoader} 的黑名单形成两层拦截。
 */
public final class PluginScanner {

    /** 运行时也拒绝加载的类名前缀。 */
    public static final String[] BLOCKED_PACKAGES = {
            "com.mineways.cloud.",
            "com.mineways.UpdateGateActivity",
            "com.mineways.UpdateState",
            "com.mineways.MagicLoaderActivity",
            "com.mineways.jobs.",
            "com.mineways.localfeat.",
    };

    private static final String[] TOKENS = {
            // 云控
            "com/mineways/cloud/CloudFlags",
            "com/mineways/cloud/FeatureCatalog",
            "com/mineways/cloud/CloudCatalog",
            "com/mineways/cloud/FeatureGate",
            "com.mineways.cloud.CloudFlags",
            // 更新闸门
            "UpdateGateActivity",
            "UpdateState",
            "policy.json",
            "releases/latest",
            // 签名 / 组件开关
            "setComponentEnabledSetting",
            "GET_SIGNATURES",
            "PackageManager.getPackageInfo",
            // 宿主核心
            "MagicLoaderActivity",
            "KgmCore",
            "KgmStreamServer",
            "NeteaseDecryptor",
            "NeteaseSaveExporter",
            "NeteaseWorldScanner",
            "KugouSsa",
            // 危险反射 / 二次加载
            "java/lang/Runtime",
            "java.lang.Runtime",
            "DexClassLoader",
            "PathClassLoader",
    };

    private static final long MAX_ENTRY_BYTES = 256L * 1024 * 1024;

    private PluginScanner() {
    }

    /** 扫描 zip 内的 dex / so，返回命中列表（空 = 通过）。 */
    public static List<String> scanZip(File zip) {
        List<String> hits = new ArrayList<>();
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) continue;
                String n = e.getName().replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
                boolean dex = n.endsWith(".dex");
                boolean so = n.endsWith(".so") || n.contains("/lib/") && n.endsWith(".so");
                if (!dex && !so) continue;
                if (e.getSize() > MAX_ENTRY_BYTES) {
                    hits.add((dex ? "dex " : "so ") + e.getName() + " 超过 256MB 扫描上限");
                    continue;
                }
                byte[] data = readAll(zf.getInputStream(e), MAX_ENTRY_BYTES);
                if (data == null) {
                    hits.add((dex ? "dex " : "so ") + e.getName() + " 过大");
                    continue;
                }
                // 大 dex/so 用分块 + ISO-8859-1 字符串 contains（1 字节→1 字符，ASCII 令牌原样匹配），
                // 既快又不把整个文件复制成 UTF-16 大字符串。
                final int CHUNK = 8 * 1024 * 1024;
                final int OVERLAP = 256;
                for (int off = 0; off < data.length; off += CHUNK - OVERLAP) {
                    int end = Math.min(data.length, off + CHUNK);
                    String hay = new String(data, off, end - off, StandardCharsets.ISO_8859_1);
                    for (String tok : TOKENS) {
                        String t1 = tok;
                        String t2 = tok.replace('.', '/');
                        String t3 = tok.replace('/', '.');
                        if (hay.contains(t1) || hay.contains(t2) || hay.contains(t3)) {
                            String msg = (dex ? "dex " : "so ") + e.getName() + " 命中敏感符号：" + tok;
                            if (!hits.contains(msg)) hits.add(msg);
                        }
                    }
                    if (end >= data.length) break;
                }
            }
        } catch (Throwable t) {
            hits.add("扫描失败：" + t.getMessage());
        } finally {
            if (zf != null) {
                try { zf.close(); } catch (Throwable ignored) {}
            }
        }
        return hits;
    }

    static byte[] readAll(InputStream in, long max) {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > max) return null;
                bos.write(buf, 0, n);
            }
            return bos.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try { in.close(); } catch (Throwable ignored) {}
        }
    }

    static int indexOf(byte[] data, byte[] pat) {
        if (pat.length == 0 || data.length < pat.length) return -1;
        outer:
        for (int i = 0; i <= data.length - pat.length; i++) {
            for (int j = 0; j < pat.length; j++) {
                if (data[i + j] != pat[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
