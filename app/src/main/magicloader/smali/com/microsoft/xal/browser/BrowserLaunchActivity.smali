.class public Lcom/microsoft/xal/browser/BrowserLaunchActivity;
.super Landroid/app/Activity;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;,
        Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;,
        Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;
    }
.end annotation


# static fields
.field private static final BROWSER_INFO_STATE_KEY:Ljava/lang/String; = "BROWSER_INFO_STATE"

.field private static final CUSTOM_TABS_IN_PROGRESS_STATE_KEY:Ljava/lang/String; = "CUSTOM_TABS_IN_PROGRESS_STATE"

.field public static final END_URL:Ljava/lang/String; = "END_URL"

.field public static final IN_PROC_BROWSER:Ljava/lang/String; = "IN_PROC_BROWSER"

.field public static final OPERATION_ID:Ljava/lang/String; = "OPERATION_ID"

.field private static final OPERATION_ID_STATE_KEY:Ljava/lang/String; = "OPERATION_ID_STATE"

.field public static final REQUEST_HEADER_KEYS:Ljava/lang/String; = "REQUEST_HEADER_KEYS"

.field public static final REQUEST_HEADER_VALUES:Ljava/lang/String; = "REQUEST_HEADER_VALUES"

.field public static final RESULT_FAILED:I = 0x1f74

.field private static final SHARED_BROWSER_USED_STATE_KEY:Ljava/lang/String; = "SHARED_BROWSER_USED_STATE"

.field public static final SHOW_TYPE:Ljava/lang/String; = "SHOW_TYPE"

.field public static final START_URL:Ljava/lang/String; = "START_URL"

.field public static final WEB_KIT_WEB_VIEW_REQUEST:I = 0x1f75


# instance fields
.field private mBrowserInfo:Ljava/lang/String;

.field private mCustomTabsInProgress:Z

.field private mLaunchParameters:Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

.field private final mLogger:Lcom/microsoft/xal/logging/XalLogger;

.field private mOperationId:J

.field private mSharedBrowserUsed:Z


# direct methods
.method public static synthetic $r8$lambda$BcjTEfMP3j1m8g8G0UTMwA7l5Ho(Lcom/microsoft/xal/browser/BrowserLaunchActivity;Lcom/microsoft/xal/browser/BrowserSelectionResult;Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;Landroid/content/DialogInterface;I)V
    .locals 0

    invoke-direct {p0, p1, p2, p3, p4}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->lambda$startAuthSession$1(Lcom/microsoft/xal/browser/BrowserSelectionResult;Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;Landroid/content/DialogInterface;I)V

    return-void
.end method

.method public static synthetic $r8$lambda$fQe4uyEs_7aGH2FlGoZSY_HI0xI(Lcom/microsoft/xal/browser/BrowserLaunchActivity;[Ljava/lang/String;Landroid/content/DialogInterface;I)V
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->lambda$startAuthSession$0([Ljava/lang/String;Landroid/content/DialogInterface;I)V

    return-void
.end method

.method public constructor <init>()V
    .locals 3

    invoke-direct {p0}, Landroid/app/Activity;-><init>()V

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "BrowserLaunchActivity"

    invoke-direct {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;-><init>(Ljava/lang/String;)V

    iput-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const/4 v0, 0x0

    iput-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLaunchParameters:Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

    const-wide/16 v1, 0x0

    iput-wide v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    const/4 v1, 0x0

    iput-boolean v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    iput-boolean v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    iput-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    return-void
.end method

.method private static native checkIsLoaded()V
.end method

.method private checkNativeCodeLoaded()Z
    .locals 2

    # 原版这里是直接 checkIsLoaded()。宿主的加载方式和原版不同：宿主是按
    # libminecraftpe.so 的 DT_NEEDED 闭包 System.load 游戏 so，而 XAL 原生库
    # 是运行时 dlopen 的，不在闭包里 —— 于是登录页一创建就 UnsatisfiedLinkError，
    # 走 "Native code not loaded, restarting main app" 分支，表现是点登录后
    # 游戏闪一下重启、WebView 从不出现、最后弹 Mushroom。
    #
    # 这里在调用前补一次兜底加载：XalNative.ensure() 按 JNI 符号
    # （Java_com_microsoft_xal_browser_BrowserLaunchActivity_checkIsLoaded）
    # 反查暂存目录里的 so 并 System.load，把注册补上。失败也不抛，交给下面的
    # catch 走原有错误路径。
    :try_start_1
    invoke-virtual {p0}, Landroid/content/Context;->getApplicationContext()Landroid/content/Context;

    move-result-object v0

    invoke-static {v0}, Lcom/mineways/magicloader/XalNative;->ensure(Landroid/content/Context;)Z
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catch_1

    goto :goto_0

    :catch_1
    move-exception v0

    :goto_0
    :try_start_0
    invoke-static {}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->checkIsLoaded()V
    :try_end_0
    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_0 .. :try_end_0} :catch_0

    const/4 v0, 0x1

    return v0

    :catch_0
    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Native code not loaded"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    const/4 v0, 0x0

    return v0
.end method

.method private finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V
    .locals 4

    iget-wide v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    const-wide/16 v2, 0x0

    iput-wide v2, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finish()V

    cmp-long v2, v0, v2

    if-nez v2, :cond_0

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string p1, "No operation ID to complete."

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    return-void

    :cond_0
    invoke-virtual {p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->ordinal()I

    move-result p1

    if-eqz p1, :cond_3

    const/4 p2, 0x1

    if-eq p1, p2, :cond_2

    const/4 p2, 0x2

    if-eq p1, p2, :cond_1

    return-void

    :cond_1
    iget-boolean p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    invoke-static {v0, v1, p1, p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationCanceled(JZLjava/lang/String;)V

    return-void

    :cond_2
    iget-boolean p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    invoke-static {v0, v1, p1, p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationFailed(JZLjava/lang/String;)V

    return-void

    :cond_3
    iget-boolean p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    invoke-static {v0, v1, p2, p1, p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationSucceeded(JLjava/lang/String;ZLjava/lang/String;)V

    return-void
.end method

.method private synthetic lambda$startAuthSession$0([Ljava/lang/String;Landroid/content/DialogInterface;I)V
    .locals 0

    const/4 p3, 0x4

    aget-object p1, p1, p3

    const/4 p3, 0x0

    invoke-static {p0, p1, p3}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;

    move-result-object p1

    invoke-virtual {p1}, Landroid/widget/Toast;->show()V

    invoke-interface {p2}, Landroid/content/DialogInterface;->dismiss()V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finish()V

    return-void
.end method

.method private synthetic lambda$startAuthSession$1(Lcom/microsoft/xal/browser/BrowserSelectionResult;Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;Landroid/content/DialogInterface;I)V
    .locals 0

    invoke-interface {p3}, Landroid/content/DialogInterface;->dismiss()V

    invoke-virtual {p1}, Lcom/microsoft/xal/browser/BrowserSelectionResult;->packageName()Ljava/lang/String;

    move-result-object p1

    iget-object p3, p2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->StartUrl:Ljava/lang/String;

    iget-object p4, p2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->EndUrl:Ljava/lang/String;

    iget-object p2, p2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->ShowType:Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    invoke-direct {p0, p1, p3, p4, p2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startCustomTabsInBrowser(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;)V

    return-void
.end method

.method public static showUrl(JLandroid/content/Context;Ljava/lang/String;Ljava/lang/String;I[Ljava/lang/String;[Ljava/lang/String;Z)V
    .locals 5

    const-string v0, "Unrecognized show type: "

    new-instance v1, Lcom/microsoft/xal/logging/XalLogger;

    const-string v2, "BrowserLaunchActivity.showUrl()"

    invoke-direct {v1, v2}, Lcom/microsoft/xal/logging/XalLogger;-><init>(Ljava/lang/String;)V

    # XAL 交互式登录的唯一 Java 入口：native 想弹登录浏览器时必然走 showUrl()，
    # 源码里紧跟一行 XalLogger.Important("JNI call received.")。
    # 这条打点为空 = native 连「尝试弹登录界面」这一步都没做，问题在它更上游。
    const-string v3, "XAL BrowserLaunchActivity.showUrl START_URL"

    invoke-static {v3, p3}, Lcom/mineways/magicloader/XalHttpLog;->bridgeRaw(Ljava/lang/String;Ljava/lang/String;)V

    :try_start_0
    const-string v2, "JNI call received."

    invoke-virtual {v1, v2}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const/4 v2, 0x0

    const/4 v3, 0x0

    if-eqz p3, :cond_3

    if-eqz p4, :cond_3

    invoke-virtual {p3}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-nez v4, :cond_3

    invoke-virtual {p4}, Ljava/lang/String;->isEmpty()Z

    move-result v4

    if-eqz v4, :cond_0

    goto :goto_0

    :cond_0
    invoke-static {p5}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;->fromInt(I)Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    move-result-object v4

    if-nez v4, :cond_1

    new-instance p2, Ljava/lang/StringBuilder;

    invoke-direct {p2, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p5}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {v1, p2}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    invoke-static {p0, p1, v3, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationFailed(JZLjava/lang/String;)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    invoke-virtual {v1}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-void

    :cond_1
    :try_start_1
    array-length p5, p6

    array-length v0, p7

    if-eq p5, v0, :cond_2

    const-string p2, "Header key/value length mismatch."

    invoke-virtual {v1, p2}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    invoke-static {p0, p1, v3, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationFailed(JZLjava/lang/String;)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    invoke-virtual {v1}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-void

    :cond_2
    :try_start_2
    new-instance p5, Landroid/content/Intent;

    const-class v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;

    invoke-direct {p5, p2, v0}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    new-instance v0, Landroid/os/Bundle;

    invoke-direct {v0}, Landroid/os/Bundle;-><init>()V

    const-string v2, "OPERATION_ID"

    invoke-virtual {v0, v2, p0, p1}, Landroid/os/Bundle;->putLong(Ljava/lang/String;J)V

    const-string p0, "START_URL"

    invoke-virtual {v0, p0, p3}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    const-string p0, "END_URL"

    invoke-virtual {v0, p0, p4}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    const-string p0, "SHOW_TYPE"

    invoke-virtual {v0, p0, v4}, Landroid/os/Bundle;->putSerializable(Ljava/lang/String;Ljava/io/Serializable;)V

    const-string p0, "REQUEST_HEADER_KEYS"

    invoke-virtual {v0, p0, p6}, Landroid/os/Bundle;->putStringArray(Ljava/lang/String;[Ljava/lang/String;)V

    const-string p0, "REQUEST_HEADER_VALUES"

    invoke-virtual {v0, p0, p7}, Landroid/os/Bundle;->putStringArray(Ljava/lang/String;[Ljava/lang/String;)V

    const-string p0, "IN_PROC_BROWSER"

    invoke-virtual {v0, p0, p8}, Landroid/os/Bundle;->putBoolean(Ljava/lang/String;Z)V

    invoke-virtual {p5, v0}, Landroid/content/Intent;->putExtras(Landroid/os/Bundle;)Landroid/content/Intent;

    const/high16 p0, 0x10000000

    invoke-virtual {p5, p0}, Landroid/content/Intent;->setFlags(I)Landroid/content/Intent;

    invoke-virtual {p2, p5}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    invoke-virtual {v1}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-void

    :cond_3
    :goto_0
    :try_start_3
    const-string p2, "Invalid start or end URL."

    invoke-virtual {v1, p2}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    invoke-static {p0, p1, v3, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->urlOperationFailed(JZLjava/lang/String;)V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    invoke-virtual {v1}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-void

    :catchall_0
    move-exception p0

    invoke-virtual {v1}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    throw p0
.end method

.method private startAuthSession(Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;)V
    .locals 9

    sget-object v0, Lcom/mojang/minecraftpe/MainActivity;->mInstance:Lcom/mojang/minecraftpe/MainActivity;

    iget-boolean v0, v0, Lcom/mojang/minecraftpe/MainActivity;->forceWebview:Z

    const/4 v1, 0x0

    if-nez v0, :cond_0

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getApplicationContext()Landroid/content/Context;

    move-result-object v0

    iget-boolean v2, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->UseInProcBrowser:Z

    invoke-static {v0, v2}, Lcom/microsoft/xal/browser/BrowserSelector;->selectBrowser(Landroid/content/Context;Z)Lcom/microsoft/xal/browser/BrowserSelectionResult;

    move-result-object v0

    goto :goto_0

    :cond_0
    new-instance v0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    const-string v2, "none"

    invoke-direct {v0, v2, v1, v2}, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    new-instance v2, Lcom/microsoft/xal/browser/BrowserSelectionResult;

    const-string v3, "noDefault"

    invoke-direct {v2, v0, v3, v1}, Lcom/microsoft/xal/browser/BrowserSelectionResult;-><init>(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;Ljava/lang/String;Z)V

    move-object v0, v2

    :goto_0
    invoke-virtual {v0}, Lcom/microsoft/xal/browser/BrowserSelectionResult;->toString()Ljava/lang/String;

    move-result-object v2

    iput-object v2, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    invoke-virtual {v0}, Lcom/microsoft/xal/browser/BrowserSelectionResult;->packageName()Ljava/lang/String;

    move-result-object v2

    if-nez v2, :cond_1

    iget-object v4, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->StartUrl:Ljava/lang/String;

    iget-object v5, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->EndUrl:Ljava/lang/String;

    iget-object v6, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->ShowType:Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    iget-object v7, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->RequestHeaderKeys:[Ljava/lang/String;

    iget-object v8, p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->RequestHeaderValues:[Ljava/lang/String;

    move-object v3, p0

    invoke-direct/range {v3 .. v8}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startWebView(Ljava/lang/String;Ljava/lang/String;Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;[Ljava/lang/String;[Ljava/lang/String;)V

    return-void

    :cond_1
    move-object v3, p0

    sget-object p0, Lcom/mojang/minecraftpe/MainActivity;->mInstance:Lcom/mojang/minecraftpe/MainActivity;

    iget-object p0, p0, Lcom/mojang/minecraftpe/MainActivity;->loginWarningDialogTexts:[Ljava/lang/String;

    new-instance v2, Landroid/app/AlertDialog$Builder;

    invoke-direct {v2, v3}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V

    aget-object v1, p0, v1

    invoke-virtual {v2, v1}, Landroid/app/AlertDialog$Builder;->setTitle(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const/4 v2, 0x1

    aget-object v4, p0, v2

    invoke-virtual {v1, v4}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    invoke-virtual {v1, v2}, Landroid/app/AlertDialog$Builder;->setCancelable(Z)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const/4 v2, 0x2

    aget-object v2, p0, v2

    new-instance v4, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda0;

    invoke-direct {v4, v3, p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda0;-><init>(Lcom/microsoft/xal/browser/BrowserLaunchActivity;[Ljava/lang/String;)V

    invoke-virtual {v1, v2, v4}, Landroid/app/AlertDialog$Builder;->setNegativeButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object v1

    const/4 v2, 0x3

    aget-object p0, p0, v2

    new-instance v2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda1;

    invoke-direct {v2, v3, v0, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda1;-><init>(Lcom/microsoft/xal/browser/BrowserLaunchActivity;Lcom/microsoft/xal/browser/BrowserSelectionResult;Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;)V

    invoke-virtual {v1, p0, v2}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    new-instance p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda2;

    invoke-direct {p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$$ExternalSyntheticLambda2;-><init>()V

    invoke-virtual {p0, p1}, Landroid/app/AlertDialog$Builder;->setOnDismissListener(Landroid/content/DialogInterface$OnDismissListener;)Landroid/app/AlertDialog$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;

    return-void
.end method

.method private startCustomTabsInBrowser(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;)V
    .locals 1

    sget-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;->CookieRemovalSkipIfSharedCredentials:Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    if-ne p4, v0, :cond_0

    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, p3}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_0
    const/4 p3, 0x1

    iput-boolean p3, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    iput-boolean p3, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    new-instance p4, Landroidx/browser/customtabs/CustomTabsIntent$Builder;

    invoke-direct {p4}, Landroidx/browser/customtabs/CustomTabsIntent$Builder;-><init>()V

    invoke-virtual {p4, p3}, Landroidx/browser/customtabs/CustomTabsIntent$Builder;->setShowTitle(Z)Landroidx/browser/customtabs/CustomTabsIntent$Builder;

    invoke-virtual {p4}, Landroidx/browser/customtabs/CustomTabsIntent$Builder;->build()Landroidx/browser/customtabs/CustomTabsIntent;

    move-result-object p3

    iget-object p4, p3, Landroidx/browser/customtabs/CustomTabsIntent;->intent:Landroid/content/Intent;

    invoke-virtual {p4, p1}, Landroid/content/Intent;->setPackage(Ljava/lang/String;)Landroid/content/Intent;

    iget-object p1, p3, Landroidx/browser/customtabs/CustomTabsIntent;->intent:Landroid/content/Intent;

    invoke-static {p2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p2

    invoke-virtual {p1, p2}, Landroid/content/Intent;->setData(Landroid/net/Uri;)Landroid/content/Intent;

    iget-object p1, p3, Landroidx/browser/customtabs/CustomTabsIntent;->intent:Landroid/content/Intent;

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startActivity(Landroid/content/Intent;)V

    return-void
.end method

.method private startWebView(Ljava/lang/String;Ljava/lang/String;Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;[Ljava/lang/String;[Ljava/lang/String;)V
    .locals 3

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    new-instance v0, Landroid/content/Intent;

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getApplicationContext()Landroid/content/Context;

    move-result-object v1

    const-class v2, Lcom/microsoft/xal/browser/WebKitWebViewController;

    invoke-direct {v0, v1, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    new-instance v1, Landroid/os/Bundle;

    invoke-direct {v1}, Landroid/os/Bundle;-><init>()V

    const-string v2, "START_URL"

    invoke-virtual {v1, v2, p1}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    const-string p1, "END_URL"

    invoke-virtual {v1, p1, p2}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    const-string p1, "SHOW_TYPE"

    invoke-virtual {v1, p1, p3}, Landroid/os/Bundle;->putSerializable(Ljava/lang/String;Ljava/io/Serializable;)V

    const-string p1, "REQUEST_HEADER_KEYS"

    invoke-virtual {v1, p1, p4}, Landroid/os/Bundle;->putStringArray(Ljava/lang/String;[Ljava/lang/String;)V

    const-string p1, "REQUEST_HEADER_VALUES"

    invoke-virtual {v1, p1, p5}, Landroid/os/Bundle;->putStringArray(Ljava/lang/String;[Ljava/lang/String;)V

    invoke-virtual {v0, v1}, Landroid/content/Intent;->putExtras(Landroid/os/Bundle;)Landroid/content/Intent;

    const/16 p1, 0x1f75

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startActivityForResult(Landroid/content/Intent;I)V

    return-void
.end method

.method private static native urlOperationCanceled(JZLjava/lang/String;)V
.end method

.method private static native urlOperationFailed(JZLjava/lang/String;)V
.end method

.method private static native urlOperationSucceeded(JLjava/lang/String;ZLjava/lang/String;)V
.end method


# virtual methods
.method protected onActivityResult(IILandroid/content/Intent;)V
    .locals 2

    invoke-super {p0, p1, p2, p3}, Landroid/app/Activity;->onActivityResult(IILandroid/content/Intent;)V

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "onActivityResult()"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const/16 v0, 0x1f75

    if-ne p1, v0, :cond_2

    const/4 p1, -0x1

    const/4 v0, 0x0

    if-ne p2, p1, :cond_0

    if-eqz p3, :cond_0

    const-string p1, "RESPONSE"

    invoke-virtual {p3, p1}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    if-eqz p1, :cond_1

    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result p2

    if-nez p2, :cond_1

    sget-object p2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p2, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_0
    if-nez p2, :cond_1

    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_1
    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    :cond_2
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 6

    const-string v5, "BrowserLaunchActivity onCreate ENTER"
    invoke-static {v5}, Lcom/mineways/magicloader/XalHttpLog;->trace(Ljava/lang/String;)V

    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "onCreate()"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    invoke-direct {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->checkNativeCodeLoaded()Z

    move-result v0

    if-nez v0, :cond_0

    iget-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v0, "Native code not loaded, restarting main app..."

    invoke-virtual {p1, v0}, Lcom/microsoft/xal/logging/XalLogger;->Warning(Ljava/lang/String;)V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getApplicationContext()Landroid/content/Context;

    move-result-object p1

    invoke-virtual {p1}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p1

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getPackageName()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p1, v0}, Landroid/content/pm/PackageManager;->getLaunchIntentForPackage(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startActivity(Landroid/content/Intent;)V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finish()V

    return-void

    :cond_0
    if-eqz p1, :cond_1

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Restoring saved state"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const-string v0, "OPERATION_ID_STATE"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getLong(Ljava/lang/String;)J

    move-result-wide v0

    iput-wide v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    const-string v0, "CUSTOM_TABS_IN_PROGRESS_STATE"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getBoolean(Ljava/lang/String;)Z

    move-result v0

    iput-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    const-string v0, "SHARED_BROWSER_USED_STATE"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getBoolean(Ljava/lang/String;)Z

    move-result v0

    iput-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    const-string v0, "BROWSER_INFO_STATE"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p1

    iput-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    return-void

    :cond_1
    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getIntent()Landroid/content/Intent;

    move-result-object p1

    invoke-virtual {p1}, Landroid/content/Intent;->getExtras()Landroid/os/Bundle;

    move-result-object p1

    const/4 v0, 0x0

    if-eqz p1, :cond_4

    const-string v1, "OPERATION_ID"

    const-wide/16 v2, 0x0

    invoke-virtual {p1, v1, v2, v3}, Landroid/os/Bundle;->getLong(Ljava/lang/String;J)J

    move-result-wide v4

    iput-wide v4, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    invoke-static {p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;->FromArgs(Landroid/os/Bundle;)Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

    move-result-object p1

    iput-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLaunchParameters:Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

    if-eqz p1, :cond_3

    iget-wide v4, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    cmp-long p1, v4, v2

    if-nez p1, :cond_2

    goto :goto_0

    :cond_2
    return-void

    :cond_3
    :goto_0
    iget-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Invalid args, failing operation"

    invoke-virtual {p1, v1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_4
    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getIntent()Landroid/content/Intent;

    move-result-object p1

    invoke-virtual {p1}, Landroid/content/Intent;->getData()Landroid/net/Uri;

    move-result-object p1

    if-eqz p1, :cond_5

    iget-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Unexpected intent data, failing."

    invoke-virtual {p1, v1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_5
    iget-object p1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Unexpected intent, failing."

    invoke-virtual {p1, v1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    sget-object p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void
.end method

.method protected onDestroy()V
    .locals 4

    invoke-super {p0}, Landroid/app/Activity;->onDestroy()V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->isFinishing()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-wide v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    const-wide/16 v2, 0x0

    cmp-long v0, v0, v2

    if-eqz v0, :cond_0

    sget-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    const/4 v1, 0x0

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    :cond_0
    return-void
.end method

.method public onNewIntent(Landroid/content/Intent;)V
    .locals 2

    invoke-super {p0, p1}, Landroid/app/Activity;->onNewIntent(Landroid/content/Intent;)V

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "onNewIntent()"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->setIntent(Landroid/content/Intent;)V

    return-void
.end method

.method protected onResume()V
    .locals 3

    invoke-super {p0}, Landroid/app/Activity;->onResume()V

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "onResume()"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    iget-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    const/4 v1, 0x0

    if-nez v0, :cond_0

    iget-object v2, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLaunchParameters:Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

    if-eqz v2, :cond_0

    iput-object v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLaunchParameters:Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;

    invoke-direct {p0, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->startAuthSession(Lcom/microsoft/xal/browser/BrowserLaunchActivity$BrowserLaunchParameters;)V

    return-void

    :cond_0
    if-eqz v0, :cond_2

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->getIntent()Landroid/content/Intent;

    move-result-object v0

    invoke-virtual {v0}, Landroid/content/Intent;->getData()Landroid/net/Uri;

    move-result-object v0

    if-eqz v0, :cond_1

    sget-object v1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-virtual {v0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v1, v0}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    return-void

    :cond_1
    sget-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->finishOperation(Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;Ljava/lang/String;)V

    :cond_2
    return-void
.end method

.method protected onSaveInstanceState(Landroid/os/Bundle;)V
    .locals 3

    invoke-super {p0, p1}, Landroid/app/Activity;->onSaveInstanceState(Landroid/os/Bundle;)V

    iget-object v0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "Saving instance state"

    invoke-virtual {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const-string v0, "OPERATION_ID_STATE"

    iget-wide v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mOperationId:J

    invoke-virtual {p1, v0, v1, v2}, Landroid/os/Bundle;->putLong(Ljava/lang/String;J)V

    const-string v0, "CUSTOM_TABS_IN_PROGRESS_STATE"

    iget-boolean v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mCustomTabsInProgress:Z

    invoke-virtual {p1, v0, v1}, Landroid/os/Bundle;->putBoolean(Ljava/lang/String;Z)V

    const-string v0, "SHARED_BROWSER_USED_STATE"

    iget-boolean v1, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mSharedBrowserUsed:Z

    invoke-virtual {p1, v0, v1}, Landroid/os/Bundle;->putBoolean(Ljava/lang/String;Z)V

    const-string v0, "BROWSER_INFO_STATE"

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity;->mBrowserInfo:Ljava/lang/String;

    invoke-virtual {p1, v0, p0}, Landroid/os/Bundle;->putString(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method
