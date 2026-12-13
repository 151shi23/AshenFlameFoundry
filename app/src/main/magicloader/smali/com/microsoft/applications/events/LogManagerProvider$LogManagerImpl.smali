.class Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/microsoft/applications/events/ILogManager;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/applications/events/LogManagerProvider;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x8
    name = "LogManagerImpl"
.end annotation

.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;
    }
.end annotation


# instance fields
.field nativeLogManager:J


# direct methods
.method private constructor <init>()V
    .locals 2

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const-wide/16 v0, 0x0

    iput-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    return-void
.end method

.method constructor <init>(J)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-wide p1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    return-void
.end method

.method private native nativeGetLogger(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)J
.end method

.method private native nativeRegisterPrivacyGuard(J)Z
.end method

.method private native nativeUnregisterPrivacyGuard(J)Z
.end method


# virtual methods
.method public addEventListener(Lcom/microsoft/applications/events/DebugEventType;Lcom/microsoft/applications/events/DebugEventListener;)V
    .locals 8

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p1}, Lcom/microsoft/applications/events/DebugEventType;->value()J

    move-result-wide v3

    iget-wide v6, p2, Lcom/microsoft/applications/events/DebugEventListener;->nativeIdentity:J

    move-object v0, p0

    move-object v5, p2

    invoke-virtual/range {v0 .. v7}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeAddEventListener(JJLcom/microsoft/applications/events/DebugEventListener;J)J

    move-result-wide p0

    iput-wide p0, v5, Lcom/microsoft/applications/events/DebugEventListener;->nativeIdentity:J

    return-void
.end method

.method public close()V
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeClose(J)V

    const-wide/16 v0, -0x1

    iput-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    return-void
.end method

.method public disableViewer()V
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeDisableViewer(J)V

    return-void
.end method

.method public flush()Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeFlush(J)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public flushAndTeardown()V
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeFlushAndTeardown(J)V

    return-void
.end method

.method public getCurrentEndpoint()Ljava/lang/String;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetCurrentEndpoint(J)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getLogConfigurationCopy()Lcom/microsoft/applications/events/ILogConfiguration;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetLogConfigurationCopy(J)Lcom/microsoft/applications/events/ILogConfiguration;

    move-result-object p0

    return-object p0
.end method

.method public getLogSessionData()Lcom/microsoft/applications/events/LogSessionData;
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;

    invoke-direct {v0}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;-><init>()V

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v1, v2, v0}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetLogSessionData(JLcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;)V

    return-object v0
.end method

.method public getLogger(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Lcom/microsoft/applications/events/ILogger;
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetLogger(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)J

    move-result-wide p0

    const-wide/16 p2, 0x0

    cmp-long p2, p0, p2

    if-eqz p2, :cond_0

    new-instance p2, Lcom/microsoft/applications/events/Logger;

    invoke-direct {p2, p0, p1}, Lcom/microsoft/applications/events/Logger;-><init>(J)V

    return-object p2

    :cond_0
    new-instance p0, Ljava/lang/NullPointerException;

    const-string p1, "Null native logger pointer"

    invoke-direct {p0, p1}, Ljava/lang/NullPointerException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method public getSemanticContext()Lcom/microsoft/applications/events/ISemanticContext;
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/SemanticContext;

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v1, v2}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetSemanticContext(J)J

    move-result-wide v1

    invoke-direct {v0, v1, v2}, Lcom/microsoft/applications/events/SemanticContext;-><init>(J)V

    return-object v0
.end method

.method public getTransmitProfileName()Ljava/lang/String;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeGetTransmitProfileName(J)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public initializeDiagnosticDataViewer(Ljava/lang/String;Ljava/lang/String;)Z
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1, p1, p2}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeInitializeDDV(JLjava/lang/String;Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method public isViewerEnabled()Z
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeIsViewerEnabled(J)Z

    move-result p0

    return p0
.end method

.method public loadTransmitProfiles(Ljava/lang/String;)Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLoadTransmitProfiles(JLjava/lang/String;)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public native nativeAddEventListener(JJLcom/microsoft/applications/events/DebugEventListener;J)J
.end method

.method protected native nativeClose(J)V
.end method

.method protected native nativeDisableViewer(J)V
.end method

.method protected native nativeFlush(J)I
.end method

.method protected native nativeFlushAndTeardown(J)V
.end method

.method protected native nativeGetCurrentEndpoint(J)Ljava/lang/String;
.end method

.method protected native nativeGetLogConfigurationCopy(J)Lcom/microsoft/applications/events/ILogConfiguration;
.end method

.method protected native nativeGetLogSessionData(JLcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl$LogSessionDataImpl;)V
.end method

.method protected native nativeGetSemanticContext(J)J
.end method

.method protected native nativeGetTransmitProfileName(J)Ljava/lang/String;
.end method

.method protected native nativeInitializeDDV(JLjava/lang/String;Ljava/lang/String;)Z
.end method

.method protected native nativeIsViewerEnabled(J)Z
.end method

.method protected native nativeLoadTransmitProfiles(JLjava/lang/String;)I
.end method

.method protected native nativePauseTransmission(J)I
.end method

.method public native nativeRemoveEventListener(JJJ)V
.end method

.method protected native nativeResetTransmitProfiles(J)I
.end method

.method protected native nativeResumeTransmission(J)I
.end method

.method protected native nativeSetContextBoolean(JLjava/lang/String;ZI)I
.end method

.method protected native nativeSetContextDate(JLjava/lang/String;Ljava/util/Date;I)I
.end method

.method protected native nativeSetContextDouble(JLjava/lang/String;DI)I
.end method

.method protected native nativeSetContextInt(JLjava/lang/String;II)I
.end method

.method protected native nativeSetContextLong(JLjava/lang/String;JI)I
.end method

.method protected native nativeSetContextString(JLjava/lang/String;Ljava/lang/String;I)I
.end method

.method protected native nativeSetContextUUID(JLjava/lang/String;Ljava/lang/String;I)I
.end method

.method protected native nativeSetLevelFilter(JI[I)V
.end method

.method protected native nativeSetTransmitProfileS(JLjava/lang/String;)I
.end method

.method protected native nativeSetTransmitProfileTP(JI)I
.end method

.method protected native nativeUploadNow(J)I
.end method

# --- 1.26.66 native 注册表补齐 ---
# LogManagerImpl 才是 1DS 的实际实现，LogManager 只是静态门面。
# RegisterNatives 按整表精确匹配，下面 10 个声明缺任意一个，
# 这个类的 native 注册就整体失败 —— Logger / XalLogger 拿不到句柄，
# XAL 的 telemetry 与日志链路全断。签名与修饰符取自 g_classes3.dex。
.method private native nativeRegisterSanitizer(J)Z
.end method

.method private native nativeRegisterSignals(J)Z
.end method

.method private native nativeUnregisterSanitizer(J)Z
.end method

.method private native nativeUnregisterSignals(J)Z
.end method

.method protected native nativeEndActivity(J)V
.end method

.method protected native nativePauseActivity(J)V
.end method

.method protected native nativeResumeActivity(J)V
.end method

.method protected native nativeSetIntTicketToken(JILjava/lang/String;)I
.end method

.method protected native nativeStartActivity(J)Z
.end method

.method protected native nativeWaitPause(J)V
.end method

.method public pauseTransmission()Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativePauseTransmission(J)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public registerPrivacyGuard()Z
    .locals 2

    invoke-static {}, Lcom/microsoft/applications/events/PrivacyGuard;->isInitialized()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-direct {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeRegisterPrivacyGuard(J)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public removeEventListener(Lcom/microsoft/applications/events/DebugEventType;Lcom/microsoft/applications/events/DebugEventListener;)V
    .locals 7

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p1}, Lcom/microsoft/applications/events/DebugEventType;->value()J

    move-result-wide v3

    iget-wide v5, p2, Lcom/microsoft/applications/events/DebugEventListener;->nativeIdentity:J

    move-object v0, p0

    invoke-virtual/range {v0 .. v6}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeRemoveEventListener(JJJ)V

    return-void
.end method

.method public resetTransmitProfiles()Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeResetTransmitProfiles(J)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public resumeTransmission()Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeResumeTransmission(J)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;DLcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 7

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p4}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v6

    move-object v0, p0

    move-object v3, p1

    move-wide v4, p2

    invoke-virtual/range {v0 .. v6}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextDouble(JLjava/lang/String;DI)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;ILcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 6

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p3}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v5

    move-object v0, p0

    move-object v3, p1

    move v4, p2

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextInt(JLjava/lang/String;II)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;JLcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 7

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p4}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v6

    move-object v0, p0

    move-object v3, p1

    move-wide v4, p2

    invoke-virtual/range {v0 .. v6}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextLong(JLjava/lang/String;JI)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;Ljava/lang/String;Lcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 6

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p3}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v5

    move-object v0, p0

    move-object v3, p1

    move-object v4, p2

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextString(JLjava/lang/String;Ljava/lang/String;I)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;Ljava/util/Date;Lcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 6

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p3}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v5

    move-object v0, p0

    move-object v3, p1

    move-object v4, p2

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextDate(JLjava/lang/String;Ljava/util/Date;I)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;Ljava/util/UUID;Lcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 6

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p2}, Ljava/util/UUID;->toString()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {p3}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v5

    move-object v0, p0

    move-object v3, p1

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextUUID(JLjava/lang/String;Ljava/lang/String;I)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setContext(Ljava/lang/String;ZLcom/microsoft/applications/events/PiiKind;)Lcom/microsoft/applications/events/Status;
    .locals 6

    iget-wide v1, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p3}, Lcom/microsoft/applications/events/PiiKind;->getValue()I

    move-result v5

    move-object v0, p0

    move-object v3, p1

    move v4, p2

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetContextBoolean(JLjava/lang/String;ZI)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setLevelFilter(I[I)V
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1, p1, p2}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetLevelFilter(JI[I)V

    return-void
.end method

.method public setTransmitProfile(Lcom/microsoft/applications/events/TransmitProfile;)Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p1}, Lcom/microsoft/applications/events/TransmitProfile;->getValue()I

    move-result p1

    invoke-virtual {p0, v0, v1, p1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetTransmitProfileTP(JI)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public setTransmitProfile(Ljava/lang/String;)Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1, p1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeSetTransmitProfileS(JLjava/lang/String;)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method

.method public unregisterPrivacyGuard()Z
    .locals 2

    invoke-static {}, Lcom/microsoft/applications/events/PrivacyGuard;->isInitialized()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-direct {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeUnregisterPrivacyGuard(J)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public uploadNow()Lcom/microsoft/applications/events/Status;
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeLogManager:J

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/LogManagerProvider$LogManagerImpl;->nativeUploadNow(J)I

    move-result p0

    invoke-static {p0}, Lcom/microsoft/applications/events/Status;->getEnum(I)Lcom/microsoft/applications/events/Status;

    move-result-object p0

    return-object p0
.end method
