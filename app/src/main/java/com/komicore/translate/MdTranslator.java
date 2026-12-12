package com.komicore.translate;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown-aware translation pipeline, ported from upstream
 * TranslationRepositoryImpl.protectFromTranslation / chunkText / restore
 * (feature/details/data/repository/TranslationRepositoryImpl.kt) with one
 * KomiCore hardening: line-leading markdown structure markers (headings,
 * list bullets, ordered numbers, blockquotes, hr, table pipes) are protected
 * as well — upstream only guards code/HTML/URLs, which lets engines eat
 * leading `# `/`- ` during paragraph translation.
 *
 * Protected spans are replaced by placeholders of the upstream style
 * ({{n}} — chosen after live probes on transmart.qq.com 2026-11-21: lettered
 * tokens get stripped/translated, ⟦n⟧ gets "date-ified"; {{n}} survives both) before chunking, restored after translation.
 * Chunks: paragraph-first (blank line), then line, then hard length.
 */
public final class MdTranslator {

    private static final int DEFAULT_CHUNK_CHARS = 3000;
    private static final int DEFAULT_MIN_LINES = 3;

    private static final Pattern FENCE = Pattern.compile("(?m)^\\s*(```|~~~)");
    private static final Pattern SELF_CLOSING = Pattern.compile("<[^>]*/>");
    private static final Pattern TAG_PAIR = Pattern.compile(
            "(?i)<\\s*/?\\s*(a|img|picture|source|video|audio|svg|div|p|span|table|tr|td|th|"
                    + "tbody|thead|ul|ol|li|br|center|details|summary|kbd|sub|sup|b|i|em|strong|"
                    + "u|s|font|h\\d)(\\s[^>]*)?>");
    private static final Pattern IMG_TAG = Pattern.compile("(?i)<img\\s[^>]*>");
    private static final Pattern LINK_URL = Pattern.compile("\\]\\([^)\\s]*\\)");
    private static final Pattern LINK_FULL = Pattern.compile("\\[([^\\]]+)\\]\\(([^)\\s]*)\\)");
    private static final Pattern MD_IMAGE = Pattern.compile("!\\[[^\\]]*\\]\\([^)\\s]*\\)");
    private static final Pattern BARE_URL = Pattern.compile("https?://[^\\s)\\]]+");
    private static final Pattern GH_ALERT = Pattern.compile("(?i)\\[!\\w+\\]");
    private static final Pattern INLINE_CODE = Pattern.compile("`[^`\\n]+`");
    // KomiCore hardening: keep markdown line structure intact
    private static final Pattern MD_LEADING = Pattern.compile(
            "(?m)^(#{1,6}\\s+|\\s*[-*+]\\s+|\\s*\\d+\\.\\s+|>\\s*|(:{3,}|-{3,}|\\*{3,}|_{3,})\\s*$)");
    private static final Pattern RESTORE = Pattern.compile("\\{\\{\\s*(\\d+)\\s*\\}\\}");

    private final TranslateChain chain;
    private final int chunkChars;
    /** READMEs/blurbs with ≤ this many lines are skipped entirely (user rule: tiny intros stay as-is). */
    private final int minLinesToTranslate;

    public MdTranslator(TranslateChain chain) {
        this(chain, DEFAULT_CHUNK_CHARS, DEFAULT_MIN_LINES);
    }

    public MdTranslator(TranslateChain chain, int chunkChars) {
        this(chain, chunkChars, DEFAULT_MIN_LINES);
    }

    public MdTranslator(TranslateChain chain, int chunkChars, int minLinesToTranslate) {
        this.chain = chain;
        this.chunkChars = chunkChars;
        this.minLinesToTranslate = minLinesToTranslate;
    }

    /** Translate a full markdown document to target language, structure-preserving. */
    public String translateMarkdown(String md, String from, String to) throws java.io.IOException {
        if (md == null || md.trim().isEmpty()) {
            return md;
        }
        // tiny docs (one/two/three-liner intros) → not worth a translation request
        if (md.split("\n", -1).length <= minLinesToTranslate) {
            return md;
        }

        // 0) CN engines (TransSmart) refuse to touch anything looking like [x](y);
        //    so link labels are translated out-of-band: collect → translate as one
        //    line-joined batch (single request) → patch back after restore.
        java.util.Map<String, String> labelMap = new java.util.LinkedHashMap<String, String>();
        java.util.List<String> labels = new ArrayList<String>();
        Matcher lm = LINK_FULL.matcher(md);
        while (lm.find()) {
            String label = lm.group(1);
            if (!label.trim().isEmpty() && !isUrlish(label) && !labelMap.containsKey(label)) {
                labelMap.put(label, null); // placeholder until translated
                labels.add(label);
            }
        }

        List<String> protected_ = new ArrayList<String>();
        String masked = protectFromTranslation(md, protected_);

        // 1) skeleton/text separation: CN engines pass through chunks dominated by
        //    {{n}} placeholders + HTML residue (verified live) — so only translatable
        //    text lines go over the wire; the skeleton never leaves the device.
        List<String> lines = new ArrayList<String>();
        List<Integer> textIdx = new ArrayList<Integer>();
        StringBuilder textJoined = new StringBuilder();
        int li = 0;
        for (String line : masked.split("\n", -1)) {
            lines.add(line);
            if (isTranslatableLine(line)) {
                textIdx.add(li);
                if (textJoined.length() > 0) {
                    textJoined.append('\n');
                }
                textJoined.append(line);
            }
            li++;
        }

        List<String> translatedLines = new ArrayList<String>();
        if (textJoined.length() > 0) {
            // chunk the joined text (keeps single-request size bounded)
            List<String> parts = chunkText(textJoined.toString(), chunkChars);
            StringBuilder back = new StringBuilder();
            for (int p = 0; p < parts.size(); p++) {
                String out1 = chain.translate(parts.get(p), from, to);
                back.append(out1);
                if (p < parts.size() - 1 && !out1.endsWith("\n")) {
                    back.append('\n');
                }
            }
            String[] got = back.toString().split("\n", -1);
            for (int i = 0; i < got.length; i++) {
                translatedLines.add(got[i]);
            }
            // line-count mismatch repair: missing lines stay null → original kept
            while (translatedLines.size() < textIdx.size()) {
                translatedLines.add(null);
            }
            // ADAPTIVE FALLBACK: some engines pass placeholder-dense batches through
            // untouched (verified live on TransSmart 2026-11-22). If over half of the
            // lines came back identical, redo line-by-line (each small request is
            // translated reliably, incl. placeholder-led lines).
            int same = 0;
            for (int i = 0; i < textIdx.size() && i < translatedLines.size(); i++) {
                String src = lines.get(textIdx.get(i));
                String res = translatedLines.get(i);
                if (res != null && res.trim().equals(src.trim())) {
                    same++;
                }
            }
            if (same * 2 > textIdx.size()) {
                for (int i = 0; i < textIdx.size(); i++) {
                    String src = lines.get(textIdx.get(i));
                    String res = translatedLines.get(i);
                    if (res == null || res.trim().equals(src.trim())) {
                        try {
                            translatedLines.set(i, chain.translate(src, from, to));
                        } catch (java.io.IOException e) {
                            translatedLines.set(i, src); // keep original on failure
                        }
                    }
                }
            }
        }

        // 2) reassemble: skeleton lines untouched, text lines from translation
        StringBuilder out = new StringBuilder();
        int ti = 0;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (ti < textIdx.size() && textIdx.get(ti) == i) {
                String rep = ti < translatedLines.size() ? translatedLines.get(ti) : null;
                if (rep != null && !rep.trim().isEmpty()) {
                    out.append(rep);
                } else {
                    out.append(line); // translation missing → keep original line
                }
                ti++;
            } else {
                out.append(line);
            }
            if (i < lines.size() - 1) {
                out.append('\n');
            }
        }

        // 3) restore protected spans
        String restored = restoreProtectedSpans(out.toString(), protected_);

        // 4) translate link labels in one batch (labels joined by newlines)
        if (!labels.isEmpty()) {
            StringBuilder batch = new StringBuilder();
            for (int i = 0; i < labels.size(); i++) {
                if (i > 0) {
                    batch.append('\n');
                }
                batch.append(labels.get(i));
            }
            try {
                String batchTranslated = chain.translate(batch.toString(), from, to);
                String[] parts = batchTranslated.split("\n");
                for (int i = 0; i < labels.size() && i < parts.length; i++) {
                    String t = parts[i].trim();
                    labelMap.put(labels.get(i), t.isEmpty() ? labels.get(i) : t);
                }
            } catch (java.io.IOException e) {
                // label batch failed → keep original labels; main content already translated
            }
        }

        // 5) patch translated labels back onto links (same link order)
        return patchLinkLabels(restored, md, labelMap);
    }

    /**
     * A line carries translatable text when it contains real prose (letters
     * beyond mere placeholders/symbols/structure markers). Lines that are only
     * placeholders, pipes, dashes, spaces etc. are skeleton.
     */
    public static boolean isTranslatableLine(String line) {
        String s = line.replaceAll("\\{\\{\\d+\\}\\}", " ") // placeholders → spaces
                .replaceAll("[|>\\-:=#`\\s*!\\[\\]()\\d+\\.]", ""); // structure chars
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isUrlish(String s) {
        return s.startsWith("http") || s.startsWith("www.") || s.contains("://");
    }

    /**
     * Replace link labels in {@code translated} with their translated versions.
     * Matching is positional-by-URL: each markdown link in the original doc
     * maps to the i-th link of the translated doc (structure markers survive).
     */
    private static String patchLinkLabels(String translated, String original,
                                          java.util.Map<String, String> labelMap) {
        if (labelMap.isEmpty()) {
            return translated;
        }
        Matcher a = LINK_FULL.matcher(original);
        java.util.List<String[]> origLinks = new ArrayList<String[]>(); // {label, url}
        while (a.find()) {
            origLinks.add(new String[]{a.group(1), a.group(2)});
        }
        if (origLinks.isEmpty()) {
            return translated;
        }
        Matcher b = LINK_FULL.matcher(translated);
        StringBuffer sb = new StringBuffer();
        int idx = 0;
        while (b.find() && idx < origLinks.size()) {
            String url = b.group(2);
            String origLabel = origLinks.get(idx)[0];
            idx++;
            String tLabel = null;
            // prefer same-url mapping
            for (String[] ol : origLinks) {
                if (ol[1].equals(url) && labelMap.containsKey(ol[0])) {
                    String v = labelMap.get(ol[0]);
                    if (v != null) {
                        tLabel = v;
                    }
                    break;
                }
            }
            if (tLabel == null && labelMap.containsKey(origLabel)) {
                tLabel = labelMap.get(origLabel);
            }
            if (tLabel != null && !tLabel.equals(origLabel)) {
                String replacement = "[" + Matcher.quoteReplacement(tLabel) + "](" + url + ")";
                b.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } else {
                b.appendReplacement(sb, Matcher.quoteReplacement(b.group()));
            }
        }
        b.appendTail(sb);
        return sb.toString();
    }

    // ------------------------------------------------------------- protection

    /**
     * Registry-style protect API (test-friendly): protected spans are stored
     * placeholder → original in {@code registry}; restore with the same map.
     */
    public static String protectFromTranslation(String text, java.util.Map<String, String> registry) {
        List<String> prot = new ArrayList<String>();
        String masked = protectFromTranslation(text, prot);
        for (int i = 0; i < prot.size(); i++) {
            registry.put("{{" + i + "}}", prot.get(i));
        }
        return masked;
    }

    /** Registry-style restore counterpart of {@link #protectFromTranslation(String, Map)}. */
    public static String restoreProtectedSpans(String text, java.util.Map<String, String> registry) {
        Matcher m = RESTORE.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            int idx = Integer.parseInt(m.group(1));
            String orig = registry.get("{{" + idx + "}}");
            m.appendReplacement(sb, Matcher.quoteReplacement(orig == null ? "" : orig));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    static String protectFromTranslation(String text, List<String> protected_) {
        StringBuilder sb = new StringBuilder();
        // fenced code blocks first (multi-line, up to closing fence)
        int i = 0;
        int n = text.length();
        while (i < n) {
            int nl = text.indexOf('\n', i);
            int lineEnd = nl == -1 ? n : nl + 1;
            String line = text.substring(i, lineEnd);
            Matcher fence = FENCE.matcher(line);
            if (fence.find()) {
                // find closing fence
                int close = findClosingFence(text, i + line.length());
                int blockEnd = close == -1 ? n : close;
                int idx = protected_.size();
                protected_.add(text.substring(i, blockEnd));
                sb.append("{{").append(idx).append("}}\n");
                i = blockEnd;
                continue;
            }
            sb.append(line);
            i = lineEnd;
        }
        String s = sb.toString();
        s = protectEach(s, protected_, INLINE_CODE, false);
        s = protectEach(s, protected_, FENCE, false);
        s = protectEach(s, protected_, SELF_CLOSING, false);
        s = protectEach(s, protected_, TAG_PAIR, false);
        s = protectEach(s, protected_, IMG_TAG, false);
        s = protectEach(s, protected_, MD_IMAGE, false); // ![](url) — keep table rows intact
        s = protectEach(s, protected_, LINK_FULL, false); // whole [label](url) — CN engines skip md links
        s = protectEach(s, protected_, BARE_URL, false);
        s = protectEach(s, protected_, GH_ALERT, true);
        s = protectEach(s, protected_, MD_LEADING, false);
        return s;
    }

    private static int findClosingFence(String text, int from) {
        Matcher m = FENCE.matcher(text);
        if (m.find(from)) {
            return m.start();
        }
        return -1;
    }

    private interface Replacer {
        String replace(Matcher m);
    }

    private static String protectEach(String s, final List<String> prot, Pattern p, final boolean line) {
        Matcher m = p.matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String found = m.group();
            // skip placeholders themselves and empty markers
            if (found.trim().isEmpty() || found.matches("\\s*\\d+\\s*") || found.contains("{{")) {
                m.appendReplacement(sb, Matcher.quoteReplacement(found));
                continue;
            }
            int idx = prot.size();
            prot.add(found);
            String ph = "{{" + idx + "}}";
            if (line) {
                ph += "\n";
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(ph));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ---------------------------------------------------------------- restore

    static String restoreProtectedSpans(String translated, List<String> protected_) {
        Matcher m = RESTORE.matcher(translated);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            int idx = Integer.parseInt(m.group(1));
            String orig = idx >= 0 && idx < protected_.size() ? protected_.get(idx) : "";
            m.appendReplacement(sb, Matcher.quoteReplacement(orig));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    // ----------------------------------------------------------------- chunk

    public static List<String> chunkText(String text, int maxLen) {
        List<String> chunks = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        int currentLen = 0;
        int i = 0;
        int n = text.length();
        while (i < n) {
            int nl = text.indexOf('\n', i);
            int lineEnd;
            if (nl == -1) {
                lineEnd = n;
            } else {
                lineEnd = nl + 1;
            }
            String line = text.substring(i, lineEnd);
            if (currentLen + line.length() > maxLen && currentLen > 0) {
                chunks.add(current.toString());
                current.setLength(0);
                currentLen = 0;
            }
            current.append(line);
            currentLen += line.length();
            i = lineEnd;
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }
        return chunks;
    }
}
