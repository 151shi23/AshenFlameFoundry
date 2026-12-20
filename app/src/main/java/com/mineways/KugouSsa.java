package com.mineways;

import java.nio.charset.Charset;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import javax.crypto.spec.SecretKeySpec;

/**
 * 酷狗 SSA（二次安全校验 / 人机验证）的本地应答生成器 —— <b>纯 JVM，无安卓依赖</b>。
 *
 * <p>先说清楚 20028 到底是什么：它不是图形验证码，也不是滑块，而是服务端把这次请求
 * 标记成「需要行为证明」后返回的一个挑战。客户端要交两样东西：
 * <ul>
 *   <li>{@code edt} —— 把这段会话的行为事件（窗口尺寸、滚动、鼠标轨迹）序列化后，
 *       用一次性 AES-128 密钥加密；</li>
 *   <li>{@code sid} —— 那把一次性密钥本身，用酷狗的 RSA-2048 公钥加密。</li>
 * </ul>
 * 服务端拿私钥解 {@code sid} 得到密钥，再解 {@code edt} 还原行为数据，判断「像不像人」。
 * 判定通过后，同一次请求带上 {@code sid}/{@code edt} 重发即可，用户不需要任何操作。
 *
 * <p>所以「能不能让用户过」的答案是：<b>能，而且对用户是无感的</b> —— 因为这段行为数据
 * 是本地按人手的统计特征生成的（贝塞尔曲线 + 起步抖、末段收敛的抖动模型 + 不均匀的滚动节奏），
 * 不是让用户去拖滑块。真正的图形/滑块验证（例如网易云的 8821）才需要人，那种走另一条路。
 *
 * <p>算法与社区实现逐字段对齐：明文格式
 * {@code mid=…;userid=…;dfid=…;webgl=…;webdriver=0;ts=…;data=…}，
 * AES-128-CBC / PKCS7 / IV 固定 {@code kugousecurity123}，RSA-OAEP(SHA-256, MGF1-SHA-256)。
 */
public final class KugouSsa {

    /** 酷狗 SSA 公钥（2048 位，SPKI）。服务端持私钥。 */
    private static final String PEM =
            "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAoW2+Ylo8ALePSQTP0xBF"
            + "lFmEOHvBD9tS+s7DBlfKEu3RzzvZTaX1JtYbX4+AVUqj6ARz8IM+CKByqGFvbHN/"
            + "W64XxNI+q7z36ajCL3VTJ2W5G9MCJitc6oGbire4NQfhaEq0nC+hxBWQvCbIFflA"
            + "2ItrLUbSU7z1bHA/a+jlQm4OWvY+IKnTryOJTPuT1yNOVjbJ8wBLKy2DgQr9pPqW"
            + "PmEQtGpR5IM9V8Kao6PaSdKYOWGbX3i2+RzIKhvZUxxtJwdVbqPlDPlW9h4/xIBc"
            + "56Lgvr4aIl8nFtwbj4UJVUTFuGrs0tY9H/tXvZ22dUCKuGxW/gW7ZF+gXz6vHtYa"
            + "rQIDAQAB";

    /** 固定 IV，与浏览器端 WASM 里硬编码的一致。 */
    private static final String IV = "kugousecurity123";

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final SecureRandom RND = new SecureRandom();

    private KugouSsa() {
    }

    /** 交给服务端的两样东西。 */
    public static final class Pair {
        public String sid = "";
        public String edt = "";
    }

    /**
     * 生成一次应答。
     *
     * @param mid    设备 MID（与请求参数里的 mid 一致，服务端会交叉比对）
     * @param userid 用户 ID，未登录传 0
     * @param dfid   设备指纹，没有就传 "-"
     * @param webgl  WebGL 指纹哈希，传 null 则随机生成一个 32 位 hex
     */
    public static Pair generate(String mid, String userid, String dfid, String webgl) {
        // 必须是 4294967276~4294967295 这个量级：Java 的 int 0xFFFFFFFF 是 -1，
        // 用 int 会写成 "-16"，服务端认不出这是哨兵
        final long sentinel = 0xFFFFFFFFL - RND.nextInt(20);
        final String key = md5(randomBase62(16)).substring(0, 16);
        final int points = ri(30, 60);
        final String data = buildData(
                ri(200, 600), ri(200, 500), ri(500, 700), ri(80, 150), points, sentinel);
        final String plain = "mid=" + nz(mid, "0")
                + ";userid=" + nz(userid, "0")
                + ";dfid=" + nz(dfid, "0")
                + ";webgl=" + (webgl == null || webgl.length() == 0 ? randomHex(32) : webgl)
                + ";webdriver=0;ts=" + System.currentTimeMillis()
                + ";data=" + data;
        Pair p = new Pair();
        p.edt = aesBase64(plain, key);
        p.sid = rsaOaepBase64(key);
        return p;
    }

    // ============================================================ 行为数据

    /**
     * 拼行为事件串。格式与 WASM 一致：条目之间 {@code :}，字段之间 {@code ,}。
     *
     * <pre>
     *   3,时间差,子索引,X,Y      鼠标/触摸移动
     *   5,时间差,事件索引         滚动
     *   6,时间差,事件索引,宽,高   窗口加载/resize
     *   哨兵：时间差位置填一个接近 0xFFFFFFFF 的值，表示这一类事件结束
     * </pre>
     */
    static String buildData(int sx, int sy, int ex, int ey, int points, long sentinel) {
        StringBuilder sb = new StringBuilder(2048);
        long ts = 0;
        int ei = 0;

        // 开场的两组零事件（WASM 启动时会先记两条空的）
        append(sb, "5,0,0");
        append(sb, "5," + sentinel + ",0");
        append(sb, "5,0,0");
        append(sb, "5," + sentinel + ",0");

        // 窗口事件
        ts += ri(5, 20);
        append(sb, "6," + ts + "," + ei + ",750,500");
        append(sb, "6," + sentinel + "," + ei + ",750,500");
        ei++;

        // 三次滚动，间隔不均匀（80~600ms）
        for (int i = 0; i < 3; i++) {
            ts += ri(80, 600);
            append(sb, "5," + ts + "," + ei);
            append(sb, "5," + sentinel + "," + ei);
            ei++;
        }

        // 鼠标轨迹：三阶贝塞尔 + 抖动
        int n = points;
        double c1x = sx + (ex - sx) * 0.3 + ri(-80, 80);
        double c1y = sy + (ey - sy) * 0.2 + ri(-60, 60);
        double c2x = sx + (ex - sx) * 0.7 + ri(-60, 60);
        double c2y = sy + (ey - sy) * 0.8 + ri(-40, 40);

        int si = 0;
        for (int i = 0; i <= n; i++) {
            double t = (double) i / n;
            double u = 1 - t;
            double x = u * u * u * sx + 3 * u * u * t * c1x + 3 * u * t * t * c2x + t * t * t * ex;
            double y = u * u * u * sy + 3 * u * u * t * c1y + 3 * u * t * t * c2y + t * t * t * ey;
            double jitter = Math.max(0.5, 3 - t * 2.5);   // 起步抖得厉害，越走越稳
            int px = (int) Math.round(x + (RND.nextDouble() - 0.5) * jitter);
            int py = (int) Math.round(y + (RND.nextDouble() - 0.5) * jitter);

            ts += ri(8, 50);
            append(sb, "3," + ts + "," + si + "," + px + "," + py);
            append(sb, "3," + sentinel + "," + si + "," + px + "," + py);

            if (i > 0 && i % 12 == 0) {                   // 边滚边移，像真人
                ts += ri(20, 60);
                append(sb, "5," + ts + "," + ei);
                append(sb, "5," + sentinel + "," + ei);
                ei++;
            }
            si = (si + 1) % 2;
        }

        // 收尾：点击前的微调
        ts += ri(5, 30);
        append(sb, "3," + ts + ",1," + (ex + ri(-5, 5)) + "," + (ey + ri(-5, 5)));
        append(sb, "3," + sentinel + ",1," + ex + "," + ey);
        return sb.toString();
    }

    private static void append(StringBuilder sb, String item) {
        if (sb.length() > 0) {
            sb.append(':');
        }
        sb.append(item);
    }

    // ============================================================ 密码学

    /** AES-128-CBC / PKCS7，Base64 输出。key 是 16 个字符（不是 hex 解码）。 */
    static String aesBase64(String plain, String key16) {
        try {
            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key16.getBytes(UTF8), "AES"),
                    new IvParameterSpec(IV.getBytes(UTF8)));
            return Base64.getEncoder().encodeToString(c.doFinal(plain.getBytes(UTF8)));
        } catch (Exception e) {
            throw new IllegalStateException("SSA AES 失败", e);
        }
    }

    /** RSA-OAEP，主哈希与 MGF1 都是 SHA-256（和浏览器端 forge 的参数一致）。 */
    static String rsaOaepBase64(String text) {
        try {
            byte[] der = Base64.getDecoder().decode(PEM);
            PublicKey pub = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(der));
            Cipher c = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding");
            c.init(Cipher.ENCRYPT_MODE, pub, new OAEPParameterSpec(
                    "SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT));
            return Base64.getEncoder().encodeToString(c.doFinal(text.getBytes(UTF8)));
        } catch (Exception e) {
            throw new IllegalStateException("SSA RSA 失败", e);
        }
    }

    // ============================================================ 小工具

    private static String md5(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("MD5");
            byte[] b = d.digest(s.getBytes(UTF8));
            StringBuilder sb = new StringBuilder(32);
            for (byte x : b) {
                sb.append("0123456789abcdef".charAt((x >> 4) & 0xf))
                        .append("0123456789abcdef".charAt(x & 0xf));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("MD5 不可用", e);
        }
    }

    private static String randomBase62(int n) {
        final String a = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append(a.charAt(RND.nextInt(a.length())));
        }
        return sb.toString();
    }

    private static String randomHex(int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append("0123456789abcdef".charAt(RND.nextInt(16)));
        }
        return sb.toString();
    }

    private static int ri(int min, int max) {
        return min + RND.nextInt(max - min + 1);
    }

    private static String nz(String v, String def) {
        return v == null || v.length() == 0 ? def : v;
    }
}
