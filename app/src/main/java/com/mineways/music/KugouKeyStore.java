package com.mineways.music;

import android.content.Context;

import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 酷狗公钥表的加载与缓存。
 *
 * <p><b>为什么不能整表解压</b>：{@code kugou_key.xz} 只有 94 KB，解压后 <b>69.8 MB</b>。
 * 而实际用到的下标上界只有 {@code audioSize / 16} —— 一首 105 MB 的无损歌也只需
 * 6.88 MB 前缀。整表解压既慢（几秒）又占内存/磁盘，对手机毫无意义。
 *
 * <p><b>所以这里做两件事</b>：
 * <ol>
 *   <li><b>流式截断解压</b>：XZ 是流式格式，读到够用的字节数就 {@code close()}，
 *       后面的 60 多 MB 根本不展开；</li>
 *   <li><b>按档缓存</b>：把需求长度向上取整到 1/2/4/8/16/32 MB 几档，
 *       同档复用同一份内存数组。切歌不用重新解压，且全程不落盘。</li>
 * </ol>
 *
 * <p>缓存只留最近 3 档（最大 3 × 32 MB），用完即弃，不写任何文件。
 */
public final class KugouKeyStore {

    /** 档位（字节）。向上取整到最近的档，同档复用。 */
    private static final int[] TIERS = {
            1 << 20, 2 << 20, 4 << 20, 8 << 20, 16 << 20, 32 << 20
    };

    private static final int MAX_CACHE = 3;

    /** 档位 → 该档解压出来的公钥前缀。LRU，最多 3 条。 */
    private static final LinkedHashMap<Integer, byte[]> CACHE =
            new LinkedHashMap<Integer, byte[]>(4, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Integer, byte[]> eldest) {
                    return size() > MAX_CACHE;
                }
            };

    private KugouKeyStore() {
    }

    /**
     * 取能解完 {@code audioSize} 字节音频的最小公钥前缀。
     *
     * @param ctx      用于读 assets
     * @param audioSize 解密后音频字节数
     * @return 公钥前缀（长度 ≥ audioSize/16 + 2）
     */
    public static byte[] forAudio(Context ctx, long audioSize) throws Exception {
        int need = Math.max(1024, KgmCore.neededPubKey(audioSize));
        int tier = tierFor(need);
        synchronized (CACHE) {
            byte[] hit = CACHE.get(tier);
            if (hit != null) {
                return hit;
            }
        }
        byte[] data = decompressPrefix(ctx, tier);
        synchronized (CACHE) {
            CACHE.put(tier, data);
        }
        return data;
    }

    /** 把需求长度向上取整到档位；超过最大档就按实际需要（极少见）。 */
    private static int tierFor(int need) {
        for (int t : TIERS) {
            if (need <= t) {
                return t;
            }
        }
        return need;
    }

    /**
     * 从 assets 流式解压，读到 {@code want} 字节就停。
     *
     * <p>关键点：不等 XZ 流结束，读够就 close —— 否则会把后面 60 多 MB 全展开。
     */
    private static byte[] decompressPrefix(Context ctx, int want) throws Exception {
        try (InputStream raw = ctx.getAssets().open("kugou_key.xz");
             BufferedInputStream bin = new BufferedInputStream(raw, 64 * 1024);
             XZInputStream xz = new XZInputStream(bin)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(Math.min(want, 1 << 20));
            byte[] buf = new byte[64 * 1024];
            int got = 0;
            while (got < want) {
                int n = xz.read(buf, 0, Math.min(buf.length, want - got));
                if (n <= 0) {
                    break;
                }
                bos.write(buf, 0, n);
                got += n;
            }
            if (got < Math.min(want, 1024)) {
                throw new Exception("公钥表解压不足（只拿到 " + got + " 字节）");
            }
            return bos.toByteArray();
        }
    }

    /** 清缓存（内存紧张时调）。 */
    public static void trim() {
        synchronized (CACHE) {
            CACHE.clear();
        }
    }

    /** 当前缓存占用（字节），给诊断用。 */
    public static long cacheBytes() {
        long n = 0;
        synchronized (CACHE) {
            for (byte[] b : CACHE.values()) {
                n += b.length;
            }
        }
        return n;
    }

    /**
     * 直接把 assets 里的 xz 解到指定文件（仅在需要导出/调试时用）。
     *
     * <p>正常播放路径<b>不走这里</b> —— 播放全程内存解密，不落盘。
     */
    public static void extractTo(Context ctx, File out) throws Exception {
        try (InputStream raw = ctx.getAssets().open("kugou_key.xz");
             BufferedInputStream bin = new BufferedInputStream(raw, 64 * 1024);
             XZInputStream xz = new XZInputStream(bin);
             java.io.OutputStream os = new java.io.BufferedOutputStream(
                     new java.io.FileOutputStream(out), 64 * 1024)) {
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = xz.read(buf)) > 0) {
                os.write(buf, 0, n);
            }
        }
    }
}
