package ue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Minecraft 皮肤 3D 实体渲染器（软件光栅化，零依赖）。
 * 标准 Steve/alex classic 模型（4px 臂）：头/帽层/身体/夹克层/双臂/袖层/双腿/裤层。
 * 输出：3/4 视角主图 + 前后左右四视图拼图。
 *
 * 管线：盒子 → 6 quad（世界坐标 + UV rect + 法线）→ yaw/pitch 旋转 → 透视投影
 *      → 三角形扫描线光栅化（透视校正 1/z, u/z, v/z）→ z-buffer + alpha 合成 → PngWriter。
 * layer1 先画（不透明），layer2 后画（半透明像素按深度混合）。
 */
public final class SkinRenderer {

    static boolean DBG = Boolean.getBoolean("skin.dbg");

    private SkinRenderer() {}

    // ---------- 几何定义 ----------
    private static final class Part {
        final float cx, cy, cz;      // 盒中心（世界系，y 向上，脚底 0）
        final float hx, hy, hz;      // 半尺寸
        final int bx, by;            // 皮肤 UV 基准
        final float w, h, d;         // UV 盒尺寸（像素）
        final boolean layer2;
        final boolean flip;          // 左肢部件：区内列序镜像（首列=外侧 x+ 面）
        Part(float cx, float cy, float cz, float hx, float hy, float hz,
             int bx, int by, float w, float h, float d, boolean layer2, boolean flip) {
            this.cx = cx; this.cy = cy; this.cz = cz;
            this.hx = hx; this.hy = hy; this.hz = hz;
            this.bx = bx; this.by = by; this.w = w; this.h = h; this.d = d;
            this.layer2 = layer2; this.flip = flip;
        }
    }

    static List<Part> buildParts(boolean old32) {
        List<Part> ps = new ArrayList<>();
        float h2 = 4.25f, b2x = 4.25f, b2y = 6.25f, b2z = 2.25f; // 外层放大
        boolean m = old32;
        // layer1（玩家右臂在 x-：MC 玩家朝 +z，右手在西=x-）
        ps.add(new Part(0, 28, 0, 4, 4, 4, 0, 0, 8, 8, 8, false, false));          // head
        ps.add(new Part(0, 18, 0, 4, 6, 2, 16, 16, 8, 12, 4, false, false));       // body
        ps.add(new Part(-6, 18, 0, 2, 6, 2, 40, 16, 4, 12, 4, false, false));      // 右臂(x-)
        ps.add(new Part(6, 18, 0, 2, 6, 2, m ? 40 : 32, m ? 16 : 48, 4, 12, 4, false, !m)); // 左臂(x+)
        ps.add(new Part(-2, 6, 0, 2, 6, 2, 0, 16, 4, 12, 4, false, false));        // 右腿(x-)
        ps.add(new Part(2, 6, 0, 2, 6, 2, m ? 0 : 16, m ? 16 : 48, 4, 12, 4, false, !m));   // 左腿(x+)
        // layer2（外层）
        ps.add(new Part(0, 28, 0, h2, h2, h2, 32, 0, 8, 8, 8, true, false));       // hat
        ps.add(new Part(0, 18, 0, b2x, b2y, b2z, 16, 32, 8, 12, 4, true, false));  // jacket
        ps.add(new Part(-6, 18, 0, 2.25f, 6.25f, 2.25f, 40, 32, 4, 12, 4, true, false));  // 右袖
        ps.add(new Part(6, 18, 0, 2.25f, 6.25f, 2.25f, 48, 48, 4, 12, 4, true, true));    // 左袖
        ps.add(new Part(-2, 6, 0, 2.25f, 6.25f, 2.25f, 0, 32, 4, 12, 4, true, false));    // 右裤
        ps.add(new Part(2, 6, 0, 2.25f, 6.25f, 2.25f, 0, 48, 4, 12, 4, true, true));      // 左裤
        return ps;
    }

    // ---------- 帧缓冲 ----------
    static final class Canvas {
        final int w, h;
        final int[] argb;
        final float[] zbuf;
        Canvas(int w, int h) {
            this.w = w; this.h = h;
            argb = new int[w * h];
            zbuf = new float[w * h]; // 默认 0 = 最远
        }
    }

    /** 渲染两张预览 PNG。rgba: 皮肤像素（w*h*4） */
    public static void render(byte[] skin, int sw, int sh, Path mainPng, Path fourPng) throws Exception {
        java.io.ByteArrayOutputStream b1 = new java.io.ByteArrayOutputStream();
        java.io.ByteArrayOutputStream b2 = new java.io.ByteArrayOutputStream();
        renderTo(skin, sw, sh, b1, b2);
        Files.write(mainPng, b1.toByteArray());
        Files.write(fourPng, b2.toByteArray());
    }

    /** 流式输出版（内存预览用，无临时文件） */
    public static void renderTo(byte[] skin, int sw, int sh,
                                java.io.OutputStream mainOut, java.io.OutputStream fourOut) throws Exception {
        boolean old32 = sh == 32;
        List<Part> parts = buildParts(old32);

        Canvas main = renderCanvas(skin, sw, sh, parts, 25, 12, 460, 600);
        PngWriter.write(mainOut, main.w, main.h, argbToRgba(main));
        // 四视图：front / right(看右臂侧=左转90°) / back / left，各偏 5° yaw 露出被身体遮挡的手臂
        int cw = 300, ch = 380;
        Canvas grid = new Canvas(cw * 2, ch * 2);
        paintBackdrop(grid);
        float[] views = {-5f, 95f, 185f, 275f};
        for (int i = 0; i < 4; i++) {
            renderInto(grid, skin, sw, sh, parts, views[i], 8, i % 2 * cw, i / 2 * ch, cw, ch);
        }
        PngWriter.write(fourOut, grid.w, grid.h, argbToRgba(grid));
    }

    static byte[] argbToRgba(Canvas c) {
        byte[] out = new byte[c.w * c.h * 4];
        for (int i = 0; i < c.w * c.h; i++) {
            int p = c.argb[i];
            out[i * 4] = (byte) (p >> 16);
            out[i * 4 + 1] = (byte) (p >> 8);
            out[i * 4 + 2] = (byte) p;
            out[i * 4 + 3] = (byte) (p >>> 24);
        }
        return out;
    }

    static Canvas renderCanvas(byte[] skin, int sw, int sh, List<Part> parts,
                               float yaw, float pitch, int cw, int ch) {
        Canvas c = new Canvas(cw, ch);
        paintBackdrop(c);
        renderInto(c, skin, sw, sh, parts, yaw, pitch, 0, 0, cw, ch);
        return c;
    }

    /** 背景：深灰渐变 */
    static void paintBackdrop(Canvas c) {
        for (int y = 0; y < c.h; y++)
            for (int x = 0; x < c.w; x++) {
                double t = (double) (y + x) / (c.w + c.h);
                int r = (int) (46 - 18 * t), g = (int) (50 - 20 * t), b = (int) (58 - 22 * t);
                c.argb[y * c.w + x] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
    }

    // ---------- 视图渲染 ----------
    static void renderInto(Canvas c, byte[] skin, int sw, int sh, List<Part> parts,
                                   float yawDeg, float pitchDeg, int ox, int oy, int vw, int vh) {
        double yaw = Math.toRadians(yawDeg), pitch = Math.toRadians(pitchDeg);
        double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
        double dist = 80;
        double focusY = 16;                        // 视线焦点（胸部高度）
        double f = vh * 2.12;                      // 投影焦距：32 单位身高 ≈ 0.82×vh
        double cx = ox + vw / 2.0;                 // 脚底自然落在画面下部

        // 阴影（椭圆，画在模型层前；脚底投影位置 ≈ midY + f*focusY/dist）
        double baseY = (oy + vh / 2.0) + f * (focusY * cp) / dist;
        for (int py = oy + vh / 2; py < oy + vh; py++) {
            for (int px = ox; px < ox + vw; px++) {
                double dy = (py - baseY) / (vh * 0.028), dx = (px - cx) / (vw * 0.10);
                double rr = dx * dx + dy * dy;
                if (rr < 1) {
                    int i = py * c.w + px;
                    int base = c.argb[i];
                    int br = (base >> 16) & 0xFF, bg = (base >> 8) & 0xFF, bb = base & 0xFF;
                    int a = (int) (70 * (1 - rr));
                    int nr = (br * (255 - a)) / 255, ng = (bg * (255 - a)) / 255, nb = (bb * (255 - a)) / 255;
                    c.argb[i] = 0xFF000000 | (nr << 16) | (ng << 8) | nb;
                }
            }
        }

        double lx = -0.42, ly = 0.62, lz = 0.66;   // 方向光

        for (int pass = 0; pass < 2; pass++) {     // pass0 = layer1，pass1 = layer2
            for (Part p : parts) {
                if (p.layer2 != (pass == 1)) continue;
                // 6 面：front back right left top bottom
                for (int face = 0; face < 6; face++) {
                    // 面的 UV rect（x± 面的列序按部件镜像翻转：左臂/左腿区内首列 = 外侧）
                    int ux, uy, uw, uh;
                    int sideCol = p.flip ? (int) (p.d + p.w) : 0;       // x- 面列偏移
                    int sideCol2 = p.flip ? 0 : (int) (p.d + p.w);      // x+ 面列偏移
                    switch (face) {
                        case 0: ux = p.bx + (int) p.d; uy = p.by + (int) p.d; uw = (int) p.w; uh = (int) p.h; break;
                        case 1: ux = p.bx + (int) (2 * p.d + p.w); uy = p.by + (int) p.d; uw = (int) p.w; uh = (int) p.h; break;
                        case 2: ux = p.bx + sideCol; uy = p.by + (int) p.d; uw = (int) p.d; uh = (int) p.h; break;
                        case 3: ux = p.bx + sideCol2; uy = p.by + (int) p.d; uw = (int) p.d; uh = (int) p.h; break;
                        case 4: ux = p.bx + (int) p.d; uy = p.by; uw = (int) p.w; uh = (int) p.d; break;
                        default: ux = p.bx + (int) (p.d + p.w); uy = p.by; uw = (int) p.w; uh = (int) p.d; break;
                    }
                    // 面四角（世界坐标，u0/v0 对应贴图左上）
                    float[][] corners = faceCorners(p, face); // 4×(x,y,z)，[0]=u0v0
                    double[] nx = {0, 0, 0};
                    faceNormal(p, face, nx);

                    // 背面剔除：法线经 yaw/pitch 后必须朝向相机（+z 侧）
                    double nrz = -nx[0] * sy + nx[2] * cy;
                    double nz2 = nx[1] * sp + nrz * cp;
                    if (nz2 <= 0.0) continue;

                    // 变换 + 投影四顶点（模型绕焦点 focusY 旋转，相机看向世界 y=focusY）
                    double[][] scr = new double[4][5]; // sx, sy, iz, uz, vz
                    boolean inView = false;
                    double midY = oy + vh / 2.0;
                    for (int k = 0; k < 4; k++) {
                        double wx = corners[k][0], wy = corners[k][1], wz = corners[k][2];
                        double ty = wy - focusY;
                        double rx = wx * cy + wz * sy;
                        double rz = -wx * sy + wz * cy;
                        double ry = ty * cp - rz * sp;
                        double rz2 = ty * sp + rz * cp;
                        double z = dist + rz2;
                        double iz = 1.0 / z;
                        double sx = cx + f * rx * iz;
                        double sy2 = midY - f * ry * iz;
                        scr[k][0] = sx; scr[k][1] = sy2; scr[k][2] = iz;
                        if (sx > ox - 400 && sx < ox + vw + 400) inView = true;
                    }
                    if (!inView) continue;

                    // UV 每顶点（贴图像素坐标）
                    // 角点顺序 [0]=(u0,v0) [1]=(u1,v0) [2]=(u1,v1) [3]=(u0,v1)
                    double u0 = ux, u1 = ux + uw, v0 = uy, v1 = uy + uh;
                    double[] us = {u0, u1, u1, u0}, vs = {v0, v0, v1, v1};
                    for (int k = 0; k < 4; k++) {
                        scr[k][3] = us[k] * scr[k][2];
                        scr[k][4] = vs[k] * scr[k][2];
                    }

                    double shade = 0.40 + 0.60 * Math.max(0, nx[0] * lx + nx[1] * ly + nx[2] * lz);
                    rasterQuad(c, scr, skin, sw, sh, shade, ox, oy, vw, vh);
                }
            }
        }
    }

    /** 面四角：返回 4×{x,y,z}，顺序 [0]=(u0,v0) [1]=(u1,v0) [2]=(u1,v1) [3]=(u0,v1) */
    private static float[][] faceCorners(Part p, int face) {
        float hx = p.hx, hy = p.hy, hz = p.hz;
        float x0 = p.cx - hx, x1 = p.cx + hx;
        float y0 = p.cy - hy, y1 = p.cy + hy;
        float z0 = p.cz - hz, z1 = p.cz + hz;
        // 约定：front 纹理按"面对面看玩家"绘制（图左=玩家右臂侧 x-）；back 按"从背后看"（图左=x+）；
        // x- 面（right 列）u0↔z+；x+ 面（left 列）u0↔z-；top 俯视图上=z-；bottom 仰视图上=z+。
        switch (face) {
            case 0: return new float[][]{{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}}; // front z+
            case 1: return new float[][]{{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}; // back z-
            case 2: return new float[][]{{x0, y1, z1}, {x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}}; // x- 面
            case 3: return new float[][]{{x1, y1, z0}, {x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}}; // x+ 面
            case 4: return new float[][]{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}; // top
            default: return new float[][]{{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}; // bottom
        }
    }

    private static void faceNormal(Part p, int face, double[] n) {
        switch (face) {
            case 0: n[0] = 0; n[1] = 0; n[2] = 1; break;
            case 1: n[0] = 0; n[1] = 0; n[2] = -1; break;
            case 2: n[0] = -1; n[1] = 0; n[2] = 0; break;   // x- 面
            case 3: n[0] = 1; n[1] = 0; n[2] = 0; break;    // x+ 面
            case 4: n[0] = 0; n[1] = 1; n[2] = 0; break;
            default: n[0] = 0; n[1] = -1; n[2] = 0; break;
        }
    }

    // ---------- 光栅化 ----------
    private static void rasterQuad(Canvas c, double[][] v, byte[] skin, int sw, int sh,
                                   double shade, int ox, int oy, int vw, int vh) {
        tri(c, v[0], v[1], v[2], skin, sw, sh, shade, ox, oy, vw, vh);
        tri(c, v[0], v[2], v[3], skin, sw, sh, shade, ox, oy, vw, vh);
    }

    private static void tri(Canvas c, double[] a, double[] b, double[] q, byte[] skin, int sw, int sh,
                            double shade, int ox, int oy, int vw, int vh) {
        double minSy = Math.floor(Math.min(a[1], Math.min(b[1], q[1])));
        double maxSy = Math.ceil(Math.max(a[1], Math.max(b[1], q[1])));
        int y0 = (int) Math.max(minSy, oy), y1 = (int) Math.min(maxSy, oy + vh - 1);
        if (y0 > y1) return;
        int x0 = (int) Math.max(ox, Math.floor(Math.min(a[0], Math.min(b[0], q[0]))));
        int x1 = (int) Math.min(ox + vw - 1, Math.ceil(Math.max(a[0], Math.max(b[0], q[0]))));
        if (x0 > x1) return;

        double det = (b[0] - a[0]) * (q[1] - a[1]) - (b[1] - a[1]) * (q[0] - a[0]);
        if (Math.abs(det) < 1e-9) return;

        for (int py = y0; py <= y1; py++) {
            double fy = py + 0.5;
            for (int px = x0; px <= x1; px++) {
                double fx = px + 0.5;
                double w1 = ((fx - a[0]) * (q[1] - a[1]) - (fy - a[1]) * (q[0] - a[0])) / det;
                double w2 = ((b[0] - a[0]) * (fy - a[1]) - (b[1] - a[1]) * (fx - a[0])) / det;
                double w0 = 1 - w1 - w2;
                if (w0 < -1e-7 || w1 < -1e-7 || w2 < -1e-7) continue;

                double iz = w0 * a[2] + w1 * b[2] + w2 * q[2];
                int idx = py * c.w + px;
                if (iz <= c.zbuf[idx]) continue;

                double uz = w0 * a[3] + w1 * b[3] + w2 * q[3];
                double vz = w0 * a[4] + w1 * b[4] + w2 * q[4];
                int u = (int) (uz / iz), vv = (int) (vz / iz);
                u = Math.max(0, Math.min(sw - 1, u));
                vv = Math.max(0, Math.min(sh - 1, vv));
                int so = (vv * sw + u) * 4;
                int al = skin[so + 3] & 0xFF;
                if (al < 12) continue;                      // 全透明像素跳过

                int sr = (int) ((skin[so] & 0xFF) * shade);
                int sg = (int) ((skin[so + 1] & 0xFF) * shade);
                int sb = (int) ((skin[so + 2] & 0xFF) * shade);

                int base = c.argb[idx];
                if (al >= 250) {
                    c.argb[idx] = 0xFF000000 | (Math.min(255, sr) << 16) | (Math.min(255, sg) << 8) | Math.min(255, sb);
                    c.zbuf[idx] = (float) iz;
                } else {
                    // 半透明 over（不写 z，避免遮住后面实体面）
                    int br = (base >> 16) & 0xFF, bg = (base >> 8) & 0xFF, bb = base & 0xFF;
                    int nr = (sr * al + br * (255 - al)) / 255;
                    int ng = (sg * al + bg * (255 - al)) / 255;
                    int nb = (sb * al + bb * (255 - al)) / 255;
                    c.argb[idx] = 0xFF000000 | (nr << 16) | (ng << 8) | nb;
                    c.zbuf[idx] = (float) iz;
                }
            }
        }
    }
}
