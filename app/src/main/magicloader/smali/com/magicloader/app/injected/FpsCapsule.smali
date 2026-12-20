.class final Lcom/magicloader/app/injected/FpsCapsule;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/LiveStats$Listener;


# static fields
.field private static final GOOD_FPS:F = 55.0f

.field private static final GOOD_SEED:I = -0x801f60

.field private static final MARGIN_DP:I = 0x8

.field private static final WARN_FPS:F = 30.0f

.field private static final WARN_SEED:I = -0x3b95


# instance fields
.field private final bad:I

.field private final good:I

.field private final text:Landroid/widget/TextView;

.field private final view:Lcom/google/android/material/card/MaterialCardView;

.field private final warn:I


# direct methods
.method constructor <init>(Landroid/content/Context;)V
    .locals 4

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const v0, -0x801f60

    invoke-static {p1, v0}, Lcom/google/android/material/color/MaterialColors;->harmonizeWithPrimary(Landroid/content/Context;I)I

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/FpsCapsule;->good:I

    const/16 v0, -0x3b95

    invoke-static {p1, v0}, Lcom/google/android/material/color/MaterialColors;->harmonizeWithPrimary(Landroid/content/Context;I)I

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/FpsCapsule;->warn:I

    sget v0, Lcom/magicloader/app/injected/Theme;->ERROR:I

    invoke-static {p1, v0}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/FpsCapsule;->bad:I

    const-string v0, "-- \u5e27\u7387"

    sget v1, Lcom/magicloader/app/injected/Theme;->LABEL_MEDIUM:I

    invoke-static {p1, v0, v1}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v0

    iput-object v0, p0, Lcom/magicloader/app/injected/FpsCapsule;->text:Landroid/widget/TextView;

    const/high16 v1, 0x41400000    # 12.0f

    invoke-static {p1, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    const/high16 v2, 0x40c00000    # 6.0f

    invoke-static {p1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    invoke-virtual {v0, v1, v2, v1, v2}, Landroid/widget/TextView;->setPadding(IIII)V

    const-string v1, "tnum"

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setFontFeatureSettings(Ljava/lang/String;)V

    new-instance v1, Lcom/google/android/material/card/MaterialCardView;

    const/4 v2, 0x0

    sget v3, Lcom/magicloader/app/injected/Theme;->FILLED_CARD:I

    invoke-direct {v1, p1, v2, v3}, Lcom/google/android/material/card/MaterialCardView;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    iput-object v1, p0, Lcom/magicloader/app/injected/FpsCapsule;->view:Lcom/google/android/material/card/MaterialCardView;

    new-instance p0, Landroid/widget/FrameLayout$LayoutParams;

    const/4 p1, -0x2

    invoke-direct {p0, p1, p1}, Landroid/widget/FrameLayout$LayoutParams;-><init>(II)V

    invoke-virtual {v1, v0, p0}, Lcom/google/android/material/card/MaterialCardView;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    return-void
.end method


# virtual methods
.method layout()Landroid/widget/FrameLayout$LayoutParams;
    .locals 3

    new-instance v0, Landroid/widget/FrameLayout$LayoutParams;

    const/4 v1, -0x2

    const v2, 0x800033

    invoke-direct {v0, v1, v1, v2}, Landroid/widget/FrameLayout$LayoutParams;-><init>(III)V

    iget-object p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->view:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {p0}, Lcom/google/android/material/card/MaterialCardView;->getContext()Landroid/content/Context;

    move-result-object p0

    const/high16 v1, 0x41000000    # 8.0f

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    invoke-virtual {v0, p0, p0, p0, p0}, Landroid/widget/FrameLayout$LayoutParams;->setMargins(IIII)V

    return-object v0
.end method

.method public onStats(Lcom/magicloader/app/injected/LiveStats;)V
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/FpsCapsule;->view:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v0}, Lcom/google/android/material/card/MaterialCardView;->getVisibility()I

    move-result v0

    if-eqz v0, :cond_0

    return-void

    :cond_0
    invoke-virtual {p1}, Lcom/magicloader/app/injected/LiveStats;->fps()F

    move-result v0

    iget-object v1, p0, Lcom/magicloader/app/injected/FpsCapsule;->text:Landroid/widget/TextView;

    const/4 v2, 0x0

    cmpl-float v2, v0, v2

    if-lez v2, :cond_1

    sget-object v2, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-static {v0}, Ljava/lang/Float;->valueOf(F)Ljava/lang/Float;

    move-result-object v3

    invoke-virtual {p1}, Lcom/magicloader/app/injected/LiveStats;->frameMs()F

    move-result p1

    invoke-static {p1}, Ljava/lang/Float;->valueOf(F)Ljava/lang/Float;

    move-result-object p1

    filled-new-array {v3, p1}, [Ljava/lang/Object;

    move-result-object p1

    const-string v3, "%.0f fps  %.1f ms"

    invoke-static {v2, v3, p1}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p1

    goto :goto_0

    :cond_1
    const-string p1, "-- fps"

    :goto_0
    invoke-virtual {v1, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    iget-object p1, p0, Lcom/magicloader/app/injected/FpsCapsule;->text:Landroid/widget/TextView;

    const/high16 v1, 0x425c0000    # 55.0f

    cmpl-float v1, v0, v1

    if-ltz v1, :cond_2

    iget p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->good:I

    goto :goto_1

    :cond_2
    const/high16 v1, 0x41f00000    # 30.0f

    cmpl-float v0, v0, v1

    if-ltz v0, :cond_3

    iget p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->warn:I

    goto :goto_1

    :cond_3
    iget p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->bad:I

    :goto_1
    invoke-virtual {p1, p0}, Landroid/widget/TextView;->setTextColor(I)V

    return-void
.end method

.method setShown(Z)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->view:Lcom/google/android/material/card/MaterialCardView;

    if-eqz p1, :cond_0

    const/4 p1, 0x0

    goto :goto_0

    :cond_0
    const/16 p1, 0x8

    :goto_0
    invoke-virtual {p0, p1}, Lcom/google/android/material/card/MaterialCardView;->setVisibility(I)V

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/FpsCapsule;->view:Lcom/google/android/material/card/MaterialCardView;

    return-object p0
.end method
