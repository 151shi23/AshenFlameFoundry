.class Lcom/magicloader/app/injected/MenuContent$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/magicloader/app/injected/OptionRows$Listener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/MenuContent;->rowListener()Lcom/magicloader/app/injected/OptionRows$Listener;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/app/injected/MenuContent;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/MenuContent;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onChanged(Lcom/magicloader/app/injected/MenuOption;)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$fgethost(Lcom/magicloader/app/injected/MenuContent;)Lcom/magicloader/app/injected/MenuContent$Host;

    move-result-object v0

    invoke-interface {v0, p1}, Lcom/magicloader/app/injected/MenuContent$Host;->apply(Lcom/magicloader/app/injected/MenuOption;)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$mrefreshVisibility(Lcom/magicloader/app/injected/MenuContent;)V

    return-void
.end method

.method public onPeek(Z)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$fgethost(Lcom/magicloader/app/injected/MenuContent;)Lcom/magicloader/app/injected/MenuContent$Host;

    move-result-object p0

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/MenuContent$Host;->peek(Z)V

    return-void
.end method

.method public onReset(Lcom/magicloader/app/injected/MenuOption;)V
    .locals 1

    iget v0, p1, Lcom/magicloader/app/injected/MenuOption;->defaultValue:F

    iput v0, p1, Lcom/magicloader/app/injected/MenuOption;->value:F

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$fgethost(Lcom/magicloader/app/injected/MenuContent;)Lcom/magicloader/app/injected/MenuContent$Host;

    move-result-object v0

    invoke-interface {v0, p1}, Lcom/magicloader/app/injected/MenuContent$Host;->apply(Lcom/magicloader/app/injected/MenuOption;)V

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$fgethost(Lcom/magicloader/app/injected/MenuContent;)Lcom/magicloader/app/injected/MenuContent$Host;

    move-result-object v0

    invoke-interface {v0, p1}, Lcom/magicloader/app/injected/MenuContent$Host;->forget(Lcom/magicloader/app/injected/MenuOption;)V

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuContent$1;->this$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-static {p0}, Lcom/magicloader/app/injected/MenuContent;->-$$Nest$fgetgroup(Lcom/magicloader/app/injected/MenuContent;)Ljava/lang/String;

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/MenuContent;->show(Ljava/lang/String;)V

    return-void
.end method
