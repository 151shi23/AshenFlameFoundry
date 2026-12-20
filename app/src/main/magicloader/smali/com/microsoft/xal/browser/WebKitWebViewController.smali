.class public Lcom/microsoft/xal/browser/WebKitWebViewController;
.super Landroidx/appcompat/app/AppCompatActivity;


# static fields
.field public static final END_URL:Ljava/lang/String; = "END_URL"

.field public static final REQUEST_HEADER_KEYS:Ljava/lang/String; = "REQUEST_HEADER_KEYS"

.field public static final REQUEST_HEADER_VALUES:Ljava/lang/String; = "REQUEST_HEADER_VALUES"

.field public static final RESPONSE_KEY:Ljava/lang/String; = "RESPONSE"

.field public static final RESULT_FAILED:I = 0x1f76

.field public static final SHOW_TYPE:Ljava/lang/String; = "SHOW_TYPE"

.field public static final START_URL:Ljava/lang/String; = "START_URL"


# instance fields
.field private final mLogger:Lcom/microsoft/xal/logging/XalLogger;


# direct methods
.method static bridge synthetic -$$Nest$fgetmLogger(Lcom/microsoft/xal/browser/WebKitWebViewController;)Lcom/microsoft/xal/logging/XalLogger;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    return-object p0
.end method

.method public constructor <init>()V
    .locals 2

    invoke-direct {p0}, Landroidx/appcompat/app/AppCompatActivity;-><init>()V

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger;

    const-string v1, "WebKitWebViewController"

    invoke-direct {v0, v1}, Lcom/microsoft/xal/logging/XalLogger;-><init>(Ljava/lang/String;)V

    iput-object v0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    return-void
.end method

.method private deleteCookies(Ljava/lang/String;Z)V
    .locals 8

    invoke-static {}, Landroid/webkit/CookieManager;->getInstance()Landroid/webkit/CookieManager;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    if-eqz p2, :cond_0

    const-string p2, "https://"

    goto :goto_0

    :cond_0
    const-string p2, "http://"

    :goto_0
    invoke-virtual {v1, p2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p2

    invoke-virtual {p2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {v0, p2}, Landroid/webkit/CookieManager;->getCookie(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    if-eqz v1, :cond_5

    const-string v2, ";"

    invoke-virtual {v1, v2}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v1

    array-length v2, v1

    const/4 v3, 0x0

    move v4, v3

    :goto_1
    if-ge v4, v2, :cond_4

    aget-object v5, v1, v4

    const-string v6, "="

    invoke-virtual {v5, v6}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v5

    aget-object v5, v5, v3

    invoke-virtual {v5}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/String;->isEmpty()Z

    move-result v6

    if-eqz v6, :cond_1

    goto :goto_3

    :cond_1
    const-string v6, "__Host-"

    invoke-virtual {v5, v6}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    if-eqz v6, :cond_2

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v6, "=;Secure;Path=/"

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    goto :goto_2

    :cond_2
    const-string v6, "__Secure-"

    invoke-virtual {v5, v6}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v6

    const-string v7, ";Path=/"

    if-eqz v6, :cond_3

    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v6, "=;Secure;Domain="

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    goto :goto_2

    :cond_3
    new-instance v6, Ljava/lang/StringBuilder;

    invoke-direct {v6}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v6, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    const-string v6, "=;Domain="

    invoke-virtual {v5, v6}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5, v7}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    :goto_2
    invoke-virtual {v0, p2, v5}, Landroid/webkit/CookieManager;->setCookie(Ljava/lang/String;Ljava/lang/String;)V

    :goto_3
    add-int/lit8 v4, v4, 0x1

    goto :goto_1

    :cond_4
    array-length p2, v1

    if-lez p2, :cond_5

    iget-object p0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v1, "Deleted cookies for "

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Information(Ljava/lang/String;)V

    goto :goto_4

    :cond_5
    iget-object p0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    new-instance p2, Ljava/lang/StringBuilder;

    const-string v1, "No cookies found for "

    invoke-direct {p2, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Information(Ljava/lang/String;)V

    :goto_4
    invoke-virtual {v0}, Landroid/webkit/CookieManager;->flush()V

    return-void
.end method

.method private failAndFinish(Ljava/lang/String;)V
    .locals 3

    iget-object v0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "onCreate() "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {v0, p1}, Lcom/microsoft/xal/logging/XalLogger;->Error(Ljava/lang/String;)V

    iget-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    invoke-virtual {p1}, Lcom/microsoft/xal/logging/XalLogger;->Flush()V

    const/16 p1, 0x1f76

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->setResult(I)V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/WebKitWebViewController;->finish()V

    return-void
.end method


# virtual methods
.method protected onCreate(Landroid/os/Bundle;)V
    .locals 9

    const-string v8, "WebKitWebViewController onCreate ENTER"
    invoke-static {v8}, Lcom/mineways/magicloader/XalHttpLog;->trace(Ljava/lang/String;)V

    invoke-super {p0, p1}, Landroidx/appcompat/app/AppCompatActivity;->onCreate(Landroid/os/Bundle;)V

    iget-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v0, "onCreate()"

    invoke-virtual {p1, v0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/WebKitWebViewController;->getIntent()Landroid/content/Intent;

    move-result-object p1

    invoke-virtual {p1}, Landroid/content/Intent;->getExtras()Landroid/os/Bundle;

    move-result-object p1

    if-nez p1, :cond_0

    const-string p1, "No extras provided"

    invoke-direct {p0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->failAndFinish(Ljava/lang/String;)V

    return-void

    :cond_0
    const-string v0, "START_URL"

    const-string v1, ""

    invoke-virtual {p1, v0, v1}, Landroid/os/Bundle;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v2, "END_URL"

    invoke-virtual {p1, v2, v1}, Landroid/os/Bundle;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_a

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v2

    if-eqz v2, :cond_1

    goto/16 :goto_5

    :cond_1
    const-string v2, "REQUEST_HEADER_KEYS"

    invoke-virtual {p1, v2}, Landroid/os/Bundle;->getStringArray(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v2

    const-string v3, "REQUEST_HEADER_VALUES"

    invoke-virtual {p1, v3}, Landroid/os/Bundle;->getStringArray(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v3

    if-eqz v2, :cond_9

    if-eqz v3, :cond_9

    array-length v4, v2

    array-length v5, v3

    if-eq v4, v5, :cond_2

    goto/16 :goto_4

    :cond_2
    const-string v4, "SHOW_TYPE"

    invoke-virtual {p1, v4}, Landroid/os/Bundle;->getSerializable(Ljava/lang/String;)Ljava/io/Serializable;

    move-result-object p1

    check-cast p1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    sget-object v4, Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;->CookieRemoval_DEPRECATED:Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    const/4 v5, 0x0

    const/4 v6, 0x1

    if-eq p1, v4, :cond_7

    sget-object v4, Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;->CookieRemovalSkipIfSharedCredentials:Lcom/microsoft/xal/browser/BrowserLaunchActivity$ShowUrlType;

    if-ne p1, v4, :cond_3

    goto :goto_2

    :cond_3
    new-instance p1, Ljava/util/HashMap;

    invoke-direct {p1}, Ljava/util/HashMap;-><init>()V

    :goto_0
    array-length v4, v2

    if-ge v5, v4, :cond_6

    aget-object v4, v2, v5

    aget-object v7, v3, v5

    if-eqz v4, :cond_5

    invoke-virtual {v4}, Ljava/lang/String;->isEmpty()Z

    move-result v8

    if-nez v8, :cond_5

    if-eqz v7, :cond_5

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v8

    if-eqz v8, :cond_4

    goto :goto_1

    :cond_4
    invoke-interface {p1, v4, v7}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v5, v5, 0x1

    goto :goto_0

    :cond_5
    :goto_1
    const-string p1, "Received null or empty request header"

    invoke-direct {p0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->failAndFinish(Ljava/lang/String;)V

    return-void

    :cond_6
    new-instance v2, Landroid/webkit/WebView;

    invoke-direct {v2, p0}, Landroid/webkit/WebView;-><init>(Landroid/content/Context;)V

    invoke-virtual {p0, v2}, Lcom/microsoft/xal/browser/WebKitWebViewController;->setContentView(Landroid/view/View;)V

    invoke-virtual {v2}, Landroid/webkit/WebView;->getSettings()Landroid/webkit/WebSettings;

    move-result-object v3

    invoke-virtual {v3, v6}, Landroid/webkit/WebSettings;->setJavaScriptEnabled(Z)V

    new-instance v3, Lcom/microsoft/xal/browser/WebKitWebViewController$1;

    invoke-direct {v3, p0}, Lcom/microsoft/xal/browser/WebKitWebViewController$1;-><init>(Lcom/microsoft/xal/browser/WebKitWebViewController;)V

    invoke-virtual {v2, v3}, Landroid/webkit/WebView;->setWebChromeClient(Landroid/webkit/WebChromeClient;)V

    new-instance v3, Lcom/microsoft/xal/browser/WebKitWebViewController$2;

    invoke-direct {v3, p0, v1}, Lcom/microsoft/xal/browser/WebKitWebViewController$2;-><init>(Lcom/microsoft/xal/browser/WebKitWebViewController;Ljava/lang/String;)V

    invoke-virtual {v2, v3}, Landroid/webkit/WebView;->setWebViewClient(Landroid/webkit/WebViewClient;)V

    invoke-virtual {v2, v0, p1}, Landroid/webkit/WebView;->loadUrl(Ljava/lang/String;Ljava/util/Map;)V

    return-void

    :cond_7
    :goto_2
    iget-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController;->mLogger:Lcom/microsoft/xal/logging/XalLogger;

    const-string v0, "Cookie removal requested. Deleting cookies..."

    invoke-virtual {p1, v0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    const/4 p1, 0x7

    new-array v0, p1, [Ljava/lang/String;

    const-string v2, "login.live.com"

    aput-object v2, v0, v5

    const-string v2, "account.live.com"

    aput-object v2, v0, v6

    const/4 v2, 0x2

    const-string v3, "live.com"

    aput-object v3, v0, v2

    const/4 v2, 0x3

    const-string/jumbo v3, "xboxlive.com"

    aput-object v3, v0, v2

    const/4 v2, 0x4

    const-string v3, "sisu.xboxlive.com"

    aput-object v3, v0, v2

    const/4 v2, 0x5

    const-string v3, "microsoft.com"

    aput-object v3, v0, v2

    const/4 v2, 0x6

    const-string v3, "account.microsoft.com"

    aput-object v3, v0, v2

    :goto_3
    if-ge v5, p1, :cond_8

    aget-object v2, v0, v5

    invoke-direct {p0, v2, v6}, Lcom/microsoft/xal/browser/WebKitWebViewController;->deleteCookies(Ljava/lang/String;Z)V

    add-int/lit8 v5, v5, 0x1

    goto :goto_3

    :cond_8
    new-instance p1, Landroid/content/Intent;

    invoke-direct {p1}, Landroid/content/Intent;-><init>()V

    const-string v0, "RESPONSE"

    invoke-virtual {p1, v0, v1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    const/4 v0, -0x1

    invoke-virtual {p0, v0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->setResult(ILandroid/content/Intent;)V

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/WebKitWebViewController;->finish()V

    return-void

    :cond_9
    :goto_4
    const-string p1, "Request header key/value arrays have different lengths"

    invoke-direct {p0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->failAndFinish(Ljava/lang/String;)V

    return-void

    :cond_a
    :goto_5
    const-string p1, "Invalid start or end URL"

    invoke-direct {p0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->failAndFinish(Ljava/lang/String;)V

    return-void
.end method
