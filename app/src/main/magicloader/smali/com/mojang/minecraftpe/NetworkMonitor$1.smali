.class Lcom/mojang/minecraftpe/NetworkMonitor$1;
.super Landroid/net/ConnectivityManager$NetworkCallback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/mojang/minecraftpe/NetworkMonitor;->registerCallback(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;[I)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

.field final synthetic val$type:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;


# direct methods
.method constructor <init>(Lcom/mojang/minecraftpe/NetworkMonitor;Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010
        }
        names = {
            null,
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    iput-object p2, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->val$type:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    invoke-direct {p0}, Landroid/net/ConnectivityManager$NetworkCallback;-><init>()V

    return-void
.end method


# virtual methods
.method public onAvailable(Landroid/net/Network;)V
    .locals 1

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    invoke-static {v0}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$fgetknownNetworks(Lcom/mojang/minecraftpe/NetworkMonitor;)Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p1}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    invoke-static {v0}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$fgetknownNetworks(Lcom/mojang/minecraftpe/NetworkMonitor;)Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p1}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    iget-object p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    iget-object p0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->val$type:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const/4 v0, 0x1

    invoke-static {p1, p0, v0}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$msetHasNetworkType(Lcom/mojang/minecraftpe/NetworkMonitor;Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;Z)V

    :cond_0
    return-void
.end method

.method public onLost(Landroid/net/Network;)V
    .locals 3

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    invoke-static {v0}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$fgetknownNetworks(Lcom/mojang/minecraftpe/NetworkMonitor;)Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0, p1}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    iget-object v1, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->val$type:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const/4 v2, 0x0

    invoke-static {v0, v1, v2}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$msetHasNetworkType(Lcom/mojang/minecraftpe/NetworkMonitor;Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;Z)V

    iget-object p0, p0, Lcom/mojang/minecraftpe/NetworkMonitor$1;->this$0:Lcom/mojang/minecraftpe/NetworkMonitor;

    invoke-static {p0}, Lcom/mojang/minecraftpe/NetworkMonitor;->-$$Nest$fgetknownNetworks(Lcom/mojang/minecraftpe/NetworkMonitor;)Ljava/util/Set;

    move-result-object p0

    invoke-interface {p0, p1}, Ljava/util/Set;->remove(Ljava/lang/Object;)Z

    :cond_0
    return-void
.end method
