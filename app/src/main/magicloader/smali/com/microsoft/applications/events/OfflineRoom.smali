.class public Lcom/microsoft/applications/events/OfflineRoom;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/AutoCloseable;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/applications/events/OfflineRoom$TrimTransaction;
    }
.end annotation


# static fields
.field static final $assertionsDisabled:Z


# instance fields
.field m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

.field m_pageSize:J

.field m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

.field m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;


# direct methods
.method public constructor <init>(Landroid/content/Context;Ljava/lang/String;)V
    .locals 5

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    const-wide/16 v1, 0x1000

    iput-wide v1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_pageSize:J

    const-string v1, ":memory:"

    invoke-virtual {p2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    const-class p2, Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-static {p1, p2}, Landroidx/room/Room;->inMemoryDatabaseBuilder(Landroid/content/Context;Ljava/lang/Class;)Landroidx/room/RoomDatabase$Builder;

    move-result-object p1

    goto :goto_0

    :cond_0
    const-class v1, Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-static {p1, v1, p2}, Landroidx/room/Room;->databaseBuilder(Landroid/content/Context;Ljava/lang/Class;Ljava/lang/String;)Landroidx/room/RoomDatabase$Builder;

    move-result-object p1

    :goto_0
    invoke-virtual {p1}, Landroidx/room/RoomDatabase$Builder;->fallbackToDestructiveMigration()Landroidx/room/RoomDatabase$Builder;

    sget-object p2, Landroidx/room/RoomDatabase$JournalMode;->WRITE_AHEAD_LOGGING:Landroidx/room/RoomDatabase$JournalMode;

    invoke-virtual {p1, p2}, Landroidx/room/RoomDatabase$Builder;->setJournalMode(Landroidx/room/RoomDatabase$JournalMode;)Landroidx/room/RoomDatabase$Builder;

    invoke-virtual {p1}, Landroidx/room/RoomDatabase$Builder;->build()Landroidx/room/RoomDatabase;

    move-result-object p1

    check-cast p1, Lcom/microsoft/applications/events/OfflineRoomDatabase;

    iput-object p1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-virtual {p1}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->getStorageRecordDao()Lcom/microsoft/applications/events/StorageRecordDao;

    move-result-object p1

    iput-object p1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    iget-object p1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-virtual {p1}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->getStorageSettingDao()Lcom/microsoft/applications/events/StorageSettingDao;

    move-result-object p1

    iput-object p1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    iget-object p1, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    const-string p2, "PRAGMA page_size"

    invoke-virtual {p1, p2, v0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->query(Ljava/lang/String;[Ljava/lang/Object;)Landroid/database/Cursor;

    move-result-object p1

    invoke-interface {p1}, Landroid/database/Cursor;->getCount()I

    move-result p2

    const/4 v1, 0x0

    const/4 v2, 0x1

    if-ne p2, v2, :cond_1

    invoke-interface {p1}, Landroid/database/Cursor;->getColumnCount()I

    move-result p2

    if-ne p2, v2, :cond_1

    invoke-interface {p1}, Landroid/database/Cursor;->moveToFirst()Z

    invoke-interface {p1, v1}, Landroid/database/Cursor;->getLong(I)J

    move-result-wide v3

    iput-wide v3, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_pageSize:J

    goto :goto_1

    :cond_1
    invoke-interface {p1}, Landroid/database/Cursor;->getCount()I

    move-result p2

    invoke-static {p2}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p2

    invoke-interface {p1}, Landroid/database/Cursor;->getColumnCount()I

    move-result v3

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v3

    filled-new-array {p2, v3}, [Ljava/lang/Object;

    move-result-object p2

    const-string v3, "Unexpected result from PRAGMA page_size: %d rows, %d columns"

    invoke-static {v3, p2}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p2

    const-string v3, "MAE"

    invoke-static {v3, p2}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    :goto_1
    if-eqz p1, :cond_2

    invoke-interface {p1}, Landroid/database/Cursor;->close()V

    :cond_2
    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    const-string p1, "PRAGMA page_count"

    invoke-virtual {p0, p1, v0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->query(Ljava/lang/String;[Ljava/lang/Object;)Landroid/database/Cursor;

    move-result-object p0

    invoke-interface {p0}, Landroid/database/Cursor;->getCount()I

    move-result p1

    if-ne p1, v2, :cond_3

    invoke-interface {p0}, Landroid/database/Cursor;->getColumnCount()I

    move-result p1

    if-ne p1, v2, :cond_3

    invoke-interface {p0}, Landroid/database/Cursor;->moveToFirst()Z

    invoke-interface {p0, v1}, Landroid/database/Cursor;->getLong(I)J

    :cond_3
    if-eqz p0, :cond_4

    invoke-interface {p0}, Landroid/database/Cursor;->close()V

    :cond_4
    return-void
.end method

.method public static native connectContext(Landroid/content/Context;)V
.end method


# virtual methods
.method public close()V
    .locals 1

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-virtual {v0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->isOpen()Z

    move-result v0

    if-eqz v0, :cond_0

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    invoke-virtual {v0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->close()V

    :cond_0
    const/4 v0, 0x0

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    iput-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    return-void
.end method

.method public deleteAllRecords()J
    .locals 2

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0}, Lcom/microsoft/applications/events/StorageRecordDao;->deleteAllRecords()I

    move-result p0

    int-to-long v0, p0

    return-wide v0
.end method

.method public deleteAllSettings()V
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    invoke-interface {p0}, Lcom/microsoft/applications/events/StorageSettingDao;->deleteAllSettings()I

    return-void
.end method

.method public deleteById([J)J
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1}, Lcom/microsoft/applications/events/StorageRecordDao;->deleteById([J)I

    move-result p0

    int-to-long p0, p0

    return-wide p0
.end method

.method public deleteByToken(Ljava/lang/String;)J
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1}, Lcom/microsoft/applications/events/StorageRecordDao;->deleteRecordsByToken(Ljava/lang/String;)I

    move-result p0

    int-to-long p0, p0

    return-wide p0
.end method

.method public deleteSetting(Ljava/lang/String;)V
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    invoke-interface {p0, p1}, Lcom/microsoft/applications/events/StorageSettingDao;->deleteSetting(Ljava/lang/String;)I

    return-void
.end method

.method public explain(Ljava/lang/String;)V
    .locals 10

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "EXPLAIN QUERY PLAN "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const/4 v0, 0x0

    invoke-virtual {p0, p1, v0}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->query(Ljava/lang/String;[Ljava/lang/Object;)Landroid/database/Cursor;

    move-result-object p0

    :try_start_0
    invoke-interface {p0}, Landroid/database/Cursor;->getCount()I

    move-result p1

    invoke-interface {p0}, Landroid/database/Cursor;->getColumnCount()I

    move-result v0

    invoke-interface {p0}, Landroid/database/Cursor;->moveToFirst()Z

    invoke-interface {p0}, Landroid/database/Cursor;->getColumnNames()[Ljava/lang/String;

    move-result-object v1

    const/4 v2, 0x0

    move v3, v2

    :goto_0
    array-length v4, v1
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    const-string v5, "MAE"

    if-ge v3, v4, :cond_0

    :try_start_1
    const-string v4, "e"

    aget-object v6, v1, v3

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v7

    invoke-interface {p0, v3}, Landroid/database/Cursor;->getType(I)I

    move-result v8

    invoke-static {v8}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v8

    filled-new-array {v6, v7, v8}, [Ljava/lang/Object;

    move-result-object v6

    invoke-static {v4, v6}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v4

    invoke-static {v5, v4}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_0
    move v3, v2

    :goto_1
    if-ge v3, p1, :cond_3

    invoke-interface {p0, v3}, Landroid/database/Cursor;->moveToPosition(I)Z

    move-result v4

    if-nez v4, :cond_1

    goto :goto_3

    :cond_1
    move v4, v2

    :goto_2
    if-ge v4, v0, :cond_2

    const-string v6, "%d %s: %s"

    invoke-static {v3}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v7

    aget-object v8, v1, v4

    invoke-interface {p0, v4}, Landroid/database/Cursor;->getString(I)Ljava/lang/String;

    move-result-object v9

    filled-new-array {v7, v8, v9}, [Ljava/lang/Object;

    move-result-object v7

    invoke-static {v6, v7}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object v6

    invoke-static {v5, v6}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    add-int/lit8 v4, v4, 0x1

    goto :goto_2

    :cond_2
    add-int/lit8 v3, v3, 0x1

    goto :goto_1

    :cond_3
    :goto_3
    if-eqz p0, :cond_4

    invoke-interface {p0}, Landroid/database/Cursor;->close()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :cond_4
    return-void

    :catchall_0
    move-exception p1

    if-eqz p0, :cond_5

    :try_start_2
    invoke-interface {p0}, Landroid/database/Cursor;->close()V
    :try_end_2
    .catchall {:try_start_2 .. :try_end_2} :catchall_1

    goto :goto_4

    :catchall_1
    move-exception p0

    invoke-virtual {p1, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_5
    :goto_4
    throw p1
.end method

.method public getAndReserve(IJJJ)[Lcom/microsoft/applications/events/StorageRecord;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual/range {p0 .. p7}, Lcom/microsoft/applications/events/StorageRecordDao;->getAndReserve(IJJJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object p0

    return-object p0
.end method

.method public getRecordCount(I)J
    .locals 1

    const/4 v0, -0x1

    if-ne p1, v0, :cond_0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0}, Lcom/microsoft/applications/events/StorageRecordDao;->totalRecordCount()J

    move-result-wide p0

    return-wide p0

    :cond_0
    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1}, Lcom/microsoft/applications/events/StorageRecordDao;->recordCount(I)J

    move-result-wide p0

    return-wide p0
.end method

.method public getRecords(ZIJ)[Lcom/microsoft/applications/events/StorageRecord;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1, p2, p3, p4}, Lcom/microsoft/applications/events/StorageRecordDao;->getRecords(ZIJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object p0

    return-object p0
.end method

.method public getSetting(Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    invoke-interface {p0, p1}, Lcom/microsoft/applications/events/StorageSettingDao;->getValues(Ljava/lang/String;)[Lcom/microsoft/applications/events/StorageSetting;

    move-result-object p0

    array-length p1, p0

    if-lez p1, :cond_0

    const/4 p1, 0x0

    aget-object p0, p0, p1

    iget-object p0, p0, Lcom/microsoft/applications/events/StorageSetting;->value:Ljava/lang/String;

    return-object p0

    :cond_0
    const-string p0, ""

    return-object p0
.end method

.method public releaseRecords([JZJ)[Lcom/microsoft/applications/events/ByTenant;
    .locals 6

    new-instance v5, Ljava/util/TreeMap;

    invoke-direct {v5}, Ljava/util/TreeMap;-><init>()V

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    move-object v1, p1

    move v2, p2

    move-wide v3, p3

    invoke-virtual/range {v0 .. v5}, Lcom/microsoft/applications/events/StorageRecordDao;->releaseRecords([JZJLjava/util/TreeMap;)J

    invoke-virtual {v5}, Ljava/util/TreeMap;->size()I

    move-result p0

    new-array p0, p0, [Lcom/microsoft/applications/events/ByTenant;

    invoke-virtual {v5}, Ljava/util/TreeMap;->firstEntry()Ljava/util/Map$Entry;

    move-result-object p1

    const/4 p2, 0x0

    :goto_0
    if-eqz p1, :cond_0

    new-instance p3, Lcom/microsoft/applications/events/ByTenant;

    invoke-interface {p1}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object p4

    check-cast p4, Ljava/lang/String;

    invoke-interface {p1}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/Long;

    invoke-direct {p3, p4, v0}, Lcom/microsoft/applications/events/ByTenant;-><init>(Ljava/lang/String;Ljava/lang/Long;)V

    aput-object p3, p0, p2

    add-int/lit8 p2, p2, 0x1

    invoke-interface {p1}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    invoke-virtual {v5, p1}, Ljava/util/TreeMap;->higherEntry(Ljava/lang/Object;)Ljava/util/Map$Entry;

    move-result-object p1

    goto :goto_0

    :cond_0
    return-object p0
.end method

.method public releaseUnconsumed([Lcom/microsoft/applications/events/StorageRecord;I)V
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1, p2}, Lcom/microsoft/applications/events/StorageRecordDao;->releaseUnconsumed([Lcom/microsoft/applications/events/StorageRecord;I)V

    return-void
.end method

.method public storeFromBuffers(I[I[B[I[J)V
    .locals 0

    invoke-virtual/range {p0 .. p5}, Lcom/microsoft/applications/events/OfflineRoom;->storeFromBuffersIds(I[I[B[I[J)[J

    return-void
.end method

.method public storeFromBuffersIds(I[I[B[I[J)[J
    .locals 1

    new-array p4, p1, [Lcom/microsoft/applications/events/StorageRecord;

    if-lez p1, :cond_1

    const/4 p0, 0x0

    aget-wide p4, p5, p0

    new-instance p1, Ljava/lang/String;

    aget p4, p2, p0

    invoke-direct {p1, p3, p0, p4}, Ljava/lang/String;-><init>([BII)V

    aget p1, p2, p0

    const/4 p5, 0x1

    aget p4, p2, p5

    new-array v0, p4, [B

    :cond_0
    :goto_0
    aget p4, p2, p5

    if-ge p0, p4, :cond_0

    add-int p4, p0, p1

    aget-byte p4, p3, p4

    aput-byte p4, v0, p0

    add-int/lit8 p0, p0, 0x1

    goto :goto_0

    :cond_1
    invoke-virtual {p0, p4}, Lcom/microsoft/applications/events/OfflineRoom;->storeRecords([Lcom/microsoft/applications/events/StorageRecord;)[J

    move-result-object p0

    return-object p0
.end method

.method public varargs storeRecords([Lcom/microsoft/applications/events/StorageRecord;)[J
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_srDao:Lcom/microsoft/applications/events/StorageRecordDao;

    invoke-virtual {p0, p1}, Lcom/microsoft/applications/events/StorageRecordDao;->insertRecords([Lcom/microsoft/applications/events/StorageRecord;)[J

    move-result-object p0

    return-object p0
.end method

.method public storeSetting(Ljava/lang/String;Ljava/lang/String;)J
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_settingDao:Lcom/microsoft/applications/events/StorageSettingDao;

    invoke-interface {p0, p1, p2}, Lcom/microsoft/applications/events/StorageSettingDao;->setValue(Ljava/lang/String;Ljava/lang/String;)J

    move-result-wide p0

    return-wide p0
.end method

.method public totalSize()J
    .locals 5

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    const-string v1, "PRAGMA page_count"

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->query(Ljava/lang/String;[Ljava/lang/Object;)Landroid/database/Cursor;

    move-result-object v0

    :try_start_0
    invoke-interface {v0}, Landroid/database/Cursor;->moveToFirst()Z

    const/4 v1, 0x0

    invoke-interface {v0, v1}, Landroid/database/Cursor;->getLong(I)J

    move-result-wide v1

    iget-wide v3, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_pageSize:J

    mul-long/2addr v1, v3

    if-eqz v0, :cond_0

    invoke-interface {v0}, Landroid/database/Cursor;->close()V
    :try_end_0
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :cond_0
    return-wide v1

    :catchall_0
    move-exception p0

    if-eqz v0, :cond_1

    :try_start_1
    invoke-interface {v0}, Landroid/database/Cursor;->close()V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_1

    goto :goto_0

    :catchall_1
    move-exception v0

    invoke-virtual {p0, v0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_1
    :goto_0
    throw p0
.end method

.method public trim(J)J
    .locals 5

    invoke-virtual {p0}, Lcom/microsoft/applications/events/OfflineRoom;->totalSize()J

    move-result-wide v0

    cmp-long v0, v0, p1

    const-wide/16 v1, 0x0

    if-gtz v0, :cond_0

    return-wide v1

    :cond_0
    const-string v0, "Start trim"

    const-string v3, "MAE"

    invoke-static {v3, v0}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    iget-object v0, p0, Lcom/microsoft/applications/events/OfflineRoom;->m_db:Lcom/microsoft/applications/events/OfflineRoomDatabase;

    new-instance v4, Lcom/microsoft/applications/events/OfflineRoom$TrimTransaction;

    invoke-direct {v4, p0, p0, p1, p2}, Lcom/microsoft/applications/events/OfflineRoom$TrimTransaction;-><init>(Lcom/microsoft/applications/events/OfflineRoom;Lcom/microsoft/applications/events/OfflineRoom;J)V

    invoke-virtual {v0, v4}, Lcom/microsoft/applications/events/OfflineRoomDatabase;->runInTransaction(Ljava/util/concurrent/Callable;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/Long;

    if-nez p0, :cond_1

    const-string p0, "Null result from trim"

    invoke-static {v3, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;)I

    return-wide v1

    :cond_1
    const-string p1, "Dropped %d records in trim"

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p2

    invoke-static {p1, p2}, Ljava/lang/String;->format(Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    invoke-static {v3, p1}, Landroid/util/Log;->i(Ljava/lang/String;Ljava/lang/String;)I

    invoke-virtual {p0}, Ljava/lang/Long;->longValue()J

    move-result-wide p0

    return-wide p0
.end method
