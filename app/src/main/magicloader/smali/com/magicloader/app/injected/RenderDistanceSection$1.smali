.class Lcom/magicloader/app/injected/RenderDistanceSection$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/google/android/material/slider/Slider$OnSliderTouchListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/RenderDistanceSection;->show()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/app/injected/RenderDistanceSection;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/RenderDistanceSection;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection$1;->this$0:Lcom/magicloader/app/injected/RenderDistanceSection;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onStartTrackingTouch(Lcom/google/android/material/slider/Slider;)V
    .locals 0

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

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/RenderDistanceSection$1;->onStartTrackingTouch(Lcom/google/android/material/slider/Slider;)V

    return-void
.end method

.method public onStopTrackingTouch(Lcom/google/android/material/slider/Slider;)V
    .locals 1

    iget-object p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection$1;->this$0:Lcom/magicloader/app/injected/RenderDistanceSection;

    invoke-static {p1}, Lcom/magicloader/app/injected/RenderDistanceSection;->-$$Nest$fgetchosen(Lcom/magicloader/app/injected/RenderDistanceSection;)I

    move-result v0

    invoke-static {p1, v0}, Lcom/magicloader/app/injected/RenderDistanceSection;->-$$Nest$msave(Lcom/magicloader/app/injected/RenderDistanceSection;I)V

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection$1;->this$0:Lcom/magicloader/app/injected/RenderDistanceSection;

    invoke-static {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->-$$Nest$mshow(Lcom/magicloader/app/injected/RenderDistanceSection;)V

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

    invoke-virtual {p0, p1}, Lcom/magicloader/app/injected/RenderDistanceSection$1;->onStopTrackingTouch(Lcom/google/android/material/slider/Slider;)V

    return-void
.end method
