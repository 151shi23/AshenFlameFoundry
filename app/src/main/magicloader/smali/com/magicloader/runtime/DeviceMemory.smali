.class public final Lcom/magicloader/runtime/DeviceMemory;
.super Ljava/lang/Object;


# static fields
.field private static final DEBUG_REFRESH_MS:J = 0x3e8L

.field private static final HEAP_REFRESH_MS:J = 0x2710L

.field private static final SUMMARY_PREFIX:Ljava/lang/String; = "summary."

.field private static final SYSTEM_REFRESH_MS:J = 0x7d0L


# instance fields
.field private final activities:Landroid/app/ActivityManager;

.field private heap:J

.field private heapUntil:J

.field private final process:Landroid/os/Debug$MemoryInfo;

.field private processUntil:J

.field private final system:Landroid/app/ActivityManager$MemoryInfo;

.field private systemUntil:J


# direct methods
.method public constructor <init>(Landroid/content/Context;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Landroid/app/ActivityManager$MemoryInfo;

    invoke-direct {v0}, Landroid/app/ActivityManager$MemoryInfo;-><init>()V

    iput-object v0, p0, Lcom/magicloader/runtime/DeviceMemory;->system:Landroid/app/ActivityManager$MemoryInfo;

    new-instance v0, Landroid/os/Debug$MemoryInfo;

    invoke-direct {v0}, Landroid/os/Debug$MemoryInfo;-><init>()V

    iput-object v0, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    const-class v0, Landroid/app/ActivityManager;

    invoke-virtual {p1, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Landroid/app/ActivityManager;

    iput-object p1, p0, Lcom/magicloader/runtime/DeviceMemory;->activities:Landroid/app/ActivityManager;

    return-void
.end method


# virtual methods
.method public free()J
    .locals 2

    invoke-virtual {p0}, Lcom/magicloader/runtime/DeviceMemory;->system()Landroid/app/ActivityManager$MemoryInfo;

    move-result-object p0

    iget-wide v0, p0, Landroid/app/ActivityManager$MemoryInfo;->availMem:J

    return-wide v0
.end method

.method public limit()J
    .locals 4

    invoke-virtual {p0}, Lcom/magicloader/runtime/DeviceMemory;->total()J

    move-result-wide v0

    invoke-virtual {p0}, Lcom/magicloader/runtime/DeviceMemory;->threshold()J

    move-result-wide v2

    sub-long/2addr v0, v2

    return-wide v0
.end method

.method public declared-synchronized stat(Ljava/lang/String;)J
    .locals 7

    const-string v0, "summary."

    monitor-enter p0

    const-wide/16 v1, 0x0

    if-nez p1, :cond_0

    monitor-exit p0

    return-wide v1

    :cond_0
    :try_start_0
    invoke-static {}, Landroid/os/SystemClock;->uptimeMillis()J

    move-result-wide v3

    iget-wide v5, p0, Lcom/magicloader/runtime/DeviceMemory;->processUntil:J

    cmp-long v5, v3, v5

    if-ltz v5, :cond_1

    iget-object v5, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    invoke-static {v5}, Landroid/os/Debug;->getMemoryInfo(Landroid/os/Debug$MemoryInfo;)V

    const-wide/16 v5, 0x3e8

    add-long/2addr v3, v5

    iput-wide v3, p0, Lcom/magicloader/runtime/DeviceMemory;->processUntil:J

    :cond_1
    invoke-virtual {p1}, Ljava/lang/String;->hashCode()I

    move-result v3

    const v4, -0x2ece32f4

    if-eq v3, v4, :cond_4

    const v4, 0x75ac3153

    if-eq v3, v4, :cond_3

    const v4, 0x7f80887d

    if-eq v3, v4, :cond_2

    goto :goto_0

    :cond_2
    const-string v3, "TotalSwappablePss"

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_5

    iget-object p1, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    invoke-virtual {p1}, Landroid/os/Debug$MemoryInfo;->getTotalSwappablePss()I

    move-result p1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    int-to-long v0, p1

    monitor-exit p0

    return-wide v0

    :cond_3
    :try_start_1
    const-string v3, "TotalPrivateDirty"

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_5

    iget-object p1, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    invoke-virtual {p1}, Landroid/os/Debug$MemoryInfo;->getTotalPrivateDirty()I

    move-result p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    int-to-long v0, p1

    monitor-exit p0

    return-wide v0

    :cond_4
    :try_start_2
    const-string v3, "TotalPss"

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_5

    iget-object p1, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    invoke-virtual {p1}, Landroid/os/Debug$MemoryInfo;->getTotalPss()I

    move-result p1
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    int-to-long v0, p1

    monitor-exit p0

    return-wide v0

    :cond_5
    :goto_0
    :try_start_3
    iget-object v3, p0, Lcom/magicloader/runtime/DeviceMemory;->process:Landroid/os/Debug$MemoryInfo;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v4, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v3, p1}, Landroid/os/Debug$MemoryInfo;->getMemoryStat(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-nez p1, :cond_6

    goto :goto_1

    :cond_6
    invoke-static {p1}, Lcom/magicloader/runtime/SystemFiles;->parseLong(Ljava/lang/String;)J

    move-result-wide v1
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    :goto_1
    monitor-exit p0

    return-wide v1

    :catchall_0
    move-exception p1

    :try_start_4
    monitor-exit p0
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    throw p1
.end method

.method public declared-synchronized system()Landroid/app/ActivityManager$MemoryInfo;
    .locals 4

    monitor-enter p0

    :try_start_0
    invoke-static {}, Landroid/os/SystemClock;->uptimeMillis()J

    move-result-wide v0

    iget-wide v2, p0, Lcom/magicloader/runtime/DeviceMemory;->systemUntil:J

    cmp-long v2, v0, v2

    if-ltz v2, :cond_0

    iget-object v2, p0, Lcom/magicloader/runtime/DeviceMemory;->activities:Landroid/app/ActivityManager;

    iget-object v3, p0, Lcom/magicloader/runtime/DeviceMemory;->system:Landroid/app/ActivityManager$MemoryInfo;

    invoke-virtual {v2, v3}, Landroid/app/ActivityManager;->getMemoryInfo(Landroid/app/ActivityManager$MemoryInfo;)V

    const-wide/16 v2, 0x7d0

    add-long/2addr v0, v2

    iput-wide v0, p0, Lcom/magicloader/runtime/DeviceMemory;->systemUntil:J

    :cond_0
    iget-object v0, p0, Lcom/magicloader/runtime/DeviceMemory;->system:Landroid/app/ActivityManager$MemoryInfo;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    monitor-exit p0

    return-object v0

    :catchall_0
    move-exception v0

    :try_start_1
    monitor-exit p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    throw v0
.end method

.method public threshold()J
    .locals 2

    invoke-virtual {p0}, Lcom/magicloader/runtime/DeviceMemory;->system()Landroid/app/ActivityManager$MemoryInfo;

    move-result-object p0

    iget-wide v0, p0, Landroid/app/ActivityManager$MemoryInfo;->threshold:J

    return-wide v0
.end method

.method public total()J
    .locals 2

    invoke-virtual {p0}, Lcom/magicloader/runtime/DeviceMemory;->system()Landroid/app/ActivityManager$MemoryInfo;

    move-result-object p0

    iget-wide v0, p0, Landroid/app/ActivityManager$MemoryInfo;->totalMem:J

    return-wide v0
.end method

.method public declared-synchronized used()J
    .locals 4

    monitor-enter p0

    :try_start_0
    invoke-static {}, Landroid/os/SystemClock;->uptimeMillis()J

    move-result-wide v0

    iget-wide v2, p0, Lcom/magicloader/runtime/DeviceMemory;->heapUntil:J

    cmp-long v2, v0, v2

    if-ltz v2, :cond_0

    invoke-static {}, Landroid/os/Debug;->getNativeHeapAllocatedSize()J

    move-result-wide v2

    iput-wide v2, p0, Lcom/magicloader/runtime/DeviceMemory;->heap:J

    const-wide/16 v2, 0x2710

    add-long/2addr v0, v2

    iput-wide v0, p0, Lcom/magicloader/runtime/DeviceMemory;->heapUntil:J

    :cond_0
    iget-wide v0, p0, Lcom/magicloader/runtime/DeviceMemory;->heap:J
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    monitor-exit p0

    return-wide v0

    :catchall_0
    move-exception v0

    :try_start_1
    monitor-exit p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    throw v0
.end method
