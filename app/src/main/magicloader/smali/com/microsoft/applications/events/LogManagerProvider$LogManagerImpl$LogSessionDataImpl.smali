.class public Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/microsoft/applications/events/LogSessionData;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0xc
    name = "LogSessionDataImpl"
.end annotation


# instance fields
.field private final m_first_time:J

.field private final m_uuid:Ljava/lang/String;


# direct methods
.method protected constructor <init>()V
    .locals 2

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const-wide/16 v0, 0x0

    iput-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;->m_first_time:J

    const/4 v0, 0x0

    iput-object v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;->m_uuid:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public getSessionFirstTime()J
    .locals 2

    invoke-static {p0}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    const-wide/16 v0, 0x0

    return-wide v0
.end method

.method public getSessionSDKUid()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;->m_uuid:Ljava/lang/String;

    return-object p0
.end method
