.class final Lcom/magicloader/app/host/runtime/ModRuntime;
.super Ljava/lang/Object;


# static fields
.field private static started:Z


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static start(Landroid/app/Activity;)V
    .locals 1

    sget-boolean v0, Lcom/magicloader/app/host/runtime/ModRuntime;->started:Z

    if-eqz v0, :cond_0

    return-void

    :cond_0
    const/4 v0, 0x1

    sput-boolean v0, Lcom/magicloader/app/host/runtime/ModRuntime;->started:Z

    invoke-virtual {p0}, Landroid/app/Activity;->getApplication()Landroid/app/Application;

    move-result-object p0

    invoke-static {p0}, Lcom/magicloader/app/injected/InjectedEntry;->install(Landroid/app/Application;)V

    return-void
.end method
