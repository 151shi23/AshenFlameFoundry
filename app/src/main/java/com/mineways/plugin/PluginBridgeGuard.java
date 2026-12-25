package com.mineways.plugin;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.UriPermission;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

import com.zeus.guardlink.GuardLinkCore;
import com.mineways.guardlink.GuardA11y;
import com.mineways.guardlink.GuardApkAudit;
import com.mineways.guardlink.GuardApkReader;
import com.mineways.guardlink.GuardCloudFeatures;
import com.mineways.guardlink.GuardFlags;
import com.mineways.guardlink.GuardOem;
import com.mineways.guardlink.GuardParams;
import com.mineways.guardlink.GuardProbe;
import com.mineways.guardlink.GuardProfiles;
import com.mineways.guardlink.GuardRecents;
import com.mineways.guardlink.GuardRuntime;
import com.mineways.guardlink.GuardService;
import com.mineways.guardlink.GuardShell;
import com.mineways.guardlink.GuardState;
import com.mineways.guardlink.GuardText;
import com.mineways.guardlink.GuardTrust;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 安全守护桥（插件扩展系统通用能力）：给 WeUI 等插件页读取守护状态 / 参数 / 开关 / 嫌疑榜 / 事件流，
 * 并把启停、自检、参数改写、豁免名单、嫌疑处置等动作交回宿主执行。
 *
 * <p>业务逻辑全部复用 {@code com.mineways.guardlink.*} 现有入口，本类只做数据序列化与调用转发。
 * 插件停用后插件页不再显示（宿主接管机制保证回落原生），无需本桥额外处理。</p>
 */
final class PluginBridgeGuard {

    static final int REQ_GUARD_AUDIT = 4204;

    private final PluginBridge h;
    private final Activity act;
    private final Handler main = new Handler(Looper.getMainLooper());

    private volatile JSONObject auditResult;
    private volatile boolean auditRunning;

    PluginBridgeGuard(PluginBridge host) {
        this.h = host;
        this.act = host.act;
    }

    // ---------------------------------------------------------------- 读

    JSONObject state() {
        try {
            JSONObject o = new JSONObject();
            o.put("ok", true);
            o.put("running", GuardRuntime.running());
            o.put("wanted", GuardRuntime.wanted(act));
            o.put("masterOn", GuardFlags.masterOn(act));
            o.put("status", PluginBridge.ns(GuardRuntime.statusLine()));
            o.put("brief", PluginBridge.ns(GuardFlags.brief(act)));
            GuardLinkCore.GuardController c = GuardRuntime.controller();
            o.put("lockdown", c != null && c.lockdown.isActive());
            o.put("confirmState", PluginBridge.ns(GuardRuntime.confirmState()));
            o.put("confirmDeadline", GuardRuntime.confirmDeadline());
            o.put("lastAlarm", PluginBridge.ns(GuardRuntime.lastAlarmText()));
            o.put("appNetCut", PluginBridge.ns(GuardRuntime.appNetCutPkg()));

            JSONObject health = new JSONObject();
            health.put("a11y", GuardProbe.accessibilityEnabled(act));
            health.put("shizukuReady", GuardShell.ready());
            health.put("shizukuInstalled", GuardShell.installed());
            health.put("usage", GuardProbe.usageStatsGranted(act));
            health.put("network", GuardProbe.networkAlive(act));
            o.put("health", health);

            o.put("healState", PluginBridge.ns(GuardRuntime.healState()));
            o.put("healTries", GuardRuntime.healTries());
            o.put("healSuccesses", GuardRuntime.healSuccesses());
            o.put("healStuck", GuardRuntime.healStuck());
            o.put("service", GuardService.running());
            o.put("regen", GuardFlags.regenOn(act));
            o.put("hideTask", GuardFlags.hideTaskOn(act));
            o.put("sysAiOn", GuardFlags.sysAiOn(act));
            o.put("stateDescribe", PluginBridge.ns(GuardState.describe(act)));
            List<String> susp = GuardA11y.suspendedList(act);
            o.put("suspended", new JSONArray(susp == null ? java.util.Collections.<String>emptyList() : susp));
            o.put("signal", PluginBridge.ns(GuardRuntime.signalReport()));
            o.put("localDiff", new JSONArray(GuardParams.localDiff(act)));
            o.put("params", paramsJson());
            o.put("switches", switchesJson());
            o.put("cadence", cadenceJson());
            o.put("verdict", verdictJson());
            o.put("trust", trustJson());
            o.put("logs", logsJson());
            o.put("evidence", evidenceJson());
            o.put("auditRunning", auditRunning);
            JSONObject ar = auditResult;
            o.put("audit", ar == null ? JSONObject.NULL : ar);
            return o;
        } catch (Throwable t) {
            return new JSONObject();
        }
    }

    private JSONArray paramsJson() {
        JSONArray arr = new JSONArray();
        try {
            for (GuardParams.Item it : GuardParams.items()) {
                JSONObject p = new JSONObject();
                p.put("id", it.id);
                p.put("group", it.group);
                p.put("title", it.title);
                p.put("unit", it.unit);
                p.put("min", it.min);
                p.put("max", it.max);
                p.put("step", it.step);
                p.put("cur", it.current());
                p.put("factory", it.factory);
                p.put("note", it.note == null ? "" : it.note);
                p.put("locked", it.cloudPinned());
                arr.put(p);
            }
        } catch (Throwable ignored) {
        }
        return arr;
    }

    private JSONArray switchesJson() {
        JSONArray arr = new JSONArray();
        try {
            for (GuardFlags.Switch s : GuardFlags.switches()) {
                JSONObject o = new JSONObject();
                o.put("key", s.key);
                o.put("title", s.title);
                o.put("note", s.note);
                o.put("on", GuardFlags.flag(act, s.key, s.def));
                o.put("def", s.def);
                o.put("locked", GuardFlags.cloudLocked(act, s.key));
                o.put("source", GuardFlags.source(act, s.key, s.def));
                arr.put(o);
            }
        } catch (Throwable ignored) {
        }
        return arr;
    }

    private JSONObject cadenceJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("auditSec", GuardFlags.auditSeconds(act));
            o.put("stateSec", GuardFlags.stateSeconds(act));
            o.put("auditLocked", GuardFlags.cloudLockedNum(act, "guard_audit_sec"));
            o.put("stateLocked", GuardFlags.cloudLockedNum(act, "guard_state_sec"));
        } catch (Throwable ignored) {
        }
        return o;
    }

    private JSONObject verdictJson() {
        JSONObject o = new JSONObject();
        try {
            GuardLinkCore.SuspectEngine.Verdict v = GuardRuntime.verdict();
            JSONArray ranked = new JSONArray();
            if (v != null) {
                for (GuardLinkCore.SuspectEngine.Suspect s : v.ranked) {
                    if (s.score <= 0 && ranked.length() >= 6) continue;
                    if (ranked.length() >= 12) break;
                    JSONObject item = new JSONObject();
                    item.put("pkg", s.profile.pkg);
                    item.put("score", s.score);
                    item.put("primary", s.isPrimary());
                    ranked.put(item);
                }
            }
            o.put("ranked", ranked);
            o.put("text", PluginBridge.ns(v == null ? "" : verdictText(v)));
            o.put("primary", (v != null && v.primary != null) ? v.primary.profile.pkg : "");
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static String verdictText(GuardLinkCore.SuspectEngine.Verdict v) {
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (GuardLinkCore.SuspectEngine.Suspect s : v.ranked) {
            if (s.score <= 0 && shown >= 6) continue;
            sb.append(GuardText.normalize(s.report()));
            shown++;
            if (shown >= 12) {
                sb.append("…（其余 ").append(v.ranked.size() - shown).append(" 项 0 分未列）\n");
                break;
            }
        }
        sb.append(v.primary == null
                ? "\n主要嫌疑：证据不足，未推举（门槛 " + GuardParams.find("score_min").current() + " 分）"
                : "\n主要嫌疑：" + v.primary.profile.pkg);
        return sb.toString();
    }

    private JSONObject trustJson() {
        JSONObject o = new JSONObject();
        try {
            int evidence = 0, rank = 0, irrev = 0;
            for (GuardTrust.Entry e : GuardTrust.entries()) {
                if (e.level == GuardTrust.Level.EVIDENCE) evidence++;
                else if (e.level == GuardTrust.Level.RANK) rank++;
                else if (e.level == GuardTrust.Level.IRREVERSIBLE) irrev++;
            }
            o.put("evidenceCount", evidence);
            o.put("rankCount", rank);
            o.put("irrevCount", irrev);
            o.put("summary", PluginBridge.ns(GuardTrust.summary(act)));
            o.put("local", new JSONArray(new ArrayList<String>(GuardTrust.localPackages(act))));
        } catch (Throwable ignored) {
        }
        return o;
    }

    private JSONArray logsJson() {
        JSONArray a = new JSONArray();
        try {
            List<String> logs = GuardRuntime.snapshotLogs();
            for (int i = Math.max(0, logs.size() - 60); i < logs.size(); i++) a.put(logs.get(i));
        } catch (Throwable ignored) {
        }
        return a;
    }

    private JSONObject evidenceJson() {
        JSONObject o = new JSONObject();
        try {
            File root = GuardProfiles.evidenceRoot(act);
            o.put("dir", root.getAbsolutePath());
            File[] kids = root.listFiles();
            List<File> dirs = new ArrayList<>();
            if (kids != null) {
                for (File f : kids) if (f.isDirectory()) dirs.add(f);
            }
            o.put("count", dirs.size());
            JSONArray recent = new JSONArray();
            SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.CHINA);
            for (int i = dirs.size() - 1, n = 0; i >= 0 && n < 5; i--, n++) {
                JSONObject d = new JSONObject();
                d.put("name", dirs.get(i).getName());
                d.put("time", fmt.format(new Date(dirs.get(i).lastModified())));
                recent.put(d);
            }
            o.put("recent", recent);
        } catch (Throwable ignored) {
        }
        return o;
    }

    // ---------------------------------------------------------------- 动作

    String act(String action, String arg) {
        try {
            String a = action == null ? "" : action.trim();
            String val = arg == null ? "" : arg.trim();
            switch (a) {
                case "enable": {
                    GuardRuntime.setWanted(act, true);
                    String why = GuardRuntime.enable(act);
                    return okMsgStr(why == null ? "守护已启动" : why, why == null);
                }
                case "disable": {
                    GuardRuntime.setWanted(act, false);
                    GuardRuntime.disable(act);
                    return okMsgStr("已停用守护", true);
                }
                case "selfcheck":
                    return okMsgStr(selfCheck(), true);
                case "dismiss": {
                    GuardLinkCore.GuardController c = GuardRuntime.controller();
                    if (c == null || !c.lockdown.isActive()) return okMsgStr("当前没有生效中的 Lockdown", true);
                    c.humanConfirmDismiss(System.currentTimeMillis());
                    GuardRuntime.settle("按误报解除");
                    return okMsgStr("已按误报解除", true);
                }
                case "confirm_window":
                    return okMsgStr(GuardRuntime.showConfirmWindow(), true);
                case "cancel_crack":
                    return okMsgStr(GuardRuntime.cancelCrack(act), true);
                case "release_lockdown":
                    return okMsgStr(GuardRuntime.releaseLockdown(act), true);
                case "heal_now": {
                    GuardRuntime.selfHealNow(act);
                    String s = GuardRuntime.healState();
                    GuardRuntime.appendLog("👤 手动触发一次自愈：" + s);
                    return okMsgStr(s, true);
                }
                case "open_oem_auto":
                    return okMsgStr(openOem(false), true);
                case "open_oem_battery":
                    return okMsgStr(openOem(true), true);
                case "restore_network": {
                    String pkg = GuardRuntime.appNetCutPkg();
                    if (pkg != null) {
                        String d = GuardShell.restoreAppNet(act, pkg).detail;
                        GuardRuntime.appendLog("🎯 手动恢复精确断网：" + d);
                        GuardRuntime.noteAppNetCut(null);
                        return okMsgStr(d, true);
                    }
                    GuardShell.Result r = GuardShell.restoreNetwork(act);
                    GuardRuntime.appendLog("🌐 手动恢复网络：" + r.detail);
                    GuardLinkCore.GuardController cc = GuardRuntime.controller();
                    if (cc != null && r.ok) cc.networkCut = false;
                    return okMsgStr(r.detail, r.ok);
                }
                case "restore_a11y":
                    return okMsgStr(GuardA11y.restore(act), true);
                case "open_a11y": {
                    try {
                        act.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                        return okMsgStr("在列表里找「安全守护」并打开", true);
                    } catch (Throwable t) {
                        return okMsgStr("这台 ROM 打不开无障碍设置页", false);
                    }
                }
                case "ask_shizuku": {
                    if (GuardShell.ready()) return okMsgStr("Shizuku 已授权", true);
                    boolean ok = GuardShell.requestPermission();
                    return okMsgStr(ok ? "已发起 Shizuku 授权" : "发不起授权请求：Shizuku 没装或没在跑", ok);
                }
                case "grant_usage": {
                    if (GuardProbe.usageStatsGranted(act)) return okMsgStr("已经有使用情况访问权限", true);
                    if (!GuardShell.ready()) {
                        try {
                            act.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                            return okMsgStr("在列表里把本应用打开", true);
                        } catch (Throwable t) {
                            return okMsgStr("这台 ROM 打不开使用情况访问页面", false);
                        }
                    }
                    GuardShell.Result r = GuardShell.grantUsageStats(act);
                    return okMsgStr(r.detail, r.ok);
                }
                case "param_set": {
                    String[] kv = val.split("\\|", 2);
                    if (kv.length < 2) return okMsgStr("参数不完整", false);
                    String why = GuardParams.setLocal(act, kv[0], Long.parseLong(kv[1]));
                    if (why != null) return okMsgStr(why, false);
                    GuardParams.Item it = GuardParams.find(kv[0]);
                    GuardRuntime.appendLog("🎚 " + it.title + " → " + kv[1] + it.unit);
                    return okMsgStr("已更新 " + it.title, true);
                }
                case "param_reset": {
                    GuardParams.clearLocal(act);
                    GuardFlags.clearLocal(act);
                    String s = GuardParams.applyAll(act);
                    GuardRuntime.appendLog("🧹 已恢复出厂：" + s);
                    return okMsgStr("已恢复出厂参数与开关", true);
                }
                case "switch_set": {
                    String[] kv = val.split("\\|", 2);
                    if (kv.length < 2) return okMsgStr("开关参数不完整", false);
                    boolean on = "1".equals(kv[1]) || "true".equalsIgnoreCase(kv[1]);
                    String why = GuardFlags.setLocal(act, kv[0], on);
                    if (why != null) return okMsgStr(why, false);
                    if (GuardFlags.REGEN.equals(kv[0])) {
                        Intent si = new Intent(act, GuardService.class)
                                .setAction(on ? GuardService.ACTION_START : GuardService.ACTION_STOP);
                        act.startService(si);
                    }
                    if (GuardFlags.HIDE_TASK.equals(kv[0])) {
                        GuardRecents.applyTo(act, on);
                    }
                    return okMsgStr("开关已更新", true);
                }
                case "cadence_set": {
                    String[] kv = val.split("\\|", 2);
                    if (kv.length < 2) return okMsgStr("节奏参数不完整", false);
                    boolean isAudit = "guard_audit_sec".equals(kv[0]);
                    int min = isAudit ? 5 : 10, max = isAudit ? 300 : 600;
                    String why = GuardFlags.setLocalNum(act, kv[0], (int) Long.parseLong(kv[1]), min, max);
                    return okMsgStr(why == null ? "运行节奏已更新" : why, why == null);
                }
                case "trust_lookup": {
                    GuardTrust.Entry e = GuardTrust.entryOf(val);
                    JSONObject o = new JSONObject();
                    o.put("ok", true);
                    o.put("pkg", val);
                    o.put("inList", e != null);
                    if (e != null) {
                        o.put("name", e.name);
                        o.put("level", e.level.cn());
                        o.put("source", e.source);
                        o.put("from", e.from);
                    }
                    return o.toString();
                }
                case "trust_add": {
                    String[] kv = val.split("\\|", 2);
                    if (kv.length < 2) return okMsgStr("需要包名和档位", false);
                    String why = GuardTrust.addLocal(act, kv[0], kv[1]);
                    return okMsgStr(why == null ? ("已加入豁免：" + kv[0]) : why, why == null);
                }
                case "trust_remove": {
                    String r = GuardTrust.removeLocal(act, val);
                    return okMsgStr(r == null ? "已移除" : r, r == null || r.startsWith("已") || r.length() > 0);
                }
                case "target": {
                    String[] kv = val.split("\\|", 2);
                    if (kv.length < 2) return okMsgStr("目标参数不完整", false);
                    String pkg = kv[0], op = kv[1];
                    if (!GuardShell.safePkg(pkg)) return okMsgStr("包名不合法", false);
                    if ("freeze".equals(op)) {
                        return okMsgStr(GuardShell.forceStop(act, pkg).detail, true);
                    } else if ("cutnet".equals(op)) {
                        GuardShell.Result r = GuardShell.cutAppNet(act, pkg);
                        if (r.ok) GuardRuntime.noteAppNetCut(pkg);
                        return okMsgStr(r.detail, r.ok);
                    } else if ("restorenet".equals(op)) {
                        GuardShell.Result r = GuardShell.restoreAppNet(act, pkg);
                        GuardRuntime.noteAppNetCut(null);
                        return okMsgStr(r.detail, r.ok);
                    } else if ("uninstall".equals(op)) {
                        if (!GuardFlags.allowUninstall(act)) {
                            return okMsgStr("卸载能力是关的（guard_uninstall）：先到处置里打开", false);
                        }
                        String why = GuardRuntime.userUninstall(pkg);
                        return okMsgStr(why == null ? "已执行卸载并解除保护" : why, why == null);
                    }
                    return okMsgStr("未知动作", false);
                }
                case "reinvestigate": {
                    if (GuardRuntime.controller() == null) return okMsgStr("守护没在跑", false);
                    List<GuardLinkCore.SuspectEngine.AppProfile> ps = new GuardProfiles(act).collect(null);
                    GuardLinkCore.SuspectEngine.Verdict v = GuardLinkCore.SuspectEngine.investigate(ps);
                    String text = verdictText(v);
                    GuardRuntime.appendLog("🔎 手动推举：画像 " + ps.size() + " 个");
                    return okMsgStr(text, true);
                }
                case "installer": {
                    if (!GuardShell.safePkg(val)) return okMsgStr("包名不合法", false);
                    String d = GuardShell.installerOf(act, val).detail;
                    GuardRuntime.appendLog("🔎 安装来源 " + val + "：" + d);
                    return okMsgStr(d.length() > 0 ? d : "查不到", true);
                }
                default:
                    return "{\"ok\":false,\"code\":\"BAD_ACTION\"}";
            }
        } catch (Throwable t) {
            return okMsgStr("执行失败：" + String.valueOf(t.getMessage()), false);
        }
    }

    private String selfCheck() {
        StringBuilder sb = new StringBuilder();
        sb.append("总闸：").append(GuardFlags.masterOn(act) ? "开" : "关（guard_on=0）").append('\n');
        sb.append("无障碍：").append(GuardProbe.accessibilityEnabled(act) ? "已启用" : "未启用").append('\n');
        sb.append("Shizuku：").append(GuardShell.ready() ? "已授权"
                : (GuardShell.installed() ? "已安装未授权" : "未安装")).append('\n');
        sb.append("使用情况访问：").append(GuardProbe.usageStatsGranted(act) ? "可用" : "不可用").append('\n');
        sb.append("网络当前：").append(GuardProbe.networkAlive(act) ? "通" : "断").append('\n');
        sb.append("常驻服务：").append(GuardService.running() ? "在跑" : "没在跑")
                .append("（再生开关 ").append(GuardFlags.regenOn(act) ? "开" : "关").append("）\n");
        sb.append("无障碍自愈：").append(GuardRuntime.healState()).append('\n');
        sb.append("触发前提：").append(GuardRuntime.signalReport()).append('\n');
        sb.append("参数：").append(GuardParams.applyAll(act)).append('\n');
        sb.append("状态盘：").append(GuardState.describe(act));
        GuardRuntime.appendLog("🔎 自检：" + GuardText.flat(sb.toString()));
        return sb.toString();
    }

    private String openOem(boolean battery) {
        try {
            GuardOem.Page hit = GuardOem.probe(battery ? GuardOem.BATTERY : GuardOem.AUTOSTART,
                    new GuardOem.Tester() {
                        @Override
                        public boolean tryStart(GuardOem.Page p) {
                            try {
                                Intent it = new Intent();
                                if (p.action != null && p.action.length() > 0) {
                                    it.setAction(p.action);
                                    if (GuardOem.ACTION_APP_DETAILS.equals(p.action)) {
                                        it.setData(Uri.fromParts("package", act.getPackageName(), null));
                                    }
                                } else {
                                    it.setComponent(new ComponentName(p.pkg, p.cls));
                                }
                                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                                act.startActivity(it);
                                return true;
                            } catch (Throwable t) {
                                return false;
                            }
                        }
                    });
            if (hit == null) return "没能打开厂商自启动/省电页，请到「设置 → 应用」里手动放行";
            return "已请求打开：" + hit.describe();
        } catch (Throwable t) {
            return "打开失败：" + t.getMessage();
        }
    }

    private static String okMsgStr(String msg, boolean ok) {
        return okMsg(msg, ok).toString();
    }

    private static JSONObject okMsg(String msg, boolean ok) {
        JSONObject o = new JSONObject();
        try {
            o.put("ok", ok);
            o.put("message", msg == null ? "" : msg);
            o.put("text", msg == null ? "" : msg);
        } catch (Throwable ignored) {
        }
        return o;
    }

    // ---------------------------------------------------------------- APK 体检

    void pickAudit() {
        auditRunning = true;
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            act.startActivityForResult(i, REQ_GUARD_AUDIT);
        } catch (Throwable t) {
            auditRunning = false;
            auditResult = okMsg("没有可用的文件选择器", false);
        }
    }

    void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode != REQ_GUARD_AUDIT) return;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            auditRunning = false;
            auditResult = okMsg("已取消选择", false);
            return;
        }
        final Uri uri = data.getData();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final GuardApkAudit.Meta m = GuardApkReader.read(act.getApplicationContext(), uri);
                    final GuardApkAudit.Report r = GuardApkAudit.audit(m, GuardCloudFeatures.load());
                    JSONObject o = new JSONObject();
                    o.put("ok", true);
                    o.put("headline", r.headline());
                    o.put("score", r.score);
                    o.put("report", r.report(m));
                    auditResult = o;
                } catch (Throwable t) {
                    auditResult = okMsg("体检失败：" + t.getMessage(), false);
                } finally {
                    auditRunning = false;
                }
            }
        }, "guard-audit").start();
    }
}
