.class Lcom/magicloader/runtime/TextInputProxy$2;
.super Landroid/view/inputmethod/InputConnectionWrapper;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/runtime/TextInputProxy;->onCreateInputConnection(Landroid/view/inputmethod/EditorInfo;)Landroid/view/inputmethod/InputConnection;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/runtime/TextInputProxy;


# direct methods
.method constructor <init>(Lcom/magicloader/runtime/TextInputProxy;Landroid/view/inputmethod/InputConnection;Z)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x0,
            0x0
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/runtime/TextInputProxy$2;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-direct {p0, p2, p3}, Landroid/view/inputmethod/InputConnectionWrapper;-><init>(Landroid/view/inputmethod/InputConnection;Z)V

    return-void
.end method


# virtual methods
.method public deleteSurroundingText(II)Z
    .locals 1

    iget-object v0, p0, Lcom/magicloader/runtime/TextInputProxy$2;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-virtual {v0}, Lcom/magicloader/runtime/TextInputProxy;->length()I

    move-result v0

    if-nez v0, :cond_0

    if-lez p1, :cond_0

    iget-object v0, p0, Lcom/magicloader/runtime/TextInputProxy$2;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-static {v0}, Lcom/magicloader/runtime/TextInputProxy;->-$$Nest$fgetlistener(Lcom/magicloader/runtime/TextInputProxy;)Lcom/magicloader/runtime/TextInputProxy$Listener;

    move-result-object v0

    invoke-interface {v0}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onDeleteWhenEmpty()V

    :cond_0
    invoke-super {p0, p1, p2}, Landroid/view/inputmethod/InputConnectionWrapper;->deleteSurroundingText(II)Z

    move-result p0

    return p0
.end method

.method public sendKeyEvent(Landroid/view/KeyEvent;)Z
    .locals 2

    iget-object v0, p0, Lcom/magicloader/runtime/TextInputProxy$2;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-virtual {v0}, Lcom/magicloader/runtime/TextInputProxy;->length()I

    move-result v0

    if-nez v0, :cond_0

    invoke-virtual {p1}, Landroid/view/KeyEvent;->getAction()I

    move-result v0

    if-nez v0, :cond_0

    invoke-virtual {p1}, Landroid/view/KeyEvent;->getKeyCode()I

    move-result v0

    const/16 v1, 0x43

    if-ne v0, v1, :cond_0

    iget-object v0, p0, Lcom/magicloader/runtime/TextInputProxy$2;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-static {v0}, Lcom/magicloader/runtime/TextInputProxy;->-$$Nest$fgetlistener(Lcom/magicloader/runtime/TextInputProxy;)Lcom/magicloader/runtime/TextInputProxy$Listener;

    move-result-object v0

    invoke-interface {v0}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onDeleteWhenEmpty()V

    :cond_0
    invoke-super {p0, p1}, Landroid/view/inputmethod/InputConnectionWrapper;->sendKeyEvent(Landroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method
