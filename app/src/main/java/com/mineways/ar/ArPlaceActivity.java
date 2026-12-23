package com.mineways.ar;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.common.util.concurrent.ListenableFuture;
import com.mineways.R;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * AR 实景摆放（独立功能）：摄像头预览铺底，透明 WebGL 层叠加 three.js 模型，
 * 让 Minecraft 作品"摆在现实桌面上"。离线可用、不依赖 ARCore（兼容所有机型）。
 *
 * <p>能力：① SAF 自行选模型（独立入口）；② 摄像头+模型合成渲染图存相册；
 * ③ 尺寸滑块/预设精确调整；④ 陀螺仪跟随视角；⑤ 云控总闸与子开关（{@link ArFlags}）。
 *
 * <p>模型来源三种：Intent 传参（从 3D 预览来）、SAF 选中 .obj、外部 content://。
 * 网页通过 {@code https://appassets.androidplatform.net/model/*} 请求模型，本类拦截为本地文件读取。
 */
public class ArPlaceActivity extends AppCompatActivity implements SensorEventListener {

    public static final String EXTRA_MODEL_DIR = "model_dir";
    public static final String EXTRA_OBJ_NAME = "obj_name";
    public static final String EXTRA_LABEL = "label";
    public static final String EXTRA_DOC_URI = "doc_uri";

    private static final String TAG = "ArPlace";
    private static final String HOST = "https://appassets.androidplatform.net";
    private static final int REQ_CAM = 9137;
    private static final int REQ_PICK = 9138;

    private File modelDir;
    private String objName;
    private PreviewView previewView;
    private WebView webView;
    private ImageCapture imageCapture;
    private ExecutorService cameraExecutor;
    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private volatile boolean sensorEnabled;
    private long lastPosePush;

    private TextView scaleLabel;
    private SeekBar scaleBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // 云控总闸：云端一票下架（首页入口也会隐藏，这里二次拦截）
        if (!ArFlags.on()) {
            Toast.makeText(this, "AR 实景摆放已被云端关闭", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        cameraExecutor = Executors.newSingleThreadExecutor();
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);

        buildUi();

        if (!resolveSource(getIntent())) {
            // 没有模型时停在选文件界面（不 finish），让用户直接 SAF 选一个
            pickObjFile();
            return;
        }
        startCameraIfAllowed();
    }

    /** 解析模型来源：外部 content:// → Intent 传参。成功返回 true。 */
    private boolean resolveSource(Intent intent) {
        if (intent == null) return false;
        String doc = intent.getStringExtra(EXTRA_DOC_URI);
        if (!TextUtils.isEmpty(doc)) {
            try {
                File imported = importDocument(Uri.parse(doc));
                if (imported != null) {
                    modelDir = imported.getParentFile();
                    objName = imported.getName();
                    loadViewer();
                    return true;
                }
            } catch (Throwable t) {
                Log.w(TAG, "导入外部模型失败", t);
            }
        }
        String dir = intent.getStringExtra(EXTRA_MODEL_DIR);
        String name = intent.getStringExtra(EXTRA_OBJ_NAME);
        if (TextUtils.isEmpty(dir) || TextUtils.isEmpty(name)) return false;
        modelDir = new File(dir);
        File obj = new File(modelDir, name);
        if (!obj.isFile()) return false;
        objName = name;
        loadViewer();
        return true;
    }

    private void startCameraIfAllowed() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            com.mineways.plugin.PluginHooks.requestPermission(this,
                    new String[]{Manifest.permission.CAMERA}, REQ_CAM);
        }
    }

    /** 纯代码建 UI：底层摄像头 + 上层透明 WebView + 尺寸控制条 + 操作按钮。 */
    @SuppressLint("SetJavaScriptEnabled")
    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.setBackgroundColor(Color.BLACK);

        previewView = new PreviewView(this);
        previewView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        previewView.setScaleType(PreviewView.ScaleType.FILL_CENTER);
        previewView.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);
        root.addView(previewView);

        webView = new WebView(this);
        webView.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        webView.setBackgroundColor(Color.TRANSPARENT);
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setDomStorageEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_NO_CACHE);
        webView.setWebViewClient(new ArClient());
        webView.addJavascriptInterface(new JsBridge(), "ArNative");
        root.addView(webView);

        // 顶部提示
        TextView tip = new TextView(this);
        tip.setText("AR 实景摆放 · 单指拖动 / 双指缩放旋转");
        tip.setTextColor(Color.WHITE);
        tip.setTextSize(12);
        tip.setBackgroundColor(Color.parseColor("#99000000"));
        tip.setPadding(16, 12, 16, 12);
        FrameLayout.LayoutParams tipLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tipLp.gravity = android.view.Gravity.TOP;
        tip.setLayoutParams(tipLp);
        root.addView(tip);

        // 底部控制区（尺寸滑块 + 按钮），云控决定各控件是否显示
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(Color.parseColor("#CC141618"));
        controls.setPadding(16, 12, 16, 12);
        FrameLayout.LayoutParams ctrlLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ctrlLp.gravity = android.view.Gravity.BOTTOM;
        controls.setLayoutParams(ctrlLp);

        if (ArFlags.resize()) {
            LinearLayout scaleRow = new LinearLayout(this);
            scaleRow.setOrientation(LinearLayout.HORIZONTAL);
            scaleRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            scaleLabel = new TextView(this);
            scaleLabel.setText("大小 100%");
            scaleLabel.setTextColor(Color.WHITE);
            scaleLabel.setTextSize(12);
            scaleLabel.setMinWidth(120);
            scaleRow.addView(scaleLabel);
            scaleBar = new SeekBar(this);
            scaleBar.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            int maxPct = Math.round(ArFlags.maxScale() * 100);
            int defPct = Math.round(ArFlags.defaultScale() * 100);
            scaleBar.setMax(Math.min(1000, maxPct));
            scaleBar.setProgress(Math.min(scaleBar.getMax(), Math.max(20, defPct)));
            scaleBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    scaleLabel.setText("大小 " + p + "%");
                    if (fromUser) applyScale(p / 100f);
                }
                @Override public void onStartTrackingTouch(SeekBar s) { }
                @Override public void onStopTrackingTouch(SeekBar s) { }
            });
            scaleRow.addView(scaleBar);
            controls.addView(scaleRow);
        }

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.setGravity(android.view.Gravity.CENTER);
        btns.addView(button("选模型", v -> pickObjFile()));
        if (ArFlags.sensor()) {
            android.widget.ToggleButton sensorBtn = new android.widget.ToggleButton(this);
            sensorBtn.setTextOn("视角:跟随");
            sensorBtn.setTextOff("视角:固定");
            sensorBtn.setTextSize(12);
            sensorBtn.setOnCheckedChangeListener((b, on) -> {
                sensorEnabled = on;
                if (on) registerSensor(); else unregisterSensor();
                webView.evaluateJavascript("javascript:window.ArPlace&&window.ArPlace.setSensor(" + on + ")", null);
            });
            btns.addView(sensorBtn);
        }
        btns.addView(button("重置", v -> webView.evaluateJavascript(
                "javascript:window.ArPlace&&window.ArPlace.reset()", null)));
        if (ArFlags.render()) {
            btns.addView(button("生成渲染图", v -> captureRender()));
        }
        controls.addView(btns);
        root.addView(controls);

        setContentView(root);
    }

    private android.widget.Button button(String text, View.OnClickListener l) {
        android.widget.Button b = new android.widget.Button(this);
        b.setText(text);
        b.setTextSize(12);
        b.setMinHeight(44);
        b.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        b.setOnClickListener(l);
        return b;
    }

    private void applyScale(float factor) {
        webView.evaluateJavascript("javascript:window.ArPlace&&window.ArPlace.setScale(" + factor + ")", null);
    }

    private void loadViewer() {
        String url = HOST + "/arviewer/index.html";
        Log.i(TAG, "加载 AR 查看器: " + url + "  模型=" + objName);
        webView.loadUrl(url);
        startCameraIfAllowed();
    }

    private void pickObjFile() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_PICK);
        } catch (Throwable t) {
            Toast.makeText(this, "打不开文件选择器：" + t, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != Activity.RESULT_OK || data == null || data.getData() == null) return;
        try {
            File f = importDocument(data.getData());
            if (f == null) {
                Toast.makeText(this, "读取失败：不是有效的 .obj 文件", Toast.LENGTH_LONG).show();
                return;
            }
            modelDir = f.getParentFile();
            objName = f.getName();
            loadViewer();
        } catch (Throwable t) {
            Toast.makeText(this, "导入失败：" + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** 把 SAF 选中的 content:// 文件复制到私有缓存，返回 File。 */
    private File importDocument(Uri uri) throws IOException {
        String name = "model.obj";
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0 && c.getString(idx) != null) name = c.getString(idx);
            }
        }
        if (!name.toLowerCase(Locale.US).endsWith(".obj")) name += ".obj";
        File dir = new File(getCacheDir(), "arplace");
        if (!dir.exists()) dir.mkdirs();
        File out = new File(dir, name);
        try (InputStream in = getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(out)) {
            if (in == null) return null;
            byte[] buf = new byte[64 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
        }
        return out;
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider p = future.get();
                p.unbindAll();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());
                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build();
                p.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture);
                Log.i(TAG, "摄像头已绑定（后置，含 ImageCapture）");
            } catch (Throwable e) {
                Log.w(TAG, "相机绑定失败：" + e.getMessage(), e);
                Toast.makeText(this, "相机启动失败，仍可查看模型（无实景背景）", Toast.LENGTH_LONG).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_CAM) {
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startCamera();
            else Toast.makeText(this, "未授权相机，将只显示模型", Toast.LENGTH_LONG).show();
        }
    }

    // ---------- 生成渲染图：抓摄像头帧 + 叠加 WebView 透明截图 ----------
    private void captureRender() {
        if (imageCapture == null) {
            Toast.makeText(this, "相机未就绪，无法合成实景渲染图", Toast.LENGTH_SHORT).show();
            return;
        }
        File tmp = new File(getCacheDir(), "ar_cam_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions opts = new ImageCapture.OutputFileOptions.Builder(tmp).build();
        imageCapture.takePicture(opts, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override public void onImageSaved(ImageCapture.OutputFileResults r) {
                        // 让 WebView 吐出当前模型截图（透明 PNG），原生合成
                        webView.evaluateJavascript(
                                "javascript:window.ArPlace&&window.ArPlace.snapshot()",
                                dataUrl -> composeAndSave(tmp, stripJson(dataUrl)));
                    }
                    @Override public void onError(ImageCaptureException e) {
                        Toast.makeText(ArPlaceActivity.this, "抓拍失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static String stripJson(String raw) {
        if (raw == null) return null;
        String s = raw.trim();
        if (s.startsWith("\"")) s = s.substring(1);
        if (s.endsWith("\"")) s = s.substring(0, s.length() - 1);
        return s.replace("\\/", "/").replace("\\n", "\n");
    }

    private void composeAndSave(File camFile, String modelDataUrl) {
        cameraExecutor.execute(() -> {
            try {
                Bitmap cam = BitmapFactory.decodeFile(camFile.getAbsolutePath());
                if (cam == null) throw new IOException("相机帧解码失败");

                // 模型层（WebView 透明截图）尺寸 = 屏幕比例，作为成品画布尺寸
                Bitmap model = null;
                if (modelDataUrl != null && modelDataUrl.contains(",")) {
                    String b64 = modelDataUrl.substring(modelDataUrl.indexOf(',') + 1);
                    byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                    model = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                }
                int w = model != null ? model.getWidth() : cam.getWidth();
                int h = model != null ? model.getHeight() : cam.getHeight();

                // 摄像头帧按 FILL_CENTER 居中裁剪到屏幕比例，还原用户屏幕上看到的背景
                Bitmap bg = centerCrop(cam, w, h);
                Bitmap out = bg.copy(Bitmap.Config.ARGB_8888, true);
                Canvas canvas = new Canvas(out);
                if (model != null) canvas.drawBitmap(model, 0, 0, null);   // 透明模型层叠上去

                saveToGallery(out);
                com.mineways.stats.CreationLedger.record(this,
                        com.mineways.stats.CreationLedger.K_AR_SHOT, "AR 实景渲染图");
                runOnUiThread(() -> Toast.makeText(this, "渲染图已存入相册 AFF_AR", Toast.LENGTH_LONG).show());
            } catch (Throwable e) {
                Log.w(TAG, "合成渲染图失败", e);
                runOnUiThread(() -> Toast.makeText(this, "渲染失败：" + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                if (camFile.exists()) camFile.delete();
            }
        });
    }

    /** 把 src 居中裁剪到目标宽高比并缩放到 dw×dh（模拟 PreviewView 的 FILL_CENTER）。 */
    private static Bitmap centerCrop(Bitmap src, int dw, int dh) {
        float targetRatio = (float) dw / dh;
        int sw = src.getWidth(), sh = src.getHeight();
        int cropW, cropH;
        if ((float) sw / sh > targetRatio) {
            cropH = sh;
            cropW = Math.max(1, Math.round(cropH * targetRatio));
        } else {
            cropW = sw;
            cropH = Math.max(1, Math.round(cropW / targetRatio));
        }
        int left = (sw - cropW) / 2;
        int top = (sh - cropH) / 2;
        Bitmap cropped = Bitmap.createBitmap(src, left, top, cropW, cropH);
        return Bitmap.createScaledBitmap(cropped, dw, dh, true);
    }

    private void saveToGallery(Bitmap bmp) throws IOException {
        String name = "AR_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".png";
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cv.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/AFF_AR");
            cv.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
        if (uri == null) throw new IOException("相册插入失败");
        try (OutputStream os = getContentResolver().openOutputStream(uri)) {
            if (os == null) throw new IOException("无法打开输出流");
            bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            cv.clear();
            cv.put(MediaStore.Images.Media.IS_PENDING, 0);
            getContentResolver().update(uri, cv, null, null);
        }
    }

    // ---------- 模型 / 资源拦截 ----------
    private final class ArClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            try {
                String url = request.getUrl().toString();
                if (!url.startsWith(HOST)) return null;
                String path = url.substring(HOST.length());
                int q = path.indexOf('?');
                if (q >= 0) path = path.substring(0, q);
                if (path.startsWith("/arviewer/")) {
                    String asset = path.substring("/arviewer/".length());
                    InputStream in = getAssets().open("arviewer/" + asset);
                    return okResponse(mimeOf(asset), in);
                }
                if (modelDir != null && path.startsWith("/model/")) {
                    String rel = URLDecoder.decode(path.substring("/model/".length()), "UTF-8");
                    File f = resolveInside(modelDir, rel);
                    if (f == null || !f.isFile()) {
                        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                                new HashMap<String, String>(), null);
                    }
                    return okResponse(mimeOf(rel), new FileInputStream(f));
                }
            } catch (Throwable t) {
                Log.w(TAG, "拦截请求失败", t);
            }
            return null;
        }
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            return true;
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            try { com.mineways.plugin.PluginInjector.applyTo(view.getContext(), view, null, "web:arplace"); } catch (Throwable ignored) {}
            // 页面脚本就绪后注入云控默认倍率（须在 loadModel 之前）
            webView.evaluateJavascript("javascript:window.ArPlace&&window.ArPlace.setDefaultFactor("
                    + ArFlags.defaultScale() + ")", null);
        }
    }

    private static WebResourceResponse okResponse(String mime, InputStream in) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Cache-Control", "no-store");
        headers.put("Access-Control-Allow-Origin", "*");
        return new WebResourceResponse(mime, "utf-8", 200, "OK", headers, in);
    }

    private static File resolveInside(File root, String rel) {
        try {
            File f = new File(root, rel).getCanonicalFile();
            String base = root.getCanonicalPath();
            if (!f.getPath().startsWith(base + File.separator) && !f.getPath().equals(base)) return null;
            return f;
        } catch (Throwable e) {
            return null;
        }
    }

    private static String mimeOf(String name) {
        String n = name.toLowerCase(Locale.US);
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js")) return "application/javascript";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".obj") || n.endsWith(".mtl")) return "text/plain";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".bmp")) return "image/bmp";
        if (n.endsWith(".tga")) return "image/x-tga";
        return "application/octet-stream";
    }

    // ---------- JS 桥 ----------
    private final class JsBridge {
        @JavascriptInterface
        public void enableSensor(boolean on) {
            sensorEnabled = on;
            if (on) registerSensor(); else unregisterSensor();
        }
        @JavascriptInterface
        public void saveShot(String dataUrl) { /* 保留兼容：单存模型层，已改为合成渲染图 */ }
    }

    private void registerSensor() {
        if (sensorManager != null && rotationSensor != null) {
            sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }
    private void unregisterSensor() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!sensorEnabled || event.sensor.getType() != Sensor.TYPE_ROTATION_VECTOR) return;
        long now = System.currentTimeMillis();
        if (now - lastPosePush < 50) return;
        lastPosePush = now;
        float[] r = new float[9];
        SensorManager.getRotationMatrixFromVector(r, event.values);
        float[] o = new float[3];
        SensorManager.getOrientation(r, o);
        webView.evaluateJavascript("javascript:window.ArPlace&&window.ArPlace.setPose("
                + Math.toDegrees(o[0]) + "," + Math.toDegrees(o[1]) + "," + Math.toDegrees(o[2]) + ")", null);
    }
    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) { }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorEnabled) registerSensor();
    }
    @Override
    protected void onPause() {
        unregisterSensor();
        super.onPause();
    }
    @Override
    protected void onDestroy() {
        unregisterSensor();
        if (cameraExecutor != null) cameraExecutor.shutdown();
        if (webView != null) webView.destroy();
        super.onDestroy();
    }

    /** 从 3D 预览页进入（带模型参数）。 */
    public static void open(Context ctx, File modelDir, String objName, String label) {
        Intent i = new Intent(ctx, ArPlaceActivity.class);
        i.putExtra(EXTRA_MODEL_DIR, modelDir.getAbsolutePath());
        i.putExtra(EXTRA_OBJ_NAME, objName);
        if (label != null) i.putExtra(EXTRA_LABEL, label);
        ctx.startActivity(i);
    }

    /** 独立入口：无参数启动，进入后自行 SAF 选模型。 */
    public static void open(Context ctx) {
        ctx.startActivity(new Intent(ctx, ArPlaceActivity.class));
    }
}
