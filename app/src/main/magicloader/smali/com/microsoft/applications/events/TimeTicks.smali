.class Lcom/microsoft/applications/events/TimeTicks;
.super Ljava/lang/Object;


# instance fields
.field private final ticks:J


# direct methods
.method public constructor <init>(Ljava/util/Date;)V
    .locals 4

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    if-eqz p1, :cond_0

    invoke-virtual {p1}, Ljava/util/Date;->getTime()J

    move-result-wide v0

    const-wide/16 v2, 0x2710

    mul-long/2addr v0, v2

    const-wide v2, 0x89f7ff5f7b58000L

    add-long/2addr v0, v2

    iput-wide v0, p0, Lcom/microsoft/applications/events/TimeTicks;->ticks:J

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "Date cannot be null"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method


# virtual methods
.method public getTicks()J
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/TimeTicks;->ticks:J

    return-wide v0
.end method
