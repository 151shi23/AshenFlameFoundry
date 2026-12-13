.class public final Lcom/magicloader/runtime/TextInputProxy;
.super Landroid/widget/EditText;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/runtime/TextInputProxy$Listener;
    }
.end annotation


# instance fields
.field private final listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

.field private muted:Z


# direct methods
.method static bridge synthetic -$$Nest$fgetlistener(Lcom/magicloader/runtime/TextInputProxy;)Lcom/magicloader/runtime/TextInputProxy$Listener;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/runtime/TextInputProxy;->listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    return-object p0
.end method

.method static bridge synthetic -$$Nest$fgetmuted(Lcom/magicloader/runtime/TextInputProxy;)Z
    .locals 0

    iget-boolean p0, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    return p0
.end method

.method public constructor <init>(Landroid/content/Context;Lcom/magicloader/runtime/TextInputProxy$Listener;)V
    .locals 0

    invoke-direct {p0, p1}, Landroid/widget/EditText;-><init>(Landroid/content/Context;)V

    iput-object p2, p0, Lcom/magicloader/runtime/TextInputProxy;->listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    const p1, 0x2000006

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setImeOptions(I)V

    new-instance p1, Lcom/magicloader/runtime/TextInputProxy$$ExternalSyntheticLambda0;

    invoke-direct {p1, p2}, Lcom/magicloader/runtime/TextInputProxy$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/runtime/TextInputProxy$Listener;)V

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setOnEditorActionListener(Landroid/widget/TextView$OnEditorActionListener;)V

    new-instance p1, Lcom/magicloader/runtime/TextInputProxy$1;

    invoke-direct {p1, p0, p2}, Lcom/magicloader/runtime/TextInputProxy$1;-><init>(Lcom/magicloader/runtime/TextInputProxy;Lcom/magicloader/runtime/TextInputProxy$Listener;)V

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->addTextChangedListener(Landroid/text/TextWatcher;)V

    return-void
.end method

.method static synthetic lambda$new$0(Lcom/magicloader/runtime/TextInputProxy$Listener;Landroid/widget/TextView;ILandroid/view/KeyEvent;)Z
    .locals 0

    const/4 p1, 0x6

    if-eq p2, p1, :cond_1

    const/4 p1, 0x5

    if-eq p2, p1, :cond_1

    if-eqz p3, :cond_0

    invoke-virtual {p3}, Landroid/view/KeyEvent;->getKeyCode()I

    move-result p1

    const/16 p2, 0x42

    if-ne p1, p2, :cond_0

    goto :goto_0

    :cond_0
    const/4 p0, 0x0

    return p0

    :cond_1
    :goto_0
    invoke-interface {p0}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onReturn()V

    const/4 p0, 0x1

    return p0
.end method


# virtual methods
.method public onCreateInputConnection(Landroid/view/inputmethod/EditorInfo;)Landroid/view/inputmethod/InputConnection;
    .locals 2

    invoke-super {p0, p1}, Landroid/widget/EditText;->onCreateInputConnection(Landroid/view/inputmethod/EditorInfo;)Landroid/view/inputmethod/InputConnection;

    move-result-object p1

    if-nez p1, :cond_0

    const/4 p0, 0x0

    return-object p0

    :cond_0
    new-instance v0, Lcom/magicloader/runtime/TextInputProxy$2;

    const/4 v1, 0x1

    invoke-direct {v0, p0, p1, v1}, Lcom/magicloader/runtime/TextInputProxy$2;-><init>(Lcom/magicloader/runtime/TextInputProxy;Landroid/view/inputmethod/InputConnection;Z)V

    return-object v0
.end method

.method public onKeyPreIme(ILandroid/view/KeyEvent;)Z
    .locals 2

    const/4 v0, 0x4

    if-ne p1, v0, :cond_0

    invoke-virtual {p2}, Landroid/view/KeyEvent;->getAction()I

    move-result v0

    const/4 v1, 0x1

    if-ne v0, v1, :cond_0

    iget-object p0, p0, Lcom/magicloader/runtime/TextInputProxy;->listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    invoke-interface {p0}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onBack()V

    return v1

    :cond_0
    invoke-super {p0, p1, p2}, Landroid/widget/EditText;->onKeyPreIme(ILandroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method

.method protected onSelectionChanged(II)V
    .locals 0

    invoke-super {p0, p1, p2}, Landroid/widget/EditText;->onSelectionChanged(II)V

    iget-object p2, p0, Lcom/magicloader/runtime/TextInputProxy;->listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    if-eqz p2, :cond_0

    iget-boolean p0, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    if-nez p0, :cond_0

    invoke-interface {p2, p1}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onCaret(I)V

    :cond_0
    return-void
.end method

.method public open(Ljava/lang/String;IZZ)V
    .locals 4

    const/4 v0, 0x1

    iput-boolean v0, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    const/4 v1, 0x0

    if-lez p2, :cond_0

    new-array v2, v0, [Landroid/text/InputFilter;

    new-instance v3, Landroid/text/InputFilter$LengthFilter;

    invoke-direct {v3, p2}, Landroid/text/InputFilter$LengthFilter;-><init>(I)V

    aput-object v3, v2, v1

    goto :goto_0

    :cond_0
    new-array v2, v1, [Landroid/text/InputFilter;

    :goto_0
    invoke-virtual {p0, v2}, Lcom/magicloader/runtime/TextInputProxy;->setFilters([Landroid/text/InputFilter;)V

    if-eqz p3, :cond_1

    const/4 v0, 0x2

    :cond_1
    if-eqz p4, :cond_2

    const/high16 p2, 0x20000

    goto :goto_1

    :cond_2
    const/high16 p2, 0x80000

    :goto_1
    or-int/2addr p2, v0

    invoke-virtual {p0, p2}, Lcom/magicloader/runtime/TextInputProxy;->setInputType(I)V

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setText(Ljava/lang/CharSequence;)V

    invoke-virtual {p0}, Lcom/magicloader/runtime/TextInputProxy;->length()I

    move-result p1

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setSelection(I)V

    iput-boolean v1, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    return-void
.end method

.method public replaceText(Ljava/lang/String;)V
    .locals 1

    const/4 v0, 0x1

    iput-boolean v0, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setText(Ljava/lang/CharSequence;)V

    invoke-virtual {p0}, Lcom/magicloader/runtime/TextInputProxy;->length()I

    move-result p1

    invoke-virtual {p0, p1}, Lcom/magicloader/runtime/TextInputProxy;->setSelection(I)V

    const/4 p1, 0x0

    iput-boolean p1, p0, Lcom/magicloader/runtime/TextInputProxy;->muted:Z

    return-void
.end method

.method public select(II)V
    .locals 2

    invoke-virtual {p0}, Lcom/magicloader/runtime/TextInputProxy;->length()I

    move-result v0

    invoke-static {p1, v0}, Ljava/lang/Math;->min(II)I

    move-result p1

    const/4 v1, 0x0

    invoke-static {v1, p1}, Ljava/lang/Math;->max(II)I

    move-result p1

    invoke-static {p2, v0}, Ljava/lang/Math;->min(II)I

    move-result p2

    invoke-static {v1, p2}, Ljava/lang/Math;->max(II)I

    move-result p2

    invoke-virtual {p0, p1, p2}, Lcom/magicloader/runtime/TextInputProxy;->setSelection(II)V

    return-void
.end method
