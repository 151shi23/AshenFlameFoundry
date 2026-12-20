.class public Lcom/microsoft/xbox/toolkit/anim/BackEaseInterpolator;
.super Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;


# instance fields
.field private final amplitude:F


# direct methods
.method public constructor <init>(FLcom/microsoft/xbox/toolkit/anim/EasingMode;)V
    .locals 0

    invoke-direct {p0, p2}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;-><init>(Lcom/microsoft/xbox/toolkit/anim/EasingMode;)V

    iput p1, p0, Lcom/microsoft/xbox/toolkit/anim/BackEaseInterpolator;->amplitude:F

    return-void
.end method


# virtual methods
.method public getInterpolationCore(F)F
    .locals 6

    float-to-double v0, p1

    const-wide/16 v2, 0x0

    invoke-static {v0, v1, v2, v3}, Ljava/lang/Math;->max(DD)D

    move-result-wide v0

    double-to-float p1, v0

    mul-float v0, p1, p1

    mul-float/2addr v0, p1

    float-to-double v0, v0

    iget p0, p0, Lcom/microsoft/xbox/toolkit/anim/BackEaseInterpolator;->amplitude:F

    mul-float/2addr p0, p1

    float-to-double v2, p0

    float-to-double p0, p1

    const-wide v4, 0x400921fb54442d18L    # Math.PI

    mul-double/2addr p0, v4

    invoke-static {p0, p1}, Ljava/lang/Math;->sin(D)D

    move-result-wide p0

    mul-double/2addr v2, p0

    sub-double/2addr v0, v2

    double-to-float p0, v0

    return p0
.end method
