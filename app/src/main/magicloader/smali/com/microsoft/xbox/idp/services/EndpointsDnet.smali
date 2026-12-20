.class Lcom/microsoft/xbox/idp/services/EndpointsDnet;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/microsoft/xbox/idp/services/Endpoints;


# direct methods
.method constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public accounts()Ljava/lang/String;
    .locals 0

    const-string p0, "https://accounts.dnet.xboxlive.com"

    return-object p0
.end method

.method public privacy()Ljava/lang/String;
    .locals 0

    const-string p0, "https://privacy.dnet.xboxlive.com"

    return-object p0
.end method

.method public profile()Ljava/lang/String;
    .locals 0

    const-string p0, "https://profile.dnet.xboxlive.com"

    return-object p0
.end method

.method public userAccount()Ljava/lang/String;
    .locals 0

    const-string p0, "https://accountstroubleshooter.dnet.xboxlive.com"

    return-object p0
.end method

.method public userManagement()Ljava/lang/String;
    .locals 0

    const-string p0, "https://user.mgt.dnet.xboxlive.com"

    return-object p0
.end method
