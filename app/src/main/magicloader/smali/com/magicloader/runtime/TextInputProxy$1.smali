.class Lcom/magicloader/runtime/TextInputProxy$1;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/text/TextWatcher;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/runtime/TextInputProxy;-><init>(Landroid/content/Context;Lcom/magicloader/runtime/TextInputProxy$Listener;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/runtime/TextInputProxy;

.field final synthetic val$listener:Lcom/magicloader/runtime/TextInputProxy$Listener;


# direct methods
.method constructor <init>(Lcom/magicloader/runtime/TextInputProxy;Lcom/magicloader/runtime/TextInputProxy$Listener;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010
        }
        names = {
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/runtime/TextInputProxy$1;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    iput-object p2, p0, Lcom/magicloader/runtime/TextInputProxy$1;->val$listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public afterTextChanged(Landroid/text/Editable;)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/runtime/TextInputProxy$1;->this$0:Lcom/magicloader/runtime/TextInputProxy;

    invoke-static {v0}, Lcom/magicloader/runtime/TextInputProxy;->-$$Nest$fgetmuted(Lcom/magicloader/runtime/TextInputProxy;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object p0, p0, Lcom/magicloader/runtime/TextInputProxy$1;->val$listener:Lcom/magicloader/runtime/TextInputProxy$Listener;

    invoke-virtual {p1}, Ljava/lang/Object;->toString()Ljava/lang/String;

    move-result-object p1

    invoke-interface {p0, p1}, Lcom/magicloader/runtime/TextInputProxy$Listener;->onText(Ljava/lang/String;)V

    :cond_0
    return-void
.end method

.method public beforeTextChanged(Ljava/lang/CharSequence;III)V
    .locals 0

    return-void
.end method

.method public onTextChanged(Ljava/lang/CharSequence;III)V
    .locals 0

    return-void
.end method
