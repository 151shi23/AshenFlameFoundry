.class public final enum Lcom/magicloader/app/host/RefreshRate;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/host/RefreshRate$Companion;
    }
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/magicloader/app/host/RefreshRate;",
        ">;"
    }
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u0012\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0000\n\u0002\u0010\u000e\n\u0002\u0008\n\u0008\u0086\u0081\u0002\u0018\u0000 \u000c2\u0008\u0012\u0004\u0012\u00020\u00000\u0001:\u0001\u000cB\u0019\u0008\u0002\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\u0004\u0008\u0005\u0010\u0006R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u0007\u0010\u0008R\u0011\u0010\u0004\u001a\u00020\u0003\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\t\u0010\u0008j\u0002\u0008\nj\u0002\u0008\u000b\u00a8\u0006\r"
    }
    d2 = {
        "Lcom/magicloader/app/host/RefreshRate;",
        "",
        "id",
        "",
        "label",
        "<init>",
        "(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;)V",
        "getId",
        "()Ljava/lang/String;",
        "getLabel",
        "HIGHEST",
        "SYSTEM",
        "Companion",
        "app_release"
    }
    k = 0x1
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# static fields
.field private static final synthetic $ENTRIES:Lkotlin/enums/EnumEntries;

.field private static final synthetic $VALUES:[Lcom/magicloader/app/host/RefreshRate;

.field public static final Companion:Lcom/magicloader/app/host/RefreshRate$Companion;

.field private static final FILE:Ljava/lang/String; = "refresh_rate"

.field public static final enum HIGHEST:Lcom/magicloader/app/host/RefreshRate;

.field public static final enum SYSTEM:Lcom/magicloader/app/host/RefreshRate;


# instance fields
.field private final id:Ljava/lang/String;

.field private final label:Ljava/lang/String;


# direct methods
.method private static final synthetic $values()[Lcom/magicloader/app/host/RefreshRate;
    .locals 2

    sget-object v0, Lcom/magicloader/app/host/RefreshRate;->HIGHEST:Lcom/magicloader/app/host/RefreshRate;

    sget-object v1, Lcom/magicloader/app/host/RefreshRate;->SYSTEM:Lcom/magicloader/app/host/RefreshRate;

    filled-new-array {v0, v1}, [Lcom/magicloader/app/host/RefreshRate;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 5

    new-instance v0, Lcom/magicloader/app/host/RefreshRate;

    const-string v1, "highest"

    const-string v2, "\u6700\u9ad8"

    const-string v3, "\u6700\u9ad8"

    const/4 v4, 0x0

    invoke-direct {v0, v3, v4, v1, v2}, Lcom/magicloader/app/host/RefreshRate;-><init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/host/RefreshRate;->HIGHEST:Lcom/magicloader/app/host/RefreshRate;

    new-instance v0, Lcom/magicloader/app/host/RefreshRate;

    const-string v1, "system"

    const-string v2, "\u7cfb\u7edf\u9ed8\u8ba4"

    const-string v3, "SYSTEM"

    const/4 v4, 0x1

    invoke-direct {v0, v3, v4, v1, v2}, Lcom/magicloader/app/host/RefreshRate;-><init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/host/RefreshRate;->SYSTEM:Lcom/magicloader/app/host/RefreshRate;

    invoke-static {}, Lcom/magicloader/app/host/RefreshRate;->$values()[Lcom/magicloader/app/host/RefreshRate;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/host/RefreshRate;->$VALUES:[Lcom/magicloader/app/host/RefreshRate;

    check-cast v0, [Ljava/lang/Enum;

    invoke-static {v0}, Lkotlin/enums/EnumEntriesKt;->enumEntries([Ljava/lang/Enum;)Lkotlin/enums/EnumEntries;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/host/RefreshRate;->$ENTRIES:Lkotlin/enums/EnumEntries;

    new-instance v0, Lcom/magicloader/app/host/RefreshRate$Companion;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Lcom/magicloader/app/host/RefreshRate$Companion;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    sput-object v0, Lcom/magicloader/app/host/RefreshRate;->Companion:Lcom/magicloader/app/host/RefreshRate$Companion;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;ILjava/lang/String;Ljava/lang/String;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ")V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput-object p3, p0, Lcom/magicloader/app/host/RefreshRate;->id:Ljava/lang/String;

    iput-object p4, p0, Lcom/magicloader/app/host/RefreshRate;->label:Ljava/lang/String;

    return-void
.end method

.method public static final current(Landroid/content/Context;)Lcom/magicloader/app/host/RefreshRate;
    .locals 1
    .annotation runtime Lkotlin/jvm/JvmStatic;
    .end annotation

    sget-object v0, Lcom/magicloader/app/host/RefreshRate;->Companion:Lcom/magicloader/app/host/RefreshRate$Companion;

    invoke-virtual {v0, p0}, Lcom/magicloader/app/host/RefreshRate$Companion;->current(Landroid/content/Context;)Lcom/magicloader/app/host/RefreshRate;

    move-result-object p0

    return-object p0
.end method

.method public static getEntries()Lkotlin/enums/EnumEntries;
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Lkotlin/enums/EnumEntries<",
            "Lcom/magicloader/app/host/RefreshRate;",
            ">;"
        }
    .end annotation

    sget-object v0, Lcom/magicloader/app/host/RefreshRate;->$ENTRIES:Lkotlin/enums/EnumEntries;

    return-object v0
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/magicloader/app/host/RefreshRate;
    .locals 1

    const-class v0, Lcom/magicloader/app/host/RefreshRate;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/magicloader/app/host/RefreshRate;

    return-object p0
.end method

.method public static values()[Lcom/magicloader/app/host/RefreshRate;
    .locals 1

    sget-object v0, Lcom/magicloader/app/host/RefreshRate;->$VALUES:[Lcom/magicloader/app/host/RefreshRate;

    invoke-virtual {v0}, Ljava/lang/Object;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/magicloader/app/host/RefreshRate;

    return-object v0
.end method


# virtual methods
.method public final getId()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/host/RefreshRate;->id:Ljava/lang/String;

    return-object p0
.end method

.method public final getLabel()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/host/RefreshRate;->label:Ljava/lang/String;

    return-object p0
.end method
