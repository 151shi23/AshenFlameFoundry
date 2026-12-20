.class public final enum Lcom/microsoft/applications/events/RawActionType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/RawActionType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/RawActionType;

.field public static final enum KeyboardEnter:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum KeyboardPress:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum LButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum LButtonDown:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum LButtonUp:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MButtonDown:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MButtonUp:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MouseHover:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MouseMove:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum MouseWheel:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum Other:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum RButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum RButtonDown:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum RButtonUp:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchDoubleTap:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchFlick:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchLongPress:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchPan:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchPinch:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchRotate:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchScroll:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchTap:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum TouchZoom:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum Unknown:Lcom/microsoft/applications/events/RawActionType;

.field public static final enum Unspecified:Lcom/microsoft/applications/events/RawActionType;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/RawActionType;
    .locals 27

    sget-object v1, Lcom/microsoft/applications/events/RawActionType;->Unspecified:Lcom/microsoft/applications/events/RawActionType;

    sget-object v2, Lcom/microsoft/applications/events/RawActionType;->Unknown:Lcom/microsoft/applications/events/RawActionType;

    sget-object v3, Lcom/microsoft/applications/events/RawActionType;->Other:Lcom/microsoft/applications/events/RawActionType;

    sget-object v4, Lcom/microsoft/applications/events/RawActionType;->LButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    sget-object v5, Lcom/microsoft/applications/events/RawActionType;->LButtonDown:Lcom/microsoft/applications/events/RawActionType;

    sget-object v6, Lcom/microsoft/applications/events/RawActionType;->LButtonUp:Lcom/microsoft/applications/events/RawActionType;

    sget-object v7, Lcom/microsoft/applications/events/RawActionType;->MButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    sget-object v8, Lcom/microsoft/applications/events/RawActionType;->MButtonDown:Lcom/microsoft/applications/events/RawActionType;

    sget-object v9, Lcom/microsoft/applications/events/RawActionType;->MButtonUp:Lcom/microsoft/applications/events/RawActionType;

    sget-object v10, Lcom/microsoft/applications/events/RawActionType;->MouseHover:Lcom/microsoft/applications/events/RawActionType;

    sget-object v11, Lcom/microsoft/applications/events/RawActionType;->MouseWheel:Lcom/microsoft/applications/events/RawActionType;

    sget-object v12, Lcom/microsoft/applications/events/RawActionType;->MouseMove:Lcom/microsoft/applications/events/RawActionType;

    sget-object v13, Lcom/microsoft/applications/events/RawActionType;->RButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    sget-object v14, Lcom/microsoft/applications/events/RawActionType;->RButtonDown:Lcom/microsoft/applications/events/RawActionType;

    sget-object v15, Lcom/microsoft/applications/events/RawActionType;->RButtonUp:Lcom/microsoft/applications/events/RawActionType;

    sget-object v16, Lcom/microsoft/applications/events/RawActionType;->TouchTap:Lcom/microsoft/applications/events/RawActionType;

    sget-object v17, Lcom/microsoft/applications/events/RawActionType;->TouchDoubleTap:Lcom/microsoft/applications/events/RawActionType;

    sget-object v18, Lcom/microsoft/applications/events/RawActionType;->TouchLongPress:Lcom/microsoft/applications/events/RawActionType;

    sget-object v19, Lcom/microsoft/applications/events/RawActionType;->TouchScroll:Lcom/microsoft/applications/events/RawActionType;

    sget-object v20, Lcom/microsoft/applications/events/RawActionType;->TouchPan:Lcom/microsoft/applications/events/RawActionType;

    sget-object v21, Lcom/microsoft/applications/events/RawActionType;->TouchFlick:Lcom/microsoft/applications/events/RawActionType;

    sget-object v22, Lcom/microsoft/applications/events/RawActionType;->TouchPinch:Lcom/microsoft/applications/events/RawActionType;

    sget-object v23, Lcom/microsoft/applications/events/RawActionType;->TouchZoom:Lcom/microsoft/applications/events/RawActionType;

    sget-object v24, Lcom/microsoft/applications/events/RawActionType;->TouchRotate:Lcom/microsoft/applications/events/RawActionType;

    sget-object v25, Lcom/microsoft/applications/events/RawActionType;->KeyboardPress:Lcom/microsoft/applications/events/RawActionType;

    sget-object v26, Lcom/microsoft/applications/events/RawActionType;->KeyboardEnter:Lcom/microsoft/applications/events/RawActionType;

    filled-new-array/range {v1 .. v26}, [Lcom/microsoft/applications/events/RawActionType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 11

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "Unspecified"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->Unspecified:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "Unknown"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->Unknown:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "Other"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->Other:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "LButtonDoubleClick"

    const/4 v2, 0x3

    const/16 v3, 0xb

    invoke-direct {v0, v1, v2, v3}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->LButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "LButtonDown"

    const/4 v2, 0x4

    const/16 v4, 0xc

    invoke-direct {v0, v1, v2, v4}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->LButtonDown:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "LButtonUp"

    const/4 v2, 0x5

    const/16 v5, 0xd

    invoke-direct {v0, v1, v2, v5}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->LButtonUp:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MButtonDoubleClick"

    const/4 v2, 0x6

    const/16 v6, 0xe

    invoke-direct {v0, v1, v2, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MButtonDown"

    const/4 v2, 0x7

    const/16 v7, 0xf

    invoke-direct {v0, v1, v2, v7}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MButtonDown:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MButtonUp"

    const/16 v2, 0x8

    const/16 v8, 0x10

    invoke-direct {v0, v1, v2, v8}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MButtonUp:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MouseHover"

    const/16 v2, 0x9

    const/16 v9, 0x11

    invoke-direct {v0, v1, v2, v9}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MouseHover:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MouseWheel"

    const/16 v2, 0xa

    const/16 v10, 0x12

    invoke-direct {v0, v1, v2, v10}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MouseWheel:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "MouseMove"

    const/16 v2, 0x14

    invoke-direct {v0, v1, v3, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->MouseMove:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "RButtonDoubleClick"

    const/16 v3, 0x16

    invoke-direct {v0, v1, v4, v3}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->RButtonDoubleClick:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "RButtonDown"

    const/16 v4, 0x17

    invoke-direct {v0, v1, v5, v4}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->RButtonDown:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "RButtonUp"

    const/16 v5, 0x18

    invoke-direct {v0, v1, v6, v5}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->RButtonUp:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchTap"

    const/16 v6, 0x32

    invoke-direct {v0, v1, v7, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchTap:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchDoubleTap"

    const/16 v6, 0x33

    invoke-direct {v0, v1, v8, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchDoubleTap:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchLongPress"

    const/16 v6, 0x34

    invoke-direct {v0, v1, v9, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchLongPress:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchScroll"

    const/16 v6, 0x35

    invoke-direct {v0, v1, v10, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchScroll:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const/16 v1, 0x13

    const/16 v6, 0x36

    const-string v7, "TouchPan"

    invoke-direct {v0, v7, v1, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchPan:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchFlick"

    const/16 v6, 0x37

    invoke-direct {v0, v1, v2, v6}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchFlick:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const/16 v1, 0x15

    const/16 v2, 0x38

    const-string v6, "TouchPinch"

    invoke-direct {v0, v6, v1, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchPinch:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchZoom"

    const/16 v2, 0x39

    invoke-direct {v0, v1, v3, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchZoom:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "TouchRotate"

    const/16 v2, 0x3a

    invoke-direct {v0, v1, v4, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->TouchRotate:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const-string v1, "KeyboardPress"

    const/16 v2, 0x64

    invoke-direct {v0, v1, v5, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->KeyboardPress:Lcom/microsoft/applications/events/RawActionType;

    new-instance v0, Lcom/microsoft/applications/events/RawActionType;

    const/16 v1, 0x19

    const/16 v2, 0x65

    const-string v3, "KeyboardEnter"

    invoke-direct {v0, v3, v1, v2}, Lcom/microsoft/applications/events/RawActionType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->KeyboardEnter:Lcom/microsoft/applications/events/RawActionType;

    invoke-static {}, Lcom/microsoft/applications/events/RawActionType;->$values()[Lcom/microsoft/applications/events/RawActionType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/RawActionType;->$VALUES:[Lcom/microsoft/applications/events/RawActionType;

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

    iput p3, p0, Lcom/microsoft/applications/events/RawActionType;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/RawActionType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/RawActionType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/RawActionType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/RawActionType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/RawActionType;->$VALUES:[Lcom/microsoft/applications/events/RawActionType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/RawActionType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/RawActionType;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/RawActionType;->m_value:I

    return p0
.end method
