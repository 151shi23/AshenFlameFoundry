.class public Lcom/microsoft/xal/logging/XalLogger;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/AutoCloseable;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/xal/logging/XalLogger$LogLevel;
    }
.end annotation


# static fields
.field private static final MAX_PENDING:I = 0x32

.field private static final TAG:Ljava/lang/String; = "XALJAVA"


# instance fields
.field private final area:Ljava/lang/String;

.field private leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field private final pending:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/microsoft/xal/logging/LogEntry;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method public constructor <init>(Ljava/lang/String;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    iput-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    iput-object p1, p0, Lcom/microsoft/xal/logging/XalLogger;->area:Ljava/lang/String;

    return-void
.end method

.method private static native nativeLogBatch(I[Lcom/microsoft/xal/logging/LogEntry;)V
.end method


# virtual methods
.method public Error(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Error:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    return-void
.end method

.method public declared-synchronized Flush()V
    .locals 3

    monitor-enter p0

    :try_start_0
    iget-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->isEmpty()Z

    move-result v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    if-eqz v0, :cond_0

    monitor-exit p0

    return-void

    :cond_0
    :try_start_1
    iget-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {v0}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->ToInt()I

    move-result v0

    iget-object v1, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    const/4 v2, 0x0

    new-array v2, v2, [Lcom/microsoft/xal/logging/LogEntry;

    invoke-interface {v1, v2}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object v1

    check-cast v1, [Lcom/microsoft/xal/logging/LogEntry;

    invoke-static {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->nativeLogBatch(I[Lcom/microsoft/xal/logging/LogEntry;)V
    :try_end_1
    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_1 .. :try_end_1} :catch_0
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catch_0
    :try_start_2
    iget-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->clear()V

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    iput-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    monitor-exit p0

    return-void

    :catchall_0
    move-exception v0

    :try_start_3
    monitor-exit p0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    throw v0
.end method

.method public Important(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Important:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    return-void
.end method

.method public Information(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Information:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    return-void
.end method

.method public declared-synchronized Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V
    .locals 2

    # XAL 的所有日志都经过这里（包括 native 侧通过 Java wrapper 报的错误）。
    # 旁路写到 files/xal_java.log，让自检页能直接看到「无法连接 Microsoft 服务器」
    # 之前 XAL 到底报了什么，而不是只拿到一句被归一过的 UI 文案。
    invoke-static {p2}, Lcom/mineways/magicloader/XalHttpLog;->xalLog(Ljava/lang/String;)V

    const-string v0, "["

    monitor-enter p0

    :try_start_0
    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->ToChar()C

    move-result v0

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "]["

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    iget-object v1, p0, Lcom/microsoft/xal/logging/XalLogger;->area:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "] "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Error:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    if-ne p1, v0, :cond_0

    const/4 v0, 0x6

    goto :goto_0

    :cond_0
    const/4 v0, 0x4

    :goto_0
    const-string v1, "XALJAVA"

    invoke-static {v0, v1, p2}, Landroid/util/Log;->println(ILjava/lang/String;Ljava/lang/String;)I

    iget-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    new-instance v1, Lcom/microsoft/xal/logging/LogEntry;

    invoke-direct {v1, p1, p2}, Lcom/microsoft/xal/logging/LogEntry;-><init>(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    invoke-virtual {p1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->ToInt()I

    move-result p2

    iget-object v0, p0, Lcom/microsoft/xal/logging/XalLogger;->leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {v0}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->ToInt()I

    move-result v0

    if-ge p2, v0, :cond_1

    iput-object p1, p0, Lcom/microsoft/xal/logging/XalLogger;->leastVerbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    :cond_1
    iget-object p1, p0, Lcom/microsoft/xal/logging/XalLogger;->pending:Ljava/util/List;

    invoke-interface {p1}, Ljava/util/List;->size()I

    move-result p1

    const/16 p2, 0x32

    if-lt p1, p2, :cond_2

    invoke-virtual {p0}, Lcom/microsoft/xal/logging/XalLogger;->Flush()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_2
    monitor-exit p0

    return-void

    :catchall_0
    move-exception p1

    :try_start_1
    monitor-exit p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    throw p1
.end method

.method public Verbose(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    return-void
.end method

.method public Warning(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Warning:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Log(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V

    return-void
.end method

.method public close()V
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xal/logging/XalLogger;->Flush()V

    return-void
.end method
