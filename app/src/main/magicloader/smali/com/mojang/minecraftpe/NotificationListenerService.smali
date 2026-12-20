.class public final Lcom/mojang/minecraftpe/NotificationListenerService;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/mojang/minecraftpe/NotificationListenerService$TokenCallback;
    }
.end annotation


# direct methods
.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static getDeviceRegistrationToken()Ljava/lang/String;
    .locals 1

    const-string v0, ""

    return-object v0
.end method

.method public static initialize(Landroid/content/Context;)V
    .locals 0

    return-void
.end method

.method public static initialize(Landroid/content/Context;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    return-void
.end method

.method public static native nativePushNotificationReceived(ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
.end method

.method public static onMinecraftForeground(Landroid/content/Context;)V
    .locals 0

    return-void
.end method

.method public static refreshDeviceRegistrationToken(Landroid/content/Context;)V
    .locals 0

    return-void
.end method

.method public static requestDeviceRegistrationToken(Lcom/mojang/minecraftpe/NotificationListenerService$TokenCallback;)V
    .locals 1

    if-eqz p0, :cond_0

    const-string v0, ""

    invoke-interface {p0, v0}, Lcom/mojang/minecraftpe/NotificationListenerService$TokenCallback;->onToken(Ljava/lang/String;)V

    :cond_0
    return-void
.end method

.method public static setNativeReady(Z)V
    .locals 0

    return-void
.end method
