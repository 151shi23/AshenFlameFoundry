.class public final Lcom/magicloader/runtime/GameRuntime;
.super Ljava/lang/Object;


# static fields
.field public static final DEFAULT_GAME_PACKAGE:Ljava/lang/String; = "com.mojang.minecraftpe"

.field private static appContext:Landroid/content/Context; = null

.field private static gamePackage:Ljava/lang/String; = "com.mojang.minecraftpe"

.field private static licenseVerified:Z


# direct methods
.method static constructor <clinit>()V
    .locals 0

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static appContext()Landroid/content/Context;
    .locals 1

    sget-object v0, Lcom/magicloader/runtime/GameRuntime;->appContext:Landroid/content/Context;

    return-object v0
.end method

.method public static configure(Landroid/content/Context;Ljava/lang/String;Z)V
    .locals 0

    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    sput-object p0, Lcom/magicloader/runtime/GameRuntime;->appContext:Landroid/content/Context;

    sput-object p1, Lcom/magicloader/runtime/GameRuntime;->gamePackage:Ljava/lang/String;

    sput-boolean p2, Lcom/magicloader/runtime/GameRuntime;->licenseVerified:Z

    return-void
.end method

.method public static gameContext(Landroid/content/Context;)Landroid/content/Context;
    .locals 3

    :try_start_0
    sget-object v0, Lcom/magicloader/runtime/GameRuntime;->gamePackage:Ljava/lang/String;

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->createPackageContext(Ljava/lang/String;I)Landroid/content/Context;

    move-result-object p0
    :try_end_0
    .catch Landroid/content/pm/PackageManager$NameNotFoundException; {:try_start_0 .. :try_end_0} :catch_0

    return-object p0

    :catch_0
    move-exception p0

    new-instance v0, Ljava/lang/IllegalStateException;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u672a\u5b89\u88c5 Minecraft\uff1a"

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    sget-object v2, Lcom/magicloader/runtime/GameRuntime;->gamePackage:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-direct {v0, v1, p0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;Ljava/lang/Throwable;)V

    throw v0
.end method

.method public static gamePackage()Ljava/lang/String;
    .locals 1

    sget-object v0, Lcom/magicloader/runtime/GameRuntime;->gamePackage:Ljava/lang/String;

    return-object v0
.end method

.method public static installSecurityProvider()V
    .locals 4

    const-string v0, "MagicHost"

    :try_start_0
    invoke-static {}, Lorg/conscrypt/Conscrypt;->newProvider()Ljava/security/Provider;

    move-result-object v1

    const/4 v2, 0x1

    invoke-static {v1, v2}, Ljava/security/Security;->insertProviderAt(Ljava/security/Provider;I)I

    const-string v1, "Conscrypt TLS \u63d0\u4f9b\u7a0b\u5e8f\u5df2\u5b89\u88c5"

    invoke-static {v0, v1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    return-void

    :catchall_0
    move-exception v1

    new-instance v2, Ljava/lang/StringBuilder;

    const-string v3, "Conscrypt \u5b89\u88c5\u5931\u8d25\uff1a"

    invoke-direct {v2, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v2, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    return-void
.end method

.method public static licenseVerified()Z
    .locals 1

    sget-boolean v0, Lcom/magicloader/runtime/GameRuntime;->licenseVerified:Z

    return v0
.end method
