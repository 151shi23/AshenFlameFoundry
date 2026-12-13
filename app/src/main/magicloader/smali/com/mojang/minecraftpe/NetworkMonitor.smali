.class public Lcom/mojang/minecraftpe/NetworkMonitor;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;
    }
.end annotation


# static fields
.field private static final TRANSPORT_TYPE_CABLE:[I

.field private static final TRANSPORT_TYPE_OTHER:[I

.field private static final TRANSPORT_TYPE_WIFI:[I


# instance fields
.field private cableAvailable:I

.field private final callbacks:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Landroid/net/ConnectivityManager$NetworkCallback;",
            ">;"
        }
    .end annotation
.end field

.field private final context:Landroid/content/Context;

.field private final knownNetworks:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Landroid/net/Network;",
            ">;"
        }
    .end annotation
.end field

.field private otherAvailable:I

.field private wifiAvailable:I


# direct methods
.method static bridge synthetic -$$Nest$fgetknownNetworks(Lcom/mojang/minecraftpe/NetworkMonitor;)Ljava/util/Set;
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->knownNetworks:Ljava/util/Set;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$msetHasNetworkType(Lcom/mojang/minecraftpe/NetworkMonitor;Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;Z)V
    .locals 0

    invoke-direct {p0, p1, p2}, Lcom/mojang/minecraftpe/NetworkMonitor;->setHasNetworkType(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;Z)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 2

    const/4 v0, 0x3

    filled-new-array {v0}, [I

    move-result-object v0

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_CABLE:[I

    const/4 v0, 0x1

    filled-new-array {v0}, [I

    move-result-object v0

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_WIFI:[I

    const/4 v0, 0x0

    const/4 v1, 0x2

    filled-new-array {v0, v1}, [I

    move-result-object v0

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_OTHER:[I

    return-void
.end method

.method public constructor <init>(Landroid/content/Context;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->callbacks:Ljava/util/List;

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->knownNetworks:Ljava/util/Set;

    iput-object p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->context:Landroid/content/Context;

    invoke-direct {p0}, Lcom/mojang/minecraftpe/NetworkMonitor;->registerCallbacks()V

    return-void
.end method

.method private native nativeUpdateNetworkStatus(ZZZ)V
.end method

.method private registerCallback(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;[I)V
    .locals 5

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->context:Landroid/content/Context;

    const-string v1, "connectivity"

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    new-instance v1, Lcom/mojang/minecraftpe/NetworkMonitor$1;

    invoke-direct {v1, p0, p1}, Lcom/mojang/minecraftpe/NetworkMonitor$1;-><init>(Lcom/mojang/minecraftpe/NetworkMonitor;Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;)V

    iget-object p0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->callbacks:Ljava/util/List;

    invoke-interface {p0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    array-length p0, p2

    const/4 p1, 0x0

    :goto_0
    if-ge p1, p0, :cond_0

    aget v2, p2, p1

    new-instance v3, Landroid/net/NetworkRequest$Builder;

    invoke-direct {v3}, Landroid/net/NetworkRequest$Builder;-><init>()V

    const/16 v4, 0xc

    invoke-virtual {v3, v4}, Landroid/net/NetworkRequest$Builder;->addCapability(I)Landroid/net/NetworkRequest$Builder;

    move-result-object v3

    const/16 v4, 0x10

    invoke-virtual {v3, v4}, Landroid/net/NetworkRequest$Builder;->addCapability(I)Landroid/net/NetworkRequest$Builder;

    invoke-virtual {v3, v2}, Landroid/net/NetworkRequest$Builder;->addTransportType(I)Landroid/net/NetworkRequest$Builder;

    invoke-virtual {v3}, Landroid/net/NetworkRequest$Builder;->build()Landroid/net/NetworkRequest;

    move-result-object v2

    invoke-virtual {v0, v2, v1}, Landroid/net/ConnectivityManager;->registerNetworkCallback(Landroid/net/NetworkRequest;Landroid/net/ConnectivityManager$NetworkCallback;)V

    add-int/lit8 p1, p1, 0x1

    goto :goto_0

    :cond_0
    return-void
.end method

.method private registerCallbacks()V
    .locals 2

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->context:Landroid/content/Context;

    const-string v1, "connectivity"

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Cable:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    sget-object v1, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_CABLE:[I

    invoke-direct {p0, v0, v1}, Lcom/mojang/minecraftpe/NetworkMonitor;->registerCallback(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;[I)V

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Wifi:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    sget-object v1, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_WIFI:[I

    invoke-direct {p0, v0, v1}, Lcom/mojang/minecraftpe/NetworkMonitor;->registerCallback(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;[I)V

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Other:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    sget-object v1, Lcom/mojang/minecraftpe/NetworkMonitor;->TRANSPORT_TYPE_OTHER:[I

    invoke-direct {p0, v0, v1}, Lcom/mojang/minecraftpe/NetworkMonitor;->registerCallback(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;[I)V

    return-void
.end method

.method private setHasNetworkType(Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;Z)V
    .locals 4

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Cable:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const/4 v1, -0x1

    const/4 v2, 0x1

    if-ne p1, v0, :cond_1

    iget v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->cableAvailable:I

    if-eqz p2, :cond_0

    move v3, v2

    goto :goto_0

    :cond_0
    move v3, v1

    :goto_0
    add-int/2addr v0, v3

    iput v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->cableAvailable:I

    :cond_1
    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Wifi:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    if-ne p1, v0, :cond_3

    iget v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->wifiAvailable:I

    if-eqz p2, :cond_2

    move v3, v2

    goto :goto_1

    :cond_2
    move v3, v1

    :goto_1
    add-int/2addr v0, v3

    iput v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->wifiAvailable:I

    :cond_3
    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Other:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    if-ne p1, v0, :cond_5

    iget p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->otherAvailable:I

    if-eqz p2, :cond_4

    move v1, v2

    :cond_4
    add-int/2addr p1, v1

    iput p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->otherAvailable:I

    :cond_5
    iget p1, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->cableAvailable:I

    const/4 p2, 0x0

    if-lez p1, :cond_6

    move p1, v2

    goto :goto_2

    :cond_6
    move p1, p2

    :goto_2
    iget v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->wifiAvailable:I

    if-lez v0, :cond_7

    move v0, v2

    goto :goto_3

    :cond_7
    move v0, p2

    :goto_3
    iget v1, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->otherAvailable:I

    if-lez v1, :cond_8

    goto :goto_4

    :cond_8
    move v2, p2

    :goto_4
    invoke-direct {p0, p1, v0, v2}, Lcom/mojang/minecraftpe/NetworkMonitor;->nativeUpdateNetworkStatus(ZZZ)V

    return-void
.end method

.method private unregisterCallbacks()V
    .locals 2

    iget-object v0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->context:Landroid/content/Context;

    const-string v1, "connectivity"

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/String;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/net/ConnectivityManager;

    iget-object p0, p0, Lcom/mojang/minecraftpe/NetworkMonitor;->callbacks:Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/net/ConnectivityManager$NetworkCallback;

    invoke-virtual {v0, v1}, Landroid/net/ConnectivityManager;->unregisterNetworkCallback(Landroid/net/ConnectivityManager$NetworkCallback;)V

    goto :goto_0

    :cond_0
    return-void
.end method


# virtual methods
.method public finish()V
    .locals 0

    invoke-direct {p0}, Lcom/mojang/minecraftpe/NetworkMonitor;->unregisterCallbacks()V

    return-void
.end method
