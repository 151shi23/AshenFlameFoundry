.class final Lcom/magicloader/app/injected/LiveStats;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/LiveStats$Listener;
    }
.end annotation


# static fields
.field private static final INTERVAL_MS:J = 0xfaL


# instance fields
.field private final handler:Landroid/os/Handler;

.field private latest:[F

.field private final listeners:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/LiveStats$Listener;",
            ">;"
        }
    .end annotation
.end field

.field private running:Z

.field private final tick:Ljava/lang/Runnable;


# direct methods
.method static bridge synthetic -$$Nest$fgethandler(Lcom/magicloader/app/injected/LiveStats;)Landroid/os/Handler;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/LiveStats;->handler:Landroid/os/Handler;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetlisteners(Lcom/magicloader/app/injected/LiveStats;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/LiveStats;->listeners:Ljava/util/List;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetrunning(Lcom/magicloader/app/injected/LiveStats;)Z
    .locals 0

    iget-boolean p0, p0, Lcom/magicloader/app/injected/LiveStats;->running:Z

    return p0
.end method

.method static bridge synthetic -$$Nest$fputlatest(Lcom/magicloader/app/injected/LiveStats;[F)V
    .locals 0

    iput-object p1, p0, Lcom/magicloader/app/injected/LiveStats;->latest:[F

    return-void
.end method

.method constructor <init>()V
    .locals 2

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lcom/magicloader/app/injected/LiveStats;->listeners:Ljava/util/List;

    new-instance v0, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v1

    invoke-direct {v0, v1}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/LiveStats;->handler:Landroid/os/Handler;

    const/4 v0, 0x4

    new-array v0, v0, [F

    iput-object v0, p0, Lcom/magicloader/app/injected/LiveStats;->latest:[F

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/magicloader/app/injected/LiveStats;->running:Z

    new-instance v0, Lcom/magicloader/app/injected/LiveStats$1;

    invoke-direct {v0, p0}, Lcom/magicloader/app/injected/LiveStats$1;-><init>(Lcom/magicloader/app/injected/LiveStats;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/LiveStats;->tick:Ljava/lang/Runnable;

    return-void
.end method


# virtual methods
.method add(Lcom/magicloader/app/injected/LiveStats$Listener;)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/LiveStats;->listeners:Ljava/util/List;

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    iget-boolean p1, p0, Lcom/magicloader/app/injected/LiveStats;->running:Z

    if-nez p1, :cond_0

    const/4 p1, 0x1

    iput-boolean p1, p0, Lcom/magicloader/app/injected/LiveStats;->running:Z

    iget-object p1, p0, Lcom/magicloader/app/injected/LiveStats;->handler:Landroid/os/Handler;

    iget-object p0, p0, Lcom/magicloader/app/injected/LiveStats;->tick:Ljava/lang/Runnable;

    invoke-virtual {p1, p0}, Landroid/os/Handler;->post(Ljava/lang/Runnable;)Z

    :cond_0
    return-void
.end method

.method fps()F
    .locals 2

    invoke-virtual {p0}, Lcom/magicloader/app/injected/LiveStats;->frameMs()F

    move-result v0

    const/4 v1, 0x0

    cmpl-float v0, v0, v1

    if-lez v0, :cond_0

    const/high16 v0, 0x447a0000    # 1000.0f

    invoke-virtual {p0}, Lcom/magicloader/app/injected/LiveStats;->frameMs()F

    move-result p0

    div-float/2addr v0, p0

    return v0

    :cond_0
    return v1
.end method

.method frameMs()F
    .locals 1

    iget-object p0, p0, Lcom/magicloader/app/injected/LiveStats;->latest:[F

    const/4 v0, 0x0

    aget p0, p0, v0

    return p0
.end method
