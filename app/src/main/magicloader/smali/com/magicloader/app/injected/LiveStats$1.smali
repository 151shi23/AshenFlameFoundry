.class Lcom/magicloader/app/injected/LiveStats$1;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/magicloader/app/injected/LiveStats;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/app/injected/LiveStats;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/LiveStats;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 3

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->liveNumbers()[F

    move-result-object v0

    if-eqz v0, :cond_0

    array-length v1, v0

    const/4 v2, 0x4

    if-lt v1, v2, :cond_0

    iget-object v1, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-static {v1, v0}, Lcom/magicloader/app/injected/LiveStats;->-$$Nest$fputlatest(Lcom/magicloader/app/injected/LiveStats;[F)V

    :cond_0
    iget-object v0, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-static {v0}, Lcom/magicloader/app/injected/LiveStats;->-$$Nest$fgetlisteners(Lcom/magicloader/app/injected/LiveStats;)Ljava/util/List;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/magicloader/app/injected/LiveStats$Listener;

    iget-object v2, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-interface {v1, v2}, Lcom/magicloader/app/injected/LiveStats$Listener;->onStats(Lcom/magicloader/app/injected/LiveStats;)V

    goto :goto_0

    :cond_1
    iget-object v0, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-static {v0}, Lcom/magicloader/app/injected/LiveStats;->-$$Nest$fgetrunning(Lcom/magicloader/app/injected/LiveStats;)Z

    move-result v0

    if-eqz v0, :cond_2

    iget-object v0, p0, Lcom/magicloader/app/injected/LiveStats$1;->this$0:Lcom/magicloader/app/injected/LiveStats;

    invoke-static {v0}, Lcom/magicloader/app/injected/LiveStats;->-$$Nest$fgethandler(Lcom/magicloader/app/injected/LiveStats;)Landroid/os/Handler;

    move-result-object v0

    const-wide/16 v1, 0xfa

    invoke-virtual {v0, p0, v1, v2}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    :cond_2
    return-void
.end method
