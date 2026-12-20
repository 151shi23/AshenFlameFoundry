.class final Lcom/magicloader/app/injected/RayTracingTab;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/RayTracingTab$Host;
    }
.end annotation


# static fields
.field static final RAY_PACKS:[Ljava/lang/String;

.field static final TAB:Ljava/lang/String; = "\u5149\u7ebf\u8ffd\u8e2a"


# instance fields
.field private final context:Landroid/content/Context;

.field private final host:Lcom/magicloader/app/injected/RayTracingTab$Host;

.field private final root:Landroid/widget/LinearLayout;


# direct methods
.method public static synthetic $r8$lambda$1Lb9MLh8htB6oYUZXK6b8iVyqeQ(Lcom/magicloader/app/injected/RayTracingTab;Ljava/lang/String;Lcom/google/android/material/button/MaterialButton;Landroid/view/View;)V
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/magicloader/app/injected/RayTracingTab;->lambda$view$0(Ljava/lang/String;Lcom/google/android/material/button/MaterialButton;Landroid/view/View;)V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 3

    const/4 v0, 0x2

    new-array v0, v0, [Ljava/lang/String;

    const/4 v1, 0x0

    const-string v2, "VanillaRT"

    aput-object v2, v0, v1

    const/4 v1, 0x1

    const-string v2, "MagicRT"

    aput-object v2, v0, v1

    sput-object v0, Lcom/magicloader/app/injected/RayTracingTab;->RAY_PACKS:[Ljava/lang/String;

    return-void
.end method

.method constructor <init>(Landroid/content/Context;Lcom/magicloader/app/injected/RayTracingTab$Host;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    iput-object p2, p0, Lcom/magicloader/app/injected/RayTracingTab;->host:Lcom/magicloader/app/injected/RayTracingTab$Host;

    new-instance p2, Landroid/widget/LinearLayout;

    invoke-direct {p2, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object p2, p0, Lcom/magicloader/app/injected/RayTracingTab;->root:Landroid/widget/LinearLayout;

    const/4 p0, 0x1

    invoke-virtual {p2, p0}, Landroid/widget/LinearLayout;->setOrientation(I)V

    return-void
.end method

.method private synthetic lambda$view$0(Ljava/lang/String;Lcom/google/android/material/button/MaterialButton;Landroid/view/View;)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/RayTracingTab;->host:Lcom/magicloader/app/injected/RayTracingTab$Host;

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/RayTracingTab$Host;->usePack(Ljava/lang/String;)Z

    move-result p0

    if-nez p0, :cond_0

    const/4 p0, 0x0

    invoke-virtual {p2, p0}, Lcom/google/android/material/button/MaterialButton;->setEnabled(Z)V

    :cond_0
    return-void
.end method


# virtual methods
.method view()Landroid/view/View;
    .locals 8

    iget-object v0, p0, Lcom/magicloader/app/injected/RayTracingTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v0}, Landroid/widget/LinearLayout;->removeAllViews()V

    iget-object v0, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    const/high16 v1, 0x41800000    # 16.0f

    invoke-static {v0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v0

    iget-object v1, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    const-string v2, "\u5149\u7ebf\u8ffd\u8e2a\u9700\u914d\u5408 VanillaRT \u6216 MagicRT \u4f7f\u7528\u3002"

    sget v3, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {v1, v2, v3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v1

    const/4 v2, 0x0

    invoke-virtual {v1, v0, v0, v0, v2}, Landroid/widget/TextView;->setPadding(IIII)V

    iget-object v3, p0, Lcom/magicloader/app/injected/RayTracingTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v3, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object v1, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    invoke-static {v1}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v1

    iget-object v3, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    const/high16 v4, 0x41400000    # 12.0f

    invoke-static {v3, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v3

    invoke-virtual {v1, v0, v3, v0, v0}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    move v0, v2

    :goto_0
    sget-object v3, Lcom/magicloader/app/injected/RayTracingTab;->RAY_PACKS:[Ljava/lang/String;

    array-length v4, v3

    if-ge v0, v4, :cond_2

    aget-object v3, v3, v0

    new-instance v4, Lcom/google/android/material/button/MaterialButton;

    iget-object v5, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    if-nez v0, :cond_0

    sget v6, Lcom/magicloader/app/injected/Theme;->TONAL_BUTTON:I

    goto :goto_1

    :cond_0
    sget v6, Lcom/magicloader/app/injected/Theme;->OUTLINED_BUTTON:I

    :goto_1
    const/4 v7, 0x0

    invoke-direct {v4, v5, v7, v6}, Lcom/google/android/material/button/MaterialButton;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    new-instance v5, Ljava/lang/StringBuilder;

    const-string v6, "\u4f7f\u7528 "

    invoke-direct {v5, v6}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v5, v3}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-virtual {v5}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v4, v5}, Lcom/google/android/material/button/MaterialButton;->setText(Ljava/lang/CharSequence;)V

    new-instance v5, Lcom/magicloader/app/injected/RayTracingTab$$ExternalSyntheticLambda0;

    invoke-direct {v5, p0, v3, v4}, Lcom/magicloader/app/injected/RayTracingTab$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/RayTracingTab;Ljava/lang/String;Lcom/google/android/material/button/MaterialButton;)V

    invoke-virtual {v4, v5}, Lcom/google/android/material/button/MaterialButton;->setOnClickListener(Landroid/view/View$OnClickListener;)V

    new-instance v3, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v5, -0x2

    const/high16 v6, 0x3f800000    # 1.0f

    invoke-direct {v3, v2, v5, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    if-lez v0, :cond_1

    iget-object v5, p0, Lcom/magicloader/app/injected/RayTracingTab;->context:Landroid/content/Context;

    const/high16 v6, 0x41000000    # 8.0f

    invoke-static {v5, v6}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v5

    invoke-virtual {v3, v5}, Landroid/widget/LinearLayout$LayoutParams;->setMarginStart(I)V

    :cond_1
    invoke-virtual {v1, v4, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    add-int/lit8 v0, v0, 0x1

    goto :goto_0

    :cond_2
    iget-object v0, p0, Lcom/magicloader/app/injected/RayTracingTab;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object p0, p0, Lcom/magicloader/app/injected/RayTracingTab;->root:Landroid/widget/LinearLayout;

    return-object p0
.end method
