.class public final synthetic Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/google/android/material/slider/Slider$OnChangeListener;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/MenuOption;

.field public final synthetic f$1:Landroid/widget/TextView;

.field public final synthetic f$2:Lcom/magicloader/app/injected/OptionRows$Listener;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;Lcom/magicloader/app/injected/OptionRows$Listener;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iput-object p2, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$1:Landroid/widget/TextView;

    iput-object p3, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$2:Lcom/magicloader/app/injected/OptionRows$Listener;

    return-void
.end method


# virtual methods
.method public final onValueChange(Lcom/google/android/material/slider/Slider;FZ)V
    .locals 6

    iget-object v0, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$0:Lcom/magicloader/app/injected/MenuOption;

    iget-object v1, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$1:Landroid/widget/TextView;

    iget-object v2, p0, Lcom/magicloader/app/injected/OptionRows$$ExternalSyntheticLambda5;->f$2:Lcom/magicloader/app/injected/OptionRows$Listener;

    move-object v3, p1

    move v4, p2

    move v5, p3

    invoke-static/range {v0 .. v5}, Lcom/magicloader/app/injected/OptionRows;->lambda$slider$1(Lcom/magicloader/app/injected/MenuOption;Landroid/widget/TextView;Lcom/magicloader/app/injected/OptionRows$Listener;Lcom/google/android/material/slider/Slider;FZ)V

    return-void
.end method
