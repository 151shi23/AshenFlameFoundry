.class final Lcom/magicloader/app/injected/MenuContent;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/MenuContent$Host;
    }
.end annotation


# static fields
.field private static final FOLDED:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private static final HEADER_HEIGHT_DP:I = 0x30

.field private static final TAG:Ljava/lang/String; = "MagicHost"


# instance fields
.field private final byId:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;"
        }
    .end annotation
.end field

.field private final context:Landroid/content/Context;

.field private group:Ljava/lang/String;

.field private final host:Lcom/magicloader/app/injected/MenuContent$Host;

.field private options:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;"
        }
    .end annotation
.end field

.field private final root:Landroid/widget/LinearLayout;

.field private final rows:Ljava/util/Map;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Map<",
            "Lcom/magicloader/app/injected/MenuOption;",
            "Landroid/view/View;",
            ">;"
        }
    .end annotation
.end field

.field private final store:Lcom/magicloader/app/injected/OptionStore;


# direct methods
.method public static synthetic $r8$lambda$VrxXeyGR7uNXlnsqIwj_u7s2ni4(Lcom/magicloader/app/injected/MenuContent;Ljava/lang/String;ZLandroid/view/View;)V
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/magicloader/app/injected/MenuContent;->lambda$sectionHeader$1(Ljava/lang/String;ZLandroid/view/View;)V

    return-void
.end method

.method public static synthetic $r8$lambda$bxkTzWUzVVuKDk1r0zfuXwVb6iw(Lcom/magicloader/app/injected/MenuContent;Lcom/magicloader/app/injected/MenuOption;Landroid/view/View;)V
    .locals 0

    invoke-direct {p0, p1, p2}, Lcom/magicloader/app/injected/MenuContent;->lambda$addPresets$0(Lcom/magicloader/app/injected/MenuOption;Landroid/view/View;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$fgetgroup(Lcom/magicloader/app/injected/MenuContent;)Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgethost(Lcom/magicloader/app/injected/MenuContent;)Lcom/magicloader/app/injected/MenuContent$Host;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$mrefreshVisibility(Lcom/magicloader/app/injected/MenuContent;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuContent;->refreshVisibility()V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 4

    new-instance v0, Ljava/util/HashSet;

    const/4 v1, 0x1

    new-array v1, v1, [Ljava/lang/String;

    const/4 v2, 0x0

    const-string v3, "\u56fe\u50cf/\u81ea\u52a8\u66dd\u5149\u8c03\u6574"

    aput-object v3, v1, v2

    invoke-static {v1}, Ljava/util/Arrays;->asList([Ljava/lang/Object;)Ljava/util/List;

    move-result-object v1

    invoke-direct {v0, v1}, Ljava/util/HashSet;-><init>(Ljava/util/Collection;)V

    sput-object v0, Lcom/magicloader/app/injected/MenuContent;->FOLDED:Ljava/util/Set;

    return-void
.end method

.method constructor <init>(Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/util/List;Lcom/magicloader/app/injected/MenuContent$Host;)V
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Lcom/magicloader/app/injected/OptionStore;",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;",
            "Lcom/magicloader/app/injected/MenuContent$Host;",
            ")V"
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    new-instance v0, Ljava/util/HashMap;

    invoke-direct {v0}, Ljava/util/HashMap;-><init>()V

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->rows:Ljava/util/Map;

    const-string v0, ""

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuContent;->store:Lcom/magicloader/app/injected/OptionStore;

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    iput-object p4, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    invoke-interface {p3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p2

    :goto_0
    invoke-interface {p2}, Ljava/util/Iterator;->hasNext()Z

    move-result p3

    if-eqz p3, :cond_0

    invoke-interface {p2}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p3

    check-cast p3, Lcom/magicloader/app/injected/MenuOption;

    iget-object p4, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    iget-object v0, p3, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    invoke-interface {p4, v0, p3}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_0

    :cond_0
    new-instance p2, Landroid/widget/LinearLayout;

    invoke-direct {p2, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    const/4 p0, 0x1

    invoke-virtual {p2, p0}, Landroid/widget/LinearLayout;->setOrientation(I)V

    return-void
.end method

.method private addPresets()V
    .locals 5

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    const/4 v1, 0x0

    :cond_0
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_3

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lcom/magicloader/app/injected/MenuOption;

    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    iget-object v4, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_0

    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v4, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-eq v3, v4, :cond_1

    goto :goto_0

    :cond_1
    if-nez v1, :cond_2

    new-instance v1, Lcom/google/android/material/chip/ChipGroup;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-direct {v1, v3}, Lcom/google/android/material/chip/ChipGroup;-><init>(Landroid/content/Context;)V

    const/4 v3, 0x1

    invoke-virtual {v1, v3}, Lcom/google/android/material/chip/ChipGroup;->setSingleLine(Z)V

    :cond_2
    new-instance v3, Lcom/google/android/material/chip/Chip;

    iget-object v4, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-direct {v3, v4}, Lcom/google/android/material/chip/Chip;-><init>(Landroid/content/Context;)V

    iget-object v4, v2, Lcom/magicloader/app/injected/MenuOption;->label:Ljava/lang/String;

    invoke-virtual {v3, v4}, Lcom/google/android/material/chip/Chip;->setText(Ljava/lang/CharSequence;)V

    new-instance v4, Lcom/magicloader/app/injected/MenuContent$$ExternalSyntheticLambda1;

    invoke-direct {v4, p0, v2}, Lcom/magicloader/app/injected/MenuContent$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/MenuContent;Lcom/magicloader/app/injected/MenuOption;)V

    invoke-virtual {v3, v4}, Lcom/google/android/material/chip/Chip;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    invoke-virtual {v1, v3}, Lcom/google/android/material/chip/ChipGroup;->addView(Landroid/view/View;)V

    goto :goto_0

    :cond_3
    if-nez v1, :cond_4

    return-void

    :cond_4
    new-instance v0, Landroid/widget/HorizontalScrollView;

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-direct {v0, v2}, Landroid/widget/HorizontalScrollView;-><init>(Landroid/content/Context;)V

    const/4 v2, 0x0

    invoke-virtual {v0, v2}, Landroid/widget/HorizontalScrollView;->setHorizontalScrollBarEnabled(Z)V

    invoke-virtual {v0, v2}, Landroid/widget/HorizontalScrollView;->setClipToPadding(Z)V

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    const/high16 v4, 0x41800000    # 16.0f

    invoke-static {v3, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v3

    invoke-virtual {v0, v3, v2, v3, v2}, Landroid/widget/HorizontalScrollView;->setPadding(IIII)V

    invoke-virtual {v0, v1}, Landroid/widget/HorizontalScrollView;->addView(Landroid/view/View;)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    invoke-virtual {p0, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    return-void
.end method

.method private addSection(Ljava/lang/String;Ljava/util/List;)V
    .locals 6
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;)V"
        }
    .end annotation

    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->store:Lcom/magicloader/app/injected/OptionStore;

    new-instance v1, Ljava/lang/StringBuilder;

    invoke-direct {v1}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    const-string v2, "/"

    invoke-virtual {v1, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v1

    invoke-virtual {v1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v1

    sget-object v3, Lcom/magicloader/app/injected/MenuContent;->FOLDED:Ljava/util/Set;

    new-instance v4, Ljava/lang/StringBuilder;

    invoke-direct {v4}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v5, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v4, v5}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v4

    invoke-virtual {v4, v2}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v2

    invoke-virtual {v2}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-interface {v3, v2}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result v2

    invoke-virtual {v0, v1, v2}, Lcom/magicloader/app/injected/OptionStore;->collapsed(Ljava/lang/String;Z)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    :goto_0
    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_1

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    invoke-direct {p0, p1, v0}, Lcom/magicloader/app/injected/MenuContent;->sectionHeader(Ljava/lang/String;Z)Landroid/view/View;

    move-result-object p1

    invoke-virtual {v1, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_1
    if-eqz v0, :cond_2

    goto :goto_2

    :cond_2
    invoke-interface {p2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_1
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result p2

    if-eqz p2, :cond_3

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object p2

    check-cast p2, Lcom/magicloader/app/injected/MenuOption;

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuContent;->rowListener()Lcom/magicloader/app/injected/OptionRows$Listener;

    move-result-object v1

    invoke-static {v0, p2, v1}, Lcom/magicloader/app/injected/OptionRows;->create(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->rows:Ljava/util/Map;

    invoke-interface {v1, p2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    iget-object p2, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    invoke-virtual {p2, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    goto :goto_1

    :cond_3
    :goto_2
    return-void
.end method

.method private applyPreset(Lcom/magicloader/app/injected/MenuOption;)V
    .locals 6

    iget-object p1, p1, Lcom/magicloader/app/injected/MenuOption;->assignments:Ljava/lang/String;

    const-string v0, ";"

    invoke-virtual {p1, v0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p1

    array-length v0, p1

    const/4 v1, 0x0

    move v2, v1

    :goto_0
    if-ge v2, v0, :cond_2

    aget-object v3, p1, v2

    const-string v4, "="

    invoke-virtual {v3, v4}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object v3

    array-length v4, v3

    const/4 v5, 0x2

    if-ne v4, v5, :cond_0

    iget-object v4, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    aget-object v5, v3, v1

    invoke-virtual {v5}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v4, v5}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lcom/magicloader/app/injected/MenuOption;

    goto :goto_1

    :cond_0
    const/4 v4, 0x0

    :goto_1
    if-nez v4, :cond_1

    goto :goto_2

    :cond_1
    const/4 v5, 0x1

    :try_start_0
    aget-object v3, v3, v5

    invoke-virtual {v3}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object v3

    invoke-static {v3}, Ljava/lang/Float;->parseFloat(Ljava/lang/String;)F

    move-result v3

    iput v3, v4, Lcom/magicloader/app/injected/MenuOption;->value:F
    :try_end_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    invoke-interface {v3, v4}, Lcom/magicloader/app/injected/MenuContent$Host;->apply(Lcom/magicloader/app/injected/MenuOption;)V

    :catch_0
    :goto_2
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    :cond_2
    iget-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    return-void
.end method

.method private synthetic lambda$addPresets$0(Lcom/magicloader/app/injected/MenuOption;Landroid/view/View;)V
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuContent;->applyPreset(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method private synthetic lambda$sectionHeader$1(Ljava/lang/String;ZLandroid/view/View;)V
    .locals 2

    iget-object p3, p0, Lcom/magicloader/app/injected/MenuContent;->store:Lcom/magicloader/app/injected/OptionStore;

    new-instance v0, Ljava/lang/StringBuilder;

    invoke-direct {v0}, Ljava/lang/StringBuilder;-><init>()V

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "/"

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    xor-int/lit8 p2, p2, 0x1

    invoke-virtual {p3, p1, p2}, Lcom/magicloader/app/injected/OptionStore;->setCollapsed(Ljava/lang/String;Z)V

    iget-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    return-void
.end method

.method private refreshVisibility()V
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->rows:Ljava/util/Map;

    invoke-interface {v0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/Map$Entry;

    invoke-interface {v1}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lcom/magicloader/app/injected/MenuOption;

    iget-object v2, v2, Lcom/magicloader/app/injected/MenuOption;->visibleIf:Ljava/lang/String;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    invoke-static {v2, v3}, Lcom/magicloader/app/injected/Conditions;->visible(Ljava/lang/String;Ljava/util/Map;)Z

    move-result v2

    invoke-interface {v1}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Landroid/view/View;

    if-eqz v2, :cond_0

    const/4 v2, 0x0

    goto :goto_1

    :cond_0
    const/16 v2, 0x8

    :goto_1
    invoke-virtual {v1, v2}, Landroid/view/View;->setVisibility(I)V

    goto :goto_0

    :cond_1
    return-void
.end method

.method private rowListener()Lcom/magicloader/app/injected/OptionRows$Listener;
    .locals 1

    new-instance v0, Lcom/magicloader/app/injected/MenuContent$1;

    invoke-direct {v0, p0}, Lcom/magicloader/app/injected/MenuContent$1;-><init>(Lcom/magicloader/app/injected/MenuContent;)V

    return-object v0
.end method

.method private sectionHeader(Ljava/lang/String;Z)Landroid/view/View;
    .locals 6

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    const/high16 v2, 0x42400000    # 48.0f

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setMinimumHeight(I)V

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    const/high16 v2, 0x41800000    # 16.0f

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    const/4 v2, 0x0

    invoke-virtual {v0, v1, v2, v1, v2}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->ripple(Landroid/view/View;)V

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    sget v3, Lcom/magicloader/app/injected/Theme;->TITLE_SMALL:I

    invoke-static {v1, p1, v3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v1

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    sget v4, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    invoke-static {v3, v4}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v3

    invoke-virtual {v1, v3}, Landroid/widget/TextView;->setTextColor(I)V

    new-instance v3, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v4, -0x2

    const/high16 v5, 0x3f800000    # 1.0f

    invoke-direct {v3, v2, v4, v5}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, v1, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance v1, Landroid/widget/ImageView;

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->context:Landroid/content/Context;

    invoke-direct {v1, v2}, Landroid/widget/ImageView;-><init>(Landroid/content/Context;)V

    if-eqz p2, :cond_0

    sget v2, Lcom/magicloader/app/R$drawable;->ic_expand_more:I

    goto :goto_0

    :cond_0
    sget v2, Lcom/magicloader/app/R$drawable;->ic_expand_less:I

    :goto_0
    invoke-virtual {v1, v2}, Landroid/widget/ImageView;->setImageResource(I)V

    const/4 v2, 0x2

    invoke-virtual {v1, v2}, Landroid/widget/ImageView;->setImportantForAccessibility(I)V

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    if-eqz p2, :cond_1

    const-string v1, "\u5df2\u6298\u53e0"

    goto :goto_1

    :cond_1
    const-string v1, "\u5df2\u5c55\u5f00"

    :goto_1
    invoke-static {v0, v1}, Landroidx/core/view/ViewCompat;->setStateDescription(Landroid/view/View;Ljava/lang/CharSequence;)V

    new-instance v1, Lcom/magicloader/app/injected/MenuContent$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0, p1, p2}, Lcom/magicloader/app/injected/MenuContent$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/MenuContent;Ljava/lang/String;Z)V

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    return-object v0
.end method

.method private sections()Ljava/util/Map;
    .locals 5
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/Map<",
            "Ljava/lang/String;",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;>;"
        }
    .end annotation

    new-instance v0, Ljava/util/LinkedHashMap;

    invoke-direct {v0}, Ljava/util/LinkedHashMap;-><init>()V

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_0
    :goto_0
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v2

    if-eqz v2, :cond_3

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Lcom/magicloader/app/injected/MenuOption;

    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    iget-object v4, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_0

    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v4, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v3, v4, :cond_1

    goto :goto_0

    :cond_1
    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->section:Ljava/lang/String;

    invoke-interface {v0, v3}, Ljava/util/Map;->containsKey(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_2

    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->section:Ljava/lang/String;

    new-instance v4, Ljava/util/ArrayList;

    invoke-direct {v4}, Ljava/util/ArrayList;-><init>()V

    invoke-interface {v0, v3, v4}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    :cond_2
    iget-object v3, v2, Lcom/magicloader/app/injected/MenuOption;->section:Ljava/lang/String;

    invoke-interface {v0, v3}, Ljava/util/Map;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Ljava/util/List;

    invoke-interface {v3, v2}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_0

    :cond_3
    return-object v0
.end method


# virtual methods
.method resetAll()V
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_1

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/magicloader/app/injected/MenuOption;

    iget-object v2, v1, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v3, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v2, v3, :cond_0

    goto :goto_0

    :cond_0
    iget v2, v1, Lcom/magicloader/app/injected/MenuOption;->defaultValue:F

    iput v2, v1, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    invoke-interface {v2, v1}, Lcom/magicloader/app/injected/MenuContent$Host;->apply(Lcom/magicloader/app/injected/MenuOption;)V

    goto :goto_0

    :cond_1
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v0}, Lcom/magicloader/app/injected/OptionStore;->forgetAllOptions()V

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {p0, v0}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    return-void
.end method

.method resetGroup()V
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_0
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_2

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/magicloader/app/injected/MenuOption;

    iget-object v2, v1, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {v2, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_0

    iget-object v2, v1, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v3, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-ne v2, v3, :cond_1

    goto :goto_0

    :cond_1
    iget v2, v1, Lcom/magicloader/app/injected/MenuOption;->defaultValue:F

    iput v2, v1, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    invoke-interface {v2, v1}, Lcom/magicloader/app/injected/MenuContent$Host;->apply(Lcom/magicloader/app/injected/MenuOption;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuContent;->host:Lcom/magicloader/app/injected/MenuContent$Host;

    invoke-interface {v2, v1}, Lcom/magicloader/app/injected/MenuContent$Host;->forget(Lcom/magicloader/app/injected/MenuOption;)V

    goto :goto_0

    :cond_2
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    invoke-virtual {p0, v0}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    return-void
.end method

.method setOptions(Ljava/util/List;)V
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;)V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    iget-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    invoke-interface {p1}, Ljava/util/Map;->clear()V

    iget-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->options:Ljava/util/List;

    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_0

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/magicloader/app/injected/MenuOption;

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuContent;->byId:Ljava/util/Map;

    iget-object v2, v0, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    invoke-interface {v1, v2, v0}, Ljava/util/Map;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    goto :goto_0

    :cond_0
    return-void
.end method

.method show(Ljava/lang/String;)V
    .locals 3

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuContent;->group:Ljava/lang/String;

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v0}, Landroid/widget/LinearLayout;->removeAllViews()V

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent;->rows:Ljava/util/Map;

    invoke-interface {v0}, Ljava/util/Map;->clear()V

    :try_start_0
    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuContent;->addPresets()V

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuContent;->sections()Ljava/util/Map;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v0

    invoke-interface {v0}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    if-eqz v1, :cond_0

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/Map$Entry;

    invoke-interface {v1}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v2

    check-cast v2, Ljava/lang/String;

    invoke-interface {v1}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Ljava/util/List;

    invoke-direct {p0, v2, v1}, Lcom/magicloader/app/injected/MenuContent;->addSection(Ljava/lang/String;Ljava/util/List;)V
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    :catch_0
    move-exception v0

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "\u83dc\u5355\u7684 "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v1, " \u6807\u7b7e\u65e0\u6cd5\u6784\u5efa"

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    const-string v1, "MagicHost"

    invoke-static {v1, p1, v0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :cond_0
    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuContent;->refreshVisibility()V

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent;->root:Landroid/widget/LinearLayout;

    return-object p0
.end method
