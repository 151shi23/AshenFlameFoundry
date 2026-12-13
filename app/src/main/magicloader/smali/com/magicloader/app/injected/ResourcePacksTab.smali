.class final Lcom/magicloader/app/injected/ResourcePacksTab;
.super Ljava/lang/Object;


# static fields
.field private static final ROW_HEIGHT_DP:I = 0x38

.field static final TAB:Ljava/lang/String; = "\u8d44\u6e90\u5305"

.field private static final TAG:Ljava/lang/String; = "MagicHost"


# instance fields
.field private changed:Z

.field private final context:Landroid/content/Context;

.field private final packs:Lcom/magicloader/app/pack/ResourcePacks;

.field private final root:Landroid/widget/LinearLayout;


# direct methods
.method public static synthetic $r8$lambda$InsaCGguuoF3AgrInL39BqGAro0(Lcom/magicloader/app/injected/ResourcePacksTab;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/ResourcePacksTab;->show()V

    return-void
.end method

.method public static synthetic $r8$lambda$JgirkdxvtF4qJktiVMtjynmPQRc(Lcom/magicloader/app/injected/ResourcePacksTab;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/ResourcePacksTab;->restart()V

    return-void
.end method

.method public static synthetic $r8$lambda$oTV-Uk4bTP4kXVPnGhg5fn288YM(Lcom/magicloader/app/injected/ResourcePacksTab;Lcom/magicloader/app/pack/GamePack;Landroid/widget/CompoundButton;Z)V
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/magicloader/app/injected/ResourcePacksTab;->lambda$row$0(Lcom/magicloader/app/pack/GamePack;Landroid/widget/CompoundButton;Z)V

    return-void
.end method

.method constructor <init>(Landroid/content/Context;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->changed:Z

    iput-object p1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    new-instance v0, Lcom/magicloader/app/pack/ResourcePacks;

    invoke-direct {v0, p1}, Lcom/magicloader/app/pack/ResourcePacks;-><init>(Landroid/content/Context;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->packs:Lcom/magicloader/app/pack/ResourcePacks;

    new-instance v0, Landroid/widget/LinearLayout;

    invoke-direct {v0, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    const/4 p0, 0x1

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->setOrientation(I)V

    return-void
.end method

.method private synthetic lambda$row$0(Lcom/magicloader/app/pack/GamePack;Landroid/widget/CompoundButton;Z)V
    .locals 0

    :try_start_0
    iget-object p2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->packs:Lcom/magicloader/app/pack/ResourcePacks;

    invoke-virtual {p2, p1, p3}, Lcom/magicloader/app/pack/ResourcePacks;->setOn(Lcom/magicloader/app/pack/GamePack;Z)V

    const/4 p1, 0x1

    iput-boolean p1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->changed:Z
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    :catch_0
    move-exception p1

    const-string p2, "MagicHost"

    const-string p3, "\u65e0\u6cd5\u5199\u5165\u8d44\u6e90\u5305\u5217\u8868"

    invoke-static {p2, p3, p1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    :goto_0
    iget-object p1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    new-instance p2, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda3;

    invoke-direct {p2, p0}, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda3;-><init>(Lcom/magicloader/app/injected/ResourcePacksTab;)V

    invoke-virtual {p1, p2}, Landroid/widget/LinearLayout;->post(Ljava/lang/Runnable;)Z

    return-void
.end method

.method static synthetic lambda$row$1(Lcom/google/android/material/materialswitch/MaterialSwitch;Landroid/view/View;)V
    .locals 0

    invoke-virtual {p0}, Lcom/google/android/material/materialswitch/MaterialSwitch;->toggle()V

    return-void
.end method

.method private restart()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-static {p0}, Lcom/magicloader/app/injected/GameRestart;->restart(Landroid/content/Context;)V

    return-void
.end method

.method private restartBar(I)Landroid/view/View;
    .locals 5

    iget-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    const/high16 v2, 0x41000000    # 8.0f

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    iget-object v3, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-static {v3, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v3

    iget-object v4, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-static {v4, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    invoke-virtual {v0, p1, v1, v3, v2}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    iget-object p1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    const-string v1, "\u91cd\u542f\u540e\u751f\u6548"

    sget v2, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {p1, v1, v2}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object p1

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    sget v2, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v1

    invoke-virtual {p1, v1}, Landroid/widget/TextView;->setTextColor(I)V

    new-instance v1, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v2, -0x2

    const/high16 v3, 0x3f800000    # 1.0f

    const/4 v4, 0x0

    invoke-direct {v1, v4, v2, v3}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, p1, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget-object p1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    new-instance v1, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0}, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/ResourcePacksTab;)V

    const-string p0, "\u7acb\u5373\u91cd\u542f"

    invoke-static {p1, p0, v1}, Lcom/magicloader/app/injected/Theme;->textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p0

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    return-object v0
.end method

.method private row(Lcom/magicloader/app/pack/GamePack;ZI)Landroid/view/View;
    .locals 5

    iget-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    const/high16 v2, 0x42600000    # 56.0f

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setMinimumHeight(I)V

    const/4 v1, 0x0

    invoke-virtual {v0, p3, v1, p3, v1}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    invoke-static {v0}, Lcom/magicloader/app/injected/Theme;->ripple(Landroid/view/View;)V

    new-instance p3, Landroid/widget/LinearLayout;

    iget-object v2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-direct {p3, v2}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v2, 0x1

    invoke-virtual {p3, v2}, Landroid/widget/LinearLayout;->setOrientation(I)V

    iget-object v2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-virtual {p1}, Lcom/magicloader/app/pack/GamePack;->getName()Ljava/lang/String;

    move-result-object v3

    sget v4, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {v2, v3, v4}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v2

    invoke-virtual {p3, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    new-instance v3, Ljava/lang/StringBuilder;

    const-string v4, "v"

    invoke-direct {v3, v4}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p1}, Lcom/magicloader/app/pack/GamePack;->getVersionText()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v3, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v3

    invoke-virtual {v3}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v3

    sget v4, Lcom/magicloader/app/injected/Theme;->BODY_SMALL:I

    invoke-static {v2, v3, v4}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v2

    iget-object v3, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    sget v4, Lcom/magicloader/app/injected/Theme;->ON_SURFACE_VARIANT:I

    invoke-static {v3, v4}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v3

    invoke-virtual {v2, v3}, Landroid/widget/TextView;->setTextColor(I)V

    invoke-virtual {p3, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance v2, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v3, -0x2

    const/high16 v4, 0x3f800000    # 1.0f

    invoke-direct {v2, v1, v3, v4}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v0, p3, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance p3, Lcom/google/android/material/materialswitch/MaterialSwitch;

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    invoke-direct {p3, v1}, Lcom/google/android/material/materialswitch/MaterialSwitch;-><init>(Landroid/content/Context;)V

    invoke-virtual {p3, p2}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setChecked(Z)V

    invoke-virtual {p1}, Lcom/magicloader/app/pack/GamePack;->getName()Ljava/lang/String;

    move-result-object p2

    invoke-virtual {p3, p2}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance p2, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda1;

    invoke-direct {p2, p0, p1}, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/ResourcePacksTab;Lcom/magicloader/app/pack/GamePack;)V

    invoke-virtual {p3, p2}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setOnCheckedChangeListener(Landroid/widget/CompoundButton$OnCheckedChangeListener;)V

    invoke-virtual {v0, p3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance p0, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda2;

    invoke-direct {p0, p3}, Lcom/magicloader/app/injected/ResourcePacksTab$$ExternalSyntheticLambda2;-><init>(Lcom/google/android/material/materialswitch/MaterialSwitch;)V

    invoke-virtual {v0, p0}, Landroid/widget/LinearLayout;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    return-object v0
.end method

.method private show()V
    .locals 9

    iget-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v0}, Landroid/widget/LinearLayout;->removeAllViews()V

    iget-object v0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    const/high16 v1, 0x41800000    # 16.0f

    invoke-static {v0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v0

    iget-boolean v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->changed:Z

    if-eqz v1, :cond_0

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    invoke-direct {p0, v0}, Lcom/magicloader/app/injected/ResourcePacksTab;->restartBar(I)Landroid/view/View;

    move-result-object v2

    invoke-virtual {v1, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_0
    :try_start_0
    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->packs:Lcom/magicloader/app/pack/ResourcePacks;

    sget-object v2, Lcom/magicloader/app/pack/GamePackKind;->RESOURCE:Lcom/magicloader/app/pack/GamePackKind;

    const/4 v3, 0x0

    invoke-virtual {v1, v2, v3}, Lcom/magicloader/app/pack/ResourcePacks;->installed(Lcom/magicloader/app/pack/GamePackKind;Z)Ljava/util/List;

    move-result-object v1

    iget-object v2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->packs:Lcom/magicloader/app/pack/ResourcePacks;

    invoke-virtual {v2}, Lcom/magicloader/app/pack/ResourcePacks;->globalOrder()Ljava/util/List;

    move-result-object v2
    :try_end_0
    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0

    goto :goto_0

    :catch_0
    move-exception v1

    const-string v2, "MagicHost"

    const-string v3, "\u65e0\u6cd5\u8bfb\u53d6\u8d44\u6e90\u5305"

    invoke-static {v2, v3, v1}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    new-instance v1, Ljava/util/ArrayList;

    invoke-direct {v1}, Ljava/util/ArrayList;-><init>()V

    new-instance v2, Ljava/util/ArrayList;

    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V

    :goto_0
    invoke-interface {v1}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_1

    iget-object v1, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    const-string v2, "\u65e0\u8d44\u6e90\u5305"

    sget v3, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {v1, v2, v3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v1

    iget-object v2, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->context:Landroid/content/Context;

    sget v3, Lcom/magicloader/app/injected/Theme;->ON_SURFACE_VARIANT:I

    invoke-static {v2, v3}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v2

    invoke-virtual {v1, v2}, Landroid/widget/TextView;->setTextColor(I)V

    invoke-virtual {v1, v0, v0, v0, v0}, Landroid/widget/TextView;->setPadding(IIII)V

    iget-object p0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {p0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    return-void

    :cond_1
    new-instance v3, Ljava/util/ArrayList;

    invoke-direct {v3}, Ljava/util/ArrayList;-><init>()V

    invoke-interface {v2}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v4

    :cond_2
    invoke-interface {v4}, Ljava/util/Iterator;->hasNext()Z

    move-result v5

    if-eqz v5, :cond_4

    invoke-interface {v4}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v5

    check-cast v5, Ljava/lang/String;

    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v6

    :cond_3
    :goto_1
    invoke-interface {v6}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_2

    invoke-interface {v6}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Lcom/magicloader/app/pack/GamePack;

    invoke-virtual {v7}, Lcom/magicloader/app/pack/GamePack;->getUuid()Ljava/lang/String;

    move-result-object v8

    invoke-virtual {v8, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v8

    if-eqz v8, :cond_3

    invoke-interface {v3, v7}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_1

    :cond_4
    invoke-interface {v1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :cond_5
    :goto_2
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v4

    if-eqz v4, :cond_6

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v4

    check-cast v4, Lcom/magicloader/app/pack/GamePack;

    invoke-virtual {v4}, Lcom/magicloader/app/pack/GamePack;->getUuid()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v2, v5}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_5

    invoke-interface {v3, v4}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    goto :goto_2

    :cond_6
    invoke-interface {v3}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v1

    :goto_3
    invoke-interface {v1}, Ljava/util/Iterator;->hasNext()Z

    move-result v3

    if-eqz v3, :cond_7

    invoke-interface {v1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v3

    check-cast v3, Lcom/magicloader/app/pack/GamePack;

    iget-object v4, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v3}, Lcom/magicloader/app/pack/GamePack;->getUuid()Ljava/lang/String;

    move-result-object v5

    invoke-interface {v2, v5}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v5

    invoke-direct {p0, v3, v5, v0}, Lcom/magicloader/app/injected/ResourcePacksTab;->row(Lcom/magicloader/app/pack/GamePack;ZI)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v4, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    goto :goto_3

    :cond_7
    return-void
.end method


# virtual methods
.method view()Landroid/view/View;
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/ResourcePacksTab;->show()V

    iget-object p0, p0, Lcom/magicloader/app/injected/ResourcePacksTab;->root:Landroid/widget/LinearLayout;

    return-object p0
.end method
