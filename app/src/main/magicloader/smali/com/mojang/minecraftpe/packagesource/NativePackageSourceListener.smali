.class public final Lcom/mojang/minecraftpe/packagesource/NativePackageSourceListener;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/mojang/minecraftpe/packagesource/PackageSourceListener;


# instance fields
.field private handle:J


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public native nativeOnDownloadStateChanged(JZZZZZII)V
.end method

.method public onDownloadStateChanged(ZZZZZII)V
    .locals 10

    iget-wide v1, p0, Lcom/mojang/minecraftpe/packagesource/NativePackageSourceListener;->handle:J

    move-object v0, p0

    move v3, p1

    move v4, p2

    move v5, p3

    move v6, p4

    move v7, p5

    move/from16 v8, p6

    move/from16 v9, p7

    invoke-virtual/range {v0 .. v9}, Lcom/mojang/minecraftpe/packagesource/NativePackageSourceListener;->nativeOnDownloadStateChanged(JZZZZZII)V

    return-void
.end method

.method public setListener(J)V
    .locals 0

    iput-wide p1, p0, Lcom/mojang/minecraftpe/packagesource/NativePackageSourceListener;->handle:J

    return-void
.end method
