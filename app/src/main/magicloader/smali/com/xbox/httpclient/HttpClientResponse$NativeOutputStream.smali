.class final Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;
.super Ljava/io/OutputStream;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/xbox/httpclient/HttpClientResponse;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x12
    name = "NativeOutputStream"
.end annotation


# instance fields
.field private final callHandle:J

.field final synthetic this$0:Lcom/xbox/httpclient/HttpClientResponse;


# direct methods
.method constructor <init>(Lcom/xbox/httpclient/HttpClientResponse;J)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1010,
            0x0
        }
        names = {
            null,
            null
        }
    .end annotation

    iput-object p1, p0, Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;->this$0:Lcom/xbox/httpclient/HttpClientResponse;

    invoke-direct {p0}, Ljava/io/OutputStream;-><init>()V

    iput-wide p2, p0, Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;->callHandle:J

    return-void
.end method

.method private native nativeWrite(J[BII)V
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation
.end method


# virtual methods
.method public write(I)V
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    int-to-byte p1, p1

    const/4 v0, 0x1

    new-array v1, v0, [B

    const/4 v2, 0x0

    aput-byte p1, v1, v2

    invoke-virtual {p0, v1, v2, v0}, Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;->write([BII)V

    return-void
.end method

.method public write([BII)V
    .locals 8
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    if-ltz p2, :cond_0

    if-ltz p3, :cond_0

    add-int v0, p2, p3

    array-length v1, p1

    if-gt v0, v1, :cond_0

    iget-wide v3, p0, Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;->callHandle:J

    move-object v2, p0

    move-object v5, p1

    move v6, p2

    move v7, p3

    invoke-direct/range {v2 .. v7}, Lcom/xbox/httpclient/HttpClientResponse$NativeOutputStream;->nativeWrite(J[BII)V

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IndexOutOfBoundsException;

    invoke-direct {p0}, Ljava/lang/IndexOutOfBoundsException;-><init>()V

    throw p0
.end method
