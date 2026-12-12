package com.mineways.plaza;

import org.json.JSONObject;

import java.util.Locale;

/** search.json 里的分类：大分类（level=big）+ 小分类（level=small，带 parent）。 */
public final class PlazaCategory {
    public final String id;
    public final String label;
    public final String type;   // all / map / model / texture / other
    public final String tag;
    public final String level;  // big / small
    public final String parent; // 小分类所属大分类 id

    private PlazaCategory(JSONObject o) {
        id = o.optString("id", "").trim();
        label = o.optString("label", "").trim();
        type = o.optString("type", "all").trim().toLowerCase(Locale.ROOT);
        tag = o.optString("tag", "").trim();
        String lv = o.optString("level", "small").trim().toLowerCase(Locale.ROOT);
        level = "big".equals(lv) ? "big" : "small";
        parent = o.optString("parent", "").trim();
    }

    public boolean isBig() {
        return "big".equals(level);
    }

    public static PlazaCategory parse(JSONObject o) {
        if (o == null) return null;
        PlazaCategory c = new PlazaCategory(o);
        if (!c.id.matches("[a-zA-Z0-9._-]{1,80}")) return null;
        if (c.label.length() == 0 || c.label.length() > 16) return null;
        if (!("all".equals(c.type) || "map".equals(c.type) || "model".equals(c.type)
                || "texture".equals(c.type) || "other".equals(c.type))) return null;
        if (c.tag.length() > 40) return null;
        if (c.parent.length() > 80) return null;
        if (c.isBig() && c.parent.length() > 0) return null;
        // level/parent 可缺省：旧目录的扁平分类继续可用
        return c;
    }
}
