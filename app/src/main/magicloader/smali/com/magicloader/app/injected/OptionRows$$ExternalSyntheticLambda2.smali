.class public final synthetic Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/widget/RadioGroup$OnCheckedChangeListener;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/MenuOption;

.field public final synthetic f$1:[I

.field public final synthetic f$2:Lcom/magicloader/app/injected/OptionRows$Listener;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iput-object p2, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$1:[I

    iput-object p3, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$2:Lcom/magicloader/app/injected/OptionRows$Listener;

    return-void
.end method


# virtual methods
.method public final onCheckedChanged(Landroid/widget/RadioGroup;I)V
    .locals 2

    iget-object v0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iget-object v1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$1:[I

    iget-object p0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda2;->f$2:Lcom/magicloader/app/injected/OptionRows$Listener;

    invoke-static {v0, v1, p0, p1, p2}, Lcom/magicloader/app/injected/OptionRows;->lambda$choiceList$5(Lcom/magicloader/app/injected/MenuOption;[ILcom/magicloader/app/injected/OptionRows$Listener;Landroid/widget/RadioGroup;I)V

    return-void
.end method
