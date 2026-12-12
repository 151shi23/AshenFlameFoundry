package com.mineways.plaza;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 一条资源。官方资源与云盘资源共用，字段按 source 分支校验。 */
public final class PlazaItem {

    private static final String CAT = "cat-[a-z0-9-]{1,60}";

    public final String id;
    public final String source;       // official / cloud
    public final String type;         // map / model / texture / other
    public final String creatorId;
    public final String title;
    public final String summary;
    public final String author;
    public final String license;
    public final String licenseName;   // 协议显示名，如「CC BY 4.0 署名」
    public final String licenseUrl;    // 协议全文（https）
    public final String attribution;   // 署名 / 出处声明
    public final boolean thirdParty;   // 第三方传输（非原作者上传）
    public final String category;      // 大分类 id（主分类）
    public final String subcategory;   // 小分类 id（主分类）
    public final List<String> categoryIds;     // 全部大分类 id
    public final List<String> subcategoryIds;  // 全部小分类 id
    public final String version;
    public final String updatedAt;
    public final String releaseTag;
    public final String assetName;
    public final long size;
    public final String sha256;
    public final String mime;
    public final String previewCover;
    public final String previewModel;
    public final List<String> gallery;
    public final List<String> tags;
    // 模型详情协议（catalog.json 的 model 对象，见下方注释）
    public final String modelProtocol;       // 协议标识，如 CC-BY-4.0 / CC0-1.0 / LicenseRef-Proprietary
    public final String modelProtocolName;   // 协议显示名，如「署名 4.0 国际」
    public final String modelProtocolUrl;    // 协议全文（https）
    public final String modelUsage;          // 额外使用限制 / 署名格式
    public final String modelFormat;         // 文件格式，如 glb / pmx / obj
    public final String modelSoftware;       // 制作软件，如 Blockbench / Blender
    public final long modelPolygons;         // 面数，-1 表示未标
    public final int modelBones;             // 骨骼数，-1 表示未标
    public final int modelAnimations;        // 动画数，-1 表示未标
    public final boolean allowCommercial;    // 允许商用
    public final boolean allowModify;        // 允许修改 / 二次创作
    public final boolean requireCredit;      // 必须署名
    public final String modelJson;           // 原始 model 对象的紧凑 JSON（详情页「字段」用）
    // 云盘
    public final String provider;
    public final String shareUrl;
    public final String accessCode;
    public final String cloudFileName;
    public final String cloudNote;
    public final String reviewedAt;

    private PlazaItem(JSONObject o) {
        id = o.optString("id", "").trim();
        source = o.optString("source", "official").trim().toLowerCase(Locale.ROOT);
        type = o.optString("type", "other").trim().toLowerCase(Locale.ROOT);
        creatorId = o.optString("creator_id", "").trim();
        title = o.optString("title", "").trim();
        summary = o.optString("summary", "").trim();
        author = o.optString("author", "").trim();
        license = o.optString("license", "").trim();
        licenseName = o.optString("license_name", "").trim();
        licenseUrl = o.optString("license_url", "").trim();
        attribution = o.optString("attribution", "").trim();
        thirdParty = o.optBoolean("third_party", false);
        category = o.optString("category", "").trim().toLowerCase(Locale.ROOT);
        subcategory = o.optString("subcategory", "").trim().toLowerCase(Locale.ROOT);
        Set<String> bigSet = new LinkedHashSet<>();
        Set<String> smallSet = new LinkedHashSet<>();
        if (category.length() > 0) bigSet.add(category);
        if (subcategory.length() > 0) smallSet.add(subcategory);
        JSONArray cats = o.optJSONArray("categories");
        if (cats != null) {
            for (int i = 0; i < cats.length() && i < 8; i++) {
                JSONObject c = cats.optJSONObject(i);
                if (c == null) continue;
                String bc = c.optString("category", "").trim().toLowerCase(Locale.ROOT);
                String sc = c.optString("subcategory", "").trim().toLowerCase(Locale.ROOT);
                if (bc.length() == 0) continue;
                bigSet.add(bc);
                if (sc.length() > 0) smallSet.add(sc);
            }
        }
        categoryIds = Collections.unmodifiableList(new ArrayList<>(bigSet));
        subcategoryIds = Collections.unmodifiableList(new ArrayList<>(smallSet));
        version = o.optString("version", "").trim();
        updatedAt = o.optString("updated_at", "").trim();
        releaseTag = o.optString("release_tag", "").trim();
        JSONObject file = o.optJSONObject("file");
        assetName = file == null ? "" : file.optString("asset_name", "").trim();
        size = file == null ? -1 : file.optLong("size", -1);
        sha256 = file == null ? "" : file.optString("sha256", "").trim().toLowerCase(Locale.ROOT);
        mime = file == null ? "" : file.optString("mime", "").trim();
        JSONObject pv = o.optJSONObject("preview");
        previewCover = pv == null ? "" : pv.optString("cover", "").trim();
        previewModel = pv == null ? "" : pv.optString("model_3d", "").trim();
        gallery = readStrings(pv == null ? null : pv.optJSONArray("gallery"));
        tags = readStrings(o.optJSONArray("tags"));
        JSONObject model = o.optJSONObject("model");
        modelProtocol = text(model, "protocol").toUpperCase(Locale.ROOT);
        modelProtocolName = text(model, "protocol_name");
        modelProtocolUrl = text(model, "protocol_url");
        modelUsage = text(model, "usage");
        modelFormat = text(model, "format").toLowerCase(Locale.ROOT);
        modelSoftware = text(model, "software");
        modelPolygons = model == null ? -1 : model.optLong("polygons", -1);
        modelBones = model == null ? -1 : model.optInt("bones", -1);
        modelAnimations = model == null ? -1 : model.optInt("animations", -1);
        allowCommercial = model != null && model.optBoolean("allow_commercial", false);
        allowModify = model != null && model.optBoolean("allow_modify", false);
        requireCredit = model != null && model.optBoolean("require_credit", true);
        String raw = model == null ? "" : model.toString();
        modelJson = raw.length() <= 4000 ? raw : "";
        JSONObject cloud = o.optJSONObject("cloud");
        provider = o.optString("provider", cloud == null ? "" : cloud.optString("provider", ""))
                .trim().toLowerCase(Locale.ROOT);
        shareUrl = cloud == null ? "" : cloud.optString("share_url", "").trim();
        accessCode = cloud == null ? "" : cloud.optString("access_code", "").trim();
        cloudFileName = cloud == null ? "" : cloud.optString("file_name", "").trim();
        cloudNote = cloud == null ? "" : cloud.optString("note", "").trim();
        reviewedAt = o.optString("reviewed_at", "").trim();
    }

    public static PlazaItem parse(JSONObject o) {
        if (o == null) return null;
        PlazaItem it = new PlazaItem(o);
        return it.valid() ? it : null;
    }

    private boolean valid() {
        if (id.length() == 0 || id.length() > 80) return false;
        if (!id.matches("[a-zA-Z0-9._-]+")) return false;
        if (!("official".equals(source) || "cloud".equals(source))) return false;
        if (!("map".equals(type) || "model".equals(type)
                || "texture".equals(type) || "other".equals(type))) return false;
        if (title.length() == 0 || title.length() > 120) return false;
        if (summary.length() > 500 || author.length() > 80 || license.length() == 0) return false;
        if (licenseName.length() > 80 || attribution.length() > 300) return false;
        if (!licenseUrl.isEmpty() && !PlazaRepo.https(licenseUrl)) return false;
        if (thirdParty && attribution.length() == 0) return false;
        if (category.length() > 0 && !category.matches(CAT)) return false;
        if (subcategory.length() > 0 && !subcategory.matches(CAT)) return false;
        if (subcategory.length() > 0 && category.length() == 0) return false;
        if (categoryIds.size() > 8 || subcategoryIds.size() > 8) return false;
        for (String c : categoryIds) if (!c.matches(CAT)) return false;
        for (String s : subcategoryIds) if (!s.matches(CAT)) return false;
        if (updatedAt.length() == 0) return false;
        if (creatorId.length() > 80) return false;
        if (modelProtocol.length() > 40) return false;
        // CC-BY-4.0 / LicenseRef-Proprietary 都带连字符；旧正则会把所有模型资源判无效。
        if (!modelProtocol.isEmpty() && !modelProtocol.matches("[A-Z0-9._:\\-]+")) return false;
        if (modelProtocolName.length() > 80 || modelSoftware.length() > 60) return false;
        if (modelUsage.length() > 600 || modelFormat.length() > 24) return false;
        if (!modelProtocolUrl.isEmpty() && !PlazaRepo.https(modelProtocolUrl)) return false;
        if (modelPolygons < -1 || modelPolygons > 20000000L) return false;
        if (modelBones < -1 || modelBones > 20000) return false;
        if (modelAnimations < -1 || modelAnimations > 10000) return false;

        if (isOfficial()) {
            if (!PlazaRepo.validTag(releaseTag)) return false;
            if (!PlazaRepo.validAsset(assetName)) return false;
            if (size <= 0 || !PlazaRepo.validSha(sha256)) return false;
            if (!previewCover.isEmpty() && !PlazaRepo.trustedPreview(previewCover, releaseTag)) {
                return false;
            }
            if (!previewModel.isEmpty() && !PlazaRepo.trustedPreview(previewModel, releaseTag)) {
                return false;
            }
            for (String g : gallery) {
                if (!PlazaRepo.trustedPreview(g, releaseTag)) return false;
            }
        } else {
            if (!PlazaRepo.https(shareUrl)) return false;
            if (!providerAllowed(provider)) return false;
            if (reviewedAt.length() == 0) return false;
            if (cloudFileName.length() > 180) return false;
        }
        return true;
    }

    public static boolean providerAllowed(String p) {
        return "baidu".equals(p) || "quark".equals(p) || "aliyun".equals(p)
                || "123".equals(p) || "lanzou".equals(p) || "other".equals(p);
    }

    public boolean hasCategory(String id) {
        return id != null && categoryIds.contains(id);
    }

    public boolean hasSubcategory(String id) {
        return id != null && subcategoryIds.contains(id);
    }

    public static String providerLabel(String p) {        if ("baidu".equals(p)) return "百度网盘";
        if ("quark".equals(p)) return "夸克网盘";
        if ("aliyun".equals(p)) return "阿里云盘";
        if ("123".equals(p)) return "123 云盘";
        if ("lanzou".equals(p)) return "蓝奏云";
        return "云盘";
    }

    public boolean isOfficial() {
        return "official".equals(source);
    }

    public boolean isCloud() {
        return "cloud".equals(source);
    }

    /** 详情页是否有模型参数可展示（协议 / 面数 / 骨骼 / 格式等任一有值）。 */
    public boolean hasModelInfo() {
        return modelProtocol.length() > 0 || modelProtocolName.length() > 0
                || modelFormat.length() > 0 || modelSoftware.length() > 0
                || modelPolygons >= 0 || modelBones >= 0 || modelAnimations >= 0;
    }

    /** 协议显示名：优先 protocol_name，其次 protocol，最后回落 license。 */
    public String protocolLabel() {
        if (modelProtocolName.length() > 0) return modelProtocolName;
        if (modelProtocol.length() > 0) return modelProtocol;
        return license;
    }

    /** 许可协议显示名：优先 license_name，其次 license。 */
    public String licenseLabel() {
        return licenseName.length() > 0 ? licenseName : license;
    }

    public String downloadUrl() {
        return isOfficial() ? PlazaRepo.releaseUrl(releaseTag, assetName) : shareUrl;
    }

    public String downloadName() {
        if (isOfficial()) return assetName;
        return cloudFileName.isEmpty() ? (id + ".zip") : cloudFileName;
    }

    public String sizeText() {
        return size > 0 ? PlazaRepo.humanSize(size) : "大小未标";
    }

    public String typeLabel() {
        if ("map".equals(type)) return "地图";
        if ("model".equals(type)) return "人物模型";
        if ("texture".equals(type)) return "纹理包";
        return "通用资源";
    }

    public String sourceLabel() {
        return isOfficial() ? "官方" : providerLabel(provider);
    }

    public String ext() {
        String n = downloadName().toLowerCase(Locale.ROOT);
        int dot = n.lastIndexOf('.');
        return dot < 0 ? "" : n.substring(dot + 1);
    }

    /** 读一个可选的字符串字段：null 对象 / null 值都当空串。 */
    private static String text(JSONObject o, String key) {
        return o == null ? "" : o.optString(key, "").trim();
    }

    private static List<String> readStrings(JSONArray a) {
        if (a == null) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        for (int i = 0; i < a.length() && out.size() < 12; i++) {
            String s = a.optString(i, "").trim();
            if (s.length() > 0 && s.length() <= 160) out.add(s);
        }
        return out;
    }
}
