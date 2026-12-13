.class final enum Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x401a
    name = "NavigationType"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

.field public static final enum PopAll:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

.field public static final enum PopReplace:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

.field public static final enum Push:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;


# direct methods
.method private static synthetic $values()[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;
    .locals 3

    sget-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->Push:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    sget-object v1, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->PopReplace:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    sget-object v2, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->PopAll:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    filled-new-array {v0, v1, v2}, [Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    const-string v1, "Push"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->Push:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    new-instance v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    const-string v1, "PopReplace"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->PopReplace:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    new-instance v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    const-string v1, "PopAll"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->PopAll:Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    invoke-static {}, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->$values()[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->$VALUES:[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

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

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;
    .locals 1

    sget-object v0, Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->$VALUES:[Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    invoke-virtual {v0}, [Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/xbox/xle/viewmodel/ViewModelBase$NavigationType;

    return-object v0
.end method
