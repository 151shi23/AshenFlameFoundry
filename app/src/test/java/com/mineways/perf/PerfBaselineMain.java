package com.mineways.perf;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 无设备环境下的基准自检入口。
 *
 * <p>直接 {@code javac} 编译 {@code PerfProbe/PerfReport/PerfBaselineMain} 就能跑，
 * 不需要 Gradle、不需要 Android SDK、不需要 adb。它证明两件事：
 * <ul>
 *   <li>打点工具本身可用（计时、计数、JSON、三列表）；</li>
 *   <li>「基线 → 复测 → 差值」的报表链路能产出可粘贴的 Markdown。</li>
 * </ul>
 *
 * <p><b>注意</b>：这里跑的是合成负载，只用于验证工具，不代表任何真实功能基线。
 * 真实基线必须由 {@code tools/perf/collect_adb.ps1} 在设备上采集，或由各功能
 * 自己的基准（mocap/pixelart/p3d/landscape）在 ASCII 沙箱里跑出来。
 */
public final class PerfBaselineMain {

    private PerfBaselineMain() {
    }

    public static void main(String[] args) throws Exception {
        PerfProbe.setEnabled(true);
        PerfProbe.reset();

        // 合成负载：模拟「一批像素处理 + 一次模型写出」
        for (int round = 0; round < 30; round++) {
            PerfProbe.begin("synthetic.pixelPass");
            long acc = 0;
            for (int i = 0; i < 200_000; i++) {
                acc += (i * 31L) ^ (acc >>> 3);
            }
            PerfProbe.end("synthetic.pixelPass");
            PerfProbe.count("synthetic.pixels", 200_000);
            if (acc == 42) {
                System.out.print("");
            }
        }

        for (int round = 0; round < 10; round++) {
            PerfProbe.begin("synthetic.encode");
            Thread.sleep(2);
            PerfProbe.end("synthetic.encode");
        }

        Map<String, Double> baseline = new LinkedHashMap<>();
        baseline.put("synthetic.encode", 2.0);

        System.out.println("== PerfProbe self-check ==");
        System.out.println(PerfProbe.summaryLine());
        System.out.println();
        System.out.println(PerfProbe.snapshotJson());
        System.out.println();
        System.out.println(PerfReport.markdown(
                "合成负载（仅验证工具，不是产品基线）",
                baseline,
                "数据由 PerfBaselineMain 生成；真实基线请用 collect_adb.ps1 或各功能基准。"));
    }
}
