.class public final synthetic Lcom/magicloader/app/injected/InjectedEntry$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:[Lcom/magicloader/app/injected/MenuPanel;


# direct methods
.method public synthetic constructor <init>([Lcom/magicloader/app/injected/MenuPanel;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/InjectedEntry$$ExternalSyntheticLambda0;->f$0:[Lcom/magicloader/app/injected/MenuPanel;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/InjectedEntry$$ExternalSyntheticLambda0;->f$0:[Lcom/magicloader/app/injected/MenuPanel;

    invoke-static {p0}, Lcom/magicloader/app/injected/InjectedEntry;->lambda$addOverlay$0([Lcom/magicloader/app/injected/MenuPanel;)V

    return-void
.end method
