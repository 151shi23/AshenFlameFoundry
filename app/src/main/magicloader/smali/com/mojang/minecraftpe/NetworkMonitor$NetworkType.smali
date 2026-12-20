.class final enum Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/mojang/minecraftpe/NetworkMonitor;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x401a
    name = "NetworkType"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

.field public static final enum Cable:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

.field public static final enum Other:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

.field public static final enum Wifi:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;


# direct methods
.method private static synthetic $values()[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;
    .locals 3

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Cable:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    sget-object v1, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Wifi:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    sget-object v2, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Other:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    filled-new-array {v0, v1, v2}, [Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const-string v1, "Cable"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Cable:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    new-instance v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const-string v1, "Wifi"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Wifi:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    new-instance v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    const-string v1, "Other"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->Other:Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    invoke-static {}, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->$values()[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    move-result-object v0

    sput-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->$VALUES:[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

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

.method public static valueOf(Ljava/lang/String;)Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    return-object p0
.end method

.method public static values()[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;
    .locals 1

    sget-object v0, Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->$VALUES:[Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    invoke-virtual {v0}, [Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/mojang/minecraftpe/NetworkMonitor$NetworkType;

    return-object v0
.end method
