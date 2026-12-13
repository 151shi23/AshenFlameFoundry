.class public Lcom/microsoft/applications/events/EventPropertyLongArrayValue;
.super Lcom/microsoft/applications/events/EventPropertyValue;


# instance fields
.field private final m_value:[J


# direct methods
.method public constructor <init>([J)V
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_LONG_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    invoke-direct {p0, v0}, Lcom/microsoft/applications/events/EventPropertyValue;-><init>(Lcom/microsoft/applications/events/EventPropertyType;)V

    if-eqz p1, :cond_0

    array-length v0, p1

    if-eqz v0, :cond_0

    iput-object p1, p0, Lcom/microsoft/applications/events/EventPropertyLongArrayValue;->m_value:[J

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "value is null or empty"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method


# virtual methods
.method public getLongArray()[J
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/EventPropertyLongArrayValue;->m_value:[J

    return-object p0
.end method
