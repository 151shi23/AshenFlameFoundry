package ue;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 魔数嗅探器：不信任扩展名，以文件头字节为准，扩展名做兜底与细分。
 * 返回分类（决定导出子目录）+ 格式名（写入 manifest）。
 */
public final class MagicSniffer {

    /** 资源大类 = 导出子目录名 */
    public enum Cat {
        IMAGE, AUDIO, VIDEO, MODEL, FONT, ARCHIVE, DATA, APP_META, OTHER
    }

    public static final class Det {
        public final Cat cat;
        public final String fmt;
        public Det(Cat cat, String fmt) { this.cat = cat; this.fmt = fmt; }
        public String toString() { return cat + "/" + fmt; }
    }

    private MagicSniffer() {}

    /** h: 文件头（建议 ≥ 32 字节），name: 原始文件名（扩展名兜底） */
    public static Det detect(byte[] h, int n, String name) {
        String ext = extOf(name);

        // ---- 强魔数优先 ----
        if (n >= 8 && b(h, 0) == 0x89 && b(h, 1) == 'P' && b(h, 2) == 'N' && b(h, 3) == 'G')
            return new Det(Cat.IMAGE, "png");
        if (n >= 3 && b(h, 0) == 0xFF && b(h, 1) == 0xD8 && b(h, 2) == 0xFF)
            return new Det(Cat.IMAGE, "jpeg");
        if (n >= 6 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8')
            return new Det(Cat.IMAGE, "gif");
        if (n >= 2 && b(h, 0) == 'B' && b(h, 1) == 'M') return new Det(Cat.IMAGE, "bmp");
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P')
            return new Det(Cat.IMAGE, "webp");
        if (n >= 4 && b(h, 0) == 0 && b(h, 1) == 0 && b(h, 2) == 1 && b(h, 3) == 0)
            return new Det(Cat.IMAGE, "ico");
        if (n >= 4 && ((b(h, 0) == 'I' && b(h, 1) == 'I' && b(h, 2) == 42)
                    || (b(h, 0) == 'M' && b(h, 1) == 'M' && b(h, 2) == 42)))
            return new Det(Cat.IMAGE, "tiff");
        if (n >= 4 && b(h, 0) == '8' && b(h, 1) == 'B' && b(h, 2) == 'P' && b(h, 3) == 'S')
            return new Det(Cat.IMAGE, "psd");
        if (ext.equals("tga")) return new Det(Cat.IMAGE, "tga");

        // 音频
        if (n >= 4 && h[0] == 'O' && h[1] == 'g' && h[2] == 'g' && h[3] == 'S')
            return new Det(Cat.AUDIO, "ogg");
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'A' && h[10] == 'V' && h[11] == 'E')
            return new Det(Cat.AUDIO, "wav");
        if (n >= 4 && h[0] == 'f' && h[1] == 'L' && h[2] == 'a' && h[3] == 'C')
            return new Det(Cat.AUDIO, "flac");
        if (n >= 3 && h[0] == 'I' && h[1] == 'D' && h[2] == '3')
            return new Det(Cat.AUDIO, "mp3");
        if (n >= 2 && b(h, 0) == 0xFF && (b(h, 1) & 0xE0) == 0xE0)
            return new Det(Cat.AUDIO, "mp3");

        // 视频
        if (n >= 12 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p') {
            String brand = new String(h, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).trim();
            if (brand.startsWith("M4A")) return new Det(Cat.AUDIO, "m4a");
            if (brand.startsWith("M4V")) return new Det(Cat.VIDEO, "mp4");
            return new Det(Cat.VIDEO, "mp4/" + brand.toLowerCase(Locale.ROOT));
        }
        if (n >= 4 && b(h, 0) == 0x1A && b(h, 1) == 0x45 && b(h, 2) == 0xDF && b(h, 3) == 0xA3)
            return new Det(Cat.VIDEO, "webm/mkv");
        if (n >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'A' && h[9] == 'V' && h[10] == 'I' && h[11] == ' ')
            return new Det(Cat.VIDEO, "avi");

        // 容器（zip 家族细分靠扩展名）
        if (n >= 4 && b(h, 0) == 'P' && b(h, 1) == 'K' && (b(h, 2) == 3 || b(h, 2) == 5 || b(h, 2) == 7))
            return zipFamily(ext);
        if (n >= 6 && h[0] == '7' && h[1] == 'z' && b(h, 2) == 0xBC && b(h, 3) == 0xAF
                && b(h, 4) == 0x27 && b(h, 5) == 0x1C)
            return new Det(Cat.ARCHIVE, "7z");
        if (n >= 4 && h[0] == 'R' && h[1] == 'a' && h[2] == 'r' && h[3] == '!')
            return new Det(Cat.ARCHIVE, "rar");
        if (n >= 2 && b(h, 0) == 0x1F && b(h, 1) == 0x8B)
            return new Det(Cat.ARCHIVE, "gzip");
        if (n >= 3 && h[0] == 'B' && h[1] == 'Z' && h[2] == 'h')
            return new Det(Cat.ARCHIVE, "bzip2");
        if (n >= 6 && b(h, 0) == 0xFD && h[1] == '7' && h[2] == 'z' && h[3] == 'X' && h[4] == 'Z' && b(h, 5) == 0x00)
            return new Det(Cat.ARCHIVE, "xz");

        // 模型（强魔数）
        if (n >= 4 && h[0] == 'g' && h[1] == 'l' && h[2] == 'T' && h[3] == 'F')
            return new Det(Cat.MODEL, "glb");
        if (n >= 4 && h[0] == 'P' && h[1] == 'M' && h[2] == 'X' && h[3] == ' ')
            return new Det(Cat.MODEL, "pmx");
        if (n >= 4 && h[0] == 'P' && h[1] == 'M' && h[2] == 'D' && b(h, 3) == 0)
            return new Det(Cat.MODEL, "pmd");
        if (n >= 20 && new String(h, 0, 20, java.nio.charset.StandardCharsets.US_ASCII).startsWith("Kaydara FBX Binary"))
            return new Det(Cat.MODEL, "fbx");

        // 字体
        if (n >= 4 && b(h, 0) == 0 && b(h, 1) == 1 && b(h, 2) == 0 && b(h, 3) == 0)
            return new Det(Cat.FONT, "ttf");
        if (n >= 4 && h[0] == 'O' && h[1] == 'T' && h[2] == 'T' && h[3] == 'O')
            return new Det(Cat.FONT, "otf");
        if (n >= 4 && h[0] == 'w' && h[1] == 'O' && h[2] == 'F' && h[3] == 'F')
            return new Det(Cat.FONT, "woff");
        if (n >= 4 && h[0] == 'w' && h[1] == 'O' && h[2] == 'F' && h[3] == '2')
            return new Det(Cat.FONT, "woff2");

        // 文本类深检（模型 json / 普通 json / data）
        if (looksLikeJson(h, n)) {
            String head = new String(h, 0, Math.min(n, 8192), StandardCharsets.UTF_8);
            if (head.contains("\"asset\"") && (head.contains("glTF") || head.contains("\"scenes\"")))
                return new Det(Cat.MODEL, "gltf");
            if (head.contains("\"format_version\"") && head.contains("\"elements\""))
                return new Det(Cat.MODEL, "bbmodel");
            if (head.contains("minecraft:geometry") || head.contains("\"animations\""))
                return new Det(Cat.MODEL, "bedrock-anim/geo");
            if (head.contains("\"textures\"") || head.contains("\"elements\"")
                    || head.contains("\"display\"") || head.contains("\"parent\""))
                return new Det(Cat.MODEL, "mc-model-json");
            return new Det(Cat.DATA, "json");
        }
        if (n >= 4 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F')
            return new Det(Cat.DATA, "pdf");
        if (n >= 4 && b(h, 0) == 'D' && b(h, 1) == 'E' && b(h, 2) == 'X')
            return new Det(Cat.APP_META, "dex");

        // 扩展名兜底（魔数未命中时）
        return byExt(ext);
    }

    private static Det zipFamily(String ext) {
        switch (ext) {
            case "apk":
            case "jar":
            case "mcpack":
            case "mcaddon":
            case "mcworld":
            case "mctemplate":
            case "litemod":
            case "obb":
            case "ipa":
            case "vsix":
            case "docx":
            case "xlsx":
            case "pptx":
                return new Det(Cat.ARCHIVE, ext);
            default:
                return new Det(Cat.ARCHIVE, "zip");
        }
    }

    private static boolean looksLikeJson(byte[] h, int n) {
        int i = 0;
        while (i + 2 < n && b(h, i) == 0xEF && b(h, i + 1) == 0xBB && b(h, i + 2) == 0xBF) i += 3; // BOM
        while (i < n && (h[i] == ' ' || h[i] == '\t' || h[i] == '\r' || h[i] == '\n')) i++;
        return i < n && (h[i] == '{' || h[i] == '[');
    }

    private static Det byExt(String e) {
        switch (e) {
            case "png": case "jpg": case "jpeg": case "gif": case "bmp": case "webp":
            case "ico": case "tga": case "tiff": case "tif": case "psd":
                return new Det(Cat.IMAGE, e);
            case "ogg": case "oga": case "wav": case "mp3": case "flac": case "m4a":
            case "aac": case "opus":
                return new Det(Cat.AUDIO, e);
            case "mp4": case "webm": case "mkv": case "avi": case "mov": case "flv": case "ts":
                return new Det(Cat.VIDEO, e);
            case "gltf": case "glb": case "vrm": case "obj": case "fbx": case "pmx":
            case "pmd": case "bbmodel": case "dae": case "blend": case "usdz": case "3ds":
            case "mcstructure": case "schematic": case "schem":
                return new Det(Cat.MODEL, e);
            case "ttf": case "otf": case "woff": case "woff2":
                return new Det(Cat.FONT, e);
            case "zip": case "apk": case "jar": case "mcpack": case "mcaddon": case "mcworld":
                return new Det(Cat.ARCHIVE, e);
            case "json": case "txt": case "xml": case "yml": case "yaml": case "toml":
            case "ini": case "csv": case "html": case "js": case "css": case "java":
            case "kt": case "py": case "sh": case "md": case "lang": case "mcmeta":
                return new Det(Cat.DATA, e);
            case "dex": case "arsc":
                return new Det(Cat.APP_META, e);
            default:
                return new Det(Cat.OTHER, e.isEmpty() ? "unknown" : e);
        }
    }

    private static String extOf(String name) {
        if (name == null) return "";
        int p = name.lastIndexOf('.');
        if (p < 0 || p == name.length() - 1) return "";
        return name.substring(p + 1).toLowerCase(Locale.ROOT);
    }

    private static int b(byte[] h, int i) { return h[i] & 0xFF; }
}
