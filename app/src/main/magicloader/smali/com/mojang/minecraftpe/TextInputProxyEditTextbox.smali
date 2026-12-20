.class public Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;
.super Landroidx/appcompat/widget/AppCompatEditText;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;,
        Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEInputConnection;,
        Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;
    }
.end annotation


# instance fields
.field private allowedLength:I

.field private mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;


# direct methods
.method static bridge synthetic -$$Nest$fgetmcpeKeyWatcher(Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;)Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;
    .locals 0

    iget-object p0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;

    return-object p0
.end method

.method public constructor <init>(Landroid/content/Context;)V
    .locals 1

    invoke-direct {p0, p1}, Landroidx/appcompat/widget/AppCompatEditText;-><init>(Landroid/content/Context;)V

    new-instance p1, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;

    const/4 v0, 0x0

    invoke-direct {p1, v0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;-><init>(Lcom/mojang/minecraftpe/TextInputProxyEditTextbox-IA;)V

    invoke-virtual {p0, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->setMovementMethod(Landroid/text/method/MovementMethod;)V

    return-void
.end method

.method private createSingleLineFilter()Landroid/text/InputFilter;
    .locals 0

    new-instance p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$$ExternalSyntheticLambda1;

    invoke-direct {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$$ExternalSyntheticLambda1;-><init>()V

    return-object p0
.end method

.method private createUnicodeSpaceFilter()Landroid/text/InputFilter;
    .locals 0

    new-instance p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$$ExternalSyntheticLambda0;

    invoke-direct {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$$ExternalSyntheticLambda0;-><init>()V

    return-object p0
.end method

.method static synthetic lambda$createSingleLineFilter$0(Ljava/lang/CharSequence;IILandroid/text/Spanned;II)Ljava/lang/CharSequence;
    .locals 0

    move p3, p1

    :goto_0
    if-ge p3, p2, :cond_1

    invoke-interface {p0, p3}, Ljava/lang/CharSequence;->charAt(I)C

    move-result p4

    const/16 p5, 0xa

    if-ne p4, p5, :cond_0

    invoke-interface {p0, p1, p3}, Ljava/lang/CharSequence;->subSequence(II)Ljava/lang/CharSequence;

    move-result-object p0

    return-object p0

    :cond_0
    add-int/lit8 p3, p3, 0x1

    goto :goto_0

    :cond_1
    const/4 p0, 0x0

    return-object p0
.end method

.method static synthetic lambda$createUnicodeSpaceFilter$1(Ljava/lang/CharSequence;IILandroid/text/Spanned;II)Ljava/lang/CharSequence;
    .locals 2

    const/4 p3, 0x0

    move p4, p1

    move-object p5, p3

    :goto_0
    if-ge p4, p2, :cond_2

    invoke-interface {p0, p4}, Ljava/lang/CharSequence;->charAt(I)C

    move-result v0

    const/16 v1, 0x3000

    if-ne v0, v1, :cond_1

    if-nez p5, :cond_0

    new-instance p5, Ljava/lang/StringBuilder;

    invoke-direct {p5, p0}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/CharSequence;)V

    :cond_0
    const/16 v0, 0x20

    invoke-virtual {p5, p4, v0}, Ljava/lang/StringBuilder;->setCharAt(IC)V

    :cond_1
    add-int/lit8 p4, p4, 0x1

    goto :goto_0

    :cond_2
    if-eqz p5, :cond_3

    invoke-virtual {p5, p1, p2}, Ljava/lang/StringBuilder;->subSequence(II)Ljava/lang/CharSequence;

    move-result-object p0

    return-object p0

    :cond_3
    return-object p3
.end method


# virtual methods
.method public onCreateInputConnection(Landroid/view/inputmethod/EditorInfo;)Landroid/view/inputmethod/InputConnection;
    .locals 2

    invoke-super {p0, p1}, Landroidx/appcompat/widget/AppCompatEditText;->onCreateInputConnection(Landroid/view/inputmethod/EditorInfo;)Landroid/view/inputmethod/InputConnection;

    move-result-object p1

    if-nez p1, :cond_0

    const/4 p0, 0x0

    return-object p0

    :cond_0
    new-instance v0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEInputConnection;

    const/4 v1, 0x1

    invoke-direct {v0, p0, p1, v1, p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEInputConnection;-><init>(Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;Landroid/view/inputmethod/InputConnection;ZLcom/mojang/minecraftpe/TextInputProxyEditTextbox;)V

    return-object v0
.end method

.method public onKeyDown(ILandroid/view/KeyEvent;)Z
    .locals 1

    invoke-virtual {p0, p1, p2}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->onKeyShortcut(ILandroid/view/KeyEvent;)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    invoke-super {p0, p1, p2}, Landroidx/appcompat/widget/AppCompatEditText;->onKeyDown(ILandroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method

.method public onKeyPreIme(ILandroid/view/KeyEvent;)Z
    .locals 2

    iget-object v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;

    if-eqz v0, :cond_1

    const/4 v0, 0x4

    if-ne p1, v0, :cond_0

    invoke-virtual {p2}, Landroid/view/KeyEvent;->getAction()I

    move-result v0

    const/4 v1, 0x1

    if-ne v0, v1, :cond_0

    iget-object p0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;

    invoke-interface {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;->onBackKeyPressed()Z

    move-result p0

    return p0

    :cond_0
    iget-object v0, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;

    invoke-virtual {p2}, Landroid/view/KeyEvent;->isShiftPressed()Z

    move-result v1

    invoke-interface {v0, v1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;->updateShiftKeyState(I)V

    :cond_1
    invoke-super {p0, p1, p2}, Landroidx/appcompat/widget/AppCompatEditText;->onKeyPreIme(ILandroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method

.method protected onSelectionChanged(II)V
    .locals 0

    invoke-super {p0, p1, p2}, Landroidx/appcompat/widget/AppCompatEditText;->onSelectionChanged(II)V

    invoke-virtual {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->getMovementMethod()Landroid/text/method/MovementMethod;

    move-result-object p1

    instance-of p1, p1, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;

    if-eqz p1, :cond_0

    invoke-virtual {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->getMovementMethod()Landroid/text/method/MovementMethod;

    move-result-object p0

    check-cast p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;

    invoke-virtual {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$LogicalLineMovementMethod;->onSelectionChanged()V

    :cond_0
    return-void
.end method

.method public setOnMCPEKeyWatcher(Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;)V
    .locals 0

    iput-object p1, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->mcpeKeyWatcher:Lcom/mojang/minecraftpe/TextInputProxyEditTextbox$MCPEKeyWatcher;

    return-void
.end method

.method public updateFilters(IZ)V
    .locals 2

    iput p1, p0, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->allowedLength:I

    new-instance v0, Ljava/util/ArrayList;

    invoke-direct {v0}, Ljava/util/ArrayList;-><init>()V

    if-lez p1, :cond_0

    new-instance v1, Landroid/text/InputFilter$LengthFilter;

    invoke-direct {v1, p1}, Landroid/text/InputFilter$LengthFilter;-><init>(I)V

    invoke-interface {v0, v1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_0
    if-eqz p2, :cond_1

    invoke-direct {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->createSingleLineFilter()Landroid/text/InputFilter;

    move-result-object p1

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    :cond_1
    invoke-direct {p0}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->createUnicodeSpaceFilter()Landroid/text/InputFilter;

    move-result-object p1

    invoke-interface {v0, p1}, Ljava/util/List;->add(Ljava/lang/Object;)Z

    const/4 p1, 0x0

    new-array p1, p1, [Landroid/text/InputFilter;

    invoke-interface {v0, p1}, Ljava/util/List;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object p1

    check-cast p1, [Landroid/text/InputFilter;

    invoke-virtual {p0, p1}, Lcom/mojang/minecraftpe/TextInputProxyEditTextbox;->setFilters([Landroid/text/InputFilter;)V

    return-void
.end method
