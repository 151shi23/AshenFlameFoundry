.class public final enum Lcom/microsoft/applications/events/NetworkType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/NetworkType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/NetworkType;

.field public static final enum Any:Lcom/microsoft/applications/events/NetworkType;

.field public static final enum Unknown:Lcom/microsoft/applications/events/NetworkType;

.field public static final enum WWAN:Lcom/microsoft/applications/events/NetworkType;

.field public static final enum Wifi:Lcom/microsoft/applications/events/NetworkType;

.field public static final enum Wired:Lcom/microsoft/applications/events/NetworkType;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/NetworkType;
    .locals 5

    sget-object v0, Lcom/microsoft/applications/events/NetworkType;->Any:Lcom/microsoft/applications/events/NetworkType;

    sget-object v1, Lcom/microsoft/applications/events/NetworkType;->Unknown:Lcom/microsoft/applications/events/NetworkType;

    sget-object v2, Lcom/microsoft/applications/events/NetworkType;->Wired:Lcom/microsoft/applications/events/NetworkType;

    sget-object v3, Lcom/microsoft/applications/events/NetworkType;->Wifi:Lcom/microsoft/applications/events/NetworkType;

    sget-object v4, Lcom/microsoft/applications/events/NetworkType;->WWAN:Lcom/microsoft/applications/events/NetworkType;

    filled-new-array {v0, v1, v2, v3, v4}, [Lcom/microsoft/applications/events/NetworkType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 4

    new-instance v0, Lcom/microsoft/applications/events/NetworkType;

    const/4 v1, -0x1

    const-string v2, "Any"

    const/4 v3, 0x0

    invoke-direct {v0, v2, v3, v1}, Lcom/microsoft/applications/events/NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->Any:Lcom/microsoft/applications/events/NetworkType;

    new-instance v0, Lcom/microsoft/applications/events/NetworkType;

    const-string v1, "Unknown"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v3}, Lcom/microsoft/applications/events/NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->Unknown:Lcom/microsoft/applications/events/NetworkType;

    new-instance v0, Lcom/microsoft/applications/events/NetworkType;

    const-string v1, "Wired"

    const/4 v3, 0x2

    invoke-direct {v0, v1, v3, v2}, Lcom/microsoft/applications/events/NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->Wired:Lcom/microsoft/applications/events/NetworkType;

    new-instance v0, Lcom/microsoft/applications/events/NetworkType;

    const-string v1, "Wifi"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v3}, Lcom/microsoft/applications/events/NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->Wifi:Lcom/microsoft/applications/events/NetworkType;

    new-instance v0, Lcom/microsoft/applications/events/NetworkType;

    const-string v1, "WWAN"

    const/4 v3, 0x4

    invoke-direct {v0, v1, v3, v2}, Lcom/microsoft/applications/events/NetworkType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->WWAN:Lcom/microsoft/applications/events/NetworkType;

    invoke-static {}, Lcom/microsoft/applications/events/NetworkType;->$values()[Lcom/microsoft/applications/events/NetworkType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/NetworkType;->$VALUES:[Lcom/microsoft/applications/events/NetworkType;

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

    iput p3, p0, Lcom/microsoft/applications/events/NetworkType;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/NetworkType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/NetworkType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/NetworkType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/NetworkType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/NetworkType;->$VALUES:[Lcom/microsoft/applications/events/NetworkType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/NetworkType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/NetworkType;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/NetworkType;->m_value:I

    return p0
.end method
