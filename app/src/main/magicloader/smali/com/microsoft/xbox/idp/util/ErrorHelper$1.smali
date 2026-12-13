.class Lcom/microsoft/xbox/idp/util/ErrorHelper$1;
.super Ljava/lang/Object;

# interfaces
.implements Landroid/os/Parcelable$Creator;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/idp/util/ErrorHelper;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Object;",
        "Landroid/os/Parcelable$Creator<",
        "Lcom/microsoft/xbox/idp/util/ErrorHelper;",
        ">;"
    }
.end annotation


# direct methods
.method constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public createFromParcel(Landroid/os/Parcel;)Lcom/microsoft/xbox/idp/util/ErrorHelper;
    .locals 1

    new-instance p0, Lcom/microsoft/xbox/idp/util/ErrorHelper;

    const/4 v0, 0x0

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xbox/idp/util/ErrorHelper;-><init>(Landroid/os/Parcel;Lcom/microsoft/xbox/idp/util/ErrorHelper-IA;)V

    return-object p0
.end method

.method public bridge synthetic createFromParcel(Landroid/os/Parcel;)Ljava/lang/Object;
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/idp/util/ErrorHelper$1;->createFromParcel(Landroid/os/Parcel;)Lcom/microsoft/xbox/idp/util/ErrorHelper;

    move-result-object p0

    return-object p0
.end method

.method public newArray(I)[Lcom/microsoft/xbox/idp/util/ErrorHelper;
    .locals 0

    new-array p0, p1, [Lcom/microsoft/xbox/idp/util/ErrorHelper;

    return-object p0
.end method

.method public bridge synthetic newArray(I)[Ljava/lang/Object;
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000
        }
        names = {
            null
        }
    .end annotation

    invoke-virtual {p0, p1}, Lcom/microsoft/xbox/idp/util/ErrorHelper$1;->newArray(I)[Lcom/microsoft/xbox/idp/util/ErrorHelper;

    move-result-object p0

    return-object p0
.end method
