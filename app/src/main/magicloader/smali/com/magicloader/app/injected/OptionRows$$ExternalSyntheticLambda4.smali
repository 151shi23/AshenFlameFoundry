.class public final synthetic Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/view/View$OnLongClickListener;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/OptionRows$Listener;

.field public final synthetic f$1:Lcom/magicloader/app/injected/MenuOption;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/magicloader/app/injected/MenuOption;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;->f$0:Lcom/magicloader/app/injected/OptionRows$Listener;

    iput-object p2, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;->f$1:Lcom/magicloader/app/injected/MenuOption;

    return-void
.end method


# virtual methods
.method public final onLongClick(Landroid/view/View;)Z
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;->f$0:Lcom/magicloader/app/injected/OptionRows$Listener;

    iget-object p0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda4;->f$1:Lcom/magicloader/app/injected/MenuOption;

    invoke-static {v0, p0, p1}, Lcom/magicloader/app/injected/OptionRows;->lambda$create$0(Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/magicloader/app/injected/MenuOption;Landroid/view/View;)Z

    move-result p0

    return p0
.end method
