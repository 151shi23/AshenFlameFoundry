package com.mineways.mocap;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;

/**
 * 录制后 / 重录前的姿态回放：直接画 {@link Pose33} 帧序列的 2D 骨架（不依赖动画解算）。
 * 时间轴按帧时间戳播放，可拖动；用于"这段录得对不对、要不要重录"。
 */
public final class PosePlaybackView extends View {

    private static final int[][] LIMBS = {
            {11, 13}, {13, 15}, {12, 14}, {14, 16},
            {23, 25}, {25, 27}, {24, 26}, {26, 28},
            {11, 12}, {11, 23}, {12, 24}, {23, 24},
            {27, 29}, {29, 31}, {28, 30}, {30, 32},
            {7, 8}, {0, 7}, {0, 8}};

    private Pose33 pose;
    private int imgW = 720, imgH = 1280;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bg = new Paint();

    public PosePlaybackView(Context c) {
        super(c);
        setWillNotDraw(false);
        line.setStrokeWidth(dp(3));
        line.setStrokeCap(Paint.Cap.ROUND);
        dot.setStyle(Paint.Style.FILL);
        bg.setColor(0xFF11131A);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    public void setFrame(Pose33 p, int w, int h) {
        this.pose = p;
        if (w > 0 && h > 0) {
            imgW = w;
            imgH = h;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawRect(0, 0, getWidth(), getHeight(), bg);
        if (pose == null) return;
        float vw = getWidth(), vh = getHeight();
        float scale = Math.min(vw / imgW, vh / imgH);
        float dw = imgW * scale, dh = imgH * scale;
        float dx = (vw - dw) / 2f, dy = (vh - dh) / 2f;
        for (int[] l : LIMBS) {
            boolean okA = pose.vis[l[0]] >= 0.15, okB = pose.vis[l[1]] >= 0.15;
            if (!okA && !okB) continue;
            line.setColor(okA && okB ? 0xFF4DD0E1 : 0x66FF5050);
            c.drawLine(dx + (float) pose.x[l[0]] * dw, dy + (float) pose.y[l[0]] * dh,
                    dx + (float) pose.x[l[1]] * dw, dy + (float) pose.y[l[1]] * dh, line);
        }
        for (int i = 0; i < 33; i++) {
            boolean vis = pose.vis[i] >= 0.3;
            dot.setColor(vis ? 0xFF7ED957 : 0xFFFF5050);
            float r = vis ? dp(4) : dp(2.5f);
            c.drawCircle(dx + (float) pose.x[i] * dw, dy + (float) pose.y[i] * dh, r, dot);
        }
        // 手部 21 点（有就画）
        for (int h = 0; h < 2; h++) {
            if (!pose.handSeen[h]) continue;
            line.setColor(0xFFFFD54F);
            int[] chain = {0, 1, 2, 3, 4, 0, 5, 6, 7, 8, 0, 9, 10, 11, 12, 0, 13, 14, 15, 16, 0, 17, 18, 19, 20};
            for (int k = 0; k + 1 < chain.length; k += 2) {
                int a = chain[k], b = chain[k + 1];
                c.drawLine(dx + (float) pose.handX[h][a] * dw, dy + (float) pose.handY[h][a] * dh,
                        dx + (float) pose.handX[h][b] * dw, dy + (float) pose.handY[h][b] * dh, line);
            }
        }
    }
}
