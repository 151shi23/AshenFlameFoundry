.class final enum Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xal/browser/BrowserLaunchActivity;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x401a
    name = "WebResult"
.end annotation

.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

.field public static final enum CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

.field public static final enum FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

.field public static final enum SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;


# direct methods
.method private static synthetic $values()[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;
    .locals 3

    sget-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    sget-object v1, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    sget-object v2, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    filled-new-array {v0, v1, v2}, [Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    const-string v1, "SUCCESS"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->SUCCESS:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    new-instance v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    const-string v1, "FAIL"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->FAIL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    new-instance v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    const-string v1, "CANCEL"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;-><init>(Ljava/lang/String;I)V

    sput-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->CANCEL:Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-static {}, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->$values()[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    move-result-object v0

    sput-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->$VALUES:[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;I)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000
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

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;
    .locals 1

    sget-object v0, Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->$VALUES:[Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    invoke-virtual {v0}, [Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/xal/browser/BrowserLaunchActivity$WebResult;

    return-object v0
.end method
