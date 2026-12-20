.class public final enum Lcom/microsoft/applications/events/InputDeviceType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/InputDeviceType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Camera:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Keyboard:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Kinect:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Microphone:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Mouse:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Other:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Stylus:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Touch:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Unknown:Lcom/microsoft/applications/events/InputDeviceType;

.field public static final enum Unspecified:Lcom/microsoft/applications/events/InputDeviceType;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/InputDeviceType;
    .locals 10

    sget-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Unspecified:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v1, Lcom/microsoft/applications/events/InputDeviceType;->Unknown:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v2, Lcom/microsoft/applications/events/InputDeviceType;->Other:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v3, Lcom/microsoft/applications/events/InputDeviceType;->Mouse:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v4, Lcom/microsoft/applications/events/InputDeviceType;->Keyboard:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v5, Lcom/microsoft/applications/events/InputDeviceType;->Touch:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v6, Lcom/microsoft/applications/events/InputDeviceType;->Stylus:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v7, Lcom/microsoft/applications/events/InputDeviceType;->Microphone:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v8, Lcom/microsoft/applications/events/InputDeviceType;->Kinect:Lcom/microsoft/applications/events/InputDeviceType;

    sget-object v9, Lcom/microsoft/applications/events/InputDeviceType;->Camera:Lcom/microsoft/applications/events/InputDeviceType;

    filled-new-array/range {v0 .. v9}, [Lcom/microsoft/applications/events/InputDeviceType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Unspecified"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Unspecified:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Unknown"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Unknown:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Other"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Other:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Mouse"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Mouse:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Keyboard"

    const/4 v2, 0x4

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Keyboard:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Touch"

    const/4 v2, 0x5

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Touch:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Stylus"

    const/4 v2, 0x6

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Stylus:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Microphone"

    const/4 v2, 0x7

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Microphone:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Kinect"

    const/16 v2, 0x8

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Kinect:Lcom/microsoft/applications/events/InputDeviceType;

    new-instance v0, Lcom/microsoft/applications/events/InputDeviceType;

    const-string v1, "Camera"

    const/16 v2, 0x9

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/InputDeviceType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->Camera:Lcom/microsoft/applications/events/InputDeviceType;

    invoke-static {}, Lcom/microsoft/applications/events/InputDeviceType;->$values()[Lcom/microsoft/applications/events/InputDeviceType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/InputDeviceType;->$VALUES:[Lcom/microsoft/applications/events/InputDeviceType;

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

    iput p3, p0, Lcom/microsoft/applications/events/InputDeviceType;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/InputDeviceType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/InputDeviceType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/InputDeviceType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/InputDeviceType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/InputDeviceType;->$VALUES:[Lcom/microsoft/applications/events/InputDeviceType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/InputDeviceType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/InputDeviceType;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/InputDeviceType;->m_value:I

    return p0
.end method
