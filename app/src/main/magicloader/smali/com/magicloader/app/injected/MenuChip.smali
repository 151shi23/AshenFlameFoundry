.class final Lcom/magicloader/app/injected/MenuChip;
.super Ljava/lang/Object;


# static fields
.field private static final DRAG_SLOP_DP:I = 0x6

.field private static final FALLBACK_Y_FRACTION:F = 0.38f


# instance fields
.field private final chip:Landroid/view/View;


# direct methods
.method static bridge synthetic -$$Nest$smmove(Landroid/view/View;FF)V
    .locals 0

    invoke-static {p0, p1, p2}, Lcom/magicloader/app/injected/MenuChip;->move(Landroid/view/View;FF)V

    return-void
.end method

.method constructor <init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/lang/Runnable;)V
    .locals 3

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Lcom/google/android/material/floatingactionbutton/FloatingActionButton;

    const/4 v1, 0x0

    sget v2, Lcom/magicloader/app/injected/Theme;->SMALL_FAB:I

    invoke-direct {v0, p2, v1, v2}, Lcom/google/android/material/floatingactionbutton/FloatingActionButton;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    sget v1, Lcom/magicloader/app/R$drawable;->ic_tune:I

    invoke-virtual {v0, v1}, Lcom/google/android/material/floatingactionbutton/FloatingActionButton;->setImageResource(I)V

    const-string v1, "Magic \u83dc\u5355"

    invoke-virtual {v0, v1}, Lcom/google/android/material/floatingactionbutton/FloatingActionButton;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance v1, Lcom/magicloader/app/injected/MenuChip$$ExternalSyntheticLambda0;

    invoke-direct {v1, p4}, Lcom/magicloader/app/injected/MenuChip$$ExternalSyntheticLambda0;-><init>(Ljava/lang/Runnable;)V

    invoke-virtual {v0, v1}, Lcom/google/android/material/floatingactionbutton/FloatingActionButton;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuChip;->chip:Landroid/view/View;

    const/high16 p4, 0x40c00000    # 6.0f

    invoke-static {p2, p4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p4

    new-instance v1, Lcom/magicloader/app/injected/MenuChip$1;

    invoke-direct {v1, p0, p4, p3}, Lcom/magicloader/app/injected/MenuChip$1;-><init>(Lcom/magicloader/app/injected/MenuChip;ILcom/magicloader/app/injected/OptionStore;)V

    invoke-virtual {v0, v1}, Landroid/view/View;->setOnTouchListener(Landroid/view/View$OnTouchListener;)V

    invoke-virtual {p1}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    iget p0, p0, Landroid/util/DisplayMetrics;->heightPixels:I

    int-to-float p0, p0

    const p1, 0x3ec28f5c    # 0.38f

    mul-float/2addr p0, p1

    float-to-int p0, p0

    const/high16 p1, 0x41000000    # 8.0f

    invoke-static {p2, p1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p1

    invoke-virtual {p3, p1}, Lcom/magicloader/app/injected/OptionStore;->chipX(I)I

    move-result p1

    int-to-float p1, p1

    invoke-virtual {v0, p1}, Landroid/view/View;->setX(F)V

    invoke-virtual {p3, p0}, Lcom/magicloader/app/injected/OptionStore;->chipY(I)I

    move-result p0

    int-to-float p0, p0

    invoke-virtual {v0, p0}, Landroid/view/View;->setY(F)V

    return-void
.end method

.method static synthetic lambda$new$0(Ljava/lang/Runnable;Landroid/view/View;)V
    .locals 0

    invoke-interface {p0}, Ljava/lang/Runnable;->run()V

    return-void
.end method

.method private static move(Landroid/view/View;FF)V
    .locals 3

    invoke-virtual {p0}, Landroid/view/View;->getParent()Landroid/view/ViewParent;

    move-result-object v0

    check-cast v0, Landroid/view/View;

    if-nez v0, :cond_0

    return-void

    :cond_0
    invoke-virtual {v0}, Landroid/view/View;->getWidth()I

    move-result v1

    invoke-virtual {p0}, Landroid/view/View;->getWidth()I

    move-result v2

    sub-int/2addr v1, v2

    int-to-float v1, v1

    invoke-static {p1, v1}, Ljava/lang/Math;->min(FF)F

    move-result p1

    const/4 v1, 0x0

    invoke-static {v1, p1}, Ljava/lang/Math;->max(FF)F

    move-result p1

    invoke-virtual {p0, p1}, Landroid/view/View;->setX(F)V

    invoke-virtual {v0}, Landroid/view/View;->getHeight()I

    move-result p1

    invoke-virtual {p0}, Landroid/view/View;->getHeight()I

    move-result v0

    sub-int/2addr p1, v0

    int-to-float p1, p1

    invoke-static {p2, p1}, Ljava/lang/Math;->min(FF)F

    move-result p1

    invoke-static {v1, p1}, Ljava/lang/Math;->max(FF)F

    move-result p1

    invoke-virtual {p0, p1}, Landroid/view/View;->setY(F)V

    return-void
.end method


# virtual methods
.method layout()Landroid/widget/FrameLayout$LayoutParams;
    .locals 1

    new-instance p0, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v0, -0x2

    invoke-direct {p0, v0, v0}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    return-object p0
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuChip;->chip:Landroid/view/View;

    return-object p0
.end method
