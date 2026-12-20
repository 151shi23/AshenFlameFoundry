.class final Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;
.super Ljava/io/InputStream;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/xbox/httpclient/HttpClientRequestBody;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x12
    name = "NativeInputStream"
.end annotation


# instance fields
.field private final callHandle:J

.field private offset:J

.field final synthetic this$0:Lcom/xbox/httpclient/HttpClientRequestBody;


# direct methods
.method constructor <init>(Lcom/xbox/httpclient/HttpClientRequestBody;J)V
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

    iput-object p1, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->this$0:Lcom/xbox/httpclient/HttpClientRequestBody;

    invoke-direct {p0}, Ljava/io/InputStream;-><init>()V

    iput-wide p2, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->callHandle:J

    return-void
.end method

# 游戏 1.26.66 的 native 侧把 offset/len 都按 int64 传（JNI 里是 long），
# 宿主旧版写成 (JJ[BII)I，RegisterNatives 签名对不上 → 整个
# HttpClientRequestBody 的 native 注册失败 → 上传请求体读不出字节，
# 所有带 body 的 XBOX 接口（登录、权限、商店）全部挂死。
.method private native nativeRead(JJ[BJJ)I
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation
.end method


# virtual methods
.method public read()I
    .locals 3
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    const/4 v0, 0x1

    new-array v1, v0, [B

    const/4 v2, 0x0

    invoke-virtual {p0, v1, v2, v0}, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->read([BII)I

    move-result p0

    const/4 v0, -0x1

    if-ne p0, v0, :cond_0

    return v0

    :cond_0
    aget-byte p0, v1, v2

    and-int/lit16 p0, p0, 0xff

    return p0
.end method

.method public read([BII)I
    .locals 10
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    if-ltz p2, :cond_2

    if-ltz p3, :cond_2

    add-int v0, p2, p3

    array-length v1, p1

    if-gt v0, v1, :cond_2

    if-nez p3, :cond_0

    const/4 p0, 0x0

    return p0

    :cond_0
    iget-wide v1, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->callHandle:J

    iget-wide v3, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->offset:J

    move-object v0, p0

    move-object v5, p1

    int-to-long v6, p2

    int-to-long v8, p3

    invoke-direct/range {v0 .. v9}, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->nativeRead(JJ[BJJ)I

    move-result p0

    const/4 p1, -0x1

    if-ne p0, p1, :cond_1

    return p1

    :cond_1
    iget-wide p1, v0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->offset:J

    int-to-long v1, p0

    add-long/2addr p1, v1

    iput-wide p1, v0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->offset:J

    return p0

    :cond_2
    new-instance p0, Ljava/lang/IndexOutOfBoundsException;

    invoke-direct {p0}, Ljava/lang/IndexOutOfBoundsException;-><init>()V

    throw p0
.end method

.method public skip(J)J
    .locals 2

    iget-wide v0, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->offset:J

    add-long/2addr v0, p1

    iput-wide v0, p0, Lcom/xbox/httpclient/HttpClientRequestBody$NativeInputStream;->offset:J

    return-wide p1
.end method
