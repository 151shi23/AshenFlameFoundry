.class public Lcom/microsoft/xal/crypto/EccPubKey;
.super Ljava/lang/Object;


# static fields
.field private static final BASE64_FLAGS:I = 0xb

.field private static final COORDINATE_BYTES:I = 0x20


# instance fields
.field private final key:Ljava/security/interfaces/ECPublicKey;


# direct methods
.method public constructor <init>(Ljava/security/interfaces/ECPublicKey;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xal/crypto/EccPubKey;->key:Ljava/security/interfaces/ECPublicKey;

    return-void
.end method

.method private static encode(Ljava/math/BigInteger;)Ljava/lang/String;
    .locals 4

    invoke-virtual {p0}, Ljava/math/BigInteger;->toByteArray()[B

    move-result-object p0

    const/16 v0, 0x20

    new-array v1, v0, [B

    array-length v2, p0

    invoke-static {v2, v0}, Ljava/lang/Math;->min(II)I

    move-result v0

    array-length v2, p0

    sub-int/2addr v2, v0

    rsub-int/lit8 v3, v0, 0x20

    invoke-static {p0, v2, v1, v3, v0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    const/16 p0, 0xb

    invoke-static {v1, p0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method


# virtual methods
.method public getBase64UrlX()Ljava/lang/String;
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xal/crypto/EccPubKey;->getX()Ljava/math/BigInteger;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xal/crypto/EccPubKey;->encode(Ljava/math/BigInteger;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getBase64UrlY()Ljava/lang/String;
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xal/crypto/EccPubKey;->getY()Ljava/math/BigInteger;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xal/crypto/EccPubKey;->encode(Ljava/math/BigInteger;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getX()Ljava/math/BigInteger;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/EccPubKey;->key:Ljava/security/interfaces/ECPublicKey;

    invoke-interface {p0}, Ljava/security/interfaces/ECPublicKey;->getW()Ljava/security/spec/ECPoint;

    move-result-object p0

    invoke-virtual {p0}, Ljava/security/spec/ECPoint;->getAffineX()Ljava/math/BigInteger;

    move-result-object p0

    return-object p0
.end method

.method public getY()Ljava/math/BigInteger;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/EccPubKey;->key:Ljava/security/interfaces/ECPublicKey;

    invoke-interface {p0}, Ljava/security/interfaces/ECPublicKey;->getW()Ljava/security/spec/ECPoint;

    move-result-object p0

    invoke-virtual {p0}, Ljava/security/spec/ECPoint;->getAffineY()Ljava/math/BigInteger;

    move-result-object p0

    return-object p0
.end method
