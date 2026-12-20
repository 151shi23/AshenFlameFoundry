.class public abstract Lcom/magicloader/app/host/HostDecision;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/host/HostDecision$NotFromPlay;,
        Lcom/magicloader/app/host/HostDecision$NotGenuine;,
        Lcom/magicloader/app/host/HostDecision$NotInstalled;,
        Lcom/magicloader/app/host/HostDecision$Ready;,
        Lcom/magicloader/app/host/HostDecision$WrongAbi;
    }
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\"\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0008\u0007\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0000\u00086\u0018\u00002\u00020\u0001:\u0005\u0004\u0005\u0006\u0007\u0008B\t\u0008\u0004\u00a2\u0006\u0004\u0008\u0002\u0010\u0003\u0082\u0001\u0005\t\n\u000b\u000c\r\u00a8\u0006\u000e"
    }
    d2 = {
        "Lcom/magicloader/app/host/HostDecision;",
        "",
        "<init>",
        "()V",
        "NotInstalled",
        "WrongAbi",
        "NotGenuine",
        "NotFromPlay",
        "Ready",
        "Lcom/magicloader/app/host/HostDecision$NotFromPlay;",
        "Lcom/magicloader/app/host/HostDecision$NotGenuine;",
        "Lcom/magicloader/app/host/HostDecision$NotInstalled;",
        "Lcom/magicloader/app/host/HostDecision$Ready;",
        "Lcom/magicloader/app/host/HostDecision$WrongAbi;",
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


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public synthetic constructor <init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/host/HostDecision;-><init>()V

    return-void
.end method
