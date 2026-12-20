.class public final synthetic Lcom/microsoft/xbox/telemetry/helpers/UTCReportUser$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/microsoft/xbox/telemetry/helpers/UTCEventTracker$UTCEventDelegate;


# instance fields
.field public final synthetic f$0:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xbox/telemetry/helpers/UTCReportUser$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final call()V
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/telemetry/helpers/UTCReportUser$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    invoke-static {p0}, Lcom/microsoft/xbox/telemetry/helpers/UTCReportUser;->lambda$trackReportView$0(Ljava/lang/String;)V

    return-void
.end method
