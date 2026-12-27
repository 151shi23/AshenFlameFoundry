package com.mineways.plugin;

import android.app.Activity;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.AutoCompleteTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/** 原生控件探针：在被保留（GONE）的原 Activity 子 View 树里采集控件与执行操作。 */
final class NativeViewProbe {

    private static final class Item {
        View v;
        int seq;
        int seqAll;
        boolean visible = true;
        String key;
        String keyOverride;
        String type;
        String group = "";
        String label = "";
    }

    private static final class Coll {
        final List<Item> items = new ArrayList<>();
        final java.util.Map<String, View> groups = new java.util.HashMap<>();
        final int[] gc = {0};
    }

    private static Coll collect(Activity act, boolean includeHidden) {
        Coll c = new Coll();
        for (View root : NativePageHost.originalRoots(act)) walk(root, c, true, "", "", true, includeHidden);
        Resources res = act.getResources();
        int visibleSeq = 0;
        for (int i = 0; i < c.items.size(); i++) {
            Item it = c.items.get(i);
            it.seqAll = i;
            if (it.visible) {
                it.seq = visibleSeq++;
            } else {
                it.seq = -1;
            }
            String idName = null;
            try {
                if (it.v.getId() != View.NO_ID) idName = res.getResourceEntryName(it.v.getId());
            } catch (Throwable ignored) {}
            if (it.keyOverride != null) it.key = it.keyOverride;
            else if (idName != null) it.key = "id:" + idName;
            else it.key = "seq:" + (it.visible ? it.seq : it.seqAll);
        }
        return c;
    }

    private static void walk(View v, Coll c, boolean isRoot, String group, String label,
                             boolean ancestorVisible, boolean includeHidden) {
        if (v == null) return;
        // 根节点本身被宿主置 GONE（整棵原树隐藏），根的可视性按 true 处理；子节点的可见性才代表折叠/展开状态
        boolean selfVis = isRoot ? true : (ancestorVisible && v.getVisibility() == View.VISIBLE);
        if (!isRoot && !selfVis && !includeHidden) return;
        if (v instanceof android.webkit.WebView || v instanceof android.view.SurfaceView
                || v instanceof android.view.TextureView) return;

        String nextGroup = group;
        String nextLabel = label;
        boolean cellEmitted = false;
        if (!isRoot && v instanceof ViewGroup && v.isClickable()
                && !(v instanceof CompoundButton) && !(v instanceof android.widget.Switch)
                && typeOf(v) == null) {
            String gid = "g" + (c.gc[0]++);
            c.groups.put(gid, v);
            if (group == null || group.isEmpty()) {
                Item cell = new Item();
                cell.v = v;
                cell.type = "cell";
                cell.group = gid;
                cell.keyOverride = "group:" + gid;
                cell.visible = selfVis;
                c.items.add(cell);
                nextGroup = gid;
                cellEmitted = true;
            }
        }

        String type = typeOf(v);
        if (type != null) {
            Item it = new Item();
            it.v = v;
            it.type = type;
            it.group = group;
            it.visible = selfVis;
            if ("edit".equals(type) || "spinner".equals(type) || "seek".equals(type)) {
                it.label = label == null ? "" : label;
            }
            c.items.add(it);
        }
        if (!cellEmitted && type == null && v instanceof TextView && !(v instanceof EditText)) {
            String t = ((TextView) v).getText() == null ? "" : ((TextView) v).getText().toString().trim();
            if (!t.isEmpty() && t.length() <= 60) nextLabel = t;
        }
        if (v instanceof ViewGroup && !(v instanceof CompoundButton) && !(v instanceof android.widget.Switch)) {
            ViewGroup g = (ViewGroup) v;
            String curLabel = nextLabel;
            for (int i = 0; i < g.getChildCount(); i++) {
                View ch = g.getChildAt(i);
                walk(ch, c, false, nextGroup, curLabel, selfVis, includeHidden);
                if (!cellEmitted && ch != null && ch.getVisibility() == View.VISIBLE
                        && ch instanceof TextView && !(ch instanceof EditText)
                        && typeOf(ch) == null) {
                    CharSequence s = ((TextView) ch).getText();
                    if (s != null && s.toString().trim().length() > 0 && s.length() <= 60) {
                        curLabel = s.toString().trim();
                    }
                }
            }
        }
    }

    private static List<String> firstTexts(ViewGroup v) {
        List<String> out = new ArrayList<>();
        collectFirstTexts(v, out);
        return out;
    }

    private static void collectFirstTexts(View v, List<String> out) {
        if (v == null || out.size() >= 2) return;
        if (v.getVisibility() != View.VISIBLE) return;
        if (v instanceof CompoundButton || v instanceof android.widget.Button
                || v instanceof android.widget.EditText) return;
        if (v instanceof TextView) {
            CharSequence s = ((TextView) v).getText();
            if (s != null && s.toString().trim().length() > 0) out.add(s.toString().trim());
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount() && out.size() < 2; i++) collectFirstTexts(g.getChildAt(i), out);
        }
    }

    private static String typeOf(View v) {
        if (v instanceof EditText) return "edit";
        if (v instanceof CompoundButton) return "switch";
        if (v instanceof SeekBar) return "seek";
        if (v instanceof ProgressBar) return "progress";
        if (v instanceof Spinner) return "spinner";
        if (v instanceof android.widget.Button || v instanceof android.widget.ImageButton
                || v.getClass().getName().contains("Button")) return "button";
        if (v instanceof ImageView) return "image";
        if (v instanceof TextView) return v.isClickable() ? "button" : "text";
        return v.isClickable() && v.getContentDescription() != null ? "button" : null;
    }

    private static String textOf(View v) {
        if (v instanceof Spinner) {
            Object sel = ((Spinner) v).getSelectedItem();
            return sel == null ? "" : sel.toString();
        }
        if (v instanceof TextView) {
            CharSequence s = ((TextView) v).getText();
            return s == null ? "" : s.toString();
        }
        CharSequence cd = v.getContentDescription();
        return cd == null ? "" : cd.toString();
    }

    private static int bgColorOf(View v) {
        try {
            android.graphics.drawable.Drawable d = v.getBackground();
            if (d instanceof ColorDrawable) return ((ColorDrawable) d).getColor();
            if (d instanceof GradientDrawable && android.os.Build.VERSION.SDK_INT >= 24) {
                android.content.res.ColorStateList c = ((GradientDrawable) d).getColor();
                if (c != null) return c.getDefaultColor();
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    static String snapshot(Activity act) {
        return snapshot(act, false);
    }

    /** 含隐藏控件（折叠面板内）的全量快照：额外输出 visible 标记；隐藏项 seq 使用全量序号。 */
    static String snapshotAll(Activity act) {
        return snapshot(act, true);
    }

    private static String snapshot(Activity act, boolean includeHidden) {
        try {
            JSONArray arr = new JSONArray();
            for (Item it : collect(act, includeHidden).items) {
                JSONObject o = new JSONObject();
                o.put("key", it.key);
                o.put("seq", it.visible ? it.seq : it.seqAll);
                o.put("seqAll", it.seqAll);
                if (includeHidden) o.put("visible", it.visible);
                o.put("type", it.type);
                String t = textOf(it.v);
                o.put("text", t.length() > 6000 ? t.substring(0, 6000) : t);
                if (it.v instanceof EditText) {
                    CharSequence h = ((EditText) it.v).getHint();
                    o.put("hint", h == null ? "" : h.toString());
                }
                if (it.v instanceof CompoundButton) o.put("checked", ((CompoundButton) it.v).isChecked());
                if (it.v instanceof SeekBar) {
                    o.put("progress", ((SeekBar) it.v).getProgress());
                    o.put("max", ((SeekBar) it.v).getMax());
                } else if (it.v instanceof ProgressBar) {
                    o.put("progress", ((ProgressBar) it.v).getProgress());
                    o.put("max", ((ProgressBar) it.v).getMax());
                }
                o.put("enabled", it.v.isEnabled());
                o.put("group", it.group);
                if (it.label != null && it.label.length() > 0) o.put("label", it.label);
                if (it.v instanceof ProgressBar) {
                    o.put("indeterminate", ((ProgressBar) it.v).isIndeterminate());
                }
                if (it.v instanceof Spinner) {
                    try {
                        android.widget.SpinnerAdapter ad = ((Spinner) it.v).getAdapter();
                        if (ad != null) {
                            JSONArray a = new JSONArray();
                            int n = Math.min(40, ad.getCount());
                            for (int k = 0; k < n; k++) {
                                Object item = ad.getItem(k);
                                a.put(item == null ? "" : item.toString());
                            }
                            o.put("options", a);
                            o.put("selectedIndex", ((Spinner) it.v).getSelectedItemPosition());
                        }
                    } catch (Throwable ignored) {}
                }
                if ("cell".equals(it.type) && it.v instanceof ViewGroup) {
                    List<String> txts = firstTexts((ViewGroup) it.v);
                    o.put("text", txts.size() > 0 ? (txts.get(0).length() > 300 ? txts.get(0).substring(0, 300) : txts.get(0)) : "");
                    if (txts.size() > 1) {
                        String sub = txts.get(1);
                        o.put("sub", sub.length() > 400 ? sub.substring(0, 400) : sub);
                    }
                }
                o.put("bgColor", bgColorOf(it.v));
                if (it.v instanceof TextView) {
                    o.put("textColor", ((TextView) it.v).getCurrentTextColor());
                }
                arr.put(o);
            }
            return arr.toString();
        } catch (Throwable t) {
            return "[]";
        }
    }

    private static List<Item> filterType(List<Item> in, String wantType) {
        if (wantType == null) return in;
        List<Item> out = new ArrayList<>();
        for (Item it : in) if (wantType.equals(it.type)) out.add(it);
        return out;
    }

    private static List<Item> poolOf(List<Item> items, boolean visible) {
        List<Item> out = new ArrayList<>();
        for (Item it : items) if (it.visible == visible) out.add(it);
        return out;
    }

    /** 查找控件：先可见控件，再隐藏控件（折叠面板内）；seq 选择器分别对 visible seq / seqAll 生效。 */
    private static Item find(List<Item> items, String selector, String typeFilter) {
        Item r = findIn(poolOf(items, true), selector, typeFilter, false);
        if (r != null) return r;
        return findIn(poolOf(items, false), selector, typeFilter, true);
    }

    private static Item findIn(List<Item> items, String selector, String typeFilter, boolean hiddenPool) {
        if (selector == null || selector.trim().isEmpty()) return null;
        String s = selector.trim();
        if (s.startsWith("id:")) {
            for (Item it : items) if (typeFilter == null || typeFilter.equals(it.type)) {
                if (it.key.equals(s)) return it;
            }
            return null;
        }
        if (s.startsWith("seq:")) {
            String rest = s.substring(4).trim();
            String checkText = null;
            int bar = rest.indexOf('|');
            if (bar >= 0) { checkText = rest.substring(bar + 1).trim(); rest = rest.substring(0, bar).trim(); }
            try {
                int idx = Integer.parseInt(rest);
                for (Item it : items) {
                    int num = hiddenPool ? it.seqAll : it.seq;
                    if (num == idx && (typeFilter == null || typeFilter.equals(it.type))) {
                        if (checkText == null || textOf(it.v).startsWith(checkText) || checkText.startsWith(textOf(it.v)))
                            return it;
                    }
                }
            } catch (Throwable ignored) {}
            // seq 失效时退回文本匹配
            if (checkText != null && !checkText.isEmpty()) s = checkText; else return null;
        }
        String want = s.startsWith("text:") ? s.substring(5) : s;
        List<Item> pool = filterType(items, typeFilter);
        for (Item it : pool) if (it.key.equals(want)) return it;
        for (Item it : pool) if (textOf(it.v).equals(want)) return it;
        for (Item it : pool) {
            if (it.v instanceof EditText) {
                CharSequence h = ((EditText) it.v).getHint();
                if (h != null && h.toString().equals(want)) return it;
            }
        }
        String low = want.toLowerCase(java.util.Locale.ROOT);
        for (Item it : pool) if (textOf(it.v).toLowerCase(java.util.Locale.ROOT).contains(low)) return it;
        for (Item it : pool) {
            if (it.v instanceof EditText) {
                CharSequence h = ((EditText) it.v).getHint();
                if (h != null && h.toString().toLowerCase(java.util.Locale.ROOT).contains(low)) return it;
            }
        }
        return null;
    }

    static boolean click(Activity act, final String selector) {
        if (act == null) return false;
        final boolean[] ok = {false};
        Runnable r = new Runnable() {
            @Override public void run() {
                Coll col = collect(act, true);
                if (selector != null && selector.startsWith("group:")) {
                    View gv = col.groups.get(selector.substring(6).trim());
                    if (gv != null) { gv.performClick(); ok[0] = true; }
                    return;
                }
                List<Item> all = col.items;
                Item it = find(filterType(all, "button"), selector, null);
                if (it == null) it = find(all, selector, null);
                if (it == null) return;
                View target = it.v;
                if (!target.isClickable()) {
                    ViewParent p = target.getParent();
                    while (p instanceof ViewGroup) {
                        View pv = (View) p;
                        if (pv.isClickable()) { target = pv; break; }
                        p = pv.getParent();
                    }
                }
                target.performClick();
                ok[0] = true;
            }
        };
        runUi(act, r);
        return ok[0];
    }

    /** 真人式长按：DOWN → 等待 holdMs → UP → performClick，供带按压时长校验的按钮使用。 */
    static boolean longClick(Activity act, final String selector, final int holdMs) {
        if (act == null) return false;
        final int hold = holdMs <= 0 ? 1300 : Math.min(holdMs, 5000);
        final boolean[] ok = {false};
        runUi(act, new Runnable() {
            @Override public void run() {
                Coll col = collect(act, true);
                Item it = find(filterType(col.items, "button"), selector, null);
                if (it == null) it = find(col.items, selector, null);
                if (it == null) return;
                final View target = it.v;
                long now = System.currentTimeMillis();
                MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, 0, 0, 0);
                down.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                target.dispatchTouchEvent(down);
                down.recycle();
                ok[0] = true;
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override public void run() {
                        long t = System.currentTimeMillis();
                        MotionEvent up = MotionEvent.obtain(t, t, MotionEvent.ACTION_UP, 0, 0, 0);
                        up.setSource(android.view.InputDevice.SOURCE_TOUCHSCREEN);
                        target.dispatchTouchEvent(up);
                        up.recycle();
                        target.performClick();
                    }
                }, hold);
            }
        });
        return ok[0];
    }

    static boolean setText(Activity act, final String selector, final String text) {
        final boolean[] ok = {false};
        Runnable r = new Runnable() {
            @Override public void run() {
                Item it = find(collect(act, true).items, selector, "edit");
                if (it != null && it.v instanceof EditText) {
                    EditText et = (EditText) it.v;
                    et.setText(text == null ? "" : text);
                    try { et.setSelection(et.length()); } catch (Throwable ignored) {}
                    ok[0] = true;
                }
            }
        };
        runUi(act, r);
        return ok[0];
    }

    static boolean setChecked(Activity act, final String selector, final boolean checked) {
        final boolean[] ok = {false};
        Runnable r = new Runnable() {
            @Override public void run() {
                Item it = find(collect(act, true).items, selector, "switch");
                if (it != null && it.v instanceof CompoundButton) {
                    CompoundButton cb = (CompoundButton) it.v;
                    if (cb.isChecked() != checked) cb.setChecked(checked);
                    ok[0] = true;
                }
            }
        };
        runUi(act, r);
        return ok[0];
    }

    static boolean select(Activity act, final String selector, final String value) {
        if (act == null || selector == null || value == null) return false;
        final boolean[] ok = {false};
        runUi(act, new Runnable() {
            @Override public void run() {
                Item it = find(collect(act, true).items, selector, "spinner");
                if (it == null || !(it.v instanceof Spinner)) return;
                Spinner sp = (Spinner) it.v;
                android.widget.SpinnerAdapter ad = sp.getAdapter();
                if (ad == null || ad.getCount() == 0) return;
                String raw = value.trim();
                int pos = -1;
                try {
                    if (raw.startsWith("#")) {
                        int idx = Integer.parseInt(raw.substring(1).trim());
                        if (idx >= 0 && idx < ad.getCount()) pos = idx;
                    } else {
                        String want = raw.startsWith("text:") ? raw.substring(5).trim() : raw;
                        for (int i = 0; i < ad.getCount(); i++) {
                            Object o = ad.getItem(i);
                            if (o != null && want.equals(o.toString())) { pos = i; break; }
                        }
                        if (pos < 0) {
                            for (int i = 0; i < ad.getCount(); i++) {
                                Object o = ad.getItem(i);
                                if (o != null && o.toString().contains(want)) { pos = i; break; }
                            }
                        }
                        if (pos < 0) {
                            int idx = Integer.parseInt(want);
                            if (idx >= 0 && idx < ad.getCount()) pos = idx;
                        }
                    }
                } catch (Throwable ignored) {}
                if (pos < 0) return;
                if (sp.getSelectedItemPosition() != pos) sp.setSelection(pos);
                ok[0] = true;
            }
        });
        return ok[0];
    }

    static boolean setProgress(Activity act, final String selector, final int progress) {
        final boolean[] ok = {false};
        Runnable r = new Runnable() {
            @Override public void run() {
                Item it = find(collect(act, true).items, selector, "seek");
                if (it != null && it.v instanceof SeekBar) {
                    ((SeekBar) it.v).setProgress(progress);
                    ok[0] = true;
                }
            }
        };
        runUi(act, r);
        return ok[0];
    }

    static String options(Activity act, final String selector) {
        final String[] out = {"[]"};
        runUi(act, new Runnable() {
            @Override public void run() {
                List<Item> all = collect(act, true).items;
                Item it = find(all, selector, "edit");
                if (it == null) it = find(all, selector, null);
                try {
                    JSONArray a = new JSONArray();
                    if (it != null && it.v instanceof AutoCompleteTextView) {
                        android.widget.ListAdapter ad = ((AutoCompleteTextView) it.v).getAdapter();
                        if (ad != null) for (int i = 0; i < ad.getCount(); i++) a.put(String.valueOf(ad.getItem(i)));
                    } else if (it != null && it.v instanceof Spinner) {
                        android.widget.SpinnerAdapter ad = ((Spinner) it.v).getAdapter();
                        if (ad != null) for (int i = 0; i < ad.getCount(); i++) a.put(String.valueOf(ad.getItem(i)));
                    }
                    out[0] = a.toString();
                } catch (Throwable ignored) {}
            }
        });
        return out[0];
    }

    static boolean invoke(Activity act, final String name, final String arg) {
        if (name == null || name.isEmpty()) return false;
        final boolean[] ok = {false};
        runUi(act, new Runnable() {
            @Override public void run() {
                try {
                    for (Method m : act.getClass().getDeclaredMethods()) {
                        if (!m.getName().equals(name)) continue;
                        Class<?>[] ps = m.getParameterTypes();
                        Object[] args = null;
                        if (ps.length == 0) {
                            args = new Object[0];
                        } else if (ps.length == 1 && ps[0] == String.class) {
                            args = new Object[]{arg == null ? "" : arg};
                        } else if (ps.length == 1 && View.class.isAssignableFrom(ps[0])) {
                            String idName = arg == null ? "" : arg.trim();
                            int id = idName.startsWith("id:") ? toId(act, idName.substring(3))
                                    : toId(act, idName.startsWith("R.id.") ? idName.substring(5) : idName);
                            View target = id != 0 ? act.findViewById(id) : null;
                            if (target == null && arg != null) target = act.findViewById(parseIntSafe(arg));
                            if (target == null) continue;
                            args = new Object[]{target};
                        } else continue;
                        m.setAccessible(true);
                        m.invoke(act, args);
                        ok[0] = true;
                        return;
                    }
                } catch (Throwable ignored) {}
            }
        });
        return ok[0];
    }

    private static int parseIntSafe(String s) {
        try { return Integer.parseInt(s.trim()); } catch (Throwable t) { return 0; }
    }

    private static int toId(Activity act, String entry) {
        try { return act.getResources().getIdentifier(entry, "id", act.getPackageName()); }
        catch (Throwable t) { return 0; }
    }

    /** 取原页面 ImageView 位图（二维码/预览图），返回 PNG Base64；selector 传 "image" 取首个有位图的 ImageView。 */
    static String imageBase64(Activity act, final String selector) {
        final String[] out = {""};
        runUi(act, new Runnable() {
            @Override public void run() {
                try {
                    List<Item> all = collect(act, true).items;
                    ImageView pick = null;
                    String sel = selector == null ? "" : selector.trim();
                    if (!sel.isEmpty() && !"image".equals(sel)) {
                        Item it = find(all, sel, "image");
                        if (it == null) it = find(all, sel, null);
                        if (it != null && it.v instanceof ImageView) pick = (ImageView) it.v;
                    }
                    if (pick == null) {
                        for (Item it : all) {
                            if (!(it.v instanceof ImageView)) continue;
                            ImageView iv = (ImageView) it.v;
                            if (iv.getDrawable() instanceof BitmapDrawable) {
                                Bitmap b = ((BitmapDrawable) iv.getDrawable()).getBitmap();
                                if (b != null && b.getWidth() > 0) { pick = iv; break; }
                            }
                        }
                    }
                    if (pick == null) return;
                    android.graphics.drawable.Drawable d = pick.getDrawable();
                    if (!(d instanceof BitmapDrawable)) return;
                    Bitmap src = ((BitmapDrawable) d).getBitmap();
                    if (src == null) return;
                    Bitmap bmp = src;
                    int max = 360;
                    if (src.getWidth() > max || src.getHeight() > max) {
                        float s = Math.min(max / (float) src.getWidth(), max / (float) src.getHeight());
                        bmp = Bitmap.createScaledBitmap(src, Math.max(1, Math.round(src.getWidth() * s)),
                                Math.max(1, Math.round(src.getHeight() * s)), true);
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, bos);
                    out[0] = Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP);
                } catch (Throwable ignored) {}
            }
        });
        return out[0];
    }

    private static void runUi(Activity act, Runnable r) {
        if (act == null) return;
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else act.runOnUiThread(r);
    }
}
