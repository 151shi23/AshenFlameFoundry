.class public Lcom/mojang/minecraftpe/store/NativeStoreListener;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/mojang/minecraftpe/store/StoreListener;


# instance fields
.field private final id:J


# direct methods
.method constructor <init>(J)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-wide p1, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    return-void
.end method


# virtual methods
.method public native onPurchaseCanceled(JLjava/lang/String;)V
.end method

.method public onPurchaseCanceled(Ljava/lang/String;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onPurchaseCanceled(JLjava/lang/String;)V

    return-void
.end method

.method public native onPurchaseFailed(JLjava/lang/String;)V
.end method

.method public onPurchaseFailed(Ljava/lang/String;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onPurchaseFailed(JLjava/lang/String;)V

    return-void
.end method

.method public native onPurchasePending(JLjava/lang/String;)V
.end method

.method public onPurchasePending(Ljava/lang/String;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onPurchasePending(JLjava/lang/String;)V

    return-void
.end method

.method public native onPurchasePlatformStoreFailed(JLjava/lang/String;Ljava/lang/String;)V
.end method

.method public onPurchasePlatformStoreFailed(Ljava/lang/String;Ljava/lang/String;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1, p2}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onPurchasePlatformStoreFailed(JLjava/lang/String;Ljava/lang/String;)V

    return-void
.end method

# 1.26.66 的 onPurchaseSuccessful 从 (J,String) 扩成 (J,String,String,String)：
# 第 3 个是平台回执/交易号，第 4 个是签名。签名对不上会让整个
# NativeStoreListener 的 RegisterNatives 失败，内购回调一条都回不来。
.method public native onPurchaseSuccessful(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
.end method

.method public onPurchaseSuccessful(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 6

    # invoke-virtual/range 的寄存器序列必须以 this 开头：{this, J(2), String, String, String}
    move-object v0, p0

    iget-wide v1, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    move-object v3, p1

    move-object v4, p2

    move-object v5, p3

    invoke-virtual/range {v0 .. v5}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onPurchaseSuccessful(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method public onQueryProductsFail()V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onQueryProductsFail(J)V

    return-void
.end method

.method public native onQueryProductsFail(J)V
.end method

.method public native onQueryProductsSuccess(J[Lcom/mojang/minecraftpe/store/Product;)V
.end method

.method public onQueryProductsSuccess([Lcom/mojang/minecraftpe/store/Product;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onQueryProductsSuccess(J[Lcom/mojang/minecraftpe/store/Product;)V

    return-void
.end method

.method public onQueryPurchasesFail()V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onQueryPurchasesFail(J)V

    return-void
.end method

.method public native onQueryPurchasesFail(J)V
.end method

.method public native onQueryPurchasesSuccess(J[Lcom/mojang/minecraftpe/store/Purchase;)V
.end method

.method public onQueryPurchasesSuccess([Lcom/mojang/minecraftpe/store/Purchase;)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onQueryPurchasesSuccess(J[Lcom/mojang/minecraftpe/store/Purchase;)V

    return-void
.end method

.method public native onStoreInitialized(JZ)V
.end method

.method public onStoreInitialized(Z)V
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/store/NativeStoreListener;->id:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/mojang/minecraftpe/store/NativeStoreListener;->onStoreInitialized(JZ)V

    return-void
.end method
