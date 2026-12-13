.class public Lcom/microsoft/xbox/toolkit/ThreadManager;
.super Ljava/lang/Object;


# static fields
.field public static Handler:Landroid/os/Handler;

.field public static UIThread:Ljava/lang/Thread;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static UIThreadPost(Ljava/lang/Runnable;)V
    .locals 2

    const-wide/16 v0, 0x0

    invoke-static {p0, v0, v1}, Lcom/microsoft/xbox/toolkit/ThreadManager;->UIThreadPostDelayed(Ljava/lang/Runnable;J)V

    return-void
.end method

.method public static UIThreadPostDelayed(Ljava/lang/Runnable;J)V
    .locals 1

    sget-object v0, Lcom/microsoft/xbox/toolkit/ThreadManager;->Handler:Landroid/os/Handler;

    invoke-virtual {v0, p0, p1, p2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method

.method public static UIThreadSend(Ljava/lang/Runnable;)V
    .locals 3

    sget-object v0, Lcom/microsoft/xbox/toolkit/ThreadManager;->UIThread:Ljava/lang/Thread;

    invoke-static {}, Ljava/lang/Thread;->currentThread()Ljava/lang/Thread;

    move-result-object v1

    if-ne v0, v1, :cond_0

    invoke-interface {p0}, Ljava/lang/Runnable;->run()V

    return-void

    :cond_0
    new-instance v0, Lcom/microsoft/xbox/toolkit/Ready;

    invoke-direct {v0}, Lcom/microsoft/xbox/toolkit/Ready;-><init>()V

    sget-object v1, Lcom/microsoft/xbox/toolkit/ThreadManager;->Handler:Landroid/os/Handler;

    new-instance v2, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;

    invoke-direct {v2, p0, v0}, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;-><init>(Ljava/lang/Runnable;Lcom/microsoft/xbox/toolkit/Ready;)V

    invoke-virtual {v1, v2}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    invoke-virtual {v0}, Lcom/microsoft/xbox/toolkit/Ready;->waitForReady()V

    return-void
.end method

.method static synthetic lambda$UIThreadSend$0(Ljava/lang/Runnable;Lcom/microsoft/xbox/toolkit/Ready;)V
    .locals 0

    invoke-interface {p0}, Ljava/lang/Runnable;->run()V

    invoke-virtual {p1}, Lcom/microsoft/xbox/toolkit/Ready;->setReady()V

    return-void
.end method
