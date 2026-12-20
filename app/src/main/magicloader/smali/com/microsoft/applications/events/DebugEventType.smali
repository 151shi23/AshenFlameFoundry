.class public final enum Lcom/microsoft/applications/events/DebugEventType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/DebugEventType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_ADDED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_CACHED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_COMPRESS_FAILED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_CONN_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_FILTERED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_HTTP_ERROR:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_HTTP_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_HTTP_OK:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_HTTP_STATE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_AGGRMETR:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_EVENT:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_LIFECYCLE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_PAGEACTION:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_PAGEVIEW:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_SAMPLEMETR:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_SESSION:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_TRACE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_LOG_USERSTATE:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_NET_CHANGED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_REJECTED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SENDING:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SEND_FAILED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SEND_RETRY:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SEND_RETRY_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SEND_SKIP_UTC_REGISTRATION:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_SENT:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_STORAGE_FAILED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_STORAGE_FULL:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_TICKET_EXPIRED:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_UNKNOWN:Lcom/microsoft/applications/events/DebugEventType;

.field public static final enum EVT_UNKNOWN_HOST:Lcom/microsoft/applications/events/DebugEventType;

.field static final eventMap:Ljava/util/TreeMap;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/TreeMap<",
            "Ljava/lang/Long;",
            "Lcom/microsoft/applications/events/DebugEventType;",
            ">;"
        }
    .end annotation
.end field


# instance fields
.field private final value:J


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/DebugEventType;
    .locals 34

    sget-object v1, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_EVENT:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v2, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_LIFECYCLE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v3, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v4, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_PAGEVIEW:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v5, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_PAGEACTION:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v6, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_SAMPLEMETR:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v7, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_AGGRMETR:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v8, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_TRACE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v9, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_USERSTATE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v10, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_SESSION:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v11, Lcom/microsoft/applications/events/DebugEventType;->EVT_ADDED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v12, Lcom/microsoft/applications/events/DebugEventType;->EVT_CACHED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v13, Lcom/microsoft/applications/events/DebugEventType;->EVT_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v14, Lcom/microsoft/applications/events/DebugEventType;->EVT_FILTERED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v15, Lcom/microsoft/applications/events/DebugEventType;->EVT_SENT:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v16, Lcom/microsoft/applications/events/DebugEventType;->EVT_SENDING:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v17, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v18, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_RETRY:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v19, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_RETRY_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v20, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_SKIP_UTC_REGISTRATION:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v21, Lcom/microsoft/applications/events/DebugEventType;->EVT_REJECTED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v22, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_STATE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v23, Lcom/microsoft/applications/events/DebugEventType;->EVT_CONN_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v24, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v25, Lcom/microsoft/applications/events/DebugEventType;->EVT_COMPRESS_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v26, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN_HOST:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v27, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_ERROR:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v28, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_OK:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v29, Lcom/microsoft/applications/events/DebugEventType;->EVT_NET_CHANGED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v30, Lcom/microsoft/applications/events/DebugEventType;->EVT_STORAGE_FULL:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v31, Lcom/microsoft/applications/events/DebugEventType;->EVT_STORAGE_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v32, Lcom/microsoft/applications/events/DebugEventType;->EVT_TICKET_EXPIRED:Lcom/microsoft/applications/events/DebugEventType;

    sget-object v33, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN:Lcom/microsoft/applications/events/DebugEventType;

    filled-new-array/range {v1 .. v33}, [Lcom/microsoft/applications/events/DebugEventType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 7

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const-wide/32 v1, 0x1000000

    const-string v3, "EVT_LOG_EVENT"

    const/4 v4, 0x0

    invoke-direct {v0, v3, v4, v1, v2}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_EVENT:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x1

    const-wide/32 v2, 0x1000001

    const-string v5, "EVT_LOG_LIFECYCLE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_LIFECYCLE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x2

    const-wide/32 v2, 0x1000002

    const-string v5, "EVT_LOG_FAILURE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x3

    const-wide/32 v2, 0x1000004

    const-string v5, "EVT_LOG_PAGEVIEW"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_PAGEVIEW:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x4

    const-wide/32 v2, 0x1000005

    const-string v5, "EVT_LOG_PAGEACTION"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_PAGEACTION:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x5

    const-wide/32 v2, 0x1000006

    const-string v5, "EVT_LOG_SAMPLEMETR"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_SAMPLEMETR:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x6

    const-wide/32 v2, 0x1000007

    const-string v5, "EVT_LOG_AGGRMETR"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_AGGRMETR:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/4 v1, 0x7

    const-wide/32 v2, 0x1000008

    const-string v5, "EVT_LOG_TRACE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_TRACE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x8

    const-wide/32 v2, 0x1000009

    const-string v5, "EVT_LOG_USERSTATE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_USERSTATE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x9

    const-wide/32 v2, 0x100000a

    const-string v5, "EVT_LOG_SESSION"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_LOG_SESSION:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0xa

    const-wide/32 v2, 0x1001000

    const-string v5, "EVT_ADDED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_ADDED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0xb

    const-wide/32 v2, 0x2000000

    const-string v5, "EVT_CACHED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_CACHED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0xc

    const-wide/32 v2, 0x3000000

    const-string v5, "EVT_DROPPED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0xd

    const-wide/32 v2, 0x3000001

    const-string v5, "EVT_FILTERED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_FILTERED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const-string v1, "EVT_SENT"

    const/16 v2, 0xe

    const-wide/32 v5, 0x4000000

    invoke-direct {v0, v1, v2, v5, v6}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SENT:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const-string v1, "EVT_SENDING"

    const/16 v2, 0xf

    invoke-direct {v0, v1, v2, v5, v6}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SENDING:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x10

    const-wide/32 v2, 0x4000001

    const-string v5, "EVT_SEND_FAILED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x11

    const-wide/32 v2, 0x4000002

    const-string v5, "EVT_SEND_RETRY"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_RETRY:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x12

    const-wide/32 v2, 0x4000003

    const-string v5, "EVT_SEND_RETRY_DROPPED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_RETRY_DROPPED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x13

    const-wide/32 v2, 0x4000004

    const-string v5, "EVT_SEND_SKIP_UTC_REGISTRATION"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_SEND_SKIP_UTC_REGISTRATION:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x14

    const-wide/32 v2, 0x5000000

    const-string v5, "EVT_REJECTED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_REJECTED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x15

    const-wide/32 v2, 0x9000000

    const-string v5, "EVT_HTTP_STATE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_STATE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x16

    const-wide/32 v2, 0xa000000

    const-string v5, "EVT_CONN_FAILURE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_CONN_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x17

    const-wide/32 v2, 0xa000001

    const-string v5, "EVT_HTTP_FAILURE"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_FAILURE:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x18

    const-wide/32 v2, 0xa000002

    const-string v5, "EVT_COMPRESS_FAILED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_COMPRESS_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x19

    const-wide/32 v2, 0xa000003

    const-string v5, "EVT_UNKNOWN_HOST"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN_HOST:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1a

    const-wide/32 v2, 0xb000000

    const-string v5, "EVT_HTTP_ERROR"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_ERROR:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1b

    const-wide/32 v2, 0xc000000

    const-string v5, "EVT_HTTP_OK"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_HTTP_OK:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1c

    const-wide/32 v2, 0xd000000

    const-string v5, "EVT_NET_CHANGED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_NET_CHANGED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1d

    const-wide/32 v2, 0xe000000

    const-string v5, "EVT_STORAGE_FULL"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_STORAGE_FULL:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1e

    const-wide/32 v2, 0xe000001

    const-string v5, "EVT_STORAGE_FAILED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_STORAGE_FAILED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x1f

    const-wide/32 v2, 0xf000000

    const-string v5, "EVT_TICKET_EXPIRED"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_TICKET_EXPIRED:Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Lcom/microsoft/applications/events/DebugEventType;

    const/16 v1, 0x20

    const-wide v2, 0xdeadbeefL

    const-string v5, "EVT_UNKNOWN"

    invoke-direct {v0, v5, v1, v2, v3}, Lcom/microsoft/applications/events/DebugEventType;-><init>(Ljava/lang/String;IJ)V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->EVT_UNKNOWN:Lcom/microsoft/applications/events/DebugEventType;

    invoke-static {}, Lcom/microsoft/applications/events/DebugEventType;->$values()[Lcom/microsoft/applications/events/DebugEventType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->$VALUES:[Lcom/microsoft/applications/events/DebugEventType;

    new-instance v0, Ljava/util/TreeMap;

    invoke-direct {v0}, Ljava/util/TreeMap;-><init>()V

    sput-object v0, Lcom/microsoft/applications/events/DebugEventType;->eventMap:Ljava/util/TreeMap;

    invoke-static {}, Lcom/microsoft/applications/events/DebugEventType;->values()[Lcom/microsoft/applications/events/DebugEventType;

    move-result-object v0

    array-length v1, v0

    :goto_0
    if-ge v4, v1, :cond_0

    aget-object v2, v0, v4

    sget-object v3, Lcom/microsoft/applications/events/DebugEventType;->eventMap:Ljava/util/TreeMap;

    invoke-virtual {v2}, Lcom/microsoft/applications/events/DebugEventType;->value()J

    move-result-wide v5

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v5

    invoke-virtual {v3, v5, v2}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v4, v4, 0x1

    goto :goto_0

    :cond_0
    return-void
.end method

.method private constructor <init>(Ljava/lang/String;IJ)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000,
            0x0
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(J)V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput-wide p3, p0, Lcom/microsoft/applications/events/DebugEventType;->value:J

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/DebugEventType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/DebugEventType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/DebugEventType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/DebugEventType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/DebugEventType;->$VALUES:[Lcom/microsoft/applications/events/DebugEventType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/DebugEventType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/DebugEventType;

    return-object v0
.end method


# virtual methods
.method public value()J
    .locals 2

    iget-wide v0, p0, Lcom/microsoft/applications/events/DebugEventType;->value:J

    return-wide v0
.end method
