.class Lcom/xbox/httpclient/NetworkObserver$1;
.super Landroid/net/ConnectivityManager$NetworkCallback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/xbox/httpclient/NetworkObserver;->Initialize(Landroid/content/Context;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$connectivity:Landroid/net/ConnectivityManager;


# direct methods
.method constructor <init>(Landroid/net/ConnectivityManager;)V
    .locals 0

    iput-object p1, p0, Lcom/xbox/httpclient/NetworkObserver$1;->val$connectivity:Landroid/net/ConnectivityManager;

    invoke-direct {p0}, Landroid/net/ConnectivityManager$NetworkCallback;-><init>()V

    return-void
.end method


# virtual methods
.method public onAvailable(Landroid/net/Network;)V
    .locals 1

    iget-object p0, p0, Lcom/xbox/httpclient/NetworkObserver$1;->val$connectivity:Landroid/net/ConnectivityManager;

    const-string v0, "available"

    invoke-static {p0, p1, v0}, Lcom/xbox/httpclient/NetworkObserver;->-$$Nest$smreport(Landroid/net/ConnectivityManager;Landroid/net/Network;Ljava/lang/String;)V

    return-void
.end method

.method public onLost(Landroid/net/Network;)V
    .locals 1

    iget-object p0, p0, Lcom/xbox/httpclient/NetworkObserver$1;->val$connectivity:Landroid/net/ConnectivityManager;

    const-string v0, "lost"

    invoke-static {p0, p1, v0}, Lcom/xbox/httpclient/NetworkObserver;->-$$Nest$smreport(Landroid/net/ConnectivityManager;Landroid/net/Network;Ljava/lang/String;)V

    return-void
.end method
