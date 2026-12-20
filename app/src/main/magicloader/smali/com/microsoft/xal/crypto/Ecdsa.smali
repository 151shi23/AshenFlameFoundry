.class public Lcom/microsoft/xal/crypto/Ecdsa;
.super Ljava/lang/Object;


# static fields
.field private static final ALGORITHM:Ljava/lang/String; = "EC"

.field private static final BASE64_FLAGS:I = 0xb

.field private static final COORDINATE_BYTES:I = 0x20

.field private static final CURVE:Ljava/lang/String; = "secp256r1"

.field private static final KEY_ID:Ljava/lang/String; = "id"

.field private static final KEY_PRIVATE:Ljava/lang/String; = "private"

.field private static final KEY_PUBLIC:Ljava/lang/String; = "public"

.field private static final PREFS:Ljava/lang/String; = "com.microsoft.xal.crypto"

.field private static final SIGNATURE:Ljava/lang/String; = "NONEwithECDSA"


# instance fields
.field private keyPair:Ljava/security/KeyPair;

.field private uniqueId:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method private static derToP1363([B)[B
    .locals 4

    const/4 v0, 0x3

    aget-byte v0, p0, v0

    add-int/lit8 v1, v0, 0x5

    aget-byte v1, p0, v1

    new-instance v2, Ljava/io/ByteArrayOutputStream;

    const/16 v3, 0x40

    invoke-direct {v2, v3}, Ljava/io/ByteArrayOutputStream;-><init>(I)V

    const/4 v3, 0x4

    invoke-static {p0, v3, v0, v2}, Lcom/microsoft/xal/crypto/Ecdsa;->writeFixed([BIILjava/io/ByteArrayOutputStream;)V

    add-int/lit8 v0, v0, 0x6

    invoke-static {p0, v0, v1, v2}, Lcom/microsoft/xal/crypto/Ecdsa;->writeFixed([BIILjava/io/ByteArrayOutputStream;)V

    invoke-virtual {v2}, Ljava/io/ByteArrayOutputStream;->toByteArray()[B

    move-result-object p0

    return-object p0
.end method

.method public static restoreKeyAndId(Landroid/content/Context;)Lcom/microsoft/xal/crypto/Ecdsa;
    .locals 8
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/GeneralSecurityException;
        }
    .end annotation

    move-object v7, p0

    const-string v6, "Ecdsa.restoreKeyAndId 进入（native 开始取客户端签名密钥）"

    invoke-static {v6}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    const-string v0, "com.microsoft.xal.crypto"

    const/4 v1, 0x0

    invoke-virtual {p0, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p0

    const-string v0, "id"

    const-string v1, ""

    invoke-interface {p0, v0, v1}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v0

    const-string v2, "public"

    invoke-interface {p0, v2, v1}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v2

    const-string v3, "private"

    invoke-interface {p0, v3, v1}, Landroid/content/SharedPreferences;->getString(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;

    move-result-object v1

    invoke-virtual {v0}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_1

    invoke-virtual {v2}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-nez v3, :cond_1

    invoke-virtual {v1}, Ljava/lang/String;->isEmpty()Z

    move-result v3

    if-eqz v3, :cond_0

    goto :goto_0

    :cond_0
    const-string p0, "EC"

    invoke-static {p0}, Ljava/security/KeyFactory;->getInstance(Ljava/lang/String;)Ljava/security/KeyFactory;

    move-result-object p0

    new-instance v3, Lcom/microsoft/xal/crypto/Ecdsa;

    invoke-direct {v3}, Lcom/microsoft/xal/crypto/Ecdsa;-><init>()V

    iput-object v0, v3, Lcom/microsoft/xal/crypto/Ecdsa;->uniqueId:Ljava/lang/String;

    new-instance v0, Ljava/security/KeyPair;

    new-instance v4, Ljava/security/spec/X509EncodedKeySpec;

    const/16 v5, 0xb

    invoke-static {v2, v5}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object v2

    invoke-direct {v4, v2}, Ljava/security/spec/X509EncodedKeySpec;-><init>([B)V

    invoke-virtual {p0, v4}, Ljava/security/KeyFactory;->generatePublic(Ljava/security/spec/KeySpec;)Ljava/security/PublicKey;

    move-result-object v2

    new-instance v4, Ljava/security/spec/PKCS8EncodedKeySpec;

    invoke-static {v1, v5}, Landroid/util/Base64;->decode(Ljava/lang/String;I)[B

    move-result-object v1

    invoke-direct {v4, v1}, Ljava/security/spec/PKCS8EncodedKeySpec;-><init>([B)V

    invoke-virtual {p0, v4}, Ljava/security/KeyFactory;->generatePrivate(Ljava/security/spec/KeySpec;)Ljava/security/PrivateKey;

    move-result-object p0

    invoke-direct {v0, v2, p0}, Ljava/security/KeyPair;-><init>(Ljava/security/PublicKey;Ljava/security/PrivateKey;)V

    iput-object v0, v3, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    const-string v6, "Ecdsa.restoreKeyAndId → 已存在密钥，直接返回"

    invoke-static {v6}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    return-object v3

    :cond_1
    :goto_0
    invoke-interface {p0}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->clear()Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->apply()V

    const-string v6, "Ecdsa.restoreKeyAndId → 无已存密钥，主动生成 secp256r1 新密钥"

    invoke-static {v6}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    new-instance v3, Lcom/microsoft/xal/crypto/Ecdsa;

    invoke-direct {v3}, Lcom/microsoft/xal/crypto/Ecdsa;-><init>()V

    invoke-static {}, Ljava/util/UUID;->randomUUID()Ljava/util/UUID;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/UUID;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {v3, v0}, Lcom/microsoft/xal/crypto/Ecdsa;->generateKey(Ljava/lang/String;)V

    invoke-virtual {v3, v7, v0}, Lcom/microsoft/xal/crypto/Ecdsa;->storeKeyPairAndId(Landroid/content/Context;Ljava/lang/String;)Z

    const-string v6, "Ecdsa.restoreKeyAndId → 已生成并持久化，返回实例"

    invoke-static {v6}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    return-object v3
.end method

.method private static writeFixed([BIILjava/io/ByteArrayOutputStream;)V
    .locals 3

    :goto_0
    const/16 v0, 0x20

    if-le p2, v0, :cond_0

    aget-byte v1, p0, p1

    if-nez v1, :cond_0

    add-int/lit8 p1, p1, 0x1

    add-int/lit8 p2, p2, -0x1

    goto :goto_0

    :cond_0
    move v1, p2

    :goto_1
    if-ge v1, v0, :cond_1

    const/4 v2, 0x0

    invoke-virtual {p3, v2}, Ljava/io/ByteArrayOutputStream;->write(I)V

    add-int/lit8 v1, v1, 0x1

    goto :goto_1

    :cond_1
    invoke-virtual {p3, p0, p1, p2}, Ljava/io/ByteArrayOutputStream;->write([BII)V

    return-void
.end method


# virtual methods
.method public generateKey(Ljava/lang/String;)V
    .locals 4
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/GeneralSecurityException;
        }
    .end annotation

    const-string v3, "Ecdsa.generateKey 进入（生成 secp256r1 新密钥）"

    invoke-static {v3}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    const-string v0, "EC"

    invoke-static {v0}, Ljava/security/KeyPairGenerator;->getInstance(Ljava/lang/String;)Ljava/security/KeyPairGenerator;

    move-result-object v0

    new-instance v1, Ljava/security/spec/ECGenParameterSpec;

    const-string v2, "secp256r1"

    invoke-direct {v1, v2}, Ljava/security/spec/ECGenParameterSpec;-><init>(Ljava/lang/String;)V

    invoke-virtual {v0, v1}, Ljava/security/KeyPairGenerator;->initialize(Ljava/security/spec/AlgorithmParameterSpec;)V

    iput-object p1, p0, Lcom/microsoft/xal/crypto/Ecdsa;->uniqueId:Ljava/lang/String;

    invoke-virtual {v0}, Ljava/security/KeyPairGenerator;->generateKeyPair()Ljava/security/KeyPair;

    move-result-object p1

    iput-object p1, p0, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    return-void
.end method

.method public getPublicKey()Lcom/microsoft/xal/crypto/EccPubKey;
    .locals 1

    new-instance v0, Lcom/microsoft/xal/crypto/EccPubKey;

    iget-object p0, p0, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    invoke-virtual {p0}, Ljava/security/KeyPair;->getPublic()Ljava/security/PublicKey;

    move-result-object p0

    check-cast p0, Ljava/security/interfaces/ECPublicKey;

    invoke-direct {v0, p0}, Lcom/microsoft/xal/crypto/EccPubKey;-><init>(Ljava/security/interfaces/ECPublicKey;)V

    return-object v0
.end method

.method public getUniqueId()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/Ecdsa;->uniqueId:Ljava/lang/String;

    return-object p0
.end method

.method public hashAndSign([B)[B
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/GeneralSecurityException;
        }
    .end annotation

    new-instance v0, Lcom/microsoft/xal/crypto/ShaHasher;

    invoke-direct {v0}, Lcom/microsoft/xal/crypto/ShaHasher;-><init>()V

    invoke-virtual {v0, p1}, Lcom/microsoft/xal/crypto/ShaHasher;->AddBytes([B)V

    invoke-virtual {v0}, Lcom/microsoft/xal/crypto/ShaHasher;->SignHash()[B

    move-result-object p1

    invoke-virtual {p0, p1}, Lcom/microsoft/xal/crypto/Ecdsa;->sign([B)[B

    move-result-object p0

    return-object p0
.end method

.method public sign([B)[B
    .locals 2
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/GeneralSecurityException;
        }
    .end annotation

    const-string v1, "Ecdsa.sign 进入（native 正在签 client_assertion）"

    invoke-static {v1}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    const-string v0, "NONEwithECDSA"

    invoke-static {v0}, Ljava/security/Signature;->getInstance(Ljava/lang/String;)Ljava/security/Signature;

    move-result-object v0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    invoke-virtual {p0}, Ljava/security/KeyPair;->getPrivate()Ljava/security/PrivateKey;

    move-result-object p0

    invoke-virtual {v0, p0}, Ljava/security/Signature;->initSign(Ljava/security/PrivateKey;)V

    invoke-virtual {v0, p1}, Ljava/security/Signature;->update([B)V

    invoke-virtual {v0}, Ljava/security/Signature;->sign()[B

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xal/crypto/Ecdsa;->derToP1363([B)[B

    move-result-object p0

    return-object p0
.end method

.method public storeKeyPairAndId(Landroid/content/Context;Ljava/lang/String;)Z
    .locals 3

    const-string v2, "Ecdsa.storeKeyPairAndId 进入（持久化 id/public/private）"

    invoke-static {v2}, Lcom/mineways/magicloader/XalHttpLog;->bridge(Ljava/lang/String;)V

    const-string v0, "com.microsoft.xal.crypto"

    const/4 v1, 0x0

    invoke-virtual {p1, v0, v1}, Landroid/content/Context;->getSharedPreferences(Ljava/lang/String;I)Landroid/content/SharedPreferences;

    move-result-object p1

    invoke-interface {p1}, Landroid/content/SharedPreferences;->edit()Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    const-string v0, "id"

    invoke-interface {p1, v0, p2}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    iget-object p2, p0, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    invoke-virtual {p2}, Ljava/security/KeyPair;->getPublic()Ljava/security/PublicKey;

    move-result-object p2

    invoke-interface {p2}, Ljava/security/PublicKey;->getEncoded()[B

    move-result-object p2

    const/16 v0, 0xb

    invoke-static {p2, v0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p2

    const-string v1, "public"

    invoke-interface {p1, v1, p2}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p1

    iget-object p0, p0, Lcom/microsoft/xal/crypto/Ecdsa;->keyPair:Ljava/security/KeyPair;

    invoke-virtual {p0}, Ljava/security/KeyPair;->getPrivate()Ljava/security/PrivateKey;

    move-result-object p0

    invoke-interface {p0}, Ljava/security/PrivateKey;->getEncoded()[B

    move-result-object p0

    invoke-static {p0, v0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p0

    const-string p2, "private"

    invoke-interface {p1, p2, p0}, Landroid/content/SharedPreferences$Editor;->putString(Ljava/lang/String;Ljava/lang/String;)Landroid/content/SharedPreferences$Editor;

    move-result-object p0

    invoke-interface {p0}, Landroid/content/SharedPreferences$Editor;->commit()Z

    move-result p0

    const-string v2, "Ecdsa.storeKeyPairAndId 返回"

    invoke-static {v2, p0}, Lcom/mineways/magicloader/XalHttpLog;->traceStep(Ljava/lang/String;Z)V

    return p0
.end method
