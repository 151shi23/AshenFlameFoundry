.class public final synthetic Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lcom/microsoft/xbox/toolkit/DialogManagerBase;

.field public final synthetic f$1:Lcom/microsoft/xbox/toolkit/XLEManagedAlertDialog;

.field public final synthetic f$2:Ljava/lang/Runnable;


# direct methods
.method public synthetic constructor <init>(Lcom/microsoft/xbox/toolkit/DialogManagerBase;Lcom/microsoft/xbox/toolkit/XLEManagedAlertDialog;Ljava/lang/Runnable;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$0:Lcom/microsoft/xbox/toolkit/DialogManagerBase;

    iput-object p2, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$1:Lcom/microsoft/xbox/toolkit/XLEManagedAlertDialog;

    iput-object p3, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$2:Ljava/lang/Runnable;

    return-void
.end method


# virtual methods
.method public final run()V
    .locals 2

    iget-object v0, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$0:Lcom/microsoft/xbox/toolkit/DialogManagerBase;

    iget-object v1, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$1:Lcom/microsoft/xbox/toolkit/XLEManagedAlertDialog;

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/DialogManagerBase$$ExternalSyntheticLambda2;->f$2:Ljava/lang/Runnable;

    invoke-static {v0, v1, p0}, Lcom/microsoft/xbox/toolkit/DialogManagerBase;->$r8$lambda$wc6aplR-SzcQsb2-1kysWHCwnHc(Lcom/microsoft/xbox/toolkit/DialogManagerBase;Lcom/microsoft/xbox/toolkit/XLEManagedAlertDialog;Ljava/lang/Runnable;)V

    return-void
.end method
