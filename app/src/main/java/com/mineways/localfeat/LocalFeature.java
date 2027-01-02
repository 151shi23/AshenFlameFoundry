package com.mineways.localfeat;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

/**
 * 一条「本地功能」声明。
 *
 * <p>以前新增一个本地工具要同时改四处：{@code MainActivity.LOCAL_TOOLS} 加行、{@code rows()} 里补
 * 云控门禁 if、{@code HomeIndex.iconFor()} 加图标分支、{@code HomeIndex.target()} 加 Intent 分支，
 * 漏一处就出现「列表里有但点不进 / 图标是通用扳手 / 云控关不掉」。现在这些全部收进一条声明：
 *
 * <pre>
 * LocalFeatures.add(new LocalFeature.Builder("storage", "存储中心", "说明", R.drawable.ic_storage,
 *         StorageCenterActivity.class).flag("storage_on", true).build());
 * </pre>
 *
 * <p>新增 = 写 Activity + 在 {@link LocalFeatures} 的静态块里加这一行；下架 = 删这一行，或把
 * {@code flag} 对应的云控开关置 0，或运行时 {@link LocalFeatures#setEnabled} 本地关掉。
 */
public final class LocalFeature {

    /** 调用方需要自定义 Intent（带 extra 等）时提供。 */
    public interface IntentFactory {
        Intent make(Context c);
    }

    /** 除云控开关之外的自定义门禁（比如「按机型裁剪」这类）。 */
    public interface Gate {
        boolean open(Context c);
    }

    /** 唯一键：图标键、云端 page 键、本地开关键共用。 */
    public final String key;
    public final String title;
    public final String desc;
    public final int iconRes;
    public final boolean paid;
    public final boolean homepage;
    public final Class<? extends Activity> target;
    public final IntentFactory intentFactory;
    /** 云控开关名（空 = 不受云控控制，只受本地开关与 enabled 控制）。 */
    public final String flag;
    public final boolean flagDefault;
    /** 出厂默认是否上架。 */
    public final boolean enabled;
    public final Gate gate;

    private LocalFeature(Builder b) {
        this.key = b.key;
        this.title = b.title;
        this.desc = b.desc;
        this.iconRes = b.iconRes;
        this.paid = b.paid;
        this.homepage = b.homepage;
        this.target = b.target;
        this.intentFactory = b.intentFactory;
        this.flag = b.flag;
        this.flagDefault = b.flagDefault;
        this.enabled = b.enabled;
        this.gate = b.gate;
    }

    /** 页面/清单里展示的标签（与原有 LOCAL_TOOLS 第五列前的标签口径一致）。 */
    public String tags() {
        return paid ? "paid local" : "free local";
    }

    /** 真正打开这个功能用的 Intent。 */
    public Intent intent(Context c) {
        if (intentFactory != null) {
            return intentFactory.make(c);
        }
        return new Intent(c, target);
    }

    public static final class Builder {
        private final String key;
        private final String title;
        private final String desc;
        private final int iconRes;
        private final Class<? extends Activity> target;
        private boolean paid;
        private boolean homepage;
        private IntentFactory intentFactory;
        private String flag;
        private boolean flagDefault = true;
        private boolean enabled = true;
        private Gate gate;

        /** @param target 入口 Activity（必须已在 AndroidManifest 注册）；只用自定义 Intent 时可传 null。 */
        public Builder(String key, String title, String desc, int iconRes,
                Class<? extends Activity> target) {
            this.key = key;
            this.title = title;
            this.desc = desc;
            this.iconRes = iconRes;
            this.target = target;
        }

        /** 白名单档（仅影响标签与云端默认档位展示，不改变云端判定）。 */
        public Builder paid() {
            this.paid = true;
            return this;
        }

        /** 在首页工具列表和搜索中展示，代替关于页快捷入口。 */
        public Builder homepage() {
            this.homepage = true;
            return this;
        }

        /** 绑定云控布尔开关：{@code flag=0} 时整条入口与页面一起下架。 */
        public Builder flag(String cloudFlag, boolean defaultValue) {
            this.flag = cloudFlag;
            this.flagDefault = defaultValue;
            return this;
        }

        /** 出厂默认不上架（灰度：配好云控再放开，或本地开关打开）。 */
        public Builder disabledByDefault() {
            this.enabled = false;
            return this;
        }

        /** 追加自定义门禁，和云控开关是「且」的关系。 */
        public Builder gate(Gate g) {
            this.gate = g;
            return this;
        }

        /** 自定义 Intent 构造（带 extra 的入口用它）。 */
        public Builder intent(IntentFactory f) {
            this.intentFactory = f;
            return this;
        }

        public LocalFeature build() {
            if (key == null || key.trim().length() == 0) {
                throw new IllegalArgumentException("local feature key required");
            }
            return new LocalFeature(this);
        }
    }
}
