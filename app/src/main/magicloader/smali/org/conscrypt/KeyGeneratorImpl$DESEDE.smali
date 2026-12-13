.class public final Lorg/conscrypt/KeyGeneratorImpl$DESEDE;
.super Lorg/conscrypt/KeyGeneratorImpl;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lorg/conscrypt/KeyGeneratorImpl;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "DESEDE"
.end annotation


# direct methods
.method public constructor <init>()V
    .locals 3

    const/16 v0, 0xc0

    const/4 v1, 0x0

    const-string v2, "DESEDE"

    invoke-direct {p0, v2, v0, v1}, Lorg/conscrypt/KeyGeneratorImpl;-><init>(Ljava/lang/String;ILorg/conscrypt/KeyGeneratorImpl$1;)V

    return-void
.end method


# virtual methods
.method protected checkKeySize(I)V
    .locals 0

    const/16 p0, 0x70

    if-eq p1, p0, :cond_1

    const/16 p0, 0xa8

    if-ne p1, p0, :cond_0

    goto :goto_0

    :cond_0
    new-instance p0, Ljava/security/InvalidParameterException;

    const-string p1, "Key size must be either 112 or 168 bits"

    invoke-direct {p0, p1}, Ljava/security/InvalidParameterException;-><init>(Ljava/lang/String;)V

    throw p0

    :cond_1
    :goto_0
    return-void
.end method

.method protected doKeyGeneration(I)[B
    .locals 4

    const/16 v0, 0x18

    new-array v1, v0, [B

    iget-object p0, p0, Lorg/conscrypt/KeyGeneratorImpl$DESEDE;->secureRandom:Ljava/security/SecureRandom;

    invoke-virtual {p0, v1}, Ljava/security/SecureRandom;->nextBytes([B)V

    const/4 p0, 0x0

    move v2, p0

    :goto_0
    if-ge v2, v0, :cond_1

    aget-byte v3, v1, v2

    invoke-static {v3}, Ljava/lang/Integer;->bitCount(I)I

    move-result v3

    rem-int/lit8 v3, v3, 0x2

    if-nez v3, :cond_0

    aget-byte v3, v1, v2

    xor-int/lit8 v3, v3, 0x1

    int-to-byte v3, v3

    aput-byte v3, v1, v2

    :cond_0
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    :cond_1
    const/16 v0, 0xe

    if-ne p1, v0, :cond_2

    const/16 p1, 0x10

    const/16 v0, 0x8

    invoke-static {v1, p0, v1, p1, v0}, Ljava/lang/System;->arraycopy(Ljava/lang/Object;ILjava/lang/Object;II)V

    :cond_2
    return-object v1
.end method
