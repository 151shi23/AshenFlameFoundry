.class public Lcom/microsoft/xal/crypto/SecureRandom;
.super Ljava/lang/Object;


# static fields
.field private static final RANDOM:Ljava/security/SecureRandom;


# direct methods
.method static constructor <clinit>()V
    .locals 1

    new-instance v0, Ljava/security/SecureRandom;

    invoke-direct {v0}, Ljava/security/SecureRandom;-><init>()V

    sput-object v0, Lcom/microsoft/xal/crypto/SecureRandom;->RANDOM:Ljava/security/SecureRandom;

    return-void
.end method

.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static GenerateRandomBytes(I)[B
    .locals 1

    new-array p0, p0, [B

    sget-object v0, Lcom/microsoft/xal/crypto/SecureRandom;->RANDOM:Ljava/security/SecureRandom;

    invoke-virtual {v0, p0}, Ljava/security/SecureRandom;->nextBytes([B)V

    return-object p0
.end method
