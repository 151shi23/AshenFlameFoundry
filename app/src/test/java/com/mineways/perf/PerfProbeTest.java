package com.mineways.perf;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

/**
 * 打点工具自身的正确性测试。
 *
 * <p>测量工具算错了比不测更糟：后面所有「提升 xx%」的结论都建立在它上面，
 * 所以 p50/p95、嵌套配对、关闭零记录、JSON 形状都必须有断言。
 */
public class PerfProbeTest {

    @Before
    public void setUp() {
        PerfProbe.reset();
        PerfProbe.setEnabled(true);
    }

    @After
    public void tearDown() {
        PerfProbe.setEnabled(false);
        PerfProbe.reset();
    }

    @Test
    public void recordsTimingSamples() {
        for (int i = 0; i < 20; i++) {
            PerfProbe.begin("unit.work");
            PerfProbe.end("unit.work");
        }
        List<PerfProbe.Snapshot> list = PerfProbe.snapshot();
        assertEquals(1, list.size());
        PerfProbe.Snapshot s = list.get(0);
        assertEquals("unit.work", s.key);
        assertEquals(20, s.n);
        assertTrue("p95 必须非负", s.p95Ms >= 0);
        assertTrue("max 不应小于 p95", s.maxMs >= s.p95Ms);
    }

    @Test
    public void disabledRecordsNothing() {
        PerfProbe.setEnabled(false);
        PerfProbe.begin("off");
        PerfProbe.end("off");
        PerfProbe.count("off.count", 5);
        assertTrue(PerfProbe.snapshot().isEmpty());
        assertEquals(0L, PerfProbe.counter("off.count"));
    }

    @Test
    public void nestedSameKeyPairsInnermost() {
        PerfProbe.begin("nest");
        PerfProbe.begin("nest");
        PerfProbe.end("nest");
        PerfProbe.end("nest");
        PerfProbe.Snapshot s = PerfProbe.snapshot().get(0);
        assertEquals(2, s.n);
    }

    @Test
    public void unpairedEndIsIgnored() {
        PerfProbe.end("never-begun");
        assertTrue(PerfProbe.snapshot().isEmpty());
    }

    @Test
    public void interleavedKeysDoNotLeak() {
        PerfProbe.begin("a");
        PerfProbe.begin("b");
        PerfProbe.end("a");
        PerfProbe.end("b");
        List<PerfProbe.Snapshot> list = PerfProbe.snapshot();
        assertEquals(2, list.size());
        assertEquals(1, list.get(0).n);
        assertEquals(1, list.get(1).n);
    }

    @Test
    public void countersAccumulate() {
        PerfProbe.count("blocks", 10);
        PerfProbe.count("blocks", 32);
        assertEquals(42L, PerfProbe.counter("blocks"));
        assertEquals(Long.valueOf(42L), PerfProbe.counters().get("blocks"));
    }

    @Test
    public void jsonContainsTimingsAndCounters() {
        PerfProbe.begin("json.work");
        PerfProbe.end("json.work");
        PerfProbe.count("json.pixels", 100);
        String json = PerfProbe.snapshotJson();
        assertTrue(json.contains("\"timings\""));
        assertTrue(json.contains("\"json.work\""));
        assertTrue(json.contains("\"p95Ms\""));
        assertTrue(json.contains("\"json.pixels\":100"));
    }

    @Test
    public void reportMarksMissingBaselineInsteadOfZero() {
        PerfProbe.begin("report.work");
        PerfProbe.end("report.work");
        String md = PerfReport.markdown("测试", null, null);
        assertNotNull(md);
        assertTrue("没有基线时必须显式写出来", md.contains("无基线"));
        assertFalse("不能把未测写成 0.000", md.contains("| 0.000 |"));
    }
}
