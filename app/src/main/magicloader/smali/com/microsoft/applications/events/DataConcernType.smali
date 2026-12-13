.class public final enum Lcom/microsoft/applications/events/DataConcernType;
.super Ljava/lang/Enum;


# annotations
.annotation system Ldalvik/annotation/Signature;
    value = {
        "Ljava/lang/Enum<",
        "Lcom/microsoft/applications/events/DataConcernType;",
        ">;"
    }
.end annotation


# static fields
.field private static final synthetic $VALUES:[Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum Content:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum DemographicInfoCountryRegion:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum DemographicInfoLanguage:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum Directory:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum ExternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum FieldNameImpliesLocation:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum FileNameOrExtension:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum FileSharingUrl:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum InScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum InScopeIdentifierActiveUser:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum InternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum IpAddress:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum Location:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum MachineName:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum None:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum OutOfScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum PIDKey:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum Security:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum Url:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum UserAlias:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum UserDomain:Lcom/microsoft/applications/events/DataConcernType;

.field public static final enum UserName:Lcom/microsoft/applications/events/DataConcernType;


# instance fields
.field private final m_value:I


# direct methods
.method private static synthetic $values()[Lcom/microsoft/applications/events/DataConcernType;
    .locals 23

    sget-object v1, Lcom/microsoft/applications/events/DataConcernType;->None:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v2, Lcom/microsoft/applications/events/DataConcernType;->Content:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v3, Lcom/microsoft/applications/events/DataConcernType;->DemographicInfoCountryRegion:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v4, Lcom/microsoft/applications/events/DataConcernType;->DemographicInfoLanguage:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v5, Lcom/microsoft/applications/events/DataConcernType;->Directory:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v6, Lcom/microsoft/applications/events/DataConcernType;->ExternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v7, Lcom/microsoft/applications/events/DataConcernType;->FieldNameImpliesLocation:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v8, Lcom/microsoft/applications/events/DataConcernType;->FileNameOrExtension:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v9, Lcom/microsoft/applications/events/DataConcernType;->FileSharingUrl:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v10, Lcom/microsoft/applications/events/DataConcernType;->InScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v11, Lcom/microsoft/applications/events/DataConcernType;->InScopeIdentifierActiveUser:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v12, Lcom/microsoft/applications/events/DataConcernType;->InternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v13, Lcom/microsoft/applications/events/DataConcernType;->IpAddress:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v14, Lcom/microsoft/applications/events/DataConcernType;->Location:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v15, Lcom/microsoft/applications/events/DataConcernType;->MachineName:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v16, Lcom/microsoft/applications/events/DataConcernType;->OutOfScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v17, Lcom/microsoft/applications/events/DataConcernType;->PIDKey:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v18, Lcom/microsoft/applications/events/DataConcernType;->Security:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v19, Lcom/microsoft/applications/events/DataConcernType;->Url:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v20, Lcom/microsoft/applications/events/DataConcernType;->UserAlias:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v21, Lcom/microsoft/applications/events/DataConcernType;->UserDomain:Lcom/microsoft/applications/events/DataConcernType;

    sget-object v22, Lcom/microsoft/applications/events/DataConcernType;->UserName:Lcom/microsoft/applications/events/DataConcernType;

    filled-new-array/range {v1 .. v22}, [Lcom/microsoft/applications/events/DataConcernType;

    move-result-object v0

    return-object v0
.end method

.method static constructor <clinit>()V
    .locals 3

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "None"

    const/4 v2, 0x0

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->None:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "Content"

    const/4 v2, 0x1

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->Content:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "DemographicInfoCountryRegion"

    const/4 v2, 0x2

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->DemographicInfoCountryRegion:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "DemographicInfoLanguage"

    const/4 v2, 0x3

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->DemographicInfoLanguage:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "Directory"

    const/4 v2, 0x4

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->Directory:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "ExternalEmailAddress"

    const/4 v2, 0x5

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->ExternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "FieldNameImpliesLocation"

    const/4 v2, 0x6

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->FieldNameImpliesLocation:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "FileNameOrExtension"

    const/4 v2, 0x7

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->FileNameOrExtension:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "FileSharingUrl"

    const/16 v2, 0x8

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->FileSharingUrl:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "InScopeIdentifier"

    const/16 v2, 0x9

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->InScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "InScopeIdentifierActiveUser"

    const/16 v2, 0xa

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->InScopeIdentifierActiveUser:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "InternalEmailAddress"

    const/16 v2, 0xb

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->InternalEmailAddress:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "IpAddress"

    const/16 v2, 0xc

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->IpAddress:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "Location"

    const/16 v2, 0xd

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->Location:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "MachineName"

    const/16 v2, 0xe

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->MachineName:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "OutOfScopeIdentifier"

    const/16 v2, 0xf

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->OutOfScopeIdentifier:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "PIDKey"

    const/16 v2, 0x10

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->PIDKey:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "Security"

    const/16 v2, 0x11

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->Security:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "Url"

    const/16 v2, 0x12

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->Url:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "UserAlias"

    const/16 v2, 0x13

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->UserAlias:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "UserDomain"

    const/16 v2, 0x14

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->UserDomain:Lcom/microsoft/applications/events/DataConcernType;

    new-instance v0, Lcom/microsoft/applications/events/DataConcernType;

    const-string v1, "UserName"

    const/16 v2, 0x15

    invoke-direct {v0, v1, v2, v2}, Lcom/microsoft/applications/events/DataConcernType;-><init>(Ljava/lang/String;II)V

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->UserName:Lcom/microsoft/applications/events/DataConcernType;

    invoke-static {}, Lcom/microsoft/applications/events/DataConcernType;->$values()[Lcom/microsoft/applications/events/DataConcernType;

    move-result-object v0

    sput-object v0, Lcom/microsoft/applications/events/DataConcernType;->$VALUES:[Lcom/microsoft/applications/events/DataConcernType;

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

    iput p3, p0, Lcom/microsoft/applications/events/DataConcernType;->m_value:I

    return-void
.end method

.method public static valueOf(Ljava/lang/String;)Lcom/microsoft/applications/events/DataConcernType;
    .locals 1
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8000
        }
        names = {
            null
        }
    .end annotation

    const-class v0, Lcom/microsoft/applications/events/DataConcernType;

    invoke-static {v0, p0}, Ljava/lang/Enum;->valueOf(Ljava/lang/Class;Ljava/lang/String;)Ljava/lang/Enum;

    move-result-object p0

    check-cast p0, Lcom/microsoft/applications/events/DataConcernType;

    return-object p0
.end method

.method public static values()[Lcom/microsoft/applications/events/DataConcernType;
    .locals 1

    sget-object v0, Lcom/microsoft/applications/events/DataConcernType;->$VALUES:[Lcom/microsoft/applications/events/DataConcernType;

    invoke-virtual {v0}, [Lcom/microsoft/applications/events/DataConcernType;->clone()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, [Lcom/microsoft/applications/events/DataConcernType;

    return-object v0
.end method


# virtual methods
.method getValue()I
    .locals 0

    iget p0, p0, Lcom/microsoft/applications/events/DataConcernType;->m_value:I

    return p0
.end method
