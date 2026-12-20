.class public Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/xbox/toolkit/ui/XLEBitmap$XLEBitmapDrawable;
    }
.end annotation


# static fields
.field public static ALLOCATION_TAG:Ljava/lang/String; = "XLEBITMAP"


# instance fields
.field private bitmapSrc:Landroid/graphics/Bitmap;


# direct methods
.method static constructor <clinit>()V
    .locals 0

    return-void
.end method

.method private constructor <init>(Landroid/graphics/Bitmap;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    return-void
.end method

.method public static createBitmap(IILandroid/graphics/Bitmap$Config;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    invoke-static {p0, p1, p2}, Landroid/graphics/Bitmap;->createBitmap(IILandroid/graphics/Bitmap$Config;)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 1

    if-nez p0, :cond_0

    const/4 p0, 0x0

    return-object p0

    :cond_0
    new-instance v0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    invoke-direct {v0, p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;-><init>(Landroid/graphics/Bitmap;)V

    return-object v0
.end method

.method public static createScaledBitmap(Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;IIZ)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    invoke-static {p0, p1, p2, p3}, Landroid/graphics/Bitmap;->createScaledBitmap(Landroid/graphics/Bitmap;IIZ)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static createScaledBitmap8888(Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;IIZ)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    invoke-static {p0, p1, p2, p3}, Lcom/microsoft/xbox/toolkit/ui/TextureResizer;->createScaledBitmap8888(Landroid/graphics/Bitmap;IIZ)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static decodeResource(Landroid/content/res/Resources;I)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    invoke-static {p0, p1}, Landroid/graphics/BitmapFactory;->decodeResource(Landroid/content/res/Resources;I)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static decodeResource(Landroid/content/res/Resources;ILandroid/graphics/BitmapFactory$Options;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    invoke-static {p0, p1, p2}, Landroid/graphics/BitmapFactory;->decodeResource(Landroid/content/res/Resources;ILandroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static decodeStream(Ljava/io/InputStream;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 0

    invoke-static {p0}, Landroid/graphics/BitmapFactory;->decodeStream(Ljava/io/InputStream;)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method

.method public static decodeStream(Ljava/io/InputStream;Landroid/graphics/BitmapFactory$Options;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;
    .locals 1

    const/4 v0, 0x0

    invoke-static {p0, v0, p1}, Landroid/graphics/BitmapFactory;->decodeStream(Ljava/io/InputStream;Landroid/graphics/Rect;Landroid/graphics/BitmapFactory$Options;)Landroid/graphics/Bitmap;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->createBitmap(Landroid/graphics/Bitmap;)Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;

    move-result-object p0

    return-object p0
.end method


# virtual methods
.method protected finalize()V
    .locals 0

    return-void
.end method

.method public getBitmap()Landroid/graphics/Bitmap;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    return-object p0
.end method

.method public getByteCount()I
    .locals 1

    iget-object v0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    invoke-virtual {v0}, Landroid/graphics/Bitmap;->getRowBytes()I

    move-result v0

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    invoke-virtual {p0}, Landroid/graphics/Bitmap;->getHeight()I

    move-result p0

    mul-int/2addr v0, p0

    return v0
.end method

.method public getDrawable()Lcom/microsoft/xbox/toolkit/ui/XLEBitmap$XLEBitmapDrawable;
    .locals 2

    new-instance v0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap$XLEBitmapDrawable;

    new-instance v1, Landroid/graphics/drawable/BitmapDrawable;

    iget-object p0, p0, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap;->bitmapSrc:Landroid/graphics/Bitmap;

    invoke-direct {v1, p0}, Landroid/graphics/drawable/BitmapDrawable;-><init>(Landroid/graphics/Bitmap;)V

    invoke-direct {v0, v1}, Lcom/microsoft/xbox/toolkit/ui/XLEBitmap$XLEBitmapDrawable;-><init>(Landroid/graphics/drawable/BitmapDrawable;)V

    return-object v0
.end method
