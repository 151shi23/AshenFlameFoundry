.class Lcom/magicloader/app/injected/MenuPanel$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/MenuContent$Host;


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

.field final synthetic val$store:Lcom/magicloader/app/injected/OptionStore;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/MenuPanel;Lcom/magicloader/app/injected/OptionStore;)V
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

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel$1;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuPanel$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public apply(Lcom/magicloader/app/injected/MenuOption;)V
    .locals 2

    iget-object v0, p1, Lcom/magicloader/app/injected/MenuOption;->id:Ljava/lang/String;

    iget v1, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    invoke-static {v0, v1}, Lcom/magicloader/app/injected/NativeBridge;->setOption(Ljava/lang/String;F)Z

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/OptionStore;->save(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method public forget(Lcom/magicloader/app/injected/MenuOption;)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$1;->val$store:Lcom/magicloader/app/injected/OptionStore;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/OptionStore;->forget(Lcom/magicloader/app/injected/MenuOption;)V

    return-void
.end method

.method public peek(Z)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel$1;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    invoke-static {v0, p1}, Lcom/magicloader/app/injected/MenuPanel;->-$$Nest$fputpeeking(Lcom/magicloader/app/injected/MenuPanel;Z)V

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuPanel$1;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuPanel;->-$$Nest$fgetroot(Lcom/magicloader/app/injected/MenuPanel;)Lcom/google/android/material/card/MaterialCardView;

    move-result-object v0

    if-eqz p1, :cond_0

    const/high16 p1, 0x3e800000    # 0.25f

    goto :goto_0

    :cond_0
    const/high16 p1, 0x3f800000    # 1.0f

    :goto_0
    invoke-virtual {v0, p1}, Lcom/google/android/material/card/MaterialCardView;->setAlpha(F)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$1;->this$0:Lcom/magicloader/app/injected/MenuPanel;

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuPanel;->-$$Nest$msyncGlass(Lcom/magicloader/app/injected/MenuPanel;)V

    return-void
.end method
