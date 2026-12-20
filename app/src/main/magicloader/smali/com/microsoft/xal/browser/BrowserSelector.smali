.class public Lcom/microsoft/xal/browser/BrowserSelector;
.super Ljava/lang/Object;


# static fields
.field private static final customTabsAllowedBrowsers:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    sput-object v0, Lcom/microsoft/xal/browser/BrowserSelector;->customTabsAllowedBrowsers:Ljava/util/Map;

    const-string v1, "com.android.chrome"

    const-string v2, "OJGKRT0HGZNU+LGa8F7GViztV4g="

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "org.mozilla.firefox"

    const-string v2, "kg9Idqale0pqL0zK9l99Kc4m/yw="

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "com.microsoft.emmx"

    const-string v2, "P2QOJ59jvOpxCCrn6MfvotoBTK0="

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-string v1, "com.sec.android.app.sbrowser"

    const-string v2, "nKUXDzgZGd/gRG/NqxixmhQ7MWM="

    invoke-interface {v0, v1, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static browserAllowedForCustomTabs(Landroid/content/Context;Lcom/microsoft/xal/logging/XalLogger;Ljava/lang/String;)Z
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Landroid/content/pm/PackageManager$NameNotFoundException;,
            Ljava/security/NoSuchAlgorithmException;
        }
    .end annotation

    sget-object v0, Lcom/microsoft/xal/browser/BrowserSelector;->customTabsAllowedBrowsers:Ljava/util/Map;

    invoke-interface {v0, p2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/String;

    const/4 v1, 0x0

    if-nez v0, :cond_0

    return v1

    :cond_0
    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    const/16 v2, 0x40

    invoke-virtual {p0, p2, v2}, Landroid/content/pm/PackageManager;->getPackageInfo(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;

    move-result-object p0

    iget-object v2, p0, Landroid/content/pm/PackageInfo;->signatures:[Landroid/content/pm/Signature;

    if-nez v2, :cond_1

    new-instance p0, Ljava/lang/StringBuilder;

    const-string v0, "No signatures found for package: "

    invoke-direct {p0, v0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    return v1

    :cond_1
    iget-object p0, p0, Landroid/content/pm/PackageInfo;->signatures:[Landroid/content/pm/Signature;

    array-length p1, p0

    move p2, v1

    :goto_0
    if-ge p2, p1, :cond_3

    aget-object v2, p0, p2

    invoke-static {v2}, Lcom/microsoft/xal/browser/BrowserSelector;->hashFromSignature(Landroid/content/pm/Signature;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_2

    const/4 p0, 0x1

    return p0

    :cond_2
    add-int/lit8 p2, p2, 0x1

    goto :goto_0

    :cond_3
    return v1
.end method

.method private static browserInfoImpliesNoUserDefault(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;)Z
    .locals 1

    iget v0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->versionCode:I

    if-nez v0, :cond_0

    const-string v0, "none"

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->versionName:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method private static browserSupportsCustomTabs(Landroid/content/Context;Ljava/lang/String;)Z
    .locals 3

    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.support.customtabs.action.CustomTabsService"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/pm/PackageManager;->queryIntentServices(Landroid/content/Intent;I)Ljava/util/List;

    move-result-object p0

    if-nez p0, :cond_0

    return v1

    :cond_0
    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_1
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_2

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/content/pm/ResolveInfo;

    iget-object v2, v0, Landroid/content/pm/ResolveInfo;->serviceInfo:Landroid/content/pm/ServiceInfo;

    if-eqz v2, :cond_1

    iget-object v0, v0, Landroid/content/pm/ResolveInfo;->serviceInfo:Landroid/content/pm/ServiceInfo;

    iget-object v0, v0, Landroid/content/pm/ServiceInfo;->packageName:Ljava/lang/String;

    invoke-virtual {p1, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_1

    const/4 p0, 0x1

    return p0

    :cond_2
    return v1
.end method

.method private static getUserDefaultBrowserInfo(Landroid/content/Context;Lcom/microsoft/xal/logging/XalLogger;)Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;
    .locals 5

    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v0

    new-instance v1, Landroid/content/Intent;

    const-string v2, "https://microsoft.com"

    invoke-static {v2}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object v2

    const-string v3, "android.intent.action.VIEW"

    invoke-direct {v1, v3, v2}, Landroid/content/Intent;-><init>(Ljava/lang/String;Landroid/net/Uri;)V

    const/high16 v2, 0x10000

    invoke-virtual {v0, v1, v2}, Landroid/content/pm/PackageManager;->resolveActivity(Landroid/content/Intent;I)Landroid/content/pm/ResolveInfo;

    move-result-object v0

    if-nez v0, :cond_0

    const/4 v0, 0x0

    goto :goto_0

    :cond_0
    iget-object v0, v0, Landroid/content/pm/ResolveInfo;->activityInfo:Landroid/content/pm/ActivityInfo;

    iget-object v0, v0, Landroid/content/pm/ActivityInfo;->packageName:Ljava/lang/String;

    :goto_0
    const/4 v1, 0x0

    const-string v2, "none"

    if-nez v0, :cond_1

    const-string p0, "No default browser resolved."

    invoke-virtual {p1, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    new-instance p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    invoke-direct {p0, v2, v1, v2}, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    return-object p0

    :cond_1
    const-string v3, "android"

    invoke-virtual {v0, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-eqz v4, :cond_2

    const-string p0, "System resolved as default browser."

    invoke-virtual {p1, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    new-instance p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    invoke-direct {p0, v3, v1, v2}, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    return-object p0

    :cond_2
    const/4 v2, -0x1

    :try_start_0
    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object p0

    invoke-virtual {p0, v0, v1}, Landroid/content/pm/PackageManager;->getPackageInfo(Ljava/lang/String;I)Landroid/content/pm/PackageInfo;

    move-result-object p0

    iget v2, p0, Landroid/content/pm/PackageInfo;->versionCode:I

    iget-object p0, p0, Landroid/content/pm/PackageInfo;->versionName:Ljava/lang/String;
    :try_end_0
    .catch Landroid/content/pm/PackageManager$NameNotFoundException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_1

    :catch_0
    move-exception p0

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v3, "Error in getPackageInfo(): "

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    const-string p0, "unknown"

    :goto_1
    new-instance v1, Ljava/lang/StringBuilder;

    const-string v3, "User default browser: "

    invoke-direct {v1, v3}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p1, v1}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    new-instance p1, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    invoke-direct {p1, v0, v2, p0}, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    return-object p1
.end method

.method private static hashFromSignature(Landroid/content/pm/Signature;)Ljava/lang/String;
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/NoSuchAlgorithmException;
        }
    .end annotation

    const-string v0, "SHA"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    invoke-virtual {p0}, Landroid/content/pm/Signature;->toByteArray()[B

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/security/MessageDigest;->update([B)V

    invoke-virtual {v0}, Ljava/security/MessageDigest;->digest()[B

    move-result-object p0

    const/4 v0, 0x2

    invoke-static {p0, v0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static selectBrowser(Landroid/content/Context;Z)Lcom/microsoft/xal/browser/BrowserSelectionResult;
    .locals 6

    const-string v0, "none"

    const-string v1, "BrowserSelector.selectBrowser() exception: "

    new-instance v2, Lcom/microsoft/xal/logging/XalLogger;

    const-string v3, "BrowserSelector"

    invoke-direct {v2, v3}, Lcom/microsoft/xal/logging/XalLogger;-><init>(Ljava/lang/String;)V

    const/4 v3, 0x0

    :try_start_0
    invoke-static {p0, v2}, Lcom/microsoft/xal/browser/BrowserSelector;->getUserDefaultBrowserInfo(Landroid/content/Context;Lcom/microsoft/xal/logging/XalLogger;)Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    move-result-object v4

    if-eqz p1, :cond_0

    const-string p0, "inProcRequested"

    :goto_0
    move p1, v3

    goto :goto_1

    :cond_0
    invoke-static {v4}, Lcom/microsoft/xal/browser/BrowserSelector;->browserInfoImpliesNoUserDefault(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;)Z

    move-result p1

    if-eqz p1, :cond_1

    const-string p0, "noDefault"

    goto :goto_0

    :cond_1
    iget-object p1, v4, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->packageName:Ljava/lang/String;

    invoke-static {p0, p1}, Lcom/microsoft/xal/browser/BrowserSelector;->browserSupportsCustomTabs(Landroid/content/Context;Ljava/lang/String;)Z

    move-result v5

    if-nez v5, :cond_2

    const-string p0, "Default browser does not support Custom Tabs."

    invoke-virtual {v2, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const-string p0, "CTNotSupported"

    goto :goto_0

    :cond_2
    invoke-static {p0, v2, p1}, Lcom/microsoft/xal/browser/BrowserSelector;->browserAllowedForCustomTabs(Landroid/content/Context;Lcom/microsoft/xal/logging/XalLogger;Ljava/lang/String;)Z

    move-result p0

    if-nez p0, :cond_3

    const-string p0, "Default browser supports Custom Tabs but is not explicitly allowed."

    invoke-virtual {v2, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const-string p0, "CTSupportedButNotAllowed"

    goto :goto_0

    :cond_3
    const-string p0, "Default browser supports Custom Tabs and is allowed."

    invoke-virtual {v2, p0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const-string p0, "CTSupportedAndAllowed"

    const/4 p1, 0x1

    :goto_1
    new-instance v5, Lcom/microsoft/xal/browser/BrowserSelectionResult;

    invoke-direct {v5, v4, p0, p1}, Lcom/microsoft/xal/browser/BrowserSelectionResult;-><init>(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;Ljava/lang/String;Z)V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    invoke-virtual {v2}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-object v5

    :catchall_0
    move-exception p0

    :try_start_1
    new-instance p1, Ljava/lang/StringBuilder;

    invoke-direct {p1, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/Object;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v2, p0}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    new-instance p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;

    new-instance p1, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    invoke-direct {p1, v0, v3, v0}, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    const-string v0, "Exception"

    invoke-direct {p0, p1, v0, v3}, Lcom/microsoft/xal/browser/BrowserSelectionResult;-><init>(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;Ljava/lang/String;Z)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    invoke-virtual {v2}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    return-object p0

    :catchall_1
    move-exception p0

    invoke-virtual {v2}, Lcom/microsoft/xal/logging/XalLogger;->close()V

    throw p0
.end method
