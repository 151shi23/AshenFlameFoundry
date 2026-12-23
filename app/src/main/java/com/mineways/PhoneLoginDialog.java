package com.mineways;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.mineways.cloud.LoginPolicy;

/**
 * 手机号 + 短信验证码登录 —— <b>酷狗主用、网易云备用，同一张面板</b>。
 *
 * <p><b>默认且强制走酷狗</b>：面板上没有手动切换通道的入口 —— 用户看到的只有「手机号登录」，
 * 底下固定是酷狗。只有当酷狗<b>停摆</b>（签名过期、当日额度用完、人机验证过不去、系统错误、
 * 网络不通）时，代码才自动切到网易云并把原因写在状态行上，用户不需要做任何选择。
 *
 * <p>为什么还留网易云：酷狗停摆时如果直接报错，用户就被卡死了；切一条通道能把登录这件事做完。
 * 两条通道拿到的都是那个平台<b>真实的登录态</b>（酷狗 token+userid / 网易云 MUSIC_U），
 * 落库按 provider 分档存（{@link LoginPolicy#KUGOU} / {@link LoginPolicy#NETEASE}），
 * 门禁那边照样能按档写规则（{@code gate=login:kugou}、{@code wl:netease}）。
 *
 * <p>冷却：同一号码 120 秒一条，<b>按 provider 各算各的</b>（两家是两套限流），
 * 时间戳写进 SharedPreferences，关面板、杀进程重进都接着倒计时；
 * 真正的拦截在 {@link KugouAuth#sendCode} / {@link NeteaseAuth#sendCode} 里，界面只是显示剩余秒数。
 */
public final class PhoneLoginDialog {

    /** 登录成功。回调里给的是已经写进 {@link Identities} 的那份账号。 */
    public interface Callback {
        void onLoggedIn(Identities.Account account);
    }

    /** 0 = 酷狗（主），1 = 网易云（备）。 */
    private static final int KUGOU = 0;
    private static final int NETEASE = 1;
    private static final String[] TAG = {"kugou", "netease"};
    private static final String[] LABEL = {"酷狗", "网易云 · 备用"};

    private static final String PREFS = "phone_login";
    private static final String K_MOBILE = "last_mobile";
    /** 每个 provider + 号码上次下发的时间戳：{@code sent_at_<tag>_<号码>}。 */
    private static final String K_SENT_PREFIX = "sent_at_";

    /**
     * 「为什么用酷狗 / 网易云账号登录」的官方说明。
     *
     * <p>口径：只说「复用平台已实名的账号体系 + 平台下发短信验证码」，
     * 不描述技术实现细节。用户关心的是「凭什么要我的音乐账号」「密码会不会被拿走」，
     * 这两点说清楚就够了。
     */
    private static final String WHY_TEXT =
            "本应用不单独运营账号体系，身份验证复用酷狗音乐 / 网易云音乐已有的账号，"
            + "验证码由平台直接下发并校验。\n\n"
            + "· 免注册：您不需要为工具再记一套账号密码；\n"
            + "· 更安全：全程不接触、不存储您的密码，仅使用一次性的短信验证码；\n"
            + "· 可撤销：随时可在应用内退出，或在平台侧修改密码、退出登录，使本地凭证立即失效。\n\n"
            + "登录后本应用仅保存平台返回的账号昵称与唯一 ID（酷狗 userid / 网易云 userId），"
            + "用于识别身份与匹配授权名单，不读取您的歌单、听歌记录等其他数据。\n\n"
            + "同一手机号在同一时间只会绑定一个通道：酷狗通道不可用时会自动切换到网易云，"
            + "切换即替换，不会同时保留两份登录态。";

    private static final int TEXT = 0xFFEDEDED;
    private static final int DIM = 0xFF8A9099;
    private static final int ACCENT = 0xFFFFFFFF;
    private static final int OK_GREEN = 0xFF7DE08A;
    private static final int ERR_RED = 0xFFFF8A80;
    private static final int LINE = 0x1FFFFFFF;

    private PhoneLoginDialog() {
    }

    /** 两家 Result 结构不同，这里抹平成一份，界面只写一套渲染。 */
    private static final class Out {
        boolean ok;
        String message = "";
        String token = "";
        String uid = "";
        String name = "";
        String avatar = "";
        String mobile = "";
        /** 通道本身不可用（不是用户填错），界面据此自动切到另一家。 */
        boolean channelDown;
    }

    public static void show(final Activity activity, final Callback cb) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(true);

        final boolean weui = ThemeDialogKit.isFlat(activity);
        final int TEXT_C = weui ? ThemeDialogKit.text(activity) : TEXT;
        final int DIM_C = weui ? ThemeDialogKit.dim(activity) : DIM;
        final int ACCENT_C = weui ? ThemeDialogKit.accent(activity) : ACCENT;
        final int OK_C = weui ? ThemeDialogKit.ok(activity) : OK_GREEN;
        final int ERR_C = weui ? ThemeDialogKit.danger(activity) : ERR_RED;
        final int pad = dp(activity, 20);
        final SharedPreferences sp = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        if (weui) {
            root.setPadding(0, 0, 0, 0);
            root.setBackground(ThemeDialogKit.card(activity));
            ThemeDialogKit.clipCard(root);
        } else {
            root.setPadding(pad, pad, pad, pad);
            root.setBackground(com.mineways.ui.MwViews.glass(
                    activity, com.mineways.ui.MwViews.style(activity), 18, 0xFF141821, root));
        }

        TextView head = weui ? ThemeDialogKit.title(activity, "手机号登录") : new TextView(activity);
        if (!weui) {
            head.setText("手机号登录");
            head.setTextSize(16);
            head.setTypeface(Typeface.DEFAULT_BOLD);
            head.setTextColor(TEXT_C);
        }
        root.addView(head);

        TextView tip = new TextView(activity);
        tip.setText("使用酷狗账号验证身份：平台下发短信验证码，本应用不接触密码。");
        tip.setTextSize(weui ? 14 : 12);
        tip.setTextColor(DIM_C);
        if (weui) tip.setGravity(Gravity.CENTER);
        tip.setLineSpacing(dp(activity, 4), 1f);
        tip.setPadding(0, dp(activity, 8), 0, dp(activity, 10));
        root.addView(tip);

        // ---- 说明：为什么用酷狗 / 网易云账号登录（默认收起，点开看全文） ----
        final TextView why = new TextView(activity);
        why.setText("为什么用酷狗 / 网易云账号登录？");
        why.setTextSize(12);
        why.setTextColor(weui ? ThemeDialogKit.accent(activity) : 0xFF9BC7FF);
        why.setPadding(0, 0, 0, dp(activity, 2));
        why.setClickable(true);
        root.addView(why);

        final TextView whyBody = new TextView(activity);
        whyBody.setText(WHY_TEXT);
        whyBody.setTextSize(11.5f);
        whyBody.setTextColor(DIM_C);
        whyBody.setLineSpacing(dp(activity, 3), 1f);
        whyBody.setPadding(0, dp(activity, 4), 0, dp(activity, 8));
        whyBody.setVisibility(View.GONE);
        root.addView(whyBody);
        why.setOnClickListener(v -> whyBody.setVisibility(
                whyBody.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        // ---- 通道：固定酷狗。用户不能手动切，只有酷狗停摆时才由代码切到网易云 ----
        final int[] provider = {KUGOU};
        final TextView chan = new TextView(activity);
        chan.setTextSize(12);
        chan.setTypeface(Typeface.DEFAULT_BOLD);
        chan.setTextColor(DIM_C);
        chan.setPadding(0, 0, 0, dp(activity, 8));
        root.addView(chan);

        // ---- 手机号 ----
        final EditText mobile = input(activity, "手机号（11 位）", weui);
        mobile.setInputType(InputType.TYPE_CLASS_PHONE);
        String last = sp.getString(K_MOBILE, "");
        if (last.length() > 0) {
            mobile.setText(last);
            mobile.setSelection(last.length());
        }
        root.addView(mobile);

        // ---- 验证码 + 获取 ----
        final EditText code = input(activity, "短信里的验证码", weui);
        code.setInputType(InputType.TYPE_CLASS_NUMBER);
        final TextView send = new TextView(activity);
        send.setText("获取验证码");
        send.setTextSize(13);
        send.setTypeface(Typeface.DEFAULT_BOLD);
        send.setTextColor(ACCENT_C);
        send.setPadding(dp(activity, 12), dp(activity, 10), 0, dp(activity, 10));
        send.setClickable(true);

        final LinearLayout codeRow = new LinearLayout(activity);
        codeRow.setOrientation(LinearLayout.HORIZONTAL);
        codeRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        codeLp.topMargin = dp(activity, 8);
        codeRow.addView(code, codeLp);
        codeRow.addView(send);
        root.addView(codeRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final TextView status = new TextView(activity);
        status.setTextSize(12);
        status.setTextColor(ERR_C);
        status.setPadding(0, dp(activity, 10), 0, 0);
        status.setVisibility(View.GONE);
        status.setTextIsSelectable(true);
        root.addView(status);

        // ---- 按钮 ----
        final TextView submit = new TextView(activity);
        submit.setText("登录");
        submit.setTextSize(15);
        submit.setTypeface(Typeface.DEFAULT_BOLD);
        submit.setTextColor(weui ? ThemeDialogKit.onAccent(activity) : ACCENT_C);
        submit.setGravity(Gravity.CENTER);
        submit.setPadding(0, dp(activity, 14), 0, dp(activity, 6));
        if (weui) submit.setBackground(ThemeDialogKit.primaryButton(activity));
        submit.setClickable(true);
        root.addView(submit);

        TextView cancel = new TextView(activity);
        cancel.setText("取消");
        cancel.setTextSize(13);
        cancel.setTextColor(DIM_C);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, dp(activity, 6), 0, 0);
        cancel.setClickable(true);
        cancel.setOnClickListener(v -> dialog.dismiss());
        root.addView(cancel);

        // ---- 冷却：同号 120 秒一条，两家各算各的 ----
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable tick = new Runnable() {
            @Override
            public void run() {
                if (!dialog.isShowing()) {
                    return;
                }
                final String m = mobile.getText().toString().trim();
                int left = cooldownLeft(provider[0], m);
                if (left <= 0) {
                    send.setText("获取验证码");
                    send.setEnabled(true);
                    return;
                }
                send.setText("重发 " + left + "s");
                send.setEnabled(false);
                handler.postDelayed(this, 500);
            }
        };

        final Runnable applyProvider = new Runnable() {
            @Override
            public void run() {
                boolean k = provider[0] == KUGOU;
                chan.setText(k ? "通道：酷狗（默认）" : "通道：网易云 · 酷狗通道暂不可用");
                chan.setTextColor(k ? DIM_C : (weui ? ThemeDialogKit.warn(activity) : 0xFFFFC46B));
                tip.setText(k
                        ? "使用酷狗账号验证身份：平台下发短信验证码，本应用不接触密码。"
                        : "酷狗通道暂时不可用，已自动切换到网易云。使用网易云账号验证身份，流程相同。");
                handler.removeCallbacks(tick);
                if (cooldownLeft(provider[0], mobile.getText().toString().trim()) > 0) {
                    handler.post(tick);
                } else {
                    send.setText("获取验证码");
                    send.setEnabled(true);
                }
                status.setVisibility(View.GONE);
            }
        };

        // 换号码要立刻反映那个号码自己的剩余时间
        mobile.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!dialog.isShowing()) {
                    return;
                }
                handler.removeCallbacks(tick);
                if (cooldownLeft(provider[0], s.toString().trim()) > 0) {
                    handler.post(tick);
                } else {
                    send.setText("获取验证码");
                    send.setEnabled(true);
                }
            }
        });

        send.setOnClickListener(v -> {
            final String m = mobile.getText().toString().trim();
            if (!KugouAuth.looksLikeMobile(m)) {
                show(status, "手机号要 11 位、1 开头", ERR_C);
                return;
            }
            int wait = cooldownLeft(provider[0], m);
            if (wait > 0) {
                show(status, "同一个号码 120 秒只能发一条，还要等 " + wait + " 秒", ERR_C);
                handler.removeCallbacks(tick);
                handler.post(tick);
                return;
            }
            final int p = provider[0];
            sp.edit().putString(K_MOBILE, m).apply();
            send.setEnabled(false);
            send.setText("发送中…");
            status.setVisibility(View.GONE);
            new Thread(() -> {
                Out r = send(p, m);
                int used = p;
                boolean moved = false;
                // 通道本身不可用（人机验证 / 当天额度 / 签名过期 / 网络不通）→ 自动路由到另一家再试一次。
                // 只在「另一家这个号码没在冷却」时切，避免两边一起打。
                if (!r.ok && r.channelDown) {
                    int other = p == KUGOU ? NETEASE : KUGOU;
                    if (cooldownLeft(other, m) == 0) {
                        Out r2 = send(other, m);
                        if (r2.ok || !r2.channelDown) {
                            r = r2;
                            used = other;
                            moved = true;
                        }
                    }
                }
                final Out fr = r;
                final int fused = used;
                final boolean fmoved = moved;
                activity.runOnUiThread(() -> {
                    if (!dialog.isShowing()) {
                        return;
                    }
                    if (fmoved) {
                        provider[0] = fused;
                        applyProvider.run();
                    }
                    handler.removeCallbacks(tick);
                    if (fr.ok) {
                        long at = sentAt(fused, m);
                        sp.edit().putLong(K_SENT_PREFIX + TAG[fused] + "_" + m,
                                at > 0 ? at : System.currentTimeMillis()).apply();
                        String okMsg = (fmoved ? "已自动切到" + LABEL[fused] + "通道：" : "") + fr.message;
                        if (fused == NETEASE) {
                            // 网易云短信偶发「受理但不送达」，先把预期说清楚，别让用户干等
                            okMsg += "；若 60 秒内未收到，点顶部切回酷狗";
                        }
                        show(status, okMsg, OK_C);
                        handler.post(tick);
                        code.requestFocus();
                        return;
                    }
                    show(status, fr.message, ERR_C);
                    if (cooldownLeft(fused, m) > 0) {
                        handler.post(tick);
                    } else {
                        send.setEnabled(true);
                        send.setText("获取验证码");
                    }
                });
            }, "phone-send-code").start();
        });

        submit.setOnClickListener(v -> {
            final String m = mobile.getText().toString().trim();
            final String cd = code.getText().toString().trim();
            if (!KugouAuth.looksLikeMobile(m)) {
                show(status, "手机号要 11 位、1 开头", ERR_C);
                return;
            }
            if (cd.length() < 4) {
                show(status, "请填短信里收到的验证码（没收到点「获取验证码」）", ERR_C);
                return;
            }
            final int p = provider[0];
            sp.edit().putString(K_MOBILE, m).apply();
            submit.setEnabled(false);
            submit.setText("登录中…");
            status.setVisibility(View.GONE);
            new Thread(() -> {
                Out r = login(p, m, cd);
                // 登录这一步才发现酷狗停摆：直接切到网易云，让用户在那儿重新收码
                boolean moved = !r.ok && r.channelDown && p == KUGOU;
                final Out fr = r;
                final boolean fmoved = moved;
                activity.runOnUiThread(() -> {
                    submit.setEnabled(true);
                    submit.setText("登录");
                    if (fmoved) {
                        provider[0] = NETEASE;
                        code.setText("");          // 酷狗的码在网易云不能用，清掉免得用户误以为还能提
                        applyProvider.run();
                        show(status, "酷狗通道登录失败：" + fr.message + "；已切到网易云，请重新获取验证码",
                                (weui ? ThemeDialogKit.warn(activity) : 0xFFFFC46B));
                        return;
                    }
                    if (!fr.ok) {
                        show(status, fr.message, ERR_C);
                        return;
                    }
                    // 同一手机号只保留一个通道：登录成功就把另一家的凭证清掉，切换 = 替换，不是并存
                    int other = p == KUGOU ? NETEASE : KUGOU;
                    boolean switched = Identities.of(activity, scopeOf(other)).live();
                    if (switched) {
                        Identities.dropSocial(activity, scopeOf(other));
                    }

                    Identities.Account acc = new Identities.Account();
                    acc.scope = scopeOf(p);
                    acc.token = fr.token;
                    acc.uid = fr.uid;
                    acc.name = fr.name;
                    acc.email = fr.mobile;         // 手机号进 email 字段：白名单按号码配也能命中
                    acc.avatar = fr.avatar;
                    acc.savedAt = System.currentTimeMillis();
                    Identities.saveSocial(activity, acc);

                    if (switched) {
                        Toast.makeText(activity, "已切换到" + LABEL[p] + "通道（同一号码只保留一个通道）",
                                Toast.LENGTH_SHORT).show();
                    }
                    dialog.dismiss();
                    cb.onLoggedIn(acc);
                });
            }, "phone-login").start();
        });

        // 套一层 ScrollView：内容（说明折叠开 + 状态 + 两个输入框 + 按钮）在小屏上会超过一屏，
        // 之前 WRAP_CONTENT 会被裁掉底部按钮，表现就是「点不到」
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(root);
        if (weui) root.addView(ThemeDialogKit.lineView(activity, false));
        dialog.setContentView(scroll);
        if (weui) {
            ThemeDialogKit.configureWindow(activity, dialog);
            ThemeDialogKit.show(dialog, scroll);
        } else {
            final Window w = dialog.getWindow();
            if (w != null) {
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                w.setGravity(Gravity.CENTER);                    // 明确居中，别贴边被系统手势区吃掉
                final DisplayMetrics dm = activity.getResources().getDisplayMetrics();
                final int width = (int) (dm.widthPixels * 0.92f);
                // 先按内容自然高度居中；万一内容超过一屏，再压到 86% 让 ScrollView 真正滚起来
                w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
                root.post(new Runnable() {
                    @Override
                    public void run() {
                        int maxH = (int) (dm.heightPixels * 0.86f);
                        if (root.getHeight() > maxH) {
                            w.setLayout(width, maxH);
                        }
                    }
                });
            }
            dialog.show();
        }

        applyProvider.run();

        // 打开面板时把持久化的下发时间灌回协议层，再按剩余时间接着倒计时
        final String seed = mobile.getText().toString().trim();
        if (seed.length() > 0) {
            for (int p = 0; p < TAG.length; p++) {
                markSent(p, seed, sp.getLong(K_SENT_PREFIX + TAG[p] + "_" + seed, 0L));
            }
            if (cooldownLeft(provider[0], seed) > 0) {
                handler.post(tick);
            }
        }
    }

    // ---------------------------------------------------------------- provider 适配

    private static String scopeOf(int p) {
        return p == KUGOU ? LoginPolicy.KUGOU : LoginPolicy.NETEASE;
    }

    private static int cooldownLeft(int p, String m) {
        return p == KUGOU ? KugouAuth.cooldownLeft(m) : NeteaseAuth.cooldownLeft(m);
    }

    private static long sentAt(int p, String m) {
        return p == KUGOU ? KugouAuth.sentAt(m) : NeteaseAuth.sentAt(m);
    }

    private static void markSent(int p, String m, long at) {
        if (p == KUGOU) {
            KugouAuth.markSent(m, at);
        } else {
            NeteaseAuth.markSent(m, at);
        }
    }

    private static Out send(int p, String m) {
        Out o = new Out();
        o.mobile = m;
        if (p == KUGOU) {
            KugouAuth.Result r = KugouAuth.sendCode(m);
            o.ok = r.ok;
            o.message = r.message;
            o.channelDown = r.channelDown;
        } else {
            NeteaseAuth.Result r = NeteaseAuth.sendCode(m);
            o.ok = r.ok;
            o.message = r.message;
            o.channelDown = r.channelDown;
        }
        return o;
    }

    private static Out login(int p, String m, String code) {
        Out o = new Out();
        o.mobile = m;
        if (p == KUGOU) {
            KugouAuth.Result r = KugouAuth.loginByCode(m, code);
            o.ok = r.ok;
            o.message = r.message;
            o.token = r.token;
            o.uid = r.userid;
            o.name = r.nickname;
            o.avatar = r.avatar;
            o.channelDown = r.channelDown;
        } else {
            NeteaseAuth.Result r = NeteaseAuth.loginByCode(m, code);
            o.ok = r.ok;
            o.message = r.message;
            o.token = r.token;
            o.uid = r.userid;
            o.name = r.nickname;
            o.avatar = r.avatar;
            o.channelDown = r.channelDown;
        }
        return o;
    }

    // ---------------------------------------------------------------- 小件

    private static void show(TextView tv, String text, int color) {
        tv.setText(text);
        tv.setTextColor(color);
        tv.setVisibility(View.VISIBLE);
    }

    private static EditText input(Context ctx, String hint, boolean weui) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setTextSize(14);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        if (weui) {
            et.setHintTextColor(ThemeDialogKit.dim(ctx));
            et.setTextColor(ThemeDialogKit.text(ctx));
            et.setBackground(ThemeDialogKit.field(ctx));
        } else {
            et.setHintTextColor(0xFF5C6268);
            et.setTextColor(TEXT);
            GradientDrawable fieldBg = new GradientDrawable();
            fieldBg.setColor(0xFF0E0F11);
            fieldBg.setCornerRadius(dp(ctx, 10));
            fieldBg.setStroke(dp(ctx, 1), LINE);
            et.setBackground(fieldBg);
        }
        et.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        return et;
    }

    private static int dp(Context ctx, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                ctx.getResources().getDisplayMetrics());
    }
}
