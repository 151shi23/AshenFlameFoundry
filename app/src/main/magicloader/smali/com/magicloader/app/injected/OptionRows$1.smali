.class Lcom/magicloader/app/injected/OptionRows$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/google/android/material/slider/Slider$OnSliderTouchListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/OptionRows;->slider(Landroid/content/Context;Lcom/magicloader/app/injected/MenuOption;Lcom/magicloader/app/injected/OptionRows$Listener;)Landroid/view/View;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic val$listener:Lcom/magicloader/app/injected/OptionRows$Listener;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/OptionRows$Listener;)V
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/OptionRows$1;->val$listener:Lcom/magicloader/app/injected/OptionRows$Listener;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onStartTrackingTouch(Lcom/google/android/material/slider/Slider;)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/OptionRows$1;->val$listener:Lcom/magicloader/app/injected/OptionRows$Listener;

    const/4 p1, 0x1

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/OptionRows$Listener;->onPeek(Z)V

    return-void
.end method

.method public bridge synthetic onStartTrackingTouch(Ljava/lang/Object;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    check-cast p1, Lcom/google/android/material/slider/Slider;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/OptionRows$1;->onStartTrackingTouch(Lcom/google/android/material/slider/Slider;)V

    return-void
.end method

.method public onStopTrackingTouch(Lcom/google/android/material/slider/Slider;)V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/OptionRows$1;->val$listener:Lcom/magicloader/app/injected/OptionRows$Listener;

    const/4 p1, 0x0

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/OptionRows$Listener;->onPeek(Z)V

    return-void
.end method

.method public bridge synthetic onStopTrackingTouch(Ljava/lang/Object;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    check-cast p1, Lcom/google/android/material/slider/Slider;

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/OptionRows$1;->onStopTrackingTouch(Lcom/google/android/material/slider/Slider;)V

    return-void
.end method
