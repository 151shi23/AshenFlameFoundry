.class Lcom/mojang/minecraftpe/platforms/Platform19$1;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/view/View$OnSystemUiVisibilityChangeListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/mojang/minecraftpe/platforms/Platform19;->onAppStart(Landroid/view/View;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/mojang/minecraftpe/platforms/Platform19;


# direct methods
.method constructor <init>(Lcom/mojang/minecraftpe/platforms/Platform19;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010
        }
        names = {
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/mojang/minecraftpe/platforms/Platform19$1;->this$0:Lcom/mojang/minecraftpe/platforms/Platform19;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onSystemUiVisibilityChange(I)V
    .locals 2

    iget-object p1, p0, Lcom/mojang/minecraftpe/platforms/Platform19$1;->this$0:Lcom/mojang/minecraftpe/platforms/Platform19;

    invoke-static {p1}, Lcom/mojang/minecraftpe/platforms/Platform19;->-$$Nest$fgeteventHandler(Lcom/mojang/minecraftpe/platforms/Platform19;)Landroid/os/Handler;

    move-result-object p1

    iget-object p0, p0, Lcom/mojang/minecraftpe/platforms/Platform19$1;->this$0:Lcom/mojang/minecraftpe/platforms/Platform19;

    invoke-static {p0}, Lcom/mojang/minecraftpe/platforms/Platform19;->-$$Nest$fgetdecorViewSettings(Lcom/mojang/minecraftpe/platforms/Platform19;)Ljava/lang/Runnable;

    move-result-object p0

    const-wide/16 v0, 0x1f4

    invoke-virtual {p1, p0, v0, v1}, Landroid/os/Handler;->postDelayed(Ljava/lang/Runnable;J)Z

    return-void
.end method
