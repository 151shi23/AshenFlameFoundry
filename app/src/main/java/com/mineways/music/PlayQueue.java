package com.mineways.music;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地播放器的待播队列（进程内单例，Activity 与 Service 共享）。
 *
 * <p><b>持久化</b>：只把「路径 + 显示名 + 音质描述」写进应用私有目录
 * （{@code files/play_queue.json}），音频本体一个字节都不落盘 ——
 * 和「KGM 解密只在内存里过」的整体口径一致。
 *
 * <p>加载时会把路径已不存在的条目丢掉（Shizuku 复制的缓存可能被系统清理），
 * 免得列表里全是点不动的死条目。
 */
public final class PlayQueue {

    private static final String TAG = "MwPlayQueue";
    private static final String FILE_NAME = "play_queue.json";

    private static final PlayQueue INSTANCE = new PlayQueue();

    /** 一条待播项。 */
    public static final class Item {
        /** 应用可读路径（可能是 Shizuku 复制过的缓存路径）。 */
        public final String path;
        /** 给用户看的名字。 */
        public final String name;
        /** 原始路径（Shizuku 复制前），仅用于诊断。 */
        public final String origin;
        public final boolean kgm;
        /** 真实音质描述（采样率 / 位深 / 码率），Service 探测后回填。 */
        public volatile String detail = "";

        public Item(String path, String name, String origin, boolean kgm) {
            this.path = path;
            this.name = name;
            this.origin = origin;
            this.kgm = kgm;
        }

        public static Item of(String path, String name, boolean kgm) {
            return new Item(path, name, path, kgm);
        }

        public static Item fromScanner(AudioScanner.Track t, String readablePath) {
            return new Item(readablePath, t.name, t.path, t.kgm);
        }
    }

    private final List<Item> items = new ArrayList<>();
    private int index = -1;
    /** 循环模式：0=顺序 1=单曲 2=列表循环。 */
    private int repeat = 0;

    /** 应用上下文：只有它存在才做持久化。 */
    private static Context appCtx;
    private boolean loaded;
    private volatile boolean saveQueued;

    private PlayQueue() {
    }

    public static PlayQueue get() {
        return INSTANCE;
    }

    /**
     * 绑定应用上下文并<b>只加载一次</b>上次保存的队列。
     *
     * <p>Activity 与 Service 都会调，重复调用无副作用。
     */
    public static void attach(Context c) {
        if (c == null) {
            return;
        }
        if (appCtx == null) {
            appCtx = c.getApplicationContext();
        }
        INSTANCE.ensureLoaded();
    }

    private synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        loadFromDisk();
    }

    // ------------------------------------------------------------ 增删改查

    public synchronized void clear() {
        items.clear();
        index = -1;
        scheduleSave();
    }

    public synchronized void add(Item it) {
        if (it != null) {
            items.add(it);
            if (index < 0) {
                index = 0;
            }
            scheduleSave();
        }
    }

    public synchronized void addAll(List<Item> list) {
        if (list == null || list.isEmpty()) {
            return;
        }
        boolean wasEmpty = items.isEmpty();
        items.addAll(list);
        if (wasEmpty) {
            index = 0;
        }
        scheduleSave();
    }

    public synchronized int size() {
        return items.size();
    }

    public synchronized Item current() {
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    public synchronized Item get(int i) {
        return i >= 0 && i < items.size() ? items.get(i) : null;
    }

    public synchronized int index() {
        return index;
    }

    /** 直接选中某一条（用户点列表）。 */
    public synchronized Item select(int i) {
        if (i >= 0 && i < items.size()) {
            index = i;
            scheduleSave();
            return items.get(i);
        }
        return null;
    }

    /** 下一条。返回 null 表示到底了（且非循环）。 */
    public synchronized Item next() {
        if (items.isEmpty()) {
            return null;
        }
        if (repeat == 1) {
            return current();               // 单曲循环
        }
        if (index + 1 < items.size()) {
            index++;
            scheduleSave();
            return items.get(index);
        }
        if (repeat == 2) {
            index = 0;
            scheduleSave();
            return items.get(0);
        }
        return null;
    }

    /** 上一条。 */
    public synchronized Item prev() {
        if (items.isEmpty()) {
            return null;
        }
        if (index > 0) {
            index--;
            scheduleSave();
            return items.get(index);
        }
        if (repeat == 2) {
            index = items.size() - 1;
            scheduleSave();
            return items.get(index);
        }
        index = 0;
        scheduleSave();
        return items.get(0);
    }

    public synchronized int repeat() {
        return repeat;
    }

    public synchronized void setRepeat(int r) {
        repeat = Math.max(0, Math.min(2, r));
        scheduleSave();
    }

    public synchronized int cycleRepeat() {
        repeat = (repeat + 1) % 3;
        scheduleSave();
        return repeat;
    }

    public synchronized List<Item> snapshot() {
        return new ArrayList<>(items);
    }

    public synchronized void remove(int i) {
        if (i < 0 || i >= items.size()) {
            return;
        }
        items.remove(i);
        if (items.isEmpty()) {
            index = -1;
        } else if (i < index) {
            index--;
        } else if (i == index && index >= items.size()) {
            index = items.size() - 1;
        }
        scheduleSave();
    }

    public synchronized String repeatText() {
        return repeat == 0 ? "顺序" : (repeat == 1 ? "单曲" : "循环");
    }

    // ------------------------------------------------------------ 持久化

    /**
     * 节流写盘：连续操作（扫描后一次 add 几百条）只落一次盘。
     * 延迟 250ms 合并，写盘跑在独立线程，不占 UI。
     */
    private void scheduleSave() {
        if (appCtx == null || saveQueued) {
            return;
        }
        saveQueued = true;
        new Thread(() -> {
            try {
                Thread.sleep(250);
            } catch (InterruptedException ignored) {
            }
            saveQueued = false;
            saveNow();
        }, "mw-queue-save").start();
    }

    private synchronized void saveNow() {
        if (appCtx == null) {
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("index", index);
            o.put("repeat", repeat);
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject j = new JSONObject();
                j.put("p", it.path);
                j.put("n", it.name);
                j.put("o", it.origin);
                j.put("k", it.kgm);
                j.put("d", it.detail == null ? "" : it.detail);
                arr.put(j);
            }
            o.put("items", arr);

            File dir = appCtx.getFilesDir();
            if (!dir.exists() && !dir.mkdirs()) {
                return;
            }
            File tmp = new File(dir, FILE_NAME + ".tmp");
            File dst = new File(dir, FILE_NAME);
            try (FileWriter w = new FileWriter(tmp)) {
                w.write(o.toString());
                w.flush();
            }
            // 先写临时文件再改名：写到一半被杀也不会留下半个 JSON
            if (!tmp.renameTo(dst)) {
                // 某些机型 renameTo 覆盖已存在文件会失败
                dst.delete();
                tmp.renameTo(dst);
            }
        } catch (Throwable t) {
            Log.w(TAG, "队列持久化失败", t);
        }
    }

    private synchronized void loadFromDisk() {
        if (appCtx == null) {
            return;
        }
        File f = new File(appCtx.getFilesDir(), FILE_NAME);
        if (!f.isFile()) {
            return;
        }
        try {
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            JSONObject o = new JSONObject(s);
            JSONArray arr = o.optJSONArray("items");
            items.clear();
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.optJSONObject(i);
                    if (j == null) {
                        continue;
                    }
                    String p = j.optString("p", "");
                    if (p.isEmpty()) {
                        continue;
                    }
                    // 缓存目录可能被系统清理：路径不存在的条目直接丢弃
                    if (!new File(p).isFile()) {
                        continue;
                    }
                    Item it = new Item(p, j.optString("n", new File(p).getName()),
                            j.optString("o", p), j.optBoolean("k", false));
                    it.detail = j.optString("d", "");
                    items.add(it);
                }
            }
            int idx = o.optInt("index", items.isEmpty() ? -1 : 0);
            index = (idx >= 0 && idx < items.size()) ? idx : (items.isEmpty() ? -1 : 0);
            repeat = Math.max(0, Math.min(2, o.optInt("repeat", 0)));
            Log.i(TAG, "恢复待播队列 " + items.size() + " 首");
        } catch (Throwable t) {
            Log.w(TAG, "读取已保存的队列失败", t);
        }
    }
}
