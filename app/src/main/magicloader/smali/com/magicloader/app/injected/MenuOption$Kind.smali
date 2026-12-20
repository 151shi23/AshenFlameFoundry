.class final enum Lcom/magicloader/app/injected/MenuOption$Kind;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/magicloader/app/injected/MenuOption;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x4018
    name = "Kind"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/magicloader/app/injected/MenuOption$Kind;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/magicloader/app/injected/MenuOption$Kind;

.field public static final enum CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

.field public static final enum PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

.field public static final enum SLIDER:Lcom/magicloader/app/injected/MenuOption$Kind;

.field public static final enum TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;


# direct methods
.method private static synthetic $values()[Lcom/magicloader/app/injected/MenuOption$Kind;
    .locals 4

    sget-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->SLIDER:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v2, Lcom/magicloader/app/injected/MenuOption$Kind;->TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v3, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    filled-new-array {v0, v1, v2, v3}, [Lcom/magicloader/app/injected/MenuOption$Kind;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/magicloader/app/injected/MenuOption$Kind;

    const-string v1, "SLIDER"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/magicloader/app/injected/MenuOption$Kind;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->SLIDER:Lcom/magicloader/app/injected/MenuOption$Kind;

    new-instance v0, Lcom/magicloader/app/injected/MenuOption$Kind;

    const-string v1, "CHOICE"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/magicloader/app/injected/MenuOption$Kind;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

    new-instance v0, Lcom/magicloader/app/injected/MenuOption$Kind;

    const-string v1, "TOGGLE"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/magicloader/app/injected/MenuOption$Kind;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;

    new-instance v0, Lcom/magicloader/app/injected/MenuOption$Kind;

    const-string v1, "PRESET"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2}, Lcom/magicloader/app/injected/MenuOption$Kind;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-static {}, Lcom/magicloader/app/injected/MenuOption$Kind;->$values()[Lcom/magicloader/app/injected/MenuOption$Kind;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->$VALUES:[Lcom/magicloader/app/injected/MenuOption$Kind;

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

.method public static valueOf(Ljava/lang/String;)Lcom/magicloader/app/injected/MenuOption$Kind;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object p0
.end method

.method public static values()[Lcom/magicloader/app/injected/MenuOption$Kind;
    .locals 1

    sget-object v0, Lcom/magicloader/app/injected/MenuOption$Kind;->$VALUES:[Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-virtual {v0}, [Lcom/magicloader/app/injected/MenuOption$Kind;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object v0
.end method
