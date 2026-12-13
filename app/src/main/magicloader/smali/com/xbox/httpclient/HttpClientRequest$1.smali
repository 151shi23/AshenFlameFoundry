.class Lcom/xbox/httpclient/HttpClientRequest$1;
.super Ljava/lang/Object;

# interfaces
.implements Lokhttp3/Callback;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/xbox/httpclient/HttpClientRequest;->doRequestAsync(J)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/xbox/httpclient/HttpClientRequest;

.field final synthetic val$requestId:J


# direct methods
.method constructor <init>(Lcom/xbox/httpclient/HttpClientRequest;J)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010
        }
        names = {
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->this$0:Lcom/xbox/httpclient/HttpClientRequest;

    iput-wide p2, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->val$requestId:J

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onFailure(Lokhttp3/Call;Ljava/io/IOException;)V
    .locals 8

    new-instance p1, Ljava/io/StringWriter;

    invoke-direct {p1}, Ljava/io/StringWriter;-><init>()V

    new-instance v0, Ljava/io/PrintWriter;

    invoke-direct {v0, p1}, Ljava/io/PrintWriter;-><init>(Ljava/io/Writer;)V

    invoke-virtual {p2, v0}, Ljava/io/IOException;->printStackTrace(Ljava/io/PrintWriter;)V

    iget-object v1, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->this$0:Lcom/xbox/httpclient/HttpClientRequest;

    iget-wide v2, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->val$requestId:J

    invoke-virtual {p2}, Ljava/lang/Object;->getClass()Ljava/lang/Class;

    move-result-object v0

    invoke-virtual {v0}, Ljava/lang/Class;->getCanonicalName()Ljava/lang/String;

    move-result-object v4

    invoke-virtual {p1}, Ljava/io/StringWriter;->toString()Ljava/lang/String;

    move-result-object v5

    iget-object p0, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->this$0:Lcom/xbox/httpclient/HttpClientRequest;

    invoke-static {p0}, Lcom/xbox/httpclient/HttpClientRequest;->-$$Nest$mnetworkSummary(Lcom/xbox/httpclient/HttpClientRequest;)Ljava/lang/String;

    move-result-object v6

    instance-of v7, p2, Ljava/net/UnknownHostException;

    # 先把原始 IOException / 堆栈 / 网络摘要落盘，再交给 native。
    # v2/v3 = requestId(J)，p2 = IOException，v6 = GetAllNetworksInfo()
    invoke-static {v2, v3, p2, v6}, Lcom/mineways/magicloader/XalHttpLog;->failure(JLjava/lang/Throwable;Ljava/lang/String;)V

    invoke-static/range {v1 .. v7}, Lcom/xbox/httpclient/HttpClientRequest;->-$$Nest$mOnRequestFailed(Lcom/xbox/httpclient/HttpClientRequest;JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V

    return-void
.end method

.method public onResponse(Lokhttp3/Call;Lokhttp3/Response;)V
    .locals 9

    # ── 先取请求信息：URL + Authorization 是否存在 ────────────────────────
    # 必须在 iget-object 之前做：下面会把 p1 复用成 this$0，Call 就丢了。
    # 401 的两种含义（没带 token / token 被拒）只能靠 Authorization 区分。
    invoke-interface {p1}, Lokhttp3/Call;->request()Lokhttp3/Request;

    move-result-object v7

    invoke-virtual {v7}, Lokhttp3/Request;->url()Lokhttp3/HttpUrl;

    move-result-object v8

    invoke-virtual {v8}, Lokhttp3/HttpUrl;->toString()Ljava/lang/String;

    move-result-object v5

    invoke-virtual {v7}, Lokhttp3/Request;->headers()Lokhttp3/Headers;

    move-result-object v8

    const-string v6, "Authorization"

    invoke-virtual {v8, v6}, Lokhttp3/Headers;->get(Ljava/lang/String;)Ljava/lang/String;

    move-result-object v6

    # ── 原逻辑：把响应交给 native ──────────────────────────────────────
    iget-object p1, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->this$0:Lcom/xbox/httpclient/HttpClientRequest;

    iget-wide v0, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->val$requestId:J

    # ── OIDC 元数据响应体留证（必须在把 Response 交给 native 之前）──────────
    # v0/v1 = requestId(J)，p2 = okhttp3.Response；body 此时还没被 native 读走。
    # 只对 well-known / openid / discovery / keys 这几条公开文档抓取，token 端点不抓。
    invoke-static {v0, v1, p2}, Lcom/mineways/magicloader/XalHttpLog;->responseDetail(JLjava/lang/Object;)V

    new-instance v2, Lcom/xbox/httpclient/HttpClientResponse;

    invoke-direct {v2, v0, v1, p2}, Lcom/xbox/httpclient/HttpClientResponse;-><init>(JLokhttp3/Response;)V

    invoke-static {p1, v0, v1, v2}, Lcom/xbox/httpclient/HttpClientRequest;->-$$Nest$mOnRequestCompleted(Lcom/xbox/httpclient/HttpClientRequest;JLcom/xbox/httpclient/HttpClientResponse;)V

    # ── 非 2xx 记录下来：XAL 一样会把它显示成「无法连接 Microsoft 服务器」──
    # v2/v3 = requestId(J)，v4 = code，v5 = url，v6 = Authorization
    # 6 个字宽，必须用 /range 连续传递。
    invoke-virtual {p2}, Lokhttp3/Response;->code()I

    move-result v8

    move v4, v8

    iget-wide v2, p0, Lcom/xbox/httpclient/HttpClientRequest$1;->val$requestId:J

    invoke-static/range {v2 .. v6}, Lcom/mineways/magicloader/XalHttpLog;->response(JILjava/lang/String;Ljava/lang/String;)V

    return-void
.end method
