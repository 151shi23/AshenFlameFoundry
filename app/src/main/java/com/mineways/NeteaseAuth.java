package com.mineways;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 网易云音乐「手机号 + 短信验证码」登录的协议层（<b>纯 JVM，不引安卓类</b>）。
 *
 * <p>它是 {@link KugouAuth} 的<b>备用通道</b>：酷狗那条路被风控（20028 人机验证）、
 * 号码当天额度用光（20015）、或者接口改版时，同一张面板上可以一键切到这边继续登。
 * 两个类的方法签名刻意做成一样的（{@code sendCode / loginByCode / cooldownLeft / markSent}），
 * 界面层只换一个实现对象，不用写两套 UI。
 *
 * <p>协议还原自网易云 Android 8.9.70 的 weapi 通道：
 * <pre>
 *   ① 发码  POST https://interface.music.163.com/weapi/sms/captcha/sent
 *           {ctcode:"86", cellphone:"…"}          → {"code":200,"data":true}
 *   ② 校验  POST https://interface.music.163.com/weapi/sms/captcha/verify
 *           {cellphone, captcha, ctcode}          → 校验通过才会给下一步的资格
 *   ③ 登录  POST https://interface.music.163.com/weapi/login/cellphone
 *           {phone, countrycode:"86", captcha, remember:"true", type:"1"}
 *           → Set-Cookie: MUSIC_U=…（这就是登录态）
 *   ④ 资料  POST https://interface.music.163.com/weapi/w/nuser/account/get
 * </pre>
 *
 * <p>weapi 的加密是三段套娃，顺序错一步服务端就只回 {@code 400 参数错误}：
 * <pre>
 *   secKey   = 16 个随机字符（base62）
 *   params   = base64( AES-CBC( base64( AES-CBC(json, "0CoJUm6Qyw8W8jud", iv) ), secKey, iv ) )
 *   encSecKey= ( reverse(secKey) 左补零到 128 字节 ) ^ e mod n，取 256 位小写 hex
 * </pre>
 *
 * <p>踩过的坑：{@code cellphone} 与 {@code phone} 两个字段名在不同接口上不通用；
 * {@code type} 必须是字符串 {@code "1"}（数字 1 会被判参数错）；{@code remember} 同理。
 */
public final class NeteaseAuth {

    // ============================================================ 协议常量

    private static final String HOST = "https://interface.music.163.com";
    private static final String PATH_SEND = "/weapi/sms/captcha/sent";
    private static final String PATH_VERIFY = "/weapi/sms/captcha/verify";
    private static final String PATH_LOGIN = "/weapi/login/cellphone";
    private static final String PATH_PROFILE = "/weapi/w/nuser/account/get";

    /** weapi 预设密钥（Web 播放器里写死的）。 */
    private static final String PRESET_KEY = "0CoJUm6Qyw8W8jud";
    private static final String IV = "0102030405060708";
    private static final String BASE62 = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    /** RSA 公钥指数与模数（1024 位，网易云 Web 端公开值）。 */
    private static final String RSA_EXP = "010001";
    private static final String RSA_MOD = "00e0b509f6259df8642dbc35662901477df22677ec152b5ff68ace615bb7b725152b3ab17a876aea8a5aa76d2e417629ec4ee341f56135fccf695280104e0312ecbda92557c93870114af6c9d05c4f7f0c3685b7a46bee255932575cce10b424d813cfe4875d3e82047b97ddef52741d546b8e289dc6935b3ece0462db0a22b8e7";

    private static final String UA = "NeteaseMusic/8.9.70.240822 (Android 14; Pixel 8)";
    private static final String REFERER = "https://music.163.com";

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final SecureRandom RND = new SecureRandom();

    /** 与酷狗同一套冷却口径：同号 120 秒一条。网易云官方是 24 小时 5 条，本地压得更紧一点。 */
    public static final int COOLDOWN_SEC = 120;

    private static final Map<String, Long> SENT_AT = new LinkedHashMap<>();
    private static volatile boolean SENDING = false;

    private NeteaseAuth() {
    }

    // ============================================================ 对外结果

    /** 与 {@link KugouAuth.Result} 同构，界面层可以复用同一段渲染逻辑。 */
    public static final class Result {
        public boolean ok;
        public String message = "";
        public String token = "";
        public String userid = "";
        public String nickname = "";
        public String avatar = "";
        public String mobile = "";
        /** 同 {@link KugouAuth.Result#channelDown}：通道不可用才值得切备用。 */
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

    // ============================================================ 冷却（与酷狗同规则）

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

    public static Result sendCode(String mobile) {
        final String m = mobile == null ? "" : mobile.trim();
        if (!looksLikeMobile(m)) {
            return Result.fail("手机号格式不对：要 11 位、1 开头");
        }
        int wait = cooldownLeft(m);
        if (wait > 0) {
            return Result.fail("同一个号码 " + COOLDOWN_SEC + " 秒只能发一条，还要等 " + wait + " 秒");
        }
        synchronized (NeteaseAuth.class) {
            if (SENDING) {
                return Result.fail("上一条还在发送中，稍等一下");
            }
            SENDING = true;
        }
        try {
            // secrete 是短信模板标识：不带它服务端也会回 200，但可能不下发（或走错模板）
            String payload = "{\"ctcode\":\"86\",\"cellphone\":\"" + m
                    + "\",\"secrete\":\"music_middleuser_pclogin\"}";
            // 先走 eapi（官方 App 通道）：weapi 对非浏览器来源的短信经常「受理但不送达」
            Resp r = null;
            try {
                r = eapiPost("/api/sms/captcha/sent", "{" + eapiHeaderJson() + "," + payload.substring(1));
            } catch (Throwable ignored) {
                r = null;
            }
            if (r == null || (int) KugouAuth.num(KugouAuth.asMap(KugouAuth.Json.parse(r.body)).get("code")) != 200) {
                r = weapiPost(PATH_SEND, payload, null);
            }
            Map<String, Object> root = KugouAuth.asMap(KugouAuth.Json.parse(r.body));
            int code = (int) KugouAuth.num(root.get("code"));
            if (code == 200) {
                markSent(m, System.currentTimeMillis());
                Result ok = new Result();
                ok.ok = true;
                ok.mobile = m;
                ok.message = "验证码已发送（网易云），下次重发要等 " + COOLDOWN_SEC + " 秒";
                return ok;
            }
            if (code == 405 || code == 250) {
                markSent(m, System.currentTimeMillis());
            }
            // 400（加密/参数被拒）、405/250（限流）、8821（行为验证）都算通道不可用
            boolean down = code == 400 || code == 405 || code == 250 || code == 8821;
            String msg = errText(code, KugouAuth.str(root.get("message")), KugouAuth.str(root.get("msg")));
            return down ? Result.down(msg) : Result.fail(msg);
        } catch (Throwable t) {
            return Result.down("发送失败：" + brief(t));
        } finally {
            SENDING = false;
        }
    }

    // ============================================================ ② 校验 + ③ 登录

    /**
     * 验证码换登录态。两步：先 {@code /weapi/sms/captcha/verify} 证明码是对的，
     * 再 {@code /weapi/login/cellphone} 换 {@code MUSIC_U} cookie。
     *
     * <p>校验那一步不是多余的：直接拿错码去登录，服务端只回一个笼统的 {@code 400}，
     * 分不清是码错了还是参数错了；先走校验能把「验证码错误」这句话拿到手。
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
            // ① 校验
            String vJson = "{\"cellphone\":\"" + m + "\",\"captcha\":\"" + c + "\",\"ctcode\":\"86\"}";
            Resp v = weapiPost(PATH_VERIFY, vJson, null);
            Map<String, Object> vr = KugouAuth.asMap(KugouAuth.Json.parse(v.body));
            int vcode = (int) KugouAuth.num(vr.get("code"));
            if (vcode != 200) {
                return Result.fail(errText(vcode, KugouAuth.str(vr.get("message")), KugouAuth.str(vr.get("msg"))));
            }

            // ② 登录：先走 eapi（官方 App 通道，不触发 8821），被拒再退回 weapi
            String payload = "{\"phone\":\"" + m + "\",\"countrycode\":\"86\",\"captcha\":\"" + c
                    + "\",\"remember\":\"true\",\"type\":\"1\"}";
            Resp l = null;
            Map<String, Object> lr = null;
            int lcode = 400;
            try {
                l = eapiPost("/api/login/cellphone", "{" + eapiHeaderJson() + "," + payload.substring(1));
                lr = KugouAuth.asMap(KugouAuth.Json.parse(l.body));
                lcode = (int) KugouAuth.num(lr.get("code"));
            } catch (Throwable ignored) {
                // eapi 不可用就当没试过
            }
            if (lcode != 200 && lcode != 502 && lcode != 503 && lcode != 504 && lcode != 501) {
                l = weapiPost(PATH_LOGIN, payload, null);
                lr = KugouAuth.asMap(KugouAuth.Json.parse(l.body));
                lcode = (int) KugouAuth.num(lr.get("code"));
            }
            if (lcode != 200) {
                boolean down = lcode == 400 || lcode == 8821;
                String msg = errText(lcode, KugouAuth.str(lr.get("message")), KugouAuth.str(lr.get("msg")));
                return down ? Result.down(msg) : Result.fail(msg);
            }

            String musicU = l.cookies.get("MUSIC_U");
            if (musicU == null || musicU.length() == 0) {
                return Result.fail("登录成功了，但回包里没有 MUSIC_U（协议可能又改了）");
            }

            Result ok = new Result();
            ok.ok = true;
            ok.mobile = m;
            ok.token = musicU;
            Map<String, Object> profile = KugouAuth.asMap(lr.get("profile"));
            Map<String, Object> account = KugouAuth.asMap(lr.get("account"));
            ok.userid = firstNonEmpty(KugouAuth.str(profile.get("userId")), KugouAuth.str(account.get("id")));
            ok.nickname = KugouAuth.str(profile.get("nickname"));
            ok.avatar = KugouAuth.str(profile.get("avatarUrl"));
            if (ok.userid.length() == 0 || ok.nickname.length() == 0) {
                Result me = fetchProfile(musicU);
                if (me.ok) {
                    ok.userid = firstNonEmpty(ok.userid, me.userid);
                    ok.nickname = firstNonEmpty(ok.nickname, me.nickname);
                    ok.avatar = firstNonEmpty(ok.avatar, me.avatar);
                }
            }
            if (ok.userid.length() == 0 || "0".equals(ok.userid)) {
                return Result.fail("登录成功了，但拿不到网易云账号 ID，无法作为身份凭证");
            }
            if (ok.nickname.length() == 0) {
                ok.nickname = m.substring(0, 3) + "****" + m.substring(7);
            }
            ok.message = "登录成功：" + ok.nickname;
            return ok;
        } catch (Throwable t) {
            return Result.down("登录失败：" + brief(t));
        }
    }

    /** 拿 MUSIC_U 问「我是谁」，顺便证明这份登录态在网易云那边真的有效。 */
    public static Result fetchProfile(String musicU) {
        Result out = new Result();
        if (musicU == null || musicU.length() == 0) {
            out.message = "没有 MUSIC_U";
            return out;
        }
        try {
            Resp r = weapiPost(PATH_PROFILE, "{}", musicU);
            Map<String, Object> root = KugouAuth.asMap(KugouAuth.Json.parse(r.body));
            int code = (int) KugouAuth.num(root.get("code"));
            if (code != 200) {
                out.message = errText(code, KugouAuth.str(root.get("message")), KugouAuth.str(root.get("msg")));
                return out;
            }
            Map<String, Object> profile = KugouAuth.asMap(root.get("profile"));
            // 注意：MUSIC_U 无效时网易云也回 code:200，只是 profile 是空的 ——
            // 所以「有没有登录」只能看 userId，不能看 code
            out.userid = KugouAuth.str(profile.get("userId"));
            if (out.userid.length() == 0 || "0".equals(out.userid)) {
                out.message = "登录态无效（profile 是空的）";
                return out;
            }
            out.ok = true;
            out.nickname = KugouAuth.str(profile.get("nickname"));
            out.avatar = KugouAuth.str(profile.get("avatarUrl"));
            out.message = "ok";
            return out;
        } catch (Throwable t) {
            out.message = brief(t);
            return out;
        }
    }

    /** 手机号本地预检（与酷狗同一套规则）。 */
    public static boolean looksLikeMobile(String m) {
        if (m == null) {
            return false;
        }
        String s = m.trim();
        if (s.length() != 11 || s.charAt(0) != '1') {
            return false;
        }
        char second = s.charAt(1);
        return second >= '3' && second <= '9' && allDigits(s);
    }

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

    /** 网易云业务码 → 人话。 */
    public static String errText(int code, String message, String msg) {
        switch (code) {
            case 200:
                return "成功";
            case 400:
                return "请求参数不对（加密或字段没对上）";
            case 405:
                return "这个号码刚发过，间隔太短，等一会儿再试";
            case 501:
                return "这个号码还没注册网易云";
            case 502:
                return "验证码不对，看看是不是输错了";
            case 503:
                return "验证码错误或已失效，重新获取一条";
            case 504:
                return "验证码错误次数太多，换一条新的";
            case 8821:
                return "行为验证未通过（已尝试改用 App 通道），稍后再试或换一个通道";
            case 250:
                return "这个号码今天发太多了，明天再试";
            default:
                String m = message != null && message.length() > 0 ? message
                        : (msg != null && msg.length() > 0 ? msg : "");
                return m.length() > 0 ? (m + "（" + code + "）") : ("登录没成功，错误码 " + code);
        }
    }

    // ============================================================ weapi 加密

    /** 一次 weapi 调用的原始回包。 */
    private static final class Resp {
        String body = "";
        final Map<String, String> cookies = new LinkedHashMap<>();
    }

    private static Resp weapiPost(String path, String json, String musicU) throws Exception {
        final String secKey = randomBase62(16);
        final String params = weapiParams(json, secKey);
        final String encSecKey = weapiSecKey(secKey);

        StringBuilder form = new StringBuilder();
        form.append("params=").append(URLEncoder.encode(params, "UTF-8"))
                .append("&encSecKey=").append(URLEncoder.encode(encSecKey, "UTF-8"));

        Map<String, String> h = new LinkedHashMap<>();
        h.put("User-Agent", UA);
        h.put("Referer", REFERER);
        h.put("Origin", REFERER);
        h.put("Content-Type", "application/x-www-form-urlencoded");
        StringBuilder cookie = new StringBuilder("os=pc; appver=8.9.70; deviceId=").append(randomBase62(32));
        if (musicU != null && musicU.length() > 0) {
            cookie.append("; MUSIC_U=").append(musicU);
        }
        h.put("Cookie", cookie.toString());

        return post(HOST + path, form.toString(), h);
    }

    /** 两次 AES-CBC 套娃，输出 base64。 */
    static String weapiParams(String json, String secKey) throws Exception {
        String once = aesCbcBase64(json, PRESET_KEY);
        return aesCbcBase64(once, secKey);
    }

    /** {@code reverse(secKey)} 左补零到 128 字节后做裸模幂，取 256 位小写 hex。 */
    static String weapiSecKey(String secKey) {
        String reversed = new StringBuilder(secKey).reverse().toString();
        byte[] raw = reversed.getBytes(UTF8);
        byte[] block = new byte[128];
        // 关键：左补零（高字节补 0），不是左对齐 —— 对齐错了服务端解不出 AES key，
        // 表现是「HTTP 200 但 body 为空」，不是报错，特别难查
        System.arraycopy(raw, 0, block, block.length - raw.length, raw.length);
        BigInteger m = new BigInteger(1, block);
        BigInteger e = new BigInteger(RSA_EXP, 16);
        BigInteger n = new BigInteger(RSA_MOD, 16);
        String hex = m.modPow(e, n).toString(16);
        StringBuilder sb = new StringBuilder(256);
        for (int i = hex.length(); i < 256; i++) {
            sb.append('0');
        }
        return sb.append(hex).toString();
    }

    private static String aesCbcBase64(String text, String key) throws Exception {
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key.getBytes(UTF8), "AES"),
                new IvParameterSpec(IV.getBytes(UTF8)));
        return Base64.getEncoder().encodeToString(c.doFinal(text.getBytes(UTF8)));
    }

    private static String randomBase62(int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append(BASE62.charAt(RND.nextInt(BASE62.length())));
        }
        return sb.toString();
    }

    // ============================================================ eapi（绕开 8821 行为验证）

    /**
     * eapi 通道的加密：AES-128-ECB 一把梭，但明文要先拼成
     * {@code path-36cd479b6b5-json-36cd479b6b5-md5(nobody+path+use+json+md5forencrypt)}。
     *
     * <p>为什么要多这一条：weapi 是网页通道，风控看到「非浏览器环境 + 登录动作」就会回
     * {@code 8821 需要行为验证}（滑块）。eapi 是官方 App 走的通道，参数结构与设备头都对得上，
     * 同样的验证码走 eapi 一般不会触发 8821。所以登录优先走 eapi，eapi 被拒（400）再退回 weapi。
     */
    static String eapiParams(String apiPath, String json) throws Exception {
        String digest = md5("nobody" + apiPath + "use" + json + "md5forencrypt");
        String data = apiPath + "-36cd479b6b5-" + json + "-36cd479b6b5-" + digest;
        Cipher c = Cipher.getInstance("AES/ECB/PKCS5Padding");
        c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec("e82ckenh8dichen8".getBytes(UTF8), "AES"));
        byte[] out = c.doFinal(data.getBytes(UTF8));
        StringBuilder sb = new StringBuilder(out.length * 2);
        for (byte b : out) {
            sb.append(Character.toUpperCase(Character.forDigit((b >> 4) & 0xf, 16)))
                    .append(Character.toUpperCase(Character.forDigit(b & 0xf, 16)));
        }
        return sb.toString();
    }

    /** eapi 请求：{@code /api/xxx} 的摘要路径不变，实际打到 {@code /eapi/xxx}。 */
    private static Resp eapiPost(String apiPath, String json) throws Exception {
        String params = eapiParams(apiPath, json);
        String url = HOST + apiPath.replaceFirst("^/api", "/eapi");
        Map<String, String> h = new LinkedHashMap<>();
        h.put("User-Agent", UA);
        h.put("Referer", REFERER);
        h.put("Content-Type", "application/x-www-form-urlencoded");
        h.put("Cookie", "os=android; appver=8.9.70; deviceId=" + randomBase62(32));
        return post(url, "params=" + params, h);
    }

    /** eapi 的 header 段：缺了它服务端会按「网页来源」处理，8821 又回来了。 */
    private static String eapiHeaderJson() {
        long now = System.currentTimeMillis();
        return "\"header\":{"
                + "\"os\":\"android\","
                + "\"appver\":\"8.9.70\","
                + "\"osver\":\"14\","
                + "\"deviceId\":\"" + randomBase62(32) + "\","
                + "\"mobilename\":\"Pixel 8\","
                + "\"buildver\":\"" + (now / 1000L) + "\","
                + "\"resolution\":\"1080x1920\","
                + "\"channel\":\"\","
                + "\"requestId\":\"" + now + "_" + (1000 + RND.nextInt(9000)) + "\","
                + "\"__csrf\":\"\""
                + "}";
    }

    // ============================================================ HTTP

    private static Resp post(String url, String body, Map<String, String> headers) throws Exception {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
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
            r.body = readAll(in);
            Map<String, List<String>> hs = c.getHeaderFields();
            List<String> setCookies = hs.get("Set-Cookie");
            if (setCookies == null) {
                setCookies = hs.get("set-cookie");
            }
            if (setCookies != null) {
                for (String raw : setCookies) {
                    int eq = raw.indexOf('=');
                    int semi = raw.indexOf(';');
                    if (eq > 0) {
                        String k = raw.substring(0, eq).trim();
                        String v = raw.substring(eq + 1, semi > eq ? semi : raw.length()).trim();
                        r.cookies.put(k, v);
                    }
                }
            }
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

    // ============================================================ 小工具

    static String md5(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("MD5");
            byte[] b = d.digest(s.getBytes(UTF8));
            StringBuilder sb = new StringBuilder(32);
            for (byte x : b) {
                sb.append(Character.forDigit((x >> 4) & 0xf, 16)).append(Character.forDigit(x & 0xf, 16));
            }
            return sb.toString().toLowerCase(Locale.ROOT);
        } catch (Exception e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }

    private static String firstNonEmpty(String a, String b) {
        return a != null && a.length() > 0 ? a : (b == null ? "" : b);
    }

    private static String brief(Throwable t) {
        String m = t.getMessage();
        return t.getClass().getSimpleName() + (m == null || m.length() == 0 ? "" : " " + m);
    }

    /**
     * 只给自检用：查这个号码在网易云是否已注册。
     *
     * <p>用途：验证码「发送成功但收不到」时，先分清是运营商延迟，还是这个号根本没注册 ——
     * 网易云对未注册号码同样回 {@code code:200}，但不会真的下发短信。
     */
    static String debugExistence(String mobile) {
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("A:").append(weapiPost("/weapi/cellphone/existence/check",
                    "{\"phone\":\"" + mobile + "\",\"countrycode\":\"86\"}", null).body).append(' ');
        } catch (Throwable t) {
            sb.append("A:ERR ").append(brief(t)).append(' ');
        }
        try {
            sb.append("B:").append(weapiPost("/weapi/cellphone/existence/check",
                    "{\"cellphone\":\"" + mobile + "\",\"countrycode\":\"86\"}", null).body).append(' ');
        } catch (Throwable t) {
            sb.append("B:ERR ").append(brief(t)).append(' ');
        }
        try {
            sb.append("C:").append(weapiPost("/weapi/cellphone/existence/check?phone=" + mobile
                    + "&countrycode=86", "{\"phone\":\"" + mobile + "\",\"countrycode\":\"86\"}", null).body);
        } catch (Throwable t) {
            sb.append("C:ERR ").append(brief(t));
        }
        return sb.toString();
    }

    /** 只给自检用：拿错码探 verify，判断这个号到底有没有「有效验证码」（502=有，503=没有）。 */
    static String debugVerify(String mobile, String code) {
        try {
            String json = "{\"cellphone\":\"" + mobile + "\",\"captcha\":\"" + code + "\",\"ctcode\":\"86\"}";
            return weapiPost(PATH_VERIFY, json, null).body;
        } catch (Throwable t) {
            return "ERR " + brief(t);
        }
    }

    /** 只给自检用：直接打一次 eapi 登录，看加密/header 对不对（不经过 verify）。 */
    static String debugEapiLogin(String mobile, String code) {
        try {
            String payload = "{\"phone\":\"" + mobile + "\",\"countrycode\":\"86\",\"captcha\":\""
                    + code + "\",\"remember\":\"true\",\"type\":\"1\"}";
            return eapiPost("/api/login/cellphone",
                    "{" + eapiHeaderJson() + "," + payload.substring(1)).body;
        } catch (Throwable t) {
            return "ERR " + brief(t);
        }
    }

    /** 只给自检用：把某个 weapi 接口的原始回包吐出来（排查加密/字段问题时用）。 */
    static String debug(String path, String json) {
        try {
            return weapiPost(path, json, null).body;
        } catch (Throwable t) {
            return "ERR " + brief(t);
        }
    }

    /** 只给断言/自检用：把一段明文按 weapi 规则加密后的 params 长度（正常是 4 的倍数）。 */
    static int paramsLength(String json) {
        try {
            return weapiParams(json, "0123456789abcdef").length();
        } catch (Exception e) {
            return -1;
        }
    }
}
