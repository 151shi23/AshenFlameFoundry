.class public final Lcom/magicloader/app/launch/LaunchChecksKt;
.super Ljava/lang/Object;


# annotations
.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u001a\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0000\u001a\u000e\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u0003\u001a\u000e\u0010\u0004\u001a\u00020\u00052\u0006\u0010\u0006\u001a\u00020\u0007\u00a8\u0006\u0008"
    }
    d2 = {
        "checkLaunchStatus",
        "Lcom/magicloader/app/launch/LaunchStatus;",
        "context",
        "Landroid/content/Context;",
        "hostRefusal",
        "",
        "decision",
        "Lcom/magicloader/app/host/HostDecision;",
        "app_release"
    }
    k = 0x2
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# direct methods
.method public static final checkLaunchStatus(Landroid/content/Context;)Lcom/magicloader/app/launch/LaunchStatus;
    .locals 2

    const-string v0, "context"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-static {p0}, Lcom/magicloader/app/host/InstalledGameKt;->readInstalledGame(Landroid/content/Context;)Lcom/magicloader/app/host/InstallSnapshot;

    move-result-object v0

    if-nez v0, :cond_0

    sget-object p0, Lcom/magicloader/app/launch/LaunchStatus$GameMissing;->INSTANCE:Lcom/magicloader/app/launch/LaunchStatus$GameMissing;

    check-cast p0, Lcom/magicloader/app/launch/LaunchStatus;

    return-object p0

    :cond_0
    sget-object v1, Lcom/magicloader/app/host/HostTrust;->Companion:Lcom/magicloader/app/host/HostTrust$Companion;

    invoke-virtual {v1, p0}, Lcom/magicloader/app/host/HostTrust$Companion;->current(Landroid/content/Context;)Lcom/magicloader/app/host/HostTrust;

    move-result-object p0

    invoke-virtual {p0}, Lcom/magicloader/app/host/HostTrust;->getAllowsUnofficial()Z

    move-result p0

    invoke-static {v0, p0}, Lcom/magicloader/app/host/HostDecisionKt;->decideHost(Lcom/magicloader/app/host/InstallSnapshot;Z)Lcom/magicloader/app/host/HostDecision;

    move-result-object p0

    instance-of v1, p0, Lcom/magicloader/app/host/HostDecision$Ready;

    if-eqz v1, :cond_1

    new-instance p0, Lcom/magicloader/app/launch/LaunchStatus$Ready;

    invoke-virtual {v0}, Lcom/magicloader/app/host/InstallSnapshot;->getVersionName()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, v0}, Lcom/magicloader/app/launch/LaunchStatus$Ready;-><init>(Ljava/lang/String;)V

    check-cast p0, Lcom/magicloader/app/launch/LaunchStatus;

    return-object p0

    :cond_1
    new-instance v0, Lcom/magicloader/app/launch/LaunchStatus$Refused;

    invoke-static {p0}, Lcom/magicloader/app/launch/LaunchChecksKt;->hostRefusal(Lcom/magicloader/app/host/HostDecision;)Ljava/lang/String;

    move-result-object p0

    invoke-direct {v0, p0}, Lcom/magicloader/app/launch/LaunchStatus$Refused;-><init>(Ljava/lang/String;)V

    check-cast v0, Lcom/magicloader/app/launch/LaunchStatus;

    return-object v0
.end method

.method public static final hostRefusal(Lcom/magicloader/app/host/HostDecision;)Ljava/lang/String;
    .locals 2

    const-string v0, "decision"

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    sget-object v0, Lcom/magicloader/app/host/HostDecision$NotInstalled;->INSTANCE:Lcom/magicloader/app/host/HostDecision$NotInstalled;

    invoke-static {p0, v0}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_0

    const-string p0, "\u8bf7\u4ece Google Play \u5b89\u88c5 Minecraft \u57fa\u5ca9\u7248\u3002"

    return-object p0

    :cond_0
    instance-of v0, p0, Lcom/magicloader/app/host/HostDecision$WrongAbi;

    if-eqz v0, :cond_1

    const-string p0, "\u6b64 Minecraft \u5b89\u88c5\u4e0d\u542b 64 \u4f4d ARM \u5e93\u3002"

    return-object p0

    :cond_1
    instance-of v0, p0, Lcom/magicloader/app/host/HostDecision$NotGenuine;

    if-eqz v0, :cond_2

    const-string p0, "\u6b64 Minecraft \u5e76\u975e\u7531 Mojang \u7b7e\u540d\u3002\u8bf7\u5c06\u5bbf\u4e3b\u8bbe\u4e3a\"\u5141\u8bb8\u975e\u5b98\u65b9\u7248\"\u4ee5\u7ee7\u7eed\u8fd0\u884c\u3002"

    return-object p0

    :cond_2
    instance-of v0, p0, Lcom/magicloader/app/host/HostDecision$NotFromPlay;

    if-eqz v0, :cond_4

    check-cast p0, Lcom/magicloader/app/host/HostDecision$NotFromPlay;

    invoke-virtual {p0}, Lcom/magicloader/app/host/HostDecision$NotFromPlay;->getInstaller()Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_3

    const-string p0, "unknown"

    :cond_3
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u6b64 Minecraft \u5e76\u975e\u4ece Google Play \u5b89\u88c5\uff08\u5b89\u88c5\u6765\u6e90\uff1a"

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v0, "\uff09\u3002\u8bf7\u5c06\u5bbf\u4e3b\u8bbe\u4e3a\"\u5141\u8bb8\u975e\u5b98\u65b9\u7248\"\u4ee5\u7ee7\u7eed\u8fd0\u884c\u3002"

    invoke-virtual {p0, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_4
    instance-of p0, p0, Lcom/magicloader/app/host/HostDecision$Ready;

    if-eqz p0, :cond_5

    const-string p0, ""

    return-object p0

    :cond_5
    new-instance p0, Lkotlin/NoWhenBranchMatchedException;

    invoke-direct {p0}, Lkotlin/NoWhenBranchMatchedException;-><init>()V

    throw p0
.end method
