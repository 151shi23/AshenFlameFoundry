package com.komicore.translate;

import com.komicore.json.MiniJson;
import com.komicore.net.HttpUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tencent TranSmart (交互翻译) — the default, key-free, mainland-China translation
 * source for KomiCore.
 *
 * Protocol reverse-engineered live on 2026-11-21 from transmart.qq.com web app
 * (the legacy flat {"text_list": [...]} body now answers
 * "Invalid value of source.text_list"; the working shape nests it):
 *
 * <pre>
 * POST https://transmart.qq.com/api/imt
 * Content-Type: application/json
 * X-Requested-With: XMLHttpRequest
 * {
 *   "header": {"fn":"auto_translation","session":"","client_key":"&lt;ua-params&gt;-&lt;uuid&gt;-&lt;ms&gt;","user":""},
 *   "type": "auto_translation",
 *   "source": {"text_list": ["Hello world"], "lang": "en"},
 *   "target": {"lang": "zh"}
 * }
 * → {"header":{"ret_code":"succ"},"auto_translation":["您好，世界"],...}
 * </pre>
 *
 * Verified end-to-end: "A free open-source app store" → "一个免费的开源应用商店".
 */
public class TransSmartTranslator implements Translator {

    public static final String ENDPOINT = "https://transmart.qq.com/api/imt";

    private final HttpUtil http;

    public TransSmartTranslator(HttpUtil http) {
        this.http = http;
    }

    @Override
    public String id() {
        return "transmart";
    }

    @Override
    public boolean isConfigured() {
        return true; // key-free
    }

    @Override
    public String translate(String text, String from, String to) throws java.io.IOException {
        String resp = http.postJson(ENDPOINT, debugRequestBody(text, from, to), headers());
        return parseResponse(resp);
    }

    /** Request headers (visible for tests/diagnostics). */
    static Map<String, String> headers() {
        Map<String, String> headers = new LinkedHashMap<String, String>();
        headers.put("Content-Type", "application/json");
        headers.put("X-Requested-With", "XMLHttpRequest");
        headers.put("Referer", "https://transmart.qq.com/zh-CN/index");
        return headers;
    }

    /** Build the POST body (reverse-engineered 2026-11-21, nested source.text_list shape). */
    public static String debugRequestBody(String text, String from, String to) {
        String sourceLang = mapLang(from);
        String targetLang = mapLang(to);

        Map<String, Object> header = new LinkedHashMap<String, Object>();
        header.put("fn", "auto_translation");
        header.put("session", "");
        header.put("client_key", "browser-chrome-131.0.0.0-Linux-"
                + UUID.randomUUID().toString() + "-" + System.currentTimeMillis());
        header.put("user", "");

        Map<String, Object> source = new LinkedHashMap<String, Object>();
        source.put("text_list", java.util.Arrays.asList(text));
        source.put("lang", sourceLang);

        Map<String, Object> target = new LinkedHashMap<String, Object>();
        target.put("lang", targetLang);

        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("header", header);
        body.put("type", "auto_translation");
        body.put("source", source);
        body.put("target", target);
        return MiniJson.write(body);
    }

    static String parseResponse(String resp) throws java.io.IOException {
        Object parsed;
        try {
            parsed = MiniJson.parse(resp);
        } catch (RuntimeException e) {
            throw new java.io.IOException("transmart: bad JSON response", e);
        }
        if (!(parsed instanceof Map)) {
            throw new java.io.IOException("transmart: unexpected response root");
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) parsed;
        Map<String, Object> h = MiniJson.obj(m, "header");
        String ret = h == null ? null : MiniJson.str(h, "ret_code");
        if (!"succ".equals(ret)) {
            throw new java.io.IOException("transmart: ret_code=" + ret
                    + (h != null && MiniJson.str(h, "message") != null
                    ? " msg=" + MiniJson.str(h, "message") : ""));
        }
        List<Object> out = MiniJson.arr(m, "auto_translation");
        if (out == null || out.isEmpty() || !(out.get(0) instanceof String)) {
            throw new java.io.IOException("transmart: empty auto_translation");
        }
        return (String) out.get(0);
    }

    public static String mapLang(String code) {
        if (code == null || code.isEmpty() || "auto".equalsIgnoreCase(code)) {
            return "auto";
        }
        String c = code.toLowerCase();
        if (c.startsWith("zh")) {
            return "zh";
        }
        return c;
    }
}
