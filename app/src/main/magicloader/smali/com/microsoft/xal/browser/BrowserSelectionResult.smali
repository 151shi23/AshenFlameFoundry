.class public Lcom/microsoft/xal/browser/BrowserSelectionResult;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;
    }
.end annotation


# instance fields
.field private final m_defaultBrowserInfo:Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

.field private final m_notes:Ljava/lang/String;

.field private final m_useCustomTabs:Z


# direct methods
.method constructor <init>(Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;Ljava/lang/String;Z)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_defaultBrowserInfo:Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    iput-object p2, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_notes:Ljava/lang/String;

    iput-boolean p3, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_useCustomTabs:Z

    return-void
.end method


# virtual methods
.method public packageName()Ljava/lang/String;
    .locals 1

    iget-boolean v0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_useCustomTabs:Z

    if-eqz v0, :cond_0

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_defaultBrowserInfo:Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->packageName:Ljava/lang/String;

    return-object p0

    :cond_0
    const/4 p0, 0x0

    return-object p0
.end method

.method public toString()Ljava/lang/String;
    .locals 4

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget-boolean v1, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_useCustomTabs:Z

    if-eqz v1, :cond_0

    const-string v1, "CT"

    goto :goto_0

    :cond_0
    const-string v1, "WK"

    :goto_0
    iget-object v2, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_defaultBrowserInfo:Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    iget-object v2, v2, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->packageName:Ljava/lang/String;

    iget-object v3, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_notes:Ljava/lang/String;

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult;->m_defaultBrowserInfo:Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;

    iget-object p0, p0, Lcom/microsoft/xal/browser/BrowserSelectionResult$BrowserInfo;->versionName:Ljava/lang/String;

    filled-new-array {v1, v2, v3, p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string v1, "%s-%s-%s::%s"

    invoke-static {v0, v1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method
