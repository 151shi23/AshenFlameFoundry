package com.mineways.mocap;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker;
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * 视频文件离线导入：本地视频 → 逐帧抽帧 → Pose/Hand 推理 → {@link Pose33} 序列。
 *
 * <p>不走相机、不依赖 CameraX：用 MediaMetadataRetriever 按固定帧率抽帧，Pose 与 Hand 都用
 * IMAGE 模式同步推理（每帧结果确定，方便离线复算）。导入后的帧序列直接交给
 * {@link MocapActivity} 的 generate() 走同一条解算/写文件管线。
 *
 * <p>限制：抽帧分辨率缩到最长边 ≤ 960（与实时采集接近，推理快）；姿态丢失的帧直接跳过
 * （不插值造假帧）；手部结果随帧回填。
 */
public final class VideoPoseImporter {

    private VideoPoseImporter() {}

    public interface Progress {
        void onProgress(int frame, int total);
    }

    public static final class Result {
        public final List<Pose33> frames = new ArrayList<Pose33>();
        public int imgW, imgH, fps;
        public int totalFrames;
        public int poseHits;
        public String note = "";
    }

    public static Result importVideo(Context ctx, File video, int fps, Progress cb) throws Exception {
        if (video == null || !video.isFile()) throw new IllegalArgumentException("视频文件不存在");
        int useFps = Math.max(2, Math.min(60, fps));
        MediaMetadataRetriever ret = new MediaMetadataRetriever();
        PoseLandmarker poseLm = null;
        HandLandmarker handLm = null;
        Result res = new Result();
        res.fps = useFps;
        try {
            ret.setDataSource(video.getAbsolutePath());
            String durStr = ret.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            long durMs = durStr == null ? 0 : Long.parseLong(durStr);
            if (durMs <= 0) throw new IllegalArgumentException("读不到视频时长（不是有效视频？）");
            int total = Math.max(1, (int) Math.round(durMs / 1000.0 * useFps));
            res.totalFrames = total;

            String model = null;
            for (String m : PoseCaptureBridge.MODELS) {
                if (PoseCaptureBridge.assetExists(ctx, m)) {
                    model = m;
                    break;
                }
            }
            if (model == null) throw new IllegalStateException("assets 里没有 pose_landmarker_*.task");
            BaseOptions pb = PoseCaptureBridge.baseFor(ctx, model);
            poseLm = PoseLandmarker.createFromOptions(ctx,
                    PoseLandmarker.PoseLandmarkerOptions.builder()
                            .setBaseOptions(pb)
                            .setRunningMode(RunningMode.IMAGE)
                            .setNumPoses(1)
                            .setMinPoseDetectionConfidence(0.4f)
                            .setMinPosePresenceConfidence(0.4f)
                            .setMinTrackingConfidence(0.4f)
                            .setOutputSegmentationMasks(false)
                            .build());
            boolean handOk = false;
            if (PoseCaptureBridge.assetExists(ctx, PoseCaptureBridge.HAND_MODEL)
                    && PoseCaptureBridge.taskBundleComplete(ctx, PoseCaptureBridge.HAND_MODEL)) {
                try {
                    BaseOptions hb = PoseCaptureBridge.baseFor(ctx, PoseCaptureBridge.HAND_MODEL);
                    handLm = HandLandmarker.createFromOptions(ctx,
                            HandLandmarker.HandLandmarkerOptions.builder()
                                    .setBaseOptions(hb)
                                    .setRunningMode(RunningMode.IMAGE)
                                    .setNumHands(2)
                                    .setMinHandDetectionConfidence(0.5f)
                                    .setMinHandPresenceConfidence(0.5f)
                                    .setMinTrackingConfidence(0.5f)
                                    .build());
                    handOk = true;
                } catch (Throwable ignored) {
                    handLm = null;
                }
            }
            res.note = "模型 " + model + (handOk ? " + 手部" : "（无手部模型，手指不可用）");
            StringBuilder miss = new StringBuilder();
            for (int i = 0; i < total; i++) {
                long tUs = (long) (i * 1_000_000L / useFps);
                Bitmap bmp = null;
                try {
                    bmp = ret.getFrameAtTime(tUs, MediaMetadataRetriever.OPTION_CLOSEST);
                } catch (Throwable ignored) {
                }
                if (bmp == null) continue;
                int maxSide = Math.max(bmp.getWidth(), bmp.getHeight());
                if (maxSide > 960) {
                    float s = 960f / maxSide;
                    Bitmap scaled = Bitmap.createScaledBitmap(bmp,
                            Math.max(2, Math.round(bmp.getWidth() * s)),
                            Math.max(2, Math.round(bmp.getHeight() * s)), true);
                    if (scaled != bmp) bmp.recycle();
                    bmp = scaled;
                }
                int w = bmp.getWidth(), h = bmp.getHeight();
                res.imgW = w;
                res.imgH = h;
                PoseLandmarkerResult pr = null;
                try {
                    pr = poseLm.detect(new BitmapImageBuilder(bmp).build());
                } catch (Throwable e) {
                    if (miss.length() < 200) miss.append("第 ").append(i).append(" 帧推理失败：").append(e).append("\n");
                }
                if (pr == null || pr.landmarks().isEmpty()) {
                    bmp.recycle();
                    if (cb != null && (i % 5 == 0 || i == total - 1)) cb.onProgress(i + 1, total);
                    continue;
                }
                List<NormalizedLandmark> lm = pr.landmarks().get(0);
                if (lm.size() < 33) {
                    bmp.recycle();
                    continue;
                }
                Pose33 p = new Pose33();
                p.tMs = i * 1000.0 / useFps;
                for (int k = 0; k < 33; k++) {
                    NormalizedLandmark m = lm.get(k);
                    p.x[k] = m.x();
                    p.y[k] = m.y();
                    p.z[k] = m.z();
                    p.vis[k] = m.visibility().orElse(1f);
                    p.pres[k] = m.presence().isPresent() ? m.presence().get() : -1f;
                }
                if (handLm != null) {
                    try {
                        HandLandmarkerResult hr = handLm.detect(new BitmapImageBuilder(bmp).build());
                        List<List<NormalizedLandmark>> all = hr.landmarks();
                        List<List<Category>> handed = hr.handedness();
                        for (int hh = 0; hh < all.size() && hh < 2; hh++) {
                            boolean isLeft = true;
                            if (handed != null && hh < handed.size() && !handed.get(hh).isEmpty()) {
                                isLeft = !"Left".equalsIgnoreCase(handed.get(hh).get(0).categoryName());
                            }
                            int slot = isLeft ? 0 : 1;
                            List<NormalizedLandmark> hl = all.get(hh);
                            for (int k = 0; k < 21 && k < hl.size(); k++) {
                                NormalizedLandmark m = hl.get(k);
                                p.handX[slot][k] = m.x();
                                p.handY[slot][k] = m.y();
                                p.handZ[slot][k] = m.z();
                                p.handVis[slot][k] = m.visibility().orElse(1f);
                            }
                            p.handSeen[slot] = true;
                        }
                    } catch (Throwable ignored) {
                    }
                }
                bmp.recycle();
                res.frames.add(p);
                res.poseHits++;
                if (cb != null && (i % 5 == 0 || i == total - 1)) cb.onProgress(i + 1, total);
            }
            if (miss.length() > 0) res.note += "\n" + miss;
            if (res.frames.isEmpty()) {
                throw new IllegalStateException("视频里没有检测到人体姿态（检查画面是否全身入画、光线是否足够）");
            }
        } finally {
            try {
                ret.release();
            } catch (Throwable ignored) {
            }
            if (poseLm != null) {
                try {
                    poseLm.close();
                } catch (Throwable ignored) {
                }
            }
            if (handLm != null) {
                try {
                    handLm.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return res;
    }
}
