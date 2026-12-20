.class public final enum Lcom/microsoft/applications/events/PiiKind;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/PiiKind;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/PiiKind;

.field public static final enum CustomerContentKind_GenericData:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum DistinguishedName:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum Fqdn:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum GenericData:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum IPv4Address:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum IPv4AddressLegacy:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum IPv6Address:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum Identity:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum MailSubject:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum None:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum PhoneNumber:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum QueryString:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum SipAddress:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum SmtpAddress:Lcom/microsoft/applications/events/PiiKind;

.field public static final enum Uri:Lcom/microsoft/applications/events/PiiKind;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/PiiKind;
    .locals 15

    sget-object v0, Lcom/microsoft/applications/events/PiiKind;->None:Lcom/microsoft/applications/events/PiiKind;

    sget-object v1, Lcom/microsoft/applications/events/PiiKind;->DistinguishedName:Lcom/microsoft/applications/events/PiiKind;

    sget-object v2, Lcom/microsoft/applications/events/PiiKind;->GenericData:Lcom/microsoft/applications/events/PiiKind;

    sget-object v3, Lcom/microsoft/applications/events/PiiKind;->IPv4Address:Lcom/microsoft/applications/events/PiiKind;

    sget-object v4, Lcom/microsoft/applications/events/PiiKind;->IPv6Address:Lcom/microsoft/applications/events/PiiKind;

    sget-object v5, Lcom/microsoft/applications/events/PiiKind;->MailSubject:Lcom/microsoft/applications/events/PiiKind;

    sget-object v6, Lcom/microsoft/applications/events/PiiKind;->PhoneNumber:Lcom/microsoft/applications/events/PiiKind;

    sget-object v7, Lcom/microsoft/applications/events/PiiKind;->QueryString:Lcom/microsoft/applications/events/PiiKind;

    sget-object v8, Lcom/microsoft/applications/events/PiiKind;->SipAddress:Lcom/microsoft/applications/events/PiiKind;

    sget-object v9, Lcom/microsoft/applications/events/PiiKind;->SmtpAddress:Lcom/microsoft/applications/events/PiiKind;

    sget-object v10, Lcom/microsoft/applications/events/PiiKind;->Identity:Lcom/microsoft/applications/events/PiiKind;

    sget-object v11, Lcom/microsoft/applications/events/PiiKind;->Uri:Lcom/microsoft/applications/events/PiiKind;

    sget-object v12, Lcom/microsoft/applications/events/PiiKind;->Fqdn:Lcom/microsoft/applications/events/PiiKind;

    sget-object v13, Lcom/microsoft/applications/events/PiiKind;->IPv4AddressLegacy:Lcom/microsoft/applications/events/PiiKind;

    sget-object v14, Lcom/microsoft/applications/events/PiiKind;->CustomerContentKind_GenericData:Lcom/microsoft/applications/events/PiiKind;

    filled-new-array/range {v0 .. v14}, [Lcom/microsoft/applications/events/PiiKind;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 4

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "None"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->None:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "DistinguishedName"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->DistinguishedName:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "GenericData"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->GenericData:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "IPv4Address"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->IPv4Address:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "IPv6Address"

    const/4 v2, 0x4

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->IPv6Address:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "MailSubject"

    const/4 v2, 0x5

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->MailSubject:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "PhoneNumber"

    const/4 v2, 0x6

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->PhoneNumber:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "QueryString"

    const/4 v2, 0x7

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->QueryString:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "SipAddress"

    const/16 v2, 0x8

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->SipAddress:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "SmtpAddress"

    const/16 v2, 0x9

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->SmtpAddress:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "Identity"

    const/16 v2, 0xa

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->Identity:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "Uri"

    const/16 v2, 0xb

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->Uri:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "Fqdn"

    const/16 v2, 0xc

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->Fqdn:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const-string v1, "IPv4AddressLegacy"

    const/16 v2, 0xd

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->IPv4AddressLegacy:Lcom/microsoft/applications/events/PiiKind;

    new-instance v0, Lcom/microsoft/applications/events/PiiKind;

    const/16 v1, 0xe

    const/16 v2, 0x20

    const-string v3, "CustomerContentKind_GenericData"

    invoke-direct {v0, v3, v1, v2}, Lcom/microsoft/applications/events/PiiKind;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->CustomerContentKind_GenericData:Lcom/microsoft/applications/events/PiiKind;

    invoke-static {}, Lcom/microsoft/applications/events/PiiKind;->$values()[Lcom/microsoft/applications/events/PiiKind;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/PiiKind;->$VALUES:[Lcom/microsoft/applications/events/PiiKind;

    return-void
.end method

.method private constructor <init>(Ljava/lang/String;II)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x1000,
            0x1000,
            0x0
        }
        names = {
            null,
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(I)V"
        }
    .end annotation

    invoke-direct {p0, p1, p2}, Ljava/lang/Enum;-><init>(Ljava/lang/String;I)V

    iput p3, p0, Lcom/microsoft/applications/events/PiiKind;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/PiiKind;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/PiiKind;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/PiiKind;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/PiiKind;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/PiiKind;->$VALUES:[Lcom/microsoft/applications/events/PiiKind;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/PiiKind;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/PiiKind;

    return-object v0
.end method


# virtual methods
.method public getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/PiiKind;->m_value:I

    return p0
.end method
