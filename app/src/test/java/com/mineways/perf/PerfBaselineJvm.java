package com.mineways.perf;

import com.mineways.mocap.SensorMocap;
import com.mineways.p3d.P3d2Bb;
import com.mineways.pixelart.PixelArtConverter;
import com.zeus.landscape.FloatImage;
import com.zeus.landscape.Pipeline;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 四个纯 Java 功能的 JVM 基准（无设备也能跑）。
 *
 * <p>为什么是这四个：动作捕捉、图片转模型、P3D 转换、风景增强的核心都<b>不依赖 Android</b>
 * （依赖 android.* 的只有 PixelArtAndroidIO / SensorCapture / MocapActivity / platform 包），
 * 所以它们的基线可以在桌面 JVM 上稳定复现，不必等真机。
 *
 * <p>输入全部是<b>合成数据</b>，目的是「同一份输入、改前改后同口径对比」，
 * 不是模拟真实照片。真实观感与精度由各功能自己的单测/夹具负责。
 *
 * <p>运行（ASCII 沙箱或本机均可，源码路径含中文时也支持）：
 * <pre>
 * javac -encoding UTF-8 -sourcepath neteasemc/app/src/main/java \
 *       -d out neteasemc/app/src/test/java/com/mineways/perf/PerfBaselineJvm.java
 * java -cp out com.mineways.perf.PerfBaselineJvm [sample-project.prisma]
 * </pre>
 */
public final class PerfBaselineJvm {

    private PerfBaselineJvm() {
    }

    public static void main(String[] args) throws Exception {
        PerfProbe.setEnabled(true);
        PerfProbe.reset();

        String fixture = args.length > 0
                ? args[0]
                : "neteasemc/app/src/test/resources/p3d/sample-project.prisma";
        Path fixturePath = Paths.get(fixture);

        warmUp();

        runMocap(10);
        runPixelArt(10);
        if (Files.isRegularFile(fixturePath)) {
            runP3d(fixturePath, 8);
        } else {
            System.out.println("跳过 P3D：找不到夹具 " + fixturePath.toAbsolutePath());
        }
        runLandscape(5);

        System.out.println("== JVM baseline (synthetic) ==");
        System.out.println(PerfProbe.summaryLine());
        System.out.println();
        System.out.println(PerfProbe.snapshotJson());
        System.out.println();
        System.out.println(PerfReport.markdown(
                "JVM 合成基准",
                null,
                "输入为合成数据；用于同口径前后对比，不代表真机耗时。"));
    }

    /** 预热：让 JIT 先编译，避免第一轮把均值拉高。结果不计入统计。 */
    private static void warmUp() {
        PerfProbe.setEnabled(false);
        try {
            runMocap(2);
            runPixelArt(2);
            runLandscape(1);
        } catch (Throwable ignored) {
        }
        PerfProbe.setEnabled(true);
        PerfProbe.reset();
    }

    // ---------------------------------------------------------------- 动作捕捉

    private static void runMocap(int rounds) {
        List<SensorMocap.Rv> rv = new ArrayList<>();
        List<SensorMocap.Gyro> gyro = new ArrayList<>();
        // 30 秒 @50Hz：绕 Y 轴 ±45° 摆动，并叠加一点高频抖动（更接近手持）
        for (int i = 0; i < 1500; i++) {
            double t = i * 20.0;
            double ang = Math.sin(i * 0.02) * 0.8 + Math.sin(i * 0.31) * 0.02;
            double w = Math.cos(ang / 2.0);
            double y = Math.sin(ang / 2.0);
            rv.add(new SensorMocap.Rv(t, w, 0, y, 0));
            gyro.add(new SensorMocap.Gyro(t, 0, Math.cos(i * 0.02) * 0.08, 0));
        }
        double[] q0 = SensorMocap.calibrate(rv.subList(0, 50));

        for (int i = 0; i < rounds; i++) {
            PerfProbe.begin("bench.mocap.build50hz");
            SensorMocap.Result r = SensorMocap.build(
                    SensorMocap.Limb.RIGHT_ARM, false, q0, rv, gyro, 0.5, 50);
            PerfProbe.end("bench.mocap.build50hz");
            PerfProbe.count("mocap.keyframes", r.curve.size());
            PerfProbe.count("mocap.gaps", r.gaps);
        }
    }

    // ---------------------------------------------------------------- 图片转模型

    private static void runPixelArt(int rounds) {
        int w = 128;
        int h = 128;
        int[][] px = new int[h][w];
        int bg = 0xFFFFFFFF;
        int fg = 0xFF2F6BFF;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                px[y][x] = bg;
            }
        }
        // 中间 40×40 的前景块，四角留纯色背景（detectBackground 的前提）
        for (int y = 44; y < 84; y++) {
            for (int x = 44; x < 84; x++) {
                px[y][x] = fg;
            }
        }

        for (int i = 0; i < rounds; i++) {
            PerfProbe.begin("bench.pixelart.convert");
            PixelArtConverter.ConvertResult r =
                    PixelArtConverter.convert(px, w, h, 4, 12, 0.5, "bench");
            PerfProbe.end("bench.pixelart.convert");
            PerfProbe.count("pixelart.cubes", r.cubes);
        }
    }

    // ---------------------------------------------------------------- P3D 转换

    private static void runP3d(Path fixture, int rounds) throws Exception {
        byte[] prisma = Files.readAllBytes(fixture);
        for (int i = 0; i < rounds; i++) {
            PerfProbe.begin("bench.p3d.toBb");
            P3d2Bb.Result r = P3d2Bb.convert(prisma, new P3d2Bb.Opts());
            PerfProbe.end("bench.p3d.toBb");
            PerfProbe.count("p3d.bbmodelBytes", r.bbmodel.length);
        }
    }

    // ---------------------------------------------------------------- 风景增强

    private static void runLandscape(int rounds) {
        int w = 128;
        int h = 96;
        FloatImage img = new FloatImage(w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = y * w + x;
                img.data[0][idx] = 0.25f + 0.5f * x / (float) w;
                img.data[1][idx] = 0.30f + 0.4f * y / (float) h;
                img.data[2][idx] = 0.20f + 0.3f * (x + y) / (float) (w + h);
            }
        }

        for (int i = 0; i < rounds; i++) {
            Pipeline p = new Pipeline();
            p.style = "vivid";
            PerfProbe.begin("bench.landscape.enhance128x96");
            Pipeline.Result r = p.enhance(img.copy());
            PerfProbe.end("bench.landscape.enhance128x96");
            PerfProbe.count("landscape.pixels", (long) r.output.width * r.output.height);
        }
    }
}
