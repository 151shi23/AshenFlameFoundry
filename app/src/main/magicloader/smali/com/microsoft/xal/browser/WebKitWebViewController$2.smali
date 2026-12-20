.class Lcom/microsoft/xal/browser/WebKitWebViewController$2;
.super Landroid/webkit/WebViewClient;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/microsoft/xal/browser/WebKitWebViewController;->onCreate(Landroid/os/Bundle;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/microsoft/xal/browser/WebKitWebViewController;

.field final synthetic val$endUrl:Ljava/lang/String;


# direct methods
.method constructor <init>(Lcom/microsoft/xal/browser/WebKitWebViewController;Ljava/lang/String;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010
        }
        names = {
            null,
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->this$0:Lcom/microsoft/xal/browser/WebKitWebViewController;

    iput-object p2, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->val$endUrl:Ljava/lang/String;

    invoke-direct {p0}, Landroid/webkit/WebViewClient;-><init>()V

    return-void
.end method


# virtual methods
.method public onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V
    .locals 0

    invoke-super {p0, p1, p2}, Landroid/webkit/WebViewClient;->onPageFinished(Landroid/webkit/WebView;Ljava/lang/String;)V

    const/16 p0, 0x82

    invoke-virtual {p1, p0}, Landroid/webkit/WebView;->requestFocus(I)Z

    const/16 p0, 0x8

    invoke-virtual {p1, p0}, Landroid/webkit/WebView;->sendAccessibilityEvent(I)V

    const-string p0, "if (typeof window.__xal__performAccessibilityFocus === \'function\') { window.__xal__performAccessibilityFocus(); }"

    const/4 p2, 0x0

    invoke-virtual {p1, p0, p2}, Landroid/webkit/WebView;->evaluateJavascript(Ljava/lang/String;Landroid/webkit/ValueCallback;)V

    return-void
.end method

.method public shouldOverrideUrlLoading(Landroid/webkit/WebView;Ljava/lang/String;)Z
    .locals 1

    iget-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->val$endUrl:Ljava/lang/String;

    invoke-virtual {p2, p1}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result p1

    if-nez p1, :cond_0

    const/4 p0, 0x0

    return p0

    :cond_0
    iget-object p1, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->this$0:Lcom/microsoft/xal/browser/WebKitWebViewController;

    invoke-static {p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->-$$Nest$fgetmLogger(Lcom/microsoft/xal/browser/WebKitWebViewController;)Lcom/microsoft/xal/logging/XalLogger;

    move-result-object p1

    const-string v0, "Found end URL, finishing flow."

    invoke-virtual {p1, v0}, Lcom/microsoft/xal/logging/XalLogger;->Important(Ljava/lang/String;)V

    new-instance p1, Landroid/content/Intent;

    invoke-direct {p1}, Landroid/content/Intent;-><init>()V

    const-string v0, "RESPONSE"

    invoke-virtual {p1, v0, p2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    iget-object p2, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->this$0:Lcom/microsoft/xal/browser/WebKitWebViewController;

    const/4 v0, -0x1

    invoke-virtual {p2, v0, p1}, Lcom/microsoft/xal/browser/WebKitWebViewController;->setResult(ILandroid/content/Intent;)V

    iget-object p0, p0, Lcom/microsoft/xal/browser/WebKitWebViewController$2;->this$0:Lcom/microsoft/xal/browser/WebKitWebViewController;

    invoke-virtual {p0}, Lcom/microsoft/xal/browser/WebKitWebViewController;->finish()V

    const/4 p0, 0x1

    return p0
.end method
