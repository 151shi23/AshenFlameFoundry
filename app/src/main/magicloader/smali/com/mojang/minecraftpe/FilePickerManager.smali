.class public Lcom/mojang/minecraftpe/FilePickerManager;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/mojang/minecraftpe/ActivityListener;


# static fields
.field static final PICK_DIRECTORY_REQUEST_CODE:I = 0xead5dc3


# instance fields
.field mHandler:Lcom/mojang/minecraftpe/FilePickerManagerHandler;


# direct methods
.method public constructor <init>(Lcom/mojang/minecraftpe/FilePickerManagerHandler;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/mojang/minecraftpe/FilePickerManager;->mHandler:Lcom/mojang/minecraftpe/FilePickerManagerHandler;

    return-void
.end method

.method private static native nativeDirectoryPickResult(Ljava/lang/String;Ljava/lang/String;)V
.end method


# virtual methods
.method public onActivityResult(IILandroid/content/Intent;)V
    .locals 0

    const p0, 0xead5dc3

    if-ne p1, p0, :cond_1

    const/4 p0, -0x1

    const-string p1, ""

    if-ne p2, p0, :cond_0

    invoke-virtual {p3}, Landroid/content/Intent;->getData()Landroid/net/Uri;

    move-result-object p0

    invoke-virtual {p0}, Landroid/net/Uri;->toString()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0, p1}, Lcom/mojang/minecraftpe/FilePickerManager;->nativeDirectoryPickResult(Ljava/lang/String;Ljava/lang/String;)V

    return-void

    :cond_0
    const-string p0, "No directory selected"

    invoke-static {p1, p0}, Lcom/mojang/minecraftpe/FilePickerManager;->nativeDirectoryPickResult(Ljava/lang/String;Ljava/lang/String;)V

    :cond_1
    return-void
.end method

.method public onDestroy()V
    .locals 0

    return-void
.end method

.method public onResume()V
    .locals 0

    return-void
.end method

.method public onStop()V
    .locals 0

    return-void
.end method

.method public pickDirectory(Ljava/lang/String;Ljava/lang/String;)V
    .locals 2

    new-instance v0, Landroid/content/Intent;

    const-string v1, "android.intent.action.OPEN_DOCUMENT_TREE"

    invoke-direct {v0, v1}, Landroid/content/Intent;-><init>(Ljava/lang/String;)V

    if-eqz p1, :cond_0

    invoke-virtual {p1}, Ljava/lang/String;->isEmpty()Z

    move-result v1

    if-nez v1, :cond_0

    const-string v1, "android.provider.extra.PROMPT"

    invoke-virtual {v0, v1, p1}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :cond_0
    if-eqz p2, :cond_1

    invoke-virtual {p2}, Ljava/lang/String;->isEmpty()Z

    move-result p1

    if-nez p1, :cond_1

    const-string p1, "android.provider.extra.INITIAL_URI"

    invoke-virtual {v0, p1, p2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :cond_1
    iget-object p0, p0, Lcom/mojang/minecraftpe/FilePickerManager;->mHandler:Lcom/mojang/minecraftpe/FilePickerManagerHandler;

    const p1, 0xead5dc3

    invoke-interface {p0, v0, p1}, Lcom/mojang/minecraftpe/FilePickerManagerHandler;->startPickerActivity(Landroid/content/Intent;I)V

    return-void
.end method
