.class final Lcom/magicloader/app/injected/MenuOption;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/MenuOption$Kind;
    }
.end annotation


# instance fields
.field final assignments:Ljava/lang/String;

.field final choices:[Ljava/lang/String;

.field final defaultValue:F

.field final group:Ljava/lang/String;

.field final id:Ljava/lang/String;

.field final kind:Lcom/magicloader/app/injected/MenuOption$Kind;

.field final label:Ljava/lang/String;

.field final max:F

.field final min:F

.field final section:Ljava/lang/String;

.field final step:F

.field value:F

.field final visibleIf:Ljava/lang/String;


# direct methods
.method private constructor <init>([Ljava/lang/String;)V
    .locals 5

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    aget-object v1, p1, v0

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    const/4 v1, 0x1

    aget-object v1, p1, v1

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    const/4 v1, 0x2

    aget-object v1, p1, v1

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    const/4 v1, 0x3

    aget-object v1, p1, v1

    invoke-static {v1}, Lcom/magicloader/app/injected/MenuOption;->kindOf(Ljava/lang/String;)Lcom/magicloader/app/injected/MenuOption$Kind;

    move-result-object v1

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    const/4 v2, 0x4

    aget-object v2, p1, v2

    invoke-static {v2}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v2

    iput v2, p0, Lcom/magicloader/app/injected/MenuOption;->min:F

    const/4 v2, 0x5

    aget-object v2, p1, v2

    invoke-static {v2}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v2

    iput v2, p0, Lcom/magicloader/app/injected/MenuOption;->max:F

    const/4 v2, 0x6

    aget-object v2, p1, v2

    invoke-static {v2}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v2

    iput v2, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    const/4 v2, 0x7

    aget-object v2, p1, v2

    invoke-static {v2}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v2

    iput v2, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    const/16 v2, 0x8

    aget-object v2, p1, v2

    invoke-static {v2}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v2

    iput v2, p0, Lcom/magicloader/app/injected/MenuOption;->defaultValue:F

    array-length v2, p1

    const-string v3, ""

    const/16 v4, 0x9

    if-le v2, v4, :cond_0

    aget-object v2, p1, v4

    goto :goto_0

    :cond_0
    move-object v2, v3

    :goto_0
    sget-object v4, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v1, v4, :cond_1

    move-object v4, v2

    goto :goto_1

    :cond_1
    move-object v4, v3

    :goto_1
    iput-object v4, p0, Lcom/magicloader/app/injected/MenuOption;->assignments:Ljava/lang/String;

    sget-object v4, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-eq v1, v4, :cond_2

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_2

    invoke-static {v2}, Lcom/magicloader/app/injected/MenuOption;->splitChoices(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v0

    goto :goto_2

    :cond_2
    new-array v0, v0, [Ljava/lang/String;

    :goto_2
    iput-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v0, p1

    const/16 v1, 0xa

    if-le v0, v1, :cond_3

    aget-object v0, p1, v1

    goto :goto_3

    :cond_3
    move-object v0, v3

    :goto_3
    iput-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->section:Ljava/lang/String;

    array-length v0, p1

    const/16 v1, 0xb

    if-le v0, v1, :cond_4

    aget-object v3, p1, v1

    :cond_4
    iput-object v3, p0, Lcom/magicloader/app/injected/MenuOption;->visibleIf:Ljava/lang/String;

    return-void
.end method

.method private static clock(F)Ljava/lang/String;
    .locals 2

    const/high16 v0, 0x42700000    # 60.0f

    mul-float/2addr p0, v0

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    rem-int/lit16 p0, p0, 0x5a0

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    div-int/lit8 v1, p0, 0x3c

    invoke-static {v1}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object v1

    rem-int/lit8 p0, p0, 0x3c

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    filled-new-array {v1, p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string v1, "%02d:%02d"

    invoke-static {v0, v1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static groups(Ljava/util/List;)Ljava/util/List;
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;)",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/magicloader/app/injected/MenuOption;

    iget-object v2, v1, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    invoke-interface {v0, v2}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v2

    if-nez v2, :cond_0

    iget-object v1, v1, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    :cond_1
    return-object v0
.end method

.method private static kindOf(Ljava/lang/String;)Lcom/magicloader/app/injected/MenuOption$Kind;
    .locals 2

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    invoke-virtual {p0}, Ljava/lang/String;->hashCode()I

    move-result v0

    const/4 v1, -0x1

    sparse-switch v0, :sswitch_data_0

    goto :goto_0

    :sswitch_0
    const-string v0, "toggle"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_0

    goto :goto_0

    :cond_0
    const/4 v1, 0x2

    goto :goto_0

    :sswitch_1
    const-string v0, "preset"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_1

    goto :goto_0

    :cond_1
    const/4 v1, 0x1

    goto :goto_0

    :sswitch_2
    const-string v0, "choice"

    invoke-virtual {p0, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p0

    if-nez p0, :cond_2

    goto :goto_0

    :cond_2
    const/4 v1, 0x0

    :goto_0
    packed-switch v1, :pswitch_data_0

    sget-object p0, Lcom/magicloader/app/injected/MenuOption$Kind;->SLIDER:Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object p0

    :pswitch_0
    sget-object p0, Lcom/magicloader/app/injected/MenuOption$Kind;->TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object p0

    :pswitch_1
    sget-object p0, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object p0

    :pswitch_2
    sget-object p0, Lcom/magicloader/app/injected/MenuOption$Kind;->CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

    return-object p0

    nop

    :sswitch_data_0
    .sparse-switch
        -0x5122a25f -> :sswitch_2
        -0x3a6b1d21 -> :sswitch_1
        -0x33c144ac -> :sswitch_0
    .end sparse-switch

    :pswitch_data_0
    .packed-switch 0x0
        :pswitch_2
        :pswitch_1
        :pswitch_0
    .end packed-switch
.end method

.method static parse(Ljava/lang/String;)Ljava/util/List;
    .locals 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            ")",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    if-nez p0, :cond_0

    goto :goto_2

    :cond_0
    const-string v1, "\n"

    invoke-virtual {p0, v1}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    array-length v1, p0

    const/4 v2, 0x0

    :goto_0
    if-ge v2, v1, :cond_2

    aget-object v3, p0, v2

    const-string v4, "\\|"

    const/4 v5, -0x1

    invoke-virtual {v3, v4, v5}, Ljava/lang/String;->split(Ljava/lang/String;I)[Ljava/lang/String;

    move-result-object v3

    array-length v4, v3

    const/16 v5, 0x9

    if-ge v4, v5, :cond_1

    goto :goto_1

    :cond_1
    :try_start_0
    new-instance v4, Lcom/magicloader/app/injected/MenuOption;

    invoke-direct {v4, v3}, Lcom/magicloader/app/injected/MenuOption;-><init>([Ljava/lang/String;)V

    invoke-interface {v0, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z
    :try_end_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    :goto_1
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    :cond_2
    :goto_2
    return-object v0
.end method

.method private static splitChoices(Ljava/lang/String;)[Ljava/lang/String;
    .locals 4

    const-string v0, "(?<!\\\\),"

    invoke-virtual {p0, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    const/4 v0, 0x0

    :goto_0
    array-length v1, p0

    if-ge v0, v1, :cond_0

    aget-object v1, p0, v0

    const-string v2, "\\,"

    const-string v3, ","

    invoke-virtual {v1, v2, v3}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object v1

    aput-object v1, p0, v0

    add-int/lit8 v0, v0, 0x1

    goto :goto_0

    :cond_0
    return-object p0
.end method


# virtual methods
.method formatted()Ljava/lang/String;
    .locals 8

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v0, v1, :cond_1

    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {v0}, Ljava/lang/Math;->round(F)I

    move-result v0

    if-ltz v0, :cond_0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v1, p0

    if-ge v0, v1, :cond_0

    aget-object p0, p0, v0

    return-object p0

    :cond_0
    invoke-static {v0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;

    const/high16 v2, 0x3f000000    # 0.5f

    if-ne v0, v1, :cond_3

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    cmpl-float p0, p0, v2

    if-ltz p0, :cond_2

    const-string p0, "On"

    return-object p0

    :cond_2
    const-string p0, "\u5173\u95ed"

    return-object p0

    :cond_3
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->SLIDER:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v0, v1, :cond_9

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v1, v0

    const/4 v3, 0x3

    const/4 v4, 0x2

    if-eq v1, v4, :cond_4

    array-length v1, v0

    if-ne v1, v3, :cond_9

    :cond_4
    const/4 v1, 0x1

    aget-object v0, v0, v1

    const-string v5, "%"

    invoke-virtual {v0, v5}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_9

    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget v6, p0, Lcom/magicloader/app/injected/MenuOption;->min:F

    iget v7, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    mul-float/2addr v7, v2

    add-float/2addr v6, v7

    cmpg-float v0, v0, v6

    if-gtz v0, :cond_5

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    const/4 v6, 0x0

    aget-object v0, v0, v6

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_5

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    aget-object p0, p0, v6

    return-object p0

    :cond_5
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v6, v0

    if-ne v6, v3, :cond_6

    iget v3, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget v6, p0, Lcom/magicloader/app/injected/MenuOption;->max:F

    iget v7, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    mul-float/2addr v7, v2

    sub-float/2addr v6, v7

    cmpl-float v2, v3, v6

    if-ltz v2, :cond_6

    aget-object p0, v0, v4

    return-object p0

    :cond_6
    aget-object v0, v0, v1

    const-string v1, "%t"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_7

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuOption;->clock(F)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, v1, p0}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_7
    const-string v1, "%p"

    invoke-virtual {v0, v1}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v2

    if-eqz v2, :cond_8

    new-instance v2, Ljava/lang/StringBuilder;

    invoke-direct {v2}, Ljava/lang/StringBuilder;-><init>()V

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    const/high16 v3, 0x42c80000    # 100.0f

    mul-float/2addr p0, v3

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    invoke-virtual {v2, p0}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p0

    invoke-virtual {p0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-virtual {v0, v1, p0}, Ljava/lang/String;->replace(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_8
    sget-object v1, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    invoke-static {v1, v0, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_9
    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    const/high16 v1, 0x3f800000    # 1.0f

    cmpl-float v1, v0, v1

    if-ltz v1, :cond_a

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    invoke-static {p0}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_a
    const v1, 0x3c23d70a    # 0.01f

    cmpl-float v0, v0, v1

    if-ltz v0, :cond_b

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Ljava/lang/Float;->valueOf(F)Ljava/lang/Float;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string v1, "%.2f"

    invoke-static {v0, v1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_b
    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p0}, Ljava/lang/Float;->valueOf(F)Ljava/lang/Float;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string v1, "%.3f"

    invoke-static {v0, v1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method fromProgress(I)F
    .locals 2

    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->max:F

    iget v1, p0, Lcom/magicloader/app/injected/MenuOption;->min:F

    int-to-float p1, p1

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    mul-float/2addr p1, p0

    add-float/2addr v1, p1

    invoke-static {v0, v1}, Ljava/lang/Math;->min(FF)F

    move-result p0

    return p0
.end method

.method steps()I
    .locals 2

    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->max:F

    iget v1, p0, Lcom/magicloader/app/injected/MenuOption;->min:F

    sub-float/2addr v0, v1

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    div-float/2addr v0, p0

    invoke-static {v0}, Ljava/lang/Math;->round(F)I

    move-result p0

    const/4 v0, 0x1

    invoke-static {v0, p0}, Ljava/lang/Math;->max(II)I

    move-result p0

    return p0
.end method

.method toProgress(F)I
    .locals 1

    iget v0, p0, Lcom/magicloader/app/injected/MenuOption;->min:F

    sub-float/2addr p1, v0

    iget p0, p0, Lcom/magicloader/app/injected/MenuOption;->step:F

    div-float/2addr p1, p0

    invoke-static {p1}, Ljava/lang/Math;->round(F)I

    move-result p0

    return p0
.end method
