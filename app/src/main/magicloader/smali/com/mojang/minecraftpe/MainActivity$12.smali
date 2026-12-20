.class Lcom/mojang/minecraftpe/MainActivity$12;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/mojang/minecraftpe/MainActivity;->showKeyboard(Ljava/lang/String;IZZZ)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/mojang/minecraftpe/MainActivity;

.field final synthetic val$i:I

.field final synthetic val$str:Ljava/lang/String;

.field final synthetic val$z:Z

.field final synthetic val$z2:Z

.field final synthetic val$z3:Z


# direct methods
.method constructor <init>(Lcom/mojang/minecraftpe/MainActivity;Ljava/lang/String;IZZZ)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010,
            0x1010,
            0x1010,
            0x1010,
            0x1010
        }
        names = {
            null,
            null,
            null,
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/mojang/minecraftpe/MainActivity$12;->this$0:Lcom/mojang/minecraftpe/MainActivity;

    iput-object p2, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$str:Ljava/lang/String;

    iput p3, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$i:I

    iput-boolean p4, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z:Z

    iput-boolean p5, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z2:Z

    iput-boolean p6, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z3:Z

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public run()V
    .locals 6

    iget-object v0, p0, Lcom/mojang/minecraftpe/MainActivity$12;->this$0:Lcom/mojang/minecraftpe/MainActivity;

    iget-object v1, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$str:Ljava/lang/String;

    iget v2, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$i:I

    iget-boolean v3, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z:Z

    iget-boolean v4, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z2:Z

    iget-boolean v5, p0, Lcom/mojang/minecraftpe/MainActivity$12;->val$z3:Z

    invoke-virtual/range {v0 .. v5}, Lcom/mojang/minecraftpe/MainActivity;->setupKeyboardViews(Ljava/lang/String;IZZZ)V

    return-void
.end method
