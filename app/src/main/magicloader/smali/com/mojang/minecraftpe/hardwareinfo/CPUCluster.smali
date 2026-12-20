.class public Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Comparable;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Object;",
        "Ljava/lang/Comparable<",
        "Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;",
        ">;"
    }
.end annotation


# instance fields
.field private final bitmask:Ljava/util/BitSet;

.field private final clusterCPUs:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;"
        }
    .end annotation
.end field

.field final cpuIds:[I

.field private final maxFreq:J

.field private final minFreq:J

.field final siblingsString:Ljava/lang/String;


# direct methods
.method constructor <init>(Ljava/lang/String;Ljava/util/Set;)V
    .locals 13
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;)V"
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/BitSet;

    invoke-direct {v0}, Ljava/util/BitSet;-><init>()V

    iput-object v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    new-instance v0, Ljava/util/TreeSet;

    invoke-direct {v0, p2}, Ljava/util/TreeSet;-><init>(Ljava/util/Collection;)V

    invoke-static {v0}, Ljava/util/Collections;->unmodifiableSet(Ljava/util/Set;)Ljava/util/Set;

    move-result-object p2

    iput-object p2, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->clusterCPUs:Ljava/util/Set;

    if-nez p1, :cond_0

    const-string p1, ""

    :cond_0
    iput-object p1, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->siblingsString:Ljava/lang/String;

    invoke-interface {p2}, Ljava/util/Set;->size()I

    move-result p1

    new-array p1, p1, [I

    iput-object p1, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->cpuIds:[I

    invoke-interface {p2}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object p1

    const-wide v0, 0x7fffffffffffffffL

    const-wide/16 v2, 0x0

    const/4 p2, 0x0

    move-wide v4, v0

    move-wide v6, v2

    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v8

    if-eqz v8, :cond_2

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    iget-object v9, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->cpuIds:[I

    add-int/lit8 v10, p2, 0x1

    invoke-virtual {v8}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getCPUId()I

    move-result v11

    aput v11, v9, p2

    iget-object p2, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {v8}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getCPUMask()Ljava/util/BitSet;

    move-result-object v9

    invoke-virtual {p2, v9}, Ljava/util/BitSet;->or(Ljava/util/BitSet;)V

    invoke-virtual {v8}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getMinFrequencyHz()J

    move-result-wide v11

    cmp-long p2, v11, v2

    if-lez p2, :cond_1

    invoke-static {v4, v5, v11, v12}, Ljava/lang/Math;->min(JJ)J

    move-result-wide v4

    :cond_1
    invoke-virtual {v8}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getMaxFrequencyHz()J

    move-result-wide v8

    invoke-static {v6, v7, v8, v9}, Ljava/lang/Math;->max(JJ)J

    move-result-wide v6

    move p2, v10

    goto :goto_0

    :cond_2
    cmp-long p1, v4, v0

    if-nez p1, :cond_3

    goto :goto_1

    :cond_3
    move-wide v2, v4

    :goto_1
    iput-wide v2, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->minFreq:J

    iput-wide v6, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->maxFreq:J

    return-void
.end method


# virtual methods
.method public compareTo(Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;)I
    .locals 1

    iget-object v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {v0}, Ljava/util/BitSet;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/util/BitSet;

    iget-object p1, p1, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {v0, p1}, Ljava/util/BitSet;->xor(Ljava/util/BitSet;)V

    invoke-virtual {v0}, Ljava/util/BitSet;->length()I

    move-result p1

    const/4 v0, 0x1

    sub-int/2addr p1, v0

    if-gez p1, :cond_0

    const/4 p0, 0x0

    return p0

    :cond_0
    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {p0, p1}, Ljava/util/BitSet;->get(I)Z

    move-result p0

    if-eqz p0, :cond_1

    return v0

    :cond_1
    const/4 p0, -0x1

    return p0
.end method

.method public bridge synthetic compareTo(Ljava/lang/Object;)I
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    check-cast p1, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    invoke-virtual {p0, p1}, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->compareTo(Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;)I

    move-result p0

    return p0
.end method

.method public contains(I)Z
    .locals 0

    if-ltz p1, :cond_0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {p0, p1}, Ljava/util/BitSet;->get(I)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public equals(Ljava/lang/Object;)Z
    .locals 1

    instance-of v0, p1, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    if-eqz v0, :cond_0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    check-cast p1, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    iget-object p1, p1, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {p0, p1}, Ljava/util/BitSet;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public getCPUArray()[Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;
    .locals 1

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->clusterCPUs:Ljava/util/Set;

    const/4 v0, 0x0

    new-array v0, v0, [Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    invoke-interface {p0, v0}, Ljava/util/Set;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object p0

    check-cast p0, [Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    return-object p0
.end method

.method public getCPUIds()[I
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->cpuIds:[I

    invoke-virtual {p0}, [I->clone()Ljava/lang/Object;

    move-result-object p0

    check-cast p0, [I

    return-object p0
.end method

.method public getClusterCoreCount()I
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->clusterCPUs:Ljava/util/Set;

    invoke-interface {p0}, Ljava/util/Set;->size()I

    move-result p0

    return p0
.end method

.method public getMaxFreq()J
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->maxFreq:J

    return-wide v0
.end method

.method public getMinFreq()J
    .locals 2

    iget-wide v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->minFreq:J

    return-wide v0
.end method

.method public getSiblingsString()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->siblingsString:Ljava/lang/String;

    return-object p0
.end method

.method public hashCode()I
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;->bitmask:Ljava/util/BitSet;

    invoke-virtual {p0}, Ljava/util/BitSet;->hashCode()I

    move-result p0

    return p0
.end method
