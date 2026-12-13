.class final Lcom/magicloader/app/injected/ResetBar;
.super Ljava/lang/Object;


# static fields
.field private static final DONE_VISIBLE_MS:J = 0x5dcL


# instance fields
.field private final buttons:Landroid/widget/LinearLayout;

.field private final message:Landroid/widget/TextView;

.field private final root:Lcom/google/android/material/card/MaterialCardView;


# direct methods
.method public static synthetic $r8$lambda$F9dYY7ddWyS26oIcIUPB3LBcbms(Lcom/magicloader/app/injected/ResetBar;Ljava/lang/Runnable;)V
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/ResetBar;->lambda$new$0(Ljava/lang/Runnable;)V

    return-void
.end method

.method public static synthetic $r8$lambda$cE6HtCMcvuh0qNsfvAnph79jN9E(Lcom/magicloader/app/injected/ResetBar;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/ResetBar;->hide()V

    return-void
.end method

.method constructor <init>(Landroid/content/Context;Ljava/lang/Runnable;)V
    .locals 5

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Lcom/google/android/material/card/MaterialCardView;

    const/4 v1, 0x0

    sget v2, Lcom/magicloader/app/injected/Theme;->FILLED_CARD:I

    invoke-direct {v0, p1, v1, v2}, Lcom/google/android/material/card/MaterialCardView;-><init>(Landroid/content/Context;Landroid/util/AttributeSet;I)V

    iput-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->root:Lcom/google/android/material/card/MaterialCardView;

    new-instance v1, Landroid/widget/LinearLayout;

    invoke-direct {v1, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    const/4 v2, 0x1

    invoke-virtual {v1, v2}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const/high16 v2, 0x41400000    # 12.0f

    invoke-static {p1, v2}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    const/high16 v3, 0x40800000    # 4.0f

    invoke-static {p1, v3}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v3

    invoke-virtual {v1, v2, v2, v2, v3}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    const-string v2, ""

    sget v3, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {p1, v2, v3}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v2

    iput-object v2, p0, Lcom/magicloader/app/injected/ResetBar;->message:Landroid/widget/TextView;

    invoke-virtual {v1, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance v2, Landroid/widget/LinearLayout;

    invoke-direct {v2, p1}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object v2, p0, Lcom/magicloader/app/injected/ResetBar;->buttons:Landroid/widget/LinearLayout;

    const/4 v3, 0x0

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->setOrientation(I)V

    const v3, 0x800005

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->setGravity(I)V

    new-instance v3, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda0;

    invoke-direct {v3, p0}, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/ResetBar;)V

    const-string v4, "\u53d6\u6d88"

    invoke-static {p1, v4, v3}, Lcom/magicloader/app/injected/Theme;->textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object v3

    invoke-virtual {v2, v3}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance v3, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda1;

    invoke-direct {v3, p0, p2}, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/ResetBar;Ljava/lang/Runnable;)V

    const-string p0, "\u5168\u90e8\u91cd\u7f6e"

    invoke-static {p1, p0, v3}, Lcom/magicloader/app/injected/Theme;->textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object p0

    invoke-virtual {v2, p0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    invoke-virtual {v1, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    invoke-virtual {v0, v1}, Lcom/google/android/material/card/MaterialCardView;->addView(Landroid/view/View;)V

    const/16 p0, 0x8

    invoke-virtual {v0, p0}, Lcom/google/android/material/card/MaterialCardView;->setVisibility(I)V

    return-void
.end method

.method private hide()V
    .locals 1

    iget-object p0, p0, Lcom/magicloader/app/injected/ResetBar;->root:Lcom/google/android/material/card/MaterialCardView;

    const/16 v0, 0x8

    invoke-virtual {p0, v0}, Lcom/google/android/material/card/MaterialCardView;->setVisibility(I)V

    return-void
.end method

.method private synthetic lambda$new$0(Ljava/lang/Runnable;)V
    .locals 0

    invoke-interface {p1}, Ljava/lang/Runnable;->run()V

    invoke-direct {p0}, Lcom/magicloader/app/injected/ResetBar;->showDone()V

    return-void
.end method

.method private showDone()V
    .locals 4

    iget-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->message:Landroid/widget/TextView;

    const-string v1, "\u6240\u6709\u8bbe\u7f6e\u5df2\u6062\u590d\u9ed8\u8ba4\u3002"

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    iget-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->buttons:Landroid/widget/LinearLayout;

    const/16 v1, 0x8

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    iget-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->root:Lcom/google/android/material/card/MaterialCardView;

    new-instance v1, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda0;

    invoke-direct {v1, p0}, Lcom/magicloader/app/injected/ResetBar$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/ResetBar;)V

    const-wide/16 v2, 0x5dc

    invoke-virtual {v0, v1, v2, v3}, Lcom/google/android/material/card/MaterialCardView;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method


# virtual methods
.method ask()V
    .locals 2

    iget-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->message:Landroid/widget/TextView;

    const-string v1, "\u8981\u5c06\u6240\u6709\u6807\u7b7e\u9875\u7684\u8bbe\u7f6e\u6062\u590d\u9ed8\u8ba4\u5417\uff1f\u60a8\u4fdd\u5b58\u7684\u66f4\u6539\u5c06\u88ab\u6e05\u9664\u3002"

    invoke-virtual {v0, v1}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    iget-object v0, p0, Lcom/magicloader/app/injected/ResetBar;->buttons:Landroid/widget/LinearLayout;

    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setVisibility(I)V

    iget-object p0, p0, Lcom/magicloader/app/injected/ResetBar;->root:Lcom/google/android/material/card/MaterialCardView;

    invoke-virtual {p0, v1}, Lcom/google/android/material/card/MaterialCardView;->setVisibility(I)V

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/ResetBar;->root:Lcom/google/android/material/card/MaterialCardView;

    return-object p0
.end method
