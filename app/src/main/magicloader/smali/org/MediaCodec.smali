.class public final Lorg/fmod/MediaCodec;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lorg/fmod/MediaCodec$NativeSource;
    }
.end annotation


# static fields
.field private static final AAC:Ljava/lang/String; = "audio/mp4a-latm"

.field private static final BYTES_PER_SAMPLE:I = 0x2

.field private static final INPUT_WAIT_US:J = 0x0L

.field private static final MICROS:J = 0xf4240L

.field private static final NONE:I = -0x1

.field private static final OUTPUT_WAIT_US:J = 0x2710L

.field private static final SKIP_CHUNK:I = 0x400

.field private static final TAG:Ljava/lang/String; = "fmod"


# instance fields
.field private channelCount:I

.field private codecPtr:J

.field private decoder:Landroid/media/MediaCodec;

.field private extractor:Landroid/media/MediaExtractor;

.field private inputDone:Z

.field private length:J

.field private outputDone:Z

.field private outputIndex:I

.field private sampleRate:I


# direct methods
.method static bridge synthetic -$$Nest$fgetcodecPtr(Lorg/fmod/MediaCodec;)J
    .locals 2

    iget-wide v0, p0, Lorg/fmod/MediaCodec;->codecPtr:J

    return-wide v0
.end method

.method public constructor <init>()V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, -0x1

    iput v0, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    return-void
.end method

.method private feedInput()V
    .locals 10

    :goto_0
    iget-boolean v0, p0, Lorg/fmod/MediaCodec;->inputDone:Z

    if-nez v0, :cond_2

    iget-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    const-wide/16 v1, 0x0

    invoke-virtual {v0, v1, v2}, Landroid/media/MediaCodec;->dequeueInputBuffer(J)I

    move-result v4

    if-gez v4, :cond_0

    goto :goto_1

    :cond_0
    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    iget-object v1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v1, v4}, Landroid/media/MediaCodec;->getInputBuffer(I)Ljava/nio/ByteBuffer;

    move-result-object v1

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2}, Landroid/media/MediaExtractor;->readSampleData(Ljava/nio/ByteBuffer;I)I

    move-result v6

    if-ltz v6, :cond_1

    iget-object v3, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {v0}, Landroid/media/MediaExtractor;->getSampleTime()J

    move-result-wide v7

    const/4 v9, 0x0

    const/4 v5, 0x0

    invoke-virtual/range {v3 .. v9}, Landroid/media/MediaCodec;->queueInputBuffer(IIIJI)V

    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {v0}, Landroid/media/MediaExtractor;->advance()Z

    goto :goto_0

    :cond_1
    iget-object v3, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    const-wide/16 v7, 0x0

    const/4 v9, 0x4

    const/4 v5, 0x0

    const/4 v6, 0x0

    invoke-virtual/range {v3 .. v9}, Landroid/media/MediaCodec;->queueInputBuffer(IIIJI)V

    const/4 v0, 0x1

    iput-boolean v0, p0, Lorg/fmod/MediaCodec;->inputDone:Z

    goto :goto_0

    :cond_2
    :goto_1
    return-void
.end method

.method public static native fmodGetSize(J)J
.end method

.method public static native fmodReadAt(JJ[BII)I
.end method

.method private open(ILandroid/media/MediaFormat;)Z
    .locals 6
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    const-string v0, "audio/mp4a-latm"

    invoke-static {v0}, Landroid/media/MediaCodec;->createDecoderByType(Ljava/lang/String;)Landroid/media/MediaCodec;

    move-result-object v0

    iput-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {v0, p1}, Landroid/media/MediaExtractor;->selectTrack(I)V

    iget-object p1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    const/4 v0, 0x0

    const/4 v1, 0x0

    invoke-virtual {p1, p2, v0, v0, v1}, Landroid/media/MediaCodec;->configure(Landroid/media/MediaFormat;Landroid/view/Surface;Landroid/media/MediaCrypto;I)V

    iget-object p1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {p1}, Landroid/media/MediaCodec;->start()V

    const-string p1, "encoder-delay"

    invoke-virtual {p2, p1}, Landroid/media/MediaFormat;->containsKey(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-virtual {p2, p1}, Landroid/media/MediaFormat;->getInteger(Ljava/lang/String;)I

    move-result p1

    goto :goto_0

    :cond_0
    move p1, v1

    :goto_0
    const-string v0, "encoder-padding"

    invoke-virtual {p2, v0}, Landroid/media/MediaFormat;->containsKey(Ljava/lang/String;)Z

    move-result v2

    if-eqz v2, :cond_1

    invoke-virtual {p2, v0}, Landroid/media/MediaFormat;->getInteger(Ljava/lang/String;)I

    move-result v1

    :cond_1
    const-string v0, "channel-count"

    invoke-virtual {p2, v0}, Landroid/media/MediaFormat;->getInteger(Ljava/lang/String;)I

    move-result v0

    iput v0, p0, Lorg/fmod/MediaCodec;->channelCount:I

    const-string v0, "sample-rate"

    invoke-virtual {p2, v0}, Landroid/media/MediaFormat;->getInteger(Ljava/lang/String;)I

    move-result v0

    iput v0, p0, Lorg/fmod/MediaCodec;->sampleRate:I

    const-string v0, "durationUs"

    invoke-virtual {p2, v0}, Landroid/media/MediaFormat;->getLong(Ljava/lang/String;)J

    move-result-wide v2

    iget p2, p0, Lorg/fmod/MediaCodec;->sampleRate:I

    int-to-long v4, p2

    mul-long/2addr v2, v4

    const-wide/32 v4, 0xf423f

    add-long/2addr v2, v4

    const-wide/32 v4, 0xf4240

    div-long/2addr v2, v4

    int-to-long p1, p1

    sub-long/2addr v2, p1

    int-to-long p1, v1

    sub-long/2addr v2, p1

    iput-wide v2, p0, Lorg/fmod/MediaCodec;->length:J

    const/4 p0, 0x1

    return p0
.end method

.method private pullOutput()V
    .locals 5

    new-instance v0, Landroid/media/MediaCodec$BufferInfo;

    invoke-direct {v0}, Landroid/media/MediaCodec$BufferInfo;-><init>()V

    iget-object v1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    const-wide/16 v2, 0x2710

    invoke-virtual {v1, v0, v2, v3}, Landroid/media/MediaCodec;->dequeueOutputBuffer(Landroid/media/MediaCodec$BufferInfo;J)I

    move-result v1

    if-ltz v1, :cond_0

    iget-object v2, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v2, v1}, Landroid/media/MediaCodec;->getOutputBuffer(I)Ljava/nio/ByteBuffer;

    move-result-object v2

    iget v3, v0, Landroid/media/MediaCodec$BufferInfo;->offset:I

    iget v4, v0, Landroid/media/MediaCodec$BufferInfo;->size:I

    add-int/2addr v3, v4

    invoke-virtual {v2, v3}, Ljava/nio/ByteBuffer;->limit(I)Ljava/nio/Buffer;

    iget v3, v0, Landroid/media/MediaCodec$BufferInfo;->offset:I

    invoke-virtual {v2, v3}, Ljava/nio/ByteBuffer;->position(I)Ljava/nio/Buffer;

    iput v1, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    :cond_0
    iget v0, v0, Landroid/media/MediaCodec$BufferInfo;->flags:I

    and-int/lit8 v0, v0, 0x4

    if-eqz v0, :cond_1

    const/4 v0, 0x1

    iput-boolean v0, p0, Lorg/fmod/MediaCodec;->outputDone:Z

    :cond_1
    return-void
.end method


# virtual methods
.method public getChannelCount()I
    .locals 0

    iget p0, p0, Lorg/fmod/MediaCodec;->channelCount:I

    return p0
.end method

.method public getLength()J
    .locals 2

    iget-wide v0, p0, Lorg/fmod/MediaCodec;->length:J

    return-wide v0
.end method

.method public getSampleRate()I
    .locals 0

    iget p0, p0, Lorg/fmod/MediaCodec;->sampleRate:I

    return p0
.end method

.method public init(J)Z
    .locals 3

    iput-wide p1, p0, Lorg/fmod/MediaCodec;->codecPtr:J

    new-instance p1, Landroid/media/MediaExtractor;

    invoke-direct {p1}, Landroid/media/MediaExtractor;-><init>()V

    iput-object p1, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    const/4 p2, 0x0

    :try_start_0
    new-instance v0, Lorg/fmod/MediaCodec$NativeSource;

    const/4 v1, 0x0

    invoke-direct {v0, p0, v1}, Lorg/fmod/MediaCodec$NativeSource;-><init>(Lorg/fmod/MediaCodec;Lorg/fmod/MediaCodec-IA;)V

    invoke-virtual {p1, v0}, Landroid/media/MediaExtractor;->setDataSource(Landroid/media/MediaDataSource;)V

    move p1, p2

    :goto_0
    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {v0}, Landroid/media/MediaExtractor;->getTrackCount()I

    move-result v0

    if-ge p1, v0, :cond_1

    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {v0, p1}, Landroid/media/MediaExtractor;->getTrackFormat(I)Landroid/media/MediaFormat;

    move-result-object v0

    const-string v1, "audio/mp4a-latm"

    const-string v2, "mime"

    invoke-virtual {v0, v2}, Landroid/media/MediaFormat;->getString(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-direct {p0, p1, v0}, Lorg/fmod/MediaCodec;->open(ILandroid/media/MediaFormat;)Z

    move-result p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/IllegalStateException; {:try_start_0 .. :try_end_0} :catch_0

    return p0

    :cond_0
    add-int/lit8 p1, p1, 0x1

    goto :goto_0

    :catch_0
    move-exception p0

    const-string p1, "fmod"

    const-string v0, "MediaCodec init failed"

    invoke-static {p1, v0, p0}, Landroid/util/Log;->w(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_1
    return p2
.end method

.method public read([BI)I
    .locals 4

    iget-boolean v0, p0, Lorg/fmod/MediaCodec;->inputDone:Z

    const/4 v1, 0x0

    const/4 v2, -0x1

    if-eqz v0, :cond_0

    iget-boolean v0, p0, Lorg/fmod/MediaCodec;->outputDone:Z

    if-eqz v0, :cond_0

    iget v0, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    if-ne v0, v2, :cond_0

    move v0, v2

    goto :goto_0

    :cond_0
    move v0, v1

    :goto_0
    invoke-direct {p0}, Lorg/fmod/MediaCodec;->feedInput()V

    iget-boolean v3, p0, Lorg/fmod/MediaCodec;->outputDone:Z

    if-nez v3, :cond_1

    iget v3, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    if-ne v3, v2, :cond_1

    invoke-direct {p0}, Lorg/fmod/MediaCodec;->pullOutput()V

    :cond_1
    iget v3, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    if-ne v3, v2, :cond_2

    return v0

    :cond_2
    iget-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v0, v3}, Landroid/media/MediaCodec;->getOutputBuffer(I)Ljava/nio/ByteBuffer;

    move-result-object v0

    invoke-virtual {v0}, Ljava/nio/ByteBuffer;->remaining()I

    move-result v3

    invoke-static {v3, p2}, Ljava/lang/Math;->min(II)I

    move-result p2

    invoke-virtual {v0, p1, v1, p2}, Ljava/nio/ByteBuffer;->get([BII)Ljava/nio/ByteBuffer;

    invoke-virtual {v0}, Ljava/nio/ByteBuffer;->hasRemaining()Z

    move-result p1

    if-nez p1, :cond_3

    iget-object p1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    iget v0, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    invoke-virtual {p1, v0, v1}, Landroid/media/MediaCodec;->releaseOutputBuffer(IZ)V

    iput v2, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    :cond_3
    return p2
.end method

.method public release()V
    .locals 2

    iget-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    invoke-virtual {v0}, Landroid/media/MediaCodec;->stop()V

    iget-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v0}, Landroid/media/MediaCodec;->release()V

    iput-object v1, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    :cond_0
    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    if-eqz v0, :cond_1

    invoke-virtual {v0}, Landroid/media/MediaExtractor;->release()V

    iput-object v1, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    :cond_1
    return-void
.end method

.method public seek(I)V
    .locals 10

    iget v0, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    const/4 v1, 0x0

    const/4 v2, -0x1

    if-eq v0, v2, :cond_0

    iget-object v3, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v3, v0, v1}, Landroid/media/MediaCodec;->releaseOutputBuffer(IZ)V

    iput v2, p0, Lorg/fmod/MediaCodec;->outputIndex:I

    :cond_0
    iput-boolean v1, p0, Lorg/fmod/MediaCodec;->inputDone:Z

    iput-boolean v1, p0, Lorg/fmod/MediaCodec;->outputDone:Z

    iget-object v0, p0, Lorg/fmod/MediaCodec;->decoder:Landroid/media/MediaCodec;

    invoke-virtual {v0}, Landroid/media/MediaCodec;->flush()V

    iget-object v0, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    int-to-long v2, p1

    const-wide/32 v4, 0xf4240

    mul-long v6, v2, v4

    iget p1, p0, Lorg/fmod/MediaCodec;->sampleRate:I

    int-to-long v8, p1

    div-long/2addr v6, v8

    invoke-virtual {v0, v6, v7, v1}, Landroid/media/MediaExtractor;->seekTo(JI)V

    iget-object p1, p0, Lorg/fmod/MediaCodec;->extractor:Landroid/media/MediaExtractor;

    invoke-virtual {p1}, Landroid/media/MediaExtractor;->getSampleTime()J

    move-result-wide v0

    iget p1, p0, Lorg/fmod/MediaCodec;->sampleRate:I

    int-to-long v6, p1

    mul-long/2addr v0, v6

    const-wide/32 v6, 0xf423f

    add-long/2addr v0, v6

    div-long/2addr v0, v4

    sub-long/2addr v2, v0

    iget p1, p0, Lorg/fmod/MediaCodec;->channelCount:I

    int-to-long v0, p1

    mul-long/2addr v2, v0

    const-wide/16 v0, 0x2

    mul-long/2addr v2, v0

    long-to-int p1, v2

    const/16 v0, 0x400

    new-array v1, v0, [B

    :goto_0
    if-lez p1, :cond_2

    invoke-static {v0, p1}, Ljava/lang/Math;->min(II)I

    move-result v2

    invoke-virtual {p0, v1, v2}, Lorg/fmod/MediaCodec;->read([BI)I

    move-result v2

    if-gez v2, :cond_1

    goto :goto_1

    :cond_1
    sub-int/2addr p1, v2

    goto :goto_0

    :cond_2
    :goto_1
    return-void
.end method
