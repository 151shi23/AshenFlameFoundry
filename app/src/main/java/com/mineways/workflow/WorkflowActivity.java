package com.mineways.workflow;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import com.mineways.jobs.Job;
import com.mineways.jobs.JobCenter;
import com.mineways.jobs.JobCenterActivity;
import com.mineways.jobs.JobSpec;
import com.mineways.kit.FeedbackKit;
import com.mineways.localfeat.LocalFeatures;
import com.mineways.ui.MwViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Hosts the packaged editor. File permissions and job execution stay on the Android side. */
public final class WorkflowActivity extends Activity {
    private static final String DOMAIN = "workflow.mineways.invalid";
    private static final String ASSETS = "/assets/workflow/";
    private static final String PAGE = "https://" + DOMAIN + ASSETS + "index.html";
    private static final int PICK_INPUT = 1;
    private static final int PICK_OUTPUT = 2;

    private final ArrayList<Uri> inputs = new ArrayList<>();
    private final ArrayList<String> inputNames = new ArrayList<>();
    private final ExecutorService fileNames = Executors.newSingleThreadExecutor();
    private final JobCenter.Listener listener = this::sendRun;
    private SharedPreferences prefs;
    private WebView web;
    private boolean ready;
    private String pendingExport;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!checkEnabled()) return;
        prefs = getSharedPreferences("workflow_center", MODE_PRIVATE);
        if (state != null) {
            ArrayList<Uri> restored = state.getParcelableArrayList("inputs");
            if (restored != null) inputs.addAll(restored);
            pendingExport = state.getString("pendingExport");
        }
        createEditor();
        readInputNames();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (prefs != null) JobCenter.addListener(listener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs == null || !checkEnabled()) return;
        sendTheme();
        sendRun();
    }

    @Override
    protected void onStop() {
        JobCenter.removeListener(listener);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        ready = false;
        fileNames.shutdownNow();
        if (web != null) {
            web.removeJavascriptInterface("WorkflowHost");
            if (web.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) web.getParent()).removeView(web);
            }
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putParcelableArrayList("inputs", inputs);
        state.putString("pendingExport", pendingExport);
        super.onSaveInstanceState(state);
    }

    private boolean checkEnabled() {
        if (LocalFeatures.on(this, LocalFeatures.find("workflow"))) return true;
        FeedbackKit.toast(this, "工作流中心未启用");
        finish();
        return false;
    }

    private void createEditor() {
        WebViewAssetLoader loader = new WebViewAssetLoader.Builder().setDomain(DOMAIN)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        web = new WebView(this);
        web.setBackgroundColor(MwViews.bg(this));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setTextZoom(Math.round(getResources().getConfiguration().fontScale * 100));
        web.getSettings().setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri url = request.getUrl();
                String path = url.getPath();
                if ("https".equals(url.getScheme()) && DOMAIN.equals(url.getAuthority())
                        && ((ASSETS + "index.html").equals(path) || (ASSETS + "editor.css").equals(path)
                        || (ASSETS + "editor.js").equals(path))) {
                    WebResourceResponse local = loader.shouldInterceptRequest(url);
                    if (local != null) return local;
                }
                return new WebResourceResponse("text/plain", "UTF-8", 403, "Blocked",
                        Collections.emptyMap(), new ByteArrayInputStream(new byte[0]));
            }
        });
        // Only the three bundled resources can load; the bridge never accepts file URIs or arbitrary JS.
        web.addJavascriptInterface(new EditorBridge(), "WorkflowHost");
        setContentView(web);
        web.loadUrl(PAGE);
    }

    private final class EditorBridge {
        @JavascriptInterface public void send(String text) {
            if (text == null || text.length() > 16_384) return;
            runOnUiThread(() -> {
                if (web == null || isFinishing()) return;
                try {
                    handle(new JSONObject(text));
                } catch (JSONException | IllegalArgumentException error) {
                    FeedbackKit.toast(WorkflowActivity.this, "工作流参数无效");
                }
            });
        }
    }

    private void handle(JSONObject message) throws JSONException {
        String action = message.getString("action");
        if ("ready".equals(action)) {
            ready = true;
            sendCatalog();
            sendDraft();
            sendTheme();
            sendInputs();
            sendRun();
            return;
        }
        if (!ready || !checkEnabled()) return;
        switch (action) {
            case "back": finish(); break;
            case "pick": openPicker(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), PICK_INPUT); break;
            case "edit": saveDraft(WorkflowStep.decode(message.getJSONArray("steps"))); break;
            case "applyTemplate": applyTemplate(WorkflowStep.decode(message.getJSONArray("steps"))); break;
            case "saveTemplate": saveTemplate(message.getString("name")); break;
            case "loadTemplate": loadTemplate(message.getString("key")); break;
            case "deleteTemplate": deleteTemplate(message.getString("key")); break;
            case "run": startNew(); break;
            case "retry": submit(new JSONObject(prefs.getString("run", "")), true); break;
            case "cancel": cancel(); break;
            case "export": chooseOutput(); break;
            case "jobs": startActivity(new Intent(this, JobCenterActivity.class)); break;
        }
    }

    private void openPicker(Intent intent, int request) {
        try {
            startActivityForResult(intent, request);
        } catch (android.content.ActivityNotFoundException error) {
            if (request == PICK_OUTPUT) pendingExport = null;
            FeedbackKit.toast(this, "找不到系统文件选择器");
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_OUTPUT) {
            String workspace = pendingExport;
            pendingExport = null;
            if (result == RESULT_OK && data != null && workspace != null && isDocument(data.getData())) {
                export(workspace, data.getData());
            }
            return;
        }
        if (request != PICK_INPUT || result != RESULT_OK || data == null) return;
        Set<Uri> picked = new LinkedHashSet<>();
        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int index = 0; index < clip.getItemCount(); index++) {
                Uri uri = clip.getItemAt(index).getUri();
                if (isDocument(uri)) picked.add(uri);
            }
        }
        if (isDocument(data.getData())) picked.add(data.getData());
        if (picked.isEmpty() || picked.size() > WorkflowRun.MAX_INPUTS) {
            FeedbackKit.toast(this, "请选择 1–" + WorkflowRun.MAX_INPUTS + " 个文件");
            return;
        }
        inputs.clear();
        inputs.addAll(picked);
        readInputNames();
    }

    private static boolean isDocument(Uri uri) {
        return uri != null && "content".equals(uri.getScheme());
    }

    private void readInputNames() {
        inputNames.clear();
        sendInputs();
        if (inputs.isEmpty()) return;
        List<Uri> snapshot = new ArrayList<>(inputs);
        android.content.ContentResolver resolver = getContentResolver();
        fileNames.execute(() -> {
            List<String> names = new ArrayList<>();
            for (Uri uri : snapshot.subList(0, Math.min(8, snapshot.size()))) {
                if (Thread.currentThread().isInterrupted()) return;
                String name = "文件 " + (names.size() + 1);
                try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) name = cursor.getString(0);
                } catch (RuntimeException ignored) {
                    // Some document providers do not expose display names.
                }
                names.add(name);
            }
            runOnUiThread(() -> {
                if (web == null || !snapshot.equals(inputs)) return;
                inputNames.clear();
                inputNames.addAll(names);
                sendInputs();
            });
        });
    }

    private List<WorkflowStep> draft() throws JSONException {
        return WorkflowStep.decode(new JSONArray(prefs.getString("draft", "[]")));
    }

    private void saveDraft(List<WorkflowStep> steps) throws JSONException {
        prefs.edit().putString("draft", WorkflowStep.encode(steps).toString()).apply();
    }

    private Set<String> names() {
        return new LinkedHashSet<>(prefs.getStringSet("templates", Collections.emptySet()));
    }

    private void saveTemplate(String rawName) throws JSONException {
        String name = rawName.trim();
        List<WorkflowStep> steps = draft();
        if (name.isEmpty() || name.length() > 40 || steps.isEmpty()) {
            FeedbackKit.toast(this, "请输入模板名称并添加至少一个步骤");
            return;
        }
        String value = WorkflowStep.encode(steps).toString();
        Runnable save = () -> {
            Set<String> keys = names();
            keys.add(name);
            prefs.edit().putString("template:" + name, value).putStringSet("templates", keys).apply();
            sendCatalog();
            FeedbackKit.toast(this, "已保存模板");
        };
        if (names().contains(name)) FeedbackKit.confirm(this, "替换同名模板？", name, "替换", save);
        else save.run();
    }

    private void loadTemplate(String key) throws JSONException {
        if (names().contains(key)) {
            applyTemplate(WorkflowStep.decode(new JSONArray(prefs.getString("template:" + key, "[]"))));
        }
    }

    private void applyTemplate(List<WorkflowStep> steps) throws JSONException {
        if (draft().isEmpty()) {
            saveDraft(steps);
            sendDraft();
            return;
        }
        FeedbackKit.confirm(this, "加载模板？", "当前编辑的步骤将被替换，已选文件保留。", "加载", () -> {
            try {
                saveDraft(steps);
                sendDraft();
            } catch (JSONException error) {
                FeedbackKit.toast(this, "无法加载模板");
            }
        });
    }

    private void deleteTemplate(String key) {
        if (!names().contains(key)) return;
        FeedbackKit.confirm(this, "删除模板？", key, "删除", () -> {
            Set<String> keys = names();
            keys.remove(key);
            prefs.edit().remove("template:" + key).putStringSet("templates", keys).apply();
            sendCatalog();
        });
    }

    private void sendCatalog() {
        JSONArray catalog = new JSONArray();
        for (WorkflowStep.Kind kind : WorkflowStep.Kind.values()) {
            catalog.put(json("id", kind.name(), "title", kind.title, "description", kind.description,
                    "options", new JSONArray(Arrays.asList(kind.options))));
        }
        ArrayList<String> templates = new ArrayList<>(names());
        Collections.sort(templates, String.CASE_INSENSITIVE_ORDER);
        send("catalog", json("steps", catalog, "templates", new JSONArray(templates), "limit", WorkflowStep.MAX_STEPS));
    }

    private void sendDraft() {
        try {
            send("draft", WorkflowStep.encode(draft()));
        } catch (JSONException | IllegalArgumentException error) {
            send("draft", new JSONArray());
            FeedbackKit.toast(this, "上次的流程草稿无法读取");
        }
    }

    private void sendInputs() {
        send("inputs", json("count", inputs.size(), "names", new JSONArray(inputNames)));
    }

    private void sendTheme() {
        MwViews.Style style = MwViews.style(this);
        send("theme", json("dark", style.dark, "glass", style.glass, "radius", style.radiusDp,
                "background", css(MwViews.bg(this)), "text", css(MwViews.text(this)),
                "secondary", css(MwViews.text2(this)), "surface", css(MwViews.surface(this)),
                "border", css(MwViews.hairline(this)), "accent", css(style.accent),
                "onAccent", css(MwViews.onColor(style.accent)), "warning", css(MwViews.danger(this))));
    }

    private static String css(int color) {
        return String.format(Locale.ROOT, "rgba(%d,%d,%d,%.3f)", android.graphics.Color.red(color),
                android.graphics.Color.green(color), android.graphics.Color.blue(color),
                android.graphics.Color.alpha(color) / 255.0);
    }

    private static JSONObject json(Object... fields) {
        JSONObject result = new JSONObject();
        try {
            for (int index = 0; index < fields.length; index += 2) {
                result.put((String) fields[index], fields[index + 1]);
            }
        } catch (JSONException error) {
            throw new IllegalArgumentException(error);
        }
        return result;
    }

    private void send(String event, Object data) {
        if (!ready || web == null) return;
        String message = json("event", event, "data", data).toString();
        web.evaluateJavascript("window.workflowReceive(JSON.parse(" + JSONObject.quote(message) + "))", null);
    }

    private void startNew() throws JSONException {
        if (busy() || inputs.isEmpty()) return;
        List<WorkflowStep> steps = draft();
        if (steps.isEmpty()) return;
        JSONArray files = new JSONArray();
        for (Uri input : inputs) files.put(input.toString());
        JSONObject plan = new JSONObject().put("workspace", UUID.randomUUID().toString())
                .put("files", files).put("steps", WorkflowStep.encode(steps));
        if (prefs.contains("run")) {
            FeedbackKit.confirm(this, "开始新工作流？", "会替换临时处理结果，已保存的 ZIP 不受影响。", "开始", () -> {
                try {
                    submit(plan, false);
                } catch (JSONException error) {
                    FeedbackKit.toast(this, "无法读取工作流配置");
                }
            });
        } else {
            submit(plan, false);
        }
    }

    private void submit(JSONObject plan, boolean retry) throws JSONException {
        if (busy()) return;
        Context app = getApplicationContext();
        String workspace = plan.getString("workspace");
        List<WorkflowStep> steps = WorkflowStep.decode(plan.getJSONArray("steps"));
        List<Uri> runInputs = new ArrayList<>();
        JSONArray files = plan.getJSONArray("files");
        for (int index = 0; index < files.length(); index++) runInputs.add(Uri.parse(files.getString(index)));
        String id = JobCenter.submit(new JobSpec(WorkflowRun.KIND, retry ? "工作流重试" : "工作流中心", job -> {
            if (!retry) WorkflowRun.removeOldRuns(app, workspace);
            new WorkflowRun(app, workspace, steps, job).run(runInputs, steps);
        }).detail(runInputs.size() + " 个输入 · " + steps.size() + " 个步骤"));
        if (id == null) {
            FeedbackKit.toast(this, "后台任务未启用，无法运行");
            return;
        }
        prefs.edit().putString("run", plan.toString()).putString("workspace", workspace)
                .putString("job", id).remove("export").apply();
        sendRun();
    }

    private void chooseOutput() {
        if (busy() || !archiveReady()) return;
        pendingExport = prefs.getString("workspace", null);
        openPicker(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_OUTPUT);
    }

    private void export(String workspace, Uri destination) {
        if (busy() || !workspace.equals(prefs.getString("workspace", null))) return;
        if (!DocumentsContract.isTreeUri(destination)) {
            FeedbackKit.toast(this, "请选择可写入的文件夹");
            return;
        }
        Context app = getApplicationContext();
        File zip = WorkflowRun.archive(app, workspace);
        if (!zip.isFile()) {
            FeedbackKit.toast(this, "临时 ZIP 已不存在，请重新运行");
            return;
        }
        String name = "烬火工作流-" + new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.ROOT)
                .format(new Date()) + ".zip";
        String id = JobCenter.submit(new JobSpec("workflow_export", "保存工作流 ZIP",
                job -> WorkflowRun.saveZip(app, zip, destination, name, job)));
        if (id == null) FeedbackKit.toast(this, "后台任务未启用，未能保存 ZIP");
        else prefs.edit().putString("export", id).apply();
        sendRun();
    }

    private Job job(String key) {
        String id = prefs.getString(key, null);
        return id == null ? null : JobCenter.get(id);
    }

    private static boolean active(Job job) {
        return job != null && job.active();
    }

    private boolean busy() {
        return active(job("job")) || active(job("export"));
    }

    private boolean archiveReady() {
        String workspace = prefs.getString("workspace", null);
        return workspace != null && WorkflowRun.archive(this, workspace).isFile();
    }

    private void cancel() {
        Job save = job("export");
        Job run = job("job");
        if (active(save)) JobCenter.cancel(save.id);
        else if (active(run)) JobCenter.cancel(run.id);
    }

    private void sendRun() {
        if (!ready) return;
        Job run = job("job");
        Job save = job("export");
        boolean running = active(run) || active(save);
        boolean hasRun = prefs.contains("run");
        boolean archive = archiveReady();
        Job current = active(save) ? save : run;
        String detail = run == null ? (hasRun ? "运行记录已清理" : "还没有运行记录") : run.message;
        if (!running && archive) detail = "处理完成，ZIP 已就绪";
        if (save != null) detail += "\n保存 ZIP：" + save.message;
        if (!running && !archive && run != null && Job.DONE.equals(run.state)) detail = "临时结果已清理";
        send("run", json("active", running, "archive", archive && !running, "retry", hasRun && !running && !archive,
                "percent", current == null ? -1 : current.percent(), "detail", detail));
    }
}
