import brut.androlib.src.SmaliBuilder;
import brut.androlib.src.SmaliDecoder;
import brut.directory.ExtFile;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * 游戏 dex 去重：剔除 game dex 里与宿主 classes1~12 重名的类。
 *
 * <p>原理：ART 按 dexElements 顺序查找类，classes1~12 在前，游戏 dex（classes13~16）
 * 里重名的类永远不会被加载，属于死代码。而且这些重名副本还引入了第二套 XAL /
 * okhttp 实现（游戏未 R8 版 vs 宿主原版 R8 版），当 native 按名字查方法时会命中
 * 不一致的签名。删掉它们不影响任何运行时行为，只保留 9680 个游戏独有类。
 *
 * <p>用法：DexDedup <host-classes.txt> <game-dex-dir> <out-dir>
 *   host-classes.txt 每行一个宿主已定义的类描述符（L...;），由 dexdump 提取。
 */
public final class DexDedup {

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("usage: DexDedup <host-classes.txt> <game-dex-dir> <out-dir>");
            System.exit(2);
        }
        Path hostList = Paths.get(args[0]);
        Path gameDir = Paths.get(args[1]);
        Path outDir = Paths.get(args[2]);
        Files.createDirectories(outDir);

        Set<String> hostClasses = new HashSet<>();
        for (String line : Files.readAllLines(hostList, StandardCharsets.UTF_8)) {
            String s = line.trim();
            if (!s.isEmpty()) hostClasses.add(s);
        }
        System.out.println("host classes: " + hostClasses.size());

        List<Path> gameDexes = new ArrayList<>();
        try (Stream<Path> s = Files.list(gameDir)) {
            for (Path p : (Iterable<Path>) s.filter(
                    x -> x.getFileName().toString().startsWith("g_classes")
                            && x.getFileName().toString().endsWith(".dex"))::iterator) {
                gameDexes.add(p);
            }
        }
        Collections.sort(gameDexes);

        int totalRemoved = 0;
        for (Path dex : gameDexes) {
            Path work = outDir.resolve("work_" + dex.getFileName().toString().replace(".dex", ""));
            if (Files.exists(work)) deleteRecursively(work);
            Files.createDirectories(work);

            SmaliDecoder.decode(dex.toFile(), work.toFile(), null, false, 29);

            List<Path> removed = new ArrayList<>();
            try (Stream<Path> s = Files.walk(work)) {
                List<Path> smalis = new ArrayList<>();
                s.filter(x -> x.getFileName().toString().endsWith(".smali")).forEach(smalis::add);
                for (Path smali : smalis) {
                    String rel = work.relativize(smali).toString().replace(File.separatorChar, '/');
                    String cls = "L" + rel.substring(0, rel.length() - ".smali".length()) + ";";
                    if (hostClasses.contains(cls)) {
                        removed.add(smali);
                    }
                }
            }
            for (Path p : removed) Files.delete(p);

            File outDex = outDir.resolve(dex.getFileName().toString()).toFile();
            ExtFile ext = new ExtFile(work.toFile());
            try {
                SmaliBuilder.build(ext, outDex, 29);
            } finally {
                ext.close();
            }
            totalRemoved += removed.size();
            System.out.println(dex.getFileName() + ": removed " + removed.size()
                    + " -> " + outDex.length() + " bytes");
        }
        System.out.println("total removed: " + totalRemoved);
    }

    private static void deleteRecursively(Path dir) throws Exception {
        try (Stream<Path> s = Files.walk(dir)) {
            List<Path> all = new ArrayList<>();
            s.forEach(all::add);
            Collections.reverse(all);
            for (Path p : all) Files.deleteIfExists(p);
        }
    }
}
