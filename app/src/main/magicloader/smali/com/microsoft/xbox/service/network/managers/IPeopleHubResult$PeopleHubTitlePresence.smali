.class public Lcom/microsoft/xbox/service/network/managers/IPeopleHubResult$PeopleHubTitlePresence;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/microsoft/xbox/service/network/managers/IPeopleHubResult;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x9
    name = "PeopleHubTitlePresence"
.end annotation


# instance fields
.field public IsCurrentlyPlaying:Z

.field public PresenceText:Ljava/lang/String;

.field public TitleId:Ljava/lang/String;

.field public TitleName:Ljava/lang/String;


# direct methods
.method public constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method
