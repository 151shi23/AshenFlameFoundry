.class final Lorg/fmod/MediaCodec$NativeSource;
.super Landroid/media/MediaDataSource;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lorg/fmod/MediaCodec;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x12
    name = "NativeSource"
.end annotation


# instance fields
.field final synthetic this$0:Lorg/fmod/MediaCodec;


# direct methods
.method private constructor <init>(Lorg/fmod/MediaCodec;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1010
        }
        names = {
            null
        }
    .end annotation

    iput-object p1, p0, Lorg/fmod/MediaCodec$NativeSource;->this$0:Lorg/fmod/MediaCodec;

    invoke-direct {p0}, Landroid/media/MediaDataSource;-><init>()V

    return-void
.end method

.method synthetic constructor <init>(Lorg/fmod/MediaCodec;Lorg/fmod/MediaCodec-IA;)V
    .locals 0

    invoke-direct {p0, p1}, Lorg/fmod/MediaCodec$NativeSource;-><init>(Lorg/fmod/MediaCodec;)V

    return-void
.end method


# virtual methods
.method public close()V
    .locals 0

    return-void
.end method

.method public getSize()J
    .locals 2

    iget-object p0, p0, Lorg/fmod/MediaCodec$NativeSource;->this$0:Lorg/fmod/MediaCodec;

    invoke-static {p0}, Lorg/fmod/MediaCodec;->-$$Nest$fgetcodecPtr(Lorg/fmod/MediaCodec;)J

    move-result-wide v0

    invoke-static {v0, v1}, Lorg/fmod/MediaCodec;->fmodGetSize(J)J

    move-result-wide v0

    return-wide v0
.end method

.method public readAt(J[BII)I
    .locals 7

    iget-object p0, p0, Lorg/fmod/MediaCodec$NativeSource;->this$0:Lorg/fmod/MediaCodec;

    invoke-static {p0}, Lorg/fmod/MediaCodec;->-$$Nest$fgetcodecPtr(Lorg/fmod/MediaCodec;)J

    move-result-wide v0

    move-wide v2, p1

    move-object v4, p3

    move v5, p4

    move v6, p5

    invoke-static/range {v0 .. v6}, Lorg/fmod/MediaCodec;->fmodReadAt(JJ[BII)I

    move-result p0

    return p0
.end method
