.class public final synthetic Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Ljava/lang/Runnable;

.field public final synthetic f$1:Lcom/microsoft/xbox/toolkit/Ready;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/Runnable;Lcom/microsoft/xbox/toolkit/Ready;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;->f$0:Ljava/lang/Runnable;

    iput-object p2, p0, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;->f$1:Lcom/microsoft/xbox/toolkit/Ready;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 1

    iget-object v0, p0, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;->f$0:Ljava/lang/Runnable;

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ThreadManager$$ExternalSyntheticLambda0;->f$1:Lcom/microsoft/xbox/toolkit/Ready;

    invoke-static {v0, p0}, Lcom/microsoft/xbox/toolkit/ThreadManager;->lambda$UIThreadSend$0(Ljava/lang/Runnable;Lcom/microsoft/xbox/toolkit/Ready;)V

    return-void
.end method
