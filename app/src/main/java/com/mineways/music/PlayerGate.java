package com.mineways.music;

import android.content.Context;
import android.content.pm.PackageManager;

import com.mineways.Identities;
import com.mineways.cloud.CloudFlags;
import com.mineways.cloud.LoginPolicy;

import java.util.Locale;

/**
 * 本地播放器的门禁（2026-12-11 用户定版）：<b>硬性要求手机装了酷狗音乐、且用手机
 * 验证码登录过</b> —— 不再依赖白名单账号，也不再由云控总闸（player_lock）决定开关：
 *
 * <pre>
 * FLAG key=player_need_pkg  to=com.kugou.android  # 必须安装的包（默认就是酷狗音乐）
 * FLAG key=player_need_login to=kugou             # 必须登录的身份档（默认酷狗，即手机验证码登录）
 * FLAG key=player_tip       to=自定义提示语        # 拒绝时显示的一句话；写 off 不显示
 * </pre>
 *
 * <p><b>为什么两条都要</b>：只查安装包，改个包名就能绕；只查登录态，没装酷狗的人也能靠
 * 我们自己的验证码通道进来。两个条件叠起来，才真正等价于「手机上装酷狗音乐并且用手机
 * 验证码登录过的用户」。白名单判定（ProAuth / LoginAccess 白名单）与本功能无关。
 */
public final class PlayerGate {

    /** 必须安装的包。 */
    private static final String K_PKG = "player_need_pkg";
    /** 必须登录的身份档。 */
    private static final String K_LOGIN = "player_need_login";
    /** 读不到包列表时是否按「没装」处理。 */
    private static final String K_STRICT = "player_pkg_strict";
    /** 自定义提示语。 */
    private static final String K_TIP = "player_tip";

    /** 酷狗音乐正式版包名。 */
    public static final String PKG_KUGOU = "com.kugou.android";

    private PlayerGate() {
    }

    /** 判定结果。 */
    public static final class Decision {
        /** 是否放行。 */
        public final boolean allowed;
        /** 机器可读原因：off / ok / need_pkg / need_login / pkg_unreadable。 */
        public final String reason;
        /** 给人看的一句话（可能为空）。 */
        public final String tip;
        /** 缺的是安装包还是登录态，界面据此决定按钮。 */
        public final boolean needInstall;
        public final boolean needLogin;

        Decision(boolean allowed, String reason, String tip, boolean needInstall, boolean needLogin) {
            this.allowed = allowed;
            this.reason = reason;
            this.tip = tip;
            this.needInstall = needInstall;
            this.needLogin = needLogin;
        }
    }

    /**
     * 完整判定（无条件执行，不再有云控总闸）。
     *
     * @param c 任意 Context（内部用 applicationContext 查包）
     */
    public static Decision check(Context c) {
        final String pkg = nz(CloudFlags.str(K_PKG, PKG_KUGOU));
        final String loginScope = scopeOf(CloudFlags.str(K_LOGIN, LoginPolicy.KUGOU));
        final boolean strict = "1".equals(trim(CloudFlags.str(K_STRICT, "0")));
        final String customTip = trim(CloudFlags.str(K_TIP, ""));

        // ---- 条件一：装没装酷狗音乐
        Boolean installed = isInstalled(c, pkg);
        if (installed == null) {
            // 包列表读不到（极少见，本应用已声明 QUERY_ALL_PACKAGES）
            if (strict) {
                return new Decision(false, "pkg_unreadable",
                        tipOr(customTip, "读不到已安装应用列表，暂时无法确认是否满足条件"), true, false);
            }
        } else if (!installed) {
            return new Decision(false, "need_pkg",
                    tipOr(customTip, "这个功能需要在手机上安装酷狗音乐，并且用手机验证码登录后才能使用"),
                    true, false);
        }

        // ---- 条件二：是否用手机验证码登录过（酷狗身份档有有效 token）
        if (!loggedIn(c, loginScope)) {
            return new Decision(false, "need_login",
                    tipOr(customTip, "请先用手机验证码登录（酷狗账号），登录后即可使用"), false, true);
        }

        return new Decision(true, "ok", "", false, false);
    }

    /** 给界面用的一句话说明（不含判断，纯文案）。 */
    public static String requirementText() {
        String pkgName = nz(CloudFlags.str(K_PKG, PKG_KUGOU));
        String app = PKG_KUGOU.equals(pkgName) ? "酷狗音乐" : pkgName;
        return "需要安装「" + app + "」并用手机验证码登录后使用";
    }

    /**
     * 没有云控 {@code gate=} 时的内置门禁。
     *
     * <p>本播放器挂在「白名单功能」页签（标签 {@code paid}）。那一档在没有 gate 时会退回
     * 「白名单账号」判定 —— 但本功能要求的是<b>装了酷狗音乐 + 手机验证码登录</b>，
     * 不是名单里的账号。所以这里给一条默认门禁 {@code login:kugou}，
     * 让 {@code LoginAccess} 认「酷狗登录态」即可，再由 {@link #check(Context)} 补上「装没装酷狗」。
     *
     * <p>云控想改口径就写 {@code gate=localplayer:<新门禁>}，会覆盖这里的默认值。
     *
     * @return 门禁串；空串表示沿用白名单判定
     */
    public static String defaultGateFor(String key) {
        if (!"localplayer".equals(key)) {
            return "";
        }
        String scope = scopeOf(CloudFlags.str(K_LOGIN, LoginPolicy.KUGOU));
        return "login:" + scope;
    }

    // ------------------------------------------------------------ 内部

    /**
     * 查某个包是否已安装。
     *
     * @return {@code true} 已装 / {@code false} 没装 / {@code null} 读不到
     */
    private static Boolean isInstalled(Context c, String pkg) {
        if (c == null || pkg == null || pkg.isEmpty()) {
            return null;
        }
        try {
            Context app = c.getApplicationContext();
            if (app == null) {
                app = c;
            }
            app.getPackageManager().getPackageInfo(pkg, 0);
            return Boolean.TRUE;
        } catch (PackageManager.NameNotFoundException e) {
            return Boolean.FALSE;
        } catch (Throwable t) {
            return null;
        }
    }

    /** 该身份档是否有有效登录态（有 token 且未过期）。 */
    private static boolean loggedIn(Context c, String scope) {
        try {
            Identities.Account a = Identities.social(c, scope);
            // live() 同时校验 token 非空与有效期，比只看长度严格
            return a != null && a.live();
        } catch (Throwable t) {
            return false;
        }
    }

    /** 云控写的档名 → 内部 scope（兼容 酷狗 / kg / kugou 等写法）。 */
    private static String scopeOf(String raw) {
        String s = trim(raw).toLowerCase(Locale.ROOT);
        if (s.isEmpty()) {
            return LoginPolicy.KUGOU;
        }
        if (s.equals("kugou") || s.equals("kg") || s.equals("kugoumusic")
                || s.equals("酷狗") || s.equals("酷狗音乐")) {
            return LoginPolicy.KUGOU;
        }
        if (s.startsWith("netease") || s.equals("163") || s.equals("网易") || s.equals("网易云")) {
            return LoginPolicy.NETEASE;
        }
        return LoginPolicy.KUGOU;
    }

    private static String tipOr(String custom, String fallback) {
        String t = trim(custom);
        if (t.isEmpty() || "off".equalsIgnoreCase(t)) {
            return "off".equalsIgnoreCase(t) ? "" : fallback;
        }
        return t;
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
