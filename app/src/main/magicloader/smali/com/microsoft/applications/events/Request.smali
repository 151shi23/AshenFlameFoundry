.class Lcom/microsoft/applications/events/Request;
.super Ljava/lang/Object;

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field private final m_body:[B

.field private final m_connection:Ljava/net/HttpURLConnection;

.field private final m_parent:Lcom/microsoft/applications/events/HttpClient;

.field private final m_request_id:Ljava/lang/String;


# direct methods
.method constructor <init>(Lcom/microsoft/applications/events/HttpClient;Ljava/lang/String;Ljava/lang/String;[BLjava/lang/String;[I[B)V
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/io/IOException;
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/applications/events/Request;->m_parent:Lcom/microsoft/applications/events/HttpClient;

    invoke-virtual {p1, p2}, Lcom/microsoft/applications/events/HttpClient;->newUrl(Ljava/lang/String;)Ljava/net/URL;

    move-result-object p1

    invoke-virtual {p1}, Ljava/net/URL;->openConnection()Ljava/net/URLConnection;

    move-result-object p1

    check-cast p1, Ljava/net/HttpURLConnection;

    iput-object p1, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {p1, p3}, Ljava/net/HttpURLConnection;->setRequestMethod(Ljava/lang/String;)V

    iput-object p4, p0, Lcom/microsoft/applications/events/Request;->m_body:[B

    array-length p2, p4

    if-lez p2, :cond_0

    array-length p2, p4

    invoke-virtual {p1, p2}, Ljava/net/HttpURLConnection;->setFixedLengthStreamingMode(I)V

    const/4 p2, 0x1

    invoke-virtual {p1, p2}, Ljava/net/HttpURLConnection;->setDoOutput(Z)V

    :cond_0
    iput-object p5, p0, Lcom/microsoft/applications/events/Request;->m_request_id:Ljava/lang/String;

    const/4 p1, 0x0

    move p2, p1

    :goto_0
    add-int/lit8 p3, p1, 0x1

    array-length p4, p6

    if-lt p3, p4, :cond_1

    return-void

    :cond_1
    new-instance p4, Ljava/lang/String;

    aget p5, p6, p1

    sget-object v0, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p4, p7, p2, p5, v0}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    aget p5, p6, p1

    add-int/2addr p2, p5

    new-instance p5, Ljava/lang/String;

    aget v0, p6, p3

    sget-object v1, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p5, p7, p2, v0, v1}, Ljava/lang/String;-><init>([BIILjava/nio/charset/Charset;)V

    aget p3, p6, p3

    add-int/2addr p2, p3

    iget-object p3, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {p3, p4, p5}, Ljava/net/HttpURLConnection;->setRequestProperty(Ljava/lang/String;Ljava/lang/String;)V

    add-int/lit8 p1, p1, 0x2

    goto :goto_0
.end method


# virtual methods
.method public run()V
    .locals 11

    const/4 v0, 0x0

    new-array v1, v0, [Ljava/lang/String;

    new-array v2, v0, [Ljava/lang/String;

    new-array v3, v0, [B

    :try_start_0
    iget-object v4, p0, Lcom/microsoft/applications/events/Request;->m_body:[B

    array-length v4, v4

    if-lez v4, :cond_0

    iget-object v4, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v4}, Ljava/net/HttpURLConnection;->getOutputStream()Ljava/io/OutputStream;

    move-result-object v4

    iget-object v5, p0, Lcom/microsoft/applications/events/Request;->m_body:[B

    invoke-virtual {v4, v5}, Ljava/io/OutputStream;->write([B)V

    :cond_0
    iget-object v4, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v4}, Ljava/net/HttpURLConnection;->getResponseCode()I

    move-result v4
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_4
    .catchall {:try_start_0 .. :try_end_0} :catchall_0

    :try_start_1
    iget-object v5, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v5}, Ljava/net/HttpURLConnection;->getHeaderFields()Ljava/util/Map;

    move-result-object v5

    new-instance v6, Ljava/util/Vector;

    invoke-direct {v6}, Ljava/util/Vector;-><init>()V

    invoke-interface {v5}, Ljava/util/Map;->entrySet()Ljava/util/Set;

    move-result-object v5

    invoke-interface {v5}, Ljava/util/Set;->iterator()Ljava/util/Iterator;

    move-result-object v5

    :cond_1
    invoke-interface {v5}, Ljava/util/Iterator;->hasNext()Z

    move-result v7

    if-eqz v7, :cond_2

    invoke-interface {v5}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v7

    check-cast v7, Ljava/util/Map$Entry;

    invoke-interface {v7}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v8

    if-eqz v8, :cond_1

    invoke-interface {v7}, Ljava/util/Map$Entry;->getValue()Ljava/lang/Object;

    move-result-object v8

    check-cast v8, Ljava/util/List;

    invoke-interface {v8}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object v8

    :goto_0
    invoke-interface {v8}, Ljava/util/Iterator;->hasNext()Z

    move-result v9

    if-eqz v9, :cond_1

    invoke-interface {v8}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v9

    check-cast v9, Ljava/lang/String;

    invoke-interface {v7}, Ljava/util/Map$Entry;->getKey()Ljava/lang/Object;

    move-result-object v10

    invoke-virtual {v6, v10}, Ljava/util/Vector;->add(Ljava/lang/Object;)Z

    invoke-virtual {v6, v9}, Ljava/util/Vector;->add(Ljava/lang/Object;)Z

    goto :goto_0

    :cond_2
    invoke-virtual {v6, v2}, Ljava/util/Vector;->toArray([Ljava/lang/Object;)[Ljava/lang/Object;

    move-result-object v2

    check-cast v2, [Ljava/lang/String;
    :try_end_1
    .catch Ljava/lang/Exception; {:try_start_1 .. :try_end_1} :catch_3
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    const/16 v1, 0x12c

    if-lt v4, v1, :cond_3

    :try_start_2
    new-instance v1, Ljava/io/BufferedInputStream;

    iget-object v5, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v5}, Ljava/net/HttpURLConnection;->getErrorStream()Ljava/io/InputStream;

    move-result-object v5

    invoke-direct {v1, v5}, Ljava/io/BufferedInputStream;-><init>(Ljava/io/InputStream;)V

    goto :goto_1

    :cond_3
    new-instance v1, Ljava/io/BufferedInputStream;

    iget-object v5, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v5}, Ljava/net/HttpURLConnection;->getInputStream()Ljava/io/InputStream;

    move-result-object v5

    invoke-direct {v1, v5}, Ljava/io/BufferedInputStream;-><init>(Ljava/io/InputStream;)V

    :goto_1
    const/16 v5, 0x400

    new-array v6, v5, [B

    new-instance v7, Ljava/util/Vector;

    invoke-direct {v7}, Ljava/util/Vector;-><init>()V

    move v8, v0

    :cond_4
    :goto_2
    invoke-virtual {v1, v6, v0, v5}, Ljava/io/BufferedInputStream;->read([BII)I

    move-result v9

    if-gez v9, :cond_6

    new-array v1, v8, [B
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_1
    .catchall {:try_start_2 .. :try_end_2} :catchall_0

    :try_start_3
    invoke-virtual {v7}, Ljava/util/Vector;->iterator()Ljava/util/Iterator;

    move-result-object v3

    move v5, v0

    :cond_5
    invoke-interface {v3}, Ljava/util/Iterator;->hasNext()Z

    move-result v6

    if-eqz v6, :cond_7

    invoke-interface {v3}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v6

    check-cast v6, [B

    array-length v7, v6

    move v8, v0

    :goto_3
    if-ge v8, v7, :cond_5

    aget-byte v9, v6, v8

    aput-byte v9, v1, v5
    :try_end_3
    .catch Ljava/lang/Exception; {:try_start_3 .. :try_end_3} :catch_0
    .catchall {:try_start_3 .. :try_end_3} :catchall_0

    add-int/lit8 v5, v5, 0x1

    add-int/lit8 v8, v8, 0x1

    goto :goto_3

    :catch_0
    move-object v3, v1

    goto :goto_4

    :cond_6
    if-lez v9, :cond_4

    :try_start_4
    invoke-static {v6, v0, v9}, Ljava/util/Arrays;->copyOfRange([BII)[B

    move-result-object v10

    invoke-virtual {v7, v10}, Ljava/util/Vector;->add(Ljava/lang/Object;)Z
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_1
    .catchall {:try_start_4 .. :try_end_4} :catchall_0

    add-int/2addr v8, v9

    goto :goto_2

    :catch_1
    :goto_4
    :try_start_5
    iget-object v0, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {v0}, Ljava/net/HttpURLConnection;->disconnect()V

    iget-object v0, p0, Lcom/microsoft/applications/events/Request;->m_parent:Lcom/microsoft/applications/events/HttpClient;

    iget-object v1, p0, Lcom/microsoft/applications/events/Request;->m_request_id:Ljava/lang/String;

    invoke-virtual {v0, v1, v4, v2, v3}, Lcom/microsoft/applications/events/HttpClient;->dispatchCallback(Ljava/lang/String;I[Ljava/lang/Object;[B)V
    :try_end_5
    .catch Ljava/lang/Exception; {:try_start_5 .. :try_end_5} :catch_2
    .catchall {:try_start_5 .. :try_end_5} :catchall_0

    move-object v1, v3

    :cond_7
    move-object v3, v1

    :catch_2
    move-object v1, v2

    :catch_3
    move v0, v4

    goto :goto_5

    :catchall_0
    move-exception v0

    goto :goto_6

    :catch_4
    :goto_5
    :try_start_6
    iget-object v2, p0, Lcom/microsoft/applications/events/Request;->m_parent:Lcom/microsoft/applications/events/HttpClient;

    iget-object v4, p0, Lcom/microsoft/applications/events/Request;->m_request_id:Ljava/lang/String;

    invoke-virtual {v2, v4, v0, v1, v3}, Lcom/microsoft/applications/events/HttpClient;->dispatchCallback(Ljava/lang/String;I[Ljava/lang/Object;[B)V
    :try_end_6
    .catchall {:try_start_6 .. :try_end_6} :catchall_0

    iget-object p0, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V

    return-void

    :goto_6
    iget-object p0, p0, Lcom/microsoft/applications/events/Request;->m_connection:Ljava/net/HttpURLConnection;

    invoke-virtual {p0}, Ljava/net/HttpURLConnection;->disconnect()V

    throw v0
.end method
