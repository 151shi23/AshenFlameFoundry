.class public final Lorg/fmod/AudioDevice;
.super Ljava/lang/Object;


# static fields
.field private static final BYTES_PER_SAMPLE:I = 0x2

.field private static final TAG:Ljava/lang/String; = "fmod"


# instance fields
.field private track:Landroid/media/AudioTrack;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static channelMask(I)I
    .locals 1

    const/4 v0, 0x1

    if-eq p0, v0, :cond_3

    const/4 v0, 0x2

    if-eq p0, v0, :cond_2

    const/4 v0, 0x6

    if-eq p0, v0, :cond_1

    const/16 v0, 0x8

    if-eq p0, v0, :cond_0

    const/4 p0, 0x0

    return p0

    :cond_0
    const/16 p0, 0x18fc

    return p0

    :cond_1
    const/16 p0, 0xfc

    return p0

    :cond_2
    const/16 p0, 0xc

    return p0

    :cond_3
    const/4 p0, 0x4

    return p0
.end method


# virtual methods
.method public close()V
    .locals 1

    iget-object v0, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    if-nez v0, :cond_0

    return-void

    :cond_0
    :try_start_0
    invoke-virtual {v0}, Landroid/media/AudioTrack;->stop()V
    :try_end_0
    .catch Ljava/lang/IllegalStateException; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    iget-object v0, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    invoke-virtual {v0}, Landroid/media/AudioTrack;->release()V

    const/4 v0, 0x0

    iput-object v0, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    return-void
.end method

.method public init(IIII)Z
    .locals 4

    invoke-static {p1}, Lorg/fmod/AudioDevice;->channelMask(I)I

    move-result v0

    const/4 v1, 0x0

    if-nez v0, :cond_0

    return v1

    :cond_0
    const/4 v2, 0x2

    invoke-static {p2, v0, v2}, Landroid/media/AudioTrack;->getMinBufferSize(III)I

    move-result v3

    mul-int/2addr p3, p4

    mul-int/2addr p3, p1

    mul-int/2addr p3, v2

    invoke-static {p3, v3}, Ljava/lang/Math;->max(II)I

    move-result p1

    :try_start_0
    new-instance p3, Landroid/media/AudioTrack$Builder;

    invoke-direct {p3}, Landroid/media/AudioTrack$Builder;-><init>()V

    new-instance p4, Landroid/media/AudioAttributes$Builder;

    invoke-direct {p4}, Landroid/media/AudioAttributes$Builder;-><init>()V

    const/16 v3, 0xe

    invoke-virtual {p4, v3}, Landroid/media/AudioAttributes$Builder;->setUsage(I)Landroid/media/AudioAttributes$Builder;

    move-result-object p4

    invoke-virtual {p4, v2}, Landroid/media/AudioAttributes$Builder;->setContentType(I)Landroid/media/AudioAttributes$Builder;

    move-result-object p4

    invoke-virtual {p4}, Landroid/media/AudioAttributes$Builder;->build()Landroid/media/AudioAttributes;

    move-result-object p4

    invoke-virtual {p3, p4}, Landroid/media/AudioTrack$Builder;->setAudioAttributes(Landroid/media/AudioAttributes;)Landroid/media/AudioTrack$Builder;

    move-result-object p3

    new-instance p4, Landroid/media/AudioFormat$Builder;

    invoke-direct {p4}, Landroid/media/AudioFormat$Builder;-><init>()V

    invoke-virtual {p4, p2}, Landroid/media/AudioFormat$Builder;->setSampleRate(I)Landroid/media/AudioFormat$Builder;

    move-result-object p2

    invoke-virtual {p2, v0}, Landroid/media/AudioFormat$Builder;->setChannelMask(I)Landroid/media/AudioFormat$Builder;

    move-result-object p2

    invoke-virtual {p2, v2}, Landroid/media/AudioFormat$Builder;->setEncoding(I)Landroid/media/AudioFormat$Builder;

    move-result-object p2

    invoke-virtual {p2}, Landroid/media/AudioFormat$Builder;->build()Landroid/media/AudioFormat;

    move-result-object p2

    invoke-virtual {p3, p2}, Landroid/media/AudioTrack$Builder;->setAudioFormat(Landroid/media/AudioFormat;)Landroid/media/AudioTrack$Builder;

    move-result-object p2

    invoke-virtual {p2, p1}, Landroid/media/AudioTrack$Builder;->setBufferSizeInBytes(I)Landroid/media/AudioTrack$Builder;

    move-result-object p1

    const/4 p2, 0x1

    invoke-virtual {p1, p2}, Landroid/media/AudioTrack$Builder;->setTransferMode(I)Landroid/media/AudioTrack$Builder;

    move-result-object p1

    invoke-virtual {p1}, Landroid/media/AudioTrack$Builder;->build()Landroid/media/AudioTrack;

    move-result-object p1

    iput-object p1, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    invoke-virtual {p1}, Landroid/media/AudioTrack;->play()V
    :try_end_0
    .catch Ljava/lang/IllegalArgumentException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/IllegalStateException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/UnsupportedOperationException; {:try_start_0 .. :try_end_0} :catch_0

    return p2

    :catch_0
    move-exception p1

    const-string p2, "fmod"

    const-string p3, "AudioDevice init failed"

    invoke-static {p2, p3, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    invoke-virtual {p0}, Lorg/fmod/AudioDevice;->close()V

    return v1
.end method

.method public write([BI)V
    .locals 1

    iget-object p0, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    if-eqz p0, :cond_0

    const/4 v0, 0x0

    invoke-virtual {p0, p1, v0, p2}, Landroid/media/AudioTrack;->write([BII)I

    :cond_0
    return-void
.end method

.method public write([SI)V
    .locals 1

    iget-object p0, p0, Lorg/fmod/AudioDevice;->track:Landroid/media/AudioTrack;

    if-eqz p0, :cond_0

    const/4 v0, 0x0

    invoke-virtual {p0, p1, v0, p2}, Landroid/media/AudioTrack;->write([SII)I

    :cond_0
    return-void
.end method
