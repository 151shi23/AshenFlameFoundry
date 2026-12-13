.class public final enum Lcom/microsoft/applications/events/TransmitProfile;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/TransmitProfile;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/TransmitProfile;

.field public static final enum BestEffort:Lcom/microsoft/applications/events/TransmitProfile;

.field public static final enum NearRealTime:Lcom/microsoft/applications/events/TransmitProfile;

.field public static final enum RealTime:Lcom/microsoft/applications/events/TransmitProfile;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/TransmitProfile;
    .locals 3

    sget-object v0, Lcom/microsoft/applications/events/TransmitProfile;->RealTime:Lcom/microsoft/applications/events/TransmitProfile;

    sget-object v1, Lcom/microsoft/applications/events/TransmitProfile;->NearRealTime:Lcom/microsoft/applications/events/TransmitProfile;

    sget-object v2, Lcom/microsoft/applications/events/TransmitProfile;->BestEffort:Lcom/microsoft/applications/events/TransmitProfile;

    filled-new-array {v0, v1, v2}, [Lcom/microsoft/applications/events/TransmitProfile;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/TransmitProfile;

    const-string v1, "RealTime"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/TransmitProfile;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/TransmitProfile;->RealTime:Lcom/microsoft/applications/events/TransmitProfile;

    new-instance v0, Lcom/microsoft/applications/events/TransmitProfile;

    const-string v1, "NearRealTime"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/TransmitProfile;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/TransmitProfile;->NearRealTime:Lcom/microsoft/applications/events/TransmitProfile;

    new-instance v0, Lcom/microsoft/applications/events/TransmitProfile;

    const-string v1, "BestEffort"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/TransmitProfile;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/TransmitProfile;->BestEffort:Lcom/microsoft/applications/events/TransmitProfile;

    invoke-static {}, Lcom/microsoft/applications/events/TransmitProfile;->$values()[Lcom/microsoft/applications/events/TransmitProfile;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/TransmitProfile;->$VALUES:[Lcom/microsoft/applications/events/TransmitProfile;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;II)V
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
            "(I)V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput p3, p0, Lcom/microsoft/applications/events/TransmitProfile;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/TransmitProfile;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/TransmitProfile;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/TransmitProfile;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/TransmitProfile;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/TransmitProfile;->$VALUES:[Lcom/microsoft/applications/events/TransmitProfile;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/TransmitProfile;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/TransmitProfile;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/TransmitProfile;->m_value:I

    return p0
.end method
