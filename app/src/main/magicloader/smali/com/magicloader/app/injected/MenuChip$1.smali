.class Lcom/magicloader/app/injected/MenuChip$1;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/view/View$OnTouchListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/MenuChip;-><init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/lang/Runnable;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field private downX:F

.field private downY:F

.field private dragging:Z

.field private startX:F

.field private startY:F

.field final synthetic this$0:Lcom/magicloader/app/injected/MenuChip;

.field final synthetic val$slop:I

.field final synthetic val$store:Lcom/magicloader/app/injected/OptionStore;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/MenuChip;ILcom/magicloader/app/injected/OptionStore;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuChip$1;->this$0:Lcom/magicloader/app/injected/MenuChip;

    iput p2, p0, Lcom/magicloader/app/injected/MenuChip$1;->val$slop:I

    iput-object p3, p0, Lcom/magicloader/app/injected/MenuChip$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onTouch(Landroid/view/View;Landroid/view/MotionEvent;)Z
    .locals 7

    invoke-virtual {p2}, Landroid/view/MotionEvent;->getActionMasked()I

    move-result v0

    const/4 v1, 0x0

    const/4 v2, 0x1

    if-eqz v0, :cond_6

    if-eq v0, v2, :cond_4

    const/4 v3, 0x2

    if-eq v0, v3, :cond_1

    const/4 p0, 0x3

    if-eq v0, p0, :cond_0

    return v1

    :cond_0
    invoke-virtual {p1, v1}, Landroid/view/View;->setPressed(Z)V

    return v2

    :cond_1
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawX()F

    move-result v0

    iget v3, p0, Lcom/magicloader/app/injected/MenuChip$1;->downX:F

    sub-float/2addr v0, v3

    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawY()F

    move-result p2

    iget v3, p0, Lcom/magicloader/app/injected/MenuChip$1;->downY:F

    sub-float/2addr p2, v3

    iget-boolean v3, p0, Lcom/magicloader/app/injected/MenuChip$1;->dragging:Z

    if-nez v3, :cond_2

    float-to-double v3, v0

    float-to-double v5, p2

    invoke-static {v3, v4, v5, v6}, Ljava/lang/Math;->hypot(DD)D

    move-result-wide v3

    iget v5, p0, Lcom/magicloader/app/injected/MenuChip$1;->val$slop:I

    int-to-double v5, v5

    cmpl-double v3, v3, v5

    if-lez v3, :cond_2

    iput-boolean v2, p0, Lcom/magicloader/app/injected/MenuChip$1;->dragging:Z

    invoke-virtual {p1, v1}, Landroid/view/View;->setPressed(Z)V

    :cond_2
    iget-boolean v1, p0, Lcom/magicloader/app/injected/MenuChip$1;->dragging:Z

    if-eqz v1, :cond_3

    iget v1, p0, Lcom/magicloader/app/injected/MenuChip$1;->startX:F

    add-float/2addr v1, v0

    iget p0, p0, Lcom/magicloader/app/injected/MenuChip$1;->startY:F

    add-float/2addr p0, p2

    invoke-static {p1, v1, p0}, Lcom/magicloader/app/injected/MenuChip;->-$$Nest$smmove(Landroid/view/View;FF)V

    :cond_3
    return v2

    :cond_4
    invoke-virtual {p1, v1}, Landroid/view/View;->setPressed(Z)V

    iget-boolean p2, p0, Lcom/magicloader/app/injected/MenuChip$1;->dragging:Z

    if-eqz p2, :cond_5

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuChip$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p1}, Landroid/view/View;->getX()F

    move-result p2

    float-to-int p2, p2

    invoke-virtual {p1}, Landroid/view/View;->getY()F

    move-result p1

    float-to-int p1, p1

    invoke-virtual {p0, p2, p1}, Lcom/magicloader/app/injected/OptionStore;->saveChip(II)V

    goto :goto_0

    :cond_5
    invoke-virtual {p1}, Landroid/view/View;->performClick()Z

    :goto_0
    return v2

    :cond_6
    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawX()F

    move-result v0

    iput v0, p0, Lcom/magicloader/app/injected/MenuChip$1;->downX:F

    invoke-virtual {p2}, Landroid/view/MotionEvent;->getRawY()F

    move-result p2

    iput p2, p0, Lcom/magicloader/app/injected/MenuChip$1;->downY:F

    invoke-virtual {p1}, Landroid/view/View;->getX()F

    move-result p2

    iput p2, p0, Lcom/magicloader/app/injected/MenuChip$1;->startX:F

    invoke-virtual {p1}, Landroid/view/View;->getY()F

    move-result p2

    iput p2, p0, Lcom/magicloader/app/injected/MenuChip$1;->startY:F

    iput-boolean v1, p0, Lcom/magicloader/app/injected/MenuChip$1;->dragging:Z

    invoke-virtual {p1, v2}, Landroid/view/View;->setPressed(Z)V

    return v2
.end method
