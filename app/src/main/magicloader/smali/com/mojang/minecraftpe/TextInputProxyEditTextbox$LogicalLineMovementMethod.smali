.class Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;
.super Landroid/text/method/ArrowKeyMovementMethod;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0xa
    name = "LogicalLineMovementMethod"
.end annotation


# instance fields
.field private idealColumn:I

.field private navigatingVertically:Z


# direct methods
.method private constructor <init>()V
    .locals 1

    invoke-direct {p0}, Landroid/text/method/ArrowKeyMovementMethod;-><init>()V

    const/4 v0, -0x1

    iput v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->idealColumn:I

    const/4 v0, 0x0

    iput-boolean v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    return-void
.end method

.method synthetic constructor <init>(Lcom/mojang/minecraftpe/TextInputProxyEditTextbox-IA;)V
    .locals 0

    invoke-direct {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;-><init>()V

    return-void
.end method

.method private ensureIdealColumn(Ljava/lang/CharSequence;I)I
    .locals 1

    iget v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->idealColumn:I

    if-gez v0, :cond_0

    invoke-direct {p0, p1, p2}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getColumn(Ljava/lang/CharSequence;I)I

    move-result p1

    iput p1, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->idealColumn:I

    :cond_0
    iget p0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->idealColumn:I

    return p0
.end method

.method private getColumn(Ljava/lang/CharSequence;I)I
    .locals 0

    invoke-direct {p0, p1, p2}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getLineStart(Ljava/lang/CharSequence;I)I

    move-result p0

    sub-int/2addr p2, p0

    return p2
.end method

.method private getLineEnd(Ljava/lang/CharSequence;I)I
    .locals 0

    const/16 p0, 0xa

    invoke-static {p1, p0, p2}, Landroid/text/TextUtils;->indexOf(Ljava/lang/CharSequence;CI)I

    move-result p0

    if-ltz p0, :cond_0

    return p0

    :cond_0
    invoke-interface {p1}, Ljava/lang/CharSequence;->length()I

    move-result p0

    return p0
.end method

.method private getLineStart(Ljava/lang/CharSequence;I)I
    .locals 0

    add-int/lit8 p2, p2, -0x1

    const/16 p0, 0xa

    invoke-static {p1, p0, p2}, Landroid/text/TextUtils;->lastIndexOf(Ljava/lang/CharSequence;CI)I

    move-result p0

    if-ltz p0, :cond_0

    add-int/lit8 p0, p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method static isSelecting(Landroid/text/Spannable;)Z
    .locals 1

    const/4 v0, 0x1

    invoke-static {p0, v0}, Landroid/text/method/MetaKeyKeyListener;->getMetaState(Ljava/lang/CharSequence;I)I

    move-result p0

    if-eqz p0, :cond_0

    return v0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method private move(Landroid/text/Spannable;I)V
    .locals 0

    invoke-static {p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->isSelecting(Landroid/text/Spannable;)Z

    move-result p0

    if-eqz p0, :cond_0

    invoke-static {p1, p2}, Landroid/text/Selection;->extendSelection(Landroid/text/Spannable;I)V

    return-void

    :cond_0
    invoke-static {p1, p2}, Landroid/text/Selection;->setSelection(Landroid/text/Spannable;I)V

    return-void
.end method


# virtual methods
.method protected down(Landroid/widget/TextView;Landroid/text/Spannable;)Z
    .locals 4

    invoke-static {p2}, Landroid/text/Selection;->getSelectionEnd(Ljava/lang/CharSequence;)I

    move-result p1

    invoke-direct {p0, p2, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getLineEnd(Ljava/lang/CharSequence;I)I

    move-result v0

    invoke-interface {p2}, Landroid/text/Spannable;->length()I

    move-result v1

    const/4 v2, 0x0

    if-lt v0, v1, :cond_0

    return v2

    :cond_0
    const/4 v1, 0x1

    add-int/2addr v0, v1

    invoke-direct {p0, p2, v0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getLineEnd(Ljava/lang/CharSequence;I)I

    move-result v3

    invoke-direct {p0, p2, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->ensureIdealColumn(Ljava/lang/CharSequence;I)I

    move-result p1

    sub-int/2addr v3, v0

    invoke-static {p1, v3}, Ljava/lang/Math;->min(II)I

    move-result p1

    add-int/2addr v0, p1

    iput-boolean v1, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    invoke-direct {p0, p2, v0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->move(Landroid/text/Spannable;I)V

    iput-boolean v2, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    return v1
.end method

.method onSelectionChanged()V
    .locals 1

    iget-boolean v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    if-nez v0, :cond_0

    const/4 v0, -0x1

    iput v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->idealColumn:I

    :cond_0
    return-void
.end method

.method protected up(Landroid/widget/TextView;Landroid/text/Spannable;)Z
    .locals 4

    invoke-static {p2}, Landroid/text/Selection;->getSelectionEnd(Ljava/lang/CharSequence;)I

    move-result p1

    invoke-direct {p0, p2, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getLineStart(Ljava/lang/CharSequence;I)I

    move-result v0

    const/4 v1, 0x0

    if-nez v0, :cond_0

    return v1

    :cond_0
    const/4 v2, 0x1

    sub-int/2addr v0, v2

    invoke-direct {p0, p2, v0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->getLineStart(Ljava/lang/CharSequence;I)I

    move-result v3

    invoke-direct {p0, p2, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->ensureIdealColumn(Ljava/lang/CharSequence;I)I

    move-result p1

    sub-int/2addr v0, v3

    invoke-static {p1, v0}, Ljava/lang/Math;->min(II)I

    move-result p1

    add-int/2addr v3, p1

    iput-boolean v2, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    invoke-direct {p0, p2, v3}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->move(Landroid/text/Spannable;I)V

    iput-boolean v1, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->navigatingVertically:Z

    return v2
.end method
