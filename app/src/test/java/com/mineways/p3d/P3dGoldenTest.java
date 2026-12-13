package com.mineways.p3d;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/**
 * P3D 黄金样本对账。
 *
 * <p>与 {@link P3d2BbTest} 的分工：那个测试守着「字段语义」（组名、灯、clip 数），
 * 这个测试守着「产物不是空的」—— 元素数、组数、包围盒、以及两次转换的稳定性。
 * 后者本来是线上最容易翻车的一类：转换不抛异常，但 bbmodel 里什么都没有。
 */
public class P3dGoldenTest {

    private static byte[] PRISMA;

    @BeforeClass
    public static void load() throws Exception {
        InputStream in = P3dGoldenTest.class.getResourceAsStream("/p3d/sample-project.prisma");
        assertNotNull("夹具缺失", in);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        in.close();
        PRISMA = bos.toByteArray();
        assertTrue("夹具太小", PRISMA.length > 10000);
    }

    @Test
    public void auditFindsRealContent() throws Exception {
        P3d2Bb.Result r = P3d2Bb.convert(PRISMA, new P3d2Bb.Opts());
        ConversionAudit a = ConversionAudit.of(r);
        assertTrue("元素数必须 > 0：" + a.report(), a.elements > 0);
        assertTrue("组数必须 > 0：" + a.report(), a.groups > 0);
        assertTrue("包围盒必须非退化：" + a.report(), a.plausible());
        assertTrue("包围盒跨度不应离谱：" + a.report(),
                (a.maxX - a.minX) < 4096 && (a.maxY - a.minY) < 4096);
    }

    @Test
    public void rigAndStaticProduceDifferentButValidAudits() throws Exception {
        P3d2Bb.Opts stat = new P3d2Bb.Opts();
        stat.rig = false;
        P3d2Bb.Opts rig = new P3d2Bb.Opts();
        rig.rig = true;

        ConversionAudit a = ConversionAudit.of(P3d2Bb.convert(PRISMA, stat));
        ConversionAudit b = ConversionAudit.of(P3d2Bb.convert(PRISMA, rig));
        assertTrue(a.plausible());
        assertTrue(b.plausible());
        assertEquals("静态/骨骼版的元素数应一致", a.elements, b.elements);
    }

    @Test
    public void repeatedConversionIsStable() throws Exception {
        P3d2Bb.Result first = P3d2Bb.convert(PRISMA, new P3d2Bb.Opts());
        P3d2Bb.Result second = P3d2Bb.convert(PRISMA, new P3d2Bb.Opts());
        assertEquals("同一输入两次转换的字节数应一致",
                first.bbmodel.length, second.bbmodel.length);
        assertEquals(ConversionAudit.of(first).elements, ConversionAudit.of(second).elements);
    }
}
