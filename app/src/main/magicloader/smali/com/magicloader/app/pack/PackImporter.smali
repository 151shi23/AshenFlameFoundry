.class public final Lcom/magicloader/app/pack/PackImporter;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/pack/PackImporter$Companion;
    }
.end annotation

.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nPackImporter.kt\nKotlin\n*S Kotlin\n*F\n+ 1 PackImporter.kt\ncom/magicloader/app/pack/PackImporter\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n+ 3 _Sequences.kt\nkotlin/sequences/SequencesKt___SequencesKt\n*L\n1#1,126:1\n1#2:127\n183#3,2:128\n*S KotlinDebug\n*F\n+ 1 PackImporter.kt\ncom/magicloader/app/pack/PackImporter\n*L\n107#1:128,2\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u00004\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0018\u0002\n\u0002\u0008\u000b\u0018\u0000 \u001a2\u00020\u0001:\u0001\u001aB\u000f\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0004\u0008\u0004\u0010\u0005J\u000e\u0010\u0006\u001a\u00020\u00072\u0006\u0010\u0008\u001a\u00020\tJ\u0012\u0010\n\u001a\u0004\u0018\u00010\u000b2\u0006\u0010\u0008\u001a\u00020\tH\u0002J\u0010\u0010\u000c\u001a\u00020\u00072\u0006\u0010\u0008\u001a\u00020\tH\u0002J\u0018\u0010\r\u001a\u0004\u0018\u00010\u000e2\u0006\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u0010J\u001a\u0010\u0012\u001a\u0004\u0018\u00010\u000e2\u0006\u0010\u0013\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u0010H\u0002J\u0010\u0010\u0014\u001a\u00020\u00072\u0006\u0010\u0013\u001a\u00020\u0010H\u0002J\u0008\u0010\u0015\u001a\u00020\u0010H\u0002J\u001a\u0010\u0016\u001a\u0004\u0018\u00010\u000e2\u0006\u0010\u0017\u001a\u00020\u000b2\u0006\u0010\u0018\u001a\u00020\u0010H\u0002J\u0012\u0010\u0019\u001a\u0004\u0018\u00010\u00102\u0006\u0010\u0013\u001a\u00020\u0010H\u0002R\u000e\u0010\u0002\u001a\u00020\u0003X\u0082\u0004\u00a2\u0006\u0002\n\u0000\u00a8\u0006\u001b"
    }
    d2 = {
        "Lcom/magicloader/app/pack/PackImporter;",
        "",
        "context",
        "Landroid/content/Context;",
        "<init>",
        "(Landroid/content/Context;)V",
        "check",
        "Lcom/magicloader/app/pack/ImportResult;",
        "uri",
        "Landroid/net/Uri;",
        "open",
        "Ljava/io/InputStream;",
        "javaImport",
        "unpack",
        "",
        "source",
        "Ljava/io/File;",
        "target",
        "install",
        "dir",
        "inspect",
        "staging",
        "extract",
        "input",
        "into",
        "packRoot",
        "Companion",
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
.field public static final Companion:Lcom/magicloader/app/pack/PackImporter$Companion;

.field public static final IMPORTED_DIR:Ljava/lang/String; = "imported_packs"

.field public static final MANIFEST:Ljava/lang/String; = "pack.ini"

.field private static final MAX_FILES:I = 0x200

.field private static final MAX_FILE_BYTES:J = 0x800000L

.field private static final MAX_ID:I = 0x30

.field private static final MAX_TOTAL_BYTES:J = 0x2000000L

.field private static final NO_MANIFEST:Ljava/lang/String; = "No pack.ini in it"

.field private static final STAGING:Ljava/lang/String; = "pack_import"

.field private static final SUPPORTED_API:I = 0x1


# instance fields
.field private final context:Landroid/content/Context;


# direct methods
.method static constructor <clinit>()V
    .locals 2

    new-instance v0, Lcom/magicloader/app/pack/PackImporter$Companion;

    const/4 v1, 0x0

    invoke-direct {v0, v1}, Lcom/magicloader/app/pack/PackImporter$Companion;-><init>(Lkotlin/jvm/internal/DefaultConstructorMarker;)V

    sput-object v0, Lcom/magicloader/app/pack/PackImporter;->Companion:Lcom/magicloader/app/pack/PackImporter$Companion;

    return-void
.end method

.method public constructor <init>(Landroid/content/Context;)V
    .locals 1

    const-string v0, "context"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/pack/PackImporter;->context:Landroid/content/Context;

    return-void
.end method

.method private final extract(Ljava/io/InputStream;Ljava/io/File;)Ljava/lang/String;
    .locals 16

    move-object/from16 v0, p1

    new-instance v1, Ljava/util/zip/ZipInputStream;

    instance-of v2, v0, Ljava/io/BufferedInputStream;

    const/16 v3, 0x2000

    if-eqz v2, :cond_0

    check-cast v0, Ljava/io/BufferedInputStream;

    goto :goto_0

    :cond_0
    new-instance v2, Ljava/io/BufferedInputStream;

    invoke-direct {v2, v0, v3}, Ljava/io/BufferedInputStream;-><init>(Ljava/io/InputStream;I)V

    move-object v0, v2

    :goto_0
    check-cast v0, Ljava/io/InputStream;

    invoke-direct {v1, v0}, Ljava/util/zip/ZipInputStream;-><init>(Ljava/io/InputStream;)V

    check-cast v1, Ljava/io/Closeable;

    :try_start_0
    move-object v0, v1

    check-cast v0, Ljava/util/zip/ZipInputStream;

    const/4 v2, 0x0

    move v6, v2

    const-wide/16 v7, 0x0

    :goto_1
    invoke-virtual {v0}, Ljava/util/zip/ZipInputStream;->getNextEntry()Ljava/util/zip/ZipEntry;

    move-result-object v9

    const/4 v10, 0x0

    if-nez v9, :cond_1

    sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_2

    invoke-static {v1, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v10

    :cond_1
    :try_start_1
    new-instance v11, Ljava/io/File;

    invoke-virtual {v9}, Ljava/util/zip/ZipEntry;->getName()Ljava/lang/String;

    move-result-object v12

    move-object/from16 v13, p2

    invoke-direct {v11, v13, v12}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v11}, Ljava/io/File;->getCanonicalFile()Ljava/io/File;

    move-result-object v11

    invoke-virtual {v11}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object v12

    const-string v14, "getPath(...)"

    invoke-static {v12, v14}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullExpressionValue(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-virtual {v13}, Ljava/io/File;->getCanonicalPath()Ljava/lang/String;

    move-result-object v14

    sget-object v15, Ljava/io/File;->separator:Ljava/lang/String;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v4, v14}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v15}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v4

    const/4 v5, 0x2

    invoke-static {v12, v4, v2, v5, v10}, Lkotlin/text/StringsKt;->startsWith$default(Ljava/lang/String;Ljava/lang/String;ZILjava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_2

    invoke-virtual {v9}, Ljava/util/zip/ZipEntry;->getName()Ljava/lang/String;

    move-result-object v0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    const-string v3, "\u4e0d\u5b89\u5168\u8def\u5f84 "

    invoke-virtual {v2, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_2

    invoke-static {v1, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v0

    :cond_2
    :try_start_2
    invoke-virtual {v9}, Ljava/util/zip/ZipEntry;->isDirectory()Z

    move-result v4

    if-eqz v4, :cond_3

    invoke-virtual {v11}, Ljava/io/File;->mkdirs()Z

    goto :goto_1

    :cond_3
    add-int/lit8 v6, v6, 0x1

    const/16 v4, 0x200

    if-le v6, v4, :cond_4

    const-string v0, "\u8d85\u8fc7 512 \u4e2a\u6587\u4ef6"
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    invoke-static {v1, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v0

    :cond_4
    :try_start_3
    invoke-virtual {v11}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object v4

    if-eqz v4, :cond_5

    invoke-virtual {v4}, Ljava/io/File;->mkdirs()Z

    :cond_5
    new-instance v4, Ljava/io/FileOutputStream;

    invoke-static {v11}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;)V

    invoke-direct {v4, v11}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V

    check-cast v4, Ljava/io/Closeable;
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_2

    :try_start_4
    move-object v5, v4

    check-cast v5, Ljava/io/FileOutputStream;

    new-array v11, v3, [B

    const-wide/16 v14, 0x0

    :goto_2
    invoke-virtual {v0, v11}, Ljava/util/zip/ZipInputStream;->read([B)I

    move-result v12

    if-ltz v12, :cond_8

    int-to-long v2, v12

    add-long/2addr v14, v2

    add-long/2addr v7, v2

    const-wide/32 v2, 0x800000

    cmp-long v2, v14, v2

    if-lez v2, :cond_6

    invoke-virtual {v9}, Ljava/util/zip/ZipEntry;->getName()Ljava/lang/String;

    move-result-object v0

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v2, v0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v2, " \u8d85\u8fc7 8192 KB"

    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v0
    :try_end_4
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    :try_start_5
    invoke-static {v4, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V
    :try_end_5
    .catchall {:try_start_5 .. :try_end_5} :catchall_2

    invoke-static {v1, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v0

    :cond_6
    const-wide/32 v2, 0x2000000

    cmp-long v2, v7, v2

    if-lez v2, :cond_7

    :try_start_6
    const-string v0, "\u8d44\u6e90\u5305\u8d85\u8fc7 32768 KB"
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_0

    :try_start_7
    invoke-static {v4, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V
    :try_end_7
    .catchall {:try_start_7 .. :try_end_7} :catchall_2

    invoke-static {v1, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    return-object v0

    :cond_7
    const/4 v2, 0x0

    :try_start_8
    invoke-virtual {v5, v11, v2, v12}, Ljava/io/FileOutputStream;->write([BII)V

    const/16 v3, 0x2000

    goto :goto_2

    :cond_8
    sget-object v3, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
    :try_end_8
    .catchall {:try_start_8 .. :try_end_8} :catchall_0

    :try_start_9
    invoke-static {v4, v10}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V
    :try_end_9
    .catchall {:try_start_9 .. :try_end_9} :catchall_2

    const/16 v3, 0x2000

    goto/16 :goto_1

    :catchall_0
    move-exception v0

    move-object v2, v0

    :try_start_a
    throw v2
    :try_end_a
    .catchall {:try_start_a .. :try_end_a} :catchall_1

    :catchall_1
    move-exception v0

    :try_start_b
    invoke-static {v4, v2}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw v0
    :try_end_b
    .catchall {:try_start_b .. :try_end_b} :catchall_2

    :catchall_2
    move-exception v0

    move-object v2, v0

    :try_start_c
    throw v2
    :try_end_c
    .catchall {:try_start_c .. :try_end_c} :catchall_3

    :catchall_3
    move-exception v0

    invoke-static {v1, v2}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw v0
.end method

.method private final inspect(Ljava/io/File;)Lcom/magicloader/app/pack/ImportResult;
    .locals 2

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->packRoot(Ljava/io/File;)Ljava/io/File;

    move-result-object p0

    if-nez p0, :cond_0

    new-instance p0, Lcom/magicloader/app/pack/ImportResult$Failed;

    const-string p1, "\u5176\u4e2d\u6ca1\u6709 pack.ini"

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/ImportResult$Failed;-><init>(Ljava/lang/String;)V

    check-cast p0, Lcom/magicloader/app/pack/ImportResult;

    return-object p0

    :cond_0
    new-instance p1, Ljava/io/File;

    const-string v0, "pack.ini"

    invoke-direct {p1, p0, v0}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    const/4 v0, 0x0

    const/4 v1, 0x1

    invoke-static {p1, v0, v1, v0}, Lkotlin/io/FilesKt;->readText$default(Ljava/io/File;Ljava/nio/charset/Charset;ILjava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    invoke-static {p1}, Lcom/magicloader/app/pack/PackManifestKt;->parsePackIni(Ljava/lang/String;)Lcom/magicloader/app/pack/PackManifest;

    move-result-object p1

    invoke-virtual {p1}, Lcom/magicloader/app/pack/PackManifest;->getApi()I

    move-result v0

    if-eq v0, v1, :cond_1

    new-instance p0, Lcom/magicloader/app/pack/ImportResult$Failed;

    const-string p1, "pack.ini \u9700\u8981 api = 1"

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/ImportResult$Failed;-><init>(Ljava/lang/String;)V

    check-cast p0, Lcom/magicloader/app/pack/ImportResult;

    return-object p0

    :cond_1
    invoke-virtual {p1}, Lcom/magicloader/app/pack/PackManifest;->getName()Ljava/lang/String;

    move-result-object v0

    if-nez v0, :cond_2

    invoke-virtual {p0}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v0

    :cond_2
    new-instance p0, Lcom/magicloader/app/pack/ImportResult$Imported;

    sget-object v1, Lcom/magicloader/app/pack/PackImporter;->Companion:Lcom/magicloader/app/pack/PackImporter$Companion;

    invoke-static {v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNull(Ljava/lang/Object;)V

    invoke-virtual {v1, v0}, Lcom/magicloader/app/pack/PackImporter$Companion;->slug(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p1}, Lcom/magicloader/app/pack/PackManifest;->getType()Lcom/magicloader/app/pack/PackType;

    move-result-object p1

    invoke-direct {p0, v1, v0, p1}, Lcom/magicloader/app/pack/ImportResult$Imported;-><init>(Ljava/lang/String;Ljava/lang/String;Lcom/magicloader/app/pack/PackType;)V

    check-cast p0, Lcom/magicloader/app/pack/ImportResult;

    return-object p0
.end method

.method private final install(Ljava/io/File;Ljava/io/File;)Ljava/lang/String;
    .locals 6

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->inspect(Ljava/io/File;)Lcom/magicloader/app/pack/ImportResult;

    move-result-object v0

    instance-of v1, v0, Lcom/magicloader/app/pack/ImportResult$Failed;

    if-eqz v1, :cond_0

    check-cast v0, Lcom/magicloader/app/pack/ImportResult$Failed;

    invoke-virtual {v0}, Lcom/magicloader/app/pack/ImportResult$Failed;->getReason()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_0
    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->packRoot(Ljava/io/File;)Ljava/io/File;

    move-result-object v0

    if-nez v0, :cond_1

    const-string p0, "\u5176\u4e2d\u6ca1\u6709 pack.ini"

    return-object p0

    :cond_1
    invoke-static {p2}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    const/4 v4, 0x4

    const/4 v5, 0x0

    const/4 v2, 0x1

    const/4 v3, 0x0

    move-object v1, p2

    invoke-static/range {v0 .. v5}, Lkotlin/io/FilesKt;->copyRecursively$default(Ljava/io/File;Ljava/io/File;ZLkotlin/jvm/functions/Function2;ILjava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_2

    const/4 p0, 0x0

    return-object p0

    :cond_2
    const-string p0, "\u65e0\u6cd5\u590d\u5236\u8d44\u6e90\u5305"

    return-object p0
.end method

.method private final javaImport(Landroid/net/Uri;)Lcom/magicloader/app/pack/ImportResult;
    .locals 7

    iget-object p0, p0, Lcom/magicloader/app/pack/PackImporter;->context:Landroid/content/Context;

    invoke-virtual {p0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    const/4 p0, 0x1

    new-array v2, p0, [Ljava/lang/String;

    const-string p0, "_display_name"

    const/4 v6, 0x0

    aput-object p0, v2, v6

    const/4 v4, 0x0

    const/4 v5, 0x0

    const/4 v3, 0x0

    move-object v1, p1

    invoke-virtual/range {v0 .. v5}, Landroid/content/ContentResolver;->query(Landroid/net/Uri;[Ljava/lang/String;Ljava/lang/String;[Ljava/lang/String;Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    const/4 p1, 0x0

    if-eqz p0, :cond_1

    check-cast p0, Ljava/io/Closeable;

    :try_start_0
    move-object v0, p0

    check-cast v0, Landroid/database/Cursor;

    invoke-interface {v0}, Landroid/database/Cursor;->moveToFirst()Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-interface {v0, v6}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    goto :goto_0

    :cond_0
    move-object v0, p1

    :goto_0
    invoke-static {p0, p1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    move-object p1, v0

    goto :goto_1

    :catchall_0
    move-exception v0

    move-object p1, v0

    :try_start_1
    throw p1
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    move-exception v0

    invoke-static {p0, p1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw v0

    :cond_1
    :goto_1
    if-eqz p1, :cond_2

    const-string p0, ".zip"

    check-cast p0, Ljava/lang/CharSequence;

    invoke-static {p1, p0}, Lkotlin/text/StringsKt;->removeSuffix(Ljava/lang/String;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_3

    :cond_2
    const-string p0, "\u8d44\u6e90\u5305"

    :cond_3
    new-instance p1, Lcom/magicloader/app/pack/ImportResult$Imported;

    sget-object v0, Lcom/magicloader/app/pack/PackImporter;->Companion:Lcom/magicloader/app/pack/PackImporter$Companion;

    invoke-virtual {v0, p0}, Lcom/magicloader/app/pack/PackImporter$Companion;->slug(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    invoke-virtual {v1, p0}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    const-string v1, " \uff08Java\uff0c\u5b9e\u9a8c\u6027\uff09"

    invoke-virtual {p0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    sget-object v1, Lcom/magicloader/app/pack/PackType;->SHADER:Lcom/magicloader/app/pack/PackType;

    invoke-direct {p1, v0, p0, v1}, Lcom/magicloader/app/pack/ImportResult$Imported;-><init>(Ljava/lang/String;Ljava/lang/String;Lcom/magicloader/app/pack/PackType;)V

    check-cast p1, Lcom/magicloader/app/pack/ImportResult;

    return-object p1
.end method

.method private final open(Landroid/net/Uri;)Ljava/io/InputStream;
    .locals 0

    :try_start_0
    iget-object p0, p0, Lcom/magicloader/app/pack/PackImporter;->context:Landroid/content/Context;

    invoke-virtual {p0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object p0

    invoke-virtual {p0, p1}, Landroid/content/ContentResolver;->openInputStream(Landroid/net/Uri;)Ljava/io/InputStream;

    move-result-object p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    return-object p0

    :catch_0
    const/4 p0, 0x0

    return-object p0
.end method

.method private final packRoot(Ljava/io/File;)Ljava/io/File;
    .locals 3

    invoke-static {p1}, Lkotlin/io/FilesKt;->walkTopDown(Ljava/io/File;)Lkotlin/io/FileTreeWalk;

    move-result-object p0

    const/4 p1, 0x2

    invoke-virtual {p0, p1}, Lkotlin/io/FileTreeWalk;->maxDepth(I)Lkotlin/io/FileTreeWalk;

    move-result-object p0

    check-cast p0, Lkotlin/sequences/Sequence;

    invoke-interface {p0}, Lkotlin/sequences/Sequence;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result p1

    const/4 v0, 0x0

    if-eqz p1, :cond_1

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p1

    move-object v1, p1

    check-cast v1, Ljava/io/File;

    invoke-virtual {v1}, Ljava/io/File;->isFile()Z

    move-result v2

    if-eqz v2, :cond_0

    invoke-virtual {v1}, Ljava/io/File;->getName()Ljava/lang/String;

    move-result-object v1

    const-string v2, "pack.ini"

    invoke-static {v1, v2}, Lkotlin/jvm/internal/Intrinsics;->areEqual(Ljava/lang/Object;Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    goto :goto_0

    :cond_1
    move-object p1, v0

    :goto_0
    check-cast p1, Ljava/io/File;

    if-eqz p1, :cond_2

    invoke-virtual {p1}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object p0

    return-object p0

    :cond_2
    return-object v0
.end method

.method private final staging()Ljava/io/File;
    .locals 2

    new-instance v0, Ljava/io/File;

    iget-object p0, p0, Lcom/magicloader/app/pack/PackImporter;->context:Landroid/content/Context;

    invoke-virtual {p0}, Landroid/content/Context;->getCacheDir()Ljava/io/File;

    move-result-object p0

    const-string v1, "pack_import"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-static {v0}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    invoke-virtual {v0}, Ljava/io/File;->mkdirs()Z

    return-object v0
.end method


# virtual methods
.method public final check(Landroid/net/Uri;)Lcom/magicloader/app/pack/ImportResult;
    .locals 4

    const-string v0, "uri"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->open(Landroid/net/Uri;)Ljava/io/InputStream;

    move-result-object v0

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    check-cast v0, Ljava/io/Closeable;

    sget-object v2, Lcom/magicloader/app/pack/JavaPacks;->INSTANCE:Lcom/magicloader/app/pack/JavaPacks;

    :try_start_0
    move-object v3, v0

    check-cast v3, Ljava/io/InputStream;

    invoke-virtual {v2, v3}, Lcom/magicloader/app/pack/JavaPacks;->zipMatches(Ljava/io/InputStream;)Z

    move-result v2
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    invoke-static {v0, v1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    const/4 v0, 0x1

    if-ne v2, v0, :cond_0

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->javaImport(Landroid/net/Uri;)Lcom/magicloader/app/pack/ImportResult;

    move-result-object p0

    return-object p0

    :catchall_0
    move-exception p0

    :try_start_1
    throw p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    move-exception p1

    invoke-static {v0, p0}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw p1

    :cond_0
    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/PackImporter;->open(Landroid/net/Uri;)Ljava/io/InputStream;

    move-result-object p1

    if-nez p1, :cond_1

    new-instance p0, Lcom/magicloader/app/pack/ImportResult$Failed;

    const-string p1, "\u65e0\u6cd5\u6253\u5f00\u6587\u4ef6"

    invoke-direct {p0, p1}, Lcom/magicloader/app/pack/ImportResult$Failed;-><init>(Ljava/lang/String;)V

    check-cast p0, Lcom/magicloader/app/pack/ImportResult;

    return-object p0

    :cond_1
    invoke-direct {p0}, Lcom/magicloader/app/pack/PackImporter;->staging()Ljava/io/File;

    move-result-object v0

    check-cast p1, Ljava/io/Closeable;

    :try_start_2
    move-object v2, p1

    check-cast v2, Ljava/io/InputStream;

    invoke-direct {p0, v2, v0}, Lcom/magicloader/app/pack/PackImporter;->extract(Ljava/io/InputStream;Ljava/io/File;)Ljava/lang/String;

    move-result-object v2
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_2

    invoke-static {p1, v1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    if-eqz v2, :cond_2

    new-instance p0, Lcom/magicloader/app/pack/ImportResult$Failed;

    invoke-direct {p0, v2}, Lcom/magicloader/app/pack/ImportResult$Failed;-><init>(Ljava/lang/String;)V

    check-cast p0, Lcom/magicloader/app/pack/ImportResult;

    goto :goto_0

    :cond_2
    invoke-direct {p0, v0}, Lcom/magicloader/app/pack/PackImporter;->inspect(Ljava/io/File;)Lcom/magicloader/app/pack/ImportResult;

    move-result-object p0

    :goto_0
    invoke-static {v0}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    return-object p0

    :catchall_2
    move-exception p0

    :try_start_3
    throw p0
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_3

    :catchall_3
    move-exception v0

    invoke-static {p1, p0}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw v0
.end method

.method public final unpack(Ljava/io/File;Ljava/io/File;)Ljava/lang/String;
    .locals 4

    const-string v0, "source"

    invoke-static {p1, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    const-string v0, "target"

    invoke-static {p2, v0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    sget-object v0, Lcom/magicloader/app/pack/JavaPacks;->INSTANCE:Lcom/magicloader/app/pack/JavaPacks;

    invoke-virtual {v0, p1}, Lcom/magicloader/app/pack/JavaPacks;->matches(Ljava/io/File;)Z

    move-result v0

    if-eqz v0, :cond_0

    sget-object p0, Lcom/magicloader/app/pack/JavaPacks;->INSTANCE:Lcom/magicloader/app/pack/JavaPacks;

    invoke-virtual {p0, p1, p2}, Lcom/magicloader/app/pack/JavaPacks;->install(Ljava/io/File;Ljava/io/File;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_0
    invoke-virtual {p1}, Ljava/io/File;->isDirectory()Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_1

    move-object v0, v1

    goto :goto_0

    :cond_1
    invoke-direct {p0}, Lcom/magicloader/app/pack/PackImporter;->staging()Ljava/io/File;

    move-result-object v0

    :goto_0
    if-eqz v0, :cond_2

    new-instance v2, Ljava/io/FileInputStream;

    invoke-direct {v2, p1}, Ljava/io/FileInputStream;-><init>(Ljava/io/File;)V

    check-cast v2, Ljava/io/Closeable;

    :try_start_0
    move-object v3, v2

    check-cast v3, Ljava/io/FileInputStream;

    check-cast v3, Ljava/io/InputStream;

    invoke-direct {p0, v3, v0}, Lcom/magicloader/app/pack/PackImporter;->extract(Ljava/io/InputStream;Ljava/io/File;)Ljava/lang/String;

    move-result-object v3
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    invoke-static {v2, v1}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    if-nez v3, :cond_4

    goto :goto_1

    :catchall_0
    move-exception p0

    :try_start_1
    throw p0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    :catchall_1
    move-exception p1

    invoke-static {v2, p0}, Lkotlin/io/CloseableKt;->closeFinally(Ljava/io/Closeable;Ljava/lang/Throwable;)V

    throw p1

    :cond_2
    :goto_1
    if-nez v0, :cond_3

    goto :goto_2

    :cond_3
    move-object p1, v0

    :goto_2
    invoke-direct {p0, p1, p2}, Lcom/magicloader/app/pack/PackImporter;->install(Ljava/io/File;Ljava/io/File;)Ljava/lang/String;

    move-result-object v3

    :cond_4
    if-eqz v0, :cond_5

    invoke-static {v0}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    :cond_5
    if-eqz v3, :cond_6

    invoke-static {p2}, Lkotlin/io/FilesKt;->deleteRecursively(Ljava/io/File;)Z

    :cond_6
    return-object v3
.end method
