package ue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 提取结果 + manifest.json 序列化（手写，零依赖）。
 */
public final class ExtractResult {

    public static final class Item {
        public String category;   // 导出子目录（images/audio/video/models/...）
        public String format;     // 魔数判定格式
        public String sourcePath; // 容器内相对路径（单文件模式 = 输入文件名）
        public String outPath;    // 导出后相对 outDir 的路径（null = 未导出）
        public long size;
        public Item(String category, String format, String sourcePath, String outPath, long size) {
            this.category = category; this.format = format;
            this.sourcePath = sourcePath; this.outPath = outPath; this.size = size;
        }
    }

    public static final class Ref {
        public String ref;         // 引用原文（如 PMX 内记录的 tex/foo.png）
        public boolean found;
        public String copiedTo;    // 已复制的目标路径（null = 缺失）
        public Ref(String ref, boolean found, String copiedTo) {
            this.ref = ref; this.found = found; this.copiedTo = copiedTo;
        }
    }

    public String sourcePath;
    public String detectedType;   // 容器类型（apk/psd/glb/...）
    public String containerCat;   // MagicSniffer.Cat
    public long sourceSize;
    public final List<Item> items = new ArrayList<>();
    public final List<String> nested = new ArrayList<>();        // 嵌套容器记录
    public final List<Ref> externalRefs = new ArrayList<>();     // 外部引用（PMX/OBJ/GLTF）
    public final Map<String, Integer> counts = new LinkedHashMap<>();
    public final List<String> warnings = new ArrayList<>();

    public void bump(String cat) {
        counts.merge(cat, 1, Integer::sum);
    }

    /** 手写 JSON（带转义），结构稳定、字段有序 */
    public String toJson() {
        StringBuilder sb = new StringBuilder(1 << 16);
        sb.append("{\n");
        sb.append("  \"source\": {\"path\": ").append(J(sourcePath))
          .append(", \"detectedType\": ").append(J(detectedType))
          .append(", \"category\": ").append(J(containerCat))
          .append(", \"size\": ").append(sourceSize).append("},\n");
        sb.append("  \"counts\": {");
        boolean first = true;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            sb.append(J(e.getKey())).append(": ").append(e.getValue());
        }
        sb.append("},\n  \"items\": [");
        first = true;
        for (Item it : items) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\n    {\"category\": ").append(J(it.category))
              .append(", \"format\": ").append(J(it.format))
              .append(", \"sourcePath\": ").append(J(it.sourcePath))
              .append(", \"outPath\": ").append(it.outPath == null ? "null" : J(it.outPath))
              .append(", \"size\": ").append(it.size).append("}");
        }
        sb.append("\n  ],\n");
        sb.append("  \"nested\": [");
        first = true;
        for (String s : nested) { if (!first) sb.append(", "); first = false; sb.append(J(s)); }
        sb.append("],\n  \"externalRefs\": [");
        first = true;
        for (Ref r : externalRefs) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\n    {\"ref\": ").append(J(r.ref))
              .append(", \"found\": ").append(r.found)
              .append(", \"copiedTo\": ").append(r.copiedTo == null ? "null" : J(r.copiedTo)).append("}");
        }
        sb.append("\n  ],\n  \"warnings\": [");
        first = true;
        for (String s : warnings) { if (!first) sb.append(", "); first = false; sb.append(J(s)); }
        sb.append("]\n}");
        return sb.toString();
    }

    private static String J(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 8);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                case '\t': sb.append("\\t");  break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
