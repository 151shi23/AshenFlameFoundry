.class public Lcom/xbox/httpclient/HttpClientRequest;
.super Ljava/lang/Object;


# static fields
.field private static final EMPTY:[B

.field private static final POST:Ljava/lang/String; = "POST"

.field private static final PUT:Ljava/lang/String; = "PUT"


# instance fields
.field private final builder:Lokhttp3/Request$Builder;

.field private final context:Landroid/content/Context;


# direct methods
.method static bridge synthetic -$$Nest$mOnRequestCompleted(Lcom/xbox/httpclient/HttpClientRequest;JLcom/xbox/httpclient/HttpClientResponse;)V
    .locals 0

    invoke-direct {p0, p1, p2, p3}, Lcom/xbox/httpclient/HttpClientRequest;->OnRequestCompleted(JLcom/xbox/httpclient/HttpClientResponse;)V

    return-void
.end method

.method static bridge synthetic -$$Nest$mOnRequestFailed(Lcom/xbox/httpclient/HttpClientRequest;JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V
    .locals 0

    invoke-direct/range {p0 .. p6}, Lcom/xbox/httpclient/HttpClientRequest;->OnRequestFailed(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V

    return-void
.end method

.method static bridge synthetic -$$Nest$mnetworkSummary(Lcom/xbox/httpclient/HttpClientRequest;)Ljava/lang/String;
    .locals 0

    invoke-direct {p0}, Lcom/xbox/httpclient/HttpClientRequest;->networkSummary()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method static constructor <clinit>()V
    .locals 1

    const/4 v0, 0x0

    new-array v0, v0, [B

    sput-object v0, Lcom/xbox/httpclient/HttpClientRequest;->EMPTY:[B

    return-void
.end method

.method public constructor <init>(Landroid/content/Context;)V
    .locals 1

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Lokhttp3/Request$Builder;

    invoke-direct {v0}, Lokhttp3/Request$Builder;-><init>()V

    iput-object v0, p0, Lcom/xbox/httpclient/HttpClientRequest;->builder:Lokhttp3/Request$Builder;

    iput-object p1, p0, Lcom/xbox/httpclient/HttpClientRequest;->context:Landroid/content/Context;

    return-void
.end method

.method private native OnRequestCompleted(JLcom/xbox/httpclient/HttpClientResponse;)V
.end method

.method private native OnRequestFailed(JLjava/lang/String;Ljava/lang/String;Ljava/lang/String;Z)V
.end method

# 游戏 1.26.66 的 native 注册表里带着这个方法，宿主这份旧版 Java 层没有。
# JNI RegisterNatives 是按方法表逐条匹配的：类里少一个，整个类的注册就会失败，
# OnRequestCompleted / OnRequestFailed 一起失效 —— 请求发得出去、回调回不来，
# 游戏就永远停在「正在查找 Microsoft 服务器」。这里把声明补齐，让注册表能对上。
.method private static native ReportProgress(JJJZ)V
.end method

# 同上的版本差异：native 侧会通过 GetMethodID 找这个方法做失败诊断，
# 缺失会让 JNI 调用直接报错。返回空串即可（只用于拼错误信息）。
.method public GetAllNetworksInfo()Ljava/lang/String;
    .locals 1

    const-string v0, ""

    return-object v0
.end method

.method private networkSummary()Ljava/lang/String;
    .locals 6

    iget-object p0, p0, Lcom/xbox/httpclient/HttpClientRequest;->context:Landroid/content/Context;

    const-class v0, Landroid/net/ConnectivityManager;

    invoke-virtual {p0, v0}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Landroid/net/ConnectivityManager;

    if-nez p0, :cond_0

    const-string p0, ""

    return-object p0

    :cond_0
    new-instance v0, Ljava/lang/StringBuilder;

    const-string v1, "Has default proxy: "

    invoke-direct {v0, v1}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {p0}, Landroid/net/ConnectivityManager;->getDefaultProxy()Landroid/net/ProxyInfo;

    move-result-object v1

    const/4 v2, 0x1

    const/4 v3, 0x0

    if-eqz v1, :cond_1

    move v1, v2

    goto :goto_0

    :cond_1
    move v1, v3

    :goto_0
    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v0

    const-string v1, "\nHas active network: "

    invoke-virtual {v0, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {p0}, Landroid/net/ConnectivityManager;->getActiveNetwork()Landroid/net/Network;

    move-result-object v1

    if-eqz v1, :cond_2

    goto :goto_1

    :cond_2
    move v2, v3

    :goto_1
    invoke-virtual {v0, v2}, Ljava/lang/StringBuilder;->append(Z)Ljava/lang/StringBuilder;

    move-result-object v0

    invoke-virtual {p0}, Landroid/net/ConnectivityManager;->getAllNetworks()[Landroid/net/Network;

    move-result-object v1

    array-length v2, v1

    :goto_2
    if-ge v3, v2, :cond_3

    aget-object v4, v1, v3

    const/16 v5, 0xa

    invoke-virtual {v0, v5}, Ljava/lang/StringBuilder;->append(C)Ljava/lang/StringBuilder;

    move-result-object v5

    invoke-static {p0, v4}, Lcom/xbox/httpclient/NetworkObserver;->describe(Landroid/net/ConnectivityManager;Landroid/net/Network;)Ljava/lang/String;

    move-result-object v4

    invoke-virtual {v5, v4}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    add-int/lit8 v3, v3, 0x1

    goto :goto_2

    :cond_3
    invoke-virtual {v0}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method


# virtual methods
.method public doRequestAsync(J)V
    .locals 2

    sget-object v0, Lcom/xbox/httpclient/HttpClients;->SHARED:Lokhttp3/OkHttpClient;

    iget-object v1, p0, Lcom/xbox/httpclient/HttpClientRequest;->builder:Lokhttp3/Request$Builder;

    invoke-virtual {v1}, Lokhttp3/Request$Builder;->build()Lokhttp3/Request;

    move-result-object v1

    # 补盲区：这里之前只有 onResponse / onFailure 两个出口，请求发出去
    # 但既没有响应也没有异常时日志一片空白，和「根本没发」无法区分。
    # 在交给 okhttp 之前记一行，序列日志就变成「→ 发起 / ← 响应」成对出现。
    invoke-static {v1}, Lcom/mineways/magicloader/XalHttpLog;->requestIssued(Ljava/lang/Object;)V

    invoke-virtual {v0, v1}, Lokhttp3/OkHttpClient;->newCall(Lokhttp3/Request;)Lokhttp3/Call;

    move-result-object v0

    new-instance v1, Lcom/xbox/httpclient/HttpClientRequest$1;

    invoke-direct {v1, p0, p1, p2}, Lcom/xbox/httpclient/HttpClientRequest$1;-><init>(Lcom/xbox/httpclient/HttpClientRequest;J)V

    invoke-interface {v0, v1}, Lokhttp3/Call;->enqueue(Lokhttp3/Callback;)V

    return-void
.end method

.method public setHttpHeader(Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    iget-object p0, p0, Lcom/xbox/httpclient/HttpClientRequest;->builder:Lokhttp3/Request$Builder;

    invoke-virtual {p0, p1, p2}, Lokhttp3/Request$Builder;->addHeader(Ljava/lang/String;Ljava/lang/String;)Lokhttp3/Request$Builder;

    return-void
.end method

.method public setHttpMethodAndBody(Ljava/lang/String;JLjava/lang/String;J)V
    .locals 7

    const-wide/16 v0, 0x0

    cmp-long v0, p5, v0

    if-lez v0, :cond_0

    new-instance v1, Lcom/xbox/httpclient/HttpClientRequestBody;

    move-wide v2, p2

    move-object v4, p4

    move-wide v5, p5

    invoke-direct/range {v1 .. v6}, Lcom/xbox/httpclient/HttpClientRequestBody;-><init>(JLjava/lang/String;J)V

    goto :goto_1

    :cond_0
    move-object v4, p4

    const-string p2, "POST"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    const/4 v1, 0x0

    if-nez p2, :cond_1

    const-string p2, "PUT"

    invoke-virtual {p2, p1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result p2

    if-eqz p2, :cond_3

    :cond_1
    sget-object p2, Lcom/xbox/httpclient/HttpClientRequest;->EMPTY:[B

    if-nez v4, :cond_2

    goto :goto_0

    :cond_2
    invoke-static {v4}, Lokhttp3/MediaType;->parse(Ljava/lang/String;)Lokhttp3/MediaType;

    move-result-object v1

    :goto_0
    invoke-static {p2, v1}, Lokhttp3/RequestBody;->create([BLokhttp3/MediaType;)Lokhttp3/RequestBody;

    move-result-object v1

    :cond_3
    :goto_1
    iget-object p0, p0, Lcom/xbox/httpclient/HttpClientRequest;->builder:Lokhttp3/Request$Builder;

    invoke-virtual {p0, p1, v1}, Lokhttp3/Request$Builder;->method(Ljava/lang/String;Lokhttp3/RequestBody;)Lokhttp3/Request$Builder;

    return-void
.end method

.method public setHttpUrl(Ljava/lang/String;)V
    .locals 0

    iget-object p0, p0, Lcom/xbox/httpclient/HttpClientRequest;->builder:Lokhttp3/Request$Builder;

    invoke-virtual {p0, p1}, Lokhttp3/Request$Builder;->url(Ljava/lang/String;)Lokhttp3/Request$Builder;

    return-void
.end method
