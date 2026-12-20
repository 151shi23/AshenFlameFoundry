.class public Lcom/microsoft/xal/crypto/ShaHasher;
.super Ljava/lang/Object;


# instance fields
.field private final digest:Ljava/security/MessageDigest;


# direct methods
.method public constructor <init>()V
    .locals 1
    .annotation system Ldalvik/annotation/Throws;
        value = {
            Ljava/security/NoSuchAlgorithmException;
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    const-string v0, "SHA-256"

    invoke-static {v0}, Ljava/security/MessageDigest;->getInstance(Ljava/lang/String;)Ljava/security/MessageDigest;

    move-result-object v0

    iput-object v0, p0, Lcom/microsoft/xal/crypto/ShaHasher;->digest:Ljava/security/MessageDigest;

    return-void
.end method


# virtual methods
.method public AddBytes([B)V
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/ShaHasher;->digest:Ljava/security/MessageDigest;

    invoke-virtual {p0, p1}, Ljava/security/MessageDigest;->update([B)V

    return-void
.end method

.method public SignHash()[B
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/crypto/ShaHasher;->digest:Ljava/security/MessageDigest;

    invoke-virtual {p0}, Ljava/security/MessageDigest;->digest()[B

    move-result-object p0

    return-object p0
.end method
