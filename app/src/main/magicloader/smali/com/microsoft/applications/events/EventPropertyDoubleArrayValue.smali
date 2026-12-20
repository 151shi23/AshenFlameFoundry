.class public Lcom/microsoft/applications/events/EventPropertyDoubleArrayValue;
.super Lcom/microsoft/applications/events/EventPropertyValue;


# instance fields
.field private final m_value:[D


# direct methods
.method public constructor <init>([D)V
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/EventPropertyType;->TYPE_DOUBLE_ARRAY:Lcom/microsoft/applications/events/EventPropertyType;

    invoke-direct {p0, v0}, Lcom/microsoft/applications/events/EventPropertyValue;-><init>(Lcom/microsoft/applications/events/EventPropertyType;)V

    if-eqz p1, :cond_0

    array-length v0, p1

    if-eqz v0, :cond_0

    iput-object p1, p0, Lcom/microsoft/applications/events/EventPropertyDoubleArrayValue;->m_value:[D

    return-void

    :cond_0
    new-instance p0, Ljava/lang/IllegalArgumentException;

    const-string p1, "value is null or empty"

    invoke-direct {p0, p1}, Ljava/lang/IllegalArgumentException;-><init>(Ljava/lang/String;)V

    throw p0
.end method


# virtual methods
.method public getDoubleArray()[D
    .locals 0

    iget-object p0, p0, Lcom/microsoft/applications/events/EventPropertyDoubleArrayValue;->m_value:[D

    return-object p0
.end method
