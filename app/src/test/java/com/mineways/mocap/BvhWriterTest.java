package com.mineways.mocap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** BVH 结构/通道数/旋转顺序的回归测试。 */
public class BvhWriterTest {

    @Test
    public void writesMinecraftSixBoneHierarchyAndChannels() throws Exception {
        Map<String, List<KeyframeDecimator.Sample>> rot = new LinkedHashMap<>();
        rot.put("body", samples(new double[]{1, 2, 3}));
        rot.put("head", samples(new double[]{4, 5, 6}));
        rot.put("leftArm", samples(new double[]{7, 8, 9}));
        rot.put("rightArm", samples(new double[]{10, 11, 12}));
        rot.put("leftLeg", samples(new double[]{13, 14, 15}));
        rot.put("rightLeg", samples(new double[]{16, 17, 18}));
        Map<String, List<KeyframeDecimator.Sample>> pos = new LinkedHashMap<>();
        pos.put("body", samples(new double[]{0, 2, 0}));

        File f = File.createTempFile("mineways-bvh-", ".bvh");
        try {
            BvhWriter.write(f, rot, pos, 1.0);
            List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            String all = String.join("\n", lines);
            assertTrue(all.startsWith("HIERARCHY\nROOT body\n"));
            assertTrue(all.contains("CHANNELS 6 Xposition Yposition Zposition Zrotation Yrotation Xrotation"));
            assertEquals(5, count(all, "JOINT "));
            assertEquals(5, count(all, "End Site"));
            assertTrue(all.contains("Frames: 31"));
            assertTrue(all.contains("Frame Time: 0.033333"));
            assertFalse(all.contains("NaN"));
            assertFalse(all.contains("Infinity"));

            int idx = lines.indexOf("MOTION");
            assertTrue(idx > 0);
            String first = lines.get(idx + 3);
            String[] v = first.trim().split("\\s+");
            // body 6 + 5 根子骨 × 3
            assertEquals(21, v.length);
            assertEquals(0.0, Double.parseDouble(v[0]), 1e-6);
            assertEquals(1.625, Double.parseDouble(v[1]), 1e-6); // 24px*0.0625 + 2px*0.0625
            assertEquals(0.0, Double.parseDouble(v[2]), 1e-6);
            // 内部 x/y/z = 1/2/3 → 通道 Z/Y/X = 3/2/1
            assertEquals(3.0, Double.parseDouble(v[3]), 1e-6);
            assertEquals(2.0, Double.parseDouble(v[4]), 1e-6);
            assertEquals(1.0, Double.parseDouble(v[5]), 1e-6);
            // head：4/5/6 → 6/5/4
            assertEquals(6.0, Double.parseDouble(v[6]), 1e-6);
            assertEquals(5.0, Double.parseDouble(v[7]), 1e-6);
            assertEquals(4.0, Double.parseDouble(v[8]), 1e-6);
        } finally {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static List<KeyframeDecimator.Sample> samples(double[] e) {
        List<KeyframeDecimator.Sample> l = new ArrayList<>();
        l.add(new KeyframeDecimator.Sample(0, e));
        l.add(new KeyframeDecimator.Sample(1, e));
        return l;
    }

    private static int count(String s, String needle) {
        int n = 0, i = 0;
        while ((i = s.indexOf(needle, i)) >= 0) {
            n++;
            i += needle.length();
        }
        return n;
    }
}
