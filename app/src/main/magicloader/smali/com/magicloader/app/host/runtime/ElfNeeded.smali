.class public final Lcom/magicloader/app/host/runtime/ElfNeeded;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;
    }
.end annotation

.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nElfNeeded.kt\nKotlin\n*S Kotlin\n*F\n+ 1 ElfNeeded.kt\ncom/magicloader/app/host/runtime/ElfNeeded\n+ 2 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n+ 3 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,69:1\n1740#2,3:70\n1563#2:73\n1634#2,3:74\n295#2,2:77\n1563#2:79\n1634#2,3:80\n295#2,2:83\n295#2,2:86\n1#3:85\n*S KotlinDebug\n*F\n+ 1 ElfNeeded.kt\ncom/magicloader/app/host/runtime/ElfNeeded\n*L\n27#1:70,3\n32#1:73\n32#1:74,3\n36#1:77,2\n47#1:79\n47#1:80,3\n51#1:83,2\n65#1:86,2\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000P\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0008\u0003\n\u0002\u0010\u0008\n\u0002\u0008\u0003\n\u0002\u0010\u0005\n\u0002\u0008\u0004\n\u0002\u0010\t\n\u0002\u0008\u0004\n\u0002\u0010\u0012\n\u0000\n\u0002\u0010 \n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0002\n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\u0008\u0005\u0008\u00c0\u0002\u0018\u00002\u00020\u0001:\u0001$B\t\u0008\u0002\u00a2\u0006\u0004\u0008\u0002\u0010\u0003J\u0014\u0010\u0014\u001a\u0008\u0012\u0004\u0012\u00020\u00160\u00152\u0006\u0010\u0017\u001a\u00020\u0018J%\u0010\u0019\u001a\u0004\u0018\u00010\u000e2\u000c\u0010\u001a\u001a\u0008\u0012\u0004\u0012\u00020\u001b0\u00152\u0006\u0010\u001c\u001a\u00020\u000eH\u0002\u00a2\u0006\u0002\u0010\u001dJ\u001c\u0010\u001e\u001a\u00020\u001f*\u00020 2\u0006\u0010!\u001a\u00020\u000e2\u0006\u0010\"\u001a\u00020\u0005H\u0002J\u0014\u0010#\u001a\u00020\u0016*\u00020 2\u0006\u0010!\u001a\u00020\u000eH\u0002R\u000e\u0010\u0004\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0006\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0007\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0008\u001a\u00020\tX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\n\u001a\u00020\tX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000b\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000c\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\r\u001a\u00020\u000eX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u000f\u001a\u00020\u000eX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0010\u001a\u00020\u000eX\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0011\u001a\u00020\u0005X\u0082T\u00a2\u0006\u0002\n\u0000R\u000e\u0010\u0012\u001a\u00020\u0013X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006%"
    }
    d2 = {
        "Lcom/magicloader/app/host/runtime/ElfNeeded;",
        "",
        "<init>",
        "()V",
        "HEADER_BYTES",
        "",
        "PHDR_BYTES",
        "DYN_BYTES",
        "CLASS_64",
        "",
        "LITTLE_ENDIAN",
        "PT_LOAD",
        "PT_DYNAMIC",
        "DT_NULL",
        "",
        "DT_NEEDED",
        "DT_STRTAB",
        "NAME_LIMIT",
        "MAGIC",
        "",
        "read",
        "",
        "",
        "file",
        "Ljava/io/File;",
        "fileOffset",
        "segments",
        "Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;",
        "vaddr",
        "(Ljava/util/List;J)Ljava/lang/Long;",
        "bytes",
        "Ljava/nio/ByteBuffer;",
        "Ljava/io/RandomAccessFile;",
        "offset",
        "count",
        "cString",
        "Segment",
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
.field private static final CLASS_64:B = 0x2t

.field private static final DT_NEEDED:J = 0x1L

.field private static final DT_NULL:J = 0x0L

.field private static final DT_STRTAB:J = 0x5L

.field private static final DYN_BYTES:I = 0x10

.field private static final HEADER_BYTES:I = 0x40

.field public static final INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

.field private static final LITTLE_ENDIAN:B = 0x1t

.field private static final MAGIC:[B

.field private static final NAME_LIMIT:I = 0x100

.field private static final PHDR_BYTES:I = 0x38

.field private static final PT_DYNAMIC:I = 0x2

.field private static final PT_LOAD:I = 0x1


# direct methods
.method static constructor <clinit>()V
    .locals 1

    new-instance v0, Lcom/magicloader/app/host/runtime/ElfNeeded;

    invoke-direct {v0}, Lcom/magicloader/app/host/runtime/ElfNeeded;-><init>()V

    sput-object v0, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    const/4 v0, 0x4

    new-array v0, v0, [B

    fill-array-data v0, :array_0

    sput-object v0, Lcom/magicloader/app/host/runtime/ElfNeeded;->MAGIC:[B

    return-void

    :array_0
    .array-data 1
        0x7ft
        0x45t
        0x4ct
        0x46t
    .end array-data
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private final bytes(Ljava/io/RandomAccessFile;JI)Ljava/nio/ByteBuffer;
    .locals 0

    new-array p0, p4, [B

    invoke-virtual {p1, p2, p3}, Ljava/io/RandomAccessFile;->seek(J)V

    invoke-virtual {p1, p0}, Ljava/io/RandomAccessFile;->readFully([B)V

    invoke-static {p0}, Ljava/nio/ByteBuffer;->wrap([B)Ljava/nio/ByteBuffer;

    move-result-object p0

    sget-object p1, Ljava/nio/ByteOrder;->LITTLE_ENDIAN:Ljava/nio/ByteOrder;

    invoke-virtual {p0, p1}, Ljava/nio/ByteBuffer;->order(Ljava/nio/ByteOrder;)Ljava/nio/ByteBuffer;

    move-result-object p0

    const-string p1, "order(...)"

    invoke-static {p0, p1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    return-object p0
.end method

.method private final cString(Ljava/io/RandomAccessFile;J)Ljava/lang/String;
    .locals 2

    const/16 p0, 0x100

    new-array p0, p0, [B

    invoke-virtual {p1, p2, p3}, Ljava/io/RandomAccessFile;->seek(J)V

    invoke-virtual {p1, p0}, Ljava/io/RandomAccessFile;->read([B)I

    move-result p1

    const/4 p2, 0x0

    invoke-static {p1, p2}, Ljava/lang/Math;->max(II)I

    move-result p3

    invoke-static {p2, p3}, Lkotlin/ranges/RangesKt;->until(II)Lkotlin/ranges/IntRange;

    move-result-object p3

    check-cast p3, Ljava/lang/Iterable;

    invoke-interface {p3}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object p3

    :cond_0
    invoke-interface {p3}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_1

    invoke-interface {p3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    move-object v1, v0

    check-cast v1, Ljava/lang/Number;

    invoke-virtual {v1}, Ljava/lang/Number;->intValue()I

    move-result v1

    aget-byte v1, p0, v1

    if-nez v1, :cond_0

    goto :goto_0

    :cond_1
    const/4 v0, 0x0

    :goto_0
    check-cast v0, Ljava/lang/Integer;

    if-eqz v0, :cond_2

    invoke-virtual {v0}, Ljava/lang/Integer;->intValue()I

    move-result p1

    goto :goto_1

    :cond_2
    invoke-static {p1, p2}, Ljava/lang/Math;->max(II)I

    move-result p1

    :goto_1
    new-instance p3, Ljava/lang/String;

    sget-object v0, Lkotlin/text/Charsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p3, p0, p2, p1, v0}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    return-object p3
.end method

.method private final fileOffset(Ljava/util/List;J)Ljava/lang/Long;
    .locals 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;",
            ">;J)",
            "Ljava/lang/Long;"
        }
    .end annotation

    check-cast p1, Ljava/lang/Iterable;

    invoke-interface {p1}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result p1

    const/4 v0, 0x0

    if-eqz p1, :cond_1

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p1

    move-object v1, p1

    check-cast v1, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;

    invoke-virtual {v1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getType()I

    move-result v2

    const/4 v3, 0x1

    if-ne v2, v3, :cond_0

    invoke-virtual {v1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getVaddr()J

    move-result-wide v2

    cmp-long v2, p2, v2

    if-ltz v2, :cond_0

    invoke-virtual {v1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getVaddr()J

    move-result-wide v2

    invoke-virtual {v1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getSize()J

    move-result-wide v4

    add-long/2addr v2, v4

    cmp-long v1, p2, v2

    if-gez v1, :cond_0

    goto :goto_0

    :cond_1
    move-object p1, v0

    :goto_0
    check-cast p1, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;

    if-eqz p1, :cond_2

    invoke-virtual {p1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getVaddr()J

    move-result-wide v0

    sub-long/2addr p2, v0

    invoke-virtual {p1}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getOffset()J

    move-result-wide p0

    add-long/2addr p2, p0

    invoke-static {p2, p3}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object p0

    return-object p0

    :cond_2
    return-object v0
.end method


# virtual methods
.method public final read(Ljava/io/File;)Ljava/util/List;
    .locals 28
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/io/File;",
            ")",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    move-object/from16 v0, p1

    const-string v1, "file"

    invoke-static {v0, v1}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    new-instance v1, Ljava/io/RandomAccessFile;

    const-string v2, "r"

    invoke-direct {v1, v0, v2}, Ljava/io/RandomAccessFile;-><init>(Ljava/io/File;Ljava/lang/String;)V

    check-cast v1, Ljava/io/Closeable;

    :try_start_0
    move-object v2, v1

    check-cast v2, Ljava/io/RandomAccessFile;

    sget-object v3, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    const/16 v4, 0x40

    const-wide/16 v5, 0x0

    invoke-direct {v3, v2, v5, v6, v4}, Lcom/magicloader/app/host/runtime/ElfNeeded;->bytes(Ljava/io/RandomAccessFile;JI)Ljava/nio/ByteBuffer;

    move-result-object v3

    sget-object v4, Lcom/magicloader/app/host/runtime/ElfNeeded;->MAGIC:[B

    invoke-static {v4}, Lkotlin/collections/ArraysKt;->getIndices([B)Lkotlin/ranges/IntRange;

    move-result-object v4

    check-cast v4, Ljava/lang/Iterable;

    instance-of v7, v4, Ljava/util/Collection;

    if-eqz v7, :cond_0

    move-object v7, v4

    check-cast v7, Ljava/util/Collection;

    invoke-interface {v7}, Ljava/util/Collection;->isEmpty()Z

    move-result v7

    if-eqz v7, :cond_0

    goto :goto_1

    :cond_0
    invoke-interface {v4}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :goto_0
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_1

    move-object v7, v4

    check-cast v7, Lkotlin/collections/IntIterator;

    invoke-virtual {v7}, Lkotlin/collections/IntIterator;->nextInt()I

    move-result v7

    invoke-virtual {v3, v7}, Ljava/nio/ByteBuffer;->get(I)B

    move-result v8

    sget-object v9, Lcom/magicloader/app/host/runtime/ElfNeeded;->MAGIC:[B

    aget-byte v7, v9, v7

    if-ne v8, v7, :cond_d

    goto :goto_0

    :cond_1
    :goto_1
    const/4 v4, 0x4

    invoke-virtual {v3, v4}, Ljava/nio/ByteBuffer;->get(I)B

    move-result v4

    const/4 v7, 0x2

    if-ne v4, v7, :cond_d

    const/4 v4, 0x5

    invoke-virtual {v3, v4}, Ljava/nio/ByteBuffer;->get(I)B

    move-result v4

    const/4 v8, 0x1

    if-ne v4, v8, :cond_d

    const/16 v0, 0x20

    invoke-virtual {v3, v0}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v8

    const/16 v4, 0x36

    invoke-virtual {v3, v4}, Ljava/nio/ByteBuffer;->getShort(I)S

    move-result v4

    const/16 v10, 0x38

    invoke-virtual {v3, v10}, Ljava/nio/ByteBuffer;->getShort(I)S

    move-result v3

    const/4 v11, 0x0

    invoke-static {v11, v3}, Lkotlin/ranges/RangesKt;->until(II)Lkotlin/ranges/IntRange;

    move-result-object v3

    check-cast v3, Ljava/lang/Iterable;

    new-instance v12, Ljava/util/ArrayList;

    const/16 v13, 0xa

    invoke-static {v3, v13}, Lkotlin/collections/CollectionsKt;->collectionSizeOrDefault(Ljava/lang/Iterable;I)I

    move-result v14

    invoke-direct {v12, v14}, Ljava/util/ArrayList;-><init>(I)V

    check-cast v12, Ljava/util/Collection;

    invoke-interface {v3}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_2
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v14

    const/16 v15, 0x10

    if-eqz v14, :cond_2

    move-object v14, v3

    check-cast v14, Lkotlin/collections/IntIterator;

    invoke-virtual {v14}, Lkotlin/collections/IntIterator;->nextInt()I

    move-result v14

    move-wide/from16 v16, v5

    sget-object v5, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    int-to-long v13, v14

    move-wide/from16 v18, v8

    int-to-long v7, v4

    mul-long/2addr v13, v7

    add-long v8, v18, v13

    invoke-direct {v5, v2, v8, v9, v10}, Lcom/magicloader/app/host/runtime/ElfNeeded;->bytes(Ljava/io/RandomAccessFile;JI)Ljava/nio/ByteBuffer;

    move-result-object v5

    new-instance v20, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;

    invoke-virtual {v5, v11}, Ljava/nio/ByteBuffer;->getInt(I)I

    move-result v21

    const/16 v7, 0x8

    invoke-virtual {v5, v7}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v22

    invoke-virtual {v5, v15}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v24

    invoke-virtual {v5, v0}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v26

    invoke-direct/range {v20 .. v27}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;-><init>(IJJJ)V

    move-object/from16 v5, v20

    invoke-interface {v12, v5}, Ljava/util/Collection;->add(Ljava/lang/Object;)Z

    move-wide/from16 v5, v16

    move-wide/from16 v8, v18

    const/4 v7, 0x2

    const/16 v13, 0xa

    goto :goto_2

    :cond_2
    move-wide/from16 v16, v5

    check-cast v12, Ljava/util/List;

    move-object v0, v12

    check-cast v0, Ljava/lang/Iterable;

    invoke-interface {v0}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_3
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    const/4 v4, 0x0

    if-eqz v3, :cond_4

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    move-object v5, v3

    check-cast v5, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;

    invoke-virtual {v5}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getType()I

    move-result v5

    const/4 v6, 0x2

    if-ne v5, v6, :cond_3

    goto :goto_3

    :cond_4
    move-object v3, v4

    :goto_3
    check-cast v3, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;

    if-nez v3, :cond_5

    invoke-static {}, Lkotlin/collections/CollectionsKt;->emptyList()Ljava/util/List;

    move-result-object v0

    goto/16 :goto_6

    :cond_5
    sget-object v0, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    invoke-virtual {v3}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getOffset()J

    move-result-wide v5

    invoke-virtual {v3}, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->getSize()J

    move-result-wide v7

    long-to-int v3, v7

    invoke-direct {v0, v2, v5, v6, v3}, Lcom/magicloader/app/host/runtime/ElfNeeded;->bytes(Ljava/io/RandomAccessFile;JI)Ljava/nio/ByteBuffer;

    move-result-object v0

    new-instance v3, Ljava/util/ArrayList;

    invoke-direct {v3}, Ljava/util/ArrayList;-><init>()V

    check-cast v3, Ljava/util/List;

    invoke-virtual {v0}, Ljava/nio/ByteBuffer;->limit()I

    move-result v5

    add-int/lit8 v5, v5, -0xf

    invoke-static {v11, v5}, Lkotlin/ranges/RangesKt;->until(II)Lkotlin/ranges/IntRange;

    move-result-object v5

    check-cast v5, Lkotlin/ranges/IntProgression;

    invoke-static {v5, v15}, Lkotlin/ranges/RangesKt;->step(Lkotlin/ranges/IntProgression;I)Lkotlin/ranges/IntProgression;

    move-result-object v5

    invoke-virtual {v5}, Lkotlin/ranges/IntProgression;->getFirst()I

    move-result v6

    invoke-virtual {v5}, Lkotlin/ranges/IntProgression;->getLast()I

    move-result v7

    invoke-virtual {v5}, Lkotlin/ranges/IntProgression;->getStep()I

    move-result v5

    const-wide/16 v8, -0x1

    if-lez v5, :cond_6

    if-le v6, v7, :cond_7

    :cond_6
    if-gez v5, :cond_a

    if-gt v7, v6, :cond_a

    :cond_7
    :goto_4
    invoke-virtual {v0, v6}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v10

    cmp-long v13, v10, v16

    if-eqz v13, :cond_a

    const-wide/16 v13, 0x1

    cmp-long v13, v10, v13

    if-nez v13, :cond_8

    move-object v13, v3

    check-cast v13, Ljava/util/Collection;

    add-int/lit8 v14, v6, 0x8

    invoke-virtual {v0, v14}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v14

    invoke-static {v14, v15}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v14

    invoke-interface {v13, v14}, Ljava/util/Collection;->add(Ljava/lang/Object;)Z

    :cond_8
    const-wide/16 v13, 0x5

    cmp-long v10, v10, v13

    if-nez v10, :cond_9

    add-int/lit8 v8, v6, 0x8

    invoke-virtual {v0, v8}, Ljava/nio/ByteBuffer;->getLong(I)J

    move-result-wide v8

    :cond_9
    if-eq v6, v7, :cond_a

    add-int/2addr v6, v5

    goto :goto_4

    :cond_a
    sget-object v0, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    invoke-direct {v0, v12, v8, v9}, Lcom/magicloader/app/host/runtime/ElfNeeded;->fileOffset(Ljava/util/List;J)Ljava/lang/Long;

    move-result-object v0

    if-eqz v0, :cond_c

    invoke-virtual {v0}, Ljava/lang/Long;->longValue()J

    move-result-wide v5

    check-cast v3, Ljava/lang/Iterable;

    new-instance v0, Ljava/util/ArrayList;

    const/16 v7, 0xa

    invoke-static {v3, v7}, Lkotlin/collections/CollectionsKt;->collectionSizeOrDefault(Ljava/lang/Iterable;I)I

    move-result v7

    invoke-direct {v0, v7}, Ljava/util/ArrayList;-><init>(I)V

    check-cast v0, Ljava/util/Collection;

    invoke-interface {v3}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object v3

    :goto_5
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_b

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/lang/Number;

    invoke-virtual {v7}, Ljava/lang/Number;->longValue()J

    move-result-wide v7

    sget-object v9, Lcom/magicloader/app/host/runtime/ElfNeeded;->INSTANCE:Lcom/magicloader/app/host/runtime/ElfNeeded;

    add-long/2addr v7, v5

    invoke-direct {v9, v2, v7, v8}, Lcom/magicloader/app/host/runtime/ElfNeeded;->cString(Ljava/io/RandomAccessFile;J)Ljava/lang/String;

    move-result-object v7

    invoke-interface {v0, v7}, Ljava/util/Collection;->add(Ljava/lang/Object;)Z

    goto :goto_5

    :cond_b
    check-cast v0, Ljava/util/List;

    goto :goto_6

    :cond_c
    invoke-static {}, Lkotlin/collections/CollectionsKt;->emptyList()Ljava/util/List;

    move-result-object v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :goto_6
    invoke-static {v1, v4}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v0

    :cond_d
    :try_start_1
    new-instance v2, Ljava/io/IOException;

    invoke-virtual {v0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v0

    new-instance v3, Ljava/lang/StringBuilder;

    invoke-direct {v3}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v3, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v3, " \u4e0d\u662f 64 \u4f4d\u5c0f\u7aef ELF"

    invoke-virtual {v0, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-direct {v2, v0}, Ljava/io/IOException;-><init>(Ljava/lang/String;)V

    throw v2
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :catchall_0
    move-exception v0

    move-object v2, v0

    :try_start_2
    throw v2
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    :catchall_1
    move-exception v0

    invoke-static {v1, v2}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw v0
.end method
