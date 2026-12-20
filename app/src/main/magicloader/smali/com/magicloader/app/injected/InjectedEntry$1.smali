.class Lcom/magicloader/app/injected/InjectedEntry$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/MenuPanel$Actions;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/InjectedEntry;->addOverlay(Landroid/app/Activity;Lcom/magicloader/app/injected/OptionStore;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$capsule:Lcom/magicloader/app/injected/FpsCapsule;

.field final synthetic val$panel:[Lcom/magicloader/app/injected/MenuPanel;

.field final synthetic val$store:Lcom/magicloader/app/injected/OptionStore;


# direct methods
.method constructor <init>([Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/OptionStore;Lcom/magicloader/app/injected/FpsCapsule;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$panel:[Lcom/magicloader/app/injected/MenuPanel;

    iput-object p2, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    iput-object p3, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$capsule:Lcom/magicloader/app/injected/FpsCapsule;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public close()V
    .locals 1

    iget-object p0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$panel:[Lcom/magicloader/app/injected/MenuPanel;

    const/4 v0, 0x0

    aget-object p0, p0, v0

    invoke-virtual {p0}, Lcom/magicloader/app/injected/MenuPanel;->view()Landroid/view/View;

    move-result-object p0

    const/16 v0, 0x8

    invoke-virtual {p0, v0}, Landroid/view/View;->setVisibility(I)V

    return-void
.end method

.method public toggleFpsCapsule()V
    .locals 2

    iget-object v0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v0}, Lcom/magicloader/app/injected/OptionStore;->fpsCapsuleShown()Z

    move-result v1

    xor-int/lit8 v1, v1, 0x1

    invoke-virtual {v0, v1}, Lcom/magicloader/app/injected/OptionStore;->setFpsCapsuleShown(Z)V

    iget-object v0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$capsule:Lcom/magicloader/app/injected/FpsCapsule;

    iget-object p0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p0}, Lcom/magicloader/app/injected/OptionStore;->fpsCapsuleShown()Z

    move-result p0

    invoke-virtual {v0, p0}, Lcom/magicloader/app/injected/FpsCapsule;->setShown(Z)V

    return-void
.end method

.method public toggleSide()V
    .locals 2

    iget-object v0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {v0}, Lcom/magicloader/app/injected/OptionStore;->panelAtStart()Z

    move-result v1

    xor-int/lit8 v1, v1, 0x1

    invoke-virtual {v0, v1}, Lcom/magicloader/app/injected/OptionStore;->setPanelAtStart(Z)V

    iget-object v0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$panel:[Lcom/magicloader/app/injected/MenuPanel;

    const/4 v1, 0x0

    aget-object v0, v0, v1

    invoke-virtual {v0}, Lcom/magicloader/app/injected/MenuPanel;->view()Landroid/view/View;

    move-result-object v0

    iget-object p0, p0, Lcom/magicloader/app/injected/InjectedEntry$1;->val$panel:[Lcom/magicloader/app/injected/MenuPanel;

    aget-object p0, p0, v1

    invoke-virtual {p0}, Lcom/magicloader/app/injected/MenuPanel;->layout()Landroid/widget/FrameLayout$LayoutParams;

    move-result-object p0

    invoke-virtual {v0, p0}, Landroid/view/View;->setLayoutParams(Landroid/view/ViewGroup$LayoutParams;)V

    return-void
.end method
