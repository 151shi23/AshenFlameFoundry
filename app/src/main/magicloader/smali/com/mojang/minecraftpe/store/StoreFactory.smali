.class public Lcom/mojang/minecraftpe/store/StoreFactory;
.super Ljava/lang/Object;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static createAmazonAppStore(Lcom/mojang/minecraftpe/store/StoreListener;)Lcom/mojang/minecraftpe/store/Store;
    .locals 1

    new-instance v0, Lcom/mojang/minecraftpe/store/StubStore;

    invoke-direct {v0, p0}, Lcom/mojang/minecraftpe/store/StubStore;-><init>(Lcom/mojang/minecraftpe/store/StoreListener;)V

    return-object v0
.end method

.method public static createAmazonAppStore(Lcom/mojang/minecraftpe/store/StoreListener;Z)Lcom/mojang/minecraftpe/store/Store;
    .locals 0

    new-instance p1, Lcom/mojang/minecraftpe/store/StubStore;

    invoke-direct {p1, p0}, Lcom/mojang/minecraftpe/store/StubStore;-><init>(Lcom/mojang/minecraftpe/store/StoreListener;)V

    return-object p1
.end method

.method public static createGooglePlayStore(Ljava/lang/String;Lcom/mojang/minecraftpe/store/StoreListener;)Lcom/mojang/minecraftpe/store/Store;
    .locals 0

    new-instance p0, Lcom/mojang/minecraftpe/store/StubStore;

    invoke-direct {p0, p1}, Lcom/mojang/minecraftpe/store/StubStore;-><init>(Lcom/mojang/minecraftpe/store/StoreListener;)V

    return-object p0
.end method

.method public static createSamsungAppStore(Lcom/mojang/minecraftpe/store/StoreListener;)Lcom/mojang/minecraftpe/store/Store;
    .locals 1

    new-instance v0, Lcom/mojang/minecraftpe/store/StubStore;

    invoke-direct {v0, p0}, Lcom/mojang/minecraftpe/store/StubStore;-><init>(Lcom/mojang/minecraftpe/store/StoreListener;)V

    return-object v0
.end method
