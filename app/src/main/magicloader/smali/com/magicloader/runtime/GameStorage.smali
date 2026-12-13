.class public final Lcom/magicloader/runtime/GameStorage;
.super Ljava/lang/Object;


# static fields
.field private static final CLIENT_ID_FILE:Ljava/lang/String; = "minecraftpe/clientId.txt"


# instance fields
.field private final context:Landroid/content/Context;


# direct methods
.method public constructor <init>(Landroid/content/Context;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    return-void
.end method

.method private volume(Ljava/lang/String;)Ljava/util/UUID;
    .locals 1

    :try_start_0
    iget-object p0, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    const-class v0, Landroid/os/storage/StorageManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/os/storage/StorageManager;

    new-instance v0, Ljava/io/File;

    invoke-direct {v0, p1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0, v0}, Landroid/os/storage/StorageManager;->getUuidForPath(Ljava/io/File;)Ljava/util/UUID;

    move-result-object p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    return-object p0

    :catch_0
    const/4 p0, 0x0

    return-object p0
.end method


# virtual methods
.method public allocatable(Ljava/lang/String;)J
    .locals 3

    invoke-direct {p0, p1}, Lcom/magicloader/runtime/GameStorage;->volume(Ljava/lang/String;)Ljava/util/UUID;

    move-result-object v0

    if-nez v0, :cond_0

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/GameStorage;->available(Ljava/lang/String;)J

    move-result-wide p0

    return-wide p0

    :cond_0
    :try_start_0
    iget-object v1, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    const-class v2, Landroid/os/storage/StorageManager;

    invoke-virtual {v1, v2}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/os/storage/StorageManager;

    invoke-virtual {v1, v0}, Landroid/os/storage/StorageManager;->getAllocatableBytes(Ljava/util/UUID;)J

    move-result-wide p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    return-wide p0

    :catch_0
    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/GameStorage;->available(Ljava/lang/String;)J

    move-result-wide p0

    return-wide p0
.end method

.method public available(Ljava/lang/String;)J
    .locals 0

    :try_start_0
    new-instance p0, Landroid/os/StatFs;

    invoke-direct {p0, p1}, Landroid/os/StatFs;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Landroid/os/StatFs;->getAvailableBytes()J

    move-result-wide p0
    :try_end_0
    .catch Ljava/lang/IllegalArgumentException; {:try_start_0 .. :try_end_0} :catch_0

    return-wide p0

    :catch_0
    const-wide/16 p0, 0x0

    return-wide p0
.end method

.method public externalPath()Ljava/lang/String;
    .locals 2

    iget-object v0, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/content/Context;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object v0

    if-nez v0, :cond_0

    invoke-virtual {p0}, Lcom/magicloader/runtime/GameStorage;->internalPath()Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_0
    invoke-virtual {v0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public internalPath()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    invoke-virtual {p0}, Landroid/content/Context;->getDataDir()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public legacyFolderReadable(Ljava/lang/String;)Z
    .locals 1

    new-instance v0, Ljava/io/File;

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/GameStorage;->legacyPath(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    const-string p1, "minecraftpe/clientId.txt"

    invoke-direct {v0, p0, p1}, Ljava/io/File;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->canRead()Z

    move-result p0

    return p0
.end method

.method public legacyFolderWritable(Ljava/lang/String;)Z
    .locals 1

    new-instance v0, Ljava/io/File;

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/GameStorage;->legacyPath(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    invoke-direct {v0, p0}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->canWrite()Z

    move-result p0

    return p0
.end method

.method public legacyMode()I
    .locals 0

    invoke-static {}, Landroid/os/Environment;->isExternalStorageLegacy()Z

    move-result p0

    return p0
.end method

.method public legacyPath(Ljava/lang/String;)Ljava/lang/String;
    .locals 1

    new-instance p0, Ljava/io/File;

    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object v0

    invoke-direct {p0, v0, p1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public legacyRoot()Ljava/lang/String;
    .locals 0

    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public legacyRootReadable()Z
    .locals 0

    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->canRead()Z

    move-result p0

    return p0
.end method

.method public legacyRootWritable()Z
    .locals 0

    invoke-static {}, Landroid/os/Environment;->getExternalStorageDirectory()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->canWrite()Z

    move-result p0

    return p0
.end method

.method public obbPath()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/runtime/GameStorage;->context:Landroid/content/Context;

    invoke-virtual {p0}, Landroid/content/Context;->getObbDir()Ljava/io/File;

    move-result-object p0

    invoke-virtual {p0}, Ljava/io/File;->getAbsolutePath()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public supportsSizeQuery(Ljava/lang/String;)Z
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/runtime/GameStorage;->volume(Ljava/lang/String;)Ljava/util/UUID;

    move-result-object p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public total(Ljava/lang/String;)J
    .locals 0

    new-instance p0, Ljava/io/File;

    invoke-direct {p0, p1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getTotalSpace()J

    move-result-wide p0

    return-wide p0
.end method

.method public usable(Ljava/lang/String;)J
    .locals 0

    new-instance p0, Ljava/io/File;

    invoke-direct {p0, p1}, Ljava/io/File;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Ljava/io/File;->getUsableSpace()J

    move-result-wide p0

    return-wide p0
.end method
