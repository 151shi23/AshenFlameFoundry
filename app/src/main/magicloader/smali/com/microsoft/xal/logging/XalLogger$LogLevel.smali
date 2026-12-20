.class public final enum Lcom/microsoft/xal/logging/XalLogger$LogLevel;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xal/logging/XalLogger;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x4019
    name = "LogLevel"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/xal/logging/XalLogger$LogLevel;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field public static final enum Error:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field public static final enum Important:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field public static final enum Information:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field public static final enum Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field public static final enum Warning:Lcom/microsoft/xal/logging/XalLogger$LogLevel;


# instance fields
.field private final letter:C

.field private final value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/xal/logging/XalLogger$LogLevel;
    .locals 5

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Error:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    sget-object v1, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Warning:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    sget-object v2, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Important:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    sget-object v3, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Information:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    sget-object v4, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    filled-new-array {v0, v1, v2, v3, v4}, [Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 5

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    const/16 v1, 0x45

    const-string v2, "Error"

    const/4 v3, 0x0

    const/4 v4, 0x1

    invoke-direct {v0, v2, v3, v4, v1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;-><init>(Ljava/lang/String;IIC)V

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Error:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    const/16 v1, 0x57

    const-string v2, "Warning"

    const/4 v3, 0x2

    invoke-direct {v0, v2, v4, v3, v1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;-><init>(Ljava/lang/String;IIC)V

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Warning:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    const/16 v1, 0x50

    const-string v2, "Important"

    const/4 v4, 0x3

    invoke-direct {v0, v2, v3, v4, v1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;-><init>(Ljava/lang/String;IIC)V

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Important:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    const/16 v1, 0x49

    const-string v2, "Information"

    const/4 v3, 0x4

    invoke-direct {v0, v2, v4, v3, v1}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;-><init>(Ljava/lang/String;IIC)V

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Information:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    new-instance v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    const/4 v1, 0x5

    const/16 v2, 0x56

    const-string v4, "Verbose"

    invoke-direct {v0, v4, v3, v1, v2}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;-><init>(Ljava/lang/String;IIC)V

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->Verbose:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-static {}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->$values()[Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->$VALUES:[Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;IIC)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000,
            0x0,
            0x0
        }
        names = {
            null,
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(IC)V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput p3, p0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->value:I

    iput-char p4, p0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->letter:C

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/xal/logging/XalLogger$LogLevel;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/xal/logging/XalLogger$LogLevel;
    .locals 1

    sget-object v0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->$VALUES:[Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {v0}, [Lcom/microsoft/xal/logging/XalLogger$LogLevel;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    return-object v0
.end method


# virtual methods
.method public ToChar()C
    .locals 0

    iget-char p0, p0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->letter:C

    return p0
.end method

.method public ToInt()I
    .locals 0

    iget p0, p0, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->value:I

    return p0
.end method
