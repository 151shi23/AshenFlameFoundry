.class public Lcom/microsoft/applications/events/EventPropertyStringValue;
.super Lcom/microsoft/applications/events/EventPropertyValue;


# instance fields
.field private final m_value:Ljava/lang/String;


# direct methods
.method public constructor <init>(Ljava/lang/String;)V
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_STRING:Lcom/microsoft/applications/events/EventPropertyType;

    invoke-direct {p0, v0}, Lcom/microsoft/applications/events/EventPropertyValue;-><init>(Lcom/microsoft/applications/events/EventPropertyType;)V

    if-eqz p1, :cond_0

    iput-object p1, p0, Lcom/microsoft/applications/events/EventPropertyStringValue;->m_value:Ljava/lang/String;

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "value is null"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method


# virtual methods
.method public getString()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/EventPropertyStringValue;->m_value:Ljava/lang/String;

    return-object p0
.end method
