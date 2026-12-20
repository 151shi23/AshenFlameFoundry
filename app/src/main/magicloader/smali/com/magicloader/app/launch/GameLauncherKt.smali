.class public final Lcom/magicloader/app/launch/GameLauncherKt;
.super Ljava/lang/Object;


# annotations
.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u001e\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0010\u000b\n\u0002\u0018\u0002\n\u0002\u0008\u0003\u001a1\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032!\u0010\u0004\u001a\u001d\u0012\u0013\u0012\u00110\u0006\u00a2\u0006\u000c\u0008\u0007\u0012\u0008\u0008\u0008\u0012\u0004\u0008\u0008(\t\u0012\u0004\u0012\u00020\u00010\u0005\u00a8\u0006\n"
    }
    d2 = {
        "launchMinecraft",
        "",
        "activity",
        "Landroid/app/Activity;",
        "onStarted",
        "Lkotlin/Function1;",
        "",
        "Lkotlin/ParameterName;",
        "name",
        "packsSynced",
        "app_release"
    }
    k = 0x2
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# direct methods
.method public static synthetic $r8$lambda$nI19OzUgBIkH3m0avqJ6K8uOACI(Landroid/app/Activity;Lkotlin/jvm/functions/Function1;Z)Lkotlin/Unit;
    .locals 0

    invoke-static {p0, p1, p2}, Lcom/magicloader/app/launch/GameLauncherKt;->launchMinecraft$lambda$1(Landroid/app/Activity;Lkotlin/jvm/functions/Function1;Z)Lkotlin/Unit;

    move-result-object p0

    return-object p0
.end method

.method public static synthetic $r8$lambda$pX1cwgyrrhT2jsXhsB9-emtguGc(Landroid/app/Activity;)Z
    .locals 0

    invoke-static {p0}, Lcom/magicloader/app/launch/GameLauncherKt;->launchMinecraft$lambda$0(Landroid/app/Activity;)Z

    move-result p0

    return p0
.end method

.method public static final launchMinecraft(Landroid/app/Activity;Lkotlin/jvm/functions/Function1;)V
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/app/Activity;",
            "Lkotlin/jvm/functions/Function1<",
            "-",
            "Ljava/lang/Boolean;",
            "Lkotlin/Unit;",
            ">;)V"
        }
    .end annotation

    const-string v0, "activity"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "onStarted"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v0, Lcom/magicloader/app/launch/GameLauncherKt$$ExternalSyntheticLambda0;

    invoke-direct {v0, p0}, Lcom/magicloader/app/launch/GameLauncherKt$$ExternalSyntheticLambda0;-><init>(Landroid/app/Activity;)V

    new-instance v1, Lcom/magicloader/app/launch/GameLauncherKt$$ExternalSyntheticLambda1;

    invoke-direct {v1, p0, p1}, Lcom/magicloader/app/launch/GameLauncherKt$$ExternalSyntheticLambda1;-><init>(Landroid/app/Activity;Lkotlin/jvm/functions/Function1;)V

    invoke-static {p0, v0, v1}, Lcom/magicloader/app/ui/BackgroundKt;->inBackground(Landroid/app/Activity;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function1;)V

    return-void
.end method

.method private static final launchMinecraft$lambda$0(Landroid/app/Activity;)Z
    .locals 1

    new-instance v0, Lcom/magicloader/app/pack/PackRepository;

    check-cast p0, Landroid/content/Context;

    invoke-direct {v0, p0}, Lcom/magicloader/app/pack/PackRepository;-><init>(Landroid/content/Context;)V

    invoke-virtual {v0}, Lcom/magicloader/app/pack/PackRepository;->sync()Z

    move-result p0

    return p0
.end method

.method private static final launchMinecraft$lambda$1(Landroid/app/Activity;Lkotlin/jvm/functions/Function1;Z)Lkotlin/Unit;
    .locals 0

    invoke-static {p0}, Lcom/magicloader/app/host/HostLauncherKt;->launchHostedGame(Landroid/app/Activity;)V

    invoke-static {p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p0

    invoke-interface {p1, p0}, Lkotlin/jvm/functions/Function1;->invoke(Ljava/lang/Object;)Ljava/lang/Object;

    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object p0
.end method
