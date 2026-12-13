.class public final synthetic Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda1;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/injected/MenuHeader$Actions;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/injected/MenuHeader$Actions;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda1;->f$0:Lcom/magicloader/app/injected/MenuHeader$Actions;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuHeader$$ExternalSyntheticLambda1;->f$0:Lcom/magicloader/app/injected/MenuHeader$Actions;

    invoke-interface {p0}, Lcom/magicloader/app/injected/MenuHeader$Actions;->toggleFpsCapsule()V

    return-void
.end method
