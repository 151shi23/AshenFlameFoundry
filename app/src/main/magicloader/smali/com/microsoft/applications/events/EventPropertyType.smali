.class final enum Lcom/microsoft/applications/events/EventPropertyType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/EventPropertyType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_BOOLEAN:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_DOUBLE:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_DOUBLE_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_GUID:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_GUID_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_LONG:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_LONG_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_STRING:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_STRING_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

.field public static final enum TYPE_TIME:Lcom/microsoft/applications/events/EventPropertyType;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/EventPropertyType;
    .locals 10

    sget-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_STRING:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v1, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_LONG:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v2, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_DOUBLE:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v3, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_TIME:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v4, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_BOOLEAN:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v5, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_GUID:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v6, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_STRING_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v7, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_LONG_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v8, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_DOUBLE_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    sget-object v9, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_GUID_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    filled-new-array/range {v0 .. v9}, [Lcom/microsoft/applications/events/EventPropertyType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_STRING"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_STRING:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_LONG"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_LONG:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_DOUBLE"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_DOUBLE:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_TIME"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_TIME:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_BOOLEAN"

    const/4 v2, 0x4

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_BOOLEAN:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_GUID"

    const/4 v2, 0x5

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_GUID:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_STRING_ARRAY"

    const/4 v2, 0x6

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_STRING_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_LONG_ARRAY"

    const/4 v2, 0x7

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_LONG_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_DOUBLE_ARRAY"

    const/16 v2, 0x8

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_DOUBLE_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    new-instance v0, Lcom/microsoft/applications/events/EventPropertyType;

    const-string v1, "TYPE_GUID_ARRAY"

    const/16 v2, 0x9

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/EventPropertyType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_GUID_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    invoke-static {}, Lcom/microsoft/applications/events/EventPropertyType;->$values()[Lcom/microsoft/applications/events/EventPropertyType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/EventPropertyType;->$VALUES:[Lcom/microsoft/applications/events/EventPropertyType;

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

    iput p3, p0, Lcom/microsoft/applications/events/EventPropertyType;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/EventPropertyType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/EventPropertyType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/EventPropertyType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/EventPropertyType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/EventPropertyType;->$VALUES:[Lcom/microsoft/applications/events/EventPropertyType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/EventPropertyType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/EventPropertyType;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/EventPropertyType;->m_value:I

    return p0
.end method
