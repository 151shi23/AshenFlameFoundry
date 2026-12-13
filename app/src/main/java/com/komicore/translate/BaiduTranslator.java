package com.komicore.translate;

import com.komicore.json.MiniJson;
import com.komicore.net.HttpUtil;

import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Baidu Translate (百度翻译开放平台) general API — optional source.
 * Free standard tier: register at fanyi-api.baidu.com (5万字符/月, QPS=1).
 * Signature = md5(appid + q + salt + secret), spec:
 * https://fanyi-api.baidu.com/doc/21
 */
public class BaiduTranslator implements Translator {

    public static final String ENDPOINT = "https://fanyi-api.baidu.com/api/trans/vip/translate";

    private final HttpUtil http;
    private final String appId;
    private final String appSecret;

    public BaiduTranslator(HttpUtil http, String appId, String appSecret) {
        this.http = http;
        this.appId = appId;
        this.appSecret = appSecret;
    }

    @Override
    public String id() {
        return "baidu";
    }

    @Override
    public boolean isConfigured() {
        return appId != null && !appId.trim().isEmpty()
                && appSecret != null && !appSecret.trim().isEmpty();
    }

    @Override
    public String translate(String text, String from, String to) throws java.io.IOException {
        if (!isConfigured()) {
            throw new java.io.IOException("baidu: appId/appSecret not configured");
        }
        String salt = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String sign = md5Hex(appId + text + salt + appSecret);

        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("q", text);
        body.put("from", mapLang(from));
        body.put("to", mapLang(to));
        body.put("appid", appId);
        body.put("salt", salt);
        body.put("sign", sign);

        Map<String, String> headers = new LinkedHashMap<String, String>();
        headers.put("Content-Type", "application/x-www-form-urlencoded");

        String resp = http.postForm(ENDPOINT, encodeForm(body), headers, false);
        return parseResponse(resp);
    }

    static String parseResponse(String resp) throws java.io.IOException {
        Object parsed;
        try {
            parsed = MiniJson.parse(resp);
        } catch (RuntimeException e) {
            throw new java.io.IOException("baidu: bad JSON response", e);
        }
        if (!(parsed instanceof Map)) {
            throw new java.io.IOException("baidu: unexpected response root");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) parsed;
        String err = MiniJson.str(m, "error_code");
        if (err != null) {
            throw new java.io.IOException("baidu: error_code=" + err
                    + " msg=" + MiniJson.str(m, "error_msg"));
        }
        List<Object> tr = MiniJson.arr(m, "trans_result");
        if (tr == null || tr.isEmpty()) {
            throw new java.io.IOException("baidu: empty trans_result");
        }
        StringBuilder b = new StringBuilder();
        for (Object o : tr) {
            if (!(o instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> row = (Map<String, Object>) o;
            String dst = MiniJson.str(row, "dst");
            if (dst != null) {
                if (b.length() > 0) {
                    b.append('\n');
                }
                b.append(dst);
            }
        }
        if (b.length() == 0) {
            throw new java.io.IOException("baidu: no dst rows");
        }
        return b.toString();
    }

    static String mapLang(String code) {
        if (code == null || code.isEmpty() || "auto".equalsIgnoreCase(code)) {
            return "auto";
        }
        String c = code.toLowerCase();
        if (c.startsWith("zh")) {
            return "zh";
        }
        return c;
    }

    private static String encodeForm(Map<String, Object> body) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Object> e : body.entrySet()) {
            if (b.length() > 0) {
                b.append('&');
            }
            try {
                b.append(java.net.URLEncoder.encode(e.getKey(), "UTF-8"))
                        .append('=')
                        .append(java.net.URLEncoder.encode(String.valueOf(e.getValue()), "UTF-8"));
            } catch (java.io.UnsupportedEncodingException ignored) {
            }
        }
        return b.toString();
    }

    static String md5Hex(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] d = md.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(d.length * 2);
            for (byte x : d) {
                b.append(String.format("%02x", x & 0xff));
            }
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
