.class public Lcom/microsoft/applications/events/DebugEvent;
.super Ljava/lang/Object;


# instance fields
.field data:Ljava/lang/Object;

.field param1:J

.field param2:J

.field public seq:J

.field size:J

.field public ts:J

.field public type:Lcom/microsoft/applications/events/DebugEventType;


# direct methods
.method public constructor <init>(JJJJJLjava/lang/Object;J)V
    .locals 3

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const-wide/16 v0, 0x0

    iput-wide v0, p0, Lcom/microsoft/applications/events/DebugEvent;->seq:J

    iput-wide v0, p0, Lcom/microsoft/applications/events/DebugEvent;->ts:J

    sget-object v2, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN:Lcom/microsoft/applications/events/DebugEventType;

    iput-object v2, p0, Lcom/microsoft/applications/events/DebugEvent;->type:Lcom/microsoft/applications/events/DebugEventType;

    iput-wide v0, p0, Lcom/microsoft/applications/events/DebugEvent;->param1:J

    iput-wide v0, p0, Lcom/microsoft/applications/events/DebugEvent;->param2:J

    const/4 v2, 0x0

    iput-object v2, p0, Lcom/microsoft/applications/events/DebugEvent;->data:Ljava/lang/Object;

    iput-wide v0, p0, Lcom/microsoft/applications/events/DebugEvent;->size:J

    iput-wide p1, p0, Lcom/microsoft/applications/events/DebugEvent;->seq:J

    iput-wide p3, p0, Lcom/microsoft/applications/events/DebugEvent;->ts:J

    sget-object p1, Lcom/microsoft/applications/events/DebugEventType;->eventMap:Ljava/util/TreeMap;

    invoke-static {p5, p6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/util/TreeMap;->containsKey(Ljava/lang/Object;)Z

    move-result p1

    if-eqz p1, :cond_0

    sget-object p1, Lcom/microsoft/applications/events/DebugEventType;->eventMap:Ljava/util/TreeMap;

    invoke-static {p5, p6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Lcom/microsoft/applications/events/DebugEventType;

    iput-object p1, p0, Lcom/microsoft/applications/events/DebugEvent;->type:Lcom/microsoft/applications/events/DebugEventType;

    goto :goto_0

    :cond_0
    sget-object p1, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN:Lcom/microsoft/applications/events/DebugEventType;

    iput-object p1, p0, Lcom/microsoft/applications/events/DebugEvent;->type:Lcom/microsoft/applications/events/DebugEventType;

    :goto_0
    iput-wide p7, p0, Lcom/microsoft/applications/events/DebugEvent;->param1:J

    iput-wide p9, p0, Lcom/microsoft/applications/events/DebugEvent;->param2:J

    iput-object p11, p0, Lcom/microsoft/applications/events/DebugEvent;->data:Ljava/lang/Object;

    move-wide p1, p12

    iput-wide p1, p0, Lcom/microsoft/applications/events/DebugEvent;->size:J

    return-void
.end method
