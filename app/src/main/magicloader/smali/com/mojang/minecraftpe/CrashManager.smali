.class public Lcom/mojang/minecraftpe/CrashManager;
.super Ljava/lang/Object;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public getCrashUploadURI()Ljava/lang/String;
    .locals 0

    const-string p0, "http://localhost:1234/"

    return-object p0
.end method

.method public getExceptionUploadURI()Ljava/lang/String;
    .locals 0

    const-string p0, "http://localhost:1234/"

    return-object p0
.end method

.method public uploadCrashFile(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;
    .locals 0

    const/4 p0, 0x0

    return-object p0
.end method
