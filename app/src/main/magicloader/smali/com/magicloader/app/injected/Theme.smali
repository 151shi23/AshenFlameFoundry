.class final Lcom/magicloader/app/injected/Theme;
.super Ljava/lang/Object;


# static fields
.field static final BODY_MEDIUM:I

.field static final BODY_SMALL:I

.field static final ELEVATED_CARD:I

.field static final ERROR:I

.field private static final FALLBACK_COLOR:I = -0x1

.field static final FILLED_CARD:I

.field static final ICON_BUTTON:I

.field static final LABEL_LARGE:I

.field static final LABEL_MEDIUM:I

.field static final ON_SURFACE_VARIANT:I

.field static final OUTLINED_BUTTON:I

.field static final PRIMARY:I

.field static final SIDE_DP:I = 0x10

.field static final SMALL_FAB:I

.field static final TEXT_BUTTON:I

.field static final TITLE_MEDIUM:I

.field static final TITLE_SMALL:I

.field static final TONAL_BUTTON:I


# direct methods
.method static constructor <clinit>()V
    .locals 1

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceTitleMedium:I

    sput v0, Lcom/magicloader/app/injected/Theme;->TITLE_MEDIUM:I

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceTitleSmall:I

    sput v0, Lcom/magicloader/app/injected/Theme;->TITLE_SMALL:I

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceBodyMedium:I

    sput v0, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceBodySmall:I

    sput v0, Lcom/magicloader/app/injected/Theme;->BODY_SMALL:I

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceLabelLarge:I

    sput v0, Lcom/magicloader/app/injected/Theme;->LABEL_LARGE:I

    sget v0, Lcom/google/android/material/R$attr;->textAppearanceLabelMedium:I

    sput v0, Lcom/magicloader/app/injected/Theme;->LABEL_MEDIUM:I

    sget v0, Lcom/google/android/material/R$attr;->colorPrimary:I

    sput v0, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    sget v0, Lcom/google/android/material/R$attr;->colorOnSurfaceVariant:I

    sput v0, Lcom/magicloader/app/injected/Theme;->ON_SURFACE_VARIANT:I

    sget v0, Lcom/google/android/material/R$attr;->colorError:I

    sput v0, Lcom/magicloader/app/injected/Theme;->ERROR:I

    sget v0, Lcom/google/android/material/R$attr;->materialCardViewFilledStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->FILLED_CARD:I

    sget v0, Lcom/google/android/material/R$attr;->materialCardViewElevatedStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->ELEVATED_CARD:I

    sget v0, Lcom/google/android/material/R$attr;->materialIconButtonStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->ICON_BUTTON:I

    sget v0, Lcom/google/android/material/R$attr;->materialButtonOutlinedStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->OUTLINED_BUTTON:I

    sget v0, Lcom/google/android/material/R$attr;->materialButtonStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->TONAL_BUTTON:I

    sget v0, Lcom/google/android/material/R$attr;->borderlessButtonStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->TEXT_BUTTON:I

    sget v0, Lcom/google/android/material/R$attr;->floatingActionButtonSmallStyle:I

    sput v0, Lcom/magicloader/app/injected/Theme;->SMALL_FAB:I

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method static color(Landroid/content/Context;I)I
    .locals 1

    const/4 v0, -0x1

    invoke-static {p0, p1, v0}, Lcom/google/android/material/color/MaterialColors;->getColor(Landroid/content/Context;II)I

    move-result p0

    return p0
.end method

.method static context(Landroid/app/Activity;)Landroid/content/Context;
    .locals 2

    new-instance v0, Landroid/view/ContextThemeWrapper;

    invoke-virtual {p0}, Landroid/app/Activity;->getApplicationContext()Landroid/content/Context;

    move-result-object p0

    sget v1, Lcom/magicloader/app/R$style;->Theme_MagicLoader_Overlay:I

    invoke-direct {v0, p0, v1}, Landroid/view/ContextThemeWrapper;-><init>(Landroid/content/Context;I)V

    return-object v0
.end method

.method static dp(Landroid/content/Context;F)I
    .locals 0

    invoke-virtual {p0}, Landroid/content/Context;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object p0

    iget p0, p0, Landroid/util/DisplayMetrics;->density:F

    mul-float/2addr p1, p0

    const/high16 p0, 0x3f000000    # 0.5f

    add-float/2addr p1, p0

    float-to-int p0, p1

    return p0
.end method

.method static iconButton(Landroid/content/Context;ILjava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;
    .locals 3

    new-instance v0, Lcom/google/android/material/button/MaterialButton;

    const/4 v1, 0x0

    sget v2, Lcom/magicloader/app/injected/Theme;->ICON_BUTTON:I

    invoke-direct {v0, p0, v1, v2}, Lcom/google/android/material/button/MaterialButton;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    invoke-virtual {v0, p1}, Lcom/google/android/material/button/MaterialButton;->setIconResource(I)V

    invoke-virtual {v0, p2}, Lcom/google/android/material/button/MaterialButton;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance p0, Lcom/magicloader/app/injected/Theme$$ExternalSyntheticLambda1;

    invoke-direct {p0, p3}, Lcom/magicloader/app/injected/Theme$$ExternalSyntheticLambda1;-><init>(Ljava/lang/Runnable;)V

    invoke-virtual {v0, p0}, Lcom/google/android/material/button/MaterialButton;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    return-object v0
.end method

.method static synthetic lambda$iconButton$0(Ljava/lang/Runnable;Landroid/view/View;)V
    .locals 0

    invoke-interface {p0}, Ljava/lang/Runnable;->run()V

    return-void
.end method

.method static synthetic lambda$textButton$1(Ljava/lang/Runnable;Landroid/view/View;)V
    .locals 0

    invoke-interface {p0}, Ljava/lang/Runnable;->run()V

    return-void
.end method

.method private static resource(Landroid/content/Context;I)I
    .locals 2

    new-instance v0, Landroid/util/TypedValue;

    invoke-direct {v0}, Landroid/util/TypedValue;-><init>()V

    invoke-virtual {p0}, Landroid/content/Context;->getTheme()Landroid/content/res/Resources$Theme;

    move-result-object p0

    const/4 v1, 0x1

    invoke-virtual {p0, p1, v0, v1}, Landroid/content/res/Resources$Theme;->resolveAttribute(ILandroid/util/TypedValue;Z)Z

    iget p0, v0, Landroid/util/TypedValue;->resourceId:I

    return p0
.end method

.method static ripple(Landroid/view/View;)V
    .locals 2

    invoke-virtual {p0}, Landroid/view/View;->getContext()Landroid/content/Context;

    move-result-object v0

    const v1, 0x101030e

    invoke-static {v0, v1}, Lcom/magicloader/app/injected/Theme;->resource(Landroid/content/Context;I)I

    move-result v0

    invoke-virtual {p0, v0}, Landroid/view/View;->setBackgroundResource(I)V

    return-void
.end method

.method static row(Landroid/content/Context;)Landroid/widget/LinearLayout;
    .locals 1

    new-instance v0, Landroid/widget/LinearLayout;

    invoke-direct {v0, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 p0, 0x0

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/16 p0, 0x10

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->setGravity(I)V

    return-object v0
.end method

.method static stacked(Landroid/content/Context;I)Landroid/widget/LinearLayout$LayoutParams;
    .locals 3

    new-instance v0, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v1, -0x1

    const/4 v2, -0x2

    invoke-direct {v0, v1, v2}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    int-to-float p1, p1

    invoke-static {p0, p1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    iput p0, v0, Landroid/widget/LinearLayout$LayoutParams;->topMargin:I

    return-object v0
.end method

.method static text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;
    .locals 1

    new-instance v0, Lcom/google/android/material/textview/MaterialTextView;

    invoke-direct {v0, p0}, Lcom/google/android/material/textview/MaterialTextView;-><init>(Landroid/content/Context;)V

    invoke-virtual {v0, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    invoke-static {p0, p2}, Lcom/magicloader/app/injected/Theme;->resource(Landroid/content/Context;I)I

    move-result p0

    invoke-virtual {v0, p0}, Landroid/widget/TextView;->setTextAppearance(I)V

    return-object v0
.end method

.method static textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;
    .locals 3

    new-instance v0, Lcom/google/android/material/button/MaterialButton;

    const/4 v1, 0x0

    sget v2, Lcom/magicloader/app/injected/Theme;->TEXT_BUTTON:I

    invoke-direct {v0, p0, v1, v2}, Lcom/google/android/material/button/MaterialButton;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    invoke-virtual {v0, p1}, Lcom/google/android/material/button/MaterialButton;->setText(Ljava/lang/CharSequence;)V

    new-instance p0, Lcom/magicloader/app/injected/Theme$$ExternalSyntheticLambda0;

    invoke-direct {p0, p2}, Lcom/magicloader/app/injected/Theme$$ExternalSyntheticLambda0;-><init>(Ljava/lang/Runnable;)V

    invoke-virtual {v0, p0}, Lcom/google/android/material/button/MaterialButton;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    return-object v0
.end method
