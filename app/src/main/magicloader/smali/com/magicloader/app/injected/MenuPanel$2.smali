.class Lcom/magicloader/app/injected/MenuPanel$2;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/MenuHeader$Actions;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/MenuPanel;-><init>(Landroid/app/Activity;Landroid/content/Context;Lcom/magicloader/app/injected/OptionStore;Ljava/util/List;Lcom/magicloader/app/injected/MenuPanel$Actions;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/app/injected/MenuPanel;

.field final synthetic val$actions:Lcom/magicloader/app/injected/MenuPanel$Actions;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/MenuPanel$Actions;)V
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

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel$2;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuPanel$2;->val$actions:Lcom/magicloader/app/injected/MenuPanel$Actions;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public close()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$2;->val$actions:Lcom/magicloader/app/injected/MenuPanel$Actions;

    invoke-interface {p0}, Lcom/magicloader/app/injected/MenuPanel$Actions;->close()V

    return-void
.end method

.method public resetAll()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$2;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuPanel;->-$$Nest$fgetresetBar(Lcom/magicloader/app/injected/MenuPanel;)Lcom/magicloader/app/injected/ResetBar;

    move-result-object p0

    invoke-virtual {p0}, Lcom/magicloader/app/injected/ResetBar;->ask()V

    return-void
.end method

.method public toggleFpsCapsule()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$2;->val$actions:Lcom/magicloader/app/injected/MenuPanel$Actions;

    invoke-interface {p0}, Lcom/magicloader/app/injected/MenuPanel$Actions;->toggleFpsCapsule()V

    return-void
.end method

.method public toggleSide()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$2;->val$actions:Lcom/magicloader/app/injected/MenuPanel$Actions;

    invoke-interface {p0}, Lcom/magicloader/app/injected/MenuPanel$Actions;->toggleSide()V

    return-void
.end method
