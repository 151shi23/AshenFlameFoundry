package com.mineways.plugin;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;

import androidx.core.content.FileProvider;

import com.mineways.open.OpenInbox;
import com.mineways.vault.VaultCodec;
import com.mineways.vault.VaultCrypto;
import com.mineways.vault.VaultException;
import com.mineways.vault.VaultFormat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 文件保险箱桥：与原生 VaultActivity 同一套 VaultCodec 加密/解密逻辑（口令 + 密钥双因子）。
 */
final class PluginBridgeVault {

    static final int REQ_VAULT_FILES = 4205;
    static final int REQ_VAULT_KEY_IN = 4206;
    static final int REQ_VAULT_KEY_OUT = 4207;

    private static final String OUT_DIR = "文件保险箱";
    private static final String SUFFIX = ".寂密";
    private static final String PREFS = "mwvault";
    private static final String PREF_KEY = "user_key";

    private final Activity act;
    private final List<Uri> files = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private byte[] userKey;
    private boolean strong = false;
    private volatile boolean running;
    private volatile boolean cancelled;
    private volatile int progress;
    private volatile String state = "";
    private final List<Dest> results = new ArrayList<>();

    PluginBridgeVault(PluginBridge h) {
        this.act = h.act;
        loadKey();
    }

    JSONObject state() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("running", running);
            o.put("progress", progress);
            o.put("state", state);
            o.put("strong", strong);
            o.put("keyFp", userKey == null ? "" : VaultCrypto.fingerprint(userKey));
            JSONArray fs = new JSONArray();
            for (int i = 0; i < names.size(); i++) {
                JSONObject f = new JSONObject();
                f.put("name", names.get(i));
                long s = OpenInbox.sizeOf(act, files.get(i));
                f.put("sizeText", s >= 0 ? OpenInbox.humanSize(s) : "");
                fs.put(f);
            }
            o.put("files", fs);
            JSONArray rs = new JSONArray();
            synchronized (results) {
                for (Dest d : results) {
                    JSONObject r = new JSONObject();
                    r.put("shown", d.shown);
                    rs.put(r);
                }
            }
            o.put("results", rs);
            return o;
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    void pickFiles() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        act.startActivityForResult(it, REQ_VAULT_FILES);
    }

    void clearFiles() {
        if (running) return;
        files.clear();
        names.clear();
    }

    void setStrength(boolean strong) {
        this.strong = strong;
    }

    JSONObject keyOp(String op, String text) {
        try {
            if ("generate".equals(op)) {
                if (running) return err("正在加解密，稍后再换密钥");
                saveKey(VaultCrypto.random(VaultCrypto.KEY_BYTES));
                return okMsg("已生成新密钥：" + VaultCrypto.fingerprint(userKey));
            } else if ("import".equals(op)) {
                byte[] k = VaultCrypto.decodeKeyText(text == null ? "" : text.trim());
                saveKey(k);
                return okMsg("密钥已导入：" + VaultCrypto.fingerprint(userKey));
            } else if ("export".equals(op)) {
                if (userKey == null) return err("还没有密钥");
                JSONObject o = new JSONObject();
                o.put("ok", true);
                o.put("key", VaultCrypto.encodeKeyText(userKey));
                o.put("fp", VaultCrypto.fingerprint(userKey));
                o.put("message", "密钥文本已返回，请妥善保存");
                return o;
            }
            return err("未知密钥操作");
        } catch (Throwable t) {
            return err("失败：" + msg(t));
        }
    }

    void onActivityResult(int req, int res, Intent data) {
        if (req == REQ_VAULT_FILES) {
            if (res == Activity.RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                        addFile(data.getClipData().getItemAt(i).getUri());
                    }
                } else if (data.getData() != null) {
                    addFile(data.getData());
                }
            }
            return;
        }
        if (req == REQ_VAULT_KEY_IN) {
            if (res == Activity.RESULT_OK && data != null && data.getData() != null) {
                importKeyFromUri(data.getData());
            }
            return;
        }
        if (req == REQ_VAULT_KEY_OUT) {
            if (res == Activity.RESULT_OK && data != null && data.getData() != null) {
                writeKeyToUri(data.getData());
            }
        }
    }

    void pickKeyImport() {
        Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("*/*");
        it.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        act.startActivityForResult(it, REQ_VAULT_KEY_IN);
    }

    void pickKeyExport() {
        if (userKey == null) return;
        Intent it = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        it.addCategory(Intent.CATEGORY_OPENABLE);
        it.setType("text/plain");
        it.putExtra(Intent.EXTRA_TITLE, "mwvault-" + VaultCrypto.fingerprint(userKey) + ".mwkey");
        act.startActivityForResult(it, REQ_VAULT_KEY_OUT);
    }

    JSONObject start(final String mode, final String pass1, final String pass2) {
        if (running) {
            cancelled = true;
            return okMsg("正在取消…");
        }
        if (userKey == null) return err("请先生成或导入密钥");
        final boolean enc = !"decrypt".equals(mode);
        if (pass1 == null || pass1.length() < 8) return err("口令至少 8 位");
        if (enc && !pass1.equals(pass2)) return err("两次口令不一致");
        if (files.isEmpty()) return err("先选文件");

        final List<Uri> uris = new ArrayList<>(files);
        final List<String> fileNames = new ArrayList<>(names);
        final char[] pass = pass1.toCharArray();
        final byte[] key = userKey.clone();
        final VaultCrypto.KdfParams params = strong
                ? new VaultCrypto.KdfParams(VaultCrypto.KDF_ARGON2ID, 256 * 1024, 6, 1)
                : VaultCrypto.KdfParams.defaults();

        running = true;
        cancelled = false;
        progress = 0;
        state = "";
        synchronized (results) {
            results.clear();
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                final StringBuilder report = new StringBuilder();
                String fatal = null;
                try {
                    if (enc) doEncrypt(uris, fileNames, pass, key, params, report);
                    else doDecrypt(uris, fileNames, pass, key, report);
                } catch (Throwable t) {
                    fatal = msg(t);
                } finally {
                    VaultCrypto.wipe(pass);
                }
                final String f = fatal;
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        running = false;
                        if (cancelled) state = report + "\n已取消";
                        else if (f != null) {
                            state = report + "\n失败：" + f;
                            progress = 0;
                        } else {
                            state = report + "\n完成";
                            progress = 1000;
                        }
                    }
                });
            }
        }, "vault-plugin").start();
        return okMsg("已开始");
    }

    String share(int index) {
        try {
            Dest d;
            synchronized (results) {
                if (index < 0 || index >= results.size()) return errStr("序号不对");
                d = results.get(index);
            }
            Uri uri = d.uri != null ? d.uri
                    : FileProvider.getUriForFile(act, act.getPackageName() + ".fileprovider", d.file);
            Intent it = new Intent(Intent.ACTION_SEND)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            act.startActivity(Intent.createChooser(it, "分享"));
            return okMsgStr("已打开分享");
        } catch (Throwable t) {
            return errStr(msg(t));
        }
    }

    // ---------------------------------------------------------------- 内部实现（与原生一致）

    private void doEncrypt(List<Uri> uris, List<String> fileNames, char[] pass, byte[] key,
                           VaultCrypto.KdfParams params, StringBuilder report) throws Exception {
        final VaultCodec.Session session = VaultCodec.Session.create(pass, key, params);
        try {
            for (int i = 0; i < uris.size(); i++) {
                if (cancelled) return;
                final Uri uri = uris.get(i);
                final String name = fileNames.get(i);
                final int idx = i + 1;
                final int total = uris.size();
                File temp = null;
                long size = OpenInbox.sizeOf(act, uri);
                InputStream in;
                if (size < 0) {
                    temp = copyToCache(uri, name);
                    size = temp.length();
                    in = new FileInputStream(temp);
                } else {
                    in = openIn(uri);
                }
                Dest dest = null;
                try {
                    dest = openDest(baseName(name) + SUFFIX, "");
                    VaultFormat.Meta meta = new VaultFormat.Meta(VaultFormat.META_FILE, name, size, lastModified(uri));
                    final int basePercent = (int) ((i * 1000L) / total);
                    VaultCodec.Result r = session.encrypt(in, dest.out, meta, new VaultCodec.Progress() {
                        @Override
                        public void onProgress(long done, long total2) {
                            progress = Math.max(0, Math.min(1000,
                                    basePercent + (int) ((done * 1000L / Math.max(1, total2)) / total)));
                            state = "加密 " + idx + "/" + total + " · " + name;
                        }
                    }, new VaultCodec.Cancel() {
                        @Override
                        public boolean cancelled() {
                            return cancelled;
                        }
                    });
                    dest.commit();
                    report.append("· ").append(name).append(" → ").append(dest.shown)
                            .append("（").append(OpenInbox.humanSize(r.containerBytes)).append("）\n");
                    synchronized (results) {
                        results.add(dest);
                    }
                } finally {
                    closeQuietly(in);
                    if (temp != null) temp.delete();
                    if (dest != null) dest.abortIfOpen();
                }
            }
        } finally {
            session.close();
        }
    }

    private void doDecrypt(List<Uri> uris, List<String> fileNames, char[] pass, byte[] key,
                           StringBuilder report) throws Exception {
        Map<String, VaultCodec.Session> cache = new HashMap<>();
        try {
            for (int i = 0; i < uris.size(); i++) {
                if (cancelled) return;
                final Uri uri = uris.get(i);
                final int idx = i + 1;
                final int total = uris.size();
                VaultFormat.Header header;
                InputStream probe = openIn(uri);
                try {
                    header = VaultFormat.read(probe);
                } finally {
                    closeQuietly(probe);
                }
                VaultCodec.Session session = sessionFor(cache, header, pass, key);
                VaultCodec.Open open = session.openContainer(openIn(uri), new VaultCodec.Cancel() {
                    @Override
                    public boolean cancelled() {
                        return cancelled;
                    }
                });
                Dest dest = null;
                try {
                    VaultFormat.Meta meta = open.meta();
                    String outName = safeName(meta.name);
                    final Dest dd = openDest(outName, "/解密");
                    dest = dd;
                    final int basePercent = (int) ((i * 1000L) / total);
                    final VaultCodec.Result r = open.decryptTo(new VaultCodec.Sink() {
                        @Override
                        public void write(byte[] b, int off, int len) throws IOException {
                            dd.out.write(b, off, len);
                        }
                    }, new VaultCodec.Progress() {
                        @Override
                        public void onProgress(long done, long total2) {
                            progress = Math.max(0, Math.min(1000, basePercent
                                    + (int) ((total2 > 0 ? done * 1000L / total2 : 500) / total)));
                            state = "解密 " + idx + "/" + total + " · " + outName;
                        }
                    }, new VaultCodec.Cancel() {
                        @Override
                        public boolean cancelled() {
                            return cancelled;
                        }
                    });
                    dest.commit();
                    report.append("· ").append(fileNames.get(i)).append(" → ").append(dest.shown)
                            .append("（").append(OpenInbox.humanSize(r.plainBytes)).append("）\n");
                    synchronized (results) {
                        results.add(dest);
                    }
                } finally {
                    open.close();
                    if (dest != null) dest.abortIfOpen();
                }
            }
        } finally {
            for (VaultCodec.Session s : cache.values()) s.close();
            cache.clear();
        }
    }

    private VaultCodec.Session sessionFor(Map<String, VaultCodec.Session> cache,
                                          VaultFormat.Header h, char[] pass, byte[] key)
            throws VaultException {
        if (!h.kdf.sane()) throw new VaultException("读取文件头", "KDF 参数超出支持范围（文件可能被伪造）");
        String ck = h.kdf.id + ":" + h.kdf.memKiB + ":" + h.kdf.iters + ":" + h.kdf.lanes + ":"
                + VaultCrypto.hex(h.saltKdf, h.saltKdf.length) + ":"
                + VaultCrypto.hex(h.saltHkdf, h.saltHkdf.length);
        VaultCodec.Session s = cache.get(ck);
        if (s == null) {
            s = VaultCodec.Session.open(pass, key, h.kdf, h.saltKdf, h.saltHkdf);
            cache.put(ck, s);
        }
        return s;
    }

    private final class Dest implements Closeable {
        OutputStream out;
        Uri uri;
        File file;
        String shown;
        boolean done;

        @Override
        public void close() throws IOException {
            if (out != null) {
                out.close();
                out = null;
            }
        }

        void commit() throws IOException {
            close();
            if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.MediaColumns.IS_PENDING, 0);
                try {
                    act.getContentResolver().update(uri, v, null, null);
                } catch (Throwable ignored) {
                }
            }
            done = true;
        }

        void abortIfOpen() {
            if (done) return;
            closeQuietly(out);
            out = null;
            try {
                if (uri != null) act.getContentResolver().delete(uri, null, null);
                else if (file != null) file.delete();
            } catch (Throwable ignored) {
            }
        }
    }

    private Dest openDest(String displayName, String sub) throws IOException {
        Dest d = new Dest();
        String rel = Environment.DIRECTORY_DOWNLOADS + "/" + OUT_DIR + sub;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, displayName);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/octet-stream");
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri uri = act.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) throw new IOException("无法在「下载」里创建文件");
            d.uri = uri;
            d.out = act.getContentResolver().openOutputStream(uri);
            if (d.out == null) throw new IOException("打不开新文件的输出流");
            d.shown = "下载/" + OUT_DIR + sub + "/" + displayName;
            return d;
        }
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                OUT_DIR + sub);
        if (!dir.exists() && !dir.mkdirs()) {
            dir = new File(act.getExternalFilesDir(null), OUT_DIR + sub);
            if (dir == null || (!dir.exists() && !dir.mkdirs())) throw new IOException("无法创建输出目录");
        }
        File f = new File(dir, displayName);
        d.file = f;
        d.out = new FileOutputStream(f);
        d.shown = f.getAbsolutePath();
        return d;
    }

    private void addFile(Uri uri) {
        if (uri == null || files.contains(uri)) return;
        files.add(uri);
        names.add(OpenInbox.nameOf(act, uri));
    }

    private byte[] loadKey() {
        android.content.SharedPreferences sp = act.getSharedPreferences(PREFS, Activity.MODE_PRIVATE);
        String s = sp.getString(PREF_KEY, null);
        if (s != null) {
            try {
                byte[] k = Base64.decode(s, Base64.NO_WRAP);
                if (k.length == VaultCrypto.KEY_BYTES) {
                    userKey = k;
                    return k;
                }
            } catch (Throwable ignored) {
            }
        }
        byte[] k = VaultCrypto.random(VaultCrypto.KEY_BYTES);
        sp.edit().putString(PREF_KEY, Base64.encodeToString(k, Base64.NO_WRAP)).apply();
        userKey = k;
        return k;
    }

    private void saveKey(byte[] k) {
        userKey = k;
        act.getSharedPreferences(PREFS, Activity.MODE_PRIVATE)
                .edit().putString(PREF_KEY, Base64.encodeToString(k, Base64.NO_WRAP)).apply();
    }

    private void importKeyFromUri(Uri uri) {
        try {
            byte[] raw = readSmall(uri);
            byte[] k = VaultCrypto.decodeKeyText(new String(raw, "UTF-8").trim());
            saveKey(k);
        } catch (Throwable ignored) {
        }
    }

    private void writeKeyToUri(Uri uri) {
        try {
            OutputStream out = act.getContentResolver().openOutputStream(uri, "wt");
            if (out != null) {
                try {
                    out.write(VaultCrypto.encodeKeyText(userKey).getBytes("UTF-8"));
                    out.flush();
                } finally {
                    out.close();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private InputStream openIn(Uri uri) throws IOException {
        InputStream in = act.getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("打不开输入流");
        return in;
    }

    private byte[] readSmall(Uri uri) throws IOException {
        InputStream in = openIn(uri);
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n, guard = 0;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
                guard += n;
                if (guard > 64 * 1024) throw new IOException("文件太大，不像是密钥文件");
            }
            return bos.toByteArray();
        } finally {
            closeQuietly(in);
        }
    }

    private File copyToCache(Uri uri, String name) throws IOException {
        File dir = new File(act.getCacheDir(), "vault-in");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("缓存目录不可用");
        File f = new File(dir, "in-" + System.nanoTime() + "-" + safeName(name));
        InputStream in = openIn(uri);
        try {
            OutputStream out = new FileOutputStream(f);
            try {
                byte[] buf = new byte[1 << 16];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                out.flush();
            } finally {
                out.close();
            }
        } finally {
            closeQuietly(in);
        }
        return f;
    }

    private long lastModified(Uri uri) {
        try (Cursor c = act.getContentResolver().query(uri,
                new String[]{MediaStore.MediaColumns.DATE_MODIFIED}, null, null, null)) {
            if (c != null && c.moveToFirst() && !c.isNull(0)) {
                long v = c.getLong(0);
                return v > 100000000000L ? v : v * 1000L;
            }
        } catch (Throwable ignored) {
        }
        return System.currentTimeMillis();
    }

    private static String baseName(String name) {
        return name == null || name.isEmpty() ? "文件" : name;
    }

    private static String safeName(String name) {
        if (name == null || name.isEmpty()) return "解密文件";
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        String s = slash >= 0 ? name.substring(slash + 1) : name;
        s = s.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (s.isEmpty() || ".".equals(s) || "..".equals(s)) return "解密文件";
        return s;
    }

    private static void closeQuietly(Closeable c) {
        if (c == null) return;
        try {
            c.close();
        } catch (Throwable ignored) {
        }
    }

    private static String msg(Throwable t) {
        if (t instanceof VaultException) return ((VaultException) t).display();
        String m = t.getMessage();
        return m != null && m.length() > 0 ? m : t.getClass().getSimpleName();
    }

    private static String errStr(String m) {
        return err(m).toString();
    }

    private static String okMsgStr(String m) {
        return okMsg(m).toString();
    }

    private static JSONObject okMsg(String m) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", true);
            o.put("message", m == null ? "" : m);
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static JSONObject err(String m) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", false);
            o.put("message", m == null ? "" : m);
        } catch (Throwable ignored) {
        }
        return o;
    }
}
