.class public Lcom/microsoft/applications/events/StorageRecord;
.super Ljava/lang/Object;


# static fields
.field public static final EventLatency_Normal:I = 0x1

.field public static final EventLatency_RealTime:I = 0x3

.field public static final EventLatency_Unspecified:I = -0x1

.field public static final EventPersistence_Normal:I = 0x1


# instance fields
.field public blob:[B

.field public id:J

.field public latency:I

.field public persistence:I

.field public reservedUntil:J

.field public retryCount:I

.field public tenantToken:Ljava/lang/String;

.field public timestamp:J


# direct methods
.method public constructor <init>(JLjava/lang/String;IIJIJ[B)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-wide p1, p0, Lcom/microsoft/applications/events/StorageRecord;->id:J

    iput-object p3, p0, Lcom/microsoft/applications/events/StorageRecord;->tenantToken:Ljava/lang/String;

    iput p4, p0, Lcom/microsoft/applications/events/StorageRecord;->latency:I

    iput p5, p0, Lcom/microsoft/applications/events/StorageRecord;->persistence:I

    iput-wide p6, p0, Lcom/microsoft/applications/events/StorageRecord;->timestamp:J

    iput p8, p0, Lcom/microsoft/applications/events/StorageRecord;->retryCount:I

    iput-wide p9, p0, Lcom/microsoft/applications/events/StorageRecord;->reservedUntil:J

    iput-object p11, p0, Lcom/microsoft/applications/events/StorageRecord;->blob:[B

    return-void
.end method
