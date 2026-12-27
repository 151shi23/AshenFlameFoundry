package com.mineways.mocap;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.media.Image;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.List;

/**
 * 预览导出：把当前动画的火柴人渲染成 GIF（纯 Java 编码器）或 MP4（MediaCodec H.264 + MediaMuxer）。
 *
 * <p>不依赖任何第三方库；GIF 在 JVM 上也可用（{@link GifEncoder} 单测）。MP4 走 YUV420 输入，
 * 每帧 PTS = i / fps，时长与动画一致。
 */
public final class PreviewExporter {

    private PreviewExporter() {}

    private static final int BG = 0xFF11131A;

    /** 把一帧火柴人画到 Canvas（w×h）。 */
    public static void drawFrame(Canvas c, AnimPose.Snapshot s, int w, int h) {
        c.drawColor(BG);
        if (s == null) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStrokeCap(Paint.Cap.ROUND);
        float scale = Math.min(w / 46f, h / 48f);
        float cx = w / 2f, cy = h * 0.90f;
        for (AnimPose.Seg g : s.segs) {
            p.setColor(colorOf(g.kind));
            p.setStrokeWidth(g.kind == AnimPose.TORSO ? scale * 2.4f : scale * 1.5f);
            float x1 = cx + g.x1 * scale, y1 = cy + g.y1 * scale;
            float x2 = cx + g.x2 * scale, y2 = cy + g.y2 * scale;
            c.drawLine(x1, y1, x2, y2, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(x2, y2, scale * 0.55f, p);
            p.setStyle(Paint.Style.STROKE);
        }
        // 地面参考线
        p.setColor(0x335B8CFF);
        p.setStrokeWidth(1f);
        c.drawLine(0, cy, w, cy, p);
    }

    private static int colorOf(int kind) {
        switch (kind) {
            case AnimPose.TORSO: return 0xFF5B8CFF;
            case AnimPose.HEAD_LINE: return 0xFFFFC24B;
            case AnimPose.LEG: return 0xFF7ED957;
            case AnimPose.HAND: return 0xFFFF8A65;
            case AnimPose.FINGER: return 0xFFFFD54F;
            default: return 0xFF4DD0E1;
        }
    }

    private static int[] renderPixels(AnimJson.Clip clip, double t, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        drawFrame(c, AnimPose.at(clip, t), w, h);
        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        bmp.recycle();
        return px;
    }

    /** 导出 GIF：fps 默认 15，宽默认 240（高度按 1:1.25 取）。 */
    public static File exportGif(File out, AnimJson.Clip clip, int w, int h, int fps) throws Exception {
        int useFps = Math.max(5, Math.min(30, fps));
        int frames = Math.max(1, (int) Math.round(clip.length * useFps));
        GifEncoder enc = new GifEncoder(w, h, Math.max(2, Math.round(100f / useFps)));
        for (int i = 0; i < frames; i++) {
            double t = Math.min(clip.length, i / (double) useFps);
            enc.addFrame(renderPixels(clip, t, w, h));
        }
        try (FileOutputStream os = new FileOutputStream(out)) {
            enc.finish(os);
        }
        return out;
    }

    /** 导出 MP4（H.264）：fps 默认 24。 */
    public static File exportMp4(File out, AnimJson.Clip clip, int w, int h, int fps) throws Exception {
        int useFps = Math.max(5, Math.min(30, fps));
        int frames = Math.max(1, (int) Math.round(clip.length * useFps));
        // 宽高必须是偶数（YUV420 要求）
        w = w & ~1;
        h = h & ~1;
        MediaCodec codec = MediaCodec.createEncoderByType("video/avc");
        MediaFormat fmt = MediaFormat.createVideoFormat("video/avc", w, h);
        fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, Math.max(500_000, w * h * 4));
        fmt.setInteger(MediaFormat.KEY_FRAME_RATE, useFps);
        fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
        codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        codec.start();
        MediaMuxer muxer = new MediaMuxer(out.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int track = -1;
        boolean muxStarted = false;
        try {
            int frame = 0;
            int guard = 0;
            while (frame < frames && guard++ < 200000) {
                int inIdx = codec.dequeueInputBuffer(10000);
                if (inIdx >= 0) {
                    double t = Math.min(clip.length, frame / (double) useFps);
                    int[] px = renderPixels(clip, t, w, h);
                    fillYuv(codec.getInputImage(inIdx), codec.getInputBuffer(inIdx), px, w, h);
                    codec.queueInputBuffer(inIdx, 0, yuvSize(w, h),
                            (long) (frame * 1_000_000L / useFps), 0);
                    frame++;
                }
                // 排空输出
                while (true) {
                    int outIdx = codec.dequeueOutputBuffer(info, 0);
                    if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER) break;
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxStarted) {
                            track = muxer.addTrack(codec.getOutputFormat());
                            muxer.start();
                            muxStarted = true;
                        }
                        continue;
                    }
                    if (outIdx < 0) continue;
                    ByteBuffer bb = codec.getOutputBuffer(outIdx);
                    if (bb != null && info.size > 0
                            && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxStarted) {
                        bb.position(info.offset);
                        bb.limit(info.offset + info.size);
                        muxer.writeSampleData(track, bb, info);
                    }
                    codec.releaseOutputBuffer(outIdx, false);
                }
            }
            codec.signalEndOfInputStream();
            boolean eos = false;
            long deadline = System.currentTimeMillis() + 8000;
            while (!eos && System.currentTimeMillis() < deadline) {
                int outIdx = codec.dequeueOutputBuffer(info, 10000);
                if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxStarted) {
                        track = muxer.addTrack(codec.getOutputFormat());
                        muxer.start();
                        muxStarted = true;
                    }
                    continue;
                }
                if (outIdx < 0) continue;
                ByteBuffer bb = codec.getOutputBuffer(outIdx);
                if (bb != null && info.size > 0
                        && (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxStarted) {
                    bb.position(info.offset);
                    bb.limit(info.offset + info.size);
                    muxer.writeSampleData(track, bb, info);
                }
                codec.releaseOutputBuffer(outIdx, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) eos = true;
            }
        } finally {
            try {
                codec.stop();
            } catch (Throwable ignored) {
            }
            try {
                codec.release();
            } catch (Throwable ignored) {
            }
            try {
                if (muxStarted) muxer.stop();
            } catch (Throwable ignored) {
            }
            try {
                muxer.release();
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    private static int yuvSize(int w, int h) {
        return w * h * 3 / 2;
    }

    private static int clamp8(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** ARGB → YUV420 写进 MediaCodec 输入（优先 Image 平面，回退到 ByteBuffer 平面布局）。 */
    private static void fillYuv(Image img, ByteBuffer buf, int[] px, int w, int h) {
        if (img != null) {
            Image.Plane[] pl = img.getPlanes();
            ByteBuffer yb = pl[0].getBuffer();
            ByteBuffer ub = pl[1].getBuffer();
            ByteBuffer vb = pl[2].getBuffer();
            int yRow = pl[0].getRowStride(), yPix = pl[0].getPixelStride();
            int uRow = pl[1].getRowStride(), uPix = pl[1].getPixelStride();
            int vRow = pl[2].getRowStride(), vPix = pl[2].getPixelStride();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = px[y * w + x];
                    int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                    int yy = clamp8(((66 * r + 129 * g + 25 * b + 128) >> 8) + 16);
                    yb.position(y * yRow + x * yPix);
                    yb.put((byte) yy);
                }
            }
            int cw = (w + 1) / 2, ch = (h + 1) / 2;
            for (int y = 0; y < ch; y++) {
                for (int x = 0; x < cw; x++) {
                    int c = px[(y * 2) * w + (x * 2)];
                    int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                    int u = clamp8(((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128);
                    int v = clamp8(((112 * r - 94 * g - 18 * b + 128) >> 8) + 128);
                    ub.position(y * uRow + x * uPix);
                    ub.put((byte) u);
                    vb.position(y * vRow + x * vPix);
                    vb.put((byte) v);
                }
            }
            return;
        }
        // 回退：I420 平面连续排布（Y 全图 + U + V）
        if (buf == null) return;
        buf.clear();
        for (int i = 0; i < w * h; i++) {
            int c = px[i];
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            buf.put((byte) clamp8(((66 * r + 129 * g + 25 * b + 128) >> 8) + 16));
        }
        int cw = (w + 1) / 2, ch = (h + 1) / 2;
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                int c = px[(y * 2) * w + (x * 2)];
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                buf.put((byte) clamp8(((-38 * r - 74 * g + 112 * b + 128) >> 8) + 128));
            }
        }
        for (int y = 0; y < ch; y++) {
            for (int x = 0; x < cw; x++) {
                int c = px[(y * 2) * w + (x * 2)];
                int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
                buf.put((byte) clamp8(((112 * r - 94 * g - 18 * b + 128) >> 8) + 128));
            }
        }
    }
}
