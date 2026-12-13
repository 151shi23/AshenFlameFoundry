.class public final Lcom/magicloader/app/pack/PackRepository$all$$inlined$sortedByDescending$1;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/util/Comparator;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/pack/PackRepository;->all(Lcom/magicloader/app/pack/PackType;)Ljava/util/List;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "<T:",
        "Ljava/lang/Object;",
        ">",
        "Ljava/lang/Object;",
        "Ljava/util/Comparator;"
    }
.end annotation

.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nComparisons.kt\nKotlin\n*S Kotlin\n*F\n+ 1 Comparisons.kt\nkotlin/comparisons/ComparisonsKt__ComparisonsKt$compareByDescending$1\n+ 2 PackRepository.kt\ncom/magicloader/app/pack/PackRepository\n*L\n1#1,328:1\n25#2:329\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    k = 0x3
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# instance fields
.field final synthetic $type$inlined:Lcom/magicloader/app/pack/PackType;


# direct methods
.method public constructor <init>(Lcom/magicloader/app/pack/PackType;)V
    .locals 0

    iput-object p1, p0, Lcom/magicloader/app/pack/PackRepository$all$$inlined$sortedByDescending$1;->$type$inlined:Lcom/magicloader/app/pack/PackType;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final compare(Ljava/lang/Object;Ljava/lang/Object;)I
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(TT;TT;)I"
        }
    .end annotation

    check-cast p2, Lcom/magicloader/app/pack/ShaderPack;

    invoke-virtual {p2}, Lcom/magicloader/app/pack/ShaderPack;->getId()Ljava/lang/String;

    move-result-object p2

    iget-object v0, p0, Lcom/magicloader/app/pack/PackRepository$all$$inlined$sortedByDescending$1;->$type$inlined:Lcom/magicloader/app/pack/PackType;

    invoke-virtual {v0}, Lcom/magicloader/app/pack/PackType;->getDefaultId()Ljava/lang/String;

    move-result-object v0

    invoke-static {p2, v0}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result p2

    invoke-static {p2}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p2

    check-cast p2, Ljava/lang/Comparable;

    check-cast p1, Lcom/magicloader/app/pack/ShaderPack;

    invoke-virtual {p1}, Lcom/magicloader/app/pack/ShaderPack;->getId()Ljava/lang/String;

    move-result-object p1

    iget-object p0, p0, Lcom/magicloader/app/pack/PackRepository$all$$inlined$sortedByDescending$1;->$type$inlined:Lcom/magicloader/app/pack/PackType;

    invoke-virtual {p0}, Lcom/magicloader/app/pack/PackType;->getDefaultId()Ljava/lang/String;

    move-result-object p0

    invoke-static {p1, p0}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result p0

    invoke-static {p0}, Ljava/lang/Boolean;->valueOf(Z)Ljava/lang/Boolean;

    move-result-object p0

    check-cast p0, Ljava/lang/Comparable;

    invoke-static {p2, p0}, Lkotlin/comparisons/ComparisonsKt;->compareValues(Ljava/lang/Comparable;Ljava/lang/Comparable;)I

    move-result p0

    return p0
.end method
