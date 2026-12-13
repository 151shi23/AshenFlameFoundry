.class public Lcom/microsoft/xal/androidjava/PresenceManager;
.super Ljava/lang/Object;


# static fields
.field private static attached:Z


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static attach()V
    .locals 1

    const/4 v0, 0x1

    sput-boolean v0, Lcom/microsoft/xal/androidjava/PresenceManager;->attached:Z

    return-void
.end method

.method public static declared-synchronized onBackground()V
    .locals 2

    const-class v0, Lcom/microsoft/xal/androidjava/PresenceManager;

    monitor-enter v0

    :try_start_0
    sget-boolean v1, Lcom/microsoft/xal/androidjava/PresenceManager;->attached:Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-nez v1, :cond_0

    monitor-exit v0

    return-void

    :cond_0
    :try_start_1
    invoke-static {}, Lcom/microsoft/xal/androidjava/PresenceManager;->pausePresence()V
    :try_end_1
    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_1 .. :try_end_1} :catch_0
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catch_0
    monitor-exit v0

    return-void

    :catchall_0
    move-exception v1

    :try_start_2
    monitor-exit v0
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    throw v1
.end method

.method public static declared-synchronized onForeground()V
    .locals 2

    const-class v0, Lcom/microsoft/xal/androidjava/PresenceManager;

    monitor-enter v0

    :try_start_0
    sget-boolean v1, Lcom/microsoft/xal/androidjava/PresenceManager;->attached:Z
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-nez v1, :cond_0

    monitor-exit v0

    return-void

    :cond_0
    :try_start_1
    invoke-static {}, Lcom/microsoft/xal/androidjava/PresenceManager;->resumePresence()V
    :try_end_1
    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_1 .. :try_end_1} :catch_0
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catch_0
    monitor-exit v0

    return-void

    :catchall_0
    move-exception v1

    :try_start_2
    monitor-exit v0
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    throw v1
.end method

.method private static native pausePresence()V
.end method

.method private static native resumePresence()V
.end method
