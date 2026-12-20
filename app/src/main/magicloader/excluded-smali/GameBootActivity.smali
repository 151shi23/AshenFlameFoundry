.class public final Lcom/magicloader/app/host/runtime/GameBootActivity;
.super Landroid/app/Activity;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/host/runtime/GameBootActivity$Companion;
    }
.end annotation

.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nGameBootActivity.kt\nKotlin\n*S Kotlin\n*F\n+ 1 GameBootActivity.kt\ncom/magicloader/app/host/runtime/GameBootActivity\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,58:1\n1#2:59\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000(\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0010\u0003\n\u0002\u0008\u0002\u0018\u0000 \u000e2\u00020\u0001:\u0001\u000eB\u0007\u00a2\u0006\u0004\u0008\u0002\u0010\u0003J\u0012\u0010\u0006\u001a\u00020\u00072\u0008\u0010\u0008\u001a\u0004\u0018\u00010\tH\u0014J\u0008\u0010\n\u001a\u00020\u0007H\u0002J\u0010\u0010\u000b\u001a\u00020\u00072\u0006\u0010\u000c\u001a\u00020\rH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082.\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u000f"
    }
    d2 = {
        "Lcom/magicloader/app/host/runtime/GameBootActivity;",
        "Landroid/app/Activity;",
        "<init>",
        "()V",
        "status",
        "Landroid/widget/TextView;",
        "onCreate",
        "",
        "savedInstanceState",
        "Landroid/os/Bundle;",
        "openGame",
        "showFailure",
        "failure",
        "",
        "Companion",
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
.field public static final BOOT_THREAD:Ljava/lang/String; = "MagicBoot"
    .annotation runtime Ljava/lang/Deprecated;
    .end annotation
.end field

.field private static final Companion:Lcom/magicloader/app/host/runtime/GameBootActivity$Companion;

.field public static final FAILED:Ljava/lang/String; = "Minecraft could not start."
    .annotation runtime Ljava/lang/Deprecated;
    .end annotation
.end field

.field public static final STARTING:Ljava/lang/String; = "Starting Minecraft\u2026"
    .annotation runtime Ljava/lang/Deprecated;
    .end annotation
.end field

.field public static final TAG:Ljava/lang/String; = "MagicHost"
    .annotation runtime Ljava/lang/Deprecated;
    .end annotation
.end field


# instance fields
.field private status:Landroid/widget/TextView;


# direct methods
.method public static synthetic $r8$lambda$0ci6_MoaUr6eCbtJ5NB6bhl318s(Ljava/lang/Throwable;Lcom/magicloader/app/host/runtime/GameBootActivity;)V
    .locals 0

    invoke-static {p0, p1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->onCreate$lambda$6$lambda$5(Ljava/lang/Throwable;Lcom/magicloader/app/host/runtime/GameBootActivity;)V

    return-void
.end method

.method public static synthetic $r8$lambda$oftd__NHfuaufIV2n9TIcgAcdYQ(Lcom/magicloader/app/host/runtime/GameBootActivity;)Lkotlin/Unit;
    .locals 0

    invoke-static {p0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->onCreate$lambda$6(Lcom/magicloader/app/host/runtime/GameBootActivity;)Lkotlin/Unit;

    move-result-object p0

    return-object p0
.end method

.method public static synthetic $r8$lambda$pV72ZwOTmjiHkYOvzKd3AvEiGzs(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)Lkotlin/Unit;
    .locals 0

    invoke-static {p0, p1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->onCreate$lambda$6$lambda$4$lambda$3(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)Lkotlin/Unit;

    move-result-object p0

    return-object p0
.end method

.method public static synthetic $r8$lambda$uUJ_yUdWNwAbcDUVdommxiU1pzc(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0, p1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->onCreate$lambda$6$lambda$4$lambda$3$lambda$2(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 2

    new-instance v0, Lcom/magicloader/app/host/runtime/GameBootActivity$Companion;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Lcom/magicloader/app/host/runtime/GameBootActivity$Companion;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    sput-object v0, Lcom/magicloader/app/host/runtime/GameBootActivity;->Companion:Lcom/magicloader/app/host/runtime/GameBootActivity$Companion;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    return-void
.end method

.method private static final onCreate$lambda$6(Lcom/magicloader/app/host/runtime/GameBootActivity;)Lkotlin/Unit;
    .locals 2

    :try_start_0
    sget-object v0, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    move-object v0, p0

    check-cast v0, Landroid/content/Context;

    new-instance v1, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda2;

    invoke-direct {v1, p0}, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda2;-><init>(Lcom/magicloader/app/host/runtime/GameBootActivity;)V

    invoke-static {v0, v1}, Lcom/magicloader/app/host/runtime/GameBoot;->prepare(Landroid/content/Context;Lkotlin/jvm/functions/Function1;)V

    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    invoke-static {v0}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :catchall_0
    move-exception v0

    sget-object v1, Lkotlin/Result;->Companion:Lkotlin/Result$Companion;

    invoke-static {v0}, Lkotlin/ResultKt;->createFailure(Ljava/lang/Throwable;)Ljava/lang/Object;

    move-result-object v0

    invoke-static {v0}, Lkotlin/Result;->constructor-impl(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    :goto_0
    invoke-static {v0}, Lkotlin/Result;->exceptionOrNull-impl(Ljava/lang/Object;)Ljava/lang/Throwable;

    move-result-object v0

    new-instance v1, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda3;

    invoke-direct {v1, v0, p0}, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda3;-><init>(Ljava/lang/Throwable;Lcom/magicloader/app/host/runtime/GameBootActivity;)V

    invoke-virtual {p0, v1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->runOnUiThread(Ljava/lang/Runnable;)V

    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object p0
.end method

.method private static final onCreate$lambda$6$lambda$4$lambda$3(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)Lkotlin/Unit;
    .locals 1

    const-string v0, "text"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v0, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda1;

    invoke-direct {v0, p0, p1}, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->runOnUiThread(Ljava/lang/Runnable;)V

    sget-object p0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;

    return-object p0
.end method

.method private static final onCreate$lambda$6$lambda$4$lambda$3$lambda$2(Lcom/magicloader/app/host/runtime/GameBootActivity;Ljava/lang/String;)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/host/runtime/GameBootActivity;->status:Landroid/widget/TextView;

    if-nez p0, :cond_0

    const-string p0, "status"

    invoke-static {p0}, Lkotlin/jvm/internal/Intrinsics;->throwUninitializedPropertyAccessException(Ljava/lang/String;)V

    const/4 p0, 0x0

    :cond_0
    check-cast p1, Ljava/lang/CharSequence;

    invoke-virtual {p0, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    return-void
.end method

.method private static final onCreate$lambda$6$lambda$5(Ljava/lang/Throwable;Lcom/magicloader/app/host/runtime/GameBootActivity;)V
    .locals 0

    if-nez p0, :cond_0

    invoke-direct {p1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->openGame()V

    return-void

    :cond_0
    invoke-direct {p1, p0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->showFailure(Ljava/lang/Throwable;)V

    return-void
.end method

.method private final openGame()V
    .locals 3

    new-instance v0, Landroid/content/Intent;

    move-object v1, p0

    check-cast v1, Landroid/content/Context;

    const-class v2, Lcom/magicloader/app/host/runtime/HostedGameActivity;

    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-virtual {p0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->getIntent()Landroid/content/Intent;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/Intent;->getData()Landroid/net/Uri;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setData(Landroid/net/Uri;)Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {p0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->getIntent()Landroid/content/Intent;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/Intent;->getAction()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/content/Intent;->setAction(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->startActivity(Landroid/content/Intent;)V

    invoke-virtual {p0}, Lcom/magicloader/app/host/runtime/GameBootActivity;->finish()V

    return-void
.end method

.method private final showFailure(Ljava/lang/Throwable;)V
    .locals 4

    const-string v0, "MagicHost"

    const-string v1, "\u65e0 Root \u542f\u52a8\u5931\u8d25"

    invoke-static {v0, v1, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    iget-object v0, p0, Lcom/magicloader/app/host/runtime/GameBootActivity;->status:Landroid/widget/TextView;

    const/4 v1, 0x0

    const-string v2, "status"

    if-nez v0, :cond_0

    invoke-static {v2}, Lkotlin/jvm/internal/Intrinsics;->throwUninitializedPropertyAccessException(Ljava/lang/String;)V

    move-object v0, v1

    :cond_0
    sget-object v3, Lcom/magicloader/app/ui/theme/Palette;->INSTANCE:Lcom/magicloader/app/ui/theme/Palette;

    invoke-virtual {v3}, Lcom/magicloader/app/ui/theme/Palette;->getDanger()I

    move-result v3

    invoke-virtual {v0, v3}, Landroid/widget/TextView;->setTextColor(I)V

    iget-object p0, p0, Lcom/magicloader/app/host/runtime/GameBootActivity;->status:Landroid/widget/TextView;

    if-nez p0, :cond_1

    invoke-static {v2}, Lkotlin/jvm/internal/Intrinsics;->throwUninitializedPropertyAccessException(Ljava/lang/String;)V

    goto :goto_0

    :cond_1
    move-object v1, p0

    :goto_0
    invoke-virtual {p1}, Ljava/lang/Throwable;->getMessage()Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_2

    invoke-virtual {p1}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/Class;->getSimpleName()Ljava/lang/String;

    move-result-object p0

    :cond_2
    new-instance p1, Ljava/lang/StringBuilder;

    const-string v0, "Minecraft \u65e0\u6cd5\u542f\u52a8\u3002\n"

    invoke-direct {p1, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    check-cast p0, Ljava/lang/CharSequence;

    invoke-virtual {v1, p0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    return-void
.end method


# virtual methods
.method protected onCreate(Landroid/os/Bundle;)V
    .locals 8

    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    move-object p1, p0

    check-cast p1, Landroid/app/Activity;

    invoke-static {p1}, Lcom/magicloader/app/ui/components/ScreenKt;->applyScreenChrome(Landroid/app/Activity;)V

    move-object v0, p0

    check-cast v0, Landroid/content/Context;

    sget-object p1, Lcom/magicloader/app/ui/theme/Palette;->INSTANCE:Lcom/magicloader/app/ui/theme/Palette;

    invoke-virtual {p1}, Lcom/magicloader/app/ui/theme/Palette;->getTextMuted()I

    move-result v3

    const/16 v5, 0x10

    const/4 v6, 0x0

    const-string v1, "\u6b63\u5728\u542f\u52a8 Minecraft\u2026"

    const/high16 v2, 0x41700000    # 15.0f

    const/4 v4, 0x0

    invoke-static/range {v0 .. v6}, Lcom/magicloader/app/ui/components/LabelKt;->label$default(Landroid/content/Context;Ljava/lang/String;FIZILjava/lang/Object;)Landroid/widget/TextView;

    move-result-object p1

    const/16 v1, 0x11

    invoke-virtual {p1, v1}, Landroid/widget/TextView;->setGravity(I)V

    iput-object p1, p0, Lcom/magicloader/app/host/runtime/GameBootActivity;->status:Landroid/widget/TextView;

    invoke-static {v0}, Lcom/magicloader/app/ui/components/ScreenKt;->screenColumn(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object p1

    invoke-virtual {p1, v1}, Landroid/widget/LinearLayout;->setGravity(I)V

    invoke-virtual {p1}, Landroid/widget/LinearLayout;->getContext()Landroid/content/Context;

    move-result-object v0

    const-string v1, "getContext(...)"

    invoke-static {v0, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    const/16 v2, 0x4c

    invoke-static {v0, v2}, Lcom/magicloader/app/ui/DpKt;->dp(Landroid/content/Context;I)I

    move-result v0

    invoke-virtual {p1}, Landroid/widget/LinearLayout;->getContext()Landroid/content/Context;

    move-result-object v2

    invoke-static {v2, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {v2}, Lcom/magicloader/app/ui/components/AppMarkKt;->appMark(Landroid/content/Context;)Landroid/view/View;

    move-result-object v2

    new-instance v3, Landroid/widget/LinearLayout$LayoutParams;

    invoke-direct {v3, v0, v0}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    check-cast v3, Landroid/view/ViewGroup$LayoutParams;

    invoke-virtual {p1, v2, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget-object v0, p0, Lcom/magicloader/app/host/runtime/GameBootActivity;->status:Landroid/widget/TextView;

    if-nez v0, :cond_0

    const-string v0, "status"

    invoke-static {v0}, Lkotlin/jvm/internal/Intrinsics;->throwUninitializedPropertyAccessException(Ljava/lang/String;)V

    const/4 v0, 0x0

    :cond_0
    check-cast v0, Landroid/view/View;

    invoke-virtual {p1}, Landroid/widget/LinearLayout;->getContext()Landroid/content/Context;

    move-result-object v2

    invoke-static {v2, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    const/16 v1, 0x12

    invoke-static {v2, v1}, Lcom/magicloader/app/ui/components/StackKt;->stackParams(Landroid/content/Context;I)Landroid/widget/LinearLayout$LayoutParams;

    move-result-object v1

    check-cast v1, Landroid/view/ViewGroup$LayoutParams;

    invoke-virtual {p1, v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    check-cast p1, Landroid/view/View;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/host/runtime/GameBootActivity;->setContentView(Landroid/view/View;)V

    new-instance v5, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda0;

    invoke-direct {v5, p0}, Lcom/magicloader/app/host/runtime/GameBootActivity$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/host/runtime/GameBootActivity;)V

    const/16 v6, 0x17

    const/4 v7, 0x0

    const/4 v0, 0x0

    const/4 v1, 0x0

    const/4 v2, 0x0

    const-string v3, "MagicBoot"

    const/4 v4, 0x0

    invoke-static/range {v0 .. v7}, Lkotlin/concurrent/ThreadsKt;->thread$default(ZZLjava/lang/ClassLoader;Ljava/lang/String;ILkotlin/jvm/functions/Function0;ILjava/lang/Object;)Ljava/lang/Thread;

    return-void
.end method
