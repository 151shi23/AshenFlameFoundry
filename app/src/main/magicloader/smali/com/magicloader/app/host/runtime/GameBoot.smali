.class public final Lcom/magicloader/app/host/runtime/GameBoot;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nGameBoot.kt\nKotlin\n*S Kotlin\n*F\n+ 1 GameBoot.kt\ncom/magicloader/app/host/runtime/GameBoot\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,74:1\n1#2:75\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0008\u0003\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000e\n\u0002\u0008\u0004\n\u0002\u0018\u0002\n\u0002\u0008\u0002\u0008\u00c6\u0002\u0018\u00002\u00020\u0001B\t\u0008\u0002\u00a2\u0006\u0004\u0008\u0002\u0010\u0003J$\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u00072\u0012\u0010\u0008\u001a\u000e\u0012\u0004\u0012\u00020\n\u0012\u0004\u0012\u00020\u00050\tH\u0007J\u0010\u0010\r\u001a\u00020\u00052\u0006\u0010\u000e\u001a\u00020\u000fH\u0002J\u0010\u0010\u0010\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007H\u0007R\u000e\u0010\u000b\u001a\u00020\nX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000c\u001a\u00020\nX\u0082T\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u0011"
    }
    d2 = {
        "Lcom/magicloader/app/host/runtime/GameBoot;",
        "",
        "<init>",
        "()V",
        "prepare",
        "",
        "context",
        "Landroid/content/Context;",
        "progress",
        "Lkotlin/Function1;",
        "",
        "PREGEN_PACK_ID",
        "PREGEN_FOLDER",
        "removePregenPack",
        "game",
        "Ljava/io/File;",
        "prepareBlocking",
        "app_release"
    }
    k = 0x1
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# static fields
.field public static final INSTANCE:Lcom/magicloader/app/host/runtime/GameBoot;

.field private static final PREGEN_FOLDER:Ljava/lang/String; = "MagicLoaderPregen"

.field private static final PREGEN_PACK_ID:Ljava/lang/String; = "0a1a93e4-d777-4483-a9be-355849b5aedb"


# direct methods
.method public static synthetic $r8$lambda$R8qxlDXsc3l2jeuX6hbZjDUQ-tA(Ljava/lang/String;)Lkotlin/Unit;
    .locals 0

    invoke-static {p0}, Lcom/magicloader/app/host/runtime/GameBoot;->prepareBlocking$lambda$5(Ljava/lang/String;)Lkotlin/Unit;

    move-result-object p0

    return-object p0
.end method

.method public static synthetic $r8$lambda$phMJnUSDNE1oaCR8Amcd4RFLhw0(Ljava/io/File;)Z
    .locals 0

    invoke-virtual {p0}, Ljava/io/File;->isDirectory()Z

    move-result p0

    return p0
.end method

.method static constructor <clinit>()V
    .locals 1

    new-instance v0, Lcom/magicloader/app/host/runtime/GameBoot;

    invoke-direct {v0}, Lcom/magicloader/app/host/runtime/GameBoot;-><init>()V

    sput-object v0, Lcom/magicloader/app/host/runtime/GameBoot;->INSTANCE:Lcom/magicloader/app/host/runtime/GameBoot;

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static final prepare(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)V
    .locals 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Lkotlin/jvm/functions/Function1<",
            "-",
            "Ljava/lang/String;",
            "Lkotlin/Unit;",
            ">;)V"
        }
    .end annotation

    .annotation runtime Lkotlin/jvm/JvmStatic;
    .end annotation

    const-string v0, "magic"

    const-string v1, "context"

    invoke-static {p0, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v1, "progress"

    invoke-static {p1, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    # 破解状态检测：只做记录供自检页展示，绝不阻断启动。
    # 曾经的守卫在这里静默 return，一旦误判（例如把原版游戏自带的 XAL 类
    # 当成破解标记）就会导致库没加载、游戏被踢回启动器 —— 已移除该分支。
    invoke-static {p0}, Lcom/mineways/magicloader/GameCrackGuard;->gameAlreadyCracked(Landroid/content/Context;)Z

    move-result v1

    invoke-static {}, Lcom/magicloader/runtime/GameRuntime;->installSecurityProvider()V

    sget-object v1, Lcom/magicloader/app/host/HostTrust;->Companion:Lcom/magicloader/app/host/HostTrust$Companion;

    invoke-virtual {v1, p0}, Lcom/magicloader/app/host/HostTrust$Companion;->current(Landroid/content/Context;)Lcom/magicloader/app/host/HostTrust;

    move-result-object v1

    invoke-virtual {v1}, Lcom/magicloader/app/host/HostTrust;->getAllowsUnofficial()Z

    move-result v1

    invoke-static {p0}, Lcom/magicloader/app/host/InstalledGameKt;->readInstalledGame(Landroid/content/Context;)Lcom/magicloader/app/host/InstallSnapshot;

    move-result-object v2

    invoke-static {v2, v1}, Lcom/magicloader/app/host/HostDecisionKt;->decideHost(Lcom/magicloader/app/host/InstallSnapshot;Z)Lcom/magicloader/app/host/HostDecision;

    move-result-object v1

    instance-of v2, v1, Lcom/magicloader/app/host/HostDecision$Ready;

    if-eqz v2, :cond_1

    sget-object v2, Lcom/magicloader/app/host/GameSettings;->INSTANCE:Lcom/magicloader/app/host/GameSettings;

    invoke-virtual {v2, p0}, Lcom/magicloader/app/host/GameSettings;->apply(Landroid/content/Context;)V

    :try_start_0
    sget-object v2, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    new-instance v2, Lcom/magicloader/app/pack/ResourcePacks;

    invoke-direct {v2, p0}, Lcom/magicloader/app/pack/ResourcePacks;-><init>(Landroid/content/Context;)V

    new-instance v3, Ljava/io/File;

    invoke-virtual {p0}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v4

    invoke-direct {v3, v4, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Lcom/magicloader/app/pack/ResourcePacks;->writeLaunchList(Ljava/io/File;)V

    sget-object v2, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    invoke-static {v2}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    move-exception v2

    sget-object v3, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {v2}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object v2

    invoke-static {v2}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    :goto_0
    sget-object v2, Lcom/magicloader/app/host/runtime/GameBoot;->INSTANCE:Lcom/magicloader/app/host/runtime/GameBoot;

    :try_start_1
    sget-object v3, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    new-instance v3, Ljava/io/File;

    invoke-virtual {p0}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v4

    invoke-direct {v3, v4, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v3}, Ljava/io/File;->mkdirs()Z

    new-instance v0, Ljava/io/File;

    const/4 v4, 0x0

    invoke-virtual {p0, v4}, Landroid/content/Context;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v5

    const-string v6, "games/com.mojang"

    invoke-direct {v0, v5, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    new-instance v5, Ljava/io/File;

    const-string v6, "game_dir.txt"

    invoke-direct {v5, v3, v6}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object v3

    const-string v6, "getAbsolutePath(...)"

    invoke-static {v3, v6}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    const/4 v6, 0x2

    invoke-static {v5, v3, v4, v6, v4}, Lkotlin/io/FilesKt;->writeText$default(Ljava/io/File;Ljava/lang/String;Ljava/nio/charset/Charset;ILjava/lang/Object;)V

    invoke-direct {v2, v0}, Lcom/magicloader/app/host/runtime/GameBoot;->removePregenPack(Ljava/io/File;)V

    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    invoke-static {v0}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    goto :goto_1

    :catchall_1
    move-exception v0

    sget-object v2, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {v0}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    :goto_1
    const-string v0, "com.mojang.minecraftpe"

    const/4 v2, 0x1

    invoke-static {p0, v0, v2}, Lcom/magicloader/runtime/GameRuntime;->configure(Landroid/content/Context;Ljava/lang/String;Z)V

    sget-object v0, Lcom/magicloader/app/host/runtime/GameLibraries;->INSTANCE:Lcom/magicloader/app/host/runtime/GameLibraries;

    check-cast v1, Lcom/magicloader/app/host/HostDecision$Ready;

    invoke-virtual {v1}, Lcom/magicloader/app/host/HostDecision$Ready;->getInstall()Lcom/magicloader/app/host/InstallSnapshot;

    move-result-object v2

    invoke-virtual {v0, p0, v2, p1}, Lcom/magicloader/app/host/runtime/GameLibraries;->load(Landroid/content/Context;Lcom/magicloader/app/host/InstallSnapshot;Lkotlin/jvm/functions/Function1;)V

    # ① 先把游戏 APK 的 dex / 渲染引擎装进本进程的 ClassLoader —— 这一步与渲染开关无关。
    #    原先它被放在 no_presenthook 的 else 分支里，导致「关掉渲染注入」时游戏 dex
    #    根本没进 pathList：com.google.androidgamesdk.GameActivity 解析不到，
    #    com.mojang.minecraftpe.MainActivity 连带被 ART 标成 erroneous，
    #    启动瞬间抛 VerifyError（表现就是「点启动直接回到启动器」）。
    #    渲染到底开不开由偏好 renderer_enabled 决定（InjectedEntry.onActivityResumed
    #    → NativeBridge.setRendererEnabled），不需要靠跳过装载来关。
    invoke-virtual {v1}, Lcom/magicloader/app/host/HostDecision$Ready;->getInstall()Lcom/magicloader/app/host/InstallSnapshot;

    move-result-object v0

    invoke-virtual {v0}, Lcom/magicloader/app/host/InstallSnapshot;->getApks()Ljava/util/List;

    move-result-object v0

    invoke-static {p0, v0}, Lcom/magicloader/app/host/runtime/HostRuntime;->start(Landroid/content/Context;Ljava/util/List;)V

    # ② 开关只影响提示文案
    new-instance v0, Ljava/io/File;

    invoke-virtual {p0}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v2

    const-string v3, "no_presenthook"

    invoke-direct {v0, v2, v3}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->exists()Z

    move-result v0

    if-eqz v0, :cond_0

    const-string v0, "MagicLoader \u6e32\u67d3\u5668\u5df2\u7981\u7528"

    invoke-interface {p1, v0}, Lkotlin/jvm/functions/Function1;->invoke(Ljava/lang/Object;)Ljava/lang/Object;

    return-void

    :cond_0
    const-string v0, "\u6b63\u5728\u542f\u52a8 MagicLoader \u6e32\u67d3\u5668"

    invoke-interface {p1, v0}, Lkotlin/jvm/functions/Function1;->invoke(Ljava/lang/Object;)Ljava/lang/Object;

    return-void

    :cond_1
    invoke-static {v1}, Lcom/magicloader/app/launch/LaunchChecksKt;->hostRefusal(Lcom/magicloader/app/host/HostDecision;)Ljava/lang/String;

    move-result-object p0

    new-instance p1, Ljava/lang/IllegalStateException;

    invoke-virtual {p0}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-direct {p1, p0}, Ljava/lang/IllegalStateException;-><init>(Ljava/lang/String;)V

    throw p1
.end method

.method public static final prepareBlocking(Landroid/content/Context;)V
    .locals 1
    .annotation runtime Lkotlin/jvm/JvmStatic;
    .end annotation

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v0, Lcom/magicloader/app/host/runtime/GameBoot$$ExternalSyntheticLambda1;

    invoke-direct {v0}, Lcom/magicloader/app/host/runtime/GameBoot$$ExternalSyntheticLambda1;-><init>()V

    invoke-static {p0, v0}, Lcom/magicloader/app/host/runtime/GameBoot;->prepare(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)V

    return-void
.end method

.method private static final prepareBlocking$lambda$5(Ljava/lang/String;)Lkotlin/Unit;
    .locals 1

    const-string v0, "it"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object p0
.end method

.method private final removePregenPack(Ljava/io/File;)V
    .locals 12

    new-instance v0, Ljava/io/File;

    const-string v1, "development_behavior_packs/MagicLoaderPregen"

    invoke-direct {v0, p1, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-static {v0}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    new-instance v0, Ljava/io/File;

    const-string v1, "minecraftWorlds"

    invoke-direct {v0, p1, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    new-instance p1, Lcom/magicloader/app/host/runtime/GameBoot$$ExternalSyntheticLambda0;

    invoke-direct {p1}, Lcom/magicloader/app/host/runtime/GameBoot$$ExternalSyntheticLambda0;-><init>()V

    invoke-virtual {v0, p1}, Ljava/io/File;->listFiles(Ljava/io/FileFilter;)[Ljava/io/File;

    move-result-object p1

    if-nez p1, :cond_0

    goto/16 :goto_4

    :cond_0
    array-length v0, p1

    const/4 v1, 0x0

    move v2, v1

    :goto_0
    if-ge v2, v0, :cond_6

    aget-object v3, p1, v2

    new-instance v4, Ljava/io/File;

    const-string v5, "behavior_packs/MagicLoaderPregen"

    invoke-direct {v4, v3, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-static {v4}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    new-instance v4, Ljava/io/File;

    const-string/jumbo v5, "world_behavior_packs.json"

    invoke-direct {v4, v3, v5}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v4}, Ljava/io/File;->isFile()Z

    move-result v3

    if-eqz v3, :cond_5

    const/4 v3, 0x0

    :try_start_0
    sget-object v5, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v5, p0

    check-cast v5, Lcom/magicloader/app/host/runtime/GameBoot;

    new-instance v5, Lorg/json/JSONArray;

    const/4 v6, 0x1

    invoke-static {v4, v3, v6, v3}, Lkotlin/io/FilesKt;->readText$default(Ljava/io/File;Ljava/nio/charset/Charset;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object v6

    invoke-direct {v5, v6}, Lorg/json/JSONArray;-><init>(Ljava/lang/String;)V

    invoke-static {v5}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_1

    :catchall_0
    move-exception v5

    sget-object v6, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {v5}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object v5

    invoke-static {v5}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v5

    :goto_1
    invoke-static {v5}, Lkotlin/Result;->isFailure-impl(Ljava/lang/Object;)Z

    move-result v6

    if-eqz v6, :cond_1

    move-object v5, v3

    :cond_1
    check-cast v5, Lorg/json/JSONArray;

    if-nez v5, :cond_2

    goto :goto_3

    :cond_2
    new-instance v6, Lorg/json/JSONArray;

    invoke-direct {v6}, Lorg/json/JSONArray;-><init>()V

    invoke-virtual {v5}, Lorg/json/JSONArray;->length()I

    move-result v7

    move v8, v1

    :goto_2
    if-ge v8, v7, :cond_4

    invoke-virtual {v5, v8}, Lorg/json/JSONArray;->optJSONObject(I)Lorg/json/JSONObject;

    move-result-object v9

    if-eqz v9, :cond_3

    const-string v10, "pack_id"

    invoke-virtual {v9, v10}, Lorg/json/JSONObject;->optString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v10

    const-string v11, "0a1a93e4-d777-4483-a9be-355849b5aedb"

    invoke-static {v10, v11}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v10

    if-nez v10, :cond_3

    invoke-virtual {v6, v9}, Lorg/json/JSONArray;->put(Ljava/lang/Object;)Lorg/json/JSONArray;

    :cond_3
    add-int/lit8 v8, v8, 0x1

    goto :goto_2

    :cond_4
    invoke-virtual {v6}, Lorg/json/JSONArray;->length()I

    move-result v7

    invoke-virtual {v5}, Lorg/json/JSONArray;->length()I

    move-result v5

    if-eq v7, v5, :cond_5

    const/4 v5, 0x2

    invoke-virtual {v6, v5}, Lorg/json/JSONArray;->toString(I)Ljava/lang/String;

    move-result-object v6

    const-string v7, "toString(...)"

    invoke-static {v6, v7}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {v4, v6, v3, v5, v3}, Lkotlin/io/FilesKt;->writeText$default(Ljava/io/File;Ljava/lang/String;Ljava/nio/charset/Charset;ILjava/lang/Object;)V

    :cond_5
    :goto_3
    add-int/lit8 v2, v2, 0x1

    goto/16 :goto_0

    :cond_6
    :goto_4
    return-void
.end method
