package com.mineways;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.FragmentContainerView;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.NavOptions;
import androidx.navigation.NavGraph;
import androidx.navigation.NavArgument;
import androidx.navigation.NavType;
import androidx.navigation.fragment.FragmentNavigator;

import com.mineways.cloud.FeatureGate;
import com.mineways.cloud.LoginPolicy;
import com.mineways.home.HomeIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * AshenFlame Foundry（AFF）· 工具箱外壳 —— 纯 UI，不含任何转换/导出逻辑。
 *
 * <p><b>入口模型</b>：每个工具在 {@code LOCAL_TOOLS} / {@code WEB_TOOLS} 里只登记一次，
 * 页面取数一律经过 {@link HomeIndex} —— 它把内置登记表与云端配置合并成一份答案（档位、
 * 是否显示、是否可用、文案覆盖、图标、Intent），所以云端的一条指令能同时贯通
 * 全部页 / 免费页 / 白名单页 / 搜索 / 分类胶囊 / 关于页收录清单 / 点击放行。
 * <pre>
 *   local  = 本机实现（内置 Activity）
 *   web    = 网页工具（WebToolActivity 容器）
 *   free   = 免费
 *   paid   = 白名单功能（登录白名单账号后开放）
 * </pre>
 *
 * <p>原导出界面（导出 / 网易 / 转换 / 工具页）仍是 {@link ExportActivity}，内核算法一行未改。
 */
public class MainActivity extends AppCompatActivity implements com.mineways.ui.MwUiHost {

    // ---------------------------------------------------------------- 色板（唯一强调色：熔炉橙）

    private int BG = 0xFF000000;
    private int PANEL = 0x14FFFFFF;
    private int LINE = 0x14FFFFFF;
    private int TEXT = 0xFFFFFFFF;
    private int DIM = 0x99FFFFFF;
    private int DIM2 = 0x5CFFFFFF;
    private int ACCENT = 0xFFFFFFFF;

    /** 统计写盘专用单线程：点击跳转不等账本 JSON 读写。 */
    private static final java.util.concurrent.ExecutorService USAGE_IO =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "mw-usage");
                t.setDaemon(true);
                return t;
            });

    /**
     * 档位常量只有 {@code FeatureGate} 那一份。这里以前另写了一套 {@code 1=白名单、2=限制}，
     * 与门面的 {@code 1=限制、2=白名单} 正好相反 —— 云端每改一次档位都会落到错误的页签上。
     * 限制档（激活码）已整体移除，现在只留 免费 / 白名单 两档。
     */
    private static final int KIND_FREE = com.mineways.cloud.FeatureGate.KIND_FREE;
    private static final int KIND_PAID = com.mineways.cloud.FeatureGate.KIND_PAID;

    private static final String REPO = "https://github.com/151shi23/AshenFlameFoundry";
    /** 友链：社区维护的衍生版（不是本仓库分支，也不是官方发布渠道）。 */
    private static final String REMIX_REPO =
            "https://github.com/WINDQI2380570091/AshenFlameFoundry-Remix";

    /** 内置页签：付费页已改为「白名单功能」，限制页（激活码）已整体移除。 */
    private static final String[] BASE_TITLES = {"全部", "免费", "白名单功能", "关于", "资源"};
    private static final int[] BASE_ICONS = {
            R.drawable.ic_nav_all, R.drawable.ic_nav_free, R.drawable.ic_nav_paid,
            R.drawable.ic_about, R.drawable.ic_plaza};

    /** 内置标签 → 页签。改这里就能改分类，不用碰卡片。 */
    private static final String[] BASE_TAGS = {"", "free", "paid", null, ""};

    /** 内置页签数量；插件声明的页签从这个下标往后排。 */
    static final int BASE_TAB_COUNT = 5;

    /** 运行时页签表 = 内置 5 个 + 已启用插件声明的页签（见 PluginTabs）。 */
    private final List<String> tabTitles = new ArrayList<>();
    private final List<Integer> tabIcons = new ArrayList<>();
    private final List<String> tabTags = new ArrayList<>();
    private final List<Integer> tabDests = new ArrayList<>();
    private final List<com.mineways.plugin.PluginTabs.Tab> pluginTabs = new ArrayList<>();
    /** 建界面时插件页签的签名；回前台对不上就 recreate（启用/停用页签插件无需杀进程）。 */
    private String tabsBuiltSig = "";
    /** 底栏计划：可见顺序 / 标题 / 图标 / 隐藏 / 插件顶替内置（见 PluginNav）。 */
    private volatile com.mineways.plugin.PluginNav.Plan navPlan;
    /** 插件页签视图缓存（Stage 4）：切页回来复用同一个 WebView，不重新加载页面。 */
    private final java.util.HashMap<Integer, View> pluginPageViews = new java.util.HashMap<>();
    /**
     * Stage 4.1：插件页常驻层。插件页签的 WebView 直接挂在这一层里、始终 attached 在窗口上，
     * 切页只切 visibility —— 不再随 NavHost 的 Fragment 切换被 detach/attach（那会让 WebView
     * 重新创建渲染表面、重新栅格化整页，真机上就是每次切页白屏 1~3 秒 + 点击发卡）。
     */
    private FrameLayout pluginLayer;
    /** 当前显示在 pluginLayer 里的插件页内部索引；-1 = 没显示任何插件页。 */
    private int shownPlugin = -1;

    private LiquidGlassNav glassNav;
    /** 软件内悬浮播放条（同意后挂在内容层上，切到任何页签都还在）。 */
    private com.mineways.ui.MwMusicFloat musicFloat;
    /** 官方 Navigation 的控制器（每个标签一个 Fragment 目的地）。 */
    private NavController navController;
    /** 内置 5 个标签目的地，与 BASE_TITLES 一一对应；插件页签的目的地运行时生成。 */
    private static final int[] BASE_DESTS = {R.id.page_all, R.id.page_free, R.id.page_paid,
            R.id.page_about, R.id.page_plaza};
    /** 当前活着的页面视图（Fragment 建好时登记，用于底部让位）。 */
    private final List<View> pageViews = new ArrayList<>();
    /** 页面底部让位高度（跟着悬浮胶囊的高度走）。 */
    private int pageBottomPad;
    /** 顶层全局 AI 浮层（仅插件页签显示；见 MwAiHost）。 */
    private View aiOverlay;
    private int currentTab = 0;

    // ---------------------------------------------------------------- 工具登记表（唯一数据源）

    /** 本机工具：{标题, 说明, 图标, 标签, 目标页面}；目标页面空串=主入口。 */
    private static final String[][] LOCAL_TOOLS = {
            {"存档导出", "把 Java、基岩、网易存档导成带贴图的 OBJ", "export", "free local", "export"},
            {"资源广场", "官方精选地图、人物模型、纹理包与通用资源", "plaza", "free local", ""},
            {"开源商店", "GitHub 开源安卓应用：热门、搜索、中文介绍，按机型选包下载安装", "komi", "free local", "komi"},
            {"网易存档解密", "找存档、解密、导出，都在这一页", "world", "free local", "world"},
            {"真实世界生成", "拉真实地图数据，在手机里生成 Minecraft 存档", "realworld", "free local", ""},
            {"Mine-imator 动画", "内置动画工作室：建模、摆动作、渲染出片，全离线", "mineimator", "free local", ""},
            {"AstrBot 机器人", "一键部署 AstrBot（电脑最新版）+ QQ 桥，手机内运行", "astrbot", "free local", ""},
            {"文件修复", "修 P3D 工程包（2.0/3.0）、ZIP、图片、音频、BB 导出格式", "repair", "free local", ""},
            {"文件保险箱", "口令 + 密钥双因子，任意文件 ⇄ 加密容器 .寂密，密码学全程离线", "vault", "free local", ""},
            {"稀疏文件制作器", "填名字和大小，生成声明大小很大、磁盘实际占用 0 字节的稀疏文件", "sparse", "free local", ""},
            {"基岩版启动器", "托管 Minecraft 基岩版，加载 MagicLoader 渲染引擎和光影包", "magicloader", "free local", ""},
            {"日志诊断", "把日志包扔进来：自动认出是谁的日志（MC / 安卓 / Windows / Linux / macOS / Gradle），再出中文诊断报告", "logan", "free local", ""},
            {"安全守护", "检测「没人碰屏幕但界面自己在动」：远程操控 / 自动点击器一露头就 Lockdown，先只掐它自己的联网，真人按压才确认处置", "guard", "free local", ""},
            {"格式转换", "图片、音频、模型互转；支持 PMX → GLB、.blend、OBJ、STL", "fmtconv", "free local", ""},
            {"YSM 解密", "解密 .ysm 模型，还原 Blockbench 工程", "ysm", "free local", ""},
            {"Blender 渲染", "手机本地跑完整 Blender：装官方 Linux 版，渲染 .blend 工程出图", "blender", "free local", ""},
            {"莱茵生命终端", "明日方舟莱茵生命终端 3D 复刻，档案阵列与结构查看全离线", "rhinelab", "free local", ""},
            {"云间列车", "落日云海与穿云列车：WebGL 实时动画，可调速度/云量/染色/曝光", "cloudtrain", "free local", ""},
            {"视频剪辑", "OpenCut 剪辑器（离线）：多轨时间轴、文字描边阴影、出入场动画、导出 MP4", "opencut", "paid local", ""},
            {"剪辑标识清除", "抹掉剪映 / 快影 / 必剪 写进视频元数据的标识，不转码、画面音频一个字节不动", "scrub", "free local", ""},
            {"基岩 → Java 转换", "用 Chunker 把基岩世界转成 Java 版", "tools", "free local", "convert"},
            {"基岩材质包转 Java", "把 .mcpack 材质包离线转成 Java 版：贴图无损、动画拆帧、语言与声音，附降级清单", "packconv", "free local", ""},
            {"Java 材质包转基岩", "把 Java 材质包离线转成基岩 .mcpack：改名表反查、动画帧重排成竖条、lang 与声音反写，附降级清单", "packj2b", "free local", ""},
            {"3D 预览", "离线看 OBJ 和 MTL，不用装软件", "preview", "free local", ""},
            {"AR 实景摆放", "摄像头把作品摆在桌面上看比例：选好模型后点右上角 AR 实景，离线、不依赖 ARCore", "arplace", "free local", ""},
            {"图片转模型", "像素图转 bbmodel，离线转成可编辑模型", "png2model", "free local", ""},
            {"角色皮肤工作室", "2D 像素笔刷 + 3D 实时预览：64×64 / 128×128，粗细模型、镜像绘制，能直接在模型上涂色，改完存进「下载」", "skinstudio", "free local", ""},
            {"蓝图中心", "导入 Java / 基岩的建筑文件，直接在手机上转着看三维预览、尺寸与方块构成，不用先装进存档", "blueprint", "free local", ""},
            {"bb 模型转 OBJ", "离线跑 Blockbench 内核", "bb2obj", "free local", ""},
            {"粒子编辑器", "Snowstorm 离线版，界面已经汉化", "particle", "free local", ""},
            {"Blockbench", "方块建模，网页版打包在本地", "blockbench", "free local", ""},
            {"搞机工具箱", "ADB 图形化玩机（离线网页版 + 原生 USB 桥）：设备信息、应用管理、安装推送、显示控制、终端", "gjgjx", "free local", ""},
            {"棱镜玩机", "按本机系统自动适配：澎湃OS / OriginOS / ColorOS 专属开关 + 通用冻结、卸载、动画速度、状态栏与广告向导", "prism", "free local", ""},
            {"AI 动画助手", "说一句要什么，出动画、粒子、Molang", "ai", "free local", ""},
            {"离线种子地图", "查群系、结构、要塞、出生点、史莱姆区块，不用联网", "seedmap", "free local", ""},
            {"像素地图存档", "搜像素地图站的玩家地图，能下的地图包直接存进「下载」", "pixelmap", "free local", ""},
            {"颜色代码", "Java 和基岩的颜色、格式代码，点了就复制", "colorcode", "free local", ""},
            {"音乐播放器", "多音源搜索与播放，后台/锁屏不断，悬浮条随意拖", "music", "free local", ""},
            {"GIF 工具", "视频转 GIF、拆帧、合成、旋转、材质动画贴图", "gif", "free local", ""},
            {"动作捕捉", "手机相机实时采集 → MC 五骨骼 .animation.json（本地解算，One-Euro + 欧拉拟合 + RDP 0.5°）", "mocap", "free local", ""},
            {"通用资源提取", "APK、压缩包、PSD、GLB、BBModel、PMX、OBJ 一键扫描清单，先预览再挑条目导出，全程离线", "uniextract", "free local", ""},
            {"风景增强", "一张风景照自动精修：多尺度分析算出逐块修改计划，去雾、提亮、提饱和、清晰度，全程离线", "landscape", "free local", ""},
            {"PhotoCraft 修图", "Rust 引擎的完整修图软件：图层、选区、画笔、调色、曲线、滤镜，原生渲染，全离线（仅 64 位 ARM）", "photocraft", "free local", ""},
            {"串词工具箱", "复制自动换谐音字、一键出表情包，可导入 txt 串词 / 谐音表", "phrase", "free local", ""},
            {"寂零快跑", "导出等进度时玩的小游戏", "game", "free local", ""},
            {"P3D 工程工具", "Prisma3D 工程包：识别版本、修头、解包、数据报告", "p3d", "free local", ""},
    };

    /** 网页工具分类：{分类 key, 中文名, 一行说明}。 */
    private static final String[][] WEB_CATS = {
            {"w_sinc", "Sincerity 工具箱", "自制工具站 + 素材、字体、音效、模型、壁纸、生成器"},
            {"w_stock", "视频 / 图片素材", "免版权视频、照片、音效，剪短片时补素材"},
            {"w_skin", "皮肤 / 头像", "皮肤编辑器、皮肤库、头像渲染"},
            {"w_model", "模型 / 粒子 / 3D", "方块建模、粒子、原版资源浏览"},
            {"w_tex", "材质 / 资源包", "材质包生成、资源与模组平台"},
            {"w_build", "建筑 / 规划", "种子地图、配色、圆和旗帜、标题字"},
            {"w_cmd", "命令 / 数据", "命令生成、JSON、ID 速查、维基"},
            {"w_art", "像素 / 美术", "地图画、图片转方块、像素编辑器"},
            {"w_music", "音乐 / 音符盒", "音符盒、红石音乐、MIDI 素材"},
            {"w_comm", "社区 / 下载", "中文社区、资源站、官网"},
            {"w_serv", "服务器 / 实用", "状态查询、服务器列表、插件站"},
    };

    /**
     * 网页工具：{标题, 说明, 链接, 标签, 分类}。新增一家 = 加一行，
     * 自动进「全部」「免费」两页并落到对应分类下。
     *
     * <p>国内链接已实测：手机浏览器直接打开，不需要梯子；说明里带「（外网）」的是
     * 境外站点，个别需要自备网络环境。个别站点对自动化抓取返回 403，但浏览器（含手机版）正常可开。</p>
     */
    private static final String[][] WEB_TOOLS = {
            // ── Sincerity 工具箱 / 素材站 ────────────────────────────────
            {"Sincerity 工具箱", "网站 sincerity：下界坐标、刻换算、种子查找、皮肤渲染等 11 个在线工具", "http://110.42.53.159:4321/", "free web", "w_sinc"},
            {"MC 图标素材库", "图标与素材站，做包装和红石显示板能用", "https://mcicons.ccleaf.com", "free web", "w_sinc"},
            {"MC 立体字生成", "在线做 3D 立体标题字，封面和 LOGO 好使", "https://3dt.easecation.net", "free web", "w_sinc"},
            {"MC 音效库", "原版音效在线试听与下载，做短片配音用", "https://o.xbottle.top/mcsounds", "free web", "w_sinc"},
            {"MC 短片资源 · 模型", "语雀分享页：短片用的模型与素材", "https://www.yuque.com/mhmzh/shares/files", "free web", "w_sinc"},
            {"手绘抖动生成", "像素手绘的抖动 / 混色效果工具（外网）", "https://internet-janitor.itch.io/", "free web", "w_sinc"},
            {"建筑调色（blockcolors）", "按方块真实颜色挑建筑配色，做建筑和材质参考", "https://blockcolors.app", "free web", "w_sinc"},
            {"咕噜素材网", "字体与设计素材下载，做封面和头像用", "https://www.gulusc.com", "free web", "w_sinc"},
            {"自定义纸模", "像素模型出图纸，打印就能折（外网）", "https://www.pixelpapercraft.com/", "free web", "w_sinc"},
            {"anime.js 动效", "网页动效引擎，看演示学动画节奏（外网）", "https://animejs.com", "free web", "w_sinc"},
            {"文字动画生成器", "Space Type Generator：打字与文字动效（外网）", "https://spacetypegenerator.com", "free web", "w_sinc"},
            {"Sketchfab 3D 模型", "海量 3D / AR 模型，可下载（外网）", "https://sketchfab.com", "free web", "w_sinc"},
            {"Sketchfab 手绘模型", "只筛可下载的手绘风模型，按点赞排（外网）", "https://sketchfab.com/search?features=downloadable&q=tag%3Ahandpainted&sort_by=-likeCount&type=models", "free web", "w_sinc"},
            {"MC 壁纸站", "minepix：Minecraft 壁纸下载", "https://www.minepix.app", "free web", "w_sinc"},
            {"MC 头像生成器", "mccag：在线生成 MC 风格头像", "https://mccag.cn", "free web", "w_sinc"},
            {"真实城市地图生成", "arnismc：真实地图一键生成城市存档", "https://arnismc.com/", "free web", "w_sinc"},

            // ── 视频 / 图片素材（剪短片时补素材）──────────────────────────
            {"Pixabay", "免版权图库 + 视频 + 音效，什么都能兜一点（外网）", "https://pixabay.com/", "free web", "w_stock"},
            {"Pexels", "免版权高清视频和照片，下载不用注册（外网）", "https://www.pexels.com/", "free web", "w_stock"},
            {"视频 520 · 模板", "国内视频素材站：短视频模板、背景视频", "https://shipin520.com/shipin-mb/", "free web", "w_stock"},
            {"Dareful", "4K / HD 免版权实拍素材，可商用（外网）", "https://dareful.com/", "free web", "w_stock"},
            {"Videezy", "视频素材加 AE 模板，分免费和 Pro（外网）", "https://www.videezy.com/", "free web", "w_stock"},
            {"Coverr", "实拍空镜视频，片头转场当背景好用（外网）", "https://coverr.co/", "free web", "w_stock"},
            {"爱给网", "国内综合素材：音效、配乐、视频、3D、图片", "https://aigei.com/", "free web", "w_stock"},
            {"光厂（VJ 网）", "国内视频素材站：片头、AE 模板、背景视频，部分要付费", "https://guangchang.com/", "free web", "w_stock"},

            // ── 皮肤 / 头像 ─────────────────────────────────────────────
            {"Mineskin.org", "皮肤上传，拿到链接能直接贴进启动器", "https://mineskin.org/", "free web", "w_skin"},
            {"Laby.net", "查玩家皮肤、披风和历史名字", "https://laby.net/", "free web", "w_skin"},
            {"MinecraftSkins.net", "另一家皮肤库，可以直接下 PNG", "https://www.minecraftskins.net/", "free web", "w_skin"},
            {"Mineskin.pro", "3D 皮肤编辑器，能调光照，界面是中文", "https://mineskin.pro/", "free web", "w_skin"},
            {"TDoGMC Studio", "国内皮肤编辑器，工程能存云端", "https://studio.tdogmc.cn/", "free web", "w_skin"},
            {"McFun 皮肤编辑器", "3D 上涂色，也能切到 2D 展开图改", "https://www.mcshuo.com/tools/skin-editor", "free web", "w_skin"},
            {"LittleSkin 皮肤站", "国内皮肤站，能存自己的皮肤", "https://littleskin.cn/", "free web", "w_skin"},
            {"MCSkinSearch", "搜皮肤，下下来就是 64×64 的 PNG", "https://mcskinsearch.com/", "free web", "w_skin"},
            {"SkinMC 皮肤站", "在皮肤库里翻别人的皮肤", "https://skinmc.net/", "free web", "w_skin"},
            {"MinecraftSkins 编辑器", "SkinDex 皮肤库，带在线编辑器", "https://www.minecraftskins.com/skin-editor/", "free web", "w_skin"},
            {"MCTools.gg 皮肤", "皮肤、披风、旗帜都能画", "https://mctools.gg/skin-editor", "free web", "w_skin"},
            {"mc-tools.net 皮肤", "直接在 3D 模型上涂色", "https://mc-tools.net/skin-editor", "free web", "w_skin"},
            {"Mojavatar 3D 头像", "把皮肤做成 3D 头像", "https://nogard.dev/tools/mojavatar-maker", "free web", "w_skin"},
            {"Q 版皮肤生成器", "迷你 Q 版 2D 皮肤", "https://nogard.dev/tools/minecraft-chibi-skin-maker", "free web", "w_skin"},
            {"NameMC", "查皮肤和披风", "https://namemc.com", "free web", "w_skin"},
            {"MC-Heads 头像", "给个头像图片链接", "https://mc-heads.net", "free web", "w_skin"},
            {"Crafatar 头像", "头像渲染，能指定尺寸和叠加层", "https://crafatar.com", "free web", "w_skin"},
            {"Minotar 头像", "一行网址就是头像", "https://minotar.net", "free web", "w_skin"},
            {"Planet Minecraft 皮肤", "老牌皮肤编辑器，网页直接用", "https://www.planetminecraft.com/skin-editor/", "free web", "w_skin"},

            // ── 模型 / 粒子 / 3D ────────────────────────────────────────
            {"Blockbench 官网", "桌面版下载，做模型材质的正主", "https://blockbench.net/", "free web", "w_model"},
            {"Blockbench 在线版", "官方网页版，方块建模和动画", "https://web.blockbench.net", "free web", "w_model"},
            {"Blockbench 中文站", "教程、下载、插件说明", "https://www.blockbench.com.cn/", "free web", "w_model"},
            {"Snowstorm 粒子", "官方网页版粒子编辑器", "https://snowstorm.app", "free web", "w_model"},
            {"MC 资源浏览器", "翻原版贴图、模型、音效，能下载", "https://mcasset.cloud", "free web", "w_model"},
            {"MCProfiles 工具集", "3D 皮肤、渲染、旗帜、命令生成", "https://mcprofiles.me/tools", "free web", "w_model"},
            {"MCTools.gg", "整套在线工具，皮肤旗帜资源包都有", "https://mctools.gg/", "free web", "w_model"},

            // ── 材质 / 资源包 ──────────────────────────────────────────
            {"Fabric 官网", "装模组用的加载器，下载和文档都在这", "https://fabricmc.net/", "free web", "w_tex"},
            {"NeoForge 官网", "1.20.2 之后主流的新加载器", "https://neoforged.net/", "free web", "w_tex"},
            {"Quilt 官网", "Fabric 的衍生加载器，多数 Fabric 模组能直接用", "https://quiltmc.org/", "free web", "w_tex"},
            {"Iris 光影", "光影加载器，配 Sodium 一起用", "https://irisshaders.dev/", "free web", "w_tex"},
            {"Modrinth 光影", "光影包下载，按版本和加载器筛", "https://modrinth.com/shaders", "free web", "w_tex"},
            {"材质工坊 mcsmi", "AI 生成材质包，支持 1.8 到 1.21", "https://mcsmi.com/", "free web", "w_tex"},
            {"CreateTextures", "在线做材质包、皮肤、图腾", "https://createtextures.com/", "free web", "w_tex"},
            {"Vanilla Tweaks", "勾选式生成原版优化资源包和数据包", "https://vanillatweaks.net", "free web", "w_tex"},
            {"MC Toolbox", "130 多个工具，命令、合成、皮肤、包编辑", "https://mctoolbox.net/zh-cn", "free web", "w_tex"},
            {"MC ToolHub", "65 个工具，命令、NBT、结构、资源包", "https://mctoolhub.com/", "free web", "w_tex"},
            {"Modrinth", "模组、资源包、光影、插件", "https://modrinth.com", "free web", "w_tex"},
            {"9Minecraft", "材质、地图、模组下载", "https://www.9minecraft.net/", "free web", "w_tex"},
            {"MCPEDL", "基岩版模组、地图、材质", "https://mcpedl.com", "free web", "w_tex"},
            {"CurseForge", "模组、材质、地图，量最大", "https://www.curseforge.com/minecraft", "free web", "w_tex"},

            // ── 建筑 / 规划 ────────────────────────────────────────────
            {"MCSeedMap", "种子地图，基岩版也能对得上", "https://mcseedmap.net/", "free web", "w_build"},
            {"SeedMap.org", "另一个种子地图，标记更全", "https://seedmap.org/", "free web", "w_build"},
            {"Chunkbase 种子地图", "查群系、结构、史莱姆区块", "https://www.chunkbase.com/apps/seed-map", "free web", "w_build"},
            {"方块配色板", "按方块实际颜色挑建筑配色", "https://blockcolors.app", "free web", "w_build"},
            {"BlockPalettes", "看别人的建筑配色，直接照着配", "https://www.blockpalettes.com/", "free web", "w_build"},
            {"像素圆生成器", "像素圆、椭圆、球体的建造参考", "https://donatstudios.com/PixelCircleGenerator", "free web", "w_build"},
            {"旗帜设计器", "在线画旗帜图案", "https://www.needcoolshoes.com/banner", "free web", "w_build"},
            {"TextCraft 标题字", "做 Minecraft 风格的标题和 LOGO", "https://textcraft.net/", "free web", "w_build"},
            {"Minecraft Tools", "附魔、药水、燃料、信标这些计算器", "https://minecraft.tools", "free web", "w_build"},

            // ── 命令 / 数据 ────────────────────────────────────────────
            {"Misode 工具集", "战利品表、进度、世界生成的数据包生成器", "https://misode.github.io/", "free web", "w_cmd"},
            {"bedrock.dev", "基岩版文档，命令和组件都在这", "https://bedrock.dev/", "free web", "w_cmd"},
            {"基岩版附加包教程", "行为包、资源包怎么写，例子能直接抄", "https://wiki.bedrock.dev/", "free web", "w_cmd"},
            {"Modrinth 数据包", "数据包下载，不装模组也能换玩法", "https://modrinth.com/datapacks", "free web", "w_cmd"},
            {"MCStacker 命令生成", "give、summon、setblock 图形化生成", "https://mcstacker.net", "free web", "w_cmd"},
            {"Minecraft JSON 生成", "模型、方块、配方的 JSON 生成器", "https://minecraftjson.com/", "free web", "w_cmd"},
            {"Item IDs 速查", "方块和物品 ID、配方查询", "https://minecraftitemids.com", "free web", "w_cmd"},
            {"MC 百科", "中文资料最全的模组和方块百科", "https://www.mcmod.cn", "free web", "w_cmd"},
            {"MC 百科工具", "计算器、合成表这类小工具", "https://www.mcmod.cn/tools/", "free web", "w_cmd"},
            {"中文 Minecraft Wiki", "方块、机制、教程都在这", "https://zh.minecraft.wiki", "free web", "w_cmd"},
            {"DigMinecraft", "图文教程，配合成和附魔工具", "https://www.digminecraft.com/", "free web", "w_cmd"},
            {"红石电路模拟", "在线搭逻辑电路（Falstad）", "https://www.falstad.com/circuit/", "free web", "w_cmd"},
            {"中文指令生成器", "give、tp、物品，图形化生成", "https://www.guoping123.com/wdsjzl/wap", "free web", "w_cmd"},
            {"中文指令大全", "指令表，每条都有说明", "https://www.minecraftzw.com/31270.html", "free web", "w_cmd"},
            {"中文 Wiki 命令页", "每个命令的参数和用法", "https://zh.minecraft.wiki/w/%E5%91%BD%E4%BB%A4", "free web", "w_cmd"},
            {"中文 Wiki 命令方块", "命令方块怎么用，有教程", "https://zh.minecraft.wiki/w/%E5%91%BD%E4%BB%A4%E6%96%B9%E5%9D%97", "free web", "w_cmd"},
            {"基岩版官方命令文档", "微软官方，基岩版全部命令", "https://learn.microsoft.com/en-us/minecraft/creator/commands/commands", "free web", "w_cmd"},
            {"国际 Wiki 命令页", "英文索引，能查版本差异", "https://minecraft.wiki/w/Commands", "free web", "w_cmd"},
            {"颜色代码表", "Java 和基岩的颜色、格式代码", "https://minecraftitemids.com/color-codes", "free web", "w_cmd"},
            {"颜色代码生成", "选颜色就出代码，能预览", "https://minecraft.tools/en/color-code.php", "free web", "w_cmd"},
            {"give 生成器", "生成 /give，能带 NBT", "https://www.gamergeeks.net/apps/minecraft/give-command-generator", "free web", "w_cmd"},

            // ── 像素 / 美术 ────────────────────────────────────────────
            {"Piskel", "在线像素画，画材质和皮肤都行", "https://piskelapp.com/", "free web", "w_art"},
            {"图片转像素画", "传图，出像素画和拼豆图纸", "https://i2tools.com/", "free web", "w_art"},
            {"我嘞个豆", "传图转像素画，做地图画或贴图参考", "https://www.ohmybead.cn/", "free web", "w_art"},
            {"Lospec 配色板", "像素画配色板，能直接取色", "https://lospec.com/palette-list", "free web", "w_art"},
            {"Pixilart", "在线画像素画，贴图图标都行", "https://www.pixilart.com", "free web", "w_art"},
            {"MC 像素画", "像素画、地图画、3D 雕塑、红石音乐", "https://www.mcpixelart.com/", "free web", "w_art"},
            {"MinecraftArt", "图片转方块，出地图画和原理图", "https://www.minecraftart.net/", "free web", "w_art"},
            {"MapartCraft", "地图画生成，出原理图和 map.dat", "https://rebane2001.com/mapartcraft/", "free web", "w_art"},

            // ── 社区 / 下载 ────────────────────────────────────────────
            {"苦力怕论坛", "国内社区，基岩版资源和教程", "https://klpbbs.com", "free web", "w_comm"},
            {"MineBBS", "国内社区，基岩版模组和地图", "https://www.minebbs.com", "free web", "w_comm"},
            {"我的世界中文网", "资讯、教程、工具合集", "https://www.mczfw.com/", "free web", "w_comm"},
            {"网易我的世界", "国内官网，资源和公告", "https://mc.163.com", "free web", "w_comm"},
            {"Minecraft 官网", "官方中文站", "https://www.minecraft.net/zh-hans", "free web", "w_comm"},
            {"OptiFine 官网", "Java 版优化和光影前置", "https://optifine.net/", "free web", "w_comm"},
            {"McFun 社区", "社区，皮肤、教程、工具", "https://www.mcshuo.com/", "free web", "w_comm"},
            {"MinecraftMaps", "建筑和冒险地图下载", "https://www.minecraftmaps.com/", "free web", "w_comm"},

            // ── 音乐 / 音符盒 ──────────────────────────────────────────
            {"Note Block Studio", "音符盒音乐编辑器，认 .nbs", "https://noteblock.studio/", "free web", "w_music"},
            {"OpenNBS 官网", "开源音符盒播放器", "https://opennbs.org/", "free web", "w_music"},
            {"Online Sequencer", "在线编曲，导 MIDI 做红石音乐", "https://onlinesequencer.net/", "free web", "w_music"},
            {"MidiShow MIDI", "中文 MIDI 下载站，红石音乐素材", "https://www.midishow.com/", "free web", "w_music"},

            // ── 服务器 / 实用 ──────────────────────────────────────────
            {"PaperMC", "Paper 服务端下载，联机开服常用它", "https://papermc.io/", "free web", "w_serv"},
            {"GeyserMC", "让基岩版连上 Java 服，互通插件", "https://geysermc.org/", "free web", "w_serv"},
            {"ViaVersion", "让高版本客户端进低版本服务器", "https://viaversion.com/", "free web", "w_serv"},
            {"Server.pro", "免费开服，网页里点几下就起来", "https://server.pro/", "free web", "w_serv"},
            {"MinecraftServers.org", "服务器列表，按版本和玩法筛", "https://minecraftservers.org/", "free web", "w_serv"},
            {"mclo.gs", "贴日志出诊断，报错看不懂就丢这", "https://mclo.gs/", "free web", "w_serv"},
            {"mcsrvstat 状态", "输入地址查服务器在线状态和人数", "https://mcsrvstat.us", "free web", "w_serv"},
            {"Minecraft-MP", "服务器列表，找服和开服信息", "https://minecraft-mp.com", "free web", "w_serv"},
            {"Hangar 插件站", "PaperMC 官方插件站", "https://hangar.papermc.io/", "free web", "w_serv"},
            {"mcstatus.io", "Java 和基岩服务器状态", "https://mcstatus.io/", "free web", "w_serv"},
            {"MC-Status", "中文的服务器 Ping 查询", "https://www.mc-status.com/", "free web", "w_serv"},
            {"MineChecker", "状态、在线人数、延迟", "https://minechecker.com/", "free web", "w_serv"},
            {"MinecraftStatus", "服务器状态，带历史记录", "https://minecraftserverstatus.com/", "free web", "w_serv"},
            {"MCStatus.org", "服务器玩家数曲线", "https://mcstatus.org/", "free web", "w_serv"},
            {"Aternos 免费开服", "免费开服面板，手机能管", "https://aternos.org/", "free web", "w_serv"},
            {"Minehut 免费开服", "免费的 Java 服务器", "https://minehut.com/", "free web", "w_serv"},
            {"exaroton 按小时开服", "按小时计费，手机管理", "https://exaroton.com/", "free web", "w_serv"},
            {"SpigotMC 插件站", "服务端插件站（浏览器可开）", "https://www.spigotmc.org/", "free web", "w_serv"},
    };

    /** 卡片索引：用于搜索 / 分类筛选（卡片 → 行 / 网格 / 小节标题）。 */
    private static final class CardRef {
        final View card;
        final LinearLayout grid;
        final View header;
        final String haystack;
        final String cat;

        CardRef(View card, LinearLayout grid, View header, String haystack, String cat) {
            this.card = card;
            this.grid = grid;
            this.header = header;
            this.haystack = haystack;
            this.cat = cat;
        }
    }

    private static final String KEY_FRAGMENTS_STATE = "android:support:fragments";
    private static final String KEY_SAVED_STATE_REGISTRY = "androidx.lifecycle.BundlableSavedStateRegistry.key";

    /**
     * 清掉 FragmentManager 保存的 fragment 状态（含 NavHostFragment 的 navControllerState / back stack）。
     * 注意：FragmentManager 在 AndroidX 里通过 {@code SavedStateRegistry} 注册
     * {@code "android:support:fragments"} 这个 provider，状态实际存在 Activity savedInstanceState
     * 的 {@code "androidx.lifecycle.BundlableSavedStateRegistry.key"} 子 Bundle 里，不在顶层 ——
     * 只 remove 顶层 key 是删不掉的（5.67/5.68 的崩溃即由此而来）。
     */
    private static Bundle cleanNavSavedState(Bundle savedInstanceState) {
        if (savedInstanceState == null) return null;
        Bundle clean = new Bundle(savedInstanceState);
        clean.remove(KEY_FRAGMENTS_STATE);
        try {
            Bundle reg = clean.getBundle(KEY_SAVED_STATE_REGISTRY);
            if (reg != null) {
                Bundle reg2 = new Bundle(reg);
                reg2.remove(KEY_FRAGMENTS_STATE);
                reg2.remove("android-support-nav:fragment:navControllerState");
                clean.putBundle(KEY_SAVED_STATE_REGISTRY, reg2);
            }
        } catch (Throwable ignored) {
        }
        return clean;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Stage 4.2：插件页签目的地是运行时用 View.generateViewId() 动态加进 nav_graph 的，
        // 进程重建 / recreate 时 NavController 会从 savedInstanceState 恢复上一次的 back stack，
        // 而此刻 addPluginDestinations() 还没执行（它在 buildRoot() 里才跑），graph 中只有 5 个
        // 静态目的地，于是抛 "Restoring the Navigation back stack failed: destination X cannot be found"
        // 直接让 MainActivity 启动崩溃（X 为上次进程 View.generateViewId() 生成的小整数 1/2/4/5）。
        // 本 App 的 FragmentManager 只承载 NavHostFragment 一个容器，切页状态由 pluginPageViews /
        // syncPluginLayer 管理，不需要恢复 Navigation 的 back stack。清掉保存的 fragment 状态，
        // 让 NavController 每次从 startDestination 干净起步，再由 redirectInitialDestination()
        // 落到插件首页，即可根治。
        super.onCreate(cleanNavSavedState(savedInstanceState));
        // 桌面图标：12-31 起自动换成 2027 版，1-07 之后自动换回（原在启动闸门最前执行，现迁至主入口）
        try {
            com.mineways.newyear.IconSwitch.apply(this);
            com.mineways.newyear.IconSwitch.ensureAlarm(this);
        } catch (Throwable ignored) {}
        BG = com.mineways.ui.MwViews.bg(this);
        PANEL = com.mineways.ui.MwViews.surface(this);
        LINE = com.mineways.ui.MwViews.hairline(this);
        TEXT = com.mineways.ui.MwViews.text(this);
        DIM = com.mineways.ui.MwViews.text2(this);
        DIM2 = com.mineways.ui.MwViews.text3(this);
        ACCENT = com.mineways.ui.MwViews.style(this).accent;
        setContentView(buildRoot());
        sHome = new java.lang.ref.WeakReference<>(this);
        // 首次启动：未同意服务条款/用户协议/隐私声明之前，权限申请、公告、定时任务一律不执行
        if (!com.mineways.LegalConsent.ensure(this)) {
            // 标记协议未完成。onResume 必须直接返回，不能再走云控对照，
            // 否则 builtWithCloudVersion 还是空串，onResume 会立刻 recreate，
            // 新 Activity 又弹协议，形成「一直刷新、按钮点不动」的死循环。
            legalPending = true;
            builtWithCloudVersion = cloudStamp();
            return;
        }
        legalPending = false;
        // 通知权限：新年祝福要靠系统通知送达，启动就问一次（Android 13+ 才需要）
        requestNotificationPermission();
        // 新年祝福：App 一启动就把明年 1/1 0 点的闹钟设上（开机广播也会重设）
        try {
            // 先记首次使用时间（老用户从账本回溯），标题要靠它区分「老朋友」
            com.mineways.newyear.NewYearGreeting.ensureFirstSeen(this);
            com.mineways.newyear.NewYearGreeting.ensureScheduled(this);
        } catch (Throwable ignored) {}
        // 记下"这次建列表用的是哪一份云端配置"，onResume 里对照版本号+生效次数，不一致就重建
        builtWithCloudVersion = cloudStamp();
        WatermarkView.attach(this);
        AvatarLoader.init(getCacheDir());     // 社区头像的磁盘缓存目录（cacheDir/avatar）
        // 云端功能目录：先用上次有效缓存立刻生效，再后台拉 features.txt 刷新
        com.mineways.cloud.CloudCatalog.init(this);
        // 后台静默检查更新：不阻塞进主界面，有新版本时在顶栏显示蓝色「更新」按钮
        UpdateGateActivity.checkInBackground(this);
        // 守护的自动值守要排在云控之后：guard_on 没下发就不起，本地记住的意愿不能绕过闸门
        com.mineways.guardlink.GuardLinkActivity.autostartIfWanted(this);
        // 公告必须排在云控之后：notice_off / notice_ids 这些开关要读得到配置，
        // 否则首次启动时 gate 还是空的，云端配了「停发」也拦不住。
        AnnouncementCenter.checkAndShow(this);  // 仓库根目录 ovo.txt 公告：命中条件就弹，没有就算了
        // 订阅进度；顺便把当前状态画出来 —— 后台那一趟可能早就在跑了
        com.mineways.cloud.CloudCatalog.setProgressListener(this::renderCloudProgress);
        renderCloudProgress(com.mineways.cloud.CloudCatalog.progress());
        // 启动不再弹任何问答窗：登录改成「关于」页手动登录，白名单只认登录账号
        // 起始目的地由 NavHost 自己落位，栏状态在目的地回调里同步

        // 独立进程（Mine-imator 等）崩了它自己没机会复制；主界面有焦点，这里补一次：
        // 有未读的崩溃/错误日志就弹出来并自动复制到剪贴板
        com.mineways.AppLog.pickup(this);
    }

    /** 建列表时用的云端版本；回到前台时和当前生效版本比，不一样就重建界面。 */
    private String builtWithCloudVersion = "";

    /**
     * 上次渲染界面时用的是不是新年主题。
     *
     * <p>存在的理由：{@code IconSwitch.apply()} 只报告「它自己算出来的状态变了」。
     * 闹钟（{@code NewYearReceiver}）在后台进程里已经把 {@code FestivalTheme} 的静态
     * {@code sOn} 改了，用户回 App 时 apply 看到状态已到位就返回 false —— 于是既不
     * {@code MwFestival.bump()} 也不刷新原生 View 树，界面停在切换前那一帧。
     * 拿这个字段再比一次，才能真正做到「开关同步」。
     */
    private boolean festivalRenderedOn = false;
    /** 是否已经渲染过至少一次（首帧不做无意义的重组）。 */
    private boolean festivalRenderKnown = false;

    /** 前台跨年检查：每 60 秒比一次日期，跨过窗口边界就把主题切过来。 */
    private final Runnable festivalTick = new Runnable() {
        @Override
        public void run() {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            try {
                // refresh 自己会判 TTL/云控/日期；这里只负责「periodically 叫醒它」
                com.mineways.newyear.FestivalTheme.refresh(MainActivity.this);
                boolean nowOn = com.mineways.newyear.FestivalTheme.active();
                if (!festivalRenderKnown || nowOn != festivalRenderedOn) {
                    festivalRenderedOn = nowOn;
                    festivalRenderKnown = true;
                    com.mineways.ui.MwFestival.INSTANCE.bump();
                    refreshThemeViews();
                    try {
                        com.mineways.ui.skin.MwSkin.onFestival(
                                MainActivity.this, nowOn);
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
            postFestivalTick();
        }
    };

    private void postFestivalTick() {
        try {
            if (isFinishing() || isDestroyed()) {
                return;
            }
            getWindow().getDecorView().removeCallbacks(festivalTick);
            getWindow().getDecorView().postDelayed(festivalTick, 60000L);
        } catch (Throwable ignored) {
        }
    }

    private void cancelFestivalTick() {
        try {
            getWindow().getDecorView().removeCallbacks(festivalTick);
        } catch (Throwable ignored) {
        }
    }

    /** 隐私政策还没同意：这段时间 onResume 直接返回，禁止任何 recreate/云控重建。 */
    private boolean legalPending;

    /**
     * 这次界面是照着哪一份配置建的：<b>版本号 + 生效次数</b>。只用版本号不够 —— 同一版本号
     * 被重新下发（内容改了、版本没 bump）时比不出来，就会停在旧界面。
     */
    private String cloudStamp() {
        return com.mineways.cloud.CloudCatalog.appliedVersion()
                + "#" + com.mineways.cloud.CloudCatalog.appliedRevision();
    }

    /*
     * 后台拉取经常赶在 MainActivity 还没 resume 时完成，那种时候 CloudCatalog 的
     * recreate() 拿不到 Activity，界面就会停在旧档位（真机现象：提示说"生效 17 条"、
     * 主界面没变化）。所以界面自己每次回前台对照一次，担起这个责任。
     */
    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            // 窗口真正有焦点后才复制：部分 ROM 会丢弃无焦点时的剪贴板写入
            com.mineways.AppLog.flushPendingCopy(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 协议没同意前什么都不做：尤其是后面的云控版本对照，会在这里反复 recreate，
        // 把刚弹出来的协议对话框一遍遍换掉，用户看到的就是「一直刷新、点不了」。
        if (legalPending) {
            return;
        }
        // 插件页签（整页接管）回前台刷新：登录态 / 云控 / 主题可能刚变，通知存活的页签页重取数据
        try {
            com.mineways.plugin.PluginTabView.dispatchResume();
        } catch (Throwable ignored) {
        }
        // 插件页签热刷新：插件启停后 contributes.tabs 变了，回前台重建一次，不必重启应用。
        try {
            String sig = pluginTabsSignature();
            if (!sig.equals(tabsBuiltSig)) {
                tabsBuiltSig = sig;
                recreate();
                return;
            }
        } catch (Throwable ignored) {
        }
        // 主题/布局保存过：回首页只重建一次，避免每次 onResume 都闪。
        try {
            if (com.mineways.ui.skin.MwSkin.consumeDirty()) {
                recreate();
                return;
            }
        } catch (Throwable ignored) {
        }
        // 创作账本：回到首页 = 上一个功能页停留结束，结算时长（必须在 recreate 早退分支之前）
        // 与 opened 同一条后台单线程，FIFO 保序；不阻塞主线程
        try {
            final android.content.Context appCtx = getApplicationContext();
            USAGE_IO.execute(() -> {
                try {
                    com.mineways.stats.FeatureUsage.closed(appCtx);
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {}
        // 桌面图标 + 新年主题：跨过窗口边界或云控改过配置后，进一次 App 就切到位
        //（幂等，没变就零开销；变了才通知界面重组）
        try {
            // 插件节庆覆盖先装回（主题包里的 festival 对象 / AFFPlugin.festivalSet 写的）
            com.mineways.newyear.FestivalApi.boot(this);
            boolean applied = com.mineways.newyear.IconSwitch.apply(this);
            /*
             * 闹钟可能在后台进程里已经把 FestivalTheme 的静态 sOn 改了，此时 apply
             * 看到状态已到位就返回 false。只用 applied 判断会漏掉这种情况 ——
             * 界面停在切换前那一帧，用户看到的还是旧配色。这里拿「上次渲染用的值」
             * 再比一次，才是真正的同步。
             */
            boolean nowFestival = com.mineways.newyear.FestivalTheme.active();
            if (applied || !festivalRenderKnown || nowFestival != festivalRenderedOn) {
                festivalRenderedOn = nowFestival;
                festivalRenderKnown = true;
                com.mineways.ui.MwFestival.INSTANCE.bump();
                refreshThemeViews();
            }
            com.mineways.newyear.IconSwitch.ensureAlarm(this);
        } catch (Throwable ignored) {}
        // App 蹲在前台跨年（12-31 23:59 → 01-01 00:00）也要切，不能只靠 onResume
        postFestivalTick();
        // 新年祝福兜底：1/1–1/7 内首次进 App 弹窗
        // 注意两条判断要分开：checkAndFire 只在今年还没发过通知时为真，
        // 但通知可能早就发过了（用户没点），所以窗口内进 App 也要弹，弹窗自身按年份去重。
        try {
            boolean fired = com.mineways.newyear.NewYearGreeting.checkAndFire(this);
            // 有 Shizuku 就顺手把精确闹钟权限放开，闹钟从"大概准"变成"准点"
            com.mineways.newyear.NewYearGreeting.tryArmExact(this);
            // 跨年开场：节日窗口内首次启动播一次（约 2.2 秒，可点击跳过）。
            // 播完再弹祝福，避免「开场 + 公告弹窗」两层同时压上来。
            // 调试：切图标会重启 Activity，重启回来后在这里补播第二次开场 + 祝福
            boolean intro = consumeDebugNewYearReplay()
                    || com.mineways.ui.NewYearIntro.maybeShow(this, this::showNewYearDialog);
            if (!intro) {
                if (fired || com.mineways.newyear.NewYearGreeting.inWindow(this)
                        || com.mineways.newyear.FestivalTheme.isDebugForced(this)) {
                    showNewYearDialog();
                } else if (isNewYearIntent(getIntent())) {
                    showNewYearDialog();
                    clearNewYearIntent();
                }
            }
        } catch (Throwable ignored) {}
        // AI 的放行人群/环境跟登录态有关：回前台重算一次（白名单可能刚登录/过期）
        com.mineways.AiAccess.refresh(this);
        // 悬浮条：可能在音乐页里刚答完「退出后要不要在软件内播放」，回来就要按新答案决定画不画
        if (musicFloat != null) {
            musicFloat.refresh();
        }
        String now = cloudStamp();
        if (!now.equals(builtWithCloudVersion)) {
            builtWithCloudVersion = now;
            HomeIndex.invalidate();
            recreate();
            return;
        }
        // 回前台：下载线程一直在跑，这里只是把它的当前状态接回界面
        renderCloudProgress(com.mineways.cloud.CloudCatalog.progress());
        // 进程被系统回收过的话那趟真的死了，回前台补一次（拿到过配置就不折腾）
        com.mineways.cloud.CloudCatalog.resumeIfNeeded(this);
    }

    @Override
    protected void onPause() {
        // 后台不再每分钟查日期：后台切换由 IconSwitch.ensureAlarm 的闹钟负责，
        // 前台定时器只覆盖「用户盯着屏幕跨年」这一种场景，离开就停，别白耗电。
        cancelFestivalTick();
        super.onPause();
    }

    /**
     * AI 用 {@code pick} 工具让用户自己选文件时，选择器是从这个 Activity 发出去的，
     * 结果也必须由它转交 —— 对话面板只是叠在界面上的一层 View，收不到 onActivityResult。
     */
    /** 启动即申请通知权限（POST_NOTIFICATIONS，Android 13+）。拒绝也不影响其它功能。 */
    private void requestNotificationPermission() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                com.mineways.plugin.PluginHooks.requestPermission(this,
                        new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 9133);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 新年弹窗：祝福文案 + 「查看创作数据」按钮（复用年度报告面板，但这次只作数据统计展示）。
     * 用 pref 保证同一年只弹一次，避免每次 onResume 都弹。
     */
    private void showNewYearDialog() {
        showNewYearDialog(false);
    }

    /**
     * 调试：把「桌面图标 + 新年主题」一起在常规 / 2027 之间来回切一次，返回值拼到提示里。
     *
     * <p>图标走 activity-alias 的启用状态，主题走 {@link com.mineways.newyear.FestivalTheme}
     * 的静态状态；两边都切完再 {@code MwFestival.bump()} 通知 Compose 重组，并对原生 View 树
     * 重写一次视觉 —— 否则当前这一屏要等下次进页面才变色。
     * 正常路径由 {@code IconSwitch.apply} 按日期决定，下次进 App 会自动还原。
     */
    private String debugToggleFestival() {
        try {
            boolean on = com.mineways.newyear.FestivalTheme.active()
                    || com.mineways.newyear.IconSwitch.isNewYearIcon(this);
            if (on) {
                com.mineways.newyear.IconSwitch.forceDefault(this);
                com.mineways.newyear.FestivalTheme.forceDefault(this);
                com.mineways.ui.MwFestival.INSTANCE.bump();
                refreshThemeViews();
                return " · 图标/主题已还原";
            }
            com.mineways.newyear.IconSwitch.forceNewYear(this);
            com.mineways.newyear.FestivalTheme.forceNewYear(this);
            com.mineways.ui.MwFestival.INSTANCE.bump();
            refreshThemeViews();
            return " · 图标/主题已换 2027";
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * 调试：完整走一遍新年演示。
     * 强制切新年主题 → 清「今年播过/弹过」→ 播开场 → 开场结束弹祝福。
     * 开场加不上时直接弹祝福，不会因为开场失败而什么都看不到。
     */
    private void debugFireNewYear() {
        /*
         * 不再要求「处于节日窗口」。
         *
         * 之前这里加了一道 inWindow() 守卫，结果就是：11 月测试期连点 10 次毫无反应，
         * 落雪、堆雪、开场、祝福一个都验证不了 —— 把开发调试入口锁死了。
         *
         * 门槛本来就在入口上：3 秒内连点「立即刷新」10 次，普通用户不会碰到。
         * 强制态只写在本机 prefs，下次冷启动按日期自动还原，不会把节日皮肤发给所有人。
         */
        try {
            // 不切桌面图标：setComponentEnabledSetting 动的是 LAUNCHER alias，
            // 部分系统会重建 Activity，开场和强制态一起丢，表现就是「闪退并回到普通主题」。
            com.mineways.newyear.FestivalTheme.forceNewYear(this);
            com.mineways.ui.MwFestival.INSTANCE.bump();
            refreshThemeViews();
            com.mineways.ui.NewYearIntro.resetForDebug(this);
            com.mineways.ui.NewYearDialog.resetForDebug(this);
        } catch (Throwable ignored) {
        }
        boolean intro = false;
        try {
            intro = com.mineways.ui.NewYearIntro.maybeShow(
                    this, this::showNewYearDialog, true);
        } catch (Throwable ignored) {
        }
        if (!intro) {
            showNewYearDialog(true);
        }
        // 开场卡住、回调丢失、Activity 被重建，4 秒后都补一次祝福。
        // showNewYearDialog 自己有年份去重，开场正常弹过就不会重复。
        try {
            getWindow().getDecorView().postDelayed(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    showNewYearDialog(false);
                }
            }, 4000L);
        } catch (Throwable ignored) {
        }
        toast(intro ? "新年演示：开场播放中，4 秒内必出祝福"
                : "新年演示：开场未启动，已直接弹祝福");
    }

    /** 调试：还原常规主题，并清掉演示期间的「已播」标记与跨进程强制态。 */
    private void debugRestoreNewYear() {
        try {
            // 先把节日开始前的用户主题快照写回去，再关节日态；
            // 否则 MwTokens 下一次重组会把快照清掉，只剩图标回退、主题还是新年底色。
            com.mineways.ui.skin.MwSkin.restoreFestivalSnapshot(this);
            // 同样不碰桌面图标，避免 alias 变更再触发一次 Activity 重建
            com.mineways.newyear.FestivalTheme.forceDefault(this);
            com.mineways.ui.MwFestival.INSTANCE.bump();
            refreshThemeViews();
            com.mineways.ui.NewYearIntro.resetForDebug(this);
            com.mineways.ui.NewYearDialog.resetForDebug(this);
            // 图标同样延迟切回，避免 alias 变更重建 Activity 把还原流程打断。
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                try {
                    com.mineways.newyear.IconSwitch.forceDefault(MainActivity.this);
                } catch (Throwable ignored) {
                }
            }, 700L);
            toast("已还原常规主题与图标");
        } catch (Throwable ignored) {
        }
    }

    /**
     * 隐藏调试入口：连点 10 次就演示一次，每次都从头播。
     * 还原走长按，不再用「第二次连点」，否则想看第二遍时反而会把主题关掉。
     */
    private void debugNewYearTap() {
        // 切图标改的是 LAUNCHER alias，部分启动器会立刻重建/重启 Activity，
        // 第一次播的开场与祝福会被一起打掉。所以：
        //   1) 先写持久标记（重启后补播第二次）；
        //   2) 播第一次开场 + 祝福；
        //   3) 再切图标，让系统重启到新年主题。
        try {
            getSharedPreferences("newyear", MODE_PRIVATE).edit()
                    .putBoolean(KEY_DEBUG_REPLAY, true).apply();
        } catch (Throwable ignored) {
        }
        debugFireNewYear();
        try {
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                try {
                    com.mineways.newyear.IconSwitch.forceNewYear(MainActivity.this);
                } catch (Throwable ignored) {
                }
            }, 700L);
        } catch (Throwable ignored) {
        }
    }

    /** 调试重播标记：切图标重启后，onResume 靠它补播第二次开场 + 祝福。 */
    private static final String KEY_DEBUG_REPLAY = "debug_replay";

    /**
     * 消费调试重播标记。返回 true 表示这次已经安排补播，调用方不要再走常规判定。
     *
     * <p>开场用 force 模式（跳过日期与「今年播过」），祝福同样 force，
     * 所以第二次一定能看到；结束后再把标记清掉。
     */
    private boolean consumeDebugNewYearReplay() {
        try {
            android.content.SharedPreferences sp =
                    getSharedPreferences("newyear", MODE_PRIVATE);
            if (!sp.getBoolean(KEY_DEBUG_REPLAY, false)) {
                return false;
            }
            sp.edit().putBoolean(KEY_DEBUG_REPLAY, false).apply();
            boolean intro = com.mineways.ui.NewYearIntro.maybeShow(
                    this, () -> showNewYearDialog(true), true);
            if (!intro) {
                showNewYearDialog(true);
            }
            // 开场回调丢失、或 Activity 又被重建时，4 秒后补一次祝福
            try {
                getWindow().getDecorView().postDelayed(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        showNewYearDialog(true);
                    }
                }, 4000L);
            } catch (Throwable ignored) {
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 主题切换后让原生 View 那一半立刻跟上（Compose 那半靠 MwFestival.bump 重组）。 */
    /**
     * 底部导航栏图标覆盖：插件 / 主题包用 SVG / 包内图片 / 外部 URL 定义的导航图标。
     * 对每个页签依次取「内置图标名」「页签名」两种键去查 {@link com.mineways.plugin.PluginIcons}；
     * 命中就换成位图，未命中（或加载失败）保持内置 drawable，绝不影响原图标。
     *
     * <p>在后台线程解码（外部 URL 可能要下载），回主线程灌给 glassNav。
     */
    private void applyNavIconOverrides() {
        if (glassNav == null) return;
        final java.util.List<Integer> vis = new ArrayList<>(navVisible());
        final int n = vis.size();
        if (n <= 0) return;
        final java.util.List<String> titles = new ArrayList<>();
        final java.util.List<Integer> icons = new ArrayList<>();
        final java.util.List<String> specs = new ArrayList<>();
        for (int idx : vis) {
            titles.add(idx >= 0 && idx < tabTitles.size() ? tabTitles.get(idx) : "");
            icons.add(idx >= 0 && idx < tabIcons.size() ? tabIcons.get(idx) : BASE_ICONS[0]);
            String sp = navPlan != null ? navPlan.icons.get(idx) : null;
            specs.add(sp == null ? "" : sp);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final java.util.List<android.graphics.Bitmap> out = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    android.graphics.Bitmap b = null;
                    try {
                        String spec = specs.get(i);
                        if (!spec.isEmpty()) {
                            b = com.mineways.plugin.PluginIcons.bitmapForSpec(MainActivity.this, spec);
                        }
                        String iconName = "";
                        if (b == null) {
                            try {
                                iconName = getResources().getResourceEntryName(icons.get(i));
                            } catch (Throwable ignored) {
                            }
                            if (!iconName.isEmpty()) {
                                b = com.mineways.plugin.PluginIcons.bitmapFor(MainActivity.this, iconName);
                            }
                        }
                        if (b == null) {
                            b = com.mineways.plugin.PluginIcons.bitmapFor(MainActivity.this, titles.get(i));
                        }
                    } catch (Throwable ignored) {
                    }
                    out.add(b);
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (glassNav != null && !isFinishing()) {
                            glassNav.setIconBitmaps(out);
                        }
                    }
                });
            }
        }, "nav-icon-override").start();
    }

    private void refreshThemeViews() {
        try {
            com.mineways.ui.MwViews.restyle(this);
        } catch (Throwable ignored) {
        }
        // 玻璃栏是原生壳 + Compose 内容，主题改完要显式把浓度和兜底色再灌一次，
        // 否则「玻璃浓度」滑块改了要等下次冷启动才生效。
        try {
            if (glassNav != null) {
                com.mineways.ui.skin.MwTheme th = com.mineways.ui.skin.MwSkin.load(this);
                glassNav.setGlass(th.getSurfaceAlpha(), th.getBg(),
                        com.mineways.ui.skin.MwSkin.glassTintArgb(th));
                glassNav.setSizes(th.getNavHeight(), th.getNavIconSize(), th.getNavLabelSize());
                glassNav.setColors(navAccent(), com.mineways.ui.MwViews.text3(this));
                applyNavBarStyle();
                applyNavIconOverrides();
            }
        } catch (Throwable ignored) {
        }
        // Stage 5：主题 / 新年主题（节庆）切换时，把新令牌推给常驻插件页（不重建 WebView）
        try {
            for (View v : pluginPageViews.values()) {
                if (v instanceof com.mineways.plugin.PluginTabView) {
                    ((com.mineways.plugin.PluginTabView) v).refreshThemeNow();
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private void showNewYearDialog(boolean force) {
        try {
            final String pk = "newyear_dialog_shown";
            int year = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
            android.content.SharedPreferences sp = getSharedPreferences("newyear", MODE_PRIVATE);
            if (!force && sp.getInt(pk, -1) == year) return;

            Runnable report = () -> {
                mwFx();
                startActivity(new android.content.Intent(this,
                        com.mineways.stats.ReportActivity.class));
            };
            boolean shown = com.mineways.ui.NewYearDialog.show(this, report,
                    this::showNewYearDialogLegacy);
            if (!shown) {
                shown = showNewYearDialogLegacy();
            }
            // 只有真的显示出来才记「今年弹过」。加不上就不记账，下次启动还能再试。
            if (shown) {
                sp.edit().putInt(pk, year).apply();
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 原生兜底祝福弹窗。
     *
     * <p>玻璃卡是 Compose 视图，可能因为生命周期/渲染问题加不上；
     * 这时退回系统 AlertDialog —— 丑，但保证用户看得到祝福。
     *
     * @return 是否成功显示
     */
    private boolean showNewYearDialogLegacy() {
        try {
            String title = com.mineways.newyear.NewYearGreeting.title(this);
            String text = com.mineways.newyear.NewYearGreeting.text(this);
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(text)
                    .setPositiveButton("查看创作数据", (d, w) -> {
                        mwFx();
                        startActivity(new android.content.Intent(this,
                                com.mineways.stats.ReportActivity.class));
                    })
                    .setNegativeButton("知道了", null)
                    .show();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private boolean isNewYearIntent(Intent i) {
        return i != null && i.getBooleanExtra(
                com.mineways.newyear.NewYearGreeting.EXTRA_SHOW_DIALOG, false);
    }

    private void clearNewYearIntent() {
        try {
            getIntent().removeExtra(com.mineways.newyear.NewYearGreeting.EXTRA_SHOW_DIALOG);
        } catch (Throwable ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (isNewYearIntent(intent)) {
            showNewYearDialog();
            clearNewYearIntent();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == com.mineways.ui.MwAi.REQ_PICK && com.mineways.AiOps.waitingForPick()) {
            com.mineways.ui.MwAi.handlePickResult(this, res, data);
        }
    }

    @Override
    protected void onDestroy() {        // 进度订阅必须摘掉：静态字段里留着一个 Activity 引用就是内存泄漏
        com.mineways.cloud.CloudCatalog.setProgressListener(null);
        if (sHome != null && sHome.get() == this) {
            sHome = null;
        }
        // 插件页签 WebView 的缓存由这里统一销毁（切页不销毁，只有 Activity 销毁 / 重建才回收）
        try {
            if (pluginLayer != null) pluginLayer.removeAllViews();
            for (View v : pluginPageViews.values()) {
                if (v instanceof com.mineways.plugin.PluginTabView) {
                    ((com.mineways.plugin.PluginTabView) v).destroy();
                }
            }
        } catch (Throwable ignored) {
        }
        pluginPageViews.clear();
        pluginLayer = null;
        shownPlugin = -1;
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        // 全屏 AI 开着时，返回键先收面板 —— 否则会直接切页/退出，用户会以为"卡住了"
        if (com.mineways.ui.MwAiBus.open.getValue()) {
            com.mineways.ui.MwAiBus.open.setValue(false);
            return;
        }
        // 返回键回「底栏第一个可见页签」（主题可隐藏/替换内置「全部」页签）
        int homeTab = navInternalAt(0);
        if (homeTab < 0) homeTab = 0;
        if (currentTab != homeTab) {
            selectTab(homeTab, true);
            return;
        }
        super.onBackPressed();
    }

    /**
     * 隐藏/恢复底部玻璃导航栏。
     *
     * <p>AI 是全屏对话页，而 {@code glassNav} 是后加进 FrameLayout 的（见 buildRoot），
     * 会压在全屏输入条上 —— 必须让它让位。显隐都做位移+淡出，避免硬切。
     */
    private boolean navHidden = false;

    private void setNavHidden(boolean hidden) {
        if (glassNav == null) {
            return;
        }
        // 插件自绘底栏（nav.bar=plugin）：宿主原生底栏已隐藏，显隐交给插件页自己处理，不能被这里重新显示
        if (pluginOwnsNavBar()) {
            if (glassNav.getVisibility() != View.GONE) glassNav.setVisibility(View.GONE);
            navHidden = hidden;
            return;
        }
        if (navHidden == hidden) {
            return;
        }
        navHidden = hidden;
        if (hidden) {
            float dy = (glassNav.getHeight() > 0 ? glassNav.getHeight() : dp(72)) * 0.7f;
            glassNav.animate().alpha(0f).translationY(dy).setDuration(180)
                    .withEndAction(() -> {
                        if (glassNav != null && navHidden) {
                            glassNav.setVisibility(View.GONE);
                        }
                    }).start();
        } else {
            glassNav.setVisibility(View.VISIBLE);
            glassNav.setAlpha(0f);
            glassNav.setTranslationY(dp(72) * 0.7f);
            glassNav.animate().alpha(1f).translationY(0f).setDuration(200).start();
        }
    }

    // ---------------------------------------------------------------- 骨架

    private View buildRoot() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(com.mineways.ui.MwViews.bg(this));

        // 内容 + 悬浮玻璃导航栏叠在同一层（玄戒也是 MainScreen = Box(fillMaxSize) + 悬浮栏）：
        // 导航栏压住内容底部，玻璃才有得透；页面靠自身 paddingBottom 让位。
        // 内容区走安卓官方的 Navigation：NavHost 承载 5 个 Fragment 目的地。
        FrameLayout content = new FrameLayout(this);
        content.setBackgroundColor(com.mineways.ui.MwViews.bg(this));
        FragmentContainerView host = new FragmentContainerView(this);
        host.setId(R.id.nav_host);          // 固定 id：进程恢复时能找回原来的 NavHost
        content.addView(host, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Stage 4.1：插件页常驻层（在 NavHost 之上、底栏 / 悬浮条 / AI 浮层之下）。
        // 插件 WebView 不放进 Fragment，切页只切 visibility：不 detach、不销毁、不重载。
        pluginLayer = new FrameLayout(this);
        pluginLayer.setVisibility(View.GONE);
        pluginLayer.setClickable(false);
        content.addView(pluginLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 底部导航是原生 View：云控 ui_show_nav=0 / ui_hide=nav 时整条不创建，
        // 并把 Compose 的底距归零（否则页面底部会留一条 108dp 的空白带）。
        boolean showNav = com.mineways.cloud.UiFlags.show(com.mineways.cloud.UiFlags.NAV);
        if (showNav) {
            // 先把玻璃栏建好，NavHost 落位时目的地回调就能同步它
            glassNav = new LiquidGlassNav(this);
            // 背板源必须是 NavHost，不是 content：content 里还装着导航栏自己，
            // 把父容器整个画进快照 = 玻璃把自己的上一帧又采一遍，边缘会发暗、发死。
            glassNav.setBackdropSource(host);
            // ui_accent 也要管到导航栏：选中态用它，未选中随深浅色自适应
            glassNav.setColors(navAccent(), com.mineways.ui.MwViews.text3(this));
            // 主题里的「玻璃浓度」与页面底色：浓度真正接到玻璃上，兜底色跟随页面，
            // 不再让浓度一调高就露出固定深蓝黑。
            try {
                com.mineways.ui.skin.MwTheme th = com.mineways.ui.skin.MwSkin.load(this);
                glassNav.setGlass(th.getSurfaceAlpha(), th.getBg(),
                        com.mineways.ui.skin.MwSkin.glassTintArgb(th));
                glassNav.setSizes(th.getNavHeight(), th.getNavIconSize(), th.getNavLabelSize());
            } catch (Throwable ignored) {
            }
            // 用户主题的导航标签形态：labels / icons / text
            try {
                String lm = spec().getTheme().getNavLabels();
                glassNav.setLabelMode("icons".equals(lm) ? 1 : ("text".equals(lm) ? 2 : 0));
            } catch (Throwable ignored) {
            }
            // 标签由玻璃栏自己用 Compose 画（图标 + 文字）——只有画在 Compose 层里，
            // 滑块的玻璃才能把图标文字录进背景，拖动时边缘扫过它们才会折射、模糊
            ensureTabs();
            // 底栏可配置：按 PluginNav 计划设置可见页签；点击位置映射回内部索引
            glassNav.setOnTabSelectedListener(pos -> {
                int internal = navInternalAt(pos);
                if (internal >= 0) selectTab(internal, true);
            });
            applyNavTabs();
            glassNav.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> {
                // 玻璃胶囊悬浮：栏高 + 一点余量；扁平全宽底栏贴底：页面正好让到栏上沿（不留缝）
                int pad = v.getHeight() + (glassNav.isFlat() ? 0 : dp(28));
                if (pad != pageBottomPad) {
                    pageBottomPad = pad;              // 胶囊悬浮：页面底距随时跟栏高走
                    // Compose 页不能设 View padding（onMeasure 会扣掉，背景就画不到栏下面），
                    // 改成写进 MwInsets，由页面自己作用在 LazyColumn 的 contentPadding 上。
                    com.mineways.ui.MwInsets.bottomNavDp.setIntValue(
                            Math.round(pad / getResources().getDisplayMetrics().density));
                    for (View p : pageViews) {
                        if (!(p instanceof androidx.compose.ui.platform.ComposeView)) {
                            p.setPadding(0, 0, 0, pad);
                        }
                    }
                }
            });
            FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.gravity = Gravity.BOTTOM;
            content.addView(glassNav, nlp);
        } else {
            glassNav = null;
            pageBottomPad = dp(28);
            com.mineways.ui.MwInsets.bottomNavDp.setIntValue(0);
        }

        // 播放悬浮条挂在内容层之上（导航栏之后 = 永远浮在页面上），切到任何页签都还在。
        // 背景采的是 host 那块页面视图 —— 和玻璃导航栏同一套快照路子，折射的确实是页面本身。
        musicFloat = new com.mineways.ui.MwMusicFloat(this);
        musicFloat.setBackdropSource(host);
        content.addView(musicFloat, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 全局 AI 浮层：插件页签（整页接管）没有原生首页可画 AI 面板，由这块顶层 ComposeView 接管；
        // 平时 GONE，不拦截触摸。原生页签仍走 MwHomeScreen 自己的浮层（见 MwAiBus.pluginActive）。
        try {
            aiOverlay = com.mineways.ui.MwAiHost.createOverlayView(this);
            content.addView(aiOverlay, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable ignored) {
            aiOverlay = null;
        }

        // 官方 Navigation：NavHostFragment + nav_graph（每页一个 PageFragment，单实例 + 保状态）
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host);
        if (navHost == null) {
            navHost = NavHostFragment.create(R.navigation.nav_graph);
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.nav_host, navHost, "navHost")
                    .setPrimaryNavigationFragment(navHost)
                    .commitNow();
        }
        navController = navHost.getNavController();
        ensureTabs();
        tabsBuiltSig = pluginTabsSignature();
        addPluginDestinations(navController);
        navController.addOnDestinationChangedListener(this::onDestinationChanged);
        // Stage 4：首屏重定向 —— 内置「全部」被插件 replace 后，冷启动/进程恢复落在 page_all 时
        // 立刻改落插件页签目的地，保证首屏就是插件首页（而不是原生首页）。
        redirectInitialDestination();
        onDestinationChanged(navController, navController.getCurrentDestination(), null);

        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        // 云端配置的进度条放最上面：它比弹窗稳 —— 退后台、切页、重建都不会打断下载，
        // 回来时读一次状态就能接上显示（弹窗做不到这点，窗口所在的 Activity 一没就全丢了）
        root.addView(cloudBanner(), 0, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return root;
    }

    // ---------------------------------------------------------------- 云端进度横幅

    private LinearLayout cloudBanner;
    private TextView cloudBannerText;

    private View cloudBanner() {
        if (cloudBanner != null) {
            return cloudBanner;
        }
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        row.setBackgroundColor(com.mineways.ui.MwViews.surfaceHigh(this));
        row.setVisibility(View.GONE);

        TextView t = new TextView(this);
        t.setTextSize(12);
        t.setTextColor(com.mineways.ui.MwViews.text2(this));
        com.mineways.ui.MwDefaultFonts.apply(t, 500, false);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        cloudBannerText = t;
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        android.widget.ProgressBar bar = new android.widget.ProgressBar(this, null,
                android.R.attr.progressBarStyleSmall);
        bar.setIndeterminate(true);
        bar.setIndeterminateTintList(ColorStateList.valueOf(com.mineways.ui.MwViews.accent(this)));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(18), dp(18));
        blp.leftMargin = dp(12);
        row.addView(bar, blp);

        cloudBanner = row;
        return row;
    }

    /**
     * 把进度状态画到横幅上。回调可能在下载线程上，所以这里统一切回主线程；
     * 横幅只在 active 时出现，收尾后自动收起，不挡内容。
     */
    private void renderCloudProgress(com.mineways.cloud.CloudCatalog.Progress p) {
        runOnUiThread(() -> {
            View banner = cloudBanner();
            if (p == null || !p.active) {
                banner.setVisibility(View.GONE);
                return;
            }
            String text = p.text == null || p.text.length() == 0 ? "正在获取云端配置…" : p.text;
            if (p.total > 0 && p.done > 0 && p.done < p.total) {
                text = text + "　" + kbOf(p.done) + " / " + kbOf(p.total);
            }
            cloudBannerText.setText(text);
            banner.setVisibility(View.VISIBLE);
        });
    }

    private static String kbOf(int bytes) {
        return bytes < 1024 ? bytes + " B"
                : String.format(Locale.US, "%.1f KB", bytes / 1024.0);
    }


    // ---------------------------------------------------------------- 页面（全部按标签自动归类）

    private LinearLayout column() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(24), dp(16), dp(24));
        return col;
    }

    private ScrollView newPage() {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setClipToPadding(false);
        // 底部给悬浮的玻璃胶囊让位：真实值等导航栏量完高度后由 pageBottomPad 覆盖。
        // 兜底值给足，保证第一帧也压不到最后一行内容。
        sv.setPadding(0, 0, 0, pageBottomPad > 0 ? pageBottomPad : dp(150));
        return sv;
    }

    /**
     * 第 index 个页签。取数只有一条路：{@link HomeIndex} —— 页签按<b>现在生效的档位</b>收卡片，
     * 所以云端把白名单改成免费之后它自己就会挪页；隐藏与停用也不可能被绕过，
     * 因为能进这张表的条目已经是门面算完的那一份（以前三条并行取数路径，正是「配置生效 17 条、
     * 界面毫无变化」的根源）。
     */
    private View pageTagged(int index) {
        ScrollView sv = newPage();
        LinearLayout col = column();
        List<HomeIndex.Item> pool = index == 0
                ? items() : HomeIndex.ofKind(kindForTab(index));

        ensureTabs();
        col.addView(sectionTitle(tabTitles.get(index), tabHint(index)));
        if (index == 0 && com.mineways.plaza.PlazaFlags.homeBanner()) {
            col.addView(buildPlazaHero());
        }
        if (index <= 1) {
            col.addView(buildFilterBar());            // 搜索框 + 分类胶囊
        }
        if (pool.isEmpty()) {
            col.addView(emptyHint(index));
            sv.addView(col);
            return sv;
        }
        List<HomeIndex.Item> local = localOf(pool);
        addSection(col, index == 1 ? "开源移植" : "本地工具", local,
                index == 1 ? "Mineways、Chunker、three.js、Blockbench、Snowstorm"
                           : "不联网也能用", "local");
        for (HomeIndex.Cat c : HomeIndex.categories()) {
            List<HomeIndex.Item> inCat = inCategory(pool, c.id);
            addSection(col, c.name, inCat, c.desc + "，" + inCat.size() + " 家", c.id);
        }
        sv.addView(col);
        return sv;
    }

    /** 首页唯一的取数入口：内置登记表 + 云端新增条目，档位 / 显隐 / 文案都已经合并好。 */
    private List<HomeIndex.Item> items() {
        return HomeIndex.build(this, rows(this), catRows(), cloudStamp());
    }

    /** 每个页签的副标题：说清这一页要用得满足什么条件。 */
    private String tabHint(int index) {
        if (index == 2) {
            return LoginAccess.whitelistUser(this)
                    ? "已解锁：这一页的功能全部开放，直接用"
                    : "这一页逐条由云端规定：有的要白名单账号，有的只要任一种登录 —— "
                    + "到「关于」页点「登录」选一种方式";
        }
        return null;
    }

    /** 页签对应的档位（tabTags 里的 free / paid）。 */
    private int kindForTab(int index) {
        ensureTabs();
        String tag = index >= 0 && index < tabTags.size() ? tabTags.get(index) : "";
        if ("free".equals(tag)) {
            return KIND_FREE;
        }
        if ("paid".equals(tag)) {
            return KIND_PAID;
        }
        return KIND_FREE;
    }

    private static List<HomeIndex.Item> localOf(List<HomeIndex.Item> pool) {
        List<HomeIndex.Item> out = new ArrayList<>();
        for (HomeIndex.Item it : pool) {
            if ("local".equals(it.cat) || "cloud-local".equals(it.cat)) {
                out.add(it);
            }
        }
        return out;
    }

    private static List<HomeIndex.Item> inCategory(List<HomeIndex.Item> pool, String cat) {
        List<HomeIndex.Item> out = new ArrayList<>();
        for (HomeIndex.Item it : pool) {
            if (it.cat.equals(cat)) {
                out.add(it);
            }
        }
        return out;
    }

    private void addSection(LinearLayout col, String title, List<HomeIndex.Item> tools,
            String subtitle, String cat) {
        if (tools.isEmpty()) {
            return;
        }
        View header = sectionTitle(title, subtitle);
        col.addView(header);
        LinearLayout grid = grid();
        int n = 1;
        for (HomeIndex.Item t : tools) {
            addCard(grid, t, n++, header, cat);
        }
        padLastRow(grid);
        col.addView(grid);
    }

    /** 空页签给一句话，别让人以为页面坏了。 */
    private View emptyHint(int index) {
        TextView t = new TextView(this);
        t.setText(index == 2 ? "白名单功能正在整理，稍后再来。"
                             : "这一页暂时没有内容。");
        t.setTextSize(13);
        t.setTextColor(DIM);
        t.setPadding(0, dp(12), 0, dp(12));
        return t;
    }

    private View pageAbout() {
        ScrollView sv = newPage();
        LinearLayout col = column();
        col.addView(sectionTitle("关于", "版本 " + versionName()));

        // 关于页二级菜单：概览 / 社区 / 诊断 / 鸣谢（与 Compose 关于页同一套分组）
        final String[] aboutTabs = {"概览", "社区", "诊断", "鸣谢"};
        final LinearLayout[] aboutGroups = new LinearLayout[aboutTabs.length];
        final TextView[] aboutTabBtns = new TextView[aboutTabs.length];
        final LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.HORIZONTAL);
        rail.setPadding(0, 0, 0, dp(12));
        for (int i = 0; i < aboutTabs.length; i++) {
            aboutGroups[i] = new LinearLayout(this);
            aboutGroups[i].setOrientation(LinearLayout.VERTICAL);
            aboutGroups[i].setVisibility(i == 0 ? View.VISIBLE : View.GONE);
            col.addView(aboutGroups[i]);

            final int idx = i;
            TextView tabBtn = textButton(aboutTabs[i], i == 0);
            tabBtn.setGravity(Gravity.CENTER);
            tabBtn.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tabBtn.setBackground(round(i == 0 ? ACCENT : PANEL, 100));
            tabBtn.setTextColor(i == 0 ? 0xFF000000 : DIM);
            tabBtn.setOnClickListener(v -> {
                for (int j = 0; j < aboutTabs.length; j++) {
                    aboutGroups[j].setVisibility(j == idx ? View.VISIBLE : View.GONE);
                    aboutTabBtns[j].setBackground(round(j == idx ? ACCENT : PANEL, 100));
                    aboutTabBtns[j].setTextColor(j == idx ? 0xFF000000 : DIM);
                }
            });
            aboutTabBtns[i] = tabBtn;
            rail.addView(tabBtn);
        }
        col.addView(rail, 1);   // 菜单放在标题下面、内容上面

        // 设置分享：放在关于页最顶部，做成显眼卡片（导出 / 导入两个入口）
        if (RecentToolFlags.share()) {
        LinearLayout shareCard = new LinearLayout(this);
        shareCard.setOrientation(LinearLayout.VERTICAL);
        shareCard.setPadding(dp(16), dp(16), dp(16), dp(16));
        shareCard.setBackground(round(PANEL, 14));
        TextView shareTitle = new TextView(this);
        shareTitle.setText("设置分享码");
        shareTitle.setTextSize(18);
        shareTitle.setTextColor(TEXT);
        shareTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        shareCard.addView(shareTitle);
        TextView shareSub = new TextView(this);
        shareSub.setText("把本机的工具设置、词库、音源、PS 修图预设、建模 / 粒子预设一键做成码；也能粘贴别人的码快速复用。");
        shareSub.setTextSize(13);
        shareSub.setTextColor(DIM);
        shareSub.setLineSpacing(dp(4), 1f);
        shareSub.setPadding(0, dp(6), 0, dp(12));
        shareCard.addView(shareSub);
        LinearLayout shareRow = new LinearLayout(this);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView shareOut = textButton("分享我的设置", true);
        shareOut.setOnClickListener(v -> {
            mwFx();
            Intent it = new Intent(MainActivity.this, com.mineways.share.ShareActivity.class);
            it.putExtra("mode", "export");
            startActivity(it);
        });
        shareRow.addView(shareOut);
        TextView shareIn = textButton("导入分享码", false);
        LinearLayout.LayoutParams shareInLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shareInLp.leftMargin = dp(16);
        shareIn.setLayoutParams(shareInLp);
        shareIn.setOnClickListener(v -> {
            mwFx();
            Intent it = new Intent(MainActivity.this, com.mineways.share.ShareActivity.class);
            it.putExtra("mode", "import");
            startActivity(it);
        });
        shareRow.addView(shareIn);
        shareCard.addView(shareRow);
        LinearLayout.LayoutParams shareCardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shareCardLp.bottomMargin = dp(12);
        aboutGroups[0].addView(shareCard, shareCardLp);
        }


        // 登录：三档身份（论坛 / Google / 酷狗）合成一个入口。
        // 旧版在这里并排两行 —— 社区授权登录、白名单账号登录，两个按钮各说各的登录态。
        LinearLayout loginRow = new LinearLayout(this);
        loginRow.setOrientation(LinearLayout.HORIZONTAL);
        loginRow.setGravity(Gravity.CENTER_VERTICAL);
        loginRow.setPadding(dp(16), dp(16), dp(16), dp(16));
        loginRow.setBackground(round(PANEL, 14));
        TextView loginState = new TextView(this);
        loginState.setTextSize(14);
        loginState.setTextColor(Identities.hasAny(this) ? ACCENT : TEXT);
        loginState.setText(loginSummary());
        loginRow.addView(loginState, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView loginBtn = textButton(Identities.hasAny(this) ? "管理" : "登录", true);
        LinearLayout.LayoutParams loginLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        loginLp.leftMargin = dp(12);
        loginBtn.setLayoutParams(loginLp);
        loginBtn.setOnClickListener(v -> LoginDialog.show(MainActivity.this, () -> {
            mwFx();
            recreate();
        }));
        loginRow.addView(loginBtn);
        aboutGroups[0].addView(loginRow);

        addCloudStatus(aboutGroups[2]);

        View gap = new View(this);
        LinearLayout.LayoutParams gapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(16));
        gap.setLayoutParams(gapLp);
        aboutGroups[0].addView(gap);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));
        panel.setBackground(round(PANEL, 14));

        TextView body = new TextView(this);
        body.setText(getString(R.string.about_body));
        body.setTextSize(13);
        body.setTextColor(TEXT);
        body.setLineSpacing(dp(6), 1f);
        panel.addView(body);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(24), 0, 0);
        row.setGravity(Gravity.CENTER_VERTICAL);

        TextView join = textButton("抖音主页", true);
        join.setOnClickListener(v -> openUrl(getString(R.string.about_join_url)));
        row.addView(join);

        TextView gh = textButton("GitHub", false);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.leftMargin = dp(16);
        gh.setLayoutParams(glp);
        gh.setOnClickListener(v -> openUrl(REPO));
        row.addView(gh);

        // 友链：社区衍生版
        TextView remixBtn = textButton("衍生版", false);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = dp(16);
        remixBtn.setLayoutParams(rlp);
        remixBtn.setOnClickListener(v -> openUrl(REMIX_REPO));
        row.addView(remixBtn);

        panel.addView(row);
        aboutGroups[0].addView(panel);

        // 快捷入口：任务中心 / 消息中心 / 本地功能层（LocalFeatures）只从关于页进入，首页工具表不再重复登记
        final java.util.List<com.mineways.localfeat.LocalFeature> localFeatsLegacy =
                com.mineways.localfeat.LocalFeatures.enabled(this);
        if (com.mineways.jobs.JobFlags.on() || InboxFlags.on() || !localFeatsLegacy.isEmpty()) {
            aboutGroups[0].addView(sectionTitle("快捷入口", "统一层与任务、消息只在这一页进入"));
            LinearLayout quickPanel = card();
            quickPanel.setPadding(dp(16), dp(16), dp(16), dp(16));
            LinearLayout quickRow = new LinearLayout(this);
            quickRow.setOrientation(LinearLayout.HORIZONTAL);
            quickRow.setGravity(Gravity.CENTER_VERTICAL);
            int quickN = 0;
            if (com.mineways.jobs.JobFlags.on()) {
                TextView jobsBtn = textButton("任务中心", true);
                jobsBtn.setOnClickListener(v -> startActivity(new Intent(this,
                        com.mineways.jobs.JobCenterActivity.class)));
                quickRow.addView(jobsBtn);
                quickN++;
            }
            if (InboxFlags.on()) {
                TextView inboxBtn = textButton("消息中心", false);
                LinearLayout.LayoutParams ibLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ibLp.leftMargin = dp(18);
                inboxBtn.setLayoutParams(ibLp);
                inboxBtn.setOnClickListener(v -> startActivity(new Intent(this, InboxActivity.class)));
                quickRow.addView(inboxBtn);
                quickN++;
            }
            for (int i = 0; i < localFeatsLegacy.size(); i++) {
                final com.mineways.localfeat.LocalFeature lf = localFeatsLegacy.get(i);
                TextView btn = textButton(lf.title, quickN == 0);
                if (quickN > 0) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.leftMargin = dp(18);
                    btn.setLayoutParams(lp);
                }
                btn.setOnClickListener(v -> startActivity(lf.intent(this)));
                quickRow.addView(btn);
                quickN++;
            }
            // 横滑兜底：以后快捷入口变多也不会把按钮挤扁
            android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(quickRow);
            quickPanel.addView(hs);
            aboutGroups[0].addView(quickPanel);
        }

        addMaker(aboutGroups[1]);
        addCredits(aboutGroups[3]);
        addSiteCredits(aboutGroups[3]);
        addThanks(aboutGroups[3]);

        sv.addView(col);
        return sv;
    }

    /** 一镜到底诊断：仅内部排查用，默认不显示。 */
    @SuppressWarnings("unused")
    private void addTransitionStatus(LinearLayout col) {
        col.addView(sectionTitle("一镜到底诊断", null));
        LinearLayout panel = card();
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView t = new TextView(this);
        String proto;
        try {
            int v = com.mineways.ui.MwSharedView.protocolVersion();
            proto = v > 0 ? ("协议 v" + v) : "本机 ROM 未声明支持（走系统转场）";
        } catch (Throwable e) {
            proto = "能力检测异常：" + e.getClass().getSimpleName();
        }
        String text;
        try {
            text = "状态：" + proto
                    + "\n上次跳转：" + com.mineways.ui.MwSharedView.lastResult()
                    + "\n卡片截图：" + com.mineways.ui.MwSharedView.lastBitmapNote()
                    + "\n入口：快捷格 / 工具行 / 故事墙"
                    + "\n看这里：从首页点一个功能后返回「关于」，上面会显示走了共享元素、缩放展开还是普通跳转。";
        } catch (Throwable e) {
            text = "一镜到底状态读取失败：" + e.getClass().getSimpleName();
        }
        t.setText(text);
        t.setTextSize(12);
        t.setTextColor(TEXT);
        t.setLineSpacing(dp(4), 1f);
        t.setTextIsSelectable(true);
        panel.addView(t);
        col.addView(panel);
    }

    /**
     * 本机留着的云端配置文件有多少、占多大。清理逻辑（只留生效链上的版本、换了编码就删旧的那份）
     * 光写进代码不算完，得在手机上看得见数，才知道老版本确实被清掉了。
     */
    private String cloudCacheLine() {
        java.io.File[] files = getFilesDir().listFiles();
        int count = 0;
        long bytes = 0L;
        boolean gz = false;
        if (files != null) {
            for (java.io.File f : files) {
                String name = f.getName();
                if (!name.matches("[0-9]+(\\.[0-9]+)*\\.(txt|txt\\.gz)")) {
                    continue;
                }
                count++;
                bytes += f.length();
                if (name.endsWith(".txt.gz")) {
                    gz = true;
                }
            }
        }
        if (count == 0) {
            return "本机没有缓存配置文件（每次现取）";
        }
        long freed = com.mineways.cloud.CloudCatalog.compactedBytes();
        long dropped = com.mineways.cloud.CloudCatalog.droppedBytes();
        String prune = com.mineways.cloud.CloudCatalog.pruneNote();
        return count + " 份 · " + (bytes / 1024L) + " KB · " + (gz ? "压缩存放" : "明文存放")
                + (freed > 0 ? "\n就地压缩腾出 " + (freed / 1024L) + " KB（内容未改一字）" : "")
                + (dropped > 0 ? "\n" + prune + "，腾出 " + (dropped / 1024L) + " KB"
                        : (prune.isEmpty() ? "" : "\n" + prune));
    }

    /**
     * 云端配置状态面板。它存在的理由是那条铁律：<b>没生效时必须能在手机上直接看到是哪一步、
     * 哪一行、什么原因</b>。以前配置"生效 17 条"却什么都看不出来，只能靠猜、靠捞 log。
     *
     * <p>三块内容：这份配置是谁（版本 / 链 / 作用域 / 来源 / 哈希）、动了什么（生效几条、
     * 隐藏停用改档各几条）、以及<b>每一条没执行的指令</b>是第几份文件第几行、为什么没执行。
     */
    private void addCloudStatus(LinearLayout col) {
        final com.mineways.cloud.FeatureGate gate = com.mineways.cloud.CloudCatalog.gate();
        final com.mineways.cloud.FeatureCatalog.Result raw = gate.raw();
        col.addView(sectionTitle("云端配置", null));

        LinearLayout panel = card();
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));

        StringBuilder sb = new StringBuilder();
        sb.append(com.mineways.cloud.CloudCatalog.status()).append('\n');
        // 压缩下发与旧版本清理都是"看不见的功能"，所以把数报出来：下了多少、还原多少、本机还占多少。
        if (com.mineways.cloud.CloudCatalog.wireBytes() > 0) {
            sb.append("本次下发：").append(com.mineways.cloud.CloudCatalog.transferNote()).append('\n');
        }
        sb.append("本机配置：").append(cloudCacheLine()).append('\n');
        List<String> chain = com.mineways.cloud.CloudCatalog.chainVersions();
        if (raw != null) {
            sb.append("版本 ").append(raw.fileVersion)
                    .append("　链上 ").append(chain.size()).append(" 份（")
                    .append(TextUtils.join(" → ", chain)).append("）\n")
                    .append("作用域：")
                    .append(com.mineways.cloud.FeatureCatalog.SCOPE_REPLACE.equals(raw.scope)
                            ? "只吃这一版" : "与上一版共同生效")
                    .append("　灰度桶：第 ").append(raw.bucket).append(" 号\n")
                    .append("生效 ").append(raw.applied).append(" 条　写错 ")
                    .append(raw.issues.size()).append(" 条　本机不适用 ")
                    .append(raw.notes.size()).append(" 条\n")
                    .append("隐藏 ").append(raw.hidden.size())
                    .append("　停用 ").append(raw.disabled.size())
                    .append("　改档 ").append(raw.tiers.size())
                    .append("　改文案 ").append(raw.labels.size() + raw.descs.size() + raw.icons.size() + raw.urls.size())
                    .append("　新增站点 ").append(raw.sites.size())
                    .append("　新增入口 ").append(raw.entries.size())
                    .append("　板块 ").append(raw.categories.size()).append(" 加 / ")
                    .append(raw.droppedCategories.size()).append(" 撤\n")
                    .append("下架站点 ").append(raw.droppedSites.size())
                    .append("　授权名单 +").append(raw.whitelistAdds.size())
                    .append(" −").append(raw.whitelistDrops.size())
                    .append("　开关 ").append(raw.flags.size()).append(" 个");
        } else {
            sb.append("当前没有生效的云端配置，首页按内置默认运行。");
        }
        // 网页工具的流量走本机代理（自带 HTTPDNS）；开没开、最近解析到哪台，直接写在这里，
        // 出问题时不用连电脑看日志。
        sb.append("\n网络加速：").append(com.mineways.net.WebViewProxy.status());
        // 热修复：补丁有没有下来/装上、为什么没生效，和云控状态摊在一起看。
        sb.append("\n热修复：").append(com.mineways.hotfix.ShiplyHotfix.statusLine());

        TextView body = new TextView(this);
        body.setText(sb);
        body.setTextSize(12);
        body.setTextColor(TEXT);
        body.setLineSpacing(dp(4), 1f);
        body.setTextIsSelectable(true);
        panel.addView(body);

        // 写错的行与"本机本来就不该执行"的行分开列：前者要改配置，后者是正常现象
        if (raw != null && (!raw.issues.isEmpty() || !raw.notes.isEmpty())) {
            View line = new View(this);
            line.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
            line.setBackgroundColor(LINE);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            llp.setMargins(0, dp(12), 0, dp(12));
            panel.addView(line, llp);
            panel.addView(issueList(raw.issues, "这些行写错了，没有执行：", 0xFFE07B7B));
            panel.addView(issueList(raw.notes, "这些行在本机不适用（正常）：", DIM2));
        }

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, 0);

        TextView refresh = textButton("立即刷新", true);
        refresh.setOnClickListener(v -> {
            // 隐藏调试：连点 10 次 = 新年演示（开场 + 祝福），每次都从头播
            if (com.mineways.newyear.NewYearGreeting.registerDebugTap(MainActivity.this)) {
                debugNewYearTap();
            }
            com.mineways.cloud.CloudCatalog.refresh(MainActivity.this);
            toast("正在拉取云端配置…");
        });
        refresh.setOnLongClickListener(v -> {
            debugRestoreNewYear();
            return true;
        });
        row.addView(refresh);

        panel.addView(row);

        // 调试入口写明白，否则没人知道连点能触发
        TextView debugHint = new TextView(this);
        debugHint.setText("连点「立即刷新」10 次：切 2027 图标 + 重播新年开场与祝福；长按还原主题与图标");
        debugHint.setTextSize(11);
        debugHint.setTextColor(DIM2);
        debugHint.setPadding(0, dp(8), 0, 0);
        panel.addView(debugHint);

        col.addView(panel);
    }

    /** 状态面板的一列问题（空列表返回一个不占位的 View，方便 add 时不用判空）。 */
    private View issueList(List<com.mineways.cloud.FeatureCatalog.Issue> list, String title, int color) {
        TextView t = new TextView(this);
        if (list.isEmpty()) {
            t.setVisibility(View.GONE);
            return t;
        }
        StringBuilder sb = new StringBuilder(title).append('\n');
        int shown = 0;
        for (com.mineways.cloud.FeatureCatalog.Issue it : list) {
            if (shown++ >= 20) {
                sb.append("…… 其余 ").append(list.size() - shown).append(" 条省略\n");
                break;
            }
            sb.append("第").append(it.file + 1).append("份 第").append(it.line)
                    .append("行：").append(it.reason).append('\n');
        }
        t.setText(sb);
        t.setTextSize(11);
        t.setTextColor(color);
        t.setLineSpacing(dp(3), 1f);
        t.setTextIsSelectable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    private String versionName() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    // ---------------------------------------------------------------- 鸣谢

    /** 内置的开源组件：{名称, 用在哪, 许可, 上游地址（空则不可点）}。与 THIRD_PARTY.md 同源维护。 */
    private static final String[][] CREDITS = {
            {"Mineways", "读存档 / 网格生成 / OBJ·MTL 导出内核（C++）", "见上游", "https://github.com/erich666/Mineways"},
            {"Chunker", "基岩版存档 → Java 版世界转换", "GPL-3.0", "https://github.com/hivemc/chunker"},
            {"Arnis v3.2.0", "真实世界地图生成内核（Rust，交叉编译成 libarnis.so）", "Apache-2.0", "https://github.com/louis-e/arnis"},
            {"OpenCut", "视频剪辑器（网页版整体内置，另加中文与手机横屏适配）", "MIT", "https://opencut.app"},
            {"MCBE-4DGen", "4D 皮肤生成（PMX/VRM/GLB/OBJ 转基岩版皮肤包，网页整站按需下载）", "GPL-3.0-only", "https://github.com/XiaoYangx666/MCBE-4DGen"},
            {"Blockbench", "方块建模编辑器（内置网页版）", "MIT", "https://www.blockbench.net"},
            {"Snowstorm", "粒子编辑器（内置网页版）", "GPL-3.0-or-later", "https://github.com/JannisX11/snowstorm"},
            {"MSCD", "音乐播放页整站（队列 / 歌词 / 界面沿用上游，声音改由原生播放）", "MIT", "https://github.com/ENA-QWQ/MSCD"},
            {"three.js r134", "模型预览渲染（含 OBJLoader / MTLLoader / OrbitControls）", "MIT", "https://threejs.org"},
            {"jszip", "网页侧 ZIP 读写（皮肤包、材质包的导入导出）", "MIT · GPL-3.0 双许可", "https://github.com/Stuk/jszip"},
            {"Mine-imator 2.x", "动画引擎与素材（libmineimator.so）", "上游未附许可", "https://www.mine-imator.com/"},
            {"Qt 5.15.2", "Mine-imator 的 GUI 运行时（动态链接）", "LGPL-3.0 / GPL-2.0+", "https://www.qt.io"},
            {"Assimp 6.x", "模型格式导入，编入 libfmtconv.so；4D 皮肤生成的网页侧解析另用其 wasm 版", "BSD-3-Clause", "https://assimp.org"},
            {"YSMParser", "YSM 模型解密与 Blockbench 工程还原（arm64-v8a JNI）", "MIT", "https://github.com/OpenYSM/YSMParser"},
            {"zstd 1.5.x", "压缩解压，编入 libfmtconv.so", "BSD-3-Clause", "https://github.com/facebook/zstd"},
            {"lodepng", "PNG 读写", "zlib", "https://lodev.org/lodepng/"},
            {"stb_image", "图片解码", "Public Domain / MIT", "https://github.com/nothings/stb"},
            {"region.cpp", "Minecraft region 文件读取（Ryan Hitchman, 2011）", "BSD-2-Clause", ""},
            {"mediabunny", "OpenCut 在浏览器内导出 MP4 / WebM", "MPL-2.0", "https://mediabunny.dev"},
            {"onnxruntime-web · transformers.js", "OpenCut 的 AI 能力（抠图等）", "MIT · Apache-2.0", "https://onnxruntime.ai/docs/tutorials/web"},
            {"OpenAI Whisper", "剪辑器的语音转写（内置 onnx-community/whisper-base 导出）", "代码 MIT；权重按上游模型条款", "https://huggingface.co/onnx-community/whisper-base"},
            {"Arnis v3.2.0", "真实世界地图生成内核（Rust，交叉编译成 libarnis.so）", "Apache-2.0", "https://github.com/louis-e/arnis"},
            {"PureLandscape", "风景增强引擎（com.zeus.landscape，33 个文件原样引入）", "⚠ 上游未附许可", ""},
            {"PhotoCraft", "修图引擎（Rust + egui + wgpu，编译成 libphotocraft_android.so）", "见上游", ""},
            {"地图底图数据", "真实世界地图的底图 / 地形（运行期请求，安装包内不含任何底图数据）", "© OpenStreetMap contributors（ODbL）等", "https://www.openstreetmap.org/copyright"},
            {"Shizuku API", "系统级能力调用", "见上游", "https://shizuku.rikka.app"},
            {"AndroidX · Material · Jetpack Compose", "界面基础库", "Apache-2.0", "https://developer.android.com/jetpack/androidx"},
            {"Backdrop · shapes", "液态玻璃界面（实时背景折射与模糊、玻璃按钮与导航栏背板）", "Apache-2.0", "https://github.com/Kyant0/AndroidLiquidGlass"},
            {"云间列车", "WebGL2 动画背景（原始 shader 作者 mdb）", "维护者已获授权", "https://github.com/Rice-dog/code-codex"},
            {"界面背景照片", "关于页与首页的星空雪山底图", "Unsplash License", "https://unsplash.com/photos/blue-mountain-and-clear-sky-during-golden-hour-photo-1519681393784-d120267933ba"},
    };

    private void addCredits(LinearLayout col) {
        col.addView(sectionTitle("开源项目鸣谢",
                "本应用把下面这些开源项目作为源码或静态资源内置，好让它离线可用。"
                        + "它们各自的权利归原作者，点击条目可打开上游。再分发（尤其商用）请逐项核对许可。"));
        LinearLayout panel = card();
        for (int i = 0; i < CREDITS.length; i++) {
            divider(panel, i);
            String[] c = CREDITS[i];
            panel.addView(creditRow(c[0], c[1], c[2], c[3], null));
        }
        col.addView(panel);
    }

    /** 收录网站清单折起在按钮后面：一百多家全列会把关于页拉得过长，点开时才构造这些行。 */
    private void addSiteCredits(LinearLayout col) {
        final int total = webSites().size();
        col.addView(sectionTitle("收录网站鸣谢",
                total + " 家站点被收进工具箱，内容、服务与许可均由对方提供，点击直接打开原站。"));

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.GONE);

        final TextView toggle = new TextView(this);
        toggle.setTextSize(13);
        toggle.setTypeface(Typeface.DEFAULT_BOLD);
        toggle.setTextColor(ACCENT);
        toggle.setGravity(Gravity.CENTER);
        toggle.setPadding(dp(16), dp(16), dp(16), dp(16));
        toggle.setBackground(round(PANEL, 14));
        final String collapsed = "展开收录网站 · " + total + " 家";
        toggle.setText(collapsed);
        toggle.setOnClickListener(v -> {
            boolean open = body.getVisibility() == View.VISIBLE;
            if (!open && body.getChildCount() == 0) {
                buildSiteCredits(body);
            }
            body.setVisibility(open ? View.GONE : View.VISIBLE);
            toggle.setText(open ? collapsed : "收起收录网站");
        });

        col.addView(toggle, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(10);
        col.addView(body, blp);
    }

    /**
     * 关于页的收录清单也从同一份首页模型取。以前它是第三条独立遍历 {@code WEB_TOOLS} 的路径，
     * 云端下架过的站点在这里照样列出来 —— 现在不会再有这种不一致。
     */
    private void buildSiteCredits(LinearLayout col) {
        for (HomeIndex.Cat c : HomeIndex.categories()) {
            List<HomeIndex.Item> list = inCategory(items(), c.id);
            if (list.isEmpty()) {
                continue;
            }
            LinearLayout panel = card();
            int n = 0;
            for (HomeIndex.Item it : list) {
                divider(panel, n);
                panel.addView(creditRow(it.title, hostOf(urlOf(it)), null, urlOf(it), it.sub));
                n++;
            }
            col.addView(siteCatTitle(c.name, n));
            col.addView(panel);
        }
    }

    /** 网页类条目（内置的 + 云端新增的）。 */
    private List<HomeIndex.Item> webSites() {
        List<HomeIndex.Item> out = new ArrayList<>();
        for (HomeIndex.Item it : items()) {
            if ("web".equals(it.group) || "cloud".equals(it.group)) {
                out.add(it);
            }
        }
        return out;
    }

    /** 链接存在 Intent 的 extra 里，取出来只为显示域名与点击跳转。 */
    private static String urlOf(HomeIndex.Item it) {
        if (it.intent == null) {
            return "";
        }
        String u = it.intent.getStringExtra(WebToolActivity.EXTRA_URL);
        return u == null ? "" : u;
    }

    /** 旧版关于页的「开发者 / 贡献者」卡片：与 Compose 版保持一致，别让两条路径说两套话。 */
    private void addMaker(LinearLayout col) {
        col.addView(sectionTitle("开发者", "个人项目，无团队或组织归属"));
        LinearLayout panel = card();
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView name = new TextView(this);
        name.setText("151shi123（123）");
        name.setTextSize(15);
        name.setTextColor(0xFFFFFFFF);
        panel.addView(name);

        TextView sub = new TextView(this);
        sub.setText("抖音：32811719925");
        sub.setTextSize(12);
        sub.setTextColor(0x99FFFFFF);
        sub.setPadding(0, dp(4), 0, dp(10));
        panel.addView(sub);

        TextView body = new TextView(this);
        body.setTextSize(12);
        body.setTextColor(0xE6FFFFFF);
        body.setLineSpacing(dp(5), 1f);
        body.setText("151shi123 个人移植开发工具，不属于任何团队与组织。"
                + "移植（桌面版 Mineways → 安卓）与全部实现均由开发者本人全权主导。");
        panel.addView(body);
        col.addView(panel);

        col.addView(sectionTitle("贡献者", "点名字可打开对方主页"));
        LinearLayout people = card();
        people.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView p = new TextView(this);
        p.setTextSize(12);
        p.setTextColor(0xE6FFFFFF);
        p.setLineSpacing(dp(6), 1f);
        p.setText("· AshenFlame·赤犹 —— 测试：找出多个重大 bug（导出选项失效、3D 预览、0 方块、玻璃漏导、维度错误、选择器三态…），每次都给出可复现的现象与可靠日志\n"
                + "· AshenFlame·ZERO寂零 —— 策划与新功能建议（功能取舍与优先级、方向提案）\n"
                + "· WINDQI —— 界面与主题：浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）");
        people.addView(p);
        col.addView(people);
    }

    private void addThanks(LinearLayout col) {
        col.addView(sectionTitle("其它鸣谢", null));
        LinearLayout panel = card();
        panel.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView t = new TextView(this);
        t.setTextSize(12);
        t.setTextColor(TEXT);
        t.setLineSpacing(dp(5), 1f);
        t.setText("· 地图数据：© OpenStreetMap contributors（Overpass / OSM 瓦片）、Overture Maps、AWS Terrain Tiles"
                + " —— 「真实世界」生成的底图全部来自它们。\n"
                + "· 皮肤与头像接口：Mojang / 各皮肤站公开 API。\n"
                + "· 中文社区：MC 圈子里愿意把教程、模型、材质和踩坑记录公开分享的作者们。\n"
                + "· 你 —— 反馈 bug、提需求、帮忙验证真机效果的所有用户。\n\n"
                + "本项目不是官方产品，与 Mojang Studios、Microsoft、网易雷火均无隶属或背书关系。");
        panel.addView(t);
        col.addView(panel);
    }

    private LinearLayout card() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(4), dp(4), dp(4), dp(4));
        panel.setBackground(round(PANEL, 14));
        return panel;
    }

    private void divider(LinearLayout panel, int index) {
        if (index == 0) {
            return;
        }
        View line = new View(this);
        line.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        line.setBackgroundColor(LINE);
        panel.addView(line);
    }

    private LinearLayout siteCatTitle(String name, int count) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setPadding(dp(4), dp(18), dp(4), dp(8));
        TextView t = new TextView(this);
        t.setText(name);
        t.setTextSize(12);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(TEXT);
        box.addView(t);
        TextView n = new TextView(this);
        n.setText("  " + count + " 家");
        n.setTextSize(12);
        n.setTextColor(DIM2);
        box.addView(n);
        return box;
    }

    /** 一行鸣谢：标题 + 右侧徽标（许可或域名）+ 说明；有 url 就可点。 */
    private View creditRow(String name, String sub, String badge, String url, String note) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        TextView n = new TextView(this);
        n.setText(name);
        n.setTextSize(13);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        n.setTextColor(TEXT);
        head.addView(n, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (badge != null && badge.length() > 0) {
            TextView b = new TextView(this);
            b.setText(badge);
            b.setTextSize(10);
            b.setTextColor(ACCENT);
            head.addView(b);
        }
        row.addView(head);

        TextView s = new TextView(this);
        s.setText(note != null ? (sub + " —— " + note) : sub);
        s.setTextSize(11);
        s.setTextColor(DIM2);
        s.setPadding(0, dp(4), 0, 0);
        row.addView(s);

        if (url != null && url.length() > 0) {
            row.setOnClickListener(v -> openUrl(url));
        }
        return row;
    }

    /** 取站点主机名，用于鸣谢行的副标题。 */
    private static String hostOf(String url) {
        String s = url.startsWith("http") ? url.substring(url.indexOf("//") + 2) : url;
        int slash = s.indexOf('/');
        return slash > 0 ? s.substring(0, slash) : s;
    }

    // ---------------------------------------------------------------- 首页取数（判定在 HomeIndex 与门面里）

    /**
     * 内置登记表 → 首页模型要的原始行。这里<b>只搬数据、不做判断</b>：档位、显隐、文案覆盖、
     * 图标、Intent 全部由 {@link HomeIndex} 与云端门面决定，所以配置改动能一次贯通所有页面。
     */
    static List<HomeIndex.Row> rows(android.content.Context c) {
        List<HomeIndex.Row> out = new ArrayList<>();
        for (String[] r : LOCAL_TOOLS) {
            // 显隐统一由云控配置决定（astrbot_cfg.enabled，兼容旧 astrbot_on）
            if ("astrbot".equals(r[2]) && !com.mineways.astrbot.AstrBotEnv.enabled(c)) {
                continue;
            }
            // 任务中心：jobcenter_on=0 时入口整条隐藏（页面与提交口内部还会再拦一次）
            if ("jobs".equals(r[2]) && !com.mineways.jobs.JobFlags.on()) {
                continue;
            }
            // 消息中心：inbox_on=0 时入口整条隐藏（页面内部再拦一次）
            if ("inbox".equals(r[2]) && !InboxFlags.on()) {
                continue;
            }
            // 稀疏文件制作器：云端 sparse_on=0 时整块下架（入口不生成，页面也拒绝工作）
            if ("sparse".equals(r[2]) && !com.mineways.sparse.SparseFlags.on()) {
                continue;
            }
            // 基岩版启动器：magicloader_on=0 时整块下架
            if ("magicloader".equals(r[2]) && !com.mineways.magicloader.MagicFlags.on()) {
                continue;
            }
            // 搞机工具箱：gjgjx_on=0 时入口整条隐藏（云端一票下架）
            if ("gjgjx".equals(r[2]) && !com.mineways.gjgjx.GjgjxFlags.on(c)) {
                continue;
            }
            // 开源商店：komi_on=0 时入口整条隐藏
            if ("komi".equals(r[2]) && !com.mineways.komi.KomiFlags.on()) {
                continue;
            }
            // 棱镜玩机：prism_on=0 时入口整条隐藏；子功能由 prism_<id> / prism_risk 控制
            if ("prism".equals(r[2]) && !com.mineways.prism.PrismFlags.on(c)) {
                continue;
            }
            // YSM 解密：ysm_on=0 整条入口隐藏；页面内还会再拦一次
            if ("ysm".equals(r[2]) && !com.mineways.cloud.CloudFlags.bool("ysm_on", true)) {
                continue;
            }
            // 串词工具箱：phrase_on=0 整页下架（Pro Max 的子开关在页面内生效）
            if ("phrase".equals(r[2]) && !PhraseFlags.on()) {
                continue;
            }
            // 近期大功能总闸：保险箱 / 格式转换
            if ("vault".equals(r[2]) && !RecentToolFlags.vault()) {
                continue;
            }
            if ("fmtconv".equals(r[2]) && !RecentToolFlags.conv()) {
                continue;
            }
            if ("plaza".equals(r[2]) && !com.mineways.plaza.PlazaFlags.on()) {
                continue;
            }
            // 通用资源提取：ue_on=0 时入口整条隐藏（页面内子开关见 UeFlags）
            if ("uniextract".equals(r[2]) && !com.mineways.uniextract.UeFlags.on()) {
                continue;
            }
            // AR 实景摆放：ar_on=0 时入口整条隐藏（Activity 内二次拦截）
            if ("arplace".equals(r[2]) && !com.mineways.ar.ArFlags.on()) {
                continue;
            }
            out.add(new HomeIndex.Row(r[0], r[1], r[2], r[3],
                    r.length > 4 ? r[4] : "", false, ""));
        }
        // 插件投影：插件声明的 tools（本地行，Intent/图标由 LocalFeatures 解析）与 sites（网页行）
        try {
            out.addAll(com.mineways.plugin.PluginRegistry.rows(c));
        } catch (Throwable ignored) {
        }
        // 本地功能层（LocalFeatures）的功能不带首页入口：唯一入口在「关于 → 快捷入口」
        for (String[] r : WEB_TOOLS) {
            out.add(new HomeIndex.Row(r[0], r[1], "preview", r[3],
                    r.length > 4 ? r[4] : "", true, r[2]));
        }
        return out;
    }

    /** 内置板块（分类）。云端可以改名、可以整块下架、也可以加新板块。 */
    static List<HomeIndex.Cat> catRows() {
        List<HomeIndex.Cat> out = new ArrayList<>();
        for (String[] c : WEB_CATS) {
            out.add(new HomeIndex.Cat(c[0], c[1], c[2]));
        }
        return out;
    }

    // ---------------------------------------------------------------- 卡片

    /** 首页资源广场 Hero：显著入口，云控关闭后仍保留普通工具卡。 */
    private View buildPlazaHero() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.HORIZONTAL);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        hero.setPadding(dp(16), dp(15), dp(14), dp(15));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0xFFD9603A, 0xFF8E3524, 0xFF2A2024});
        bg.setCornerRadius(dp(16));
        hero.setBackground(bg);

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("资源广场");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(18);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        copy.addView(title);
        TextView sub = new TextView(this);
        sub.setText("官方精选地图、人物模型、纹理包，每周更新");
        sub.setTextColor(0xCCFFFFFF);
        sub.setTextSize(11.5f);
        sub.setPadding(0, dp(4), 0, 0);
        copy.addView(sub);
        hero.addView(copy, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView go = new TextView(this);
        go.setText("进入 ›");
        go.setTextColor(0xFFFFFFFF);
        go.setTextSize(12);
        go.setTypeface(null, android.graphics.Typeface.BOLD);
        go.setPadding(dp(10), dp(6), dp(10), dp(6));
        GradientDrawable gb = new GradientDrawable();
        gb.setColor(0x33FFFFFF);
        gb.setCornerRadius(dp(999));
        go.setBackground(gb);
        hero.addView(go);

        hero.setOnClickListener(v -> startActivity(new Intent(
                MainActivity.this, com.mineways.plaza.PlazaActivity.class)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        hero.setLayoutParams(lp);
        return hero;
    }

    private LinearLayout sectionTitle(String title, String subtitle) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setPadding(0, dp(20), 0, dp(12));

        View bar = new View(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(2), dp(16));
        blp.topMargin = dp(3);
        bar.setLayoutParams(blp);
        bar.setBackground(round(ACCENT, 1));
        box.addView(bar);

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = dp(8);
        texts.setLayoutParams(tlp);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setLetterSpacing(0.04f);
        t.setTextColor(TEXT);
        texts.addView(t);

        if (subtitle != null && subtitle.length() > 0) {
            TextView s = new TextView(this);
            s.setText(subtitle);
            s.setTextSize(12);
            s.setTextColor(DIM2);
            s.setLineSpacing(dp(4), 1f);
            s.setPadding(0, dp(6), 0, 0);
            texts.addView(s);
        }
        box.addView(texts);
        return box;
    }

    private LinearLayout grid() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        return g;
    }

    private void addCard(LinearLayout grid, HomeIndex.Item tool, int number, View header, String cat) {
        View card = card(tool, number);
        LinearLayout row = null;
        if (grid.getChildCount() > 0) {
            View last = grid.getChildAt(grid.getChildCount() - 1);
            if (last instanceof LinearLayout && "row".equals(last.getTag())
                    && countCards((LinearLayout) last) < 2) {
                row = (LinearLayout) last;
            }
        }
        if (row == null) {
            row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setTag("row");
            grid.addView(row, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), 0, dp(4), dp(12));
        card.setLayoutParams(lp);
        row.addView(card);
        cardIndex.add(new CardRef(card, grid, header, tool.haystack(), cat));
    }

    /** 只数真卡片，占位空格子不算，保证稳定两列。 */
    private static int countCards(LinearLayout row) {
        int n = 0;
        for (int i = 0; i < row.getChildCount(); i++) {
            if ("card".equals(row.getChildAt(i).getTag())) {
                n++;
            }
        }
        return n;
    }

    private void padLastRow(LinearLayout grid) {
        if (grid.getChildCount() == 0) {
            return;
        }
        View last = grid.getChildAt(grid.getChildCount() - 1);
        if (last instanceof LinearLayout && "row".equals(last.getTag())
                && countCards((LinearLayout) last) == 1) {
            View ghost = new View(this);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, 1, 1f);
            glp.setMargins(dp(4), 0, dp(4), 0);
            ghost.setLayoutParams(glp);
            ((LinearLayout) last).addView(ghost);
        }
    }

    // ---------------------------------------------------------------- 搜索 / 分类筛选

    private final List<CardRef> cardIndex = new ArrayList<>();
    private final List<TextView> chipViews = new ArrayList<>();
    /** 与 chipViews 一一对应；null = 「全部」。 */
    private final List<String> chipCats = new ArrayList<>();
    private final List<android.widget.EditText> searchBoxes = new ArrayList<>();
    private String filterQuery = "";
    private String filterCat = null;
    private boolean syncingSearch = false;

    /** 搜索框 + 分类胶囊（「全部」「免费」两页各一份，状态自动联动）。 */
    private View buildFilterBar() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(4), 0, dp(2));

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchRow.setBackground(new LiquidGlassDrawable(dp(22), 0, density()));   // 液态玻璃搜索框
        searchRow.setPadding(dp(14), dp(4), dp(10), dp(4));

        final android.widget.EditText search = new android.widget.EditText(this);
        search.setHint("搜工具名、说明或者分类");
        search.setHintTextColor(DIM2);
        search.setTextColor(TEXT);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setBackground(null);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setPadding(0, dp(10), 0, dp(10));
        search.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (filterQuery.length() > 0) {
            search.setText(filterQuery);
        }
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (syncingSearch) {
                    return;
                }
                filterQuery = s == null ? "" : s.toString();
                syncSearchBoxes(search);
                applyFilter();
            }
        });
        searchRow.addView(search);
        searchBoxes.add(search);

        TextView clear = new TextView(this);
        clear.setText("清除");
        clear.setTextSize(12);
        clear.setTypeface(Typeface.DEFAULT_BOLD);
        clear.setTextColor(ACCENT);
        clear.setPadding(dp(10), dp(8), dp(2), dp(8));
        clear.setClickable(true);
        clear.setOnClickListener(v -> {
            filterQuery = "";
            syncSearchBoxes(null);
            applyFilter();
        });
        searchRow.addView(clear);
        box.addView(searchRow);

        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, dp(10), 0, dp(4));
        chips.addView(chip("全部", null));
        chips.addView(chip("本地工具", "local"));
        for (HomeIndex.Cat c : HomeIndex.categories()) {
            chips.addView(chip(c.name, c.id));
        }
        hs.addView(chips);
        box.addView(hs);
        styleChips();
        return box;
    }

    /** 一个分类小胶囊。 */
    private TextView chip(String label, final String cat) {
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(12.5f);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(12), dp(7), dp(12), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        t.setLayoutParams(lp);
        t.setClickable(true);
        t.setOnClickListener(v -> {
            filterCat = cat;
            styleChips();
            applyFilter();
        });
        chipViews.add(t);
        chipCats.add(cat);
        return t;
    }

    private void styleChips() {
        for (int i = 0; i < chipViews.size(); i++) {
            String cat = chipCats.get(i);
            boolean on = cat == null ? filterCat == null : cat.equals(filterCat);
            TextView t = chipViews.get(i);
            // 液态玻璃筛选胶囊：选中的按强调色着色，未选中的是透明玻璃
            t.setBackground(new LiquidGlassDrawable(dp(20), on ? ACCENT : 0, density()));
            t.setTextColor(on ? 0xFF000000 : DIM);
        }
    }

    /** 两个页面的搜索框互相同步（避免递归，动一个就把另一个设成同样的值）。 */
    private void syncSearchBoxes(android.widget.EditText from) {
        syncingSearch = true;
        for (android.widget.EditText e : searchBoxes) {
            if (e != from && !filterQuery.equals(e.getText().toString())) {
                e.setText(filterQuery);
            }
        }
        syncingSearch = false;
    }

    /** 关键词 + 分类筛选：隐藏不匹配卡片，并把空了的小节（标题 + 网格）一起收起。 */
    private void applyFilter() {
        final String q = filterQuery == null ? "" : filterQuery.trim().toLowerCase(Locale.US);
        java.util.Set<LinearLayout> grids = new java.util.LinkedHashSet<>();
        java.util.Map<LinearLayout, View> headerOf = new java.util.LinkedHashMap<>();
        for (CardRef r : cardIndex) {
            boolean show = (q.length() == 0 || r.haystack.contains(q))
                    && (filterCat == null || filterCat.equals(r.cat));
            r.card.setVisibility(show ? View.VISIBLE : View.GONE);
            grids.add(r.grid);
            if (r.header != null) {
                headerOf.put(r.grid, r.header);
            }
        }
        for (LinearLayout g : grids) {
            boolean any = false;
            for (int i = 0; i < g.getChildCount(); i++) {
                View row = g.getChildAt(i);
                if (!(row instanceof LinearLayout)) {
                    continue;
                }
                boolean rowAny = false;
                for (int j = 0; j < ((LinearLayout) row).getChildCount(); j++) {
                    View c = ((LinearLayout) row).getChildAt(j);
                    if ("card".equals(c.getTag()) && c.getVisibility() == View.VISIBLE) {
                        rowAny = true;
                        break;
                    }
                }
                row.setVisibility(rowAny ? View.VISIBLE : View.GONE);
                any = any || rowAny;
            }
            g.setVisibility(any ? View.VISIBLE : View.GONE);
            View h = headerOf.get(g);
            if (h != null) {
                h.setVisibility(any ? View.VISIBLE : View.GONE);
            }
        }
    }

    private View card(HomeIndex.Item tool, int number) {
        GradientDrawable bg = round(PANEL, 14);
        bg.setStroke(Math.max(1, dp(1) / 3), LINE);
        RippleDrawable ripple = new RippleDrawable(ColorStateList.valueOf(0x14FFFFFF), bg, null);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setMinimumHeight(dp(112));
        card.setTag("card");
        card.setBackground(ripple);
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        View bar = new View(this);
        bar.setLayoutParams(new LinearLayout.LayoutParams(dp(2), dp(18)));
        bar.setBackground(round(DIM2, 1));
        top.addView(bar);

        TextView t = new TextView(this);
        t.setText(tool.title);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextColor(TEXT);
        t.setMaxLines(2);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.leftMargin = dp(8);
        t.setLayoutParams(tlp);
        top.addView(t);

        // 角标：白名单档位之外，云控只配了 gate= 的免费功能也要标出来 ——
        // 不标就是「点下去才告诉我要登录」，那是最差的一种提示。
        LoginAccess.Verdict lock = verdict(tool);
        if (tool.kind != KIND_FREE || lock.gated()) {
            TextView kind = new TextView(this);
            kind.setText(lock.allowed ? "已解锁"
                    : (lock.badge.length() > 0 ? lock.badge : "白名单"));
            kind.setTextSize(10);
            kind.setLetterSpacing(0.08f);
            kind.setTextColor(lock.allowed || tool.kind == KIND_PAID || lock.gated() ? ACCENT : DIM);
            kind.setPadding(dp(8), 0, dp(8), 0);
            top.addView(kind);
        }
        // 云端下发的、或者被云端停用的，卡片上直接写出来 —— 不让人猜"这功能哪来的 / 怎么点不动"
        if (tool.fromCloud || !tool.usable) {
            TextView tag = new TextView(this);
            tag.setText(!tool.usable ? "已停用" : "云端");
            tag.setTextSize(10);
            tag.setLetterSpacing(0.08f);
            tag.setTextColor(!tool.usable ? 0xFFE07B7B : ACCENT);
            tag.setPadding(dp(8), 0, 0, 0);
            top.addView(tag);
        }

        TextView num = new TextView(this);
        num.setText(String.format(Locale.US, "%02d", number));
        num.setTextSize(11);
        num.setTypeface(Typeface.MONOSPACE);
        num.setTextColor(DIM2);
        top.addView(num);
        card.addView(top);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp2.topMargin = dp(16);
        bottom.setLayoutParams(blp2);

        ImageView ic = new ImageView(this);
        ic.setTag("slot:icon:" + tool.title);
        String pluginIcon = com.mineways.plugin.PluginUi.iconPath(this, tool.title);
        android.graphics.Bitmap pb = pluginIcon == null ? null
                : android.graphics.BitmapFactory.decodeFile(pluginIcon);
        if (pb != null) {
            ic.setImageBitmap(pb);
        } else {
            ic.setImageResource(tool.icon);
        }
        ic.setColorFilter(DIM);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(18), dp(18));
        ilp.topMargin = dp(2);
        ic.setLayoutParams(ilp);
        bottom.addView(ic);

        TextView s = new TextView(this);
        s.setText(tool.sub);
        s.setTextSize(12);
        s.setTextColor(DIM);
        s.setLineSpacing(dp(4), 1f);
        s.setMaxLines(3);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        slp.leftMargin = dp(8);
        s.setLayoutParams(slp);
        bottom.addView(s);
        card.addView(bottom);

        card.setOnClickListener(v -> launch(tool));
        return card;
    }

    /**
     * 点击放行。次序是算过的：<b>先问云端让不让用</b>（停用），再问要不要先确认（{@code mode=ask}），
     * 最后才谈白名单。
     */
    /**
     * AI 调用功能用：按名字找条目（精确键 → 去空格标题全等 → 包含匹配兜底），找不到返回 null。
     * {@code onlyWeb} 时只在云端收录的站点条目里找。
     */
    public HomeIndex.Item findTool(String name, boolean onlyWeb) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        HomeIndex.Item it = HomeIndex.find(name);
        if (it != null && (!onlyWeb || isSite(it))) {
            return it;
        }
        String want = com.mineways.cloud.FeatureCatalog.norm(name).replace(" ", "");
        if (want.isEmpty()) {
            return null;
        }
        HomeIndex.Item best = null;
        for (HomeIndex.Item c : HomeIndex.all()) {
            if (c == null || !c.visible || (onlyWeb && !isSite(c))) {
                continue;
            }
            String t = com.mineways.cloud.FeatureCatalog.norm(
                    c.title == null ? "" : c.title).replace(" ", "");
            if (t.equals(want)) {
                return c;
            }
            if (best == null && t.length() > 1 && (t.contains(want) || want.contains(t))) {
                best = c;
            }
        }
        return best;
    }

    private static boolean isSite(HomeIndex.Item it) {
        String g = it.group == null ? "" : it.group;
        return g.contains("web") || g.contains("cloud");
    }

    /**
     * AI 从功能页里调用 {@code open} 时要用首页那条放行路（首页这时还在返回栈里）。
     * 弱引用 + onDestroy 摘掉，绝不留活引用。
     */
    private static volatile java.lang.ref.WeakReference<MainActivity> sHome;

    /** 首页在不在前台；不在返回 null，调用方要如实告诉模型「回首页再试」。 */
    public static MainActivity home() {
        MainActivity m = sHome == null ? null : sHome.get();
        return m != null && !m.isFinishing() ? m : null;
    }

    /**
     * AI 调用功能用：走 {@link #launch} <b>同一条</b>路（激活码、专业版、云端「先问一句」一个都不跳），
     * 回一句给模型看的结论。绝不能给 AI 开第二条免检通道。
     */
    public String launchTool(HomeIndex.Item tool) {
        return launchTool(tool, "");
    }

    /**
     * 同上，多带一段 AI 给的内容（路径 / 文字）。只有 {@link AiHandoff} 登记过的页面收得到；
     * 收不到的页面照样打开，但会在结论里写清「内容没带过去」，路径不对则干脆不跳页。
     */
    public String launchTool(HomeIndex.Item tool, String input) {
        if (tool == null) {
            return "没找到这个功能";
        }
        if (tool.intent == null) {
            return "「" + tool.title + "」还没有可用入口";
        }
        if (!tool.usable) {
            return "「" + tool.title + "」当前不可用："
                    + (tool.notice == null || tool.notice.isEmpty() ? "云端已停用" : tool.notice);
        }
        Intent go = tool.intent;
        String note = "";
        String want = input == null ? "" : input.trim();
        if (want.length() > 0) {
            if (AiHandoff.accepts(tool) == null) {
                note = "（这个页面不接收外部内容，AI 给的内容没有带过去）";
            } else {
                Intent copy = new Intent(tool.intent);   // 首页缓存的那条 intent 不能被 AI 污染
                String handed = AiHandoff.apply(copy, tool, want);
                if (!AiHandoff.landed(copy, tool)) {
                    return "没有打开「" + tool.title + "」：" + handed;
                }
                go = copy;
                note = "（" + handed + "）";
            }
        }
        launch(tool, go);
        if (com.mineways.cloud.FeatureCatalog.MODE_ASK.equals(tool.mode)) {
            note = note + "（云端收录的站点会先弹一次确认，由用户点确认）";
        }
        return "已打开「" + tool.title + "」" + note;
    }

    private void launch(final HomeIndex.Item tool) {
        launch(tool, tool.intent);
    }

    private void launch(final HomeIndex.Item tool, final Intent route) {
        if (route == null || route.getComponent() == null) {
            toast("该功能尚未上架");
            return;
        }
        // 第二道兜底：首页已按 ui_hide_pages 跳过，但历史任务/深链仍可能带着旧 Item 进来
        if (com.mineways.cloud.UiFlags.pageHidden(tool.pageKey)
                || com.mineways.cloud.UiFlags.pageHidden(tool.title)) {
            toast("这个功能页已被云端关闭");
            return;
        }
        if (!tool.usable) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("这个功能暂时不可用")
                    .setMessage(tool.notice.length() > 0 ? tool.notice : "云端已把它停用了，稍后再试。")
                    .setPositiveButton("知道了", null).show();
            return;
        }
        LoginAccess.Verdict lock = verdict(tool);
        if (!lock.allowed) {
            askLogin(tool, lock);
            return;
        }
        if (com.mineways.cloud.FeatureCatalog.MODE_ASK.equals(tool.mode) && !askedOk(tool.key)) {
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("要打开云端收录的网站")
                    .setMessage("「" + tool.title + "」是云端配置收进来的第三方站点，"
                            + "内容、服务与许可均由对方提供。确定打开吗？\n\n" + tool.sub)
                    .setNegativeButton("先不打开", null)
                    .setPositiveButton("打开", (d, w) -> {
                        markAsked(tool.key);
                        openItem(tool, route);
                    })
                    .show();
            return;
        }
        openItem(tool, route);
    }

    /**
     * 这一条的登录门禁结论。现算不缓存：刚登录完那一路会重建界面，缓存会把「已经解锁」留在卡片上。
     */
    private LoginAccess.Verdict verdict(HomeIndex.Item tool) {
        return LoginAccess.check(this, tool.key, tool.gate, tool.kind);
    }

    /** 被门禁拦下来：说清缺什么，并给一个「去登录」的按钮，别只留一句「知道了」。 */
    private void askLogin(HomeIndex.Item tool, LoginAccess.Verdict lock) {
        String msg = (tool == null ? "" : "「" + tool.title + "」") + "\n\n" + lock.reason
                + (lock.need.length() > 0 ? ("\n\n这一条的门禁：" + lock.need
                + (lock.source.length() > 0 ? "（来自云端配置：" + lock.source + "）" : "")) : "");
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("需要登录")
                .setMessage(msg)
                .setPositiveButton("去登录", (d, w) -> {
                    selectTab(3, true);
                    openLoginPanel();
                })
                .setNegativeButton("先不登录", null)
                .show();
    }

    /**
     * 所有从首页发起的 Activity 启动都汇到这里。
     *
     * <p>激活码、门禁确认这些分支以前是直接 startActivity，完全绕开一镜到底，
     * 表现就是「进去没有缩略图、回来也没有动画」。卡片已经备好截图时，
     * 这里统一补上共享元素；带 options 的调用（openItem 自己）原样放行，避免套两层。
     */
    @Override
    public void startActivity(Intent intent, android.os.Bundle options) {
        // 插件整页接管（通用入口，优先于共享元素转场）：任何走 startActivity 的内置页面，
        // 命中 contributes.pages 的 override 规则就改走插件页；未命中 / 插件停用 / 入口缺失时保持原 Intent。
        try {
            if (options == null) {
                Intent ov = com.mineways.plugin.PluginPages.overrideIntent(this, intent);
                if (ov != null) {
                    super.startActivity(ov, null);
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
        // 插件宿主页不参与共享元素转场：目标页是 WebView，没有可对接的共享元素
        try {
            if (intent != null && intent.getComponent() != null
                    && com.mineways.plugin.PluginHostActivity.class.getName()
                            .equals(intent.getComponent().getClassName())) {
                super.startActivity(intent, options);
                return;
            }
        } catch (Throwable ignored) {
        }
        if (options == null
                && com.mineways.ui.MwSharedView.hasArmedSource()
                && com.mineways.ui.MwSharedView.start(this, intent, 18f)) {
            return;
        }
        // 插件页（WebView）里点 file:// 私有目录的图片/文件时，Android 7+ 不允许把
        // file:// Uri 交给外部应用，否则 FileUriExposedException 直接崩。
        // 统一在这里换成 FileProvider 的 content:// URI 并授权读权限；转不了就吞掉这次跳转，
        // 绝不把 file:// 原样放行（Android 7+ 即使文件不存在也会在 prepareToLeaveProcess 直接抛）。
        if (intent != null && Intent.ACTION_VIEW.equals(intent.getAction())) {
            Uri u = intent.getData();
            if (u != null && "file".equalsIgnoreCase(u.getScheme())) {
                try {
                    java.io.File f = new java.io.File(u.getPath());
                    if (!f.isFile()) return;
                    Uri content = androidx.core.content.FileProvider.getUriForFile(
                            this, getPackageName() + ".fileprovider", f);
                    intent.setDataAndType(content, intent.getType() != null
                            ? intent.getType() : "application/octet-stream");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Throwable ignored) {
                    return;
                }
            }
        }
        super.startActivity(intent, options);
    }

    /** 真正跳转；失败要说清是哪一个打不开（真机上只看得到界面，看不到 log）。 */
    private void openItem(HomeIndex.Item tool, Intent route) {
        try {
            // 插件整页接管：命中 contributes.pages 的 override 规则时改走插件页，未命中/停用保持原生
            Intent ov = com.mineways.plugin.PluginPages.overrideIntent(this, route);
            if (ov != null) {
                startActivity(ov);
                String fid0 = tool.feature != null && !tool.feature.isEmpty()
                        ? tool.feature : tool.key;
                com.mineways.stats.FeatureUsage.opened(this, fid0, tool.title);
                return;
            }
            // 一镜到底：优先原生共享元素（B 站同款），金标 SharedView Kit 仅作后备。
            boolean shared = false;
            try {
                shared = com.mineways.ui.MwSharedView.start(this, route, 18f);
            } catch (Throwable ignored) {
            }
            if (!shared) {
                startActivity(route);
            }
            // 创作账本：功能打开事件（新旧首页、搜索、云控条目都汇合到这里）
            // feature 用出厂稳定标识，云端改名也不会让历史统计断档
            // 放到后台单线程写：CreationLedger 每次点击要读+写整份 JSON（最多 2000 条），
            // 放主线程会拖慢点击响应；统计失败也不影响打开流程。
            String fid = tool.feature != null && !tool.feature.isEmpty()
                    ? tool.feature : tool.key;
            final String usageFid = fid;
            final String usageTitle = tool.title;
            final android.content.Context appCtx = getApplicationContext();
            try {
                USAGE_IO.execute(() -> {
                    try {
                        com.mineways.stats.FeatureUsage.opened(appCtx, usageFid, usageTitle);
                    } catch (Throwable ignored) {
                    }
                });
            } catch (Throwable ignored) {
            }
        } catch (ActivityNotFoundException e) {
            toast("打不开这个功能：" + tool.title);
        }
    }

    /** {@code mode=ask} 的条目本机只问一次，记住用户已经点过「打开」。 */
    private boolean askedOk(String key) {
        return getSharedPreferences("cloud_ask", MODE_PRIVATE).getBoolean("ok_" + key, false);
    }

    private void markAsked(String key) {
        getSharedPreferences("cloud_ask", MODE_PRIVATE).edit()
                .putBoolean("ok_" + key, true).apply();
    }

    // ---------------------------------------------------------------- 底部导航

    // 标签格（图标 + 文字）已改由玻璃栏用 Compose 绘制：只有画在 Compose 层里的内容，
    // 滑块的玻璃才能把它录进背景，拖动时边缘扫过才有折射与模糊（原生 View 画在最上层，录不进去）。
    // 原来的 fillNav(...) 因此删除。

    /**
     * 导航选中色：主题里给当前页签设了独立强调色就用它，否则回全局强调色。
     * 以前 tab_accent0~3 只是编辑器里的滑块，渲染层一次都没读过 —— 滑了完全没反应。
     */
    private int navAccent() {
        /*
         * 节日窗口内页签强调色一并接管。
         *
         * <p>不接管的话会出现「顶栏和主按钮是新年蓝、底栏还是用户配的四色」——
         * 一屏里两套配色体系。MwTokens.spec 的优先级本来就是节日压用户，
         * 底栏没理由例外。
         */
        try {
            if (com.mineways.newyear.FestivalTheme.active()) {
                // 底栏压在页面根底上：玄黑用亮朱砂、宣纸用压深朱砂
                return com.mineways.newyear.FestivalTheme
                        .accent(com.mineways.ui.MwViews.isDark(this));
            }
        } catch (Throwable ignored) {
        }
        try {
            final com.mineways.ui.skin.MwTheme th = com.mineways.ui.skin.MwSkin.load(this);
            final int[] tab = {th.getTabAccent0(), th.getTabAccent1(),
                    th.getTabAccent2(), th.getTabAccent3()};
            if (currentTab >= 0 && currentTab < tab.length && tab[currentTab] != 0) {
                return tab[currentTab];
            }
        } catch (Throwable ignored) {
        }
        return com.mineways.ui.MwViews.style(this).accent;
    }

    /** 点标签 → 交给官方 NavController 导航（单实例 + 恢复状态，等同 nav-compose 的用法）。 */
    private void selectTab(int index, boolean animate) {
        ensureTabs();
        // 内置页签被插件页签 replace 后，内部跳转（selectTab(3) / ACTION_ABOUT 等）要落到顶替它的插件页，
        // 否则「关于」这类入口会跳回已被隐藏的原生页 —— 用户看到的就是“点完还是老界面”。
        if (navPlan != null && index >= 0 && index < BASE_TAB_COUNT) {
            for (java.util.Map.Entry<Integer, Integer> e : navPlan.replaced.entrySet()) {
                if (e.getValue() != null && e.getValue() == index) {
                    index = e.getKey();
                    break;
                }
            }
        }
        if (navController == null || index < 0 || index >= tabDests.size()) {
            return;
        }
        int dest = tabDests.get(index);
        NavDestination cur = navController.getCurrentDestination();
        if (cur != null && cur.getId() == dest) {
            return;                                  // 已经在这一页，不再压栈
        }
        navController.navigate(dest, null, new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(true)
                .setPopUpTo(R.id.nav_graph, false, true)
                .build());
    }

    /** 目的地变了：同步标签配色 + 玻璃块位置（对应玄戒观察 NavBackStackEntry 的做法）。 */
    private void onDestinationChanged(NavController controller, NavDestination destination,
                                      Bundle arguments) {
        if (destination == null) {
            return;
        }
        int idx = effectiveTabIndex(pageIndexOf(destination.getId()));
        currentTab = idx;
        // Stage 4.1：插件页签 → 显示常驻的 WebView（只切 visibility）；内置页签 → 收起常驻层
        syncPluginLayer(idx);
        // 当前是否插件页签（决定 AI 面板由谁画：原生首页 vs 顶层全局浮层）
        try {
            com.mineways.ui.MwAiBus.pluginActive.setValue(idx >= BASE_TAB_COUNT);
        } catch (Throwable ignored) {
        }
        // 切页时导航栏显隐要跟 AI 状态一致（AI 开着就继续藏，关了就恢复）
        setNavHidden(com.mineways.ui.MwAiBus.open.getValue());
        // 标签配色（选中加粗 + 强调色）由玻璃栏自己刷，这里只同步选中项。
        // 插件自绘底栏时玻璃栏已 GONE，不再写 Compose 状态 / invalidate，省掉每次切页的重组开销。
        if (glassNav != null && glassNav.getVisibility() == View.VISIBLE) {
            glassNav.setSelected(navPosOf(idx), true);
            // 每页签强调色跟着页签走（tab_accent0~3）
            glassNav.setColors(navAccent(), com.mineways.ui.MwViews.text3(this));
            glassNav.refreshBackdrop();
        }
        // 悬浮条跟着换页：背景得换成新页那块内容，位置也要重新贴一次边
        if (musicFloat != null) {
            musicFloat.refresh();
        }
    }

    // ---------------------------------------------------------------- 页面（供 PageFragment 调用）

    /** 目的地 id → 标签索引（找不到给 0）。PageFragment 与目的地回调都用它。 */
    int pageIndexOf(int destinationId) {
        ensureTabs();
        for (int i = 0; i < tabDests.size(); i++) {
            if (tabDests.get(i) == destinationId) {
                return i;
            }
        }
        return 0;
    }

    /**
     * PageFragment 用：按标签索引造页面。所有列表页都是同一个构造方法，只有档位不同。
     *
     * <p>界面重构后这里多一条岔路：新界面（Compose）是默认，云端一句 {@code FLAG set ui_home=legacy}
     * 就把整页退回下面这套旧 View 实现 —— 因为新观感只能靠真机定生死，回退必须不依赖重编包。
     */
    View buildPage(int index) {
        ensureTabs();
        // 被插件页签顶替的内置页签（含冷启动默认落点 page_all）：一律渲染顶替它的插件页。
        // 以前只改了底栏点击映射，首屏仍走原生 page_all → 用户看到「底栏是插件、首页还是原生」。
        if (index < BASE_TAB_COUNT) {
            int rep = replacedByBase(index);
            if (rep >= 0) index = rep;
        }
        if (index >= BASE_TAB_COUNT) {
            // 插件页签：真正的 WebView 常驻在 pluginLayer 里（由 onDestinationChanged → syncPluginLayer 显示），
            // 这里只给 NavHost 一个透明占位，避免插件页随 Fragment 生命周期被 detach/attach 重载。
            return new View(this);
        }
        if (index == 4) {
            // 资源 Tab：Compose 页面，外层仍是 MainActivity 的液态玻璃导航。
            return new com.mineways.plaza.PlazaTabView(this);
        }
        if (!spec().getLegacyHome()) {
            int pad = pageBottomPad > 0 ? pageBottomPad : dp(150);
            float density = getResources().getDisplayMetrics().density;
            return index == 3
                    ? com.mineways.ui.MwHost.aboutView(this, (int) (pad / density))
                    : com.mineways.ui.MwHost.tabView(this, index, (int) (pad / density));
        }
        if (index == 3) {
            return pageAbout();
        }
        return pageTagged(index);
    }

    // ---------------------------------------------------------------- 页签（内置 + 插件）

    /**
     * 填充运行时页签表：内置 5 个，再追加已启用插件在 contributes.tabs 里声明的页签。
     * 只算一次；插件装/卸后重启应用生效（与插件其它能力保持一致）。
     */
    /** 当前已启用插件声明的页签签名（标题/页面/图标任一变化都算变）。 */
    private String pluginTabsSignature() {
        StringBuilder sb = new StringBuilder();
        try {
            java.util.List<com.mineways.plugin.PluginTabs.Tab> tabs =
                    com.mineways.plugin.PluginTabs.list(this);
            for (com.mineways.plugin.PluginTabs.Tab t : tabs) {
                sb.append(t.pluginId).append('|').append(t.title).append('|')
                        .append(t.page).append('|').append(t.iconSpec).append(';');
            }
            // 底栏配置（navHidden/navOrder/navTitles/navIcons/replace）变化也要热刷新
            sb.append("||nav:").append(com.mineways.plugin.PluginNav.signature(
                    this, BASE_TAB_COUNT, java.util.Arrays.asList(BASE_TITLES), tabs));
        } catch (Throwable ignored) {
        }
        return sb.toString();
    }

    // ---------------------------------------------------------------- 底栏计划（PluginNav）

    /** 底栏当前可见的内部索引顺序；未解析时退回全部页签。 */
    private java.util.List<Integer> navVisible() {
        com.mineways.plugin.PluginNav.Plan p = navPlan;
        if (p != null && !p.visible.isEmpty()) {
            return p.visible;
        }
        java.util.ArrayList<Integer> all = new java.util.ArrayList<>();
        for (int i = 0; i < tabTitles.size(); i++) all.add(i);
        return all;
    }

    /** 内部索引 → 底栏位置（不可见时给 0，避免越界）。 */
    private int navPosOf(int internal) {
        int p = navVisible().indexOf(internal);
        return p >= 0 ? p : 0;
    }

    /** 底栏位置 → 内部索引（越界返回 -1）。 */
    private int navInternalAt(int pos) {
        java.util.List<Integer> v = navVisible();
        return pos >= 0 && pos < v.size() ? v.get(pos) : -1;
    }

    /** 解析底栏计划并把标题覆盖写回 tabTitles（底栏与页面标题共用）。 */
    private void applyNavPlan() {
        try {
            if (tabTitles.isEmpty()) return;
            navPlan = com.mineways.plugin.PluginNav.resolve(this, BASE_TAB_COUNT,
                    java.util.Arrays.asList(BASE_TITLES), pluginTabs);
            for (java.util.Map.Entry<Integer, String> e : navPlan.titles.entrySet()) {
                int idx = e.getKey();
                String v = e.getValue();
                if (idx >= 0 && idx < tabTitles.size() && v != null && !v.isEmpty()) {
                    tabTitles.set(idx, v);
                }
            }
        } catch (Throwable t) {
            navPlan = null;
        }
    }

    /** 把当前底栏计划灌给玻璃导航栏（可见项、顺序、标题、图标覆盖）。 */
    private void applyNavTabs() {
        if (glassNav == null) return;
        ensureTabs();
        java.util.List<Integer> vis = navVisible();
        int[] icons = new int[vis.size()];
        String[] titles = new String[vis.size()];
        for (int i = 0; i < vis.size(); i++) {
            int idx = vis.get(i);
            icons[i] = idx >= 0 && idx < tabIcons.size() ? tabIcons.get(idx) : BASE_ICONS[0];
            titles[i] = idx >= 0 && idx < tabTitles.size() ? tabTitles.get(idx) : "";
        }
        glassNav.setTabs(icons, titles);
        glassNav.setSelected(navPosOf(currentTab), false);
        applyNavBarStyle();
        if (!pluginOwnsNavBar()) applyNavIconOverrides();
    }

    /**
     * 底栏是否交给插件自绘（Stage 4）：manifest {@code contributes.nav.bar="plugin"} /
     * {@code pluginBar:true}（见 PluginNav.Plan.pluginBar）或主题 {@code styles["nav.bar"].mode="plugin"}。
     * 开启后宿主原生底栏（液态玻璃 / 扁平通栏）整条隐藏、页面底部零让位，由插件页用
     * {@code AFFPlugin.hostNav()} 拿页签表并自绘 WeUI tabbar，点击走 {@code hostSelectTab(index)}。
     */
    private boolean pluginOwnsNavBar() {
        try {
            if (navPlan != null && navPlan.pluginBar) return true;
            String mode = com.mineways.plugin.PluginUi.styleStr(this, "nav.bar", "mode", "");
            if ("plugin".equalsIgnoreCase(mode)) return true;
            String owner = com.mineways.plugin.PluginUi.styleStr(this, "nav.bar", "owner", "");
            return "plugin".equalsIgnoreCase(owner);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 组件样式钩子 nav.bar：覆盖底栏高度 / 图标 / 字号 / 标签形态 / 扁平通栏（优先级高于主题令牌）。 */
    private void applyNavBarStyle() {
        if (glassNav == null) return;
        if (pluginOwnsNavBar()) {
            // 插件自绘底栏：隐藏原生底栏，页面不再为底栏留白（tabbar 由插件页自己画）
            if (glassNav.getVisibility() != View.GONE) glassNav.setVisibility(View.GONE);
            navHidden = false;
            if (pageBottomPad != 0) {
                pageBottomPad = 0;
                com.mineways.ui.MwInsets.bottomNavDp.setIntValue(0);
                for (View p : pageViews) {
                    if (!(p instanceof androidx.compose.ui.platform.ComposeView)) {
                        p.setPadding(0, 0, 0, 0);
                    }
                }
            }
            return;
        }
        if (glassNav.getVisibility() != View.VISIBLE) {
            glassNav.setVisibility(View.VISIBLE);
        }
        try {
            com.mineways.ui.skin.MwTheme th = com.mineways.ui.skin.MwSkin.load(this);
            int h = com.mineways.plugin.PluginUi.styleInt(this, "nav.bar", "height", th.getNavHeight());
            int ic = com.mineways.plugin.PluginUi.styleInt(this, "nav.bar", "iconSize", th.getNavIconSize());
            int lb = com.mineways.plugin.PluginUi.styleInt(this, "nav.bar", "labelSize", th.getNavLabelSize());
            glassNav.setSizes(h, ic, lb);
            String labels = com.mineways.plugin.PluginUi.styleStr(this, "nav.bar", "labels", th.getNavLabels());
            glassNav.setLabelMode("icons".equals(labels) ? 1 : ("text".equals(labels) ? 2 : 0));
            // 扁平全宽底栏（WeUI / 微信 tabbar）：style=flat 或 fullWidth=true；bg 缺省跟随页面底色
            String navStyle = com.mineways.plugin.PluginUi.styleStr(this, "nav.bar", "style", "glass");
            boolean flat = "flat".equalsIgnoreCase(navStyle) || "wechat".equalsIgnoreCase(navStyle)
                    || com.mineways.plugin.PluginUi.styleBool(this, "nav.bar", "fullWidth", false);
            int bg = com.mineways.plugin.PluginUi.styleColor(this, "nav.bar", "bg", 0);
            boolean hairline = com.mineways.plugin.PluginUi.styleBool(this, "nav.bar", "hairline", true);
            glassNav.setFlat(flat, bg != 0 ? bg : com.mineways.ui.MwViews.bg(this), hairline);
        } catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- Stage 4 助手（首页重定向 / 插件页缓存 / 自绘底栏）

    /** 内置页签 baseIdx 被哪个插件页签顶替（内部索引）；没有返回 -1。 */
    private int replacedByBase(int baseIdx) {
        com.mineways.plugin.PluginNav.Plan p = navPlan;
        if (p == null || baseIdx < 0 || baseIdx >= BASE_TAB_COUNT) return -1;
        for (java.util.Map.Entry<Integer, Integer> e : p.replaced.entrySet()) {
            if (e.getValue() != null && e.getValue() == baseIdx) {
                return e.getKey() == null ? -1 : e.getKey();
            }
        }
        return -1;
    }

    /** 把被顶替的内置索引换算成实际生效的插件页签索引（未顶替原样返回）。 */
    private int effectiveTabIndex(int idx) {
        int rep = replacedByBase(idx);
        return rep >= 0 ? rep : idx;
    }

    /** 插件页签视图：按内部索引缓存，常驻在 pluginLayer 里；创建后不再 detach / 销毁。 */
    private View pluginPageView(int internal) {
        int pi = internal - BASE_TAB_COUNT;
        if (pi < 0 || pi >= pluginTabs.size()) return null;
        View cached = pluginPageViews.get(internal);
        if (cached == null) {
            cached = new com.mineways.plugin.PluginTabView(this, pluginTabs.get(pi));
            cached.setVisibility(View.GONE);
            pluginPageViews.put(internal, cached);
            if (pluginLayer != null) {
                pluginLayer.addView(cached, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            }
        }
        return cached;
    }

    /**
     * 按当前页签切换插件常驻层：插件页 → 只把目标 WebView 设 VISIBLE、其余 GONE（全部保持 attached）；
     * 内置页 → 整层 GONE（子 WebView 仍 attached，只是不绘制）。首次显示某页时立即创建并加载，
     * 其余页签空闲时预热（见 {@link #preloadPluginPages(int)}），切过去零等待。
     */
    private void syncPluginLayer(int internal) {
        if (pluginLayer == null) return;
        if (internal < BASE_TAB_COUNT) {
            if (pluginLayer.getVisibility() != View.GONE) pluginLayer.setVisibility(View.GONE);
            if (shownPlugin != -1) {
                shownPlugin = -1;
            }
            return;
        }
        View target = pluginPageView(internal);
        if (target == null) return;
        boolean changed = shownPlugin != internal;
        shownPlugin = internal;
        if (pluginLayer.getVisibility() != View.VISIBLE) pluginLayer.setVisibility(View.VISIBLE);
        for (java.util.Map.Entry<Integer, View> e : pluginPageViews.entrySet()) {
            View v = e.getValue();
            int want = (e.getKey() == internal) ? View.VISIBLE : View.GONE;
            if (v.getVisibility() != want) v.setVisibility(want);
        }
        if (changed) {
            try {
                if (target instanceof com.mineways.plugin.PluginTabView) {
                    ((com.mineways.plugin.PluginTabView) target).onShown();
                }
            } catch (Throwable ignored) {
            }
            preloadPluginPages(internal);
        }
    }

    /**
     * 预热其余插件页签：当前页稳定显示后，每隔 350ms 创建并加载一个还没建的插件页（GONE 状态，
     * 不参与绘制）。这样首次切到其它页签时页面早已加载完，不会看到 1~3 秒 loading。
     */
    private void preloadPluginPages(int current) {
        if (pluginLayer == null || pluginTabs.isEmpty()) return;
        final int total = pluginTabs.size();
        final int base = BASE_TAB_COUNT;
        for (int k = 1; k <= total; k++) {
            final int internal = base + ((current - base + k) % total);
            if (internal == current) continue;
            if (pluginPageViews.containsKey(internal)) continue;
            pluginLayer.postDelayed(() -> {
                try {
                    if (isFinishing() || isDestroyed() || pluginLayer == null) return;
                    if (!pluginPageViews.containsKey(internal)) pluginPageView(internal);
                } catch (Throwable ignored) {
                }
            }, 350L * k);
        }
    }

    /** 冷启动 / 进程恢复落在被顶替的内置目的地时，立即改落顶替它的插件页签目的地。 */
    private void redirectInitialDestination() {
        try {
            if (navController == null || navPlan == null || navPlan.replaced.isEmpty()) return;
            NavDestination cur = navController.getCurrentDestination();
            if (cur == null) return;
            int rep = replacedByBase(pageIndexOf(cur.getId()));
            if (rep < 0 || rep >= tabDests.size()) return;
            int dest = tabDests.get(rep);
            if (dest == 0 || dest == cur.getId()) return;
            navController.navigate(dest, null, new NavOptions.Builder()
                    .setLaunchSingleTop(true)
                    .setPopUpTo(R.id.nav_graph, false, false)
                    .build());
        } catch (Throwable ignored) {
        }
    }

    /** 内部索引 → 顶替的内置索引（内置索引本身；插件页签按标题匹配；都不是 -1）。 */
    private int baseOfInternal(int internal) {
        if (internal >= 0 && internal < BASE_TAB_COUNT) return internal;
        int pi = internal - BASE_TAB_COUNT;
        if (internal >= BASE_TAB_COUNT && pi >= 0 && pi < pluginTabs.size()) {
            return com.mineways.plugin.PluginTabView.baseIndexOf(pluginTabs.get(pi));
        }
        return -1;
    }

    @Override
    public String navState() {
        try {
            ensureTabs();
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("ok", true);
            o.put("bar", pluginOwnsNavBar() ? "plugin" : "host");
            int cur = effectiveTabIndex(currentTab);
            o.put("current", cur);
            o.put("currentBase", baseOfInternal(cur));
            org.json.JSONArray items = new org.json.JSONArray();
            for (int idx : navVisible()) {
                org.json.JSONObject it = new org.json.JSONObject();
                it.put("index", idx);
                int base = baseOfInternal(idx);
                it.put("base", base);
                it.put("token", base >= 0 && base < com.mineways.plugin.PluginNav.BASE_KEYS.length
                        ? com.mineways.plugin.PluginNav.BASE_KEYS[base] : "");
                it.put("title", idx >= 0 && idx < tabTitles.size() ? tabTitles.get(idx) : "");
                String icon = navPlan != null && navPlan.icons.get(idx) != null ? navPlan.icons.get(idx) : "";
                it.put("icon", icon);
                it.put("selected", idx == cur);
                it.put("plugin", idx >= BASE_TAB_COUNT);
                items.put(it);
            }
            o.put("items", items);
            return o.toString();
        } catch (Throwable t) {
            return "{\"ok\":false,\"code\":\"ERROR\"}";
        }
    }

    @Override
    public boolean navSelect(int index) {
        ensureTabs();
        if (index < 0 || index >= tabTitles.size()) return false;
        runOnUiThread(() -> selectTab(index, true));
        return true;
    }

    private void ensureTabs() {
        if (!tabTitles.isEmpty()) {
            return;
        }
        for (int i = 0; i < BASE_TAB_COUNT; i++) {
            tabTitles.add(com.mineways.plugin.MwStrings.tPage(this, "MainActivity", BASE_TITLES[i]));
            tabIcons.add(BASE_ICONS[i]);
            tabTags.add(BASE_TAGS[i]);
            tabDests.add(BASE_DESTS[i]);
        }
        try {
            pluginTabs.addAll(com.mineways.plugin.PluginTabs.list(this));
        } catch (Throwable ignored) {
        }
        for (com.mineways.plugin.PluginTabs.Tab t : pluginTabs) {
            tabTitles.add(t.title);
            tabIcons.add(t.iconRes);
            tabTags.add(null);
            tabDests.add(0);                 // 目的地 id 由 addPluginDestinations 回填
        }
        applyNavPlan();
    }

    /**
     * 给插件页签挂导航目的地：都指向同一个 {@link PageFragment}，靠 arguments 里的 index
     * 区分是第几个插件页 —— 与内置 5 个目的地按 id 区分的思路一致。
     */
    private void addPluginDestinations(NavController nav) {
        if (nav == null || pluginTabs.isEmpty()) {
            return;
        }
        try {
            NavGraph graph = (NavGraph) nav.getGraph();
            FragmentNavigator fnav = nav.getNavigatorProvider().getNavigator(FragmentNavigator.class);
            for (int i = 0; i < pluginTabs.size(); i++) {
                int id = View.generateViewId();
                FragmentNavigator.Destination d = new FragmentNavigator.Destination(fnav);
                d.setId(id);
                d.setClassName(PageFragment.class.getName());
                d.setLabel(pluginTabs.get(i).title);
                d.addArgument(PageFragment.ARG_INDEX, new NavArgument.Builder()
                        .setType(NavType.IntType)
                        .setDefaultValue(BASE_TAB_COUNT + i)
                        .build());
                graph.addDestination(d);
                tabDests.set(BASE_TAB_COUNT + i, id);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 页面建好时登记：底部让位高度一算出来就补上。 */
    void registerPageView(View page) {
        if (page == null || pageViews.contains(page)) {
            return;
        }
        pageViews.add(page);
        // Compose 页的让位走 MwInsets（见上），View padding 会让它的背景缩到栏上沿
        if (pageBottomPad > 0
                && !(page instanceof androidx.compose.ui.platform.ComposeView)
                && !(page instanceof com.mineways.plaza.PlazaTabView)) {
            page.setPadding(0, 0, 0, pageBottomPad);
        }
    }

    // ================================================================ 新界面（Compose）供数
    //
    // 这一整段只做一件事：把 {@link HomeIndex} 已经算好的答案换个形状交给 Compose。
    // <b>这里不许出现任何档位、显隐、停用、激活码、白名单判定</b> —— 那些全在门面与
    // {@link #launch(HomeIndex.Item)} 里，顺序仍然是「先停用 → 再 ask 确认 → 最后才谈扣码」。
    // 历史上出过「配置生效 17 条、界面毫无变化」，就是因为有人另开了一条取数路径。

    /** 分类底托色：按分类稳定取色，同一个板块每次都同一个颜色。 */
    private static final int[] MW_TINTS = {
            0xFFF2F2F2, 0xFFE3E3E3, 0xFFD6D6D6, 0xFFEDEDED, 0xFFDCDCDC, 0xFFE8E8E8, 0xFFCFCFCF,
    };

    @Override
    public com.mineways.ui.MwTokens.Spec spec() {
        return com.mineways.ui.MwTokens.INSTANCE.spec(this);
    }

    /**
     * 彩纸信号。用计数器而不是回调：登录成功那一路会重建界面，回调会随旧的一次组合一起丢掉，
     * 而"这之后第一次组合看到数字变了就放一次"不会漏。进程级静态，跨重建仍然有效。
     */
    private static int sFxToken = 0;

    @Override
    public int fxToken() {
        return sFxToken;
    }

    private void mwFx() {
        sFxToken++;
    }

    @Override
    public com.mineways.ui.MwTabMeta tabMeta(int index) {
        ensureTabs();
        if (index >= BASE_TAB_COUNT) {
            // 插件页签不是工具列表页，没有分类与统计
            com.mineways.ui.MwTabMeta pm = new com.mineways.ui.MwTabMeta();
            pm.title = tabTitles.get(index);
            pm.hint = "";
            pm.stats = "";
            pm.searchHint = "";
            pm.categories = java.util.Collections.emptyList();
            return pm;
        }
        java.util.List<HomeIndex.Item> pool = mwPool(index);
        com.mineways.ui.MwTabMeta meta = new com.mineways.ui.MwTabMeta();
        meta.title = tabTitles.get(index);
        // 插件/主题包可改首页大标题（"工具箱"）
        meta.heroTitle = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                index == 0 ? "工具箱" : tabTitles.get(index));
        String hint = tabHint(index);
        String h = hint == null ? mwCountLine(pool) : hint;
        // ui_hide_desc=1 时整段说明都不下发；ui_desc_tab_<n>_hint / _stats / _search 可单独改文案
        meta.hint = com.mineways.cloud.UiFlags.desc("tab_" + index + "_hint", h);
        meta.stats = com.mineways.cloud.UiFlags.desc("tab_" + index + "_stats", mwCountLine(pool));
        meta.searchHint = com.mineways.cloud.UiFlags.desc("tab_" + index + "_search",
                index == 0 ? "搜功能、站点、分类（如：皮肤 / 存档 / 光影）" : "");
        // 主题包的文案覆盖（strings / contributes.ui）：标题、说明、统计行、搜索占位
        meta.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", meta.title);
        meta.heroTitle = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", meta.heroTitle);
        meta.hint = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", meta.hint);
        meta.stats = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", meta.stats);
        meta.searchHint = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", meta.searchHint);
        if (index <= 1) {
            java.util.List<String> cats = new ArrayList<>();
            cats.add("全部");
            cats.add("本地");
            for (HomeIndex.Cat c : HomeIndex.categories()) {
                cats.add(c.name);
            }
            meta.categories = cats;
        } else {
            meta.categories = java.util.Collections.emptyList();
        }
        return meta;
    }

    @Override
    public java.util.List<com.mineways.ui.MwBlock> blocks(int index) {
        return mwBlocks(index, 0);
    }

    @Override
    public java.util.List<com.mineways.ui.MwBlock> blocksFiltered(int index, int categoryIndex) {
        return mwBlocks(index, categoryIndex);
    }

    /** categoryIndex：0=全部，1=本地，2 起对应 {@link HomeIndex#categories()} 的每一类。 */
    private java.util.List<com.mineways.ui.MwBlock> mwBlocks(int index, int categoryIndex) {
        java.util.List<HomeIndex.Item> pool = mwPool(index);
        java.util.List<com.mineways.ui.MwBlock> out = new ArrayList<>();
        java.util.List<HomeIndex.Item> local = localOf(pool);
        if (categoryIndex <= 1 && !local.isEmpty()) {
            out.add(mwGroup(index == 1 ? "开源移植" : "本地工具",
                    index == 1 ? "Mineways、Chunker、three.js、Blockbench、Snowstorm"
                            : "不联网也能用", local));
        }
        int ci = 0;
        for (HomeIndex.Cat c : HomeIndex.categories()) {
            ci++;
            if (categoryIndex > 0 && categoryIndex != ci + 1) {
                continue;
            }
            java.util.List<HomeIndex.Item> inCat = inCategory(pool, c.id);
            if (!inCat.isEmpty()) {
                out.add(mwGroup(c.name, c.desc + "，共 " + inCat.size() + " 家", inCat));
            }
        }
        // 扩展点 slot:home.bottom：插件登记的条目作为首页最后一个分组出现
        if (index == 0 && categoryIndex <= 1) {
            try {
                java.util.List<com.mineways.plugin.PluginExt.Entry> exts =
                        com.mineways.plugin.PluginExt.entries(this, "slot:home.bottom");
                if (!exts.isEmpty()) {
                    java.util.List<com.mineways.ui.MwCell> cells = new ArrayList<>();
                    for (com.mineways.plugin.PluginExt.Entry e : exts) {
                        com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
                        cell.title = e.title == null || e.title.isEmpty() ? e.id : e.title;
                        cell.sub = e.desc;
                        cell.badge = "插件";
                        cell.badgeArgb = 0xFF9AA1AB;
                        cell.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
                        cell.url = e.url == null || e.url.isEmpty()
                                ? "https://github.com/151shi23/AshenFlameFoundry" : e.url;
                        cells.add(cell);
                    }
                    com.mineways.ui.MwBlock blk = new com.mineways.ui.MwBlock();
                    blk.title = "插件扩展";
                    blk.subtitle = "由插件通过 slot:home.bottom 提供";
                    blk.cells = cells;
                    out.add(blk);
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    private java.util.List<HomeIndex.Item> mwPool(int index) {
        return index == 0 ? items() : HomeIndex.ofKind(kindForTab(index));
    }

    private String mwCountLine(java.util.List<HomeIndex.Item> pool) {
        int local = localOf(pool).size();
        int cloud = 0;
        int offline = 0;
        for (HomeIndex.Item it : pool) {
            if (it.fromCloud) {
                cloud++;
            }
            if (!it.usable) {
                offline++;
            }
        }
        StringBuilder sb = new StringBuilder("共 ").append(pool.size()).append(" 项 · 本机 ")
                .append(local).append(" · 在线 ").append(pool.size() - local);
        if (cloud > 0) {
            sb.append(" · 云端上架 ").append(cloud);
        }
        if (offline > 0) {
            sb.append(" · 已停用 ").append(offline);
        }
        return sb.toString();
    }

    private com.mineways.ui.MwBlock mwGroup(String title, String subtitle,
            java.util.List<HomeIndex.Item> tools) {
        com.mineways.ui.MwBlock block = new com.mineways.ui.MwBlock();
        block.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", title);
        block.subtitle = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                com.mineways.cloud.UiFlags.desc(
                        "group_" + com.mineways.cloud.UiFlags.key(title), subtitle));
        block.trailing = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                tools.size() + " 项");
        block.grid = true;
        java.util.List<com.mineways.ui.MwCell> cells = new ArrayList<>();
        int n = 1;
        for (HomeIndex.Item it : tools) {
            cells.add(mwCell(it, n++));
        }
        block.cells = cells;
        return block;
    }

    /** 徽标语义色的主题缓存：一次建页会有几十格，别每格都去解析一遍 theme_v1。 */
    private com.mineways.ui.skin.MwTheme cellTheme;
    private long cellThemeAt = 0L;

    private com.mineways.ui.skin.MwTheme cellTheme() {
        final long now = System.currentTimeMillis();
        if (cellTheme == null || now - cellThemeAt > 2000L) {
            cellTheme = com.mineways.ui.skin.MwSkin.load(this);
            cellThemeAt = now;
        }
        return cellTheme;
    }

    /** 一个入口 → 一格。徽标与说明沿用旧卡片的判断（已解锁 / 白名单 / 停用原因）。 */
    private com.mineways.ui.MwCell mwCell(HomeIndex.Item tool, int number) {
        com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
        cell.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", tool.title);
        // 单条副标题：ui_hide_desc 总关；ui_desc_tool_<pageKey> 单独覆盖
        cell.sub = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                com.mineways.cloud.UiFlags.desc("tool_" + tool.pageKey, tool.sub));
        cell.iconRes = tool.icon;
        // 插件 / 主题包按条目标题换图标；没配就保持原图标
        cell.iconPath = com.mineways.plugin.PluginUi.iconPath(this, tool.title);
        cell.index = number;
        cell.item = tool;
        cell.tintArgb = MW_TINTS[Math.abs(tool.cat == null ? 0 : tool.cat.hashCode()) % MW_TINTS.length];
        LoginAccess.Verdict lock = verdict(tool);
        if (tool.kind != KIND_FREE || lock.gated()) {
            cell.badge = lock.allowed ? "已解锁"
                    : (lock.badge.length() > 0 ? lock.badge : "白名单");
            // 语义色走主题「语义色（档位徽标）」：以前这里写死三支，主题里改了徽标没反应。
            final com.mineways.ui.skin.MwTheme mt = cellTheme();
            cell.badgeArgb = lock.allowed ? mt.getOkFree() : mt.getPaidBlue();
        } else if (tool.pinned) {
            cell.badge = "常用";
            cell.badgeArgb = 0xFFE8E8E8;
        }
        if (!tool.usable) {
            cell.note = tool.notice.length() > 0 ? tool.notice : "云端已把它停用，稍后再试。";
            cell.noteArgb = 0xFFE07B7B;
        } else if (!lock.allowed) {
            cell.note = lock.reason;
            cell.noteArgb = 0xFF59A8FF;
        } else if (tool.fromCloud) {
            cell.note = "云端新上架，来自这份配置：" + tool.source;
            cell.noteArgb = 0xFF9AA1AB;
        }
        return cell;
    }

    @Override
    public com.mineways.ui.MwTabMeta aboutMeta() {
        com.mineways.ui.MwTabMeta meta = new com.mineways.ui.MwTabMeta();
        meta.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", "关于");
        meta.hint = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                com.mineways.cloud.UiFlags.desc("about",
                        "版本 " + versionName() + " · 内置 " + (LOCAL_TOOLS.length
                                + com.mineways.localfeat.LocalFeatures.size())
                                + " 个本机功能 · 收录 " + WEB_TOOLS.length + " 个在线工具"));
        meta.stats = com.mineways.plugin.MwStrings.tPage(this, "MainActivity",
                com.mineways.cloud.UiFlags.desc("about_stats",
                        com.mineways.cloud.CloudCatalog.status()));
        meta.searchHint = "";
        meta.categories = java.util.Collections.emptyList();
        return meta;
    }

    @Override
    public java.util.List<com.mineways.ui.MwBlock> aboutBlocks() {
        java.util.List<com.mineways.ui.MwBlock> out = new ArrayList<>();

        // 关于本应用：Compose 关于页以前没有正文介绍（旧 View 页才有），第一眼只剩入口。
        java.util.List<com.mineways.ui.MwCell> introCells = new ArrayList<>();
        com.mineways.ui.MwCell introText = new com.mineways.ui.MwCell();
        introText.paragraph = getString(R.string.about_body);
        introCells.add(introText);
        out.add(mwTextBlock("关于本应用", null, introCells));

        // 快捷入口：任务中心 / 消息中心只从关于页进入，首页工具表不再重复登记（入口唯一）。
        java.util.List<com.mineways.ui.MwCell> shortcuts = new ArrayList<>();
        if (com.mineways.jobs.JobFlags.on()) {
            com.mineways.ui.MwCell jobs = new com.mineways.ui.MwCell();
            jobs.title = "任务中心";
            jobs.sub = "统一后台任务：排队、进度、通知，切后台不中断，可取消 / 重试";
            jobs.actionLabel = "打开";
            jobs.action = com.mineways.ui.MwUiHost.ACTION_JOBS;
            jobs.primary = true;
            shortcuts.add(jobs);
        }
        if (InboxFlags.on()) {
            com.mineways.ui.MwCell inbox = new com.mineways.ui.MwCell();
            inbox.title = "消息中心";
            inbox.sub = "公告、后台任务结果、更新提示聚合在一处，断网也能看";
            inbox.actionLabel = "打开";
            inbox.action = com.mineways.ui.MwUiHost.ACTION_INBOX;
            shortcuts.add(inbox);
        }
        // 本地功能层：声明在 LocalFeatures 的功能也只在关于页出现（唯一入口，首页不再重复登记）
        final java.util.List<com.mineways.localfeat.LocalFeature> localFeats =
                com.mineways.localfeat.LocalFeatures.enabled(this);
        for (int i = 0; i < localFeats.size(); i++) {
            final com.mineways.localfeat.LocalFeature lf = localFeats.get(i);
            com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
            cell.title = lf.title;
            cell.sub = lf.desc;
            cell.actionLabel = "打开";
            cell.action = com.mineways.ui.MwUiHost.ACTION_LOCAL_FEATURE;
            cell.url = lf.key;
            shortcuts.add(cell);
        }
        if (!shortcuts.isEmpty()) {
            out.add(mwTextBlock("快捷入口", "统一层与任务、消息只在这一页进入，首页不再重复摆放", shortcuts));
        }

        // 设置分享：新 Compose 关于页的入口（旧页面在 pageAbout() 里已有同样的卡片）。
        if (RecentToolFlags.share()) {
            java.util.List<com.mineways.ui.MwCell> shares = new ArrayList<>();
            com.mineways.ui.MwCell shareOut = new com.mineways.ui.MwCell();
            shareOut.title = "导出分享码";
            shareOut.actionLabel = "生成";
            shareOut.action = com.mineways.ui.MwUiHost.ACTION_SHARE_EXPORT;
            shareOut.primary = true;
            shares.add(shareOut);
            com.mineways.ui.MwCell shareIn = new com.mineways.ui.MwCell();
            shareIn.title = "导入分享码";
            shareIn.actionLabel = "粘贴";
            shareIn.action = com.mineways.ui.MwUiHost.ACTION_SHARE_IMPORT;
            shares.add(shareIn);
            out.add(mwTextBlock("设置分享", null, shares));
        }

        // 登录：三档身份合成一个入口。以前「社区授权登录」和「白名单账号登录」并排两行，
        // 两个按钮各说各的登录态，用户要自己猜点哪个才算登录成功。
        java.util.List<com.mineways.ui.MwCell> accounts = new ArrayList<>();
        com.mineways.ui.MwCell login = new com.mineways.ui.MwCell();
        login.title = "登录";
        login.sub = loginSummary();
        login.actionLabel = Identities.hasAny(this) ? "管理" : "登录";
        login.action = com.mineways.ui.MwUiHost.ACTION_LOGIN;
        login.primary = true;
        accounts.add(login);
        out.add(mwTextBlock("登录与身份",
                "论坛 / Google / 酷狗 都在这一个入口里；哪个功能要哪种登录、要不要在名单里，由云端配置逐条规定",
                accounts));

        // 个性化：主题令牌只作用于一级页；云端 ui_skin=0 时整块入口隐藏并强制出厂。
        try {
            if (com.mineways.ui.skin.MwSkin.allowed(this)) {
                java.util.List<com.mineways.ui.MwCell> skinCells = new ArrayList<>();
                com.mineways.ui.MwCell skin = new com.mineways.ui.MwCell();
                skin.title = "界面与主题";
                skin.sub = com.mineways.ui.skin.MwSkin.summary(this)
                        + "；预设、强调色、背景、圆角、卡片样式";
                skin.actionLabel = "打开";
                skin.action = com.mineways.ui.MwUiHost.ACTION_SKIN;
                skin.primary = true;
                skinCells.add(skin);

                // 兜底入口：主题 JSON 坏了或者用户就是想回出厂配色，一键清掉。
                if (com.mineways.ui.skin.MwSkin.version(this) > 0) {
                    com.mineways.ui.MwCell reset = new com.mineways.ui.MwCell();
                    reset.title = "恢复默认界面";
                    reset.sub = "清除自定义主题，回到出厂配色";
                    reset.actionLabel = "重置";
                    reset.action = com.mineways.ui.MwUiHost.ACTION_SKIN_RESET;
                    skinCells.add(reset);
                }
                out.add(mwTextBlock("个性化", "保存后回首页立即生效；资源广场与关于页只跟随配色，不改结构",
                        skinCells));
            }
        } catch (Throwable ignored) {
        }

        // 诊断与日志：自定义布局闪退、一镜到底异常，统一从 AppLog 取，
        // 不再让用户翻遍关于页也找不到错误详情。
        java.util.List<com.mineways.ui.MwCell> diag = new ArrayList<>();
        com.mineways.ui.MwCell log = new com.mineways.ui.MwCell();
        log.title = "错误日志 / 完整诊断";
        log.sub = "最近一次崩溃、App 流水、系统崩溃缓冲；点开可复制或分享";
        log.actionLabel = "查看";
        log.action = com.mineways.ui.MwUiHost.ACTION_LOG;
        log.primary = true;
        diag.add(log);
        out.add(mwTextBlock("诊断与日志", "自定义布局闪退、一镜到底异常都写在这里", diag));

        // 云控状态：以前"生效 17 条"却什么都看不出来，所以每一项都要成行成列
        java.util.List<com.mineways.ui.MwCell> cloud = new ArrayList<>();
        cloud.add(mwValue("当前状态", com.mineways.cloud.CloudCatalog.status()));
        java.util.List<String> chain = com.mineways.cloud.CloudCatalog.chainVersions();
        cloud.add(mwValue("生效链", chain.isEmpty() ? "（无）" : String.join(" → ", chain)));
        cloud.add(mwValue("本次下发", com.mineways.cloud.CloudCatalog.transferNote().isEmpty()
                ? "（本次还没重新下载）" : com.mineways.cloud.CloudCatalog.transferNote()));
        cloud.add(mwValue("本机配置", cloudCacheLine()));
        // 机型的两个身份与玻璃策略结果都摊开写：判错了用户/测试一眼能看出来，不用抓 log
        cloud.add(mwValue("本机机型", DeviceId.debugLine()));
        cloud.add(mwValue("玻璃机型策略", GlassPolicy.debugLine()));
        // 登录与门禁同理：判错了（名单没命中、档配错了）要在这页当场看得出来，不用抓 log
        cloud.add(mwValue("登录身份", Identities.summary(this)));
        cloud.add(mwValue("名单命中", LoginAccess.debugLine(this)));
        java.util.List<String> gated = LoginAccess.gatedKeys();
        cloud.add(mwValue("登录门禁", gated.isEmpty()
                ? "这一版云端没给任何功能配 gate（沿用档位判定）"
                : gated.size() + " 个功能配了门禁 · "
                + String.join("、", gated.subList(0, Math.min(6, gated.size())))
                + (gated.size() > 6 ? "… 其余看配置" : "")));
        if (com.mineways.cloud.CloudCatalog.pruneNote().length() > 0) {
            cloud.add(mwValue("旧版本清理", com.mineways.cloud.CloudCatalog.pruneNote()
                    + "，腾出 " + (com.mineways.cloud.CloudCatalog.droppedBytes() / 1024L) + " KB"));
        }
        // 音乐：音源、探活结果、脚本状态都摊在这；判错了不用抓 log
        cloud.add(mwValue("音乐播放", com.mineways.music.MusicSources.statusLine(this)));
        // 热修复：补丁有没有下来/装上、为什么没生效，直接摊在关于页，不用连电脑抓 log。
        cloud.add(mwValue("热修复", com.mineways.hotfix.ShiplyHotfix.statusLine()));
        // 创作足迹不放在关于页做可见入口——只保留「连点检查更新 10 次」的调试触发（见 run/旧版刷新按钮）。
        // ACTION_REPORT 分支留着兜深链/云控，但界面上不再露出。
        // 网页适配（CSS/JS）：这一版给页面注了什么、有没有正文没拉到，直接写在这行；
        // 在首次告知里关掉的功能，也从这一行重新打开。
        com.mineways.ui.MwCell adapt = new com.mineways.ui.MwCell();
        adapt.title = "网页适配（CSS / JS）";
        adapt.sub = com.mineways.AdaptInject.statusLine(this);
        adapt.actionLabel = com.mineways.AdaptInject.userOff(this) ? "重新打开" : "关闭";
        adapt.action = com.mineways.ui.MwUiHost.ACTION_ADAPT_TOGGLE;
        cloud.add(adapt);
        com.mineways.cloud.FeatureCatalog.Result raw =
                com.mineways.cloud.CloudCatalog.gate().raw();
        if (raw != null) {
            cloud.add(mwValue("这份配置动了什么", "生效 " + raw.applied + " 条 · 写错 " + raw.issues.size()
                    + " 条 · 本机不适用 " + raw.notes.size() + " 条 · 隐藏 " + raw.hidden.size()
                    + " · 改档 " + raw.tiers.size() + " · 开关 " + raw.flags.size()
                    + " · 词条 " + com.mineways.cloud.CloudCatalog.gate().translationCount()
                    + " · 适配 " + raw.adapts.size()));
        }
        if (raw != null && !raw.issues.isEmpty()) {
            for (int i = 0; i < raw.issues.size() && i < 20; i++) {
                com.mineways.cloud.FeatureCatalog.Issue it = raw.issues.get(i);
                cloud.add(mwValue("写错：第" + (it.file + 1) + "份 第" + it.line + "行", it.reason));
            }
        }
        com.mineways.ui.MwCell refresh = new com.mineways.ui.MwCell();
        refresh.title = "云端配置";
        refresh.actionLabel = "立即刷新";
        refresh.action = com.mineways.ui.MwUiHost.ACTION_REFRESH;
        refresh.primary = true;
        cloud.add(refresh);
        if (GlassPolicy.hasChoice(this)) {
            com.mineways.ui.MwCell glass = new com.mineways.ui.MwCell();
            glass.title = "玻璃效果的机型选择";
            glass.sub = "已选择过";
            glass.actionLabel = "重新选择";
            glass.action = com.mineways.ui.MwUiHost.ACTION_GLASS_RESET;
            glass.primary = true;
            cloud.add(glass);
        }
        com.mineways.ui.MwBlock cloudBlock = mwTextBlock("云端配置", null, cloud);
        cloudBlock.expandable = true;
        out.add(cloudBlock);

        // 说明与社区
        java.util.List<com.mineways.ui.MwCell> links = new ArrayList<>();
        // 社群入口已撤掉：不再引流加群，改为引导到开发者抖音主页。
        com.mineways.ui.MwCell douyin = new com.mineways.ui.MwCell();
        douyin.title = "抖音主页";
        douyin.sub = "抖音号 32811719925 · 开发进度与新功能演示";
        douyin.actionLabel = "打开";
        douyin.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
        douyin.primary = true;
        douyin.url = getString(R.string.about_join_url);
        links.add(douyin);
        com.mineways.ui.MwCell repo = new com.mineways.ui.MwCell();
        repo.title = "开源仓库";
        repo.sub = REPO;
        repo.actionLabel = "打开";
        repo.action = com.mineways.ui.MwUiHost.ACTION_REPO;
        repo.url = REPO;
        links.add(repo);
        out.add(mwTextBlock("说明与社区", null, links));

        // 开发者：关于页第一眼要能回答"这是谁做的、属于哪个团队"。
        // 以前这两件事只在 README 里写着，装完 App 的人看不到。
        java.util.List<com.mineways.ui.MwCell> maker = new ArrayList<>();
        com.mineways.ui.MwCell dev = new com.mineways.ui.MwCell();
        dev.title = "151shi123（123）";
        dev.sub = "抖音：32811719925";
        dev.badge = "开发者";
        dev.badgeArgb = 0xFF9AA1AB;
        maker.add(dev);
        com.mineways.ui.MwCell solo = new com.mineways.ui.MwCell();
        solo.title = "个人主导开发";
        solo.paragraph = "151shi123 个人移植开发工具，不属于任何团队与组织。"
                + "移植（桌面版 Mineways → 安卓）与全部实现均由开发者本人全权主导。";
        maker.add(solo);
        out.add(mwTextBlock("开发者", "个人项目，无团队或组织归属", maker));

        // 贡献者：不写代码的贡献也要能被看见 —— 测试与策划决定了这些问题
        // 到底是"无法复现"还是"已修复"。
        java.util.List<com.mineways.ui.MwCell> people = new ArrayList<>();
        com.mineways.ui.MwCell chiyou = new com.mineways.ui.MwCell();
        chiyou.title = "AshenFlame·赤犹";
        chiyou.sub = "测试：找出多个重大 bug（导出选项失效、3D 预览、0 方块、玻璃漏导、维度错误、选择器三态…），每次都给出可复现的现象与可靠日志";
        chiyou.badge = "测试";
        chiyou.badgeArgb = 0xFF9AA1AB;
        people.add(chiyou);
        com.mineways.ui.MwCell jiling = new com.mineways.ui.MwCell();
        jiling.title = "AshenFlame·ZERO寂零";
        jiling.sub = "策划与新功能建议（功能取舍与优先级、方向提案）";
        jiling.badge = "策划";
        jiling.badgeArgb = 0xFF9AA1AB;
        jiling.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
        jiling.url = "https://github.com/ZEROJILING";
        people.add(jiling);
        com.mineways.ui.MwCell windqi = new com.mineways.ui.MwCell();
        windqi.title = "WINDQI";
        windqi.sub = "界面与主题：浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）";
        windqi.badge = "界面";
        windqi.badgeArgb = 0xFF9AA1AB;
        windqi.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
        windqi.url = "https://github.com/WINDQI2380570091";
        people.add(windqi);
        out.add(mwTextBlock("贡献者", "点名字可打开对方主页", people));

        // 友链：社区维护的衍生版。放在"说明与社区"之后、鸣谢之前 —— 它既不是本仓库的一部分，
        // 也不是第三方依赖，单独成组才不会被误读成"官方分支"。
        java.util.List<com.mineways.ui.MwCell> friends = new ArrayList<>();
        com.mineways.ui.MwCell remix = new com.mineways.ui.MwCell();
        remix.title = "AshenFlameFoundry-Remix";
        remix.sub = "社区维护的衍生版，内容与本仓库不共享同一维护线";
        remix.badge = "友链";
        remix.badgeArgb = 0xFF9AA1AB;
        remix.actionLabel = "打开";
        remix.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
        remix.url = REMIX_REPO;
        friends.add(remix);
        out.add(mwTextBlock("友链", "第三方维护，问题请到对应仓库反馈", friends));

        // 鸣谢
        java.util.List<com.mineways.ui.MwCell> credits = new ArrayList<>();
        for (String[] c : CREDITS) {
            com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
            cell.title = c[0];
            cell.sub = c[1];
            cell.badge = c[2];
            cell.badgeArgb = 0xFF9AA1AB;
            cell.url = c[3];
            cell.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
            credits.add(cell);
        }
        // 鸣谢：条目多（二十来项），副标题直接报数量和去向，折叠着也知道里面有什么。
        com.mineways.ui.MwBlock creditsBlock = mwTextBlock("开源项目鸣谢",
                "共 " + CREDITS.length + " 项 · 内置为源码或静态资源，离线可用；"
                        + "点条目打开上游，再分发（尤其商用）请逐项核对许可",
                credits);
        creditsBlock.expandable = true;
        out.add(creditsBlock);

        // 收录网站：一百多家全列会把关于页拉得看不到底，所以按板块分组、默认折叠，和旧版一致。
        // 取数同样只走 HomeIndex —— 云端下架过的站点不会再从这里冒出来。
        for (HomeIndex.Cat c : HomeIndex.categories()) {
            java.util.List<HomeIndex.Item> list = inCategory(items(), c.id);
            if (list.isEmpty()) {
                continue;
            }
            java.util.List<com.mineways.ui.MwCell> sites = new ArrayList<>();
            for (HomeIndex.Item it : list) {
                com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
                cell.title = it.title;
                cell.sub = it.sub;
                cell.badge = hostOf(urlOf(it));
                cell.badgeArgb = 0xFF9AA1AB;
                cell.item = it;
                cell.url = urlOf(it);
                cell.action = com.mineways.ui.MwUiHost.ACTION_OPEN_ITEM;
                sites.add(cell);
            }
            com.mineways.ui.MwBlock block = mwTextBlock(c.name + " 收录",
                    "共 " + list.size() + " 家，内容、服务与许可均由对方提供，点击直接打开原站", sites);
            block.expandable = true;
            out.add(block);
        }

        com.mineways.ui.MwCell thanks = new com.mineways.ui.MwCell();
        thanks.paragraph = "· 地图数据：© OpenStreetMap contributors（Overpass / OSM 瓦片）、Overture Maps、"
                + "AWS Terrain Tiles —— 「真实世界」生成的底图全部来自它们。\n"
                + "· 皮肤与头像接口：Mojang / 各皮肤站公开 API。\n"
                + "· 中文社区：MC 圈子里愿意把教程、模型、材质和踩坑记录公开分享的作者们。\n"
                + "· 你 —— 反馈 bug、提需求、帮忙验证真机效果的所有用户。\n\n"
                + "本项目不是官方产品，与 Mojang Studios、Microsoft、网易雷火均无隶属或背书关系。";
        out.add(mwTextBlock("其它鸣谢", null,
                java.util.Collections.singletonList(thanks)));

        // 扩展点 slot:about.bottom：插件通过 contributes.slots 或 JS AFF.provide 登记的条目显示在这里。
        try {
            java.util.List<com.mineways.plugin.PluginExt.Entry> exts =
                    com.mineways.plugin.PluginExt.entries(this, "slot:about.bottom");
            if (!exts.isEmpty()) {
                java.util.List<com.mineways.ui.MwCell> extCells = new ArrayList<>();
                for (com.mineways.plugin.PluginExt.Entry e : exts) {
                    com.mineways.ui.MwCell c = new com.mineways.ui.MwCell();
                    c.title = e.title == null || e.title.isEmpty() ? e.id : e.title;
                    c.sub = e.desc;
                    c.badge = "插件";
                    c.badgeArgb = 0xFF9AA1AB;
                    c.action = com.mineways.ui.MwUiHost.ACTION_OPEN_URL;
                    c.url = e.url == null || e.url.isEmpty()
                            ? "https://github.com/151shi23/AshenFlameFoundry" : e.url;
                    extCells.add(c);
                }
                out.add(mwTextBlock("插件扩展", "由插件通过扩展点提供", extCells));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** 可折叠的列表组（收录网站那种：默认只露前几项）。 */
    private com.mineways.ui.MwBlock mwExpandableBlock(String title, String subtitle,
            java.util.List<com.mineways.ui.MwCell> cells) {
        com.mineways.ui.MwBlock block = mwTextBlock(title, subtitle, cells);
        block.expandable = true;
        return block;
    }

    private com.mineways.ui.MwBlock mwTextBlock(String title, String subtitle,
            java.util.List<com.mineways.ui.MwCell> cells) {
        com.mineways.ui.MwBlock block = new com.mineways.ui.MwBlock();
        block.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", title);
        // 关于页的分组说明不再画：标题 + 行本身已经说明结构
        block.subtitle = null;
        block.trailing = null;
        block.grid = false;
        if (cells != null) {
            for (com.mineways.ui.MwCell cell : cells) {
                if (cell == null) continue;
                if (cell.title != null) {
                    cell.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", cell.title);
                }
                if (cell.sub != null) {
                    cell.sub = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", cell.sub);
                }
            }
        }
        block.cells = cells;
        return block;
    }

    private com.mineways.ui.MwCell mwValue(String label, String value) {
        com.mineways.ui.MwCell cell = new com.mineways.ui.MwCell();
        cell.title = com.mineways.plugin.MwStrings.tPage(this, "MainActivity", label);
        cell.value = value;
        return cell;
    }

    /**
     * 打开统一登录面板。新界面（Compose）翻的是挂在关于页那棵树里的玻璃面板，
     * 云控 {@code ui_home=legacy} 退回旧 View 界面时才用 {@link LoginDialog} ——
     * 两条路都是同一个入口、同一份身份数据，只是画法和回退路径不同。
     */
    private void openLoginPanel() {
        // 插件整页接管（如微信主题替换关于页）时，原生关于页的 Compose 树不存在，
        // MwLoginSheet 没有挂载点 —— 只设 MwLoginBus.open 会毫无反应。这种场景直接弹
        // 不依赖 Compose 的 LoginDialog（已适配 MwViews 主题色），保证登录入口始终可用。
        boolean pluginPage = false;
        try {
            pluginPage = pluginOwnsNavBar()
                    || (navPlan != null && navPlan.replaced != null && !navPlan.replaced.isEmpty());
        } catch (Throwable ignored) {
        }
        if (spec().getLegacyHome() || pluginPage) {
            LoginDialog.show(this, () -> {
                mwFx();
                recreate();
            });
        } else {
            com.mineways.ui.MwLoginBus.open.setValue(true);
        }
    }

    @Override
    public void refreshAfterLogin() {
        mwFx();
        recreate();
    }

    // ---------------------------------------------------------------- 插件声明式组件 / 动作

    /**
     * Compose 页插槽：把插件往某个点登记的条目（{@code contributes.slots} / {@code AFF.provide}）
     * 序列化给 Compose 渲染。返回 JSON 数组字符串；没有就返回 "[]"。
     *
     * @param page  页面键（home / about / report / settings / plugins / plugin-settings …）
     * @param point 扩展点名（不带 slot: 前缀，如 home.header / home.afterQuick）
     */
    @Override
    public String pluginSlot(String page, String point) {
        try {
            String full = (point == null || point.startsWith("slot:")) ? point : ("slot:" + point);
            java.util.List<com.mineways.plugin.PluginExt.Entry> list =
                    com.mineways.plugin.PluginExt.entries(this, full);
            org.json.JSONArray out = new org.json.JSONArray();
            for (com.mineways.plugin.PluginExt.Entry e : list) {
                out.put(e.toJson());
            }
            return out.toString();
        } catch (Throwable t) {
            return "[]";
        }
    }

    /**
     * 插件动作：由 Compose 插槽里渲染的按钮 / 条目点击时回调。
     * {@code url:…} 打开链接，{@code service:…} 调插件服务，{@code open:…} 打开插件页。
     */
    @Override
    public void pluginAction(String spec, String args) {
        try {
            if (spec == null) return;
            String s = spec.trim();
            if (s.startsWith("url:")) {
                openUrl(s.substring(4));
            } else if (s.startsWith("service:")) {
                String r = com.mineways.plugin.PluginServices.call(this, s.substring(8), args == null ? "" : args);
                if (r != null && !r.isEmpty()) toast(r);
            } else if (s.startsWith("open:")) {
                String rest = s.substring(5);
                String pid = rest, pageKey = null;
                int bar = rest.indexOf('/');
                if (bar > 0) {
                    pid = rest.substring(0, bar);
                    pageKey = rest.substring(bar + 1);
                }
                com.mineways.plugin.PluginManager mgr = com.mineways.plugin.PluginManager.get(this);
                com.mineways.plugin.PluginPackage p = mgr.find(pid);
                if (p == null) {
                    toast("插件不存在：" + pid);
                } else {
                    String target = pageKey;
                    if (target == null || target.isEmpty()) {
                        // 插件页签声明了 page 时优先打开它声明的入口
                        try {
                            org.json.JSONArray tabs = p.manifest.contributes.optJSONArray("tabs");
                            if (tabs != null && tabs.length() > 0) {
                                org.json.JSONObject t0 = tabs.optJSONObject(0);
                                if (t0 != null) target = t0.optString("page", null);
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                    startActivity(com.mineways.plugin.PluginHostActivity.intent(this, pid, target));
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        try {
            com.mineways.plugin.PluginHooks.permissionResult(this, permissions, grantResults);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void run(int action, HomeIndex.Item item, String url) {
        switch (action) {
            case com.mineways.ui.MwUiHost.ACTION_OPEN_ITEM:
                if (item != null) {
                    launch(item);
                }
                break;
            case com.mineways.ui.MwUiHost.ACTION_REFRESH:
                // 隐藏调试：连点 10 次 = 新年演示，再连点 10 次还原
                if (com.mineways.newyear.NewYearGreeting.registerDebugTap(this)) {
                    debugNewYearTap();
                }
                com.mineways.cloud.CloudCatalog.refresh(this);
                UpdateGateActivity.checkInBackground(this);
                break;
            case com.mineways.ui.MwUiHost.ACTION_UPDATE:
                UpdateGateActivity.openManual(this);
                break;
            case com.mineways.ui.MwUiHost.ACTION_LOGIN:
                openLoginPanel();
                break;
            case com.mineways.ui.MwUiHost.ACTION_JOIN:
                openUrl(getString(R.string.about_join_url));
                break;
            case com.mineways.ui.MwUiHost.ACTION_REPO:
                openUrl(REPO);
                break;
            case com.mineways.ui.MwUiHost.ACTION_OPEN_URL:
                if (url != null && url.length() > 0) {
                    openUrl(url);
                }
                break;
            case com.mineways.ui.MwUiHost.ACTION_ABOUT:
                // 这里以前漏了分支：三个点绑 ACTION_ABOUT，点下去直接落 default —— 毫无反应。
                // 现在三个点默认是 AI 入口；云控 ui_ai=0 时仍从这条退回「关于」（第 5 个页签）。
                selectTab(3, true);
                break;
            case com.mineways.ui.MwUiHost.ACTION_AI_OPEN:
                // AI 全屏页展开/收起：让底部导航栏让位
                setNavHidden("1".equals(url));
                break;
            case com.mineways.ui.MwUiHost.ACTION_AI_ASK:
                // 长按卡片「问 AI」：开面板 + 输入框里预填这一项，用户补一句就发
                if (!com.mineways.AiAccess.allowed(this)) {
                    toast("AI 目前不对当前账号开放");
                } else {
                    com.mineways.ui.MwAiBus.prefill.setValue(
                            "关于「" + (url == null || url.isEmpty() ? "这个功能" : url) + "」：");
                    com.mineways.ui.MwAiBus.open.setValue(true);
                }
                break;
            case com.mineways.ui.MwUiHost.ACTION_GLASS_RESET:
                GlassPolicy.reset(this);
                toast("已清掉选择，下次进入功能页会再问一次");
                recreate();
                break;
            case com.mineways.ui.MwUiHost.ACTION_ADAPT_TOGGLE:
                // 告知弹窗里关掉的功能要能在这里原样打开，不然只能清除应用数据
                com.mineways.AdaptInject.setUserOff(this, !com.mineways.AdaptInject.userOff(this));
                toast(com.mineways.AdaptInject.lastDiag());
                recreate();
                break;
            case com.mineways.ui.MwUiHost.ACTION_SHARE_EXPORT:
                mwFx();
                startActivity(new android.content.Intent(this,
                        com.mineways.share.ShareActivity.class)
                        .putExtra(com.mineways.share.ShareActivity.EXTRA_MODE,
                                com.mineways.share.ShareActivity.MODE_EXPORT));
                break;
            case com.mineways.ui.MwUiHost.ACTION_SHARE_IMPORT:
                mwFx();
                startActivity(new android.content.Intent(this,
                        com.mineways.share.ShareActivity.class)
                        .putExtra(com.mineways.share.ShareActivity.EXTRA_MODE,
                                com.mineways.share.ShareActivity.MODE_IMPORT));
                break;
            case com.mineways.ui.MwUiHost.ACTION_REPORT:
                mwFx();
                if (!com.mineways.stats.ReportFlags.on()) {
                    toast("创作足迹已被云端关闭");
                    break;
                }
                startActivity(new android.content.Intent(this, com.mineways.stats.ReportActivity.class));
                break;
            case com.mineways.ui.MwUiHost.ACTION_SKIN:
                if (!com.mineways.ui.skin.MwSkin.allowed(this)) {
                    toast("云端已关闭自定义主题");
                    break;
                }
                mwFx();
                startActivity(new android.content.Intent(this,
                        com.mineways.ui.skin.SkinActivity.class));
                break;
            case com.mineways.ui.MwUiHost.ACTION_SKIN_RESET:
                com.mineways.ui.skin.MwSkin.clear(this);
                // 老版本残留的布局文件一并清掉（可视化排版已移除，这些文件不再被读取）。
                com.mineways.ui.skin.MwSkin.purgeLegacyLayoutFiles(this);
                toast("已恢复默认界面");
                recreate();
                break;
            case com.mineways.ui.MwUiHost.ACTION_LOG:
                com.mineways.AppLog.show(this,
                        com.mineways.AppLog.bundle(this), "日志记录");
                break;
            case com.mineways.ui.MwUiHost.ACTION_JOBS:
                if (!com.mineways.jobs.JobFlags.on()) {
                    toast("任务中心已被云端关闭");
                    break;
                }
                mwFx();
                startActivity(new android.content.Intent(this,
                        com.mineways.jobs.JobCenterActivity.class));
                break;
            case com.mineways.ui.MwUiHost.ACTION_INBOX:
                if (!InboxFlags.on()) {
                    toast("消息中心已被云端关闭");
                    break;
                }
                mwFx();
                startActivity(new android.content.Intent(this, InboxActivity.class));
                break;
            case com.mineways.ui.MwUiHost.ACTION_LOCAL_FEATURE: {
                com.mineways.localfeat.LocalFeature lf =
                        com.mineways.localfeat.LocalFeatures.find(url);
                if (lf == null || !com.mineways.localfeat.LocalFeatures.on(this, lf)) {
                    toast("这个功能已被云端关闭");
                    break;
                }
                mwFx();
                startActivity(lf.intent(this));
                break;
            }
            default:
                break;
        }
    }

    /** 页面销毁时注销。 */
    void unregisterPageView(View page) {
        pageViews.remove(page);
    }

    // ---------------------------------------------------------------- 登录

    /**
     * 关于页那一行的现状：三档身份各自是什么。
     * 名单命中情况也带一句 —— 判错了（比如论坛那边改了显示名、邮箱没回来）当场就能看出来。
     */
    private String loginSummary() {
        StringBuilder names = new StringBuilder();
        int live = 0;
        for (Identities.Account a : Identities.all(this)) {
            if (!a.live()) {
                continue;
            }
            live++;
            if (names.length() > 0) {
                names.append(" · ");
            }
            names.append(a.display()).append('（').append(LoginPolicy.scopeCn(a.scope)).append('）');
        }
        if (live == 0) {
            return "未登录 —— 点右侧「登录」选一种方式";
        }
        return "已登录 " + live + " 个身份：" + names + " · " + LoginAccess.debugLine(this);
    }

    // ---------------------------------------------------------------- 小工具

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable ignored) {
        }
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private TextView textButton(String text, boolean primary) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setLetterSpacing(0.02f);
        tv.setTextColor(primary ? ACCENT : DIM);
        tv.setPadding(0, dp(8), 0, dp(8));
        return tv;
    }

    /** 屏幕密度（玻璃 Drawable 按 px 给半径和边光宽度）。 */
    private float density() {
        return getResources().getDisplayMetrics().density;
    }

    private GradientDrawable round(int fill, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radiusDp >= 999 ? dp(100) : dp(radiusDp));
        return d;
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                getResources().getDisplayMetrics());
    }
}
