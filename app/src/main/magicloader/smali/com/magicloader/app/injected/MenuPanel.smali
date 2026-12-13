.class final Lcom/magicloader/app/injected/MenuPanel;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/MenuPanel$Actions;
    }
.end annotation


# static fields
.field private static final GLASS_EDGE:I = 0x33ffffff

.field private static final GLASS_EDGE_DP:I = 0x1

.field private static final GLASS_TINT:F = 0.6f

.field private static final MARGIN_DP:I = 0x8

.field private static final PEEK_ALPHA:F = 0.25f

.field private static final PERFORMANCE:Ljava/lang/String; = "\u6027\u80fd"

.field private static final WIDTH_DP:I = 0x140


# instance fields
.field private final activity:Landroid/app/Activity;

.field private final content:Lcom/magicloader/app/injected/MenuContent;

.field private final context:Landroid/content/Context;

.field private glassShown:Z

.field private final header:Lcom/magicloader/app/injected/MenuHeader;

.field private options:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;"
        }
    .end annotation
.end field

.field private packStatus:Ljava/lang/String;

.field private peeking:Z

.field private final rayTracing:Lcom/magicloader/app/injected/RayTracingTab;

.field private final renderDistance:Lcom/magicloader/app/injected/RenderDistanceSection;

.field private final resetBar:Lcom/magicloader/app/injected/ResetBar;

.field private final resetButton:Lcom/google/android/material/button/MaterialButton;

.field private final resourcePacks:Lcom/magicloader/app/injected/ResourcePacksTab;

.field private final root:Lcom/google/android/material/card/MaterialCardView;

.field private final scroll:Landroid/widget/ScrollView;

.field private selected:Ljava/lang/String;

.field private final store:Lcom/magicloader/app/injected/OptionStore;

.field private final tabs:Lcom/magicloader/app/injected/MenuTabs;

.field private final where:[I


# direct methods
.method public static synthetic $r8$lambda$BtNagDQM3lGDMwj6keErMgk6Ax0(Lcom/magicloader/app/injected/MenuPanel;Landroid/widget/CompoundButton;Z)V
    .locals 0

    invoke-direct {p0, p1, p2}, Lcom/magicloader/app/injected/MenuPanel;->lambda$rendererSwitch$2(Landroid/widget/CompoundButton;Z)V

    return-void
.end method

.method public static synthetic $r8$lambda$M7hoOpVMeXzg5OLohfkpghlis0M(Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/LiveStats;)V
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->lambda$listenTo$1(Lcom/magicloader/app/injected/LiveStats;)V

    return-void
.end method

.method public static synthetic $r8$lambda$NlN2T5JrIAwV3sv0wbVT-B0QAiA(Lcom/magicloader/app/injected/MenuPanel;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->select(Ljava/lang/String;)V

    return-void
.end method

.method public static synthetic $r8$lambda$Q1OEuxy2nLjIqY8GP2lgQAx6vdM(Lcom/magicloader/app/injected/MenuPanel;Ljava/lang/String;)Z
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->usePack(Ljava/lang/String;)Z

    move-result p0

    return p0
.end method

.method public static synthetic $r8$lambda$pRjq1H8XdA-Vmg-AmWyfqs8gmUA(Lcom/magicloader/app/injected/MenuPanel;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuPanel;->syncGlass()V

    return-void
.end method

.method static bridge synthetic -$$Nest$fgetresetBar(Lcom/magicloader/app/injected/MenuPanel;)Lcom/magicloader/app/injected/ResetBar;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->resetBar:Lcom/magicloader/app/injected/ResetBar;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetroot(Lcom/magicloader/app/injected/MenuPanel;)Lcom/google/android/material/card/MaterialCardView;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fputpeeking(Lcom/magicloader/app/injected/MenuPanel;Z)V
    .locals 0

    iput-boolean p1, p0, Lcom/magicloader/app/injected/MenuPanel;->peeking:Z

    return-void
.end method

.method static bridge synthetic -$$Nest$msyncGlass(Lcom/magicloader/app/injected/MenuPanel;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuPanel;->syncGlass()V

    return-void
.end method

.method constructor <init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/util/List;Lcom/magicloader/app/injected/MenuPanel$Actions;)V
    .locals 7
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/app/Activity;",
            "Landroid/content/Context;",
            "Lcom/magicloader/app/injected/OptionStore;",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;",
            "Lcom/magicloader/app/injected/MenuPanel$Actions;",
            ")V"
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/magicloader/app/injected/MenuPanel;->peeking:Z

    iput-boolean v0, p0, Lcom/magicloader/app/injected/MenuPanel;->glassShown:Z

    const/4 v1, 0x2

    new-array v1, v1, [I

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->where:[I

    const-string v1, ""

    iput-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->selected:Ljava/lang/String;

    iput-object p4, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->packStatus()Ljava/lang/String;

    move-result-object v2

    iput-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->packStatus:Ljava/lang/String;

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel;->activity:Landroid/app/Activity;

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    new-instance v2, Lcom/google/android/material/card/MaterialCardView;

    const/4 v3, 0x0

    sget v4, Lcom/magicloader/app/injected/Theme;->ELEVATED_CARD:I

    invoke-direct {v2, p2, v3, v4}, Lcom/google/android/material/card/MaterialCardView;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    iput-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    const/4 v3, 0x0

    invoke-virtual {v2, v3}, Lcom/google/android/material/card/MaterialCardView;->setCardElevation(F)V

    const/high16 v3, 0x3f800000    # 1.0f

    invoke-static {p2, v3}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v4

    invoke-virtual {v2, v4}, Lcom/google/android/material/card/MaterialCardView;->setStrokeWidth(I)V

    const v4, 0x33ffffff

    invoke-virtual {v2, v4}, Lcom/google/android/material/card/MaterialCardView;->setStrokeColor(I)V

    const v4, 0x3f19999a    # 0.6f

    invoke-direct {p0, v4}, Lcom/magicloader/app/injected/MenuPanel;->glassTint(F)I

    move-result v4

    invoke-virtual {v2, v4}, Lcom/google/android/material/card/MaterialCardView;->setCardBackgroundColor(I)V

    invoke-virtual {v2}, Lcom/google/android/material/card/MaterialCardView;->getViewTreeObserver()Landroid/view/ViewTreeObserver;

    move-result-object v4

    new-instance v5, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda2;

    invoke-direct {v5, p0}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda2;-><init>(Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-virtual {v4, v5}, Landroid/view/ViewTreeObserver;->addOnGlobalLayoutListener(Landroid/view/ViewTreeObserver$OnGlobalLayoutListener;)V

    new-instance v4, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda3;

    invoke-direct {v4}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda3;-><init>()V

    invoke-virtual {v2, v4}, Lcom/google/android/material/card/MaterialCardView;->setOnTouchListener(Landroid/view/View$OnTouchListener;)V

    new-instance v4, Landroid/widget/LinearLayout;

    invoke-direct {v4, p2}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v5, 0x1

    invoke-virtual {v4, v5}, Landroid/widget/LinearLayout;->setOrientation(I)V

    invoke-virtual {v2, v4}, Lcom/google/android/material/card/MaterialCardView;->addView(Landroid/view/View;)V

    invoke-static {p4}, Lcom/magicloader/app/injected/MenuOption;->groups(Ljava/util/List;)Ljava/util/List;

    move-result-object v2

    invoke-static {v2}, Lcom/magicloader/app/injected/MenuPanel;->withResourcePacks(Ljava/util/List;)Ljava/util/List;

    move-result-object v2

    new-instance v5, Lcom/magicloader/app/injected/ResourcePacksTab;

    invoke-direct {v5, p2}, Lcom/magicloader/app/injected/ResourcePacksTab;-><init>(Landroid/content/Context;)V

    iput-object v5, p0, Lcom/magicloader/app/injected/MenuPanel;->resourcePacks:Lcom/magicloader/app/injected/ResourcePacksTab;

    new-instance v5, Lcom/magicloader/app/injected/RenderDistanceSection;

    invoke-direct {v5, p1, p2}, Lcom/magicloader/app/injected/RenderDistanceSection;-><init>(Landroid/app/Activity;Landroid/content/Context;)V

    iput-object v5, p0, Lcom/magicloader/app/injected/MenuPanel;->renderDistance:Lcom/magicloader/app/injected/RenderDistanceSection;

    new-instance p1, Lcom/magicloader/app/injected/RayTracingTab;

    new-instance v5, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda4;

    invoke-direct {v5, p0}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda4;-><init>(Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-direct {p1, p2, v5}, Lcom/magicloader/app/injected/RayTracingTab;-><init>(Landroid/content/Context;Lcom/magicloader/app/injected/RayTracingTab$Host;)V

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel;->rayTracing:Lcom/magicloader/app/injected/RayTracingTab;

    new-instance p1, Lcom/magicloader/app/injected/MenuContent;

    new-instance v5, Lcom/magicloader/app/injected/MenuPanel$1;

    invoke-direct {v5, p0, p3}, Lcom/magicloader/app/injected/MenuPanel$1;-><init>(Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/OptionStore;)V

    invoke-direct {p1, p2, p3, p4, v5}, Lcom/magicloader/app/injected/MenuContent;-><init>(Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/util/List;Lcom/magicloader/app/injected/MenuContent$Host;)V

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    new-instance p3, Lcom/magicloader/app/injected/ResetBar;

    invoke-static {p1}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance p4, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda5;

    invoke-direct {p4, p1}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda5;-><init>(Lcom/magicloader/app/injected/MenuContent;)V

    invoke-direct {p3, p2, p4}, Lcom/magicloader/app/injected/ResetBar;-><init>(Landroid/content/Context;Ljava/lang/Runnable;)V

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuPanel;->resetBar:Lcom/magicloader/app/injected/ResetBar;

    new-instance p4, Lcom/magicloader/app/injected/MenuHeader;

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuPanel;->rendererSwitch()Landroid/view/View;

    move-result-object v5

    new-instance v6, Lcom/magicloader/app/injected/MenuPanel$2;

    invoke-direct {v6, p0, p5}, Lcom/magicloader/app/injected/MenuPanel$2;-><init>(Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/MenuPanel$Actions;)V

    invoke-direct {p4, p2, v5, v6}, Lcom/magicloader/app/injected/MenuHeader;-><init>(Landroid/content/Context;Landroid/view/View;Lcom/magicloader/app/injected/MenuHeader$Actions;)V

    iput-object p4, p0, Lcom/magicloader/app/injected/MenuPanel;->header:Lcom/magicloader/app/injected/MenuHeader;

    invoke-virtual {p4}, Lcom/magicloader/app/injected/MenuHeader;->view()Landroid/view/View;

    move-result-object p4

    invoke-virtual {v4, p4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    invoke-static {p2, v0}, Lcom/magicloader/app/injected/Theme;->stacked(Landroid/content/Context;I)Landroid/widget/LinearLayout$LayoutParams;

    move-result-object p4

    const/high16 p5, 0x41000000    # 8.0f

    invoke-static {p2, p5}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p5

    invoke-virtual {p4, p5, v0, p5, p5}, Landroid/widget/LinearLayout$LayoutParams;->setMargins(IIII)V

    invoke-virtual {p3}, Lcom/magicloader/app/injected/ResetBar;->view()Landroid/view/View;

    move-result-object p3

    invoke-virtual {v4, p3, p4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance p3, Lcom/magicloader/app/injected/MenuTabs;

    new-instance p4, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda6;

    invoke-direct {p4, p0}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda6;-><init>(Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-direct {p3, p2, v2, p4}, Lcom/magicloader/app/injected/MenuTabs;-><init>(Landroid/content/Context;Ljava/util/List;Lcom/magicloader/app/injected/MenuTabs$Listener;)V

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuPanel;->tabs:Lcom/magicloader/app/injected/MenuTabs;

    invoke-virtual {p3}, Lcom/magicloader/app/injected/MenuTabs;->view()Landroid/view/View;

    move-result-object p3

    invoke-virtual {v4, p3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance p3, Landroid/widget/ScrollView;

    invoke-direct {p3, p2}, Landroid/widget/ScrollView;-><init>(Landroid/content/Context;)V

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    invoke-virtual {p3, v0}, Landroid/widget/ScrollView;->setVerticalScrollBarEnabled(Z)V

    invoke-virtual {p1}, Lcom/magicloader/app/injected/MenuContent;->view()Landroid/view/View;

    move-result-object p4

    invoke-virtual {p3, p4}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    new-instance p4, Landroid/widget/LinearLayout$LayoutParams;

    const/4 p5, -0x1

    invoke-direct {p4, p5, v0, v3}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v4, p3, p4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    invoke-static {p1}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance p3, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda7;

    invoke-direct {p3, p1}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda7;-><init>(Lcom/magicloader/app/injected/MenuContent;)V

    invoke-static {p2, v1, p3}, Lcom/magicloader/app/injected/Theme;->textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p1

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel;->resetButton:Lcom/google/android/material/button/MaterialButton;

    invoke-virtual {v4, p1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_0

    invoke-interface {v2, v0}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->select(Ljava/lang/String;)V

    :cond_0
    return-void
.end method

.method private static detached(Landroid/view/View;)Landroid/view/View;
    .locals 1

    invoke-virtual {p0}, Landroid/view/View;->getParent()Landroid/view/ViewParent;

    move-result-object v0

    instance-of v0, v0, Landroid/view/ViewGroup;

    if-eqz v0, :cond_0

    invoke-virtual {p0}, Landroid/view/View;->getParent()Landroid/view/ViewParent;

    move-result-object v0

    check-cast v0, Landroid/view/ViewGroup;

    invoke-virtual {v0, p0}, Landroid/view/ViewGroup;->removeView(Landroid/view/View;)V

    :cond_0
    return-object p0
.end method

.method private followPackSwitch()V
    .locals 4

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->packStatus()Ljava/lang/String;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->packStatus:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    goto :goto_1

    :cond_0
    iput-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->packStatus:Ljava/lang/String;

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuPanel;->packGroup(Ljava/util/List;)Ljava/lang/String;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->selected:Ljava/lang/String;

    invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_1

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->selected:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_1

    const/4 v0, 0x1

    goto :goto_0

    :cond_1
    move v0, v1

    :goto_0
    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->optionSchema()Ljava/lang/String;

    move-result-object v2

    invoke-static {v2}, Lcom/magicloader/app/injected/MenuOption;->parse(Ljava/lang/String;)Ljava/util/List;

    move-result-object v2

    iput-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v3, v2}, Lcom/magicloader/app/injected/OptionStore;->restore(Ljava/util/List;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-virtual {v2, v3}, Lcom/magicloader/app/injected/MenuContent;->setOptions(Ljava/util/List;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-static {v2}, Lcom/magicloader/app/injected/MenuOption;->groups(Ljava/util/List;)Ljava/util/List;

    move-result-object v2

    invoke-static {v2}, Lcom/magicloader/app/injected/MenuPanel;->withResourcePacks(Ljava/util/List;)Ljava/util/List;

    move-result-object v2

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->tabs:Lcom/magicloader/app/injected/MenuTabs;

    invoke-virtual {v3, v2}, Lcom/magicloader/app/injected/MenuTabs;->setGroups(Ljava/util/List;)V

    invoke-interface {v2}, Ljava/util/List;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_2

    :goto_1
    return-void

    :cond_2
    if-eqz v0, :cond_3

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuPanel;->packGroup(Ljava/util/List;)Ljava/lang/String;

    move-result-object v0

    goto :goto_2

    :cond_3
    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->selected:Ljava/lang/String;

    :goto_2
    invoke-interface {v2, v0}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_4

    goto :goto_3

    :cond_4
    invoke-interface {v2, v1}, Ljava/util/List;->get(I)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/String;

    :goto_3
    invoke-direct {p0, v0}, Lcom/magicloader/app/injected/MenuPanel;->select(Ljava/lang/String;)V

    return-void
.end method

.method private glassTint(F)I
    .locals 1

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    sget v0, Lcom/google/android/material/R$attr;->colorSurface:I

    invoke-static {p0, v0}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result p0

    const v0, 0xffffff

    and-int/2addr p0, v0

    const/high16 v0, 0x437f0000    # 255.0f

    mul-float/2addr p1, v0

    invoke-static {p1}, Ljava/lang/Math;->round(F)I

    move-result p1

    shl-int/lit8 p1, p1, 0x18

    or-int/2addr p0, p1

    return p0
.end method

.method private hasRows(Ljava/lang/String;)Z
    .locals 2

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_1

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/magicloader/app/injected/MenuOption;

    iget-object v1, v0, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    invoke-virtual {v1, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-eqz v1, :cond_0

    iget-object v0, v0, Lcom/magicloader/app/injected/MenuOption;->kind:Lcom/magicloader/app/injected/MenuOption$Kind;

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->PRESET:Lcom/magicloader/app/injected/MenuOption$Kind;

    if-eq v0, v1, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_1
    const/4 p0, 0x0

    return p0
.end method

.method private synthetic lambda$listenTo$1(Lcom/magicloader/app/injected/LiveStats;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/MenuPanel;->followPackSwitch()V

    return-void
.end method

.method static synthetic lambda$new$0(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method private synthetic lambda$rendererSwitch$2(Landroid/widget/CompoundButton;Z)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p0, p2}, Lcom/magicloader/app/injected/OptionStore;->setRendererEnabled(Z)V

    invoke-static {p2}, Lcom/magicloader/app/injected/NativeBridge;->setRendererEnabled(Z)V

    return-void
.end method

.method private static packGroup(Ljava/util/List;)Ljava/lang/String;
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Lcom/magicloader/app/injected/MenuOption;",
            ">;)",
            "Ljava/lang/String;"
        }
    .end annotation

    invoke-interface {p0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_1

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/magicloader/app/injected/MenuOption;

    iget-object v1, v0, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    const-string v2, "pack."

    invoke-virtual {v1, v2}, Ljava/lang/String;->startsWith(Ljava/lang/String;)Z

    move-result v1

    if-eqz v1, :cond_0

    const-string v1, "\u5149\u7ebf\u8ffd\u8e2a"

    iget-object v2, v0, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    invoke-virtual {v1, v2}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_0

    iget-object p0, v0, Lcom/magicloader/app/injected/MenuOption;->group:Ljava/lang/String;

    return-object p0

    :cond_1
    const-string p0, ""

    return-object p0
.end method

.method private rendererSwitch()Landroid/view/View;
    .locals 2

    new-instance v0, Lcom/google/android/material/materialswitch/MaterialSwitch;

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    invoke-direct {v0, v1}, Lcom/google/android/material/materialswitch/MaterialSwitch;-><init>(Landroid/content/Context;)V

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v1}, Lcom/magicloader/app/injected/OptionStore;->rendererEnabled()Z

    move-result v1

    invoke-virtual {v0, v1}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setChecked(Z)V

    const-string v1, "Magic \u6e32\u67d3\u5668"

    invoke-virtual {v0, v1}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance v1, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-virtual {v0, v1}, Lcom/google/android/material/materialswitch/MaterialSwitch;->setOnCheckedChangeListener(Landroid/widget/CompoundButton$OnCheckedChangeListener;)V

    return-object v0
.end method

.method private select(Ljava/lang/String;)V
    .locals 4

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel;->selected:Ljava/lang/String;

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->tabs:Lcom/magicloader/app/injected/MenuTabs;

    invoke-virtual {v0, p1}, Lcom/magicloader/app/injected/MenuTabs;->select(Ljava/lang/String;)V

    const-string v0, "\u8d44\u6e90\u5305"

    invoke-virtual {v0, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    invoke-virtual {v1}, Landroid/widget/ScrollView;->removeAllViews()V

    const-string v1, "\u5149\u7ebf\u8ffd\u8e2a"

    if-eqz v0, :cond_0

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->resourcePacks:Lcom/magicloader/app/injected/ResourcePacksTab;

    invoke-virtual {v3}, Lcom/magicloader/app/injected/ResourcePacksTab;->view()Landroid/view/View;

    move-result-object v3

    invoke-static {v3}, Lcom/magicloader/app/injected/MenuPanel;->detached(Landroid/view/View;)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    goto :goto_0

    :cond_0
    invoke-virtual {v1, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_1

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->hasRows(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_1

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->rayTracing:Lcom/magicloader/app/injected/RayTracingTab;

    invoke-virtual {v3}, Lcom/magicloader/app/injected/RayTracingTab;->view()Landroid/view/View;

    move-result-object v3

    invoke-static {v3}, Lcom/magicloader/app/injected/MenuPanel;->detached(Landroid/view/View;)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    goto :goto_0

    :cond_1
    const-string v2, "\u6027\u80fd"

    invoke-virtual {v2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_2

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    invoke-virtual {v2, p1}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    new-instance v2, Landroid/widget/LinearLayout;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    invoke-direct {v2, v3}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v3, 0x1

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->setOrientation(I)V

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->renderDistance:Lcom/magicloader/app/injected/RenderDistanceSection;

    invoke-virtual {v3}, Lcom/magicloader/app/injected/RenderDistanceSection;->view()Landroid/view/View;

    move-result-object v3

    invoke-static {v3}, Lcom/magicloader/app/injected/MenuPanel;->detached(Landroid/view/View;)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    invoke-virtual {v3}, Lcom/magicloader/app/injected/MenuContent;->view()Landroid/view/View;

    move-result-object v3

    invoke-static {v3}, Lcom/magicloader/app/injected/MenuPanel;->detached(Landroid/view/View;)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    invoke-virtual {v3, v2}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    goto :goto_0

    :cond_2
    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    invoke-virtual {v2, p1}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->scroll:Landroid/widget/ScrollView;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->content:Lcom/magicloader/app/injected/MenuContent;

    invoke-virtual {v3}, Lcom/magicloader/app/injected/MenuContent;->view()Landroid/view/View;

    move-result-object v3

    invoke-static {v3}, Lcom/magicloader/app/injected/MenuPanel;->detached(Landroid/view/View;)Landroid/view/View;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/ScrollView;->addView(Landroid/view/View;)V

    :goto_0
    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->resetButton:Lcom/google/android/material/button/MaterialButton;

    if-nez v0, :cond_4

    invoke-virtual {v1, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v0

    if-eqz v0, :cond_3

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/MenuPanel;->hasRows(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_3

    goto :goto_1

    :cond_3
    const/4 v0, 0x0

    goto :goto_2

    :cond_4
    :goto_1
    const/16 v0, 0x8

    :goto_2
    invoke-virtual {v2, v0}, Lcom/google/android/material/button/MaterialButton;->setVisibility(I)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->resetButton:Lcom/google/android/material/button/MaterialButton;

    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "\u91cd\u7f6e "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, p1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/google/android/material/button/MaterialButton;->setText(Ljava/lang/CharSequence;)V

    return-void
.end method

.method private syncGlass()V
    .locals 8

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v0}, Lcom/google/android/material/card/MaterialCardView;->getRootView()Landroid/view/View;

    move-result-object v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v1}, Lcom/google/android/material/card/MaterialCardView;->getVisibility()I

    move-result v1

    const/4 v2, 0x0

    if-nez v1, :cond_2

    iget-boolean v1, p0, Lcom/magicloader/app/injected/MenuPanel;->peeking:Z

    if-nez v1, :cond_2

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v1}, Lcom/google/android/material/card/MaterialCardView;->getWidth()I

    move-result v1

    if-lez v1, :cond_2

    invoke-virtual {v0}, Landroid/view/View;->getWidth()I

    move-result v1

    if-lez v1, :cond_2

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->frostUsable()Z

    move-result v1

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    if-eqz v1, :cond_0

    const v4, 0x3f19999a    # 0.6f

    goto :goto_0

    :cond_0
    const/high16 v4, 0x3f800000    # 1.0f

    :goto_0
    invoke-direct {p0, v4}, Lcom/magicloader/app/injected/MenuPanel;->glassTint(F)I

    move-result v4

    invoke-virtual {v3, v4}, Lcom/google/android/material/card/MaterialCardView;->setCardBackgroundColor(I)V

    if-nez v1, :cond_1

    return-void

    :cond_1
    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->where:[I

    invoke-virtual {v1, v3}, Lcom/google/android/material/card/MaterialCardView;->getLocationInWindow([I)V

    invoke-virtual {v0}, Landroid/view/View;->getWidth()I

    move-result v1

    int-to-float v1, v1

    invoke-virtual {v0}, Landroid/view/View;->getHeight()I

    move-result v0

    int-to-float v0, v0

    iget-object v3, p0, Lcom/magicloader/app/injected/MenuPanel;->where:[I

    aget v2, v3, v2

    int-to-float v4, v2

    div-float/2addr v4, v1

    const/4 v5, 0x1

    aget v3, v3, v5

    int-to-float v3, v3

    div-float/2addr v3, v0

    iget-object v6, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v6}, Lcom/google/android/material/card/MaterialCardView;->getWidth()I

    move-result v6

    add-int/2addr v2, v6

    int-to-float v2, v2

    div-float/2addr v2, v1

    iget-object v6, p0, Lcom/magicloader/app/injected/MenuPanel;->where:[I

    aget v6, v6, v5

    iget-object v7, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v7}, Lcom/google/android/material/card/MaterialCardView;->getHeight()I

    move-result v7

    add-int/2addr v6, v7

    int-to-float v6, v6

    div-float/2addr v6, v0

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {v0}, Lcom/google/android/material/card/MaterialCardView;->getRadius()F

    move-result v0

    div-float/2addr v0, v1

    invoke-static {v4, v3, v2, v6, v0}, Lcom/magicloader/app/injected/NativeBridge;->setFrost(FFFFF)V

    iput-boolean v5, p0, Lcom/magicloader/app/injected/MenuPanel;->glassShown:Z

    return-void

    :cond_2
    iget-boolean v0, p0, Lcom/magicloader/app/injected/MenuPanel;->glassShown:Z

    if-eqz v0, :cond_3

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->clearFrost()V

    :cond_3
    iput-boolean v2, p0, Lcom/magicloader/app/injected/MenuPanel;->glassShown:Z

    return-void
.end method

.method private usePack(Ljava/lang/String;)Z
    .locals 5

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->options:Ljava/util/List;

    invoke-interface {v0}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v0

    :cond_0
    :goto_0
    invoke-interface {v0}, Ljava/util/Iterator;->hasNext()Z

    move-result v1

    const/4 v2, 0x0

    if-eqz v1, :cond_3

    invoke-interface {v0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v1

    check-cast v1, Lcom/magicloader/app/injected/MenuOption;

    const-string v3, "shader_pick"

    iget-object v4, v1, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    invoke-virtual {v3, v4}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_1

    goto :goto_0

    :cond_1
    :goto_1
    iget-object v3, v1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    array-length v3, v3

    if-ge v2, v3, :cond_0

    iget-object v3, v1, Lcom/magicloader/app/injected/MenuOption;->choices:[Ljava/lang/String;

    aget-object v3, v3, v2

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_2

    add-int/lit8 v2, v2, 0x1

    goto :goto_1

    :cond_2
    int-to-float p1, v2

    iput p1, v1, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget-object p1, v1, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    iget v0, v1, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {p1, v0}, Lcom/magicloader/app/injected/NativeBridge;->setOption(Ljava/lang/String;F)Z

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p0, v1}, Lcom/magicloader/app/injected/OptionStore;->save(Lcom/magicloader/app/injected/MenuOption;)V

    const/4 p0, 0x1

    return p0

    :cond_3
    return v2
.end method

.method private static withResourcePacks(Ljava/util/List;)Ljava/util/List;
    .locals 2
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;)",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0, p0}, Ljava/util/ArrayList;-><init>(Ljava/util/Collection;)V

    const-string p0, "\u5149\u7ebf\u8ffd\u8e2a"

    invoke-interface {v0, p0}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_1

    const-string v1, "\u7740\u8272\u5668"

    invoke-interface {v0, v1}, Ljava/util/List;->indexOf(Ljava/lang/Object;)I

    move-result v1

    if-ltz v1, :cond_0

    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_0
    const/4 v1, 0x0

    :goto_0
    invoke-interface {v0, v1, p0}, Ljava/util/List;->add(ILjava/lang/Object;)V

    :cond_1
    const-string p0, "\u8d44\u6e90\u5305"

    invoke-interface {v0, p0}, Ljava/util/List;->contains(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_2

    invoke-interface {v0, p0}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_2
    return-object v0
.end method


# virtual methods
.method layout()Landroid/widget/FrameLayout$LayoutParams;
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->activity:Landroid/app/Activity;

    invoke-virtual {v0}, Landroid/app/Activity;->getResources()Landroid/content/res/Resources;

    move-result-object v0

    invoke-virtual {v0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v0

    iget v0, v0, Landroid/util/DisplayMetrics;->widthPixels:I

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    const/high16 v2, 0x43a00000    # 320.0f

    invoke-static {v1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v1

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    const/high16 v3, 0x41800000    # 16.0f

    invoke-static {v2, v3}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    sub-int/2addr v0, v2

    invoke-static {v1, v0}, Ljava/lang/Math;->min(II)I

    move-result v0

    iget-object v1, p0, Lcom/magicloader/app/injected/MenuPanel;->store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v1}, Lcom/magicloader/app/injected/OptionStore;->panelAtStart()Z

    move-result v1

    if-eqz v1, :cond_0

    const v1, 0x800003

    goto :goto_0

    :cond_0
    const v1, 0x800005

    :goto_0
    new-instance v2, Landroid/widget/FrameLayout$LayoutParams;

    or-int/lit8 v1, v1, 0x30

    const/4 v3, -0x1

    invoke-direct {v2, v0, v3, v1}, Landroid/widget/FrameLayout$LayoutParams;-><init>(III)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->context:Landroid/content/Context;

    const/high16 v0, 0x41000000    # 8.0f

    invoke-static {p0, v0}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    invoke-virtual {v2, p0, p0, p0, p0}, Landroid/widget/FrameLayout$LayoutParams;->setMargins(IIII)V

    return-object v2
.end method

.method listenTo(Lcom/magicloader/app/injected/LiveStats;)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel;->header:Lcom/magicloader/app/injected/MenuHeader;

    invoke-virtual {p1, v0}, Lcom/magicloader/app/injected/LiveStats;->add(Lcom/magicloader/app/injected/LiveStats$Listener;)V

    new-instance v0, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda1;

    invoke-direct {v0, p0}, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/MenuPanel;)V

    invoke-virtual {p1, v0}, Lcom/magicloader/app/injected/LiveStats;->add(Lcom/magicloader/app/injected/LiveStats$Listener;)V

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel;->root:Lcom/google/android/material/card/MaterialCardView;

    return-object p0
.end method
