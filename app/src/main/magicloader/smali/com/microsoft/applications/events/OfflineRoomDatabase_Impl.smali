.class public final Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;
.super Lcom/microsoft/applications/events/OfflineRoomDatabase;


# instance fields
.field private volatile _storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

.field private volatile _storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;-><init>()V

    return-void
.end method

.method static synthetic access$000(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$100(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$1000(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$200(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$300(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$400(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$500(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$602(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;Landroidx/sqlite/db/SupportSQLiteDatabase;)Landroidx/sqlite/db/SupportSQLiteDatabase;
    .locals 0

    iput-object p1, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mDatabase:Landroidx/sqlite/db/SupportSQLiteDatabase;

    return-object p1
.end method

.method static synthetic access$700(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;Landroidx/sqlite/db/SupportSQLiteDatabase;)V
    .locals 0

    invoke-virtual {p0, p1}, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->internalInitInvalidationTracker(Landroidx/sqlite/db/SupportSQLiteDatabase;)V

    return-void
.end method

.method static synthetic access$800(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method

.method static synthetic access$900(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;)Ljava/util/List;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->mCallbacks:Ljava/util/List;

    return-object p0
.end method


# virtual methods
.method public clearAllTables()V
    .locals 4

    const-string v0, "VACUUM"

    const-string v1, "PRAGMA wal_checkpoint(FULL)"

    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->assertNotMainThread()V

    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->getOpenHelper()Landroidx/sqlite/db/SupportSQLiteOpenHelper;

    move-result-object v2

    invoke-interface {v2}, Landroidx/sqlite/db/SupportSQLiteOpenHelper;->getWritableDatabase()Landroidx/sqlite/db/SupportSQLiteDatabase;

    move-result-object v2

    :try_start_0
    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->beginTransaction()V

    const-string v3, "DELETE FROM `StorageRecord`"

    invoke-interface {v2, v3}, Landroidx/sqlite/db/SupportSQLiteDatabase;->execSQL(Ljava/lang/String;)V

    const-string v3, "DELETE FROM `StorageSetting`"

    invoke-interface {v2, v3}, Landroidx/sqlite/db/SupportSQLiteDatabase;->execSQL(Ljava/lang/String;)V

    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->setTransactionSuccessful()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->endTransaction()V

    invoke-interface {v2, v1}, Landroidx/sqlite/db/SupportSQLiteDatabase;->query(Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    invoke-interface {p0}, Landroid/database/Cursor;->close()V

    invoke-interface {v2}, Landroidx/sqlite/db/SupportSQLiteDatabase;->inTransaction()Z

    move-result p0

    if-nez p0, :cond_0

    invoke-interface {v2, v0}, Landroidx/sqlite/db/SupportSQLiteDatabase;->execSQL(Ljava/lang/String;)V

    :cond_0
    return-void

    :catchall_0
    move-exception v3

    invoke-super {p0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->endTransaction()V

    invoke-interface {v2, v1}, Landroidx/sqlite/db/SupportSQLiteDatabase;->query(Ljava/lang/String;)Landroid/database/Cursor;

    move-result-object p0

    invoke-interface {p0}, Landroid/database/Cursor;->close()V

    invoke-interface {v2}, Landroidx/sqlite/db/SupportSQLiteDatabase;->inTransaction()Z

    move-result p0

    if-nez p0, :cond_1

    invoke-interface {v2, v0}, Landroidx/sqlite/db/SupportSQLiteDatabase;->execSQL(Ljava/lang/String;)V

    :cond_1
    throw v3
.end method

.method protected createInvalidationTracker()Landroidx/room/InvalidationTracker;
    .locals 6

    new-instance v0, Landroidx/room/InvalidationTracker;

    new-instance v1, Ljava/util/HashMap;

    const/4 v2, 0x0

    invoke-direct {v1, v2}, Ljava/util/HashMap;-><init>(I)V

    new-instance v3, Ljava/util/HashMap;

    invoke-direct {v3, v2}, Ljava/util/HashMap;-><init>(I)V

    const/4 v4, 0x2

    new-array v4, v4, [Ljava/lang/String;

    const-string v5, "StorageRecord"

    aput-object v5, v4, v2

    const/4 v2, 0x1

    const-string v5, "StorageSetting"

    aput-object v5, v4, v2

    invoke-direct {v0, p0, v1, v3, v4}, Landroidx/room/InvalidationTracker;-><init>(Landroidx/room/RoomDatabase;Ljava/util/Map;Ljava/util/Map;[Ljava/lang/String;)V

    return-object v0
.end method

.method protected createOpenHelper(Landroidx/room/DatabaseConfiguration;)Landroidx/sqlite/db/SupportSQLiteOpenHelper;
    .locals 5

    iget-object v0, p1, Landroidx/room/DatabaseConfiguration;->sqliteOpenHelperFactory:Landroidx/sqlite/db/SupportSQLiteOpenHelper$Factory;

    iget-object v1, p1, Landroidx/room/DatabaseConfiguration;->context:Landroid/content/Context;

    invoke-static {v1}, Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration;->builder(Landroid/content/Context;)Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;

    move-result-object v1

    iget-object v2, p1, Landroidx/room/DatabaseConfiguration;->name:Ljava/lang/String;

    invoke-virtual {v1, v2}, Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;->name(Ljava/lang/String;)Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;

    move-result-object v1

    new-instance v2, Landroidx/room/RoomOpenHelper;

    new-instance v3, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl$1;

    const/4 v4, 0x3

    invoke-direct {v3, p0, v4}, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl$1;-><init>(Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;I)V

    const-string p0, "c562644244e4b7e47787917e9f63a59e"

    const-string v4, "2b88cd37477c619d428f0b5e60adeaef"

    invoke-direct {v2, p1, v3, p0, v4}, Landroidx/room/RoomOpenHelper;-><init>(Landroidx/room/DatabaseConfiguration;Landroidx/room/RoomOpenHelper$Delegate;Ljava/lang/String;Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;->callback(Landroidx/sqlite/db/SupportSQLiteOpenHelper$Callback;)Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;

    move-result-object p0

    invoke-virtual {p0}, Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration$Builder;->build()Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration;

    move-result-object p0

    invoke-interface {v0, p0}, Landroidx/sqlite/db/SupportSQLiteOpenHelper$Factory;->create(Landroidx/sqlite/db/SupportSQLiteOpenHelper$Configuration;)Landroidx/sqlite/db/SupportSQLiteOpenHelper;

    move-result-object p0

    return-object p0
.end method

.method public getAutoMigrations(Ljava/util/Map;)Ljava/util/List;
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/Map<",
            "Ljava/lang/Class<",
            "+",
            "Landroidx/room/migration/AutoMigrationSpec;",
            ">;",
            "Landroidx/room/migration/AutoMigrationSpec;",
            ">;)",
            "Ljava/util/List<",
            "Landroidx/room/migration/Migration;",
            ">;"
        }
    .end annotation

    sget-object p0, Ljava/util/Collections;->EMPTY_LIST:Ljava/util/List;

    return-object p0
.end method

.method public getRequiredAutoMigrationSpecs()Ljava/util/Set;
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Set<",
            "Ljava/lang/Class<",
            "+",
            "Landroidx/room/migration/AutoMigrationSpec;",
            ">;>;"
        }
    .end annotation

    new-instance p0, Ljava/util/HashSet;

    invoke-direct {p0}, Ljava/util/HashSet;-><init>()V

    return-object p0
.end method

.method protected getRequiredTypeConverters()Ljava/util/Map;
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Map<",
            "Ljava/lang/Class<",
            "*>;",
            "Ljava/util/List<",
            "Ljava/lang/Class<",
            "*>;>;>;"
        }
    .end annotation

    new-instance p0, Ljava/util/HashMap;

    invoke-direct {p0}, Ljava/util/HashMap;-><init>()V

    const-class v0, Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-static {}, Lcom/microsoft/applications/events/StorageRecordDao_Impl;->getRequiredConverters()Ljava/util/List;

    move-result-object v1

    invoke-virtual {p0, v0, v1}, Ljava/util/HashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    const-class v0, Lcom/microsoft/applications/events/StorageSettingDao;

    invoke-static {}, Lcom/microsoft/applications/events/StorageSettingDao_Impl;->getRequiredConverters()Ljava/util/List;

    move-result-object v1

    invoke-virtual {p0, v0, v1}, Ljava/util/HashMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    return-object p0
.end method

.method public getStorageRecordDao()Lcom/microsoft/applications/events/StorageRecordDao;
    .locals 1

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

    if-eqz v0, :cond_0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

    return-object p0

    :cond_0
    monitor-enter p0

    :try_start_0
    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

    if-nez v0, :cond_1

    new-instance v0, Lcom/microsoft/applications/events/StorageRecordDao_Impl;

    invoke-direct {v0, p0}, Lcom/microsoft/applications/events/StorageRecordDao_Impl;-><init>(Landroidx/room/RoomDatabase;)V

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

    :cond_1
    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageRecordDao:Lcom/microsoft/applications/events/StorageRecordDao;

    monitor-exit p0

    return-object v0

    :catchall_0
    move-exception v0

    monitor-exit p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    throw v0
.end method

.method public getStorageSettingDao()Lcom/microsoft/applications/events/StorageSettingDao;
    .locals 1

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    if-eqz v0, :cond_0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    return-object p0

    :cond_0
    monitor-enter p0

    :try_start_0
    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    if-nez v0, :cond_1

    new-instance v0, Lcom/microsoft/applications/events/StorageSettingDao_Impl;

    invoke-direct {v0, p0}, Lcom/microsoft/applications/events/StorageSettingDao_Impl;-><init>(Landroidx/room/RoomDatabase;)V

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    :cond_1
    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoomDatabase_Impl;->_storageSettingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    monitor-exit p0

    return-object v0

    :catchall_0
    move-exception v0

    monitor-exit p0
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    throw v0
.end method
