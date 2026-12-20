.class public final synthetic Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/widget/CompoundButton$OnCheckedChangeListener;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/MenuOption;

.field public final synthetic f$1:Lcom/magicloader/app/injected/OptionRows$Listener;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iput-object p2, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;->f$1:Lcom/magicloader/app/injected/OptionRows$Listener;

    return-void
.end method


# virtual methods
.method public final onCheckedChanged(Landroid/widget/CompoundButton;Z)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iget-object p0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda0;->f$1:Lcom/magicloader/app/injected/OptionRows$Listener;

    invoke-static {v0, p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->lambda$toggle$2(Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;Landroid/widget/CompoundButton;Z)V

    return-void
.end method
