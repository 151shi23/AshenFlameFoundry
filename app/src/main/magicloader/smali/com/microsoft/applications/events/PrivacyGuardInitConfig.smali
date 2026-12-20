.class public Lcom/microsoft/applications/events/PrivacyGuardInitConfig;
.super Ljava/lang/Object;


# instance fields
.field public DataContext:Lcom/microsoft/applications/events/CommonDataContext;

# 1.26.66 新增的两个开关，PrivacyGuard 的 native 注册表要求它们作为参数传入
.field public DisableAdvancedScans:Z

.field public LoggerInstance:Lcom/microsoft/applications/events/ILogger;

.field public NotificationEventName:Ljava/lang/String;

.field public ScanForUrls:Z

.field public SemanticContextNotificationEventName:Ljava/lang/String;

.field public StampEventIKeyForConcerns:Z

.field public SummaryEventName:Ljava/lang/String;

.field public UseEventFieldPrefix:Z


# direct methods
.method public constructor <init>(Lcom/microsoft/applications/events/ILogger;Lcom/microsoft/applications/events/CommonDataContext;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->UseEventFieldPrefix:Z

    iput-boolean v0, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->DisableAdvancedScans:Z

    iput-boolean v0, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->StampEventIKeyForConcerns:Z

    const/4 v0, 0x1

    iput-boolean v0, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->ScanForUrls:Z

    if-eqz p1, :cond_1

    if-eqz p2, :cond_0

    iput-object p1, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->LoggerInstance:Lcom/microsoft/applications/events/ILogger;

    iput-object p2, p0, Lcom/microsoft/applications/events/PrivacyGuardInitConfig;->DataContext:Lcom/microsoft/applications/events/CommonDataContext;

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "context cannot be null"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0

    :cond_1
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "logger cannot be null"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method
