.class public Lcom/microsoft/xbox/telemetry/utc/PageAction;
.super Lcom/microsoft/xbox/telemetry/utc/CommonData;


# static fields
.field private static final PAGEACTIONVERSION:I = 0x1


# instance fields
.field public actionName:Ljava/lang/String;

.field public pageName:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .locals 1

    const/4 v0, 0x1

    invoke-direct {p0, v0}, Lcom/microsoft/xbox/telemetry/utc/CommonData;-><init>(I)V

    return-void
.end method
