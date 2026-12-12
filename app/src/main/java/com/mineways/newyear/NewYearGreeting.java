package com.mineways.newyear;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.mineways.MainActivity;
import com.mineways.blender.RootShell;
import com.mineways.cloud.CloudFlags;
import com.mineways.stats.CreationLedger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

/**
 * 新年祝福：1 月 1 日 0 点发系统通知 + 软件内弹窗，每年一次。
 *
 * <p>Android 后台限制很严，"0 点准点弹"无法百分百保证，所以三层保险：
 * <ol>
 *   <li>{@link #ensureScheduled(Context)} 在 App 启动时用 {@link AlarmManager} 精确闹钟
 *       设到下一个 1/1 0:00（RTC_WAKEUP）；开机广播也重设一次。</li>
 *   <li>闹钟到点：{@link NewYearReceiver} 若发现已进 1 月且今年没发过，立即发通知。</li>
 *   <li><b>兜底（最可靠）</b>：每次 {@code MainActivity.onResume} 调 {@link #checkAndFire(Context)}，
 *       只要在祝福窗口（1/1–1/7）且今年没发过就补发——用户新年总会打开手机。</li>
 * </ol>
 *
 * <p>去重：pref 记 last_year，同一年只发一次。全部 try-catch 吞异常，绝不影响启动。
 */
public final class NewYearGreeting {

    private static final String TAG = "NewYearGreeting";
    private static final String PREFS = "newyear";
    private static final String K_LAST_YEAR = "last_year";
    private static final String K_FIRST_SEEN = "first_seen";   // 首次使用时间（ms）
    private static final String CHANNEL = "aff_newyear";
    private static final int NOTIF_ID = 9131;
    private static final int ALARM_REQ = 9132;

    /** 祝福窗口：1 月 1 日到 1 月 7 日（含）。超出窗口不补发，避免年中打开也弹。 */
    private static final int WINDOW_END_DAY = 7;

    public static final String ACTION_FIRED =
            "com.mineways.newyear.FIRED";          // 闹钟/开机 → 检查并发通知
    public static final String ACTION_OPEN =
            "com.mineways.newyear.OPEN";           // 通知点击 → 打开 MainActivity 并弹窗
    public static final String EXTRA_SHOW_DIALOG = "newyear_show_dialog";

    private NewYearGreeting() {
    }

    /** 云控总闸，默认开。 */
    public static boolean on() {
        try {
            return CloudFlags.bool("newyear_on", true);
        } catch (Throwable t) {
            return true;
        }
    }

    // ---------------------------------------------------------------- 文案库
    // 二十二套内置文案。运行时从库里随机抽一套，一次触发只抽一次，通知与弹窗保持同一套。
    // 前 14 套偏节日/氛围，后 8 套是短句直说，避免每次都像在念贺词。
    //
    // 云端 newyear_lib 可整库替换（改文案、删条目、加条目都不发版），格式：
    //   [{"t":"标题","x":"正文","l":"通知栏短句"}, ...]
    //   t 可省，默认「新年快乐」；l 可省，默认取 t；没有 x 的条目直接跳过。
    // 其他云端键：newyear_sign 换落款，newyear_title_old 只对用过一周以上的人换标题。
    //
    // 模板里 %1$d = 祝福当年，%2$d = 上一年（正文要提"去年"时用）。

    private static final String[] TITLES = {
            "%1$d，愿你总有归途",
            "新年快乐，破局者",
            "%1$d，岁岁安澜",
            "%1$d，万事胜意",
            "新年快乐，已为你添加满级附魔",
            "系统提示：%1$d 固件已推送",
            "叮！%1$d 功德 +999999",
            "%1$d，愿你的旅途总有风景",
            "%1$d，全命途为你送上祝福",
            "The Quiet Room Behind the Screen",
            "屏幕后面那盏没关的灯",
            "留着没删的那个图标",
            "更新日志里没有的东西",
            "Three in the Morning",
            "%1$d，先把手头的事做完",
            "%1$d，少折腾自己",
            "新年快乐，别急着立 flag",
            "系统提示：%1$d 已到账",
            "新年快乐，先吃顿饭",
            "%1$d，稳一点就行",
            "新年快乐，少看别人",
            "%1$d，先把身体顾好"
    };

    private static final String[] TEXTS = {
            "我们在屏幕里习惯了用坐标定位一切，哪怕走得再远，只要记下数字，总能找回最初的重生点。"
                    + "其实人生也是这样，过去一年你或许在现实的旷野里奔波了很久，有过迷茫，也有过疲惫。"
                    + "%1$d 年，愿你既有向未知探索的勇气，也有随时能停下来歇脚的港湾。"
                    + "新年快乐，愿你每一步都走得踏实。",

            "方块世界有着最严苛的物理规则，一切都由棱角分明的格子组成，"
                    + "但恰恰是在这种限制里，人类搭出了最浪漫的星空与城堡。"
                    + "生活何尝不是如此，我们总要面对各种各样的条条框框。"
                    + "%1$d 年，愿你既能坦然接纳现实的边界，也能在有限的规则里，"
                    + "折腾出属于自己的无限可能。新年快乐！",

            "旧岁随风落幕，新元踏雪而来。愿你新的一年，心有山海，眼有星辰；"
                    + "于方寸之间构筑热爱，在烟火人间奔赴山海。"
                    + "愿你所行皆坦途，所遇皆温柔，凛冬散尽，星河长明。新年快乐。",

            "岁聿云暮，一元复始。愿新的一年，你手中有剑，心中有光；"
                    + "方寸屏幕间可揽星河，柴米油盐里亦藏诗意。"
                    + "祝你平安喜乐，得偿所愿，岁岁常欢愉，年年皆胜意。",

            "%1$d 年已成功加载！祝你新的一年自带【时运 III】财运滚滚，"
                    + "【效率 V】学业工作全速推进，【耐久 III】熬夜肝图也不累，"
                    + "【保护 IV】把所有水逆和霉运统统弹开。新年快乐！",

            "正在为你自动清理 %2$d 的缓存垃圾与不顺心……清理完毕！"
                    + "%1$d 年，祝你人生运行内存拉满，烦恼后台秒杀，"
                    + "每天都是流畅不卡顿的满帧状态。新年快乐！",

            "跨年钟声一响，赛博功德直接拉满！新的一年，祝你远离一切精神内耗，"
                    + "焦虑通通退散，财运自动寻路，快乐无限叠加。新年快乐，万事胜意！",

            "新的一年，愿你像旅行者一样永远保持好奇，像开拓者一样无畏奔赴群星，"
                    + "像绳匠一样在复杂的世界里总能找到最优解。"
                    + "祝你新的一年自由、热烈，得偿所愿！",

            "祝你新的一年拥有【存护】的平安健康，【丰饶】的钱包鼓鼓，"
                    + "【巡猎】的效率拉满，【同谐】的家人常伴，以及【欢愉】的天天开心！"
                    + "%1$d，新年快乐！",

            "If you're reading this, you probably tapped something you didn't have to tap. "
                    + "Most people swipe notifications away at midnight without even looking"
                    + "—too many alerts, too much noise, too many things asking for a second of "
                    + "attention they don't want to give. Yet here you are, in the quiet space "
                    + "behind the screen, reading a note that wasn't loud enough to demand your eyes.\n\n"
                    + "I don't like grand speeches about turning over a new leaf or pretending a "
                    + "calendar change magically fixes everything. You know as well as I do that "
                    + "life doesn't reset like a server at 00:00. The unfinished things are still "
                    + "unfinished. The tired parts of you didn't vanish just because the year rolled "
                    + "over. Sometimes the hardest part of a new year isn't starting over—it's "
                    + "carrying everything that already happened into another twelve months "
                    + "without losing your breath.\n\n"
                    + "Still, there's something strangely comforting about this exact minute. For a "
                    + "brief second, millions of people are looking at clocks, waiting for nothing "
                    + "and everything at once. Some of you are celebrating with people who actually "
                    + "get you. Some of you are sitting alone in a dim room with a warm phone in "
                    + "your hand, listening to distant fireworks or just the hum of your own "
                    + "thoughts. Maybe you spent the last few hours building something block by "
                    + "block, chasing a win, or just trying to quiet your head down so you could "
                    + "sleep. None of that makes you behind. You're just living at your own pace.\n\n"
                    + "People who build small tools for other people's screens usually stay "
                    + "invisible. You don't see the late nights when a build breaks for no obvious "
                    + "reason, or the quiet satisfaction when something finally runs clean without "
                    + "a single hitch. We make things to help you tinker, play, fix, escape, or just "
                    + "get through a dull afternoon a little easier. In a way, a tiny icon sitting "
                    + "on your home screen is a weird kind of handshake across distance—two "
                    + "strangers meeting through a few thousand lines of logic and a shared habit.\n\n"
                    + "You don't owe the new year a dramatic transformation. You don't have to "
                    + "suddenly become hyper-productive, fearless, or endlessly cheerful on day "
                    + "one. If all you manage to do this year is keep your head up when things get "
                    + "heavy, hold onto the things that still make you smile, and walk away from "
                    + "what drains you hollow—that's already more than enough.\n\n"
                    + "So take whatever you need from this quiet little corner and leave the rest. "
                    + "May your days have a little more breathing room than the last ones. May the "
                    + "people around you be real, kind, and easy to talk to. May your luck show up "
                    + "right when you're about to give up on it, and may you still find joy in "
                    + "small, unhurried moments that don't need an audience.\n\n"
                    + "Happy New Year, %1$d. Glad you stopped by.",

            "如果你是在这个点打开它的，那我大概知道你的样子：房间只留了一盏灯，或者灯也没开，"
                    + "只有屏幕的光照在手上。你不一定在做正事——更多时候是舍不得睡，或者睡不着，"
                    + "总得找点什么把这段空白填过去。\n\n"
                    + "我不打算劝你早睡。这种话每年都有人说，说完谁也没改。我只是想说，"
                    + "这个点还在弄东西的人，通常不是懒，也不是不自律——是白天的时间不归自己，"
                    + "只有这几个小时是。你能在这几个小时里搭一块砖、导一个模型、把一局打完，"
                    + "这件事本身没什么可羞愧的。\n\n"
                    + "这一年我在里面改了不少地方。有些改动你根本不会注意到，"
                    + "比如文件先写临时副本再替换，这样断网的时候不会把你的东西毁掉；"
                    + "比如进度卡在 99% 那种情况，现在会告诉你卡在哪一步，而不是让你干等。"
                    + "这些都不值得拿出来讲，但它们是我这一年大部分时间花在哪儿的答案。\n\n"
                    + "新的一年不会有哪一天突然变得不一样。活儿还是那些活儿，累还是那样累。"
                    + "只是如果你又在这样的夜里打开它，我希望它别掉链子——"
                    + "别在你终于有点兴致的时候崩掉，别让你从头再来一遍。\n\n"
                    + "愿你的白天能多留一点给自己。愿你身边有几个不用解释就能说话的人。"
                    + "愿你在快撑不住的时候，恰好碰上一件好事。\n\n"
                    + "新年好。灯记得关。",

            "你的手机里大概躺着几十个再也没打开过的图标。它们不发消息，不提醒你，"
                    + "安静得像不存在。这个也在其中——如果你一个月才点开一次，我不会觉得奇怪。\n\n"
                    + "做东西的人容易在这件事上想多。会去数日活，会盯着那条往下掉的曲线，"
                    + "会想是不是哪里做错了。我数过一阵子，后来不数了。"
                    + "一个工具的价值不该由它占用你多少时间来证明——"
                    + "它更该像一把螺丝刀，挂在墙上，你要用的时候它在，不用的时候你别想起它。\n\n"
                    + "这一年里我用得最多的是导出，最少的是批量重命名。数据我看过，看完就关了。"
                    + "这些数字告诉我的不是“该往哪儿加功能”，而是“哪一步最让人等”。\n\n"
                    + "明年想做的事很简单：让它快一点，让它少问两句，让它在出错的时候说人话。"
                    + "不打算加什么新花样——一个已经够用的东西，最该做的是别变难用。\n\n"
                    + "愿你今年少装几个非装不可的软件。愿你的手机不那么烫。"
                    + "愿你有几件用旧了还舍不得换的东西。\n\n"
                    + "新年快乐。",

            "更新日志这种东西，永远只写结果。写了“优化导出速度”，"
                    + "没写为了这四个字重写了三遍；写了“修复若干问题”，"
                    + "没写那些问题是自己上个月刚引进来的。\n\n"
                    + "这一年我在里面留下的痕迹，大部分你都不会看到。"
                    + "有一次我把一个入口从首页挪进了二级菜单，理由很正当——首页太挤。"
                    + "上线之后很多人找不到它，有人以为功能被删了。两周后我把它挪了回去。"
                    + "这件事没写进任何一条日志。\n\n"
                    + "我提这个不是要说明什么道理。只是想说，你手上这个东西不是一次做完的，"
                    + "它是被反复改出来的，中间有过不少错误的判断。它还带着那些痕迹。\n\n"
                    + "新的一年我会继续改。会改对，也会改错，改错了再改回来。"
                    + "这大概就是它本来的样子。\n\n"
                    + "愿你对“还没做完”这件事耐心一点——包括对你自己。"
                    + "愿你今年做成的那件事，不用发朋友圈也算数。"
                    + "愿你遇到问题的时候，有人愿意陪你一起看。\n\n"
                    + "新年好。",

            "If you opened this at three in the morning, I probably know what you look like "
                    + "right now: one lamp, or none at all, just the screen lighting up your hand. "
                    + "You're not necessarily doing anything important — more likely you just didn't "
                    + "want to sleep yet, or couldn't, and needed something to fill the gap.\n\n"
                    + "I'm not going to tell you to go to bed. Everyone says that every year and "
                    + "nobody changes. I'll just say this: people still fiddling with something at "
                    + "this hour usually aren't lazy or undisciplined — it's that the daytime doesn't "
                    + "belong to them, and these few hours do. Whatever you build in them, a wall, a "
                    + "model, one more match, there's nothing to be ashamed of.\n\n"
                    + "Most of what I changed this year, you'll never notice. Files get written to a "
                    + "temp copy first, so a dropped connection can't destroy your work. An export "
                    + "that used to sit at 99% forever now tells you which step it's stuck on. None "
                    + "of it is worth mentioning, and all of it is where my year went.\n\n"
                    + "The new year won't feel different on any particular day. The work is the same "
                    + "work, the tired is the same tired. But if you open this again at an hour like "
                    + "this one, I hope it holds — doesn't fall over right when you finally feel like "
                    + "doing something, doesn't make you start from the beginning.\n\n"
                    + "May your daylight leave a little more of itself to you. May you have a few "
                    + "people you don't have to explain yourself to. May something good arrive right "
                    + "when you're about to stop expecting it.\n\n"
                    + "Happy New Year. Turn the light off when you go.",

            "不祝你一夜暴富，也不祝你脱胎换骨。只祝你把拖延的那件事开个头，"
                    + "把该睡的觉补回来，把不想回的群消息先放一放。"
                    + "%1$d 年，按自己的节奏来，能往前挪一点就够了。",

            "新的一年，能今天做完的别拖到明年，做不完的也别硬扛。"
                    + "该休息就休息，该拒绝就拒绝。"
                    + "祝你少一点内耗，多一点实际进展。",

            "计划可以慢慢写，先把眼前这一件做好。"
                    + "今年不求翻盘，只求稳一点：身体别出问题，答应的事别拖，"
                    + "想做的事别一直等。",

            "没有隐藏彩蛋，也没有自动变好。"
                    + "新的一年就是新的 365 天，怎么用你说了算。"
                    + "祝你少踩坑，多睡会儿，遇到问题能解决。",

            "别急着总结过去，也别急着规划未来。"
                    + "先把饭吃好，把觉睡够，把手机放下一会儿。"
                    + "状态回来了，事才做得动。",

            "不祝你天天开心，那不现实。"
                    + "祝你遇到麻烦能处理，遇到烂人能躲开，遇到想做的事有时间做。"
                    + "%1$d 年，稳一点就行。",

            "别人的进度是别人的。"
                    + "你今年只要比去年多做成一件小事，就不算白过。"
                    + "慢慢来，别停。",

            "少熬夜，按时吃饭，不舒服就去看看。"
                    + "其他的目标都可以往后排，身体不行，什么都干不成。"
                    + "%1$d 年，先把自己顾好。"
    };

    /** 与上面九套一一对应的通知栏短句。 */
    private static final String[] LINES = {
            "愿你既有探索的勇气，也有随时歇脚的港湾。",
            "在有限的规则里，折腾出无限可能。",
            "心有山海，眼有星辰。",
            "岁岁常欢愉，年年皆胜意。",
            "已为你添加满级附魔。",
            "正在清理 %2$d 的缓存垃圾……清理完毕。",
            "赛博功德直接拉满。",
            "愿你永远保持好奇。",
            "全命途为你送上祝福。",
            "You don't owe the new year a dramatic transformation.",
            "新年好。灯记得关。",
            "一个工具更该像一把螺丝刀。",
            "愿你对“还没做完”这件事耐心一点。",
            "Turn the light off when you go.",
            "先把手头那件事开个头。",
            "少内耗，多点实际进展。",
            "别急着立 flag，先做眼前这一件。",
            "新的一年，少踩坑，多睡会儿。",
            "先把饭吃好，把觉睡够。",
            "遇到麻烦能处理，遇到烂人能躲开。",
            "比去年多做成一件小事就不算白过。",
            "少熬夜，先把身体顾好。"
    };

    /** 落款。 */
    private static final String SIGN = "\n\n-AFF工具箱开发与贡献人员祝您新年快乐";

    /** 老用户门槛：首次使用距今 >= 7 天。 */
    private static final long VETERAN_MS = 7L * 24L * 60L * 60L * 1000L;

    /** 云控键。 */
    private static final String K_LIB = "newyear_lib";
    private static final String K_PICK = "pick_idx";

    private static final String DEFAULT_TITLE = "新年快乐";

    private static final Lib BUILT_IN = new Lib(TITLES, TEXTS, LINES);

    /** 一套文案。titles / lines 允许是空串，取用时兜底。 */
    private static final class Lib {
        final String[] titles;
        final String[] texts;
        final String[] lines;

        Lib(String[] t, String[] x, String[] l) {
            titles = t;
            texts = x;
            lines = l;
        }

        int size() {
            return texts.length;
        }
    }

    /**
     * 取文案库。云端 newyear_lib 是合法且非空的 JSON 数组就用云端的，否则回落内置。
     * 云控写坏了、删光了，都不影响出祝福。
     */
    private static Lib lib() {
        String raw = "";
        try {
            raw = CloudFlags.str(K_LIB, "");
        } catch (Throwable ignored) {
        }
        if (raw == null || raw.trim().isEmpty()) return BUILT_IN;
        try {
            JSONArray arr = new JSONArray(raw.trim());
            ArrayList<String> ts = new ArrayList<>();
            ArrayList<String> xs = new ArrayList<>();
            ArrayList<String> ls = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String body = o.optString("x", o.optString("text", "")).trim();
                if (body.isEmpty()) continue;                 // 没正文的条目跳过
                ts.add(o.optString("t", o.optString("title", "")).trim());
                xs.add(body);
                ls.add(o.optString("l", o.optString("line", "")).trim());
            }
            if (xs.isEmpty()) return BUILT_IN;                // 云控删空了就回落内置
            return new Lib(ts.toArray(new String[0]),
                    xs.toArray(new String[0]), ls.toArray(new String[0]));
        } catch (Throwable ignored) {
            return BUILT_IN;
        }
    }

    /** 本次触发抽中的下标。由 {@link #roll(Context)} 落盘，通知与弹窗读同一份。 */
    private static int pick(Context c, int n) {
        if (n <= 0) return 0;
        try {
            int i = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(K_PICK, 0);
            return (i < 0 || i >= n) ? 0 : i;
        } catch (Throwable t) {
            return 0;
        }
    }

    /** 从库里随机抽一套并落盘。每次触发调一次，通知和弹窗因此对得上。 */
    public static void roll(Context c) {
        if (c == null) return;
        try {
            int n = lib().size();
            if (n <= 0) return;
            int i = (int) (Math.random() * n);
            if (i >= n) i = n - 1;
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putInt(K_PICK, i).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 落款。云端 newyear_sign 可换，只填正文那部分，前面的换行自动补。 */
    private static String sign() {
        String s = flag("newyear_sign", "");
        return s.isEmpty() ? SIGN : "\n\n" + s;
    }

    /** 标题。老用户可被 newyear_title_old 单独覆盖，其余随机取库里的。 */
    public static String title(Context c) {
        int y = greetYear();
        try {
            if (isVeteran(c)) {
                String old = flag("newyear_title_old", "");
                if (!old.isEmpty()) return fmt(old, y);
            }
        } catch (Throwable ignored) {
        }
        Lib lib = lib();
        String t = lib.titles[pick(c, lib.size())];
        return fmt(t == null || t.isEmpty() ? DEFAULT_TITLE : t, y);
    }

    /** 正文。 */
    public static String text(Context c) {
        Lib lib = lib();
        return fmt(lib.texts[pick(c, lib.size())], greetYear()) + sign();
    }

    /** 通知栏短句。没配就退回标题。 */
    public static String line(Context c) {
        Lib lib = lib();
        int i = pick(c, lib.size());
        String l = lib.lines[i];
        if (l == null || l.isEmpty()) l = lib.titles[i];
        if (l == null || l.isEmpty()) l = DEFAULT_TITLE;
        return fmt(l, greetYear());
    }

    /**
     * 填年份。%1$d = 当年，%2$d = 上一年。
     *
     * <p>不能只靠 String.format：文案里出现字面量 % （比如"进度卡在 99% 那种情况"）会让
     * format 抛 UnknownFormatConversionException，年份就填不进去了。所以失败后退回手动替换，
     * 云控下发的文案带裸 % 也不会坏。
     */
    private static String fmt(String tpl, int year) {
        if (tpl == null) return "";
        try {
            return String.format(Locale.CHINA, tpl, year, year - 1);
        } catch (Throwable ignored) {
            return tpl.replace("%1$d", String.valueOf(year))
                    .replace("%2$d", String.valueOf(year - 1));
        }
    }

    /** 祝福指向的年份：1 月里就是今年，其余时候是明年。 */
    private static int greetYear() {
        Calendar now = Calendar.getInstance();
        int y = now.get(Calendar.YEAR);
        return now.get(Calendar.MONTH) == Calendar.JANUARY ? y : y + 1;
    }

    // ---------------------------------------------------------------- 老用户判定

    /**
     * 首次使用时间落盘。优先取创作账本里最早一条事件的时间戳，
     * 这样从老版本升上来的用户也能正确判定「用过一周以上」，不用重新计时。
     */
    public static void ensureFirstSeen(Context c) {
        if (c == null) return;
        try {
            SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (sp.getLong(K_FIRST_SEEN, 0L) > 0L) return;
            long ts = 0L;
            try {
                ts = CreationLedger.summary(c).optLong("firstTs", 0L);
            } catch (Throwable ignored) {
            }
            if (ts <= 0L) ts = System.currentTimeMillis();
            sp.edit().putLong(K_FIRST_SEEN, ts).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 是否用过一周以上。没有记录时按新用户处理。 */
    public static boolean isVeteran(Context c) {
        if (c == null) return false;
        try {
            long first = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getLong(K_FIRST_SEEN, 0L);
            if (first <= 0L) return false;
            return System.currentTimeMillis() - first >= VETERAN_MS;
        } catch (Throwable t) {
            return false;
        }
    }

    private static String flag(String key, String def) {
        try {
            String v = CloudFlags.str(key, "");
            return (v == null || v.trim().isEmpty()) ? def : v.trim();
        } catch (Throwable t) {
            return def;
        }
    }

    /**
     * App 启动时调度闹钟到下一个 1/1 0:00。
     *
     * <p>Android 12+ 没有精确闹钟权限时，{@code setExactAndAllowWhileIdle} 会直接抛
     * SecurityException，闹钟就根本不设了——所以这里先查 {@code canScheduleExactAlarms()}，
     * 没有权限就退到 {@code setAndAllowWhileIdle}（非精确，但能穿透 Doze 唤醒）。
     * 准点性最终仍由 onResume 的 1/1–1/7 兜底保证。
     */
    public static void ensureScheduled(Context c) {
        if (c == null || !on()) return;
        try {
            Calendar cal = nextNewYear();
            Intent i = new Intent(c, NewYearReceiver.class).setAction(ACTION_FIRED);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
            PendingIntent pi = PendingIntent.getBroadcast(c, ALARM_REQ, i, flags);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) return;
            long at = cal.getTimeInMillis();
            if (Build.VERSION.SDK_INT >= 31) {
                if (canExact(c)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                }
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 现在能不能用精确闹钟。31 以下一直能。 */
    private static boolean canExact(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 31) return true;
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean sExactTried = false;

    /**
     * 借 Shizuku 把精确闹钟权限放开，顺带把 App 加进 Doze 白名单，然后立刻按精确闹钟重设。
     *
     * <p>Android 12+ 的 {@code SCHEDULE_EXACT_ALARM} 是 appop，普通 App 弹不出授权框，
     * 只能引导用户去系统设置里点。有 Shizuku（shell UID）就能直接
     * {@code appops set <pkg> SCHEDULE_EXACT_ALARM allow}，一步到位。
     *
     * <p>每次进程最多试一次：Shizuku 没连上就静默返回，等下次 onResume 再试；
     * 连上了但放开失败也不再重试，避免每次回前台都 fork 一个进程。
     */
    public static void tryArmExact(Context c) {
        if (c == null || !on()) return;
        if (Build.VERSION.SDK_INT < 31) return;
        if (sExactTried || canExact(c)) return;
        boolean ready;
        try {
            ready = RootShell.isReady();
        } catch (Throwable t) {
            ready = false;
        }
        if (!ready) return;          // Shizuku 还没连上，下次回前台再来
        sExactTried = true;
        try {
            String pkg = c.getPackageName();
            RootShell.exec("appops", "set", pkg, "SCHEDULE_EXACT_ALARM", "allow");
            RootShell.exec("cmd", "deviceidle", "whitelist", "+" + pkg);
            if (canExact(c)) ensureScheduled(c);   // 权限到位，重设成精确闹钟
        } catch (Throwable ignored) {
        }
    }

    private static Calendar nextNewYear() {
        Calendar now = Calendar.getInstance();
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.MONTH, Calendar.JANUARY);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (!cal.after(now)) cal.add(Calendar.YEAR, 1);
        return cal;
    }

    /**
     * 兜底检查 + 发通知。返回是否真的发了（供调用方决定是否同时弹窗）。
     * 窗口：现在是 1 月且日 <= 7，且 last_year != 当前年。
     */
    public static boolean checkAndFire(Context c) {
        if (c == null || !on()) return false;
        try {
            if (!inWindow(c)) return false;
            int year = Calendar.getInstance().get(Calendar.YEAR);
            if (alreadySent(c, year)) return false;
            fire(c, year);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 是否在祝福窗口内（1/1–1/7）。
     * 弹窗兜底也用它：通知可能早就发过了（checkAndFire 返回 false），
     * 但用户第一次进 App 时仍然应该看到弹窗，所以两者判断要分开。
     */
    public static boolean inWindow(Context c) {
        if (c == null || !on()) return false;
        try {
            Calendar now = Calendar.getInstance();
            return now.get(Calendar.MONTH) == Calendar.JANUARY
                    && now.get(Calendar.DAY_OF_MONTH) <= WINDOW_END_DAY;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 闹钟/开机广播进来的入口：重设下一次闹钟，并在窗口内发通知。 */
    public static void onAlarm(Context c) {
        if (c == null || !on()) return;
        try {
            ensureScheduled(c);       // 无论是否发，都把明年闹钟续上
            checkAndFire(c);
        } catch (Throwable ignored) {
        }
    }

    private static boolean alreadySent(Context c, int year) {
        try {
            return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getInt(K_LAST_YEAR, -1) == year;
        } catch (Throwable t) {
            return false;
        }
    }

    private static void markSent(Context c, int year) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putInt(K_LAST_YEAR, year).apply();
        } catch (Throwable ignored) {
        }
    }

    /** 真正发系统通知。 */
    private static void fire(Context c, int year) {
        roll(c);            // 先抽一套，后面的通知和弹窗读同一份
        createChannel(c);
        Intent open = new Intent(c, MainActivity.class)
                .setAction(ACTION_OPEN)
                .putExtra(EXTRA_SHOW_DIALOG, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, NOTIF_ID, open, flags);

        Notification n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title(c))
                .setContentText(line(c))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text(c)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build();
        NotificationManager nm =
                (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, n);
        markSent(c, year);
    }

    private static void createChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm =
                    (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "新年祝福", NotificationManager.IMPORTANCE_HIGH);
                ch.setDescription("每年 1 月 1 日来自 AFF 工具箱的新年祝福");
                ch.setShowBadge(true);
                nm.createNotificationChannel(ch);
            }
        }
    }

    /** 供测试/诊断：清掉已发标记（下次 onResume 会重发）。 */
    public static void resetForDebug(Context c) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().remove(K_LAST_YEAR).apply();
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 隐藏调试触发
    // 连续点击「检查更新 / 立即刷新」10 次（10 秒内）→ 立刻触发新年祝福。
    // 不做可见按钮，避免用户误触；计数在内存里，重启即清零。

    private static final int DEBUG_TAPS = 10;
    private static final long DEBUG_WINDOW_MS = 10000L;
    private static int sDebugTaps = 0;
    private static long sDebugFirstTapAt = 0L;

    /**
     * 记一次调试点击。满 10 次（10 秒窗口内）立即发通知并返回 true，
     * 调用方据此弹窗/提示。返回 false 表示还没到阈值。
     */
    public static boolean registerDebugTap(Context c) {
        try {
            long now = System.currentTimeMillis();
            if (sDebugTaps == 0 || now - sDebugFirstTapAt > DEBUG_WINDOW_MS) {
                sDebugTaps = 0;
                sDebugFirstTapAt = now;
            }
            sDebugTaps++;
            if (sDebugTaps < DEBUG_TAPS) return false;
            sDebugTaps = 0;
            sDebugFirstTapAt = 0L;
            // 绕过窗口与年份去重：强制发一版通知（用当年年份占位，不写 last_year，避免污染正常逻辑）
            fireForced(c);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 调试用：无条件发通知，不读写去重标记。 */
    private static void fireForced(Context c) {
        roll(c);            // 先抽一套，后面的通知和弹窗读同一份
        createChannel(c);
        Intent open = new Intent(c, MainActivity.class)
                .setAction(ACTION_OPEN)
                .putExtra(EXTRA_SHOW_DIALOG, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, NOTIF_ID, open, flags);
        Notification n = new NotificationCompat.Builder(c, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title(c))
                .setContentText(line(c))
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text(c)))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .build();
        NotificationManager nm =
                (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIF_ID, n);
    }
}
