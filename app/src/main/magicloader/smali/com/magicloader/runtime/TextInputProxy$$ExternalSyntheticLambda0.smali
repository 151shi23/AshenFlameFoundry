.class public final synthetic Lcom/magicloader/runtime/TextInputProxy$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/widget/TextView$OnEditorActionListener;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/runtime/TextInputProxy$Listener;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/runtime/TextInputProxy$Listener;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/runtime/TextInputProxy$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/runtime/TextInputProxy$Listener;

    return-void
.end method


# virtual methods
.method public final onEditorAction(Landroid/widget/TextView;ILandroid/view/KeyEvent;)Z
    .locals 0

    iget-object p0, p0, Lcom/magicloader/runtime/TextInputProxy$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/runtime/TextInputProxy$Listener;

    invoke-static {p0, p1, p2, p3}, Lcom/magicloader/runtime/TextInputProxy;->lambda$new$0(Lcom/magicloader/runtime/TextInputProxy$Listener;Landroid/widget/TextView;ILandroid/view/KeyEvent;)Z

    move-result p0

    return p0
.end method
