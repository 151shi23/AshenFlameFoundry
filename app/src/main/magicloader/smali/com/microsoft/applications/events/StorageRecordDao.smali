.class public abstract Lcom/microsoft/applications/events/StorageRecordDao;
.super Ljava/lang/Object;


# static fields
.field protected static final idCount:I = 0x40


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public abstract deleteAllRecords()I
.end method

.method public deleteById([J)I
    .locals 5

    const/4 v0, 0x0

    move v1, v0

    move v2, v1

    :goto_0
    array-length v3, p1

    if-ge v1, v3, :cond_0

    array-length v3, p1

    sub-int/2addr v3, v1

    const/16 v4, 0x40

    invoke-static {v4, v3}, Ljava/lang/Math;->min(II)I

    move-result v3

    new-array v4, v3, [J

    invoke-static {p1, v1, v4, v0, v3}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    invoke-virtual {p0, v4}, Lcom/microsoft/applications/events/StorageRecordDao;->deleteByIdBlock([J)I

    move-result v3

    add-int/2addr v2, v3

    add-int/lit8 v1, v1, 0x40

    goto :goto_0

    :cond_0
    return v2
.end method

.method public abstract deleteByIdBlock([J)I
.end method

.method public abstract deleteRecordInner([Lcom/microsoft/applications/events/StorageRecord;)I
.end method

.method public abstract deleteRecordsByToken(Ljava/lang/String;)I
.end method

.method public getAndReserve(IJJJ)[Lcom/microsoft/applications/events/StorageRecord;
    .locals 0

    invoke-virtual {p0, p4, p5}, Lcom/microsoft/applications/events/StorageRecordDao;->releaseExpired(J)I

    invoke-virtual {p0, p1, p2, p3}, Lcom/microsoft/applications/events/StorageRecordDao;->getUnreservedRecords(IJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object p1

    array-length p2, p1

    if-nez p2, :cond_0

    return-object p1

    :cond_0
    array-length p2, p1

    new-array p2, p2, [J

    const/4 p3, 0x0

    :goto_0
    array-length p4, p1

    if-ge p3, p4, :cond_1

    aget-object p4, p1, p3

    iget-wide p4, p4, Lcom/microsoft/applications/events/StorageRecord;->id:J

    aput-wide p4, p2, p3

    add-int/lit8 p3, p3, 0x1

    goto :goto_0

    :cond_1
    invoke-virtual {p0, p2, p6, p7}, Lcom/microsoft/applications/events/StorageRecordDao;->setReserved([JJ)V

    return-object p1
.end method

.method public abstract getMinLatency(J)Ljava/lang/Long;
.end method

.method public abstract getRecords(IJ)[Lcom/microsoft/applications/events/StorageRecord;
.end method

.method public getRecords(ZIJ)[Lcom/microsoft/applications/events/StorageRecord;
    .locals 2

    if-eqz p1, :cond_0

    invoke-virtual {p0, p2, p3, p4}, Lcom/microsoft/applications/events/StorageRecordDao;->getRecords(IJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object p0

    return-object p0

    :cond_0
    int-to-long v0, p2

    invoke-virtual {p0, v0, v1}, Lcom/microsoft/applications/events/StorageRecordDao;->getMinLatency(J)Ljava/lang/Long;

    move-result-object p1

    if-eqz p1, :cond_1

    invoke-virtual {p1}, Ljava/lang/Long;->longValue()J

    move-result-wide v0

    invoke-virtual {p0, v0, v1, p3, p4}, Lcom/microsoft/applications/events/StorageRecordDao;->getUnreservedByLatency(JJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object p1

    array-length v0, p1

    if-lez v0, :cond_0

    return-object p1

    :cond_1
    const/4 p0, 0x0

    new-array p0, p0, [Lcom/microsoft/applications/events/StorageRecord;

    return-object p0
.end method

.method public abstract getRetryExpired([JJ)[Lcom/microsoft/applications/events/StorageRecord;
.end method

.method public abstract getUnreservedByLatency(JJ)[Lcom/microsoft/applications/events/StorageRecord;
.end method

.method public abstract getUnreservedRecords(IJ)[Lcom/microsoft/applications/events/StorageRecord;
.end method

.method public varargs abstract insertRecords([Lcom/microsoft/applications/events/StorageRecord;)[J
.end method

.method public abstract recordCount(I)J
.end method

.method public abstract releaseAndIncrementRetryCounts([J)I
.end method

.method public abstract releaseExpired(J)I
.end method

.method public releaseRecords([JZJLjava/util/TreeMap;)J
    .locals 20
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "([JZJ",
            "Ljava/util/TreeMap<",
            "Ljava/lang/String;",
            "Ljava/lang/Long;",
            ">;)J"
        }
    .end annotation

    move-object/from16 v0, p0

    move-object/from16 v1, p1

    move-wide/from16 v2, p3

    move-object/from16 v4, p5

    const-wide/16 v5, 0x0

    if-eqz p2, :cond_3

    const/4 v7, 0x0

    move-wide v9, v5

    move v8, v7

    :goto_0
    array-length v11, v1

    if-ge v8, v11, :cond_2

    array-length v11, v1

    sub-int/2addr v11, v8

    const/16 v12, 0x40

    invoke-static {v11, v12}, Ljava/lang/Math;->min(II)I

    move-result v11

    new-array v12, v11, [J

    invoke-static {v1, v8, v12, v7, v11}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    invoke-virtual {v0, v12, v2, v3}, Lcom/microsoft/applications/events/StorageRecordDao;->getRetryExpired([JJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object v11

    array-length v13, v11

    move v14, v7

    :goto_1
    if-ge v14, v13, :cond_1

    aget-object v15, v11, v14

    iget-object v7, v15, Lcom/microsoft/applications/events/StorageRecord;->tenantToken:Ljava/lang/String;

    invoke-virtual {v4, v7}, Ljava/util/TreeMap;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/lang/Long;

    if-nez v7, :cond_0

    invoke-static {v5, v6}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    :cond_0
    iget-object v15, v15, Lcom/microsoft/applications/events/StorageRecord;->tenantToken:Ljava/lang/String;

    invoke-virtual {v7}, Ljava/lang/Long;->longValue()J

    move-result-wide v16

    const-wide/16 v18, 0x1

    add-long v16, v16, v18

    invoke-static/range {v16 .. v17}, Ljava/lang/Long;->valueOf(J)Ljava/lang/Long;

    move-result-object v7

    invoke-virtual {v4, v15, v7}, Ljava/util/TreeMap;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v14, v14, 0x1

    const/4 v7, 0x0

    goto :goto_1

    :cond_1
    invoke-virtual {v0, v12, v2, v3}, Lcom/microsoft/applications/events/StorageRecordDao;->getRetryExpired([JJ)[Lcom/microsoft/applications/events/StorageRecord;

    move-result-object v7

    invoke-virtual {v0, v7}, Lcom/microsoft/applications/events/StorageRecordDao;->deleteRecordInner([Lcom/microsoft/applications/events/StorageRecord;)I

    move-result v7

    int-to-long v13, v7

    add-long/2addr v9, v13

    invoke-virtual {v0, v12}, Lcom/microsoft/applications/events/StorageRecordDao;->releaseAndIncrementRetryCounts([J)I

    add-int/lit8 v8, v8, 0x40

    const/4 v7, 0x0

    goto :goto_0

    :cond_2
    return-wide v9

    :cond_3
    invoke-virtual {v0, v1, v5, v6}, Lcom/microsoft/applications/events/StorageRecordDao;->setReserved([JJ)V

    return-wide v5
.end method

.method public releaseUnconsumed([Lcom/microsoft/applications/events/StorageRecord;I)V
    .locals 4

    array-length v0, p1

    sub-int/2addr v0, p2

    new-array p2, v0, [J

    const/4 v1, 0x0

    :goto_0
    if-ge v1, v0, :cond_0

    aget-object v2, p1, v1

    iget-wide v2, v2, Lcom/microsoft/applications/events/StorageRecord;->id:J

    aput-wide v2, p2, v1

    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_0
    const-wide/16 v0, 0x0

    invoke-virtual {p0, p2, v0, v1}, Lcom/microsoft/applications/events/StorageRecordDao;->setReserved([JJ)V

    return-void
.end method

.method public setReserved([JJ)V
    .locals 4

    const/4 v0, 0x0

    move v1, v0

    :goto_0
    array-length v2, p1

    if-ge v1, v2, :cond_0

    array-length v2, p1

    sub-int/2addr v2, v1

    const/16 v3, 0x40

    invoke-static {v2, v3}, Ljava/lang/Math;->min(II)I

    move-result v2

    new-array v3, v2, [J

    invoke-static {p1, v1, v3, v0, v2}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    invoke-virtual {p0, v3, p2, p3}, Lcom/microsoft/applications/events/StorageRecordDao;->setReservedBlock([JJ)I

    add-int/lit8 v1, v1, 0x40

    goto :goto_0

    :cond_0
    return-void
.end method

.method public abstract setReservedBlock([JJ)I
.end method

.method public abstract totalRecordCount()J
.end method

.method public abstract totalSize()J
.end method

.method public abstract trim(J)I
.end method
