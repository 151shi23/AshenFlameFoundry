.class public Lcom/microsoft/xboxtcui/Interop;
.super Ljava/lang/Object;


# static fields
.field private static final COMPLETED:I = 0x0

.field private static final FAILED:I = 0x1

.field private static final XBOX_APPS:[Ljava/lang/String;

.field private static final XBOX_STORE_URI:Ljava/lang/String;


# direct methods
.method static constructor <clinit>()V
    .locals 4

    const/4 v0, 0x2

    new-array v0, v0, [Ljava/lang/String;

    const-string v1, "com.microsoft.xboxone.smartglass"

    const/4 v2, 0x0

    aput-object v1, v0, v2

    const/4 v1, 0x1

    const-string v3, "com.microsoft.xboxone.smartglass.beta"

    aput-object v3, v0, v1

    sput-object v0, Lcom/microsoft/xboxtcui/Interop;->XBOX_APPS:[Ljava/lang/String;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v3, "market://details?id="

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    aget-object v0, v0, v2

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xboxtcui/Interop;->XBOX_STORE_URI:Ljava/lang/String;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static ShowAddFriends(Landroid/content/Context;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method public static ShowProfileCardUI(Landroid/app/Activity;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method public static ShowTitleAchievements(Landroid/content/Context;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method public static ShowTitleHub(Landroid/content/Context;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method public static ShowUserProfile(Landroid/content/Context;Ljava/lang/String;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method public static ShowUserSettings(Landroid/content/Context;)V
    .locals 0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->openXboxApp(Landroid/content/Context;)Z

    move-result p0

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->complete(Z)V

    return-void
.end method

.method private static complete(Z)V
    .locals 0

    xor-int/lit8 p0, p0, 0x1

    invoke-static {p0}, Lcom/microsoft/xboxtcui/Interop;->tcui_completed_callback(I)V

    return-void
.end method

.method private static openXboxApp(Landroid/content/Context;)Z
    .locals 6

    sget-object v0, Lcom/microsoft/xboxtcui/Interop;->XBOX_APPS:[Ljava/lang/String;

    array-length v1, v0

    const/4 v2, 0x0

    move v3, v2

    :goto_0
    if-ge v3, v1, :cond_1

    aget-object v4, v0, v3

    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v5

    invoke-virtual {v5, v4}, Landroid/content/pm/PackageManager;->getLaunchIntentForPackage(Ljava/lang/String;)Landroid/content/Intent;

    move-result-object v4

    if-eqz v4, :cond_0

    invoke-static {p0, v4}, Lcom/microsoft/xboxtcui/Interop;->start(Landroid/content/Context;Landroid/content/Intent;)Z

    move-result v4

    if-eqz v4, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_1
    new-instance v0, Landroid/content/Intent;

    sget-object v1, Lcom/microsoft/xboxtcui/Interop;->XBOX_STORE_URI:Ljava/lang/String;

    invoke-static {v1}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v1

    const-string v3, "android.intent.action.VIEW"

    invoke-direct {v0, v3, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    invoke-static {p0, v0}, Lcom/microsoft/xboxtcui/Interop;->start(Landroid/content/Context;Landroid/content/Intent;)Z

    return v2
.end method

.method private static start(Landroid/content/Context;Landroid/content/Intent;)Z
    .locals 1

    const/high16 v0, 0x10000000

    :try_start_0
    invoke-virtual {p1, v0}, Landroid/content/Intent;->addFlags(I)Landroid/content/Intent;

    move-result-object p1

    invoke-virtual {p0, p1}, Landroid/content/Context;->startActivity(Landroid/content/Intent;)V
    :try_end_0
    .catch Landroid/content/ActivityNotFoundException; {:try_start_0 .. :try_end_0} :catch_0

    const/4 p0, 0x1

    return p0

    :catch_0
    const/4 p0, 0x0

    return p0
.end method

.method public static native tcui_completed_callback(I)V
.end method
