.class public Lcom/mojang/minecraftpe/store/StubStore;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/mojang/minecraftpe/store/Store;


# instance fields
.field private final listener:Lcom/mojang/minecraftpe/store/StoreListener;

.field private products:[Lcom/mojang/minecraftpe/store/Product;


# direct methods
.method constructor <init>(Lcom/mojang/minecraftpe/store/StoreListener;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/mojang/minecraftpe/store/StubStore;->listener:Lcom/mojang/minecraftpe/store/StoreListener;

    const/4 p0, 0x1

    invoke-interface {p1, p0}, Lcom/mojang/minecraftpe/store/StoreListener;->onStoreInitialized(Z)V

    return-void
.end method


# virtual methods
.method public acknowledgePurchase(Ljava/lang/String;Ljava/lang/String;)V
    .locals 1

    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "acknowledgePurchase: "

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string p1, " "

    invoke-virtual {p0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    const-string p1, "StubStore"

    invoke-static {p1, p0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    return-void
.end method

.method public destructor()V
    .locals 0

    return-void
.end method

.method public getExtraLicenseData()Lcom/mojang/minecraftpe/store/ExtraLicenseResponseData;
    .locals 0

    new-instance p0, Lcom/mojang/minecraftpe/store/ExtraLicenseResponseData;

    invoke-direct {p0}, Lcom/mojang/minecraftpe/store/ExtraLicenseResponseData;-><init>()V

    return-object p0
.end method

.method public getProductSkuPrefix()Ljava/lang/String;
    .locals 0

    const-string p0, ""

    return-object p0
.end method

.method public getRealmsSkuPrefix()Ljava/lang/String;
    .locals 0

    const-string p0, ""

    return-object p0
.end method

.method public getStoreId()Ljava/lang/String;
    .locals 0

    const-string p0, "android.googleplay"

    return-object p0
.end method

.method public hasVerifiedLicense()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public purchase(Ljava/lang/String;ZLjava/lang/String;)V
    .locals 2

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "purchase: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, " "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p2}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, p3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    const-string p3, "StubStore"

    invoke-static {p3, p2}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    iget-object p0, p0, Lcom/mojang/minecraftpe/store/StubStore;->listener:Lcom/mojang/minecraftpe/store/StoreListener;

    invoke-interface {p0, p1}, Lcom/mojang/minecraftpe/store/StoreListener;->onPurchaseFailed(Ljava/lang/String;)V

    return-void
.end method

.method public queryProducts([Ljava/lang/String;)V
    .locals 4

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "queryProducts: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    array-length v1, p1

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    const-string v1, "StubStore"

    invoke-static {v1, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    array-length v0, p1

    new-array v0, v0, [Lcom/mojang/minecraftpe/store/Product;

    const/4 v1, 0x0

    :goto_0
    array-length v2, p1

    if-ge v1, v2, :cond_0

    new-instance v2, Lcom/mojang/minecraftpe/store/Product;

    invoke-direct {v2}, Lcom/mojang/minecraftpe/store/Product;-><init>()V

    aput-object v2, v0, v1

    aget-object v3, p1, v1

    iput-object v3, v2, Lcom/mojang/minecraftpe/store/Product;->mId:Ljava/lang/String;

    aget-object v2, v0, v1

    const-string v3, "Use original app"

    iput-object v3, v2, Lcom/mojang/minecraftpe/store/Product;->mPrice:Ljava/lang/String;

    aget-object v2, v0, v1

    iput-object v3, v2, Lcom/mojang/minecraftpe/store/Product;->mUnformattedPrice:Ljava/lang/String;

    aget-object v2, v0, v1

    const-string v3, "YEN"

    iput-object v3, v2, Lcom/mojang/minecraftpe/store/Product;->mCurrencyCode:Ljava/lang/String;

    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_0
    iput-object v0, p0, Lcom/mojang/minecraftpe/store/StubStore;->products:[Lcom/mojang/minecraftpe/store/Product;

    iget-object p0, p0, Lcom/mojang/minecraftpe/store/StubStore;->listener:Lcom/mojang/minecraftpe/store/StoreListener;

    invoke-interface {p0, v0}, Lcom/mojang/minecraftpe/store/StoreListener;->onQueryProductsSuccess([Lcom/mojang/minecraftpe/store/Product;)V

    return-void
.end method

.method public queryPurchases()V
    .locals 2

    const-string v0, "StubStore"

    const-string v1, "queryPurchases"

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    iget-object p0, p0, Lcom/mojang/minecraftpe/store/StubStore;->listener:Lcom/mojang/minecraftpe/store/StoreListener;

    const/4 v0, 0x0

    new-array v0, v0, [Lcom/mojang/minecraftpe/store/Purchase;

    invoke-interface {p0, v0}, Lcom/mojang/minecraftpe/store/StoreListener;->onQueryPurchasesSuccess([Lcom/mojang/minecraftpe/store/Purchase;)V

    return-void
.end method

.method public receivedLicenseResponse()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method
