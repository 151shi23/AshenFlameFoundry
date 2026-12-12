package com.mineways.komi;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 轻量 Markdown → HTML（只跑 android.text.Html，不引第三方库、不执行脚本）。
 * 覆盖 README 里常见的标题、列表、表格、代码块、链接、粗斜体与行内代码。
 */
public final class KomiMd {

    private static final Pattern LINK = Pattern.compile("\\[([^\\]]+)\\]\\((https?://[^)\\s]+)\\)");
    private static final Pattern IMG = Pattern.compile("!\\[[^\\]]*\\]\\([^)]*\\)");
    private static final Pattern EMPTY_LINK = Pattern.compile("\\[\\]\\([^)]*\\)");
    private static final Pattern COMMENT = Pattern.compile("(?s)<!--.*?-->");
    private static final Pattern BR = Pattern.compile("(?i)<br\\s*/?>");
    private static final Pattern P_END = Pattern.compile("(?i)</p\\s*>");
    private static final Pattern TAG = Pattern.compile("(?s)<[^>]+>");
    private static final Pattern TABLE_SEP = Pattern.compile("^\\|?\\s*:?-{3,}.*$");
    private static final Pattern ORDERED = Pattern.compile("^\\d+[.)]\\s+.*");

    private KomiMd() {
    }

    public static String toHtml(String md) {
        if (md == null || md.isEmpty()) {
            return "";
        }
        String s = md.replace("\r\n", "\n").replace('\r', '\n');
        s = COMMENT.matcher(s).replaceAll("");
        s = IMG.matcher(s).replaceAll("");
        s = EMPTY_LINK.matcher(s).replaceAll("");
        s = BR.matcher(s).replaceAll("\n");
        s = P_END.matcher(s).replaceAll("\n");
        s = TAG.matcher(s).replaceAll("");

        StringBuilder out = new StringBuilder(s.length() + 256);
        boolean code = false;
        String[] lines = s.split("\n", -1);
        for (String line : lines) {
            String t = line.trim();
            if (t.startsWith("```")) {
                out.append(code ? "</pre>" : "<pre>");
                code = !code;
                continue;
            }
            if (code) {
                out.append(esc(line)).append('\n');
                continue;
            }
            if (t.isEmpty()) {
                out.append("<br>");
                continue;
            }
            if (TABLE_SEP.matcher(t).matches()) {
                continue;
            }
            if (t.startsWith("|")) {
                out.append(esc(t.replace('|', '·'))).append("<br>");
                continue;
            }
            if (t.matches("^([-*_])\\1{2,}$")) {
                out.append("<br>————<br>");
                continue;
            }
            int hashes = 0;
            while (hashes < t.length() && t.charAt(hashes) == '#') {
                hashes++;
            }
            if (hashes > 0 && hashes <= 6 && t.length() > hashes && t.charAt(hashes) == ' ') {
                out.append("<big><b>").append(inline(t.substring(hashes + 1).trim()))
                        .append("</b></big><br>");
                continue;
            }
            if (t.startsWith(">")) {
                out.append("<small>").append(inline(t.substring(1).trim())).append("</small><br>");
                continue;
            }
            if (t.startsWith("- ") || t.startsWith("* ") || t.startsWith("+ ")) {
                out.append("• ").append(inline(t.substring(2).trim())).append("<br>");
                continue;
            }
            if (ORDERED.matcher(t).matches()) {
                int i = 0;
                while (i < t.length() && Character.isDigit(t.charAt(i))) {
                    i++;
                }
                out.append(t, 0, i).append(' ').append(inline(t.substring(i).trim()))
                        .append("<br>");
                continue;
            }
            out.append(inline(t)).append("<br>");
        }
        if (code) {
            out.append("</pre>");
        }
        return out.toString();
    }

    private static String inline(String s) {
        String e = esc(s);
        Matcher m = LINK.matcher(e);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, "<a href=\"" + m.group(2) + "\">" + m.group(1) + "</a>");
        }
        m.appendTail(sb);
        e = sb.toString();
        e = e.replaceAll("`([^`]+)`", "<tt>$1</tt>");
        e = e.replaceAll("\\*\\*([^*]+)\\*\\*", "<b>$1</b>");
        e = e.replaceAll("__([^_]+)__", "<b>$1</b>");
        e = e.replaceAll("\\*([^*\\s][^*]*)\\*", "<i>$1</i>");
        return e;
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
