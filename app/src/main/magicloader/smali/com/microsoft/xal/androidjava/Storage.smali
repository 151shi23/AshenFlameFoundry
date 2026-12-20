.class public Lcom/microsoft/xal/androidjava/Storage;
.super Ljava/lang/Object;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static getStoragePath(Landroid/content/Context;)Ljava/lang/String;
    .locals 2

    invoke-virtual {p0}, Landroid/content/Context;->getFilesDir()Ljava/io/File;

    move-result-object v0

    invoke-virtual {v0}, Ljava/io/File;->getPath()Ljava/lang/String;

    move-result-object v0

    const-string v1, "XAL Storage.getStoragePath = "

    invoke-static {v1, v0}, Lcom/mineways/magicloader/XalHttpLog;->bridgeValue(Ljava/lang/String;Ljava/lang/String;)V

    return-object v0
.end method
