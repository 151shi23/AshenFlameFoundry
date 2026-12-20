.class public Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;
.super Ljava/lang/Object;


# instance fields
.field public delayMs:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public dimen:Ljava/lang/String;
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public durationMs:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public from:F
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public fromXType:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public fromYType:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public parameter:F
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public pivotX:F
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public pivotY:F
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public property:Lcom/microsoft/xbox/toolkit/anim/AnimationProperty;
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public scaleRelativeToSelf:Z
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public to:F
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public toXType:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public toYType:I
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field

.field public type:Lcom/microsoft/xbox/toolkit/anim/AnimationFunctionType;
    .annotation runtime Lorg/simpleframework/xml/Attribute;
        required = false
    .end annotation
.end field


# direct methods
.method public constructor <init>()V
    .locals 2

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    sget-object v0, Lcom/microsoft/xbox/toolkit/anim/EasingMode;->EaseIn:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    iput-object v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    const/4 v0, 0x1

    iput v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->fromXType:I

    iput v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->fromYType:I

    const/high16 v1, 0x3f000000    # 0.5f

    iput v1, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->pivotX:F

    iput v1, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->pivotY:F

    iput-boolean v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->scaleRelativeToSelf:Z

    iput v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->toXType:I

    iput v0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->toYType:I

    return-void
.end method

.method private getInterpolator()Landroid/view/animation/Interpolator;
    .locals 2

    sget-object v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition$1;->$SwitchMap$com$microsoft$xbox$toolkit$anim$AnimationFunctionType:[I

    iget-object v1, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->type:Lcom/microsoft/xbox/toolkit/anim/AnimationFunctionType;

    invoke-virtual {v1}, Lcom/microsoft/xbox/toolkit/anim/AnimationFunctionType;->ordinal()I

    move-result v1

    aget v0, v0, v1

    const/4 v1, 0x1

    if-eq v0, v1, :cond_2

    const/4 v1, 0x2

    if-eq v0, v1, :cond_1

    const/4 v1, 0x3

    if-eq v0, v1, :cond_0

    new-instance v0, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;

    iget-object p0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    invoke-direct {v0, p0}, Lcom/microsoft/xbox/toolkit/anim/XLEInterpolator;-><init>(Lcom/microsoft/xbox/toolkit/anim/EasingMode;)V

    return-object v0

    :cond_0
    new-instance v0, Lcom/microsoft/xbox/toolkit/anim/BackEaseInterpolator;

    iget v1, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->parameter:F

    iget-object p0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    invoke-direct {v0, v1, p0}, Lcom/microsoft/xbox/toolkit/anim/BackEaseInterpolator;-><init>(FLcom/microsoft/xbox/toolkit/anim/EasingMode;)V

    return-object v0

    :cond_1
    new-instance v0, Lcom/microsoft/xbox/toolkit/anim/ExponentialInterpolator;

    iget v1, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->parameter:F

    iget-object p0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    invoke-direct {v0, v1, p0}, Lcom/microsoft/xbox/toolkit/anim/ExponentialInterpolator;-><init>(FLcom/microsoft/xbox/toolkit/anim/EasingMode;)V

    return-object v0

    :cond_2
    new-instance v0, Lcom/microsoft/xbox/toolkit/anim/SineInterpolator;

    iget-object p0, p0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->easing:Lcom/microsoft/xbox/toolkit/anim/EasingMode;

    invoke-direct {v0, p0}, Lcom/microsoft/xbox/toolkit/anim/SineInterpolator;-><init>(Lcom/microsoft/xbox/toolkit/anim/EasingMode;)V

    return-object v0
.end method


# virtual methods
.method public getAnimation()Landroid/view/animation/Animation;
    .locals 17

    move-object/from16 v0, p0

    invoke-direct {v0}, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->getInterpolator()Landroid/view/animation/Interpolator;

    move-result-object v1

    sget-object v2, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition$1;->$SwitchMap$com$microsoft$xbox$toolkit$anim$AnimationProperty:[I

    iget-object v3, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->property:Lcom/microsoft/xbox/toolkit/anim/AnimationProperty;

    invoke-virtual {v3}, Lcom/microsoft/xbox/toolkit/anim/AnimationProperty;->ordinal()I

    move-result v3

    aget v2, v2, v3

    const/4 v3, 0x0

    const/4 v4, 0x1

    if-eq v2, v4, :cond_7

    const/4 v5, 0x2

    if-eq v2, v5, :cond_4

    const/4 v4, 0x3

    if-eq v2, v4, :cond_3

    const/4 v4, 0x4

    if-eq v2, v4, :cond_2

    const/4 v4, 0x5

    if-eq v2, v4, :cond_0

    move-object v5, v3

    goto/16 :goto_3

    :cond_0
    iget-object v2, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->dimen:Ljava/lang/String;

    invoke-static {v2}, Lcom/microsoft/xbox/toolkit/XLERValueHelper;->findDimensionIdByName(Ljava/lang/String;)I

    move-result v2

    const/4 v4, 0x0

    if-ltz v2, :cond_1

    invoke-static {}, Lcom/microsoft/xboxtcui/XboxTcuiSdk;->getResources()Landroid/content/res/Resources;

    move-result-object v5

    invoke-virtual {v5, v2}, Landroid/content/res/Resources;->getDimensionPixelSize(I)I

    move-result v2

    goto :goto_0

    :cond_1
    move v2, v4

    :goto_0
    new-instance v5, Lcom/microsoft/xbox/toolkit/anim/HeightAnimation;

    invoke-direct {v5, v4, v2}, Lcom/microsoft/xbox/toolkit/anim/HeightAnimation;-><init>(II)V

    goto :goto_3

    :cond_2
    new-instance v6, Landroid/view/animation/TranslateAnimation;

    iget v11, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->fromYType:I

    iget v12, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->from:F

    iget v13, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->toYType:I

    iget v14, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->to:F

    const/4 v7, 0x1

    const/4 v8, 0x0

    const/4 v9, 0x1

    const/4 v10, 0x0

    invoke-direct/range {v6 .. v14}, Landroid/view/animation/TranslateAnimation;-><init>(IFIFIFIF)V

    move-object v5, v6

    goto :goto_3

    :cond_3
    new-instance v7, Landroid/view/animation/TranslateAnimation;

    iget v8, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->fromXType:I

    iget v9, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->from:F

    iget v10, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->toXType:I

    iget v11, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->to:F

    const/4 v14, 0x1

    const/4 v15, 0x0

    const/4 v12, 0x1

    const/4 v13, 0x0

    invoke-direct/range {v7 .. v15}, Landroid/view/animation/TranslateAnimation;-><init>(IFIFIFIF)V

    move-object v5, v7

    goto :goto_3

    :cond_4
    new-instance v8, Landroid/view/animation/ScaleAnimation;

    iget v9, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->from:F

    iget v10, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->to:F

    iget-boolean v2, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->scaleRelativeToSelf:Z

    if-eqz v2, :cond_5

    move v13, v4

    goto :goto_1

    :cond_5
    move v13, v5

    :goto_1
    iget v14, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->pivotX:F

    if-eqz v2, :cond_6

    move v15, v4

    goto :goto_2

    :cond_6
    move v15, v5

    :goto_2
    iget v2, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->pivotY:F

    move v11, v9

    move v12, v10

    move/from16 v16, v2

    invoke-direct/range {v8 .. v16}, Landroid/view/animation/ScaleAnimation;-><init>(FFFFIFIF)V

    move-object v5, v8

    goto :goto_3

    :cond_7
    new-instance v5, Landroid/view/animation/AlphaAnimation;

    iget v2, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->from:F

    iget v4, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->to:F

    invoke-direct {v5, v2, v4}, Landroid/view/animation/AlphaAnimation;-><init>(FF)V

    :goto_3
    if-nez v5, :cond_8

    return-object v3

    :cond_8
    iget v2, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->durationMs:I

    int-to-long v2, v2

    invoke-virtual {v5, v2, v3}, Landroid/view/animation/Animation;->setDuration(J)V

    invoke-virtual {v5, v1}, Landroid/view/animation/Animation;->setInterpolator(Landroid/view/animation/Interpolator;)V

    iget v0, v0, Lcom/microsoft/xbox/xle/anim/XLEAnimationDefinition;->delayMs:I

    int-to-long v0, v0

    invoke-virtual {v5, v0, v1}, Landroid/view/animation/Animation;->setStartOffset(J)V

    return-object v5
.end method
