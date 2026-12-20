.class public final enum Lcom/magicloader/app/renderer/FeatureState;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/magicloader/app/renderer/FeatureState;",
        ">;"
    }
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u0012\n\u0002\u0018\u0002\n\u0002\u0010\u0010\n\u0000\n\u0002\u0010\u000e\n\u0002\u0008\t\u0008\u0086\u0081\u0002\u0018\u00002\u0008\u0012\u0004\u0012\u00020\u00000\u0001B\u0011\u0008\u0002\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0004\u0008\u0004\u0010\u0005R\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u0006\u0010\u0007j\u0002\u0008\u0008j\u0002\u0008\tj\u0002\u0008\nj\u0002\u0008\u000b\u00a8\u0006\u000c"
    }
    d2 = {
        "Lcom/magicloader/app/renderer/FeatureState;",
        "",
        "label",
        "",
        "<init>",
        "(Ljava/lang/String;ILjava/lang/String;)V",
        "getLabel",
        "()Ljava/lang/String;",
        "Live",
        "Lab",
        "Blocked",
        "Unsupported",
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

.field private static final synthetic $VALUES:[Lcom/magicloader/app/renderer/FeatureState;

.field public static final enum Blocked:Lcom/magicloader/app/renderer/FeatureState;

.field public static final enum Lab:Lcom/magicloader/app/renderer/FeatureState;

.field public static final enum Live:Lcom/magicloader/app/renderer/FeatureState;

.field public static final enum Unsupported:Lcom/magicloader/app/renderer/FeatureState;


# instance fields
.field private final label:Ljava/lang/String;


# direct methods
.method private static final synthetic $values()[Lcom/magicloader/app/renderer/FeatureState;
    .locals 4

    sget-object v0, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v1, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Blocked:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureState;->Unsupported:Lcom/magicloader/app/renderer/FeatureState;

    filled-new-array {v0, v1, v2, v3}, [Lcom/magicloader/app/renderer/FeatureState;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 4

    new-instance v0, Lcom/magicloader/app/renderer/FeatureState;

    const/4 v1, 0x0

    const-string v2, "in game"

    const-string v3, "\u5b9e\u65f6"

    invoke-direct {v0, v3, v1, v2}, Lcom/magicloader/app/renderer/FeatureState;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    new-instance v0, Lcom/magicloader/app/renderer/FeatureState;

    const/4 v1, 0x1

    const-string v2, "lab"

    const-string v3, "\u5b9e\u9a8c\u5ba4"

    invoke-direct {v0, v3, v1, v2}, Lcom/magicloader/app/renderer/FeatureState;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    new-instance v0, Lcom/magicloader/app/renderer/FeatureState;

    const/4 v1, 0x2

    const-string v2, "blocked"

    const-string v3, "\u5df2\u963b\u6b62"

    invoke-direct {v0, v3, v1, v2}, Lcom/magicloader/app/renderer/FeatureState;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->Blocked:Lcom/magicloader/app/renderer/FeatureState;

    new-instance v0, Lcom/magicloader/app/renderer/FeatureState;

    const/4 v1, 0x3

    const-string v2, "no hw"

    const-string v3, "\u4e0d\u652f\u6301"

    invoke-direct {v0, v3, v1, v2}, Lcom/magicloader/app/renderer/FeatureState;-><init>(Ljava/lang/String;ILjava/lang/String;)V

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->Unsupported:Lcom/magicloader/app/renderer/FeatureState;

    invoke-static {}, Lcom/magicloader/app/renderer/FeatureState;->$values()[Lcom/magicloader/app/renderer/FeatureState;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->$VALUES:[Lcom/magicloader/app/renderer/FeatureState;

    check-cast v0, [Ljava/lang/Enum;

    invoke-static {v0}, Lkotlin/enums/EnumEntriesKt;->enumEntries([Ljava/lang/Enum;)Lkotlin/enums/EnumEntries;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/renderer/FeatureState;->$ENTRIES:Lkotlin/enums/EnumEntries;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;ILjava/lang/String;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput-object p3, p0, Lcom/magicloader/app/renderer/FeatureState;->label:Ljava/lang/String;

    return-void
.end method

.method public static getEntries()Lkotlin/enums/EnumEntries;
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Lkotlin/enums/EnumEntries<",
            "Lcom/magicloader/app/renderer/FeatureState;",
            ">;"
        }
    .end annotation

    sget-object v0, Lcom/magicloader/app/renderer/FeatureState;->$ENTRIES:Lkotlin/enums/EnumEntries;

    return-object v0
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/magicloader/app/renderer/FeatureState;
    .locals 1

    const-class v0, Lcom/magicloader/app/renderer/FeatureState;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/magicloader/app/renderer/FeatureState;

    return-object p0
.end method

.method public static values()[Lcom/magicloader/app/renderer/FeatureState;
    .locals 1

    sget-object v0, Lcom/magicloader/app/renderer/FeatureState;->$VALUES:[Lcom/magicloader/app/renderer/FeatureState;

    invoke-virtual {v0}, Ljava/lang/Object;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/magicloader/app/renderer/FeatureState;

    return-object v0
.end method


# virtual methods
.method public final getLabel()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/renderer/FeatureState;->label:Ljava/lang/String;

    return-object p0
.end method
