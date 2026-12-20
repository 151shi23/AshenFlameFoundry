.class public Lcom/microsoft/xal/logging/LogEntry;
.super Ljava/lang/Object;


# instance fields
.field private final level:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

.field private final message:Ljava/lang/String;


# direct methods
.method public constructor <init>(Lcom/microsoft/xal/logging/XalLogger$LogLevel;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/microsoft/xal/logging/LogEntry;->level:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    iput-object p2, p0, Lcom/microsoft/xal/logging/LogEntry;->message:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public Level()I
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/logging/LogEntry;->level:Lcom/microsoft/xal/logging/XalLogger$LogLevel;

    invoke-virtual {p0}, Lcom/microsoft/xal/logging/XalLogger$LogLevel;->ToInt()I

    move-result p0

    return p0
.end method

.method public Message()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xal/logging/LogEntry;->message:Ljava/lang/String;

    return-object p0
.end method
