.class final enum Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/telemetry/utc/CommonData;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x401a
    name = "NetworkType"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

.field public static final enum CELLULAR:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

.field public static final enum UNKNOWN:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

.field public static final enum WIFI:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

.field public static final enum WIRED:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;


# instance fields
.field private value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;
    .locals 4

    sget-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->UNKNOWN:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    sget-object v1, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->WIFI:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    sget-object v2, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->CELLULAR:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    sget-object v3, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->WIRED:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    filled-new-array {v0, v1, v2, v3}, [Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    const-string v1, "UNKNOWN"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->UNKNOWN:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    new-instance v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    const-string v1, "WIFI"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->WIFI:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    new-instance v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    const-string v1, "CELLULAR"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->CELLULAR:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    new-instance v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    const-string v1, "WIRED"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->WIRED:Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    invoke-static {}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->$values()[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->$VALUES:[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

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

    const/4 p1, 0x0

    iput p1, p0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->value:I

    invoke-virtual {p0, p3}, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->setValue(I)V

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;
    .locals 1

    sget-object v0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->$VALUES:[Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    invoke-virtual {v0}, [Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;

    return-object v0
.end method


# virtual methods
.method public getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->value:I

    return p0
.end method

.method public setValue(I)V
    .locals 0

    iput p1, p0, Lcom/microsoft/xbox/telemetry/utc/CommonData$NetworkType;->value:I

    return-void
.end method
