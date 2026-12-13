.class Lcom/mojang/minecraftpe/MainActivity$10$3;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/mojang/minecraftpe/MainActivity$10;->updateShiftKeyState(I)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$1:Lcom/mojang/minecraftpe/MainActivity$10;

.field final synthetic val$i:I


# direct methods
.method constructor <init>(Lcom/mojang/minecraftpe/MainActivity$10;I)V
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

    iput-object p1, p0, Lcom/mojang/minecraftpe/MainActivity$10$3;->this$1:Lcom/mojang/minecraftpe/MainActivity$10;

    iput p2, p0, Lcom/mojang/minecraftpe/MainActivity$10$3;->val$i:I

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 1

    iget-object v0, p0, Lcom/mojang/minecraftpe/MainActivity$10$3;->this$1:Lcom/mojang/minecraftpe/MainActivity$10;

    iget-object v0, v0, Lcom/mojang/minecraftpe/MainActivity$10;->this$0:Lcom/mojang/minecraftpe/MainActivity;

    iget p0, p0, Lcom/mojang/minecraftpe/MainActivity$10$3;->val$i:I

    invoke-virtual {v0, p0}, Lcom/mojang/minecraftpe/MainActivity;->nativeShiftKeyPressed(I)V

    return-void
.end method
