.class public Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/view/animation/Interpolator;


# instance fields
.field private final easingMode:Lcom/microsoft/xbox/toolkit/anim/EasingMode;


# direct methods
.method public constructor <init>(Lcom/microsoft/xbox/toolkit/anim/EasingMode;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->easingMode:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    return-void
.end method


# virtual methods
.method public getInterpolation(F)F
    .locals 5

    const/4 v0, 0x0

    cmpg-float v0, p1, v0

    if-ltz v0, :cond_4

    const/high16 v0, 0x3f800000    # 1.0f

    cmpl-float v1, p1, v0

    if-gtz v1, :cond_4

    sget-object v1, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator$1;->$SwitchMap$com$microsoft$xbox$toolkit$anim$EasingMode:[I

    iget-object v2, p0, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->easingMode:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    invoke-virtual {v2}, Lcom/microsoft/xbox/toolkit/anim/EasingMode;->ordinal()I

    move-result v2

    aget v1, v1, v2

    const/4 v2, 0x1

    if-eq v1, v2, :cond_3

    const/4 v2, 0x2

    if-eq v1, v2, :cond_2

    const/4 v2, 0x3

    if-eq v1, v2, :cond_0

    return p1

    :cond_0
    float-to-double v1, p1

    const-wide/high16 v3, 0x3fe0000000000000L    # 0.5

    cmpg-double v1, v1, v3

    const/high16 v2, 0x40000000    # 2.0f

    if-gez v1, :cond_1

    mul-float/2addr p1, v2

    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->getInterpolationCore(F)F

    move-result p0

    div-float/2addr p0, v2

    return p0

    :cond_1
    mul-float/2addr p1, v2

    sub-float p1, v2, p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->getInterpolationCore(F)F

    move-result p0

    sub-float/2addr v0, p0

    div-float/2addr v0, v2

    const/high16 p0, 0x3f000000    # 0.5f

    add-float/2addr v0, p0

    return v0

    :cond_2
    sub-float p1, v0, p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->getInterpolationCore(F)F

    move-result p0

    sub-float/2addr v0, p0

    return v0

    :cond_3
    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;->getInterpolationCore(F)F

    move-result p0

    return p0

    :cond_4
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "should respect 0<=normalizedTime<=1"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method

.method public getInterpolationCore(F)F
    .locals 0

    return p1
.end method
