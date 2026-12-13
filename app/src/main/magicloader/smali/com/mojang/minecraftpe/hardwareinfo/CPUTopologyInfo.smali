.class public Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;,
        Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;
    }
.end annotation


# static fields
.field private static final CPU_LIST_VALUE_FORMAT:Ljava/util/regex/Pattern;

.field private static final SINGLETON_INSTANCE:Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;


# instance fields
.field private final clusters:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;",
            ">;"
        }
    .end annotation
.end field

.field private final cpus:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;"
        }
    .end annotation
.end field

.field private final cpusById:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/Integer;",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method public static synthetic $r8$lambda$9MH-frx_WmfqR0n5aaMvcjgExDU(Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;Ljava/util/Set;I)V
    .locals 0

    invoke-direct {p0, p1, p2}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->lambda$cpuSetFromCPUListString$0(Ljava/util/Set;I)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 1

    const-string v0, "(\\d{1,4})(?:-(\\d{1,4}))?"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->CPU_LIST_VALUE_FORMAT:Ljava/util/regex/Pattern;

    new-instance v0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;

    invoke-direct {v0}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;-><init>()V

    sput-object v0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->SINGLETON_INSTANCE:Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;

    return-void
.end method

.method private constructor <init>()V
    .locals 5

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    iput-object v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpus:Ljava/util/List;

    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    iput-object v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpusById:Ljava/util/Map;

    invoke-direct {p0}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->readCPUIds()Ljava/util/BitSet;

    move-result-object v0

    const/4 v1, 0x0

    :goto_0
    invoke-virtual {v0, v1}, Ljava/util/BitSet;->nextSetBit(I)I

    move-result v1

    if-ltz v1, :cond_0

    new-instance v2, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    invoke-direct {v2, v1}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;-><init>(I)V

    invoke-virtual {v2}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->updateCPUFreq()V

    iget-object v3, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpus:Ljava/util/List;

    invoke-interface {v3, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    iget-object v3, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpusById:Ljava/util/Map;

    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v4

    invoke-interface {v3, v4, v2}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_0
    invoke-direct {p0}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->getClustersFromSiblingCPUs()Ljava/util/Set;

    move-result-object v0

    iput-object v0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->clusters:Ljava/util/Set;

    return-void
.end method

.method private getClustersFromSiblingCPUs()Ljava/util/Set;
    .locals 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/TreeSet;

    invoke-direct {v0}, Ljava/util/TreeSet;-><init>()V

    new-instance v1, Ljava/util/TreeSet;

    iget-object v2, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpus:Ljava/util/List;

    invoke-direct {v1, v2}, Ljava/util/TreeSet;-><init>(Ljava/util/Collection;)V

    :goto_0
    invoke-interface {v1}, Ljava/util/Set;->isEmpty()Z

    move-result v2

    if-nez v2, :cond_2

    invoke-interface {v1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v2

    invoke-interface {v2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    invoke-virtual {v2}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getSiblingString()Ljava/lang/String;

    move-result-object v3

    invoke-virtual {p0, v3}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpuSetFromCPUListString(Ljava/lang/String;)Ljava/util/Set;

    move-result-object v4

    invoke-virtual {v3}, Ljava/lang/String;->isEmpty()Z

    move-result v5

    if-eqz v5, :cond_1

    invoke-interface {v1}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v5

    :cond_0
    :goto_1
    invoke-interface {v5}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_1

    invoke-interface {v5}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    invoke-virtual {v6}, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;->getSiblingString()Ljava/lang/String;

    move-result-object v7

    invoke-virtual {v7}, Ljava/lang/String;->isEmpty()Z

    move-result v7

    if-eqz v7, :cond_0

    invoke-interface {v4, v6}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    goto :goto_1

    :cond_1
    invoke-interface {v4, v1}, Ljava/util/Set;->retainAll(Ljava/util/Collection;)Z

    invoke-interface {v4, v2}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    invoke-interface {v1, v4}, Ljava/util/Set;->removeAll(Ljava/util/Collection;)Z

    new-instance v2, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    invoke-direct {v2, v3, v4}, Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;-><init>(Ljava/lang/String;Ljava/util/Set;)V

    invoke-interface {v0, v2}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    goto :goto_0

    :cond_2
    return-object v0
.end method

.method public static getInstance()Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;
    .locals 1

    sget-object v0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->SINGLETON_INSTANCE:Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;

    return-object v0
.end method

.method private synthetic lambda$cpuSetFromCPUListString$0(Ljava/util/Set;I)V
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpusById:Ljava/util/Map;

    invoke-static {p2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p2

    invoke-interface {p0, p2}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    if-eqz p0, :cond_0

    invoke-interface {p1, p0}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    :cond_0
    return-void
.end method

.method public static parseCPUListString(Ljava/lang/String;Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;)Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;
    .locals 8
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "<T::",
            "Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;",
            ">(",
            "Ljava/lang/String;",
            "TT;)TT;"
        }
    .end annotation

    if-eqz p0, :cond_5

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_4

    :cond_0
    const-string v0, ","

    invoke-virtual {p0, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    array-length v0, p0

    const/4 v1, 0x0

    :goto_0
    if-ge v1, v0, :cond_5

    aget-object v2, p0, v1

    sget-object v3, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->CPU_LIST_VALUE_FORMAT:Ljava/util/regex/Pattern;

    invoke-virtual {v2}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object v3

    invoke-virtual {v3}, Ljava/util/regex/Matcher;->matches()Z

    move-result v4

    const-string v5, "Unknown CPU List format: "

    const-string v6, "MCPE"

    if-nez v4, :cond_1

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v6, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    goto :goto_3

    :cond_1
    const/4 v4, 0x1

    invoke-virtual {v3, v4}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v4

    invoke-static {v4}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v4

    const/4 v7, 0x2

    invoke-virtual {v3, v7}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object v3

    if-nez v3, :cond_2

    move v3, v4

    goto :goto_1

    :cond_2
    invoke-static {v3}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v3

    :goto_1
    if-ge v3, v4, :cond_3

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3, v5}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v3, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-static {v6, v2}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;)I

    goto :goto_3

    :cond_3
    :goto_2
    if-gt v4, v3, :cond_4

    invoke-interface {p1, v4}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;->setBit(I)V

    add-int/lit8 v4, v4, 0x1

    goto :goto_2

    :cond_4
    :goto_3
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_5
    :goto_4
    return-object p1
.end method

.method private readCPUIds()Ljava/util/BitSet;
    .locals 7

    const/4 p0, 0x2

    new-array v0, p0, [Ljava/lang/String;

    const-string v1, "present"

    const/4 v2, 0x0

    aput-object v1, v0, v2

    const-string v1, "possible"

    const/4 v3, 0x1

    aput-object v1, v0, v3

    move v1, v2

    :goto_0
    const-string v4, "/sys/devices/system/cpu"

    if-ge v1, p0, :cond_1

    aget-object v5, v0, v1

    new-instance v6, Ljava/io/File;

    invoke-direct {v6, v4, v5}, Ljava/io/File;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    :try_start_0
    new-instance v4, Ljava/io/BufferedReader;

    new-instance v5, Ljava/io/FileReader;

    invoke-direct {v5, v6}, Ljava/io/FileReader;-><init>(Ljava/io/File;)V

    invoke-direct {v4, v5}, Ljava/io/BufferedReader;-><init>(Ljava/io/Reader;)V
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/SecurityException; {:try_start_0 .. :try_end_0} :catch_0

    :try_start_1
    invoke-virtual {v4}, Ljava/io/BufferedReader;->readLine()Ljava/lang/String;

    move-result-object v5

    new-instance v6, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;

    invoke-direct {v6}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;-><init>()V

    invoke-static {v5, v6}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->parseCPUListString(Ljava/lang/String;Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;)Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;

    move-result-object v5

    check-cast v5, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;

    invoke-virtual {v5}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;->getBitCount()I

    move-result v6

    if-lez v6, :cond_0

    invoke-virtual {v5}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitSetCollector;->getBitSet()Ljava/util/BitSet;

    move-result-object v5
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :try_start_2
    invoke-virtual {v4}, Ljava/io/BufferedReader;->close()V

    return-object v5

    :cond_0
    invoke-virtual {v4}, Ljava/io/BufferedReader;->close()V
    :try_end_2
    .catch Ljava/io/IOException; {:try_start_2 .. :try_end_2} :catch_0
    .catch Ljava/lang/SecurityException; {:try_start_2 .. :try_end_2} :catch_0

    goto :goto_2

    :catchall_0
    move-exception v5

    :try_start_3
    invoke-virtual {v4}, Ljava/io/BufferedReader;->close()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    goto :goto_1

    :catchall_1
    move-exception v4

    :try_start_4
    invoke-virtual {v5, v4}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :goto_1
    throw v5
    :try_end_4
    .catch Ljava/io/IOException; {:try_start_4 .. :try_end_4} :catch_0
    .catch Ljava/lang/SecurityException; {:try_start_4 .. :try_end_4} :catch_0

    :catch_0
    :goto_2
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_1
    new-instance p0, Ljava/util/BitSet;

    invoke-direct {p0}, Ljava/util/BitSet;-><init>()V

    :try_start_5
    new-instance v0, Ljava/io/File;

    invoke-direct {v0, v4}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->listFiles()[Ljava/io/File;

    move-result-object v0

    if-eqz v0, :cond_3

    array-length v1, v0

    move v4, v2

    :goto_3
    if-ge v4, v1, :cond_3

    aget-object v5, v0, v4

    invoke-virtual {v5}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v6

    invoke-virtual {v5}, Ljava/io/File;->isDirectory()Z

    move-result v5

    if-eqz v5, :cond_2

    const-string v5, "cpu\\d{1,4}"

    invoke-virtual {v6, v5}, Ljava/lang/String;->matches(Ljava/lang/String;)Z

    move-result v5

    if-eqz v5, :cond_2

    const/4 v5, 0x3

    invoke-virtual {v6, v5}, Ljava/lang/String;->substring(I)Ljava/lang/String;

    move-result-object v5

    invoke-static {v5}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result v5

    invoke-virtual {p0, v5}, Ljava/util/BitSet;->set(I)V
    :try_end_5
    .catch Ljava/lang/SecurityException; {:try_start_5 .. :try_end_5} :catch_1

    :cond_2
    add-int/lit8 v4, v4, 0x1

    goto :goto_3

    :catch_1
    :cond_3
    invoke-virtual {p0}, Ljava/util/BitSet;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_4

    invoke-static {}, Ljava/lang/Runtime;->getRuntime()Ljava/lang/Runtime;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Runtime;->availableProcessors()I

    move-result v0

    invoke-static {v3, v0}, Ljava/lang/Math;->max(II)I

    move-result v0

    invoke-virtual {p0, v2, v0}, Ljava/util/BitSet;->set(II)V

    :cond_4
    return-object p0
.end method


# virtual methods
.method public cpuSetFromCPUListString(Ljava/lang/String;)Ljava/util/Set;
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/TreeSet;

    invoke-direct {v0}, Ljava/util/TreeSet;-><init>()V

    new-instance v1, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, v0}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$$ExternalSyntheticLambda0;-><init>(Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;Ljava/util/Set;)V

    invoke-static {p1, v1}, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->parseCPUListString(Ljava/lang/String;Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;)Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo$BitCollector;

    return-object v0
.end method

.method getCPU(I)Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpusById:Ljava/util/Map;

    invoke-static {p1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p1

    invoke-interface {p0, p1}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;

    return-object p0
.end method

.method public getCPUClusterCount()I
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->clusters:Ljava/util/Set;

    invoke-interface {p0}, Ljava/util/Set;->size()I

    move-result p0

    return p0
.end method

.method public getCPUCount()I
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpus:Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->size()I

    move-result p0

    return p0
.end method

.method getCPUS()Ljava/util/List;
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Lcom/mojang/minecraftpe/hardwareinfo/SystemCPU;",
            ">;"
        }
    .end annotation

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->cpus:Ljava/util/List;

    invoke-static {p0}, Ljava/util/Collections;->unmodifiableList(Ljava/util/List;)Ljava/util/List;

    move-result-object p0

    return-object p0
.end method

.method public getClusterArray()[Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;
    .locals 1

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->clusters:Ljava/util/Set;

    const/4 v0, 0x0

    new-array v0, v0, [Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    invoke-interface {p0, v0}, Ljava/util/Set;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object p0

    check-cast p0, [Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;

    return-object p0
.end method

.method public getClusterSet()Ljava/util/Set;
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Set<",
            "Lcom/mojang/minecraftpe/hardwareinfo/CPUCluster;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/TreeSet;

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->clusters:Ljava/util/Set;

    invoke-direct {v0, p0}, Ljava/util/TreeSet;-><init>(Ljava/util/Collection;)V

    return-object v0
.end method

.method public isMultiClusterSystem()Z
    .locals 1

    iget-object p0, p0, Lcom/mojang/minecraftpe/hardwareinfo/CPUTopologyInfo;->clusters:Ljava/util/Set;

    invoke-interface {p0}, Ljava/util/Set;->size()I

    move-result p0

    const/4 v0, 0x1

    if-le p0, v0, :cond_0

    return v0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method
