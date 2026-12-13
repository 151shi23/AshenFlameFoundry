package com.komicore.translate;

import com.komicore.json.MiniJson;
import com.komicore.net.HttpUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Youdao Zhixyun (有道智云) v3 translator — ported from upstream
 * feature/details/data/translation/YoudaoTranslator.kt (sha256 signature).
 * Requires appKey + appSecret from openai.youdao.com (free tier: sign up,
 * personal verification → 50k chars/day free). Optional source; used by
 * TranslateChain as fallback when TransSmart fails.
 */
public class YoudaoTranslator implements Translator {

    public static final String ENDPOINT = "https://openapi.youdao.com/api";

    private final HttpUtil http;
    private final String appKey;
    private final String appSecret;

    public YoudaoTranslator(HttpUtil http, String appKey, String appSecret) {
        this.http = http;
        this.appKey = appKey;
        this.appSecret = appSecret;
    }

    @Override
    public String id() {
        return "youdao";
    }

    @Override
    public boolean isConfigured() {
        return appKey != null && !appKey.trim().isEmpty()
                && appSecret != null && !appSecret.trim().isEmpty();
    }

    @Override
    public String translate(String text, String from, String to) throws java.io.IOException {
        if (!isConfigured()) {
            throw new java.io.IOException("youdao: appKey/appSecret not configured");
        }
        String salt = UUID.randomUUID().toString().replace("-", "");
        long curtime = System.currentTimeMillis() / 1000L;

        StringBuilder sb = new StringBuilder(appKey);
        // truncate(q): first 10 chars + len(q) + last 10 chars when len > 20 (v3 spec)
        String q = text;
        String qTrunc = q.length() > 20
                ? q.substring(0, 10) + q.length() + q.substring(q.length() - 10)
                : q;
        sb.append(qTrunc).append(salt).append(curtime).append(appSecret);
        String sign = sha256Hex(sb.toString());

        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("q", q);
        body.put("from", mapLang(from));
        body.put("to", mapLang(to));
        body.put("appKey", appKey);
        body.put("salt", salt);
        body.put("sign", sign);
        body.put("signType", "v3");
        body.put("curtime", String.valueOf(curtime));

        Map<String, String> headers = new LinkedHashMap<String, String>();
        headers.put("Content-Type", "application/x-www-form-urlencoded");
        headers.put("Content-Length", String.valueOf(encodeForm(body).getBytes(StandardCharsets.UTF_8).length));

        String resp = http.postForm(ENDPOINT, encodeForm(body), headers, false);
        return parseResponse(resp);
    }

    static String parseResponse(String resp) throws java.io.IOException {
        Object parsed;
        try {
            parsed = MiniJson.parse(resp);
        } catch (RuntimeException e) {
            throw new java.io.IOException("youdao: bad JSON response", e);
        }
        if (!(parsed instanceof Map)) {
            throw new java.io.IOException("youdao: unexpected response root");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) parsed;
        String code = MiniJson.str(m, "errorCode");
        if (code == null || !"0".equals(code)) {
            throw new java.io.IOException("youdao: errorCode=" + code);
        }
        List<Object> tr = MiniJson.arr(m, "translation");
        if (tr == null || tr.isEmpty()) {
            throw new java.io.IOException("youdao: empty translation");
        }
        String out = tr.get(0).toString();
        String[] lines = out.split("\n", -1);
        StringBuilder b = new StringBuilder();
        for (String line : lines) {
            if (b.length() > 0) {
                b.append('\n');
            }
            b.append(line.trim());
        }
        return b.toString();
    }

    static String mapLang(String code) {
        if (code == null || code.isEmpty() || "auto".equalsIgnoreCase(code)) {
            return "auto";
        }
        String c = code.toLowerCase();
        if ("zh".equals(c) || c.startsWith("zh-cn") || "zh-hans".equals(c)) {
            return "zh-CHS";
        }
        if (c.startsWith("zh-tw") || "zh-hant".equals(c)) {
            return "zh-CHT";
        }
        return c;
    }

    private static String encodeForm(Map<String, Object> body) {
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Object> e : body.entrySet()) {
            if (b.length() > 0) {
                b.append('&');
            }
            b.append(urlEncode(e.getKey())).append('=').append(urlEncode(String.valueOf(e.getValue())));
        }
        return b.toString();
    }

    private static String urlEncode(String s) {
        try {
            return java.net.URLEncoder.encode(s, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            return s;
        }
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder b = new StringBuilder(d.length * 2);
            for (byte x : d) {
                String hex = Integer.toHexString(x & 0xff);
                if (hex.length() < 2) {
                    b.append('0');
                }
                b.append(hex);
            }
            return b.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
