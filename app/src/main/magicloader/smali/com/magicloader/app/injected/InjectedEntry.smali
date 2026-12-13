.class public final Lcom/magicloader/app/injected/InjectedEntry;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/app/Application$ActivityLifecycleCallbacks;


# static fields
.field private static final GAME_ACTIVITY:Ljava/lang/String; = "com.mojang.minecraftpe.MainActivity"

.field static final MENU_TAG:Ljava/lang/String; = "magicloader_menu"

.field private static final TAG:Ljava/lang/String; = "MagicHost"

.field private static overlayFailed:Z

.field private static restored:Z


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

.method private static addOverlay(Landroid/app/Activity;Lcom/magicloader/app/injected/OptionStore;)V
    .locals 9

    invoke-static {p0}, Lcom/magicloader/app/injected/Theme;->context(Landroid/app/Activity;)Landroid/content/Context;

    move-result-object v2

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->optionSchema()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuOption;->parse(Ljava/lang/String;)Ljava/util/List;

    move-result-object v4

    new-instance v6, Landroid/widget/FrameLayout;

    invoke-direct {v6, v2}, Landroid/widget/FrameLayout;-><init>(Landroid/content/Context;)V

    const-string v0, "magicloader_menu"

    invoke-virtual {v6, v0}, Landroid/widget/FrameLayout;->setTag(Ljava/lang/Object;)V

    new-instance v7, Lcom/magicloader/app/injected/FpsCapsule;

    invoke-direct {v7, v2}, Lcom/magicloader/app/injected/FpsCapsule;-><init>(Landroid/content/Context;)V

    invoke-virtual {p1}, Lcom/magicloader/app/injected/OptionStore;->fpsCapsuleShown()Z

    move-result v0

    invoke-virtual {v7, v0}, Lcom/magicloader/app/injected/FpsCapsule;->setShown(Z)V

    const/4 v0, 0x1

    new-array v8, v0, [Lcom/magicloader/app/injected/MenuPanel;

    new-instance v0, Lcom/magicloader/app/injected/MenuPanel;

    new-instance v5, Lcom/magicloader/app/injected/InjectedEntry$1;

    invoke-direct {v5, v8, p1, v7}, Lcom/magicloader/app/injected/InjectedEntry$1;-><init>([Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/OptionStore;Lcom/magicloader/app/injected/FpsCapsule;)V

    move-object v1, p0

    move-object v3, p1

    invoke-direct/range {v0 .. v5}, Lcom/magicloader/app/injected/MenuPanel;-><init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/util/List;Lcom/magicloader/app/injected/MenuPanel$Actions;)V

    const/4 p0, 0x0

    aput-object v0, v8, p0

    invoke-virtual {v0}, Lcom/magicloader/app/injected/MenuPanel;->view()Landroid/view/View;

    move-result-object p1

    const/16 v0, 0x8

    invoke-virtual {p1, v0}, Landroid/view/View;->setVisibility(I)V

    new-instance p1, Lcom/magicloader/app/injected/MenuChip;

    new-instance v0, Lcom/magicloader/app/injected/InjectedEntry$$ExternalSyntheticLambda0;

    invoke-direct {v0, v8}, Lcom/magicloader/app/injected/InjectedEntry$$ExternalSyntheticLambda0;-><init>([Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-direct {p1, v1, v2, v3, v0}, Lcom/magicloader/app/injected/MenuChip;-><init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/lang/Runnable;)V

    invoke-virtual {v7}, Lcom/magicloader/app/injected/FpsCapsule;->view()Landroid/view/View;

    move-result-object v0

    invoke-virtual {v7}, Lcom/magicloader/app/injected/FpsCapsule;->layout()Landroid/widget/FrameLayout$LayoutParams;

    move-result-object v2

    invoke-virtual {v6, v0, v2}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    aget-object v0, v8, p0

    invoke-virtual {v0}, Lcom/magicloader/app/injected/MenuPanel;->view()Landroid/view/View;

    move-result-object v0

    aget-object v2, v8, p0

    invoke-virtual {v2}, Lcom/magicloader/app/injected/MenuPanel;->layout()Landroid/widget/FrameLayout$LayoutParams;

    move-result-object v2

    invoke-virtual {v6, v0, v2}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    invoke-virtual {p1}, Lcom/magicloader/app/injected/MenuChip;->view()Landroid/view/View;

    move-result-object v0

    invoke-virtual {p1}, Lcom/magicloader/app/injected/MenuChip;->layout()Landroid/widget/FrameLayout$LayoutParams;

    move-result-object p1

    invoke-virtual {v6, v0, p1}, Landroid/widget/FrameLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance p1, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v0, -0x1

    invoke-direct {p1, v0, v0}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v1, v6, p1}, Landroid/app/Activity;->addContentView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance p1, Lcom/magicloader/app/injected/LiveStats;

    invoke-direct {p1}, Lcom/magicloader/app/injected/LiveStats;-><init>()V

    invoke-virtual {p1, v7}, Lcom/magicloader/app/injected/LiveStats;->add(Lcom/magicloader/app/injected/LiveStats$Listener;)V

    aget-object p0, v8, p0

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->listenTo(Lcom/magicloader/app/injected/LiveStats;)V

    return-void
.end method

.method public static install(Landroid/app/Application;)V
    .locals 1

    new-instance v0, Lcom/magicloader/app/injected/InjectedEntry;

    invoke-direct {v0}, Lcom/magicloader/app/injected/InjectedEntry;-><init>()V

    invoke-virtual {p0, v0}, Landroid/app/Application;->registerActivityLifecycleCallbacks(Landroid/app/Application$ActivityLifecycleCallbacks;)V

    return-void
.end method

.method private static isGameActivity(Landroid/app/Activity;)Z
    .locals 2

    invoke-virtual {p0}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object p0

    :goto_0
    if-eqz p0, :cond_1

    const-string v0, "com.mojang.minecraftpe.MainActivity"

    invoke-virtual {p0}, Ljava/lang/Class;->getName()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    invoke-virtual {p0}, Ljava/lang/Class;->getSuperclass()Ljava/lang/Class;

    move-result-object p0

    goto :goto_0

    :cond_1
    const/4 p0, 0x0

    return p0
.end method

.method static synthetic lambda$addOverlay$0([Lcom/magicloader/app/injected/MenuPanel;)V
    .locals 2

    const/4 v0, 0x0

    aget-object p0, p0, v0

    invoke-virtual {p0}, Lcom/magicloader/app/injected/MenuPanel;->view()Landroid/view/View;

    move-result-object p0

    invoke-virtual {p0}, Landroid/view/View;->getVisibility()I

    move-result v1

    if-nez v1, :cond_0

    const/16 v0, 0x8

    :cond_0
    invoke-virtual {p0, v0}, Landroid/view/View;->setVisibility(I)V

    return-void
.end method


# virtual methods
.method public onActivityCreated(Landroid/app/Activity;Landroid/os/Bundle;)V
    .locals 0

    return-void
.end method

.method public onActivityDestroyed(Landroid/app/Activity;)V
    .locals 0

    return-void
.end method

.method public onActivityPaused(Landroid/app/Activity;)V
    .locals 0

    return-void
.end method

.method public onActivityResumed(Landroid/app/Activity;)V
    .locals 2

    invoke-static {p1}, Lcom/magicloader/app/injected/InjectedEntry;->isGameActivity(Landroid/app/Activity;)Z

    move-result p0

    if-eqz p0, :cond_3

    sget-boolean p0, Lcom/magicloader/app/injected/InjectedEntry;->overlayFailed:Z

    if-eqz p0, :cond_0

    goto :goto_0

    :cond_0
    invoke-virtual {p1}, Landroid/app/Activity;->getWindow()Landroid/view/Window;

    move-result-object p0

    invoke-virtual {p0}, Landroid/view/Window;->getDecorView()Landroid/view/View;

    move-result-object p0

    const-string v0, "magicloader_menu"

    invoke-virtual {p0, v0}, Landroid/view/View;->findViewWithTag(Ljava/lang/Object;)Landroid/view/View;

    move-result-object p0

    if-eqz p0, :cond_1

    goto :goto_0

    :cond_1
    new-instance p0, Lcom/magicloader/app/injected/OptionStore;

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/OptionStore;-><init>(Landroid/content/Context;)V

    sget-boolean v0, Lcom/magicloader/app/injected/InjectedEntry;->restored:Z

    const/4 v1, 0x1

    if-nez v0, :cond_2

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->optionSchema()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuOption;->parse(Ljava/lang/String;)Ljava/util/List;

    move-result-object v0

    invoke-virtual {p0, v0}, Lcom/magicloader/app/injected/OptionStore;->restore(Ljava/util/List;)V

    invoke-virtual {p0}, Lcom/magicloader/app/injected/OptionStore;->rendererEnabled()Z

    move-result v0

    invoke-static {v0}, Lcom/magicloader/app/injected/NativeBridge;->setRendererEnabled(Z)V

    sput-boolean v1, Lcom/magicloader/app/injected/InjectedEntry;->restored:Z

    :cond_2
    :try_start_0
    invoke-static {p1, p0}, Lcom/magicloader/app/injected/InjectedEntry;->addOverlay(Landroid/app/Activity;Lcom/magicloader/app/injected/OptionStore;)V
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/LinkageError; {:try_start_0 .. :try_end_0} :catch_0

    return-void

    :catch_0
    move-exception p0

    sput-boolean v1, Lcom/magicloader/app/injected/InjectedEntry;->overlayFailed:Z

    const-string p1, "MagicHost"

    const-string v0, "\u65e0\u6cd5\u6784\u5efa\u6e38\u620f\u5185\u83dc\u5355\uff1b\u6e38\u620f\u5c06\u5728\u6ca1\u6709\u83dc\u5355\u7684\u60c5\u51b5\u4e0b\u8fd0\u884c"

    invoke-static {p1, v0, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_3
    :goto_0
    return-void
.end method

.method public onActivitySaveInstanceState(Landroid/app/Activity;Landroid/os/Bundle;)V
    .locals 0

    return-void
.end method

.method public onActivityStarted(Landroid/app/Activity;)V
    .locals 0

    return-void
.end method

.method public onActivityStopped(Landroid/app/Activity;)V
    .locals 0

    return-void
.end method
