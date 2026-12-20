.class public final synthetic Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda7;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/MenuContent;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/MenuContent;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda7;->f$0:Lcom/magicloader/app/injected/MenuContent;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuPanel$$ExternalSyntheticLambda7;->f$0:Lcom/magicloader/app/injected/MenuContent;

    invoke-virtual {p0}, Lcom/magicloader/app/injected/MenuContent;->resetGroup()V

    return-void
.end method
