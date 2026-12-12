package ue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 极简 JSON 解析器（只读）。
 * 产出 Object: Map<String,Object> / List<Object> / String / Double / Boolean / null。
 * 纯 Java 8，零依赖。仅用于 glTF / bbmodel 等结构化 JSON 的字段提取。
 */
public final class MiniJson {

    private final String s;
    private int i;

    private MiniJson(String s) { this.s = s; }

    /** 解析 JSON 文本，失败抛 IllegalArgumentException */
    public static Object parse(String text) {
        MiniJson p = new MiniJson(text);
        p.ws();
        Object v = p.value();
        p.ws();
        if (p.i < p.s.length()) throw new IllegalArgumentException("JSON 尾部多余内容 @ " + p.i);
        return v;
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Map<String, Object> m, String... keys) {
        Object cur = m;
        for (String k : keys) {
            if (!(cur instanceof Map)) return null;
            cur = ((Map<String, Object>) cur).get(k);
        }
        try { return (T) cur; } catch (ClassCastException e) { return null; }
    }

    private Object value() {
        if (i >= s.length()) throw new IllegalArgumentException("JSON 意外结束");
        char c = s.charAt(i);
        switch (c) {
            case '{': return obj();
            case '[': return arr();
            case '"': return string();
            case 't': expect("true");  return Boolean.TRUE;
            case 'f': expect("false"); return Boolean.FALSE;
            case 'n': expect("null");  return null;
            default:  return number();
        }
    }

    private Map<String, Object> obj() {
        java.util.LinkedHashMap<String, Object> m = new java.util.LinkedHashMap<>();
        i++; // {
        ws();
        if (peek() == '}') { i++; return m; }
        while (true) {
            ws();
            if (peek() != '"') throw new IllegalArgumentException("JSON 期望键字符串 @ " + i);
            String k = string();
            ws();
            if (peek() != ':') throw new IllegalArgumentException("JSON 期望 ':' @ " + i);
            i++;
            ws();
            m.put(k, value());
            ws();
            char c = peek();
            if (c == ',') { i++; continue; }
            if (c == '}') { i++; return m; }
            throw new IllegalArgumentException("JSON 期望 ',' 或 '}' @ " + i);
        }
    }

    private List<Object> arr() {
        List<Object> l = new ArrayList<>();
        i++; // [
        ws();
        if (peek() == ']') { i++; return l; }
        while (true) {
            ws();
            l.add(value());
            ws();
            char c = peek();
            if (c == ',') { i++; continue; }
            if (c == ']') { i++; return l; }
            throw new IllegalArgumentException("JSON 期望 ',' 或 ']' @ " + i);
        }
    }

    private String string() {
        StringBuilder sb = new StringBuilder();
        i++; // "
        while (true) {
            char c = s.charAt(i++);
            if (c == '"') return sb.toString();
            if (c == '\\') {
                char e = s.charAt(i++);
                switch (e) {
                    case '"':  sb.append('"');  break;
                    case '\\': sb.append('\\'); break;
                    case '/':  sb.append('/');  break;
                    case 'b':  sb.append('\b'); break;
                    case 'f':  sb.append('\f'); break;
                    case 'n':  sb.append('\n'); break;
                    case 'r':  sb.append('\r'); break;
                    case 't':  sb.append('\t'); break;
                    case 'u':
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        i += 4;
                        break;
                    default: throw new IllegalArgumentException("非法转义 \\" + e);
                }
            } else {
                sb.append(c);
            }
        }
    }

    private Object number() {
        int st = i;
        while (i < s.length() && "-+.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
        String t = s.substring(st, i);
        try { return Double.parseDouble(t); } catch (NumberFormatException e) {
            throw new IllegalArgumentException("非法数字 '" + t + "' @ " + st);
        }
    }

    private void expect(String word) {
        if (!s.regionMatches(i, word, 0, word.length()))
            throw new IllegalArgumentException("JSON 期望 '" + word + "' @ " + i);
        i += word.length();
    }

    private char peek() {
        if (i >= s.length()) throw new IllegalArgumentException("JSON 意外结束");
        return s.charAt(i);
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }
}
