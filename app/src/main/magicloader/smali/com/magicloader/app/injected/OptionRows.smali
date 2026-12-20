.class final Lcom/magicloader/app/injected/OptionRows;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/OptionRows$Listener;
    }
.end annotation


# static fields
.field private static final MAX_SEGMENTS:I = 0x3

.field private static final MAX_SEGMENT_CHARS:I = 0xe

.field private static final SLIDER_TUCK_DP:I = 0x4

.field private static final VALUE_MIN_WIDTH_DP:I = 0x24


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static choice(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
    .locals 11

    invoke-static {p1}, Lcom/magicloader/app/injected/OptionRows;->listed(Lcom/magicloader/app/injected/MenuOption;)Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-static {p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->choiceList(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;

    move-result-object p0

    return-object p0

    :cond_0
    invoke-static {p0}, Lcom/magicloader/app/injected/OptionRows;->container(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    iget-object v1, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    const/4 v2, 0x0

    if-nez v1, :cond_1

    invoke-static {p0, p1, v2}, Lcom/magicloader/app/injected/OptionRows;->header(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;)Landroid/widget/LinearLayout;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_1
    new-instance v1, Lcom/google/android/material/button/MaterialButtonToggleGroup;

    invoke-direct {v1, p0}, Lcom/google/android/material/button/MaterialButtonToggleGroup;-><init>(Landroid/content/Context;)V

    const/4 v3, 0x1

    invoke-virtual {v1, v3}, Lcom/google/android/material/button/MaterialButtonToggleGroup;->setSingleSelection(Z)V

    invoke-virtual {v1, v3}, Lcom/google/android/material/button/MaterialButtonToggleGroup;->setSelectionRequired(Z)V

    iget-object v3, p1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v3, v3

    new-array v4, v3, [I

    const/4 v5, 0x0

    move v6, v5

    :goto_0
    const/4 v7, -0x2

    if-ge v6, v3, :cond_2

    new-instance v8, Lcom/google/android/material/button/MaterialButton;

    sget v9, Lcom/magicloader/app/injected/Theme;->OUTLINED_BUTTON:I

    invoke-direct {v8, p0, v2, v9}, Lcom/google/android/material/button/MaterialButton;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    invoke-static {}, Landroid/view/View;->generateViewId()I

    move-result v9

    aput v9, v4, v6

    invoke-virtual {v8, v9}, Lcom/google/android/material/button/MaterialButton;->setId(I)V

    iget-object v9, p1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    aget-object v9, v9, v6

    invoke-virtual {v8, v9}, Lcom/google/android/material/button/MaterialButton;->setText(Ljava/lang/CharSequence;)V

    new-instance v9, Landroid/widget/LinearLayout$LayoutParams;

    const/high16 v10, 0x3f800000    # 1.0f

    invoke-direct {v9, v5, v7, v10}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v1, v8, v9}, Lcom/google/android/material/button/MaterialButtonToggleGroup;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    add-int/lit8 v6, v6, 0x1

    goto :goto_0

    :cond_2
    iget v2, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {v2}, Ljava/lang/Math;->round(F)I

    move-result v2

    if-ltz v2, :cond_3

    if-ge v2, v3, :cond_3

    aget v2, v4, v2

    invoke-virtual {v1, v2}, Lcom/google/android/material/button/MaterialButtonToggleGroup;->check(I)V

    :cond_3
    new-instance v2, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda3;

    invoke-direct {v2, p1, v4, p2}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda3;-><init>(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;)V

    invoke-virtual {v1, v2}, Lcom/google/android/material/button/MaterialButtonToggleGroup;->addOnButtonCheckedListener(Lcom/google/android/material/button/MaterialButtonToggleGroup$OnButtonCheckedListener;)V

    new-instance p1, Landroid/widget/LinearLayout$LayoutParams;

    const/4 p2, -0x1

    invoke-direct {p1, p2, v7}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    const/high16 p2, 0x41800000    # 16.0f

    invoke-static {p0, p2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    invoke-virtual {p1, p0, v5, p0, v5}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    invoke-virtual {v0, v1, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    return-object v0
.end method

.method private static choiceList(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
    .locals 9

    invoke-static {p0}, Lcom/magicloader/app/injected/OptionRows;->container(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    iget-object v1, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_0

    const/4 v1, 0x0

    invoke-static {p0, p1, v1}, Lcom/magicloader/app/injected/OptionRows;->header(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;)Landroid/widget/LinearLayout;

    move-result-object v1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_0
    new-instance v1, Landroid/widget/RadioGroup;

    invoke-direct {v1, p0}, Landroid/widget/RadioGroup;-><init>(Landroid/content/Context;)V

    const/high16 v2, 0x40800000    # 4.0f

    invoke-static {p0, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    const/4 v3, 0x0

    invoke-virtual {v1, v2, v3, v2, v3}, Landroid/widget/RadioGroup;->setPadding(IIII)V

    iget-object v2, p1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v2, v2

    new-array v4, v2, [I

    :goto_0
    if-ge v3, v2, :cond_1

    new-instance v5, Lcom/google/android/material/radiobutton/MaterialRadioButton;

    invoke-direct {v5, p0}, Lcom/google/android/material/radiobutton/MaterialRadioButton;-><init>(Landroid/content/Context;)V

    invoke-static {}, Landroid/view/View;->generateViewId()I

    move-result v6

    aput v6, v4, v3

    invoke-virtual {v5, v6}, Lcom/google/android/material/radiobutton/MaterialRadioButton;->setId(I)V

    iget-object v6, p1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    aget-object v6, v6, v3

    invoke-virtual {v5, v6}, Lcom/google/android/material/radiobutton/MaterialRadioButton;->setText(Ljava/lang/CharSequence;)V

    const/4 v6, 0x1

    invoke-virtual {v5, v6}, Lcom/google/android/material/radiobutton/MaterialRadioButton;->setSingleLine(Z)V

    sget-object v6, Landroid/text/TextUtils$TruncateAt;->END:Landroid/text/TextUtils$TruncateAt;

    invoke-virtual {v5, v6}, Lcom/google/android/material/radiobutton/MaterialRadioButton;->setEllipsize(Landroid/text/TextUtils$TruncateAt;)V

    new-instance v6, Landroid/widget/RadioGroup$LayoutParams;

    const/4 v7, -0x1

    const/4 v8, -0x2

    invoke-direct {v6, v7, v8}, Landroid/widget/RadioGroup$LayoutParams;-><init>(II)V

    invoke-virtual {v1, v5, v6}, Landroid/widget/RadioGroup;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_1
    iget p0, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    if-ltz p0, :cond_2

    if-ge p0, v2, :cond_2

    aget p0, v4, p0

    invoke-virtual {v1, p0}, Landroid/widget/RadioGroup;->check(I)V

    :cond_2
    new-instance p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;

    invoke-direct {p0, p1, v4, p2}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;-><init>(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;)V

    invoke-virtual {v1, p0}, Landroid/widget/RadioGroup;->setOnCheckedChangeListener(Landroid/widget/RadioGroup$OnCheckedChangeListener;)V

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    return-object v0
.end method

.method private static container(Landroid/content/Context;)Landroid/widget/LinearLayout;
    .locals 2

    new-instance v0, Landroid/widget/LinearLayout;

    invoke-direct {v0, p0}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v1, 0x1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/high16 v1, 0x40800000    # 4.0f

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    const/4 v1, 0x0

    invoke-virtual {v0, v1, p0, v1, p0}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    return-object v0
.end method

.method static create(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
    .locals 2

    sget-object v0, Lcom/magicloader/app/injected/OptionRows$2;->$SwitchMap$com$magicloader$app$injected$MenuOption$Kind:[I

    iget-object v1, p1, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-virtual {v1}, Lcom/magicloader/app/injected/MenuOption$Kind;->ordinal()I

    move-result v1

    aget v0, v0, v1

    const/4 v1, 0x1

    if-eq v0, v1, :cond_1

    const/4 v1, 0x2

    if-eq v0, v1, :cond_0

    invoke-static {p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->slider(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;

    move-result-object p0

    goto :goto_0

    :cond_0
    invoke-static {p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->choice(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;

    move-result-object p0

    goto :goto_0

    :cond_1
    invoke-static {p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->toggle(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;

    move-result-object p0

    :goto_0
    new-instance v0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;

    invoke-direct {v0, p2, p1}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;-><init>(Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/magicloader/app/injected/MenuOption;)V

    invoke-virtual {p0, v0}, Landroid/view/View;->setOnLongClickListener(Landroid/view/View$OnLongClickListener;)V

    return-object p0
.end method

.method private static header(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;)Landroid/widget/LinearLayout;
    .locals 4

    invoke-static {p0}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    const/high16 v1, 0x41800000    # 16.0f

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2, v1, v2}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    iget-object p1, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    sget v1, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {p0, p1, v1}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object p0

    new-instance p1, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v1, -0x2

    const/high16 v3, 0x3f800000    # 1.0f

    invoke-direct {p1, v2, v1, v3}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, p0, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    if-eqz p2, :cond_0

    invoke-virtual {v0, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_0
    return-object v0
.end method

.method private static indexOf([II)I
    .locals 3

    const/4 v0, 0x0

    move v1, v0

    :goto_0
    array-length v2, p0

    if-ge v1, v2, :cond_1

    aget v2, p0, v1

    if-ne v2, p1, :cond_0

    return v1

    :cond_0
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_1
    return v0
.end method

.method static synthetic lambda$choice$4(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;Lcom/google/android/material/button/MaterialButtonToggleGroup;IZ)V
    .locals 0

    if-nez p5, :cond_0

    return-void

    :cond_0
    invoke-static {p1, p4}, Lcom/magicloader/app/injected/OptionRows;->indexOf([II)I

    move-result p1

    int-to-float p1, p1

    iput p1, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-interface {p2, p0}, Lcom/magicloader/app/injected/OptionRows$Listener;->onChanged(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method static synthetic lambda$choiceList$5(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;Landroid/widget/RadioGroup;I)V
    .locals 0

    invoke-static {p1, p4}, Lcom/magicloader/app/injected/OptionRows;->indexOf([II)I

    move-result p1

    int-to-float p1, p1

    iput p1, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-interface {p2, p0}, Lcom/magicloader/app/injected/OptionRows$Listener;->onChanged(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method static synthetic lambda$create$0(Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/magicloader/app/injected/MenuOption;Landroid/view/View;)Z
    .locals 0

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/OptionRows$Listener;->onReset(Lcom/magicloader/app/injected/MenuOption;)V

    const/4 p0, 0x1

    return p0
.end method

.method static synthetic lambda$slider$1(Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/google/android/material/slider/Slider;FZ)V
    .locals 0

    if-nez p5, :cond_0

    return-void

    :cond_0
    invoke-static {p4}, Ljava/lang/Math;->round(F)I

    move-result p3

    invoke-virtual {p0, p3}, Lcom/magicloader/app/injected/MenuOption;->fromProgress(I)F

    move-result p3

    iput p3, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-virtual {p0}, Lcom/magicloader/app/injected/MenuOption;->formatted()Ljava/lang/String;

    move-result-object p3

    invoke-virtual {p1, p3}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    invoke-interface {p2, p0}, Lcom/magicloader/app/injected/OptionRows$Listener;->onChanged(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method static synthetic lambda$toggle$2(Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;Landroid/widget/CompoundButton;Z)V
    .locals 0

    if-eqz p3, :cond_0

    const/high16 p2, 0x3f800000    # 1.0f

    goto :goto_0

    :cond_0
    const/4 p2, 0x0

    :goto_0
    iput p2, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-interface {p1, p0}, Lcom/magicloader/app/injected/OptionRows$Listener;->onChanged(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method static synthetic lambda$toggle$3(Lcom/google/android/material/materialswitch/MaterialSwitch;Landroid/view/View;)V
    .locals 0

    invoke-virtual {p0}, Lcom/google/android/material/materialswitch/MaterialSwitch;->toggle()V

    return-void
.end method

.method private static listed(Lcom/magicloader/app/injected/MenuOption;)Z
    .locals 6

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v0, v0

    const/4 v1, 0x3

    const/4 v2, 0x1

    if-le v0, v1, :cond_0

    return v2

    :cond_0
    iget-object p0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v0, p0

    const/4 v1, 0x0

    move v3, v1

    :goto_0
    if-ge v3, v0, :cond_2

    aget-object v4, p0, v3

    invoke-virtual {v4}, Ljava/lang/String;->length()I

    move-result v4

    const/16 v5, 0xe

    if-le v4, v5, :cond_1

    return v2

    :cond_1
    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_2
    return v1
.end method

.method private static slider(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
    .locals 4

    invoke-virtual {p1}, Lcom/magicloader/app/injected/MenuOption;->formatted()Ljava/lang/String;

    move-result-object v0

    sget v1, Lcom/magicloader/app/injected/Theme;->LABEL_LARGE:I

    invoke-static {p0, v0, v1}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v0

    sget v1, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v1

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setTextColor(I)V

    const-string v1, "tnum"

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setFontFeatureSettings(Ljava/lang/String;)V

    const v1, 0x800005

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setGravity(I)V

    const/high16 v1, 0x42100000    # 36.0f

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setMinWidth(I)V

    invoke-virtual {p1}, Lcom/magicloader/app/injected/MenuOption;->steps()I

    move-result v1

    new-instance v2, Lcom/google/android/material/slider/Slider;

    invoke-direct {v2, p0}, Lcom/google/android/material/slider/Slider;-><init>(Landroid/content/Context;)V

    int-to-float v3, v1

    invoke-virtual {v2, v3}, Lcom/google/android/material/slider/Slider;->setValueTo(F)V

    const/high16 v3, 0x3f800000    # 1.0f

    invoke-virtual {v2, v3}, Lcom/google/android/material/slider/Slider;->setStepSize(F)V

    iget v3, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-virtual {p1, v3}, Lcom/magicloader/app/injected/MenuOption;->toProgress(F)I

    move-result v3

    invoke-static {v1, v3}, Ljava/lang/Math;->min(II)I

    move-result v1

    const/4 v3, 0x0

    invoke-static {v3, v1}, Ljava/lang/Math;->max(II)I

    move-result v1

    int-to-float v1, v1

    invoke-virtual {v2, v1}, Lcom/google/android/material/slider/Slider;->setValue(F)V

    invoke-virtual {v2, v3}, Lcom/google/android/material/slider/Slider;->setTickVisible(Z)V

    const/4 v1, 0x2

    invoke-virtual {v2, v1}, Lcom/google/android/material/slider/Slider;->setLabelBehavior(I)V

    iget-object v1, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    invoke-virtual {v2, v1}, Lcom/google/android/material/slider/Slider;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance v1, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;

    invoke-direct {v1, p1, v0, p2}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;-><init>(Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;Lcom/magicloader/app/injected/OptionRows$Listener;)V

    invoke-virtual {v2, v1}, Lcom/google/android/material/slider/Slider;->addOnChangeListener(Lcom/google/android/material/slider/BaseOnChangeListener;)V

    new-instance v1, Lcom/magicloader/app/injected/OptionRows$1;

    invoke-direct {v1, p2}, Lcom/magicloader/app/injected/OptionRows$1;-><init>(Lcom/magicloader/app/injected/OptionRows$Listener;)V

    invoke-virtual {v2, v1}, Lcom/google/android/material/slider/Slider;->addOnSliderTouchListener(Lcom/google/android/material/slider/BaseOnSliderTouchListener;)V

    invoke-static {p0}, Lcom/magicloader/app/injected/OptionRows;->container(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object p2

    invoke-virtual {p2}, Landroid/widget/LinearLayout;->getPaddingTop()I

    move-result v1

    invoke-virtual {p2, v3, v1, v3, v3}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    invoke-static {p0, p1, v0}, Lcom/magicloader/app/injected/OptionRows;->header(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;)Landroid/widget/LinearLayout;

    move-result-object p1

    invoke-virtual {p2, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance p1, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v0, -0x1

    const/4 v1, -0x2

    invoke-direct {p1, v0, v1}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    const/high16 v0, 0x40800000    # 4.0f

    invoke-static {p0, v0}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    neg-int v1, v1

    iput v1, p1, Landroid/widget/LinearLayout$LayoutParams;->topMargin:I

    invoke-static {p0, v0}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    neg-int p0, p0

    iput p0, p1, Landroid/widget/LinearLayout$LayoutParams;->bottomMargin:I

    invoke-virtual {p2, v2, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    return-object p2
.end method

.method private static toggle(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
    .locals 6

    invoke-static {p0}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    const/high16 v1, 0x41800000    # 16.0f

    invoke-static {p0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2, v1, v2}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->ripple(Landroid/view/View;)V

    iget-object v1, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    sget v3, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {p0, v1, v3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v1

    new-instance v3, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v4, -0x2

    const/high16 v5, 0x3f800000    # 1.0f

    invoke-direct {v3, v2, v4, v5}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, v1, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance v1, Lcom/google/android/material/materialswitch/MaterialSwitch;

    invoke-direct {v1, p0}, Lcom/google/android/material/materialswitch/MaterialSwitch;-><init>(Landroid/content/Context;)V

    iget p0, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    const/high16 v3, 0x3f000000    # 0.5f

    cmpl-float p0, p0, v3

    if-ltz p0, :cond_0

    const/4 v2, 0x1

    :cond_0
    invoke-virtual {v1, v2}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setChecked(Z)V

    iget-object p0, p1, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    invoke-virtual {v1, p0}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;

    invoke-direct {p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)V

    invoke-virtual {v1, p0}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setOnCheckedChangeListener(Landroid/widget/CompoundButton$OnCheckedChangeListener;)V

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda1;

    invoke-direct {p0, v1}, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda1;-><init>(Lcom/google/android/material/materialswitch/MaterialSwitch;)V

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    return-object v0
.end method
