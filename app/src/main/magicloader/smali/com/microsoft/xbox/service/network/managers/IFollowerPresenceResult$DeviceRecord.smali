.class public Lcom/microsoft/xbox/service/network/managers/IFollowerPresenceResult$DeviceRecord;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/service/network/managers/IFollowerPresenceResult;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x9
    name = "DeviceRecord"
.end annotation


# instance fields
.field public titles:Ljava/util/ArrayList;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/ArrayList<",
            "Lcom/microsoft/xbox/service/network/managers/IFollowerPresenceResult$TitleRecord;",
            ">;"
        }
    .end annotation
.end field

.field public type:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public isXbox360()Z
    .locals 1

    const-string v0, "Xbox360"

    iget-object p0, p0, Lcom/microsoft/xbox/service/network/managers/IFollowerPresenceResult$DeviceRecord;->type:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method public isXboxOne()Z
    .locals 1

    const-string v0, "XboxOne"

    iget-object p0, p0, Lcom/microsoft/xbox/service/network/managers/IFollowerPresenceResult$DeviceRecord;->type:Ljava/lang/String;

    invoke-virtual {v0, p0}, Ljava/lang/String;->equalsIgnoreCase(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method
