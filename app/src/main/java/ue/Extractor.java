package ue;

import ue.container.BbmodelContainer;
import ue.container.FbxScan;
import ue.container.GltfContainer;
import ue.container.ObjRefs;
import ue.container.PmxRefs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * 通用资源一键提取器 —— 纯 Java 8 零依赖，可直接嵌入安卓工程（API 26+）。
 *
 * 用法：
 *   java ue.Extractor <文件或目录> [-o 输出根目录] [--max-depth N]
 *
 * 单文件 API：Extractor.extract(Path input, Opt opt)
 */
public final class Extractor {

    public static final class Opt {
        public Path outRoot = Paths.get("extracted");
        public int maxDepth = 1;          // 嵌套容器递归层数
        public int maxEntries = 120_000;  // 单容器最多记录的条目数；<=0 用内置上限
        public long maxDataBytes = 64L * 1024 * 1024; // data 类文件单条落盘上限；<=0 用内置上限
        public boolean quiet = false;
        /** 选择性导出：null = 全部。元素为条目 id（zip 内路径 / @layer:N / @image:N / @ref:N / @self） */
        public java.util.Set<String> select = null;
    }

    /** 扫描清单条目 */
    public static final class ScanItem {
        public String id;          // export/preview 用的选择 id
        public String category;    // images/audio/video/models/fonts/data/textures/psd_layers/refs/other
        public String format;
        public long size;
        public String preview;     // none | info | image | skin3d | psd
        public boolean skin;
        public String skinModel;
        public boolean available;  // 外部引用型：文件是否存在
        public String display;     // 展示名
    }

    public static final class ScanResult {
        public String source;
        public String detectedType;
        public String category;
        public long sourceSize;
        public List<ScanItem> items = new ArrayList<>();
        public List<String> warnings = new ArrayList<>();
        public List<String> nested = new ArrayList<>();
    }

    private Extractor() {}

    private static final String ZIP_RE = "apk|jar|zip|mcpack|mcaddon|mcworld|litemod|obb|ipa|docx|xlsx|pptx|vsix|whl|nupkg|crx|epub";

    /** Android 的 {@code InputStream.readAllBytes()} 需要 API 33，这里自己读，兼容 minSdk 26。 */
    private static byte[] readAll(java.io.InputStream is) throws java.io.IOException {
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[64 * 1024];
        int n;
        while ((n = is.read(buf)) > 0) b.write(buf, 0, n);
        return b.toByteArray();
    }

    // ---------------- 三段式 API：scan → preview → export ----------------

    /** 第一段：扫描清单（不落盘）。items 带 id / 分类 / 预览能力 / 皮肤标记。 */
    public static ScanResult scan(Path input, Opt opt) throws Exception {
        ScanResult res = new ScanResult();
        res.source = input.toString();
        byte[] head = new byte[8192];
        int hn;
        long size = Files.size(input);
        res.sourceSize = size;
        try (java.io.InputStream is = Files.newInputStream(input)) {
            hn = ZipContainer.readHead(is, head);
        }
        MagicSniffer.Det det = MagicSniffer.detect(head, hn, input.getFileName().toString());
        res.detectedType = det.fmt;
        res.category = ZipContainer.dirName(det.cat);
        opt = opt == null ? new Opt() : opt;

        String fmt = det.fmt;
        if (fmt.matches(ZIP_RE)) {
            ZipContainer.scanZip(input, res, opt, 0);
        } else if ("psd".equals(fmt)) {
            PsdContainer.Parsed psd = PsdContainer.parse(Files.readAllBytes(input));
            res.warnings.addAll(psd.warnings);
            if (psd.composite != null) {
                ScanItem it = new ScanItem();
                it.id = "@composite"; it.category = "psd_layers"; it.format = "composite";
                it.size = (long) psd.composite.rgba.length; it.preview = "psd";
                it.display = "(合成图 " + psd.width + "×" + psd.height + ")";
                res.items.add(it);
            }
            for (int i = 0; i < psd.layers.size(); i++) {
                PsdContainer.PsdLayer l = psd.layers.get(i);
                ScanItem it = new ScanItem();
                it.id = "@layer:" + i; it.category = "psd_layers"; it.format = "layer";
                it.size = (long) l.rgba.length; it.preview = "psd";
                it.display = "图层: " + l.name + " (" + l.w + "×" + l.h + ")";
                res.items.add(it);
            }
        } else if ("glb".equals(fmt) || "gltf".equals(fmt)) {
            for (String[] e : GltfContainer.scanImages(input)) {
                ScanItem it = new ScanItem();
                it.id = "@image:" + e[0]; it.category = "images"; it.format = "glTF image";
                it.preview = "image"; it.display = "images[" + e[0] + "] " + e[1];
                res.items.add(it);
            }
        } else if ("bbmodel".equals(fmt)) {
            for (String[] e : BbmodelContainer.scanTextures(input)) {
                ScanItem it = new ScanItem();
                it.id = "@tex:" + e[0]; it.category = "textures"; it.format = "bbmodel texture";
                it.preview = "image"; it.display = "textures[" + e[0] + "] " + e[1];
                res.items.add(it);
            }
        } else if ("pmx".equals(fmt) || "pmd".equals(fmt)) {
            List<String> refs = PmxRefs.listTextureRefs(input);
            for (int i = 0; i < refs.size(); i++) {
                ScanItem it = new ScanItem();
                it.id = "@ref:" + i; it.category = "refs"; it.format = "texture ref";
                it.display = refs.get(i);
                java.nio.file.Path f = input.toAbsolutePath().getParent()
                        .resolve(refs.get(i).replace('\\', '/')).normalize();
                it.available = Files.exists(f);
                it.preview = it.available ? "image" : "none";
                res.items.add(it);
            }
        } else if ("obj".equals(fmt)) {
            List<String> refs = ObjRefs.listTextureRefs(input);
            for (int i = 0; i < refs.size(); i++) {
                ScanItem it = new ScanItem();
                it.id = "@ref:" + i; it.category = "refs"; it.format = "texture ref";
                it.display = refs.get(i);
                java.nio.file.Path f = input.toAbsolutePath().getParent().resolve(refs.get(i)).normalize();
                it.available = Files.exists(f);
                it.preview = it.available ? "image" : "none";
                res.items.add(it);
            }
        } else {
            // 单文件素材
            ScanItem it = new ScanItem();
            it.id = "@self"; it.category = ZipContainer.dirName(det.cat); it.format = det.fmt;
            it.size = size; it.display = input.getFileName().toString();
            switch (det.cat) {
                case IMAGE:
                    try {
                        if ("png".equals(det.fmt)) {
                            ue.PngReader.Image img = ue.PngReader.decodeBytes(Files.readAllBytes(input));
                            if (SkinDetector.isSkin(img.w, img.h, img.rgba)) {
                                it.skin = true;
                                it.skinModel = SkinDetector.detectModel(img.w, img.h, img.rgba);
                                it.preview = "skin3d";
                            } else it.preview = "image";
                        } else it.preview = "image";
                    } catch (Exception e) { it.preview = "image"; }
                    break;
                case AUDIO: case VIDEO: it.preview = "info"; break;
                default: it.preview = "none";
            }
            res.items.add(it);
        }
        return res;
    }

    /** 第二段：预览（不落盘，返回可直接喂 UI 的数据） */
    public static PreviewService.Out preview(Path input, String id, Opt opt) throws Exception {
        byte[] head = new byte[8192];
        int hn;
        try (java.io.InputStream is = Files.newInputStream(input)) {
            hn = ZipContainer.readHead(is, head);
        }
        MagicSniffer.Det det = MagicSniffer.detect(head, hn, input.getFileName().toString());
        String fmt = det.fmt;

        byte[] bytes = null;
        if (fmt.matches(ZIP_RE)) {
            try (java.util.zip.ZipFile zf = new java.util.zip.ZipFile(input.toFile())) {
                java.util.zip.ZipEntry e = zf.getEntry(id);
                if (e == null) throw new IllegalArgumentException("条目不存在: " + id);
                try (java.io.InputStream is = zf.getInputStream(e)) {
                    bytes = readAll(is);
                }
            }
        } else if ("psd".equals(fmt)) {
            PsdContainer.Parsed psd = PsdContainer.parse(Files.readAllBytes(input));
            PreviewService.Out o = new PreviewService.Out();
            o.kind = "psd-layer";
            o.info.put("来源", input.getFileName().toString());
            PsdContainer.PsdLayer l = "@composite".equals(id) ? psd.composite
                    : id.startsWith("@layer:") ? psd.layers.get(Integer.parseInt(id.substring(7))) : null;
            if (l == null) throw new IllegalArgumentException("PSD 图层 id 无效: " + id);
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            PngWriter.write(b, l.w, l.h, l.rgba);
            o.png = b.toByteArray();
            o.w = l.w; o.h = l.h;
            o.info.put("图层", l.name);
            o.info.put("尺寸", l.w + "×" + l.h);
            return o;
        } else if ("glb".equals(fmt) || "gltf".equals(fmt)) {
            bytes = GltfContainer.getImageBytes(input, Integer.parseInt(id.substring("@image:".length())));
        } else if ("bbmodel".equals(fmt)) {
            bytes = BbmodelContainer.getTextureBytes(input, Integer.parseInt(id.substring("@tex:".length())));
        } else if ("pmx".equals(fmt) || "pmd".equals(fmt)) {
            List<String> refs = PmxRefs.listTextureRefs(input);
            int idx = Integer.parseInt(id.substring("@ref:".length()));
            java.nio.file.Path f = input.toAbsolutePath().getParent()
                    .resolve(refs.get(idx).replace('\\', '/')).normalize();
            bytes = Files.exists(f) ? Files.readAllBytes(f) : null;
            if (bytes == null) throw new IllegalArgumentException("引用文件不存在: " + refs.get(idx));
        } else if ("obj".equals(fmt)) {
            List<String> refs = ObjRefs.listTextureRefs(input);
            java.nio.file.Path f = input.toAbsolutePath().getParent().resolve(refs.get(Integer.parseInt(id.substring(5)))).normalize();
            bytes = Files.exists(f) ? Files.readAllBytes(f) : null;
            if (bytes == null) throw new IllegalArgumentException("引用文件不存在: " + refs.get(Integer.parseInt(id.substring(5))));
        } else {
            bytes = Files.readAllBytes(input);
        }
        if (bytes == null) throw new IllegalArgumentException("无法读取预览数据: " + id);

        // 字节二次嗅探分派
        MagicSniffer.Det d2 = MagicSniffer.detect(bytes, Math.min(bytes.length, 64), id);
        switch (d2.cat) {
            case AUDIO: return PreviewService.audio(bytes, d2.fmt);
            case VIDEO: return PreviewService.video(bytes, d2.fmt);
            case IMAGE: return PreviewService.image(bytes, d2.fmt);
            default:
                PreviewService.Out o = new PreviewService.Out();
                o.kind = "model";
                o.info.put("格式", d2.fmt);
                o.info.put("大小", bytes.length + " B");
                return o;
        }
    }

    /** 第三段：按 id 选择性导出 */
    public static Path export(Path input, List<String> ids, Opt opt) throws Exception {
        opt.select = new java.util.HashSet<>(ids);
        return extract(input, opt);
    }

    // ---------------- CLI ----------------
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                System.err.println("用法:");
                System.err.println("  扫描:     java ue.Extractor scan <文件> [--max-depth N]");
                System.err.println("  预览:     java ue.Extractor preview <文件> <条目id> [-o 目录]");
                System.err.println("  选择导出: java ue.Extractor export <文件> <id[,id2..]|all> [-o 目录]");
                System.err.println("  一键全导出: java ue.Extractor <文件或目录> [-o 目录]");
                System.exit(2);
            }
            Opt opt = new Opt();
            java.util.List<String> rest = new ArrayList<>();
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "-o": opt.outRoot = Paths.get(args[++i]); break;
                    case "--max-depth": opt.maxDepth = Integer.parseInt(args[++i]); break;
                    case "--quiet": opt.quiet = true; break;
                    default: rest.add(args[i]);
                }
            }

            String cmd = rest.isEmpty() ? "extract" : (rest.get(0).equals("scan") || rest.get(0).equals("preview")
                    || rest.get(0).equals("export") ? rest.get(0) : "extract");
            java.util.List<String> pos = cmd.equals("extract") ? rest : new ArrayList<>(rest.subList(1, rest.size()));

            if (cmd.equals("scan")) {
                Path input = Paths.get(pos.get(0));
                ScanResult r = scan(input, opt);
                System.out.println("来源: " + r.source + " | 类型: " + r.detectedType
                        + " | 大小: " + r.sourceSize + "B | 条目: " + r.items.size());
                for (ScanItem it : r.items) {
                    String tag = it.skin ? " [MC皮肤-" + it.skinModel + "]" : "";
                    String avail = ("refs".equals(it.category) && !it.available) ? " [缺失]" : "";
                    System.out.printf("  %-30s %-10s %-16s %10dB %s%s%s%n",
                            it.id, it.category, it.format, it.size, it.preview, tag, avail);
                }
                for (String w : r.warnings) System.out.println("  [警告] " + w);
                return;
            }
            if (cmd.equals("preview")) {
                Path input = Paths.get(pos.get(0));
                String id = pos.get(1);
                PreviewService.Out o = preview(input, id, opt);
                String safe = id.replaceAll("[^A-Za-z0-9@:_\\-.\\u4e00-\\u9fa5]", "_");
                java.util.List<Path> outs = new ArrayList<>();
                if (o.png != null) {
                    Path p1 = opt.outRoot.resolve(stripExt(input.getFileName().toString()) + "_" + safe + ".png");
                    Files.createDirectories(p1.getParent());
                    Files.write(p1, o.png);
                    outs.add(p1);
                }
                if (o.png2 != null) {
                    Path p2 = opt.outRoot.resolve(stripExt(input.getFileName().toString()) + "_" + safe + "_4view.png");
                    Files.createDirectories(p2.getParent());
                    Files.write(p2, o.png2);
                    outs.add(p2);
                }
                System.out.println("预览类型: " + o.kind);
                for (Path p : outs) System.out.println("  预览图: " + p);
                if (outs.isEmpty()) System.out.println("  （无图像预览，仅元信息）");
                for (java.util.Map.Entry<String, String> e : o.info.entrySet())
                    System.out.println("  " + e.getKey() + ": " + e.getValue());
                return;
            }
            if (cmd.equals("export")) {
                Path input = Paths.get(pos.get(0));
                java.util.List<String> ids = new ArrayList<>();
                if (!"all".equals(pos.get(1))) {
                    for (String s : pos.get(1).split(",")) if (!s.trim().isEmpty()) ids.add(s.trim());
                } else {
                    for (ScanItem it : scan(input, opt).items) if (!it.id.startsWith("@") || it.available) ids.add(it.id);
                }
                Path out = export(input, ids, opt);
                System.out.println("[OK] " + ids.size() + " 项已导出 -> " + out);
                return;
            }

            // 兼容：一键全导出（原行为）
            Path input = Paths.get(rest.get(0));
            if (!Files.exists(input)) {
                System.err.println("输入不存在: " + input);
                System.exit(2);
            }
            List<Path> targets = new ArrayList<>();
            if (Files.isDirectory(input)) {
                try (Stream<Path> s = Files.walk(input)) {
                    s.filter(Files::isRegularFile).forEach(targets::add);
                }
            } else {
                targets.add(input);
            }
            for (Path t : targets) {
                try {
                    Path out = extract(t, opt);
                    System.out.println("[OK] " + t + " -> " + out);
                } catch (Exception e) {
                    System.out.println("[FAIL] " + t + " : " + e.getMessage());
                    if (!opt.quiet) {
                        StackTraceElement[] st = e.getStackTrace();
                        for (int i = 0; i < Math.min(4, st.length); i++) System.out.println("        at " + st[i]);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    // ---------------- 核心 API ----------------
    /** 一键提取：返回输出目录（extracted/<源名>/） */
    public static Path extract(Path input, Opt opt) throws Exception {
        byte[] head = new byte[8192];
        int hn;
        try (java.io.InputStream is = Files.newInputStream(input)) {
            hn = ZipContainer.readHead(is, head);
        }
        MagicSniffer.Det det = MagicSniffer.detect(head, hn, input.getFileName().toString());
        long size = Files.size(input);

        Path base = opt.outRoot.resolve(stripExt(input.getFileName().toString()));
        if (Files.exists(base)) {
            // 同名重跑：加后缀避免覆盖上次结果
            int seq = 2;
            while (Files.exists(base.resolveSibling(base.getFileName() + "_" + seq))) seq++;
            base = base.resolveSibling(base.getFileName() + "_" + seq);
        }
        Files.createDirectories(base);

        ExtractResult res = new ExtractResult();
        res.sourcePath = input.toString();
        res.detectedType = det.fmt;
        res.containerCat = det.cat.name();
        res.sourceSize = size;

        switch (det.cat) {
            case ARCHIVE:
                switch (det.fmt) {
                    case "apk": case "jar": case "zip": case "mcpack": case "mcaddon":
                    case "mcworld": case "mctemplate": case "litemod": case "obb":
                        ZipContainer.extract(input, res, base, opt, 0);
                        break;
                    default:
                        res.warnings.add("容器类型 " + det.fmt + " 暂不支持解包（支持 zip 家族）");
                }
                break;
            case IMAGE:
                if (det.fmt.equals("psd")) {
                    PsdContainer.extract(input, res, base, opt);
                } else {
                    // 单文件素材：识别 + 归档
                    Path target = base.resolve("images/" + input.getFileName());
                    Files.createDirectories(target.getParent());
                    Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    res.items.add(new ExtractResult.Item("images", det.fmt, input.getFileName().toString(),
                            "images/" + input.getFileName(), size));
                    res.bump("images");
                }
                break;
            case AUDIO: case VIDEO: case FONT:
                String sub = det.cat.name().toLowerCase(Locale.ROOT);
                Path target = base.resolve(sub + "/" + input.getFileName());
                Files.createDirectories(target.getParent());
                Files.copy(input, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                res.items.add(new ExtractResult.Item(sub, det.fmt, input.getFileName().toString(),
                        sub + "/" + input.getFileName(), size));
                res.bump(sub);
                break;
            case MODEL:
                switch (det.fmt) {
                    case "glb": case "gltf":
                        GltfContainer.extract(input, res, base, opt); break;
                    case "bbmodel":
                        BbmodelContainer.extract(input, res, base, opt); break;
                    case "pmx":
                        PmxRefs.extract(input, res, base, opt); break;
                    case "pmd":
                        res.warnings.add("PMD 暂只识别不解析（建议转 PMX）"); break;
                    case "fbx":
                        FbxScan.extract(input, res, base, opt); break;
                    default:
                        // obj / mc 模型 json / 其他：当模型素材归档
                        Path m = base.resolve("models/" + input.getFileName());
                        Files.createDirectories(m.getParent());
                        Files.copy(input, m, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                        res.items.add(new ExtractResult.Item("models", det.fmt, input.getFileName().toString(),
                                "models/" + input.getFileName(), size));
                        res.bump("models");
                }
                break;
            default:
                res.warnings.add("输入类型 " + det + " 不是可提取容器，未产出资源");
        }

        Files.write(base.resolve("manifest.json"), res.toJson().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!opt.quiet) {
            System.out.println("  类型: " + det + " | 大小: " + size + "B | 资源: " + res.items.size()
                    + " | 嵌套: " + res.nested.size() + " | 外部引用: " + res.externalRefs.size()
                    + " | 警告: " + res.warnings.size());
        }
        return base;
    }

    private static String stripExt(String name) {
        int p = name.lastIndexOf('.');
        return p <= 0 ? name : name.substring(0, p);
    }
}
