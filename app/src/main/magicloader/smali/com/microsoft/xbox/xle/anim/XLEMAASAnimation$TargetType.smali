.class public final enum Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x4019
    name = "TargetType"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

.field public static final enum GridView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

.field public static final enum ListView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

.field public static final enum View:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;


# direct methods
.method private static synthetic $values()[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;
    .locals 3

    sget-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->View:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    sget-object v1, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->ListView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    sget-object v2, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->GridView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    filled-new-array {v0, v1, v2}, [Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    const-string v1, "View"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->View:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    new-instance v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    const-string v1, "ListView"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->ListView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    new-instance v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    const-string v1, "GridView"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->GridView:Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    invoke-static {}, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->$values()[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->$VALUES:[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;I)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000
        }
        names = {
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;
    .locals 1

    sget-object v0, Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->$VALUES:[Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    invoke-virtual {v0}, [Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/xbox/xle/anim/XLEMAASAnimation$TargetType;

    return-object v0
.end method
