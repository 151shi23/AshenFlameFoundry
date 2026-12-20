package com.mineways;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 酷狗音乐「手机号 + 短信验证码」登录的协议层（<b>纯 JVM，不引任何安卓类</b>）。
 *
 * <p>为什么单独一层：这条链路里有三样东西会变 —— 签名盐、RSA 公钥、接口版本号。
 * 把它们关在一个没有 Context、没有 Handler、没有 SharedPreferences 的类里，
 * 就能用 {@code javac + java} 直接在桌面跑通「发码 / 换 token」，改协议时不用装 APK 验证。
 * 界面层（{@link KugouLoginDialog}）只负责填手机号、读验证码、把结果塞进 {@link Identities}。
 *
 * <p>协议还原自酷狗 Android 正式版 V20.8.8（{@code appid=1005, clientver=20489}）：
 * <pre>
 *   ① 发码  POST https://loginserviceretry.kugou.com/v7/send_mobile_code
 *           body {"businessid":5,"mobile":"…","plat":3}
 *           （官方客户端走的是 http://login.user.kugou.com，但那个域名的证书对不上二级子域，
 *             且明文会被本包的 cleartext 策略拦掉，故统一走证书合法的 retry 主机 —— 见 CODE_ENDPOINTS）
 *   ② 登录  POST https://loginserviceretry.kugou.com/v7/login_by_verifycode
 *           params  = AES-256-CBC({"mobile":…,"code":…})       key = MD5(随机 16 字符)
 *           pk      = RSA-1024 裸模幂(零填充到 128 字节)         明文 {"clienttime_ms":…,"key":临时key}
 *           key     = MD5(appid + 盐 + clientver + clienttime_ms)
 *           signature = MD5(盐 + 排序后 k=v 串 + body + 盐)
 *   ③ 回包  data.secu_params 用同一个 MD5(临时key) 解出 token / userid / vip_type
 * </pre>
 *
 * <p>踩过的坑，写在字段旁边：{@code mobile} 在外层是<b>脱敏</b>的（199*****7），全量号码只在 AES 里；
 * {@code t1}/{@code t2} 标准版必须给数字 {@code 0} 而不是字符串；{@code pk} 要<b>大写</b> hex，
 * 服务端按大写比对（小写会被 20006 签名错误挡回来）。
 */
public final class KugouAuth {

    // ============================================================ 协议常量

    /** 标准版 signature 盐。改版时优先怀疑它。 */
    private static final String SALT = "OIlwieks28dk2k092lksi2UIkp";
    private static final int APPID = 1005;
    private static final int CLIENTVER = 20489;

    /**
     * 发码主机候选，{主机, x-router}，按优先级从上往下试。
     *
     * <p><b>为什么不能再用 {@code http://login.user.kugou.com}</b>（2026-12 实测，三条证据）：
     * <pre>
     *   ① 本 App 的 network_security_config.xml 是 cleartextTrafficPermitted="false"，
     *      targetSdk=34 下明文 HTTP 由平台直接拦掉 —— 桌面 Node/Python 能跑通，装进包就废；
     *   ② https://login.user.kugou.com 的证书 SAN 只有 *.kugou.com / kugou.com，
     *      对 login.user.kugou.com 这个二级子域是 <b>Hostname mismatch</b>，Android 会抛 SSLPeerUnverifiedException；
     *   ③ https://loginserviceretry.kugou.com 与 https://gateway.kugou.com 证书都合法，
     *      且同一份签名打过去直接回 {"data":{"count":N},"status":1} —— 路由是通的，不需要 x-router。
     * </pre>
     * 所以「明文主机 + 禁明文策略」就是包内报 4xx 的根因，换成这两条 HTTPS 即可。
     */
    private static final String[][] CODE_ENDPOINTS = {
            {"https://loginserviceretry.kugou.com", ""},
            {"https://gateway.kugou.com", "login.user.kugou.com"},
    };
    private static final String PATH_CODE = "/v7/send_mobile_code";

    /** 登录主机候选。主选就是发码那台（同一个登录服务，证书合法），网关作兜底。 */
    private static final String[][] LOGIN_ENDPOINTS = {
            {"https://loginserviceretry.kugou.com", ""},
            {"https://gateway.kugou.com", "loginserviceretry.kugou.com"},
    };
    private static final String PATH_LOGIN = "/v7/login_by_verifycode";

    /** 取资料主机候选（{@code /v3/get_my_info} 挂在 usercenter 上，必须靠 x-router 指过去）。 */
    private static final String[][] PROFILE_ENDPOINTS = {
            {"https://gateway.kugou.com", "usercenter.kugou.com"},
    };

    private static final String UA_CODE = "Android15-1070-11083-46-0-DiscoveryDRADProtocol-wifi";
    private static final String UA_LOGIN = "Android16-1070-11440-130-0-LOGIN-wifi";

    /** 标准版内置 RSA 公钥（1024 位）。概念版是另一把，别混。 */
    private static final String RSA_PUBLIC_PEM =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDIAG7QOELSYoIJvTFJhMpe1s/gbjDJX51HBNnEl5HX"
            + "qTW6lQ7LC8jr9fWZTwusknp+sVGzwd40MwP6U5yDE27M/X1+UR4tvOGOqp94TJtQ1EPnWGWXngpeIW5G"
            + "xoQGao1rmYWAu6oi1z9XkChrsUdC6DJE5E221wf/4WLFxwAtRQIDAQAB";

    /** 酷狗 3DES/AES 之外的固定串，标准版 t3 一直是这个 base64。 */
    private static final String T3 = "MCwwLDAsMCwwLDAsMCwwLDA=";

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final SecureRandom RND = new SecureRandom();

    /** 同一号码两次下发之间的硬冷却（秒）。界面倒计时与协议层拦截共用这一个值，改这里就够。 */
    public static final int COOLDOWN_SEC = 120;

    /** 号码 → 上次成功下发的时间戳（毫秒）。进程内有效；跨进程由界面层持久化后灌回来。 */
    private static final Map<String, Long> SENT_AT = new LinkedHashMap<>();

    /** 正在发送中的互斥位：连点两下也只会有一次请求出网。 */
    private static volatile boolean SENDING = false;

    /** 最近一次登录 / 取资料的原始回包，只给自检与排障用（不参与业务判断）。 */
    static volatile String LAST_CODE_RAW = "";
    static volatile String LAST_LOGIN_RAW = "";
    static volatile String LAST_PROFILE_RAW = "";

    private KugouAuth() {
    }

    // ============================================================ 对外结果

    /** 一次调用的结果。失败时 {@link #message} 是可以直接显示给用户的人话。 */
    public static final class Result {
        public boolean ok;
        public String message = "";
        /** 登录成功后才有：酷狗 token / userid / vip_type。 */
        public String token = "";
        public String userid = "";
        public String vipType = "0";
        public String vipToken = "";
        public String nickname = "";
        public String avatar = "";
        /** 这次登录用的手机号（全量，不是脱敏串）。 */
        public String mobile = "";
        /**
         * 这次失败是「通道本身不可用」（人机验证 / 当天额度 / 签名过期 / 网络不通），
         * 而不是「用户填错了」。只有它为 true 才值得自动切到备用通道重试。
         */
        public boolean channelDown;

        static Result fail(String msg) {
            Result r = new Result();
            r.message = msg;
            return r;
        }

        static Result down(String msg) {
            Result r = new Result();
            r.message = msg;
            r.channelDown = true;
            return r;
        }
    }

    // ============================================================ 冷却（强校验）

    /**
     * 这个号码还要等多少秒才能再发一条；{@code 0} = 现在就能发。
     *
     * <p>按<b>号码</b>计，不按设备计：换个号码立刻就能发，换回原号码还得接着等 ——
     * 这跟酷狗服务端的限流口径一致（它是按号码限的）。
     */
    public static int cooldownLeft(String mobile) {
        final String k = key(mobile);
        synchronized (SENT_AT) {
            Long t = SENT_AT.get(k);
            if (t == null) {
                return 0;
            }
            long leftMs = COOLDOWN_SEC * 1000L - (System.currentTimeMillis() - t);
            return leftMs <= 0 ? 0 : (int) Math.ceil(leftMs / 1000.0);
        }
    }

    /**
     * 记一次下发。界面从持久化恢复时也用它把时间戳灌回来。
     * 只往「更晚」的方向写，避免旧值把新值盖掉。
     */
    public static void markSent(String mobile, long atMillis) {
        final String k = key(mobile);
        if (k.length() == 0 || atMillis <= 0) {
            return;
        }
        synchronized (SENT_AT) {
            Long old = SENT_AT.get(k);
            if (old == null || atMillis > old) {
                SENT_AT.put(k, atMillis);
            }
        }
    }

    /** 上次下发的时间戳（毫秒），没有就是 0。 */
    public static long sentAt(String mobile) {
        synchronized (SENT_AT) {
            Long t = SENT_AT.get(key(mobile));
            return t == null ? 0L : t;
        }
    }

    private static String key(String m) {
        return m == null ? "" : m.trim();
    }

    // ============================================================ ① 发验证码

    /**
     * 给手机号下发短信验证码。
     *
     * <p>服务端限流很实在：同一号码当天 10 条（超出回 20015），同一网络环境频繁请求回 20014。
     * 所以本地压一道 {@link #COOLDOWN_SEC} 秒的硬冷却：<b>按号码计、跨界面存活、协议层拦</b> ——
     * 不是界面上那个倒计时做个样子，绕过界面直接调这个方法也发不出去。
     */
    public static Result sendCode(String mobile) {
        final String m = mobile == null ? "" : mobile.trim();
        if (!looksLikeMobile(m)) {
            return Result.fail("手机号格式不对：要 11 位、1 开头");
        }
        // 强校验第一道：冷却没过，连请求都不发（界面被绕过也拦得住）
        int wait = cooldownLeft(m);
        if (wait > 0) {
            return Result.fail("同一个号码 " + COOLDOWN_SEC + " 秒只能发一条，还要等 " + wait + " 秒");
        }
        // 强校验第二道：同一时刻只允许一条在途，连点两下不会打出两个请求
        synchronized (KugouAuth.class) {
            if (SENDING) {
                return Result.fail("上一条还在发送中，稍等一下");
            }
            SENDING = true;
        }
        try {
            String body = "{\"businessid\":5,\"mobile\":\"" + m + "\",\"plat\":3}";
            TreeMap<String, String> q = baseQuery();
            q.put("signature", signature(q, body));

            Map<String, String> h = baseHeaders(q);
            h.put("User-Agent", UA_CODE);

            Resp resp = postWithSsa(CODE_ENDPOINTS, PATH_CODE, q, body, h);
            LAST_CODE_RAW = resp.body;
            if (resp.body.length() == 0) {
                return Result.down("验证码没发出去：" + httpFail(resp));
            }
            Map<String, Object> root = asMap(Json.parse(resp.body));
            if (num(root.get("status")) == 1) {
                markSent(m, System.currentTimeMillis());     // 只有真发出去了才开始计时
                Result ok = new Result();
                ok.ok = true;
                ok.mobile = m;
                Map<String, Object> data = asMap(root.get("data"));
                int left = (int) num(data.get("count"));
                ok.message = left > 0
                        ? ("验证码已发送，这个号今天还能发 " + left + " 条；下次重发要等 " + COOLDOWN_SEC + " 秒")
                        : ("验证码已发送，下次重发要等 " + COOLDOWN_SEC + " 秒");
                return ok;
            }
            int err = (int) num(root.get("error_code"));
            if (err == 20015 || err == 20014) {
                // 服务端已经在限流了，本地也按满冷却压住，别继续打它
                markSent(m, System.currentTimeMillis());
            }
            // 这几类是「这条通道今天用不了」，该让界面切备用；参数错、号码错不在此列
            boolean down = err == 20006 || err == 20014 || err == 20015
                    || err == 20028 || err == 34139 || err == 20001 || err == 20002;
            return down ? Result.down(errText(err, str(root.get("msg"))))
                    : Result.fail(errText(err, str(root.get("msg"))));
        } catch (Throwable t) {
            return Result.down("发送失败：" + brief(t));
        } finally {
            SENDING = false;
        }
    }

    // ============================================================ ② 验证码换 token

    /**
     * 用短信验证码换登录态。
     *
     * <p>成功时把 {@code secu_params} 解出来 —— 里面是 token / userid / vip_type / vip_token，
     * 这四样就是「酷狗登录态」的全部内容，后续任何要登录的酷狗接口都靠它们。
     */
    public static Result loginByCode(String mobile, String code) {
        final String m = mobile == null ? "" : mobile.trim();
        final String c = code == null ? "" : code.trim();
        if (!looksLikeMobile(m)) {
            return Result.fail("手机号格式不对：要 11 位、1 开头");
        }
        if (c.length() < 4 || c.length() > 6 || !allDigits(c)) {
            return Result.fail("验证码要 4-6 位数字，检查一下有没有多打空格");
        }
        try {
            final long ct = System.currentTimeMillis();
            final String tempKey = randomHex(16);          // 本次会话的临时密钥（明文进 RSA）
            final String key32 = md5(tempKey);             // 32 个 hex 字符，当 32 字节 AES-256 key 用

            // ---- 号码与验证码：只有这一段是真明文，外面那层是脱敏串 ----
            String plainParams = "{\"mobile\":\"" + m + "\",\"code\":\"" + esc(c) + "\"}";
            String paramsHex = aesEncryptHex(plainParams, key32);

            String pkPlain = "{\"clienttime_ms\":" + ct + ",\"key\":\"" + tempKey + "\"}";
            String pk = rsaHex(pkPlain).toUpperCase(Locale.ROOT);

            String masked = m.substring(0, 2) + "*****" + m.substring(10, 11);

            StringBuilder body = new StringBuilder(512);
            body.append('{')
                    .append("\"plat\":1,")
                    .append("\"support_multi\":1,")
                    .append("\"t1\":0,")                     // 标准版必须是数字 0，写 "0" 会 20010
                    .append("\"t2\":0,")
                    .append("\"clienttime_ms\":").append(ct).append(',')
                    .append("\"mobile\":\"").append(masked).append("\",")
                    .append("\"key\":\"").append(md5(APPID + SALT + CLIENTVER + ct)).append("\",")
                    .append("\"pk\":\"").append(pk).append("\",")
                    .append("\"params\":\"").append(paramsHex).append("\",")
                    .append("\"dfid\":\"").append(randomHex(24)).append("\",")
                    .append("\"dev\":\"DEVICE_ID\",")
                    .append("\"t3\":\"").append(T3).append('"')
                    .append('}');
            String rawBody = body.toString();

            TreeMap<String, String> q = baseQuery();
            q.put("signature", signature(q, rawBody));

            Map<String, String> h = baseHeaders(q);
            h.put("User-Agent", UA_LOGIN);
            h.put("support-calm", "1");

            Resp resp = postWithSsa(LOGIN_ENDPOINTS, PATH_LOGIN, q, rawBody, h);
            String raw = resp.body;
            LAST_LOGIN_RAW = raw;
            if (raw.length() == 0) {
                return Result.down("登录没成功：" + httpFail(resp));
            }
            Map<String, Object> root = asMap(Json.parse(raw));
            if (num(root.get("status")) != 1) {
                int err = (int) num(root.get("error_code"));
                boolean down = err == 20006 || err == 20028 || err == 34139
                        || err == 20001 || err == 20002;
                return down ? Result.down(errText(err, str(root.get("msg"))))
                        : Result.fail(errText(err, str(root.get("msg"))));
            }
            Map<String, Object> data = asMap(root.get("data"));
            String secu = str(data.get("secu_params"));

            Result ok = new Result();
            ok.ok = true;
            ok.mobile = m;
            if (secu.length() > 0) {
                // 服务端把 token 这一包又用同一个 key 加了一层 AES
                String plain = aesDecryptHex(secu, key32);
                Map<String, Object> info = asMap(Json.parse(plain));
                ok.token = firstNonEmpty(str(info.get("token")), str(info.get("Token")));
                ok.userid = firstNonEmpty(str(info.get("userid")),
                        firstNonEmpty(str(info.get("user_id")), str(info.get("uid"))));
                ok.vipType = str(info.get("vip_type"));
                ok.vipToken = str(info.get("vip_token"));
                ok.nickname = firstNonEmpty(str(info.get("nickname")), str(info.get("username")));
            }
            if (ok.token.length() == 0) {
                ok.token = str(data.get("token"));
            }
            // 酷狗把 userid 放在 data 顶层（不在 secu_params 里），这一句必须无条件执行 ——
            // 之前只在 token 为空时才读，导致「登录成功但拿不到 ID」
            ok.userid = firstNonEmpty(ok.userid, str(data.get("userid")));
            // 昵称 / 头像 / 会员等级同样在 data 顶层：nickname、pic、vip_type
            ok.nickname = firstNonEmpty(ok.nickname,
                    firstNonEmpty(str(data.get("nickname")), str(data.get("username"))));
            ok.avatar = firstNonEmpty(ok.avatar, str(data.get("pic")));
            ok.vipType = firstNonEmpty(ok.vipType, str(data.get("vip_type")));
            if (ok.vipType.length() == 0) {
                ok.vipType = "0";
            }
            if (ok.token.length() == 0) {
                return Result.fail("登录成功了，但回包里没有 token（协议可能又改了）");
            }
            if (ok.userid.length() == 0 || "0".equals(ok.userid)) {
                Result partial = new Result();
                partial.ok = false;
                partial.token = ok.token;               // 保留 token：上层还能再试一次取资料
                partial.mobile = m;
                partial.nickname = ok.nickname;
                partial.message = "登录成功但账号 ID 没拿到（token 有效，资料接口没返回 userid）";
                return partial;
            }
            if (ok.nickname.length() == 0 || ok.avatar.length() == 0) {
                // 尽力而为：拿 token 换昵称/头像，顺便证明这份登录态在酷狗那边真的有效
                try {
                    Result me = fetchProfile(ok.token, ok.userid);
                    if (me.ok) {
                        if (ok.nickname.length() == 0) {
                            ok.nickname = me.nickname;
                        }
                        ok.avatar = me.avatar;
                        ok.vipType = firstNonEmpty(me.vipType, ok.vipType);
                        ok.userid = firstNonEmpty(ok.userid, me.userid);
                    }
                } catch (Throwable ignored) {
                    // 取资料失败不影响登录
                }
            }
            if (ok.nickname.length() == 0) {
                ok.nickname = masked;                       // 没昵称就显示脱敏号码，别显示空白
            }
            ok.message = "登录成功：" + ok.nickname;
            return ok;
        } catch (Throwable t) {
            return Result.down("登录失败：" + brief(t));
        }
    }

    /** 全数字判断（验证码 / 号码共用）。 */
    private static boolean allDigits(String s) {
        if (s == null || s.length() == 0) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch < '0' || ch > '9') {
                return false;
            }
        }
        return true;
    }

    /** 手机号本地预检：11 位、1 开头、第二位 3-9。错在本地就别浪费一次下发配额。 */
    public static boolean looksLikeMobile(String m) {
        if (m == null) {
            return false;
        }
        String s = m.trim();
        if (s.length() != 11 || s.charAt(0) != '1') {
            return false;
        }
        char second = s.charAt(1);
        if (second < '3' || second > '9') {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) < '0' || s.charAt(i) > '9') {
                return false;
            }
        }
        return true;
    }

    // ============================================================ ③ 用登录态取资料

    /**
     * 拿 token 去问「我是谁」（{@code /v3/get_my_info}）—— 这一步是「借用酷狗登录态」的证明：
     * 能取回昵称/头像，说明手里这份 token 在酷狗服务端是真有效的，不是本地伪造的字符串。
     *
     * <p>只在登录成功后<b>尽力而为</b>地调一次：失败（超时、风控、接口改版）不影响登录本身，
     * 昵称退回脱敏手机号，界面上照样能用。
     */
    public static Result fetchProfile(String token, String userid) {
        Result out = new Result();
        if (token == null || token.length() == 0) {
            out.message = "没有 token，取不了资料";
            return out;
        }
        final String uid = userid == null || userid.length() == 0 ? "0" : userid;
        try {
            long ct = System.currentTimeMillis() / 1000L;
            String pk = rsaHex("{\"token\":\"" + esc(token) + "\",\"clienttime\":" + ct + "}")
                    .toUpperCase(Locale.ROOT);
            String body = "{\"visit_time\":" + ct + ",\"usertype\":1,\"p\":\"" + pk
                    + "\",\"userid\":" + uid + "}";

            TreeMap<String, String> q = baseQuery();
            q.put("plat", "1");
            q.put("token", token);          // 关键：只放 cookie 里，服务端有时认不出是谁
            if (!"0".equals(uid)) {
                q.put("userid", uid);
            }
            q.put("signature", signature(q, body));

            Map<String, String> h = baseHeaders(q);
            h.put("User-Agent", UA_LOGIN);
            h.put("x-router", "usercenter.kugou.com");
            // 官方客户端这一步是带着 cookie 调的，只靠 body 里的 p 有时拿不到昵称
            h.put("Cookie", "token=" + token + "; userid=" + uid);

            String raw = postWithSsa(PROFILE_ENDPOINTS, "/v3/get_my_info", q, body, h).body;
            LAST_PROFILE_RAW = raw;
            Map<String, Object> root = asMap(Json.parse(raw));
            if (num(root.get("status")) != 1) {
                out.message = errText((int) num(root.get("error_code")), str(root.get("msg")));
                return out;
            }
            Map<String, Object> data = asMap(root.get("data"));
            out.ok = true;
            out.nickname = str(data.get("nickname"));
            out.avatar = firstNonEmpty(str(data.get("pic")), str(data.get("avatar")));
            out.vipType = firstNonEmpty(str(data.get("vip_type")), "0");
            out.userid = firstNonEmpty(str(data.get("userid")), uid);
            out.message = "ok";
            return out;
        } catch (Throwable t) {
            out.message = brief(t);
            return out;
        }
    }

    /** 官方错误码 → 人话。码表来自客户端反编译（docs/ERRORCODES.md 同源）。 */
    public static String errText(int code, String fallback) {
        switch (code) {
            case 20002:
                return "酷狗那边在升级，这个功能暂时用不了";
            case 20006:
                return "签名校验没过（协议版本变了，需要更新盐值）";
            case 20010:
                return "参数不对：手机号或设备标识没带对";
            case 20014:
                return "当前网络登录太频繁，换个网络再试";
            case 20015:
                return "这个号码今天验证码发太多了，明天再试";
            case 20020:
                return "验证码过期了，重新获取一条";
            case 20021:
                return "验证码不对，看看是不是输错了";
            case 20028:
                return "安全校验没通过（已自动提交行为证明仍被拦），稍后再试或换一个通道";
            case 34139:
                return "安全校验没通过（已自动提交行为证明仍被拦），稍后再试或换一个通道";
            case 30786:
                return "密码错误次数到上限了，明天再试";
            case 30799:
                return "这个号码今天操作次数到上限了，明天再试";
            case 34105:
                return "这个酷狗账号已被冻结";
            case 34175:
                return "一个手机号绑了多个酷狗账号，得先在 App 里选一个";
            case 34182:
                return "验证码错误或已失效，重新获取一条";
            case 0:
                return fallback == null || fallback.length() == 0 ? "登录没成功，服务端没给原因" : fallback;
            default:
                return fallback != null && fallback.length() > 0
                        ? (fallback + "（错误码 " + code + "）") : ("登录没成功，错误码 " + code);
        }
    }

    // ============================================================ 请求拼装

    private static TreeMap<String, String> baseQuery() {
        TreeMap<String, String> q = new TreeMap<>();
        q.put("dfid", "-");
        q.put("mid", randomHex(32));
        q.put("uuid", "-");
        q.put("appid", String.valueOf(APPID));
        q.put("clientver", String.valueOf(CLIENTVER));
        q.put("clienttime", String.valueOf(System.currentTimeMillis() / 1000L));
        return q;
    }

    private static Map<String, String> baseHeaders(TreeMap<String, String> q) {
        Map<String, String> h = new LinkedHashMap<>();
        h.put("dfid", q.get("dfid"));
        h.put("clienttime", q.get("clienttime"));
        h.put("mid", q.get("mid"));
        h.put("kg-rc", "1");
        h.put("kg-thash", "5d816a0");
        h.put("kg-rec", "1");
        h.put("kg-rf", "B9EDA08A64250DEFFBCADDEE00F8F25F");
        h.put("Content-Type", "application/json; charset=utf-8");
        // 下面两个是给中间设备（运营商网关、企业代理、抓包工具）看的：
        // 缺 Accept 时部分 WAF 直接回 406 Not Acceptable；Accept-Encoding: identity 避免
        // 半截 gzip 被 getErrorStream 读成乱码。不用 Connection: close —— 它在
        // HttpURLConnection 里属于受限头，各版本处理不一致，换连接靠 finally 里的 disconnect()。
        h.put("Accept", "*/*");
        h.put("Accept-Encoding", "identity");
        return h;
    }

    /** {@code MD5(盐 + 排序后的 k=v 串 + body + 盐)} —— 参数按 key 升序，值不做 URL 编码。 */
    private static String signature(TreeMap<String, String> params, String body) {
        StringBuilder sb = new StringBuilder(256);
        for (Map.Entry<String, String> e : params.entrySet()) {
            if ("signature".equals(e.getKey())) {
                continue;
            }
            sb.append(e.getKey()).append('=').append(e.getValue());
        }
        return md5(SALT + sb + (body == null ? "" : body) + SALT);
    }

    /** 一次请求的原始回包：body + HTTP 状态 + 可能的 {@code ssa-code}（服务端要求行为校验时才有）。 */
    private static final class Resp {
        String body = "";
        String ssaCode = "";
        int httpCode = 0;
        /** 全部候选主机都失败时，逐条「主机→原因」的记录，拼进给用户看的提示里。 */
        String trail = "";
    }

    /**
     * 发一次请求；如果服务端回了 {@code ssa-code} 或 20028，就地生成 sid/edt 再发一次。
     *
     * <p>这是「人机验证自动过」的落点：用户看不到任何验证码，客户端把行为证明补上重发即可。
     * 重发仍失败就交给上层切备用通道，不会卡死在这里。
     */
    private static Resp postWithSsa(String[][] endpoints, String path, TreeMap<String, String> q,
            String body, Map<String, String> headers) {
        Resp r = postAny(endpoints, path, q, body, headers);
        boolean needSsa = r.ssaCode.length() > 0 || r.body.contains("20028");
        if (!needSsa) {
            return r;
        }
        KugouSsa.Pair ssa = KugouSsa.generate(q.get("mid"), "0", q.get("dfid"), null);
        q.put("sid", ssa.sid);
        q.put("edt", ssa.edt);
        q.put("signature", signature(q, body));      // 参数变了，签名要重算
        Resp r2 = postAny(endpoints, path, q, body, headers);
        if (r2.trail.length() == 0) {
            r2.trail = r.trail;
        }
        return r2;
    }

    /**
     * 依次试 {@code endpoints} 里的每台主机，第一台成功就返回。
     *
     * <p>为什么要换路：同一个登录服务有多台入口，某一台被运营商网关 / 企业代理 / WAF
     * 拦成 4xx（406 就是典型）时，换一台同证书合法的主机就能过。
     * 逐条失败原因留在 {@link Resp#trail} 里，最终一次性透给用户，而不是吞掉。
     */
    private static Resp postAny(String[][] endpoints, String path, TreeMap<String, String> q,
            String body, Map<String, String> headers) {
        StringBuilder trail = new StringBuilder();
        Resp last = null;
        for (String[] ep : endpoints) {
            final String host = ep[0];
            final String router = ep.length > 1 ? ep[1] : "";
            Map<String, String> h = new LinkedHashMap<>(headers);
            if (router.length() > 0) {
                h.put("x-router", router);
            }
            try {
                Resp r = post(host + path, q, body, h);
                if (r.httpCode >= 200 && r.httpCode < 300) {
                    return r;
                }
                trail.append(shortHost(host)).append("→HTTP ").append(r.httpCode).append("; ");
                last = r;
            } catch (Throwable t) {
                trail.append(shortHost(host)).append("→").append(brief(t)).append("; ");
            }
        }
        if (last == null) {
            last = new Resp();
        }
        last.trail = trail.toString();
        return last;
    }

    /** 非 2xx / 空回包时的提示：把逐条主机结果带上，方便分清是网络问题还是协议变了。 */
    private static String httpFail(Resp r) {
        String t = r.trail.length() == 0 ? "无" : r.trail;
        if (r.httpCode >= 400) {
            return "通道返回 HTTP " + r.httpCode + "（已自动换主机重试：" + t + "）";
        }
        return "通道没有响应（已自动换主机重试：" + t + "）";
    }

    private static String shortHost(String url) {
        try {
            String h = URI.create(url).getHost();
            return h == null ? url : h;
        } catch (Throwable t) {
            return url;
        }
    }

    private static Resp post(String url, TreeMap<String, String> query, String body,
            Map<String, String> headers) throws Exception {
        StringBuilder u = new StringBuilder(url);
        boolean first = true;
        for (Map.Entry<String, String> e : query.entrySet()) {
            u.append(first ? '?' : '&')
                    .append(URLEncoder.encode(e.getKey(), "UTF-8"))
                    .append('=')
                    .append(URLEncoder.encode(e.getValue() == null ? "" : e.getValue(), "UTF-8"));
            first = false;
        }
        HttpURLConnection c = (HttpURLConnection) URI.create(u.toString()).toURL().openConnection();
        try {
            c.setRequestMethod("POST");
            c.setConnectTimeout(10000);
            c.setReadTimeout(15000);
            c.setDoOutput(true);
            c.setInstanceFollowRedirects(true);
            for (Map.Entry<String, String> e : headers.entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
            byte[] out = body.getBytes(UTF8);
            c.setFixedLengthStreamingMode(out.length);
            OutputStream os = c.getOutputStream();
            try {
                os.write(out);
            } finally {
                os.close();
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            Resp r = new Resp();
            r.httpCode = code;
            // 4xx/5xx 也把 body 读出来：酷狗有时在错误页里带业务码，比"HTTP 406"有用得多
            r.body = readAll(in);
            String ssa = c.getHeaderField("ssa-code");
            if (ssa == null || ssa.length() == 0) {
                ssa = c.getHeaderField("SSA-CODE");
            }
            r.ssaCode = ssa == null ? "" : ssa;
            return r;
        } finally {
            c.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream(1024);
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), UTF8);
    }

    // ============================================================ 密码学

    static String md5(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("MD5");
            return hex(d.digest(s.getBytes(UTF8)));
        } catch (Exception e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }

    /**
     * AES-256-CBC/PKCS5 加密，输出小写 hex。
     *
     * <p>key 就是 {@code MD5(临时key)} 这 32 个字符本身（不是它的字节），iv 取后 16 个字符 ——
     * 这是酷狗客户端的写法，不是标准 KDF，照抄才不会对不上。
     */
    static String aesEncryptHex(String plain, String key32) throws Exception {
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.ENCRYPT_MODE, aesKey(key32), new IvParameterSpec(key32.substring(16).getBytes(UTF8)));
        return hex(c.doFinal(plain.getBytes(UTF8)));
    }

    static String aesDecryptHex(String hexCipher, String key32) throws Exception {
        byte[] raw = unhex(hexCipher);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.DECRYPT_MODE, aesKey(key32), new IvParameterSpec(key32.substring(16).getBytes(UTF8)));
        return new String(c.doFinal(raw), UTF8);
    }

    private static SecretKeySpec aesKey(String key32) {
        return new SecretKeySpec(key32.getBytes(UTF8), "AES");
    }

    /**
     * RSA-1024 <b>裸模幂</b>（无 PKCS#1 填充），输出小写 hex。
     *
     * <p>客户端不是用标准 padding，而是把明文左对齐、右侧补零到 128 字节再直接做 m^e mod n。
     * 用 {@code RSA/ECB/NoPadding} 复现同一步；自己填 PKCS#1 v1.5 会被服务端判成 pk 不对。
     */
    static String rsaHex(String plain) throws Exception {
        byte[] data = plain.getBytes(UTF8);
        if (data.length > 128) {
            throw new IllegalArgumentException("pk 明文超过 128 字节");
        }
        byte[] block = new byte[128];
        System.arraycopy(data, 0, block, 0, data.length);     // 左对齐 + 零填充
        PublicKey pub = KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(RSA_PUBLIC_PEM)));
        Cipher c = Cipher.getInstance("RSA/ECB/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, pub);
        return hex(c.doFinal(block));
    }

    // ============================================================ 小工具

    static String randomHex(int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append("0123456789abcdef".charAt(RND.nextInt(16)));
        }
        return sb.toString();
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder(b.length * 2);
        for (byte x : b) {
            sb.append("0123456789abcdef".charAt((x >> 4) & 0xf))
                    .append("0123456789abcdef".charAt(x & 0xf));
        }
        return sb.toString();
    }

    private static byte[] unhex(String s) {
        int n = s.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String firstNonEmpty(String a, String b) {
        return a != null && a.length() > 0 ? a : (b == null ? "" : b);
    }

    private static String brief(Throwable t) {
        String m = t.getMessage();
        return t.getClass().getSimpleName() + (m == null || m.length() == 0 ? "" : " " + m);
    }

    // ============================================================ 迷你 JSON

    /**
     * 只为本类服务的 JSON 解析（40 行，零依赖）。
     *
     * <p>不引 org.json 是刻意的：这一层要能在桌面 {@code java} 里直接跑，
     * 而 {@code org.json} 在纯 JVM 上没有实现。回包结构简单（对象/数组/字符串/数字/布尔），
     * 这些够用，也不怕哪天换个 JSON 库。
     */
    static final class Json {
        private final String s;
        private int i;

        private Json(String s) {
            this.s = s;
        }

        static Object parse(String text) {
            Json p = new Json(text == null ? "" : text);
            p.ws();
            return p.value();
        }

        private void ws() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private Object value() {
            ws();
            if (i >= s.length()) {
                return null;
            }
            char c = s.charAt(i);
            switch (c) {
                case '{':
                    return object();
                case '[':
                    return array();
                case '"':
                    return string();
                case 't':
                    i += 4;
                    return Boolean.TRUE;
                case 'f':
                    i += 5;
                    return Boolean.FALSE;
                case 'n':
                    i += 4;
                    return null;
                default:
                    return number();
            }
        }

        private Map<String, Object> object() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;                                        // {
            ws();
            if (i < s.length() && s.charAt(i) == '}') {
                i++;
                return m;
            }
            while (i < s.length()) {
                ws();
                String k = string();
                ws();
                if (i < s.length() && s.charAt(i) == ':') {
                    i++;
                }
                m.put(k, value());
                ws();
                if (i < s.length() && s.charAt(i) == ',') {
                    i++;
                    continue;
                }
                if (i < s.length() && s.charAt(i) == '}') {
                    i++;
                }
                return m;
            }
            return m;
        }

        private List<Object> array() {
            List<Object> out = new ArrayList<>();
            i++;                                        // [
            ws();
            if (i < s.length() && s.charAt(i) == ']') {
                i++;
                return out;
            }
            while (i < s.length()) {
                out.add(value());
                ws();
                if (i < s.length() && s.charAt(i) == ',') {
                    i++;
                    continue;
                }
                if (i < s.length() && s.charAt(i) == ']') {
                    i++;
                }
                return out;
            }
            return out;
        }

        private String string() {
            StringBuilder sb = new StringBuilder();
            if (i < s.length() && s.charAt(i) == '"') {
                i++;
            }
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') {
                    break;
                }
                if (c == '\\' && i < s.length()) {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n':
                            sb.append('\n');
                            break;
                        case 't':
                            sb.append('\t');
                            break;
                        case 'r':
                            sb.append('\r');
                            break;
                        case 'b':
                            sb.append('\b');
                            break;
                        case 'f':
                            sb.append('\f');
                            break;
                        case 'u':
                            if (i + 4 <= s.length()) {
                                sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                                i += 4;
                            }
                            break;
                        default:
                            sb.append(e);
                    }
                } else {
                    sb.append(c);
                }
            }
            return sb.toString();
        }

        private Double number() {
            int start = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) {
                i++;
            }
            try {
                return Double.valueOf(s.substring(start, i));
            } catch (NumberFormatException e) {
                return 0d;
            }
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> asMap(Object o) {
        return o instanceof Map ? (Map<String, Object>) o : new LinkedHashMap<String, Object>();
    }

    static String str(Object o) {
        if (o == null) {
            return "";
        }
        if (o instanceof Double) {
            double d = (Double) o;
            if (d == Math.rint(d) && !Double.isInfinite(d)) {
                return String.valueOf((long) d);
            }
            return String.valueOf(d);
        }
        return String.valueOf(o);
    }

    static double num(Object o) {
        if (o instanceof Double) {
            return (Double) o;
        }
        if (o instanceof String) {
            try {
                return Double.parseDouble((String) o);
            } catch (NumberFormatException e) {
                return 0d;
            }
        }
        return 0d;
    }
}
