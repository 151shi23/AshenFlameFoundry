.class final Lcom/magicloader/app/injected/NativeBridge;
.super Ljava/lang/Object;


# static fields
.field static final CULLED_CHUNKS:I = 0x2

.field static final FRAME_MS:I = 0x0

.field static final RENDER_SCALE:I = 0x1

.field static final SHADOW_CHUNKS:I = 0x3


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static native clearFrost()V
.end method

.method static native frostUsable()Z
.end method

.method static native liveNumbers()[F
.end method

.method static native optionSchema()Ljava/lang/String;
.end method

.method static native packStatus()Ljava/lang/String;
.end method

.method static native rendererStatus()Ljava/lang/String;
.end method

.method static native setFrost(FFFFF)V
.end method

.method static native setOption(Ljava/lang/String;F)Z
.end method

.method static native setRendererEnabled(Z)V
.end method
