.class final Lcom/magicloader/app/injected/MenuHeader;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/LiveStats$Listener;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/MenuHeader$Actions;
    }
.end annotation


# static fields
.field private static final RENDERER_OFF:Ljava/lang/String; = "Default"

.field private static final RENDERER_OK:Ljava/lang/String; = "MagicRenderer"


# instance fields
.field private final errorColor:I

.field private final noteColor:I

.field private final root:Landroid/widget/LinearLayout;

.field private final status:Landroid/widget/TextView;


# direct methods
.method constructor <init>(Landroid/content/Context;Landroid/view/View;Lcom/magicloader/app/injected/MenuHeader$Actions;)V
    .locals 8

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    sget v0, Lcom/magicloader/app/injected/Theme;->ERROR:I

    invoke-static {p1, v0}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/MenuHeader;->errorColor:I

    sget v0, Lcom/magicloader/app/injected/Theme;->ON_SURFACE_VARIANT:I

    invoke-static {p1, v0}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/MenuHeader;->noteColor:I

    new-instance v0, Landroid/widget/LinearLayout;

    invoke-direct {v0, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuHeader;->root:Landroid/widget/LinearLayout;

    const/4 v1, 0x1

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/high16 v2, 0x41800000    # 16.0f

    invoke-static {p1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    invoke-static {p1}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v3

    const/high16 v4, 0x40800000    # 4.0f

    invoke-static {p1, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v4

    const/4 v5, 0x0

    invoke-virtual {v3, v2, v5, v4, v5}, Landroid/widget/LinearLayout;->setPaddingRelative(IIII)V

    const-string v4, "Magic"

    sget v6, Lcom/magicloader/app/injected/Theme;->TITLE_MEDIUM:I

    invoke-static {p1, v4, v6}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v4

    invoke-virtual {v3, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v6, -0x2

    invoke-direct {v4, v6, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    const/high16 v6, 0x41000000    # 8.0f

    invoke-static {p1, v6}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v7

    invoke-virtual {v4, v7}, Landroid/widget/LinearLayout$LayoutParams;->setMarginStart(I)V

    invoke-virtual {v3, p2, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    new-instance p2, Landroid/view/View;

    invoke-direct {p2, p1}, Landroid/view/View;-><init>(Landroid/content/Context;)V

    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;

    const/high16 v7, 0x3f800000    # 1.0f

    invoke-direct {v4, v5, v1, v7}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v3, p2, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    sget p2, Lcom/magicloader/app/R$drawable;->ic_refresh:I

    invoke-static {p3}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v1, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda0;

    invoke-direct {v1, p3}, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/MenuHeader$Actions;)V

    const-string v4, "\u91cd\u7f6e\u6240\u6709\u8bbe\u7f6e"

    invoke-static {p1, p2, v4, v1}, Lcom/magicloader/app/injected/Theme;->iconButton(Landroid/content/Context;ILjava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p2

    invoke-virtual {v3, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    sget p2, Lcom/magicloader/app/R$drawable;->ic_speed:I

    invoke-static {p3}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v1, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda1;

    invoke-direct {v1, p3}, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/MenuHeader$Actions;)V

    const-string v4, "\u663e\u793a\u6216\u9690\u85cf\u5e27\u7387"

    invoke-static {p1, p2, v4, v1}, Lcom/magicloader/app/injected/Theme;->iconButton(Landroid/content/Context;ILjava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p2

    invoke-virtual {v3, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    sget p2, Lcom/magicloader/app/R$drawable;->ic_swap_horiz:I

    invoke-static {p3}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v1, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda2;

    invoke-direct {v1, p3}, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda2;-><init>(Lcom/magicloader/app/injected/MenuHeader$Actions;)V

    const-string v4, "\u5c06\u9762\u677f\u79fb\u5230\u53e6\u4e00\u4fa7"

    invoke-static {p1, p2, v4, v1}, Lcom/magicloader/app/injected/Theme;->iconButton(Landroid/content/Context;ILjava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p2

    invoke-virtual {v3, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    sget p2, Lcom/magicloader/app/R$drawable;->ic_close:I

    invoke-static {p3}, Ljava/util/Objects;->requireNonNull(Ljava/lang/Object;)Ljava/lang/Object;

    new-instance v1, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda3;

    invoke-direct {v1, p3}, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda3;-><init>(Lcom/magicloader/app/injected/MenuHeader$Actions;)V

    const-string p3, "\u5173\u95ed"

    invoke-static {p1, p2, p3, v1}, Lcom/magicloader/app/injected/Theme;->iconButton(Landroid/content/Context;ILjava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p2

    invoke-virtual {v3, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    invoke-virtual {v0, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    const-string p2, ""

    sget p3, Lcom/magicloader/app/injected/Theme;->BODY_SMALL:I

    invoke-static {p1, p2, p3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object p2

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    invoke-static {p1, v6}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result p0

    invoke-virtual {p2, v2, v5, v2, p0}, Landroid/widget/TextView;->setPadding(IIII)V

    const/4 p0, 0x4

    invoke-virtual {p2, p0}, Landroid/widget/TextView;->setMaxLines(I)V

    sget-object p0, Landroid/text/TextUtils$TruncateAt;->END:Landroid/text/TextUtils$TruncateAt;

    invoke-virtual {p2, p0}, Landroid/widget/TextView;->setEllipsize(Landroid/text/TextUtils$TruncateAt;)V

    const/16 p0, 0x8

    invoke-virtual {p2, p0}, Landroid/widget/TextView;->setVisibility(I)V

    invoke-virtual {v0, p2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    return-void
.end method

.method private showStatus(Ljava/lang/String;Ljava/lang/String;)V
    .locals 6

    const-string v0, " \u9519\u8bef\uff1a"

    invoke-virtual {p2, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    const/4 v1, 0x1

    const/4 v2, 0x0

    if-nez v0, :cond_1

    const-string v0, " \u5df2\u62d2\u7edd\uff1a"

    invoke-virtual {p2, v0}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v0

    if-eqz v0, :cond_0

    goto :goto_0

    :cond_0
    move v0, v2

    goto :goto_1

    :cond_1
    :goto_0
    move v0, v1

    :goto_1
    const-string v3, "Default"

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v4

    if-nez v4, :cond_3

    const-string v4, "..."

    invoke-virtual {p2, v4}, Ljava/lang/String;->endsWith(Ljava/lang/String;)Z

    move-result v4

    if-nez v4, :cond_2

    const-string v4, "\uff0c\u672a\u5305\u542b\uff1a"

    invoke-virtual {p2, v4}, Ljava/lang/String;->contains(Ljava/lang/CharSequence;)Z

    move-result v4

    if-eqz v4, :cond_3

    :cond_2
    move v4, v1

    goto :goto_2

    :cond_3
    move v4, v2

    :goto_2
    const-string v5, "MagicRenderer"

    invoke-virtual {p1, v5}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_4

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-nez v3, :cond_4

    goto :goto_3

    :cond_4
    move v1, v2

    :goto_3
    if-nez v0, :cond_5

    if-nez v4, :cond_5

    if-nez v1, :cond_5

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    const/16 p1, 0x8

    invoke-virtual {p0, p1}, Landroid/widget/TextView;->setVisibility(I)V

    return-void

    :cond_5
    if-nez v0, :cond_6

    if-eqz v4, :cond_7

    :cond_6
    move-object p1, p2

    :cond_7
    iget-object p2, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    invoke-virtual {p2}, Landroid/widget/TextView;->getText()Ljava/lang/CharSequence;

    move-result-object p2

    invoke-virtual {p1, p2}, Ljava/lang/String;->contentEquals(Ljava/lang/CharSequence;)Z

    move-result p2

    if-nez p2, :cond_8

    iget-object p2, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    invoke-virtual {p2, p1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    :cond_8
    iget-object p1, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    if-eqz v0, :cond_9

    iget p2, p0, Lcom/magicloader/app/injected/MenuHeader;->errorColor:I

    goto :goto_4

    :cond_9
    iget p2, p0, Lcom/magicloader/app/injected/MenuHeader;->noteColor:I

    :goto_4
    invoke-virtual {p1, p2}, Landroid/widget/TextView;->setTextColor(I)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuHeader;->status:Landroid/widget/TextView;

    invoke-virtual {p0, v2}, Landroid/widget/TextView;->setVisibility(I)V

    return-void
.end method


# virtual methods
.method public onStats(Lcom/magicloader/app/injected/LiveStats;)V
    .locals 1

    iget-object p1, p0, Lcom/magicloader/app/injected/MenuHeader;->root:Landroid/widget/LinearLayout;

    invoke-virtual {p1}, Landroid/widget/LinearLayout;->isShown()Z

    move-result p1

    if-nez p1, :cond_0

    return-void

    :cond_0
    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->rendererStatus()Ljava/lang/String;

    move-result-object p1

    invoke-static {}, Lcom/magicloader/app/injected/NativeBridge;->packStatus()Ljava/lang/String;

    move-result-object v0

    invoke-direct {p0, p1, v0}, Lcom/magicloader/app/injected/MenuHeader;->showStatus(Ljava/lang/String;Ljava/lang/String;)V

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuHeader;->root:Landroid/widget/LinearLayout;

    return-object p0
.end method
