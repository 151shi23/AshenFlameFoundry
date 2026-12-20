.class public Lcom/microsoft/xbox/service/notification/NotificationFirebaseMessagingService;
.super Lcom/google/firebase/messaging/FirebaseMessagingService;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Lcom/google/firebase/messaging/FirebaseMessagingService;-><init>()V

    return-void
.end method


# virtual methods
.method public onNewToken(Ljava/lang/String;)V
    .locals 0

    invoke-static {p0}, Lcom/mojang/minecraftpe/NotificationListenerService;->refreshDeviceRegistrationToken(Landroid/content/Context;)V

    return-void
.end method
