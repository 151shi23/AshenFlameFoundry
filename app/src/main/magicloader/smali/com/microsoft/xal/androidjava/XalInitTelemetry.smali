.class public final Lcom/microsoft/xal/androidjava/XalInitTelemetry;
.super Ljava/lang/Object;


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

# 原版实现（1.26.66）：
#     static void initOneDS(Context context) {
#         System.loadLibrary(BkVTPNf.psVupCaCkhC);   // 库名是混淆常量，每个版本都变
#         new HttpClient(context);                    // 建 1DS telemetry 客户端
#     }
#
# 宿主之前把整个方法挖成空实现，导致：
#   1DS 原生库从不加载 → HttpClient 的 native 方法全无实现
#   → XAL 初始化拿不到 telemetry 客户端 → 登录在进 Java 层之前就失败
#   → 表现：点登录秒弹 Mushroom、XalLogger 零输出。
#
# 这里恢复原语义，但库名不写死：交给 XalNative.ensureOneDs() 按 JNI 符号
# （Java_com_microsoft_applications_events_HttpClient_createClientInstance）
# 反查暂存目录里的 .so 并 System.load，跨版本不用改。
# 建客户端失败时吞掉异常 —— telemetry 是旁路，不该阻断登录主流程。
.method public static initOneDS(Landroid/content/Context;)V
    .locals 1

    :try_start_0
    invoke-static {p0}, Lcom/mineways/magicloader/XalNative;->ensureOneDs(Landroid/content/Context;)Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catch_1

    :try_start_1
    new-instance v0, Lcom/microsoft/applications/events/HttpClient;

    invoke-direct {v0, p0}, Lcom/microsoft/applications/events/HttpClient;-><init>(Landroid/content/Context;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catch_0

    goto :goto_0

    :catch_0
    move-exception v0

    goto :goto_0

    :catch_1
    move-exception v0

    :goto_0
    return-void
.end method
