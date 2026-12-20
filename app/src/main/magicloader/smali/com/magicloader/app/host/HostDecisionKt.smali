.class public final Lcom/magicloader/app/host/HostDecisionKt;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nHostDecision.kt\nKotlin\n*S Kotlin\n*F\n+ 1 HostDecision.kt\ncom/magicloader/app/host/HostDecisionKt\n+ 2 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,41:1\n2746#2,3:42\n*S KotlinDebug\n*F\n+ 1 HostDecision.kt\ncom/magicloader/app/host/HostDecisionKt\n*L\n35#1:42,3\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u001c\n\u0000\n\u0002\u0010\u000e\n\u0002\u0008\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0000\u001a\u001a\u0010\u0004\u001a\u00020\u00052\u0008\u0010\u0006\u001a\u0004\u0018\u00010\u00072\u0008\u0008\u0002\u0010\u0008\u001a\u00020\t\"\u000e\u0010\u0000\u001a\u00020\u0001X\u0086T\u00a2\u0006\u0002\n\u0000\"\u000e\u0010\u0002\u001a\u00020\u0001X\u0086T\u00a2\u0006\u0002\n\u0000\"\u000e\u0010\u0003\u001a\u00020\u0001X\u0082T\u00a2\u0006\u0002\n\u0000\u00a8\u0006\n"
    }
    d2 = {
        "PLAY_STORE_INSTALLER",
        "",
        "MOJANG_SIGNER_SHA256",
        "ARM64",
        "decideHost",
        "Lcom/magicloader/app/host/HostDecision;",
        "install",
        "Lcom/magicloader/app/host/InstallSnapshot;",
        "allowUnofficial",
        "",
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


# static fields
.field private static final ARM64:Ljava/lang/String; = "arm64"

.field public static final MOJANG_SIGNER_SHA256:Ljava/lang/String; = "31be40096f931cd7f11d5e262d2b2c437c44385fb4ecbc1013d95a7435816f9c"

.field public static final PLAY_STORE_INSTALLER:Ljava/lang/String; = "com.android.vending"


# direct methods
.method public static final decideHost(Lcom/magicloader/app/host/InstallSnapshot;Z)Lcom/magicloader/app/host/HostDecision;
    .locals 6

    if-nez p0, :cond_0

    sget-object p0, Lcom/magicloader/app/host/HostDecision$NotInstalled;->INSTANCE:Lcom/magicloader/app/host/HostDecision$NotInstalled;

    check-cast p0, Lcom/magicloader/app/host/HostDecision;

    return-object p0

    :cond_0
    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getSplitDirs()Ljava/util/List;

    move-result-object v0

    check-cast v0, Ljava/util/Collection;

    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getNativeLibraryDir()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Lkotlin/collections/CollectionsKt;->plus(Ljava/util/Collection;Ljava/lang/Object;)Ljava/util/List;

    move-result-object v0

    check-cast v0, Ljava/util/Collection;

    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getSourceDir()Ljava/lang/String;

    move-result-object v1

    invoke-static {v0, v1}, Lkotlin/collections/CollectionsKt;->plus(Ljava/util/Collection;Ljava/lang/Object;)Ljava/util/List;

    move-result-object v0

    check-cast v0, Ljava/lang/Iterable;

    instance-of v1, v0, Ljava/util/Collection;

    if-eqz v1, :cond_1

    move-object v1, v0

    check-cast v1, Ljava/util/Collection;

    invoke-interface {v1}, Ljava/util/Collection;->isEmpty()Z

    move-result v1

    if-eqz v1, :cond_1

    goto :goto_0

    :cond_1
    invoke-interface {v0}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_2
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_6

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/lang/String;

    check-cast v1, Ljava/lang/CharSequence;

    const-string v2, "arm64"

    check-cast v2, Ljava/lang/CharSequence;

    const/4 v3, 0x2

    const/4 v4, 0x0

    const/4 v5, 0x0

    invoke-static {v1, v2, v5, v3, v4}, Lkotlin/text/StringsKt;->contains$default(Ljava/lang/CharSequence;Ljava/lang/CharSequence;ZILjava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_2

    if-eqz p1, :cond_3

    new-instance p1, Lcom/magicloader/app/host/HostDecision$Ready;

    invoke-direct {p1, p0}, Lcom/magicloader/app/host/HostDecision$Ready;-><init>(Lcom/magicloader/app/host/InstallSnapshot;)V

    check-cast p1, Lcom/magicloader/app/host/HostDecision;

    return-object p1

    :cond_3
    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getSignerDigests()Ljava/util/List;

    move-result-object p1

    const-string v0, "31be40096f931cd7f11d5e262d2b2c437c44385fb4ecbc1013d95a7435816f9c"

    invoke-static {v0}, Lkotlin/collections/CollectionsKt;->listOf(Ljava/lang/Object;)Ljava/util/List;

    move-result-object v0

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_4

    new-instance p1, Lcom/magicloader/app/host/HostDecision$NotGenuine;

    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getSignerDigests()Ljava/util/List;

    move-result-object p0

    invoke-direct {p1, p0}, Lcom/magicloader/app/host/HostDecision$NotGenuine;-><init>(Ljava/util/List;)V

    check-cast p1, Lcom/magicloader/app/host/HostDecision;

    return-object p1

    :cond_4
    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getInstaller()Ljava/lang/String;

    move-result-object p1

    const-string v0, "com.android.vending"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_5

    new-instance p1, Lcom/magicloader/app/host/HostDecision$NotFromPlay;

    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getInstaller()Ljava/lang/String;

    move-result-object p0

    invoke-direct {p1, p0}, Lcom/magicloader/app/host/HostDecision$NotFromPlay;-><init>(Ljava/lang/String;)V

    check-cast p1, Lcom/magicloader/app/host/HostDecision;

    return-object p1

    :cond_5
    new-instance p1, Lcom/magicloader/app/host/HostDecision$Ready;

    invoke-direct {p1, p0}, Lcom/magicloader/app/host/HostDecision$Ready;-><init>(Lcom/magicloader/app/host/InstallSnapshot;)V

    check-cast p1, Lcom/magicloader/app/host/HostDecision;

    return-object p1

    :cond_6
    :goto_0
    new-instance p1, Lcom/magicloader/app/host/HostDecision$WrongAbi;

    invoke-virtual {p0}, Lcom/magicloader/app/host/InstallSnapshot;->getNativeLibraryDir()Ljava/lang/String;

    move-result-object p0

    invoke-direct {p1, p0}, Lcom/magicloader/app/host/HostDecision$WrongAbi;-><init>(Ljava/lang/String;)V

    check-cast p1, Lcom/magicloader/app/host/HostDecision;

    return-object p1
.end method

.method public static synthetic decideHost$default(Lcom/magicloader/app/host/InstallSnapshot;ZILjava/lang/Object;)Lcom/magicloader/app/host/HostDecision;
    .locals 0

    and-int/lit8 p2, p2, 0x2

    if-eqz p2, :cond_0

    const/4 p1, 0x0

    :cond_0
    invoke-static {p0, p1}, Lcom/magicloader/app/host/HostDecisionKt;->decideHost(Lcom/magicloader/app/host/InstallSnapshot;Z)Lcom/magicloader/app/host/HostDecision;

    move-result-object p0

    return-object p0
.end method
