.class public Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/microsoft/xbox/toolkit/IProjectSpecificDataProvider;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider$ContentRestrictions;
    }
.end annotation


# static fields
.field private static final displayLocales:[[Ljava/lang/String;

.field private static final instance:Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;


# instance fields
.field private androidId:Ljava/lang/String;

.field private final blockFeaturedChild:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private gotSettings:Z

.field private isMeAdult:Z

.field private meXuid:Ljava/lang/String;

.field private final musicBlocked:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private privileges:Ljava/lang/String;

.field private final promotionalRestrictedRegions:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private final purchaseBlocked:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private scdRpsTicket:Ljava/lang/String;

.field private final serviceLocaleMapTable:Ljava/util/Hashtable;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Hashtable<",
            "Ljava/lang/String;",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field

.field private serviceLocales:[[Ljava/lang/String;

.field private final videoBlocked:Ljava/util/Set;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method static constructor <clinit>()V
    .locals 9

    const/16 v0, 0x17

    new-array v0, v0, [[Ljava/lang/String;

    const/4 v1, 0x3

    new-array v2, v1, [Ljava/lang/String;

    const-string v3, "zh_SG"

    const/4 v4, 0x0

    aput-object v3, v2, v4

    const/4 v3, 0x1

    const-string v5, "zh"

    aput-object v5, v2, v3

    const/4 v6, 0x2

    const-string v7, "CN"

    aput-object v7, v2, v6

    aput-object v2, v0, v4

    new-array v2, v1, [Ljava/lang/String;

    const-string v8, "zh_CN"

    aput-object v8, v2, v4

    aput-object v5, v2, v3

    aput-object v7, v2, v6

    aput-object v2, v0, v3

    new-array v2, v1, [Ljava/lang/String;

    const-string v7, "zh_HK"

    aput-object v7, v2, v4

    aput-object v5, v2, v3

    const-string v7, "TW"

    aput-object v7, v2, v6

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v8, "zh_TW"

    aput-object v8, v2, v4

    aput-object v5, v2, v3

    aput-object v7, v2, v6

    aput-object v2, v0, v1

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "da"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "DK"

    aput-object v5, v2, v6

    const/4 v5, 0x4

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "nl"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "NL"

    aput-object v5, v2, v6

    const/4 v5, 0x5

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v7, "GB"

    aput-object v7, v2, v6

    const/4 v7, 0x6

    aput-object v2, v0, v7

    new-array v2, v1, [Ljava/lang/String;

    const-string v7, "en_US"

    aput-object v7, v2, v4

    aput-object v5, v2, v3

    const-string v5, "US"

    aput-object v5, v2, v6

    const/4 v5, 0x7

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fi"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "FI"

    aput-object v5, v2, v6

    const/16 v5, 0x8

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fr"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "FR"

    aput-object v5, v2, v6

    const/16 v5, 0x9

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "de"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "DE"

    aput-object v5, v2, v6

    const/16 v5, 0xa

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "it"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "IT"

    aput-object v5, v2, v6

    const/16 v5, 0xb

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ja"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "JP"

    aput-object v5, v2, v6

    const/16 v5, 0xc

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ko"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "KR"

    aput-object v5, v2, v6

    const/16 v5, 0xd

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "nb"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "NO"

    aput-object v5, v2, v6

    const/16 v5, 0xe

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "pl"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "PL"

    aput-object v5, v2, v6

    const/16 v5, 0xf

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "pt_PT"

    aput-object v5, v2, v4

    const-string v5, "pt"

    aput-object v5, v2, v3

    const-string v7, "PT"

    aput-object v7, v2, v6

    const/16 v7, 0x10

    aput-object v2, v0, v7

    new-array v2, v1, [Ljava/lang/String;

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "BR"

    aput-object v5, v2, v6

    const/16 v5, 0x11

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ru"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "RU"

    aput-object v5, v2, v6

    const/16 v5, 0x12

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es_ES"

    aput-object v5, v2, v4

    const-string v5, "es"

    aput-object v5, v2, v3

    const-string v7, "ES"

    aput-object v7, v2, v6

    const/16 v7, 0x13

    aput-object v2, v0, v7

    new-array v2, v1, [Ljava/lang/String;

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "MX"

    aput-object v5, v2, v6

    const/16 v5, 0x14

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "sv"

    aput-object v5, v2, v4

    aput-object v5, v2, v3

    const-string v5, "SE"

    aput-object v5, v2, v6

    const/16 v5, 0x15

    aput-object v2, v0, v5

    new-array v1, v1, [Ljava/lang/String;

    const-string v2, "tr"

    aput-object v2, v1, v4

    const-string v2, "tr"

    aput-object v2, v1, v3

    const-string v2, "TR"

    aput-object v2, v1, v6

    const/16 v2, 0x16

    aput-object v1, v0, v2

    sput-object v0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->displayLocales:[[Ljava/lang/String;

    new-instance v0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;

    invoke-direct {v0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;-><init>()V

    sput-object v0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->instance:Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;

    return-void
.end method

.method private constructor <init>()V
    .locals 7

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->blockFeaturedChild:Ljava/util/Set;

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->musicBlocked:Ljava/util/Set;

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->promotionalRestrictedRegions:Ljava/util/Set;

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->purchaseBlocked:Ljava/util/Set;

    new-instance v0, Ljava/util/Hashtable;

    invoke-direct {v0}, Ljava/util/Hashtable;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    new-instance v0, Ljava/util/HashSet;

    invoke-direct {v0}, Ljava/util/HashSet;-><init>()V

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->videoBlocked:Ljava/util/Set;

    const/16 v0, 0x59

    new-array v0, v0, [[Ljava/lang/String;

    const/4 v1, 0x2

    new-array v2, v1, [Ljava/lang/String;

    const-string v3, "es_AR"

    const/4 v4, 0x0

    aput-object v3, v2, v4

    const/4 v3, 0x1

    const-string v5, "es-AR"

    aput-object v5, v2, v3

    aput-object v2, v0, v4

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "AR"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    aput-object v2, v0, v3

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_AU"

    aput-object v5, v2, v4

    const-string v5, "en-AU"

    aput-object v5, v2, v3

    aput-object v2, v0, v1

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "AU"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/4 v5, 0x3

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "de_AT"

    aput-object v5, v2, v4

    const-string v5, "de-AT"

    aput-object v5, v2, v3

    const/4 v6, 0x4

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "AT"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/4 v5, 0x5

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fr_BE"

    aput-object v5, v2, v4

    const-string v5, "fr-BE"

    aput-object v5, v2, v3

    const/4 v6, 0x6

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "nl_BE"

    aput-object v6, v2, v4

    const-string v6, "nl-BE"

    aput-object v6, v2, v3

    const/4 v6, 0x7

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "BE"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x8

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "pt_BR"

    aput-object v5, v2, v4

    const-string v5, "pt-BR"

    aput-object v5, v2, v3

    const/16 v6, 0x9

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "BR"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0xa

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_CA"

    aput-object v5, v2, v4

    const-string v5, "en-CA"

    aput-object v5, v2, v3

    const/16 v6, 0xb

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "fr_CA"

    aput-object v6, v2, v4

    const-string v6, "fr-CA"

    aput-object v6, v2, v3

    const/16 v6, 0xc

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "CA"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0xd

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_CZ"

    aput-object v5, v2, v4

    const-string v5, "en-CZ"

    aput-object v5, v2, v3

    const/16 v6, 0xe

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "CZ"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0xf

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "da_DK"

    aput-object v5, v2, v4

    const-string v5, "da-DK"

    aput-object v5, v2, v3

    const/16 v6, 0x10

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "DK"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x11

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fi_FI"

    aput-object v5, v2, v4

    const-string v5, "fi-FI"

    aput-object v5, v2, v3

    const/16 v6, 0x12

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "FI"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x13

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fr_FR"

    aput-object v5, v2, v4

    const-string v5, "fr-FR"

    aput-object v5, v2, v3

    const/16 v6, 0x14

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "FR"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x15

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "de_DE"

    aput-object v5, v2, v4

    const-string v5, "de-DE"

    aput-object v5, v2, v3

    const/16 v6, 0x16

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "DE"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x17

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_GR"

    aput-object v5, v2, v4

    const-string v5, "en-GR"

    aput-object v5, v2, v3

    const/16 v6, 0x18

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "GR"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x19

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_HK"

    aput-object v5, v2, v4

    const-string v5, "en-HK"

    aput-object v5, v2, v3

    const/16 v6, 0x1a

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "zh_HK"

    aput-object v6, v2, v4

    const-string v6, "zh-HK"

    aput-object v6, v2, v3

    const/16 v6, 0x1b

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "HK"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x1c

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_HU"

    aput-object v5, v2, v4

    const-string v5, "en-HU"

    aput-object v5, v2, v3

    const/16 v6, 0x1d

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "HU"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x1e

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_IN"

    aput-object v5, v2, v4

    const-string v5, "en-IN"

    aput-object v5, v2, v3

    const/16 v6, 0x1f

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "IN"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x20

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_GB"

    aput-object v5, v2, v4

    const-string v5, "en-GB"

    aput-object v5, v2, v3

    const/16 v6, 0x21

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "GB"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x22

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_IL"

    aput-object v5, v2, v4

    const-string v5, "en-IL"

    aput-object v5, v2, v3

    const/16 v6, 0x23

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "IL"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x24

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "it_IT"

    aput-object v5, v2, v4

    const-string v5, "it-IT"

    aput-object v5, v2, v3

    const/16 v6, 0x25

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "IT"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x26

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ja_JP"

    aput-object v5, v2, v4

    const-string v5, "ja-JP"

    aput-object v5, v2, v3

    const/16 v6, 0x27

    aput-object v2, v0, v6

    new-array v2, v1, [Ljava/lang/String;

    const-string v6, "JP"

    aput-object v6, v2, v4

    aput-object v5, v2, v3

    const/16 v5, 0x28

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "zh_CN"

    aput-object v5, v2, v4

    const-string v5, "zh-CN"

    aput-object v5, v2, v3

    const/16 v5, 0x29

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "CN"

    aput-object v5, v2, v4

    const-string v5, "zh-CN"

    aput-object v5, v2, v3

    const/16 v5, 0x2a

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es_MX"

    aput-object v5, v2, v4

    const-string v5, "es-MX"

    aput-object v5, v2, v3

    const/16 v5, 0x2b

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "MX"

    aput-object v5, v2, v4

    const-string v5, "es-MX"

    aput-object v5, v2, v3

    const/16 v5, 0x2c

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es_CL"

    aput-object v5, v2, v4

    const-string v5, "es-CL"

    aput-object v5, v2, v3

    const/16 v5, 0x2d

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "CL"

    aput-object v5, v2, v4

    const-string v5, "es-CL"

    aput-object v5, v2, v3

    const/16 v5, 0x2e

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es_CO"

    aput-object v5, v2, v4

    const-string v5, "es-CO"

    aput-object v5, v2, v3

    const/16 v5, 0x2f

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "CO"

    aput-object v5, v2, v4

    const-string v5, "es-CO"

    aput-object v5, v2, v3

    const/16 v5, 0x30

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "nl_NL"

    aput-object v5, v2, v4

    const-string v5, "nl-NL"

    aput-object v5, v2, v3

    const/16 v5, 0x31

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "NL"

    aput-object v5, v2, v4

    const-string v5, "nl-NL"

    aput-object v5, v2, v3

    const/16 v5, 0x32

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_NZ"

    aput-object v5, v2, v4

    const-string v5, "en-NZ"

    aput-object v5, v2, v3

    const/16 v5, 0x33

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "NZ"

    aput-object v5, v2, v4

    const-string v5, "en-NZ"

    aput-object v5, v2, v3

    const/16 v5, 0x34

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "nb_NO"

    aput-object v5, v2, v4

    const-string v5, "nb-NO"

    aput-object v5, v2, v3

    const/16 v5, 0x35

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "NO"

    aput-object v5, v2, v4

    const-string v5, "nb-NO"

    aput-object v5, v2, v3

    const/16 v5, 0x36

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "pl_PL"

    aput-object v5, v2, v4

    const-string v5, "pl-PL"

    aput-object v5, v2, v3

    const/16 v5, 0x37

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "PL"

    aput-object v5, v2, v4

    const-string v5, "pl-PL"

    aput-object v5, v2, v3

    const/16 v5, 0x38

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "pt_PT"

    aput-object v5, v2, v4

    const-string v5, "pt-PT"

    aput-object v5, v2, v3

    const/16 v5, 0x39

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "PT"

    aput-object v5, v2, v4

    const-string v5, "pt-PT"

    aput-object v5, v2, v3

    const/16 v5, 0x3a

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ru_RU"

    aput-object v5, v2, v4

    const-string v5, "ru-RU"

    aput-object v5, v2, v3

    const/16 v5, 0x3b

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "RU"

    aput-object v5, v2, v4

    const-string v5, "ru-RU"

    aput-object v5, v2, v3

    const/16 v5, 0x3c

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_SA"

    aput-object v5, v2, v4

    const-string v5, "en-SA"

    aput-object v5, v2, v3

    const/16 v5, 0x3d

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "SA"

    aput-object v5, v2, v4

    const-string v5, "en-SA"

    aput-object v5, v2, v3

    const/16 v5, 0x3e

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_SG"

    aput-object v5, v2, v4

    const-string v5, "en-SG"

    aput-object v5, v2, v3

    const/16 v5, 0x3f

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "zh_SG"

    aput-object v5, v2, v4

    const-string v5, "zh-SG"

    aput-object v5, v2, v3

    const/16 v5, 0x40

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "SG"

    aput-object v5, v2, v4

    const-string v5, "en-SG"

    aput-object v5, v2, v3

    const/16 v5, 0x41

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_SK"

    aput-object v5, v2, v4

    const-string v5, "en-SK"

    aput-object v5, v2, v3

    const/16 v5, 0x42

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "SK"

    aput-object v5, v2, v4

    const-string v5, "en-SK"

    aput-object v5, v2, v3

    const/16 v5, 0x43

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_ZA"

    aput-object v5, v2, v4

    const-string v5, "en-ZA"

    aput-object v5, v2, v3

    const/16 v5, 0x44

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ZA"

    aput-object v5, v2, v4

    const-string v5, "en-ZA"

    aput-object v5, v2, v3

    const/16 v5, 0x45

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "ko_KR"

    aput-object v5, v2, v4

    const-string v5, "ko-KR"

    aput-object v5, v2, v3

    const/16 v5, 0x46

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "KR"

    aput-object v5, v2, v4

    const-string v5, "ko-KR"

    aput-object v5, v2, v3

    const/16 v5, 0x47

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es_ES"

    aput-object v5, v2, v4

    const-string v5, "es-ES"

    aput-object v5, v2, v3

    const/16 v5, 0x48

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "es"

    aput-object v5, v2, v4

    const-string v5, "es-ES"

    aput-object v5, v2, v3

    const/16 v5, 0x49

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "de_CH"

    aput-object v5, v2, v4

    const-string v5, "de-CH"

    aput-object v5, v2, v3

    const/16 v5, 0x4a

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "fr_CH"

    aput-object v5, v2, v4

    const-string v5, "fr-CH"

    aput-object v5, v2, v3

    const/16 v5, 0x4b

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "CH"

    aput-object v5, v2, v4

    const-string v5, "fr-CH"

    aput-object v5, v2, v3

    const/16 v5, 0x4c

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "zh_TW"

    aput-object v5, v2, v4

    const-string v5, "zh-TW"

    aput-object v5, v2, v3

    const/16 v5, 0x4d

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "TW"

    aput-object v5, v2, v4

    const-string v5, "zh-TW"

    aput-object v5, v2, v3

    const/16 v5, 0x4e

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_AE"

    aput-object v5, v2, v4

    const-string v5, "en-AE"

    aput-object v5, v2, v3

    const/16 v5, 0x4f

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "AE"

    aput-object v5, v2, v4

    const-string v5, "en-AE"

    aput-object v5, v2, v3

    const/16 v5, 0x50

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_US"

    aput-object v5, v2, v4

    const-string v5, "en-US"

    aput-object v5, v2, v3

    const/16 v5, 0x51

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "US"

    aput-object v5, v2, v4

    const-string v5, "en-US"

    aput-object v5, v2, v3

    const/16 v5, 0x52

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "sv_SE"

    aput-object v5, v2, v4

    const-string v5, "sv-SE"

    aput-object v5, v2, v3

    const/16 v5, 0x53

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "SE"

    aput-object v5, v2, v4

    const-string v5, "sv-SE"

    aput-object v5, v2, v3

    const/16 v5, 0x54

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "tr_Tr"

    aput-object v5, v2, v4

    const-string v5, "tr-TR"

    aput-object v5, v2, v3

    const/16 v5, 0x55

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "Tr"

    aput-object v5, v2, v4

    const-string v5, "tr-TR"

    aput-object v5, v2, v3

    const/16 v5, 0x56

    aput-object v2, v0, v5

    new-array v2, v1, [Ljava/lang/String;

    const-string v5, "en_IE"

    aput-object v5, v2, v4

    const-string v5, "en-IE"

    aput-object v5, v2, v3

    const/16 v5, 0x57

    aput-object v2, v0, v5

    new-array v1, v1, [Ljava/lang/String;

    const-string v2, "IE"

    aput-object v2, v1, v4

    const-string v2, "en-IE"

    aput-object v2, v1, v3

    const/16 v2, 0x58

    aput-object v1, v0, v2

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocales:[[Ljava/lang/String;

    move v0, v4

    :goto_0
    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocales:[[Ljava/lang/String;

    array-length v2, v1

    if-ge v0, v2, :cond_0

    iget-object v2, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    aget-object v1, v1, v0

    aget-object v5, v1, v4

    aget-object v1, v1, v3

    invoke-virtual {v2, v5, v1}, Ljava/util/Hashtable;->put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;

    add-int/lit8 v0, v0, 0x1

    goto :goto_0

    :cond_0
    const/4 v0, 0x0

    iput-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocales:[[Ljava/lang/String;

    return-void
.end method

.method private addRegions(Ljava/lang/String;Ljava/util/Set;)V
    .locals 3
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/lang/String;",
            "Ljava/util/Set<",
            "Ljava/lang/String;",
            ">;)V"
        }
    .end annotation

    invoke-static {p1}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result p0

    if-nez p0, :cond_1

    const-string p0, "[|]"

    invoke-virtual {p1, p0}, Ljava/lang/String;->split(Ljava/lang/String;)[Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/xle/app/XLEUtil;->isNullOrEmpty([Ljava/lang/Object;)Z

    move-result p1

    if-nez p1, :cond_1

    invoke-interface {p2}, Ljava/util/Set;->clear()V

    array-length p1, p0

    const/4 v0, 0x0

    :goto_0
    if-ge v0, p1, :cond_1

    aget-object v1, p0, v0

    invoke-static {v1}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result v2

    if-nez v2, :cond_0

    invoke-interface {p2, v1}, Ljava/util/Set;->add(Ljava/lang/Object;)Z

    :cond_0
    add-int/lit8 v0, v0, 0x1

    goto :goto_0

    :cond_1
    return-void
.end method

.method private getDeviceLocale()Ljava/lang/String;
    .locals 3

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v0

    invoke-virtual {v0}, Ljava/util/Locale;->toString()Ljava/lang/String;

    move-result-object v1

    iget-object v2, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {v2, v1}, Ljava/util/Hashtable;->containsKey(Ljava/lang/Object;)Z

    move-result v2

    if-eqz v2, :cond_0

    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {p0, v1}, Ljava/util/Hashtable;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0

    :cond_0
    invoke-virtual {v0}, Ljava/util/Locale;->getCountry()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_2

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {v1, v0}, Ljava/util/Hashtable;->containsKey(Ljava/lang/Object;)Z

    move-result v1

    if-nez v1, :cond_1

    goto :goto_0

    :cond_1
    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {p0, v0}, Ljava/util/Hashtable;->get(Ljava/lang/Object;)Ljava/lang/Object;

    move-result-object p0

    check-cast p0, Ljava/lang/String;

    return-object p0

    :cond_2
    :goto_0
    const-string p0, "en-US"

    return-object p0
.end method

.method public static getInstance()Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;
    .locals 1

    sget-object v0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->instance:Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;

    return-object v0
.end method


# virtual methods
.method public ensureDisplayLocale()V
    .locals 8

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object p0

    invoke-virtual {p0}, Ljava/util/Locale;->toString()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0}, Ljava/util/Locale;->getLanguage()Ljava/lang/String;

    move-result-object v1

    invoke-virtual {p0}, Ljava/util/Locale;->getCountry()Ljava/lang/String;

    move-result-object p0

    const/4 v2, 0x0

    move v3, v2

    :goto_0
    sget-object v4, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->displayLocales:[[Ljava/lang/String;

    array-length v5, v4

    const/4 v6, 0x2

    const/4 v7, 0x1

    if-lt v3, v5, :cond_2

    move p0, v2

    :goto_1
    sget-object v0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->displayLocales:[[Ljava/lang/String;

    array-length v3, v0

    if-lt p0, v3, :cond_0

    const/4 p0, 0x0

    goto :goto_2

    :cond_0
    aget-object v3, v0, p0

    aget-object v3, v3, v2

    invoke-virtual {v3, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_1

    new-instance v1, Ljava/util/Locale;

    aget-object p0, v0, p0

    aget-object v0, p0, v7

    aget-object p0, p0, v6

    invoke-direct {v1, v0, p0}, Ljava/util/Locale;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    move-object p0, v1

    :goto_2
    if-eqz p0, :cond_4

    invoke-static {}, Lcom/microsoft/xboxtcui/XboxTcuiSdk;->getResources()Landroid/content/res/Resources;

    move-result-object v0

    invoke-virtual {v0}, Landroid/content/res/Resources;->getDisplayMetrics()Landroid/util/DisplayMetrics;

    move-result-object v0

    invoke-static {}, Lcom/microsoft/xboxtcui/XboxTcuiSdk;->getResources()Landroid/content/res/Resources;

    move-result-object v1

    invoke-virtual {v1}, Landroid/content/res/Resources;->getConfiguration()Landroid/content/res/Configuration;

    move-result-object v1

    iput-object p0, v1, Landroid/content/res/Configuration;->locale:Ljava/util/Locale;

    invoke-static {}, Lcom/microsoft/xboxtcui/XboxTcuiSdk;->getResources()Landroid/content/res/Resources;

    move-result-object p0

    invoke-virtual {p0, v1, v0}, Landroid/content/res/Resources;->updateConfiguration(Landroid/content/res/Configuration;Landroid/util/DisplayMetrics;)V

    return-void

    :cond_1
    add-int/lit8 p0, p0, 0x1

    goto :goto_1

    :cond_2
    aget-object v5, v4, v3

    aget-object v5, v5, v2

    invoke-virtual {v5, v0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_3

    add-int/lit8 v3, v3, 0x1

    goto :goto_0

    :cond_3
    aget-object v5, v4, v3

    aget-object v5, v5, v7

    invoke-virtual {v5, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-eqz v5, :cond_5

    aget-object v5, v4, v3

    aget-object v5, v5, v6

    invoke-virtual {v5, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v5

    if-nez v5, :cond_4

    goto :goto_3

    :cond_4
    return-void

    :cond_5
    :goto_3
    new-instance v5, Ljava/util/Locale;

    aget-object v4, v4, v3

    aget-object v7, v4, v7

    aget-object v4, v4, v6

    invoke-direct {v5, v7, v4}, Ljava/util/Locale;-><init>(Ljava/lang/String;Ljava/lang/String;)V

    goto :goto_0
.end method

.method public getAllowExplicitContent()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public getAutoSuggestdDataSource()Ljava/lang/String;
    .locals 0

    const-string p0, "bbxall2"

    return-object p0
.end method

.method public getCombinedContentRating()Ljava/lang/String;
    .locals 0

    const-string p0, ""

    return-object p0
.end method

.method public getConnectedLocale()Ljava/lang/String;
    .locals 0

    invoke-direct {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getDeviceLocale()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getConnectedLocale(Z)Ljava/lang/String;
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getConnectedLocale()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getContentRestrictions()Ljava/lang/String;
    .locals 5

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getRegion()Ljava/lang/String;

    move-result-object v0

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getMeMaturityLevel()I

    move-result v1

    invoke-static {v0}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result v2

    const/4 v3, 0x0

    if-nez v2, :cond_1

    const/16 v2, 0xff

    if-ne v1, v2, :cond_0

    goto :goto_0

    :cond_0
    new-instance v2, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider$ContentRestrictions;

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->isPromotionalRestricted()Z

    move-result v4

    invoke-direct {v2, p0, v0, v1, v4}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider$ContentRestrictions;-><init>(Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;Ljava/lang/String;IZ)V

    invoke-static {v2}, Lcom/microsoft/xbox/toolkit/GsonUtil;->toJsonString(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result v0

    if-nez v0, :cond_1

    invoke-virtual {p0}, Ljava/lang/String;->getBytes()[B

    move-result-object p0

    const/4 v0, 0x2

    invoke-static {p0, v0}, Landroid/util/Base64;->encodeToString([BI)Ljava/lang/String;

    move-result-object p0

    return-object p0

    :cond_1
    :goto_0
    return-object v3
.end method

.method public getCurrentSandboxID()Ljava/lang/String;
    .locals 0

    const-string p0, "PROD"

    return-object p0
.end method

.method public getInitializeComplete()Z
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getXuidString()Ljava/lang/String;

    move-result-object p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public getIsForXboxOne()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public getIsFreeAccount()Z
    .locals 0

    const/4 p0, 0x0

    return p0
.end method

.method public getIsXboxMusicSupported()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public getLegalLocale()Ljava/lang/String;
    .locals 0

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getConnectedLocale()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getMeMaturityLevel()I
    .locals 0

    invoke-static {}, Lcom/microsoft/xbox/service/model/ProfileModel;->getMeProfileModel()Lcom/microsoft/xbox/service/model/ProfileModel;

    move-result-object p0

    if-eqz p0, :cond_0

    invoke-virtual {p0}, Lcom/microsoft/xbox/service/model/ProfileModel;->getMaturityLevel()I

    move-result p0

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public getMembershipLevel()Ljava/lang/String;
    .locals 0

    invoke-static {}, Lcom/microsoft/xbox/service/model/ProfileModel;->getMeProfileModel()Lcom/microsoft/xbox/service/model/ProfileModel;

    move-result-object p0

    invoke-virtual {p0}, Lcom/microsoft/xbox/service/model/ProfileModel;->getAccountTier()Ljava/lang/String;

    move-result-object p0

    if-nez p0, :cond_0

    const-string p0, "Gold"

    return-object p0

    :cond_0
    invoke-static {}, Lcom/microsoft/xbox/service/model/ProfileModel;->getMeProfileModel()Lcom/microsoft/xbox/service/model/ProfileModel;

    move-result-object p0

    invoke-virtual {p0}, Lcom/microsoft/xbox/service/model/ProfileModel;->getAccountTier()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getPrivileges()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->privileges:Ljava/lang/String;

    return-object p0
.end method

.method public getRegion()Ljava/lang/String;
    .locals 0

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object p0

    invoke-virtual {p0}, Ljava/util/Locale;->getCountry()Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public getSCDRpsTicket()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->scdRpsTicket:Ljava/lang/String;

    return-object p0
.end method

.method public getVersionCheckUrl()Ljava/lang/String;
    .locals 3

    sget-object p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider$1;->$SwitchMap$com$microsoft$xbox$toolkit$network$XboxLiveEnvironment$Environment:[I

    invoke-static {}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;->Instance()Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;

    move-result-object v0

    invoke-virtual {v0}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;->getEnvironment()Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment$Environment;

    move-result-object v0

    invoke-virtual {v0}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment$Environment;->ordinal()I

    move-result v0

    aget p0, p0, v0

    const/4 v0, 0x1

    const-string v1, "http://www.xbox.com/en-US/Platform/Android/XboxLIVE/sgversion"

    if-eq p0, v0, :cond_3

    const/4 v0, 0x2

    const-string v2, "http://www.rtm.vint.xbox.com/en-US/Platform/Android/XboxLIVE/sgversion"

    if-eq p0, v0, :cond_2

    const/4 v0, 0x3

    if-eq p0, v0, :cond_1

    const/4 v0, 0x4

    if-ne p0, v0, :cond_0

    return-object v2

    :cond_0
    new-instance p0, Ljava/lang/UnsupportedOperationException;

    invoke-direct {p0}, Ljava/lang/UnsupportedOperationException;-><init>()V

    throw p0

    :cond_1
    return-object v1

    :cond_2
    return-object v2

    :cond_3
    return-object v1
.end method

.method public getVersionCode()I
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public getWindowsLiveClientId()Ljava/lang/String;
    .locals 2

    sget-object p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider$1;->$SwitchMap$com$microsoft$xbox$toolkit$network$XboxLiveEnvironment$Environment:[I

    invoke-static {}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;->Instance()Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;

    move-result-object v0

    invoke-virtual {v0}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment;->getEnvironment()Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment$Environment;

    move-result-object v0

    invoke-virtual {v0}, Lcom/microsoft/xbox/toolkit/network/XboxLiveEnvironment$Environment;->ordinal()I

    move-result v0

    aget p0, p0, v0

    const/4 v0, 0x1

    if-eq p0, v0, :cond_2

    const/4 v0, 0x2

    const-string v1, "0000000068036303"

    if-eq p0, v0, :cond_1

    const/4 v0, 0x3

    if-eq p0, v0, :cond_1

    const/4 v0, 0x4

    if-ne p0, v0, :cond_0

    return-object v1

    :cond_0
    new-instance p0, Ljava/lang/UnsupportedOperationException;

    invoke-direct {p0}, Ljava/lang/UnsupportedOperationException;-><init>()V

    throw p0

    :cond_1
    return-object v1

    :cond_2
    const-string p0, "0000000048093EE3"

    return-object p0
.end method

.method public getXuidString()Ljava/lang/String;
    .locals 0

    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->meXuid:Ljava/lang/String;

    return-object p0
.end method

.method public gotSettings()Z
    .locals 0

    iget-boolean p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->gotSettings:Z

    return p0
.end method

.method public isDeviceLocaleKnown()Z
    .locals 3

    invoke-static {}, Ljava/util/Locale;->getDefault()Ljava/util/Locale;

    move-result-object v0

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {v0}, Ljava/util/Locale;->toString()Ljava/lang/String;

    move-result-object v2

    invoke-virtual {v1, v2}, Ljava/util/Hashtable;->containsKey(Ljava/lang/Object;)Z

    move-result v1

    const/4 v2, 0x1

    if-eqz v1, :cond_0

    return v2

    :cond_0
    invoke-virtual {v0}, Ljava/util/Locale;->getCountry()Ljava/lang/String;

    move-result-object v0

    invoke-static {v0}, Lcom/microsoft/xbox/toolkit/JavaUtil;->isNullOrEmpty(Ljava/lang/String;)Z

    move-result v1

    if-nez v1, :cond_1

    iget-object p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->serviceLocaleMapTable:Ljava/util/Hashtable;

    invoke-virtual {p0, v0}, Ljava/util/Hashtable;->containsKey(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_1

    return v2

    :cond_1
    const/4 p0, 0x0

    return p0
.end method

.method public isFeaturedBlocked()Z
    .locals 1

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->isMeAdult()Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->blockFeaturedChild:Ljava/util/Set;

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getRegion()Ljava/lang/String;

    move-result-object p0

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public isMeAdult()Z
    .locals 0

    iget-boolean p0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->isMeAdult:Z

    return p0
.end method

.method public isMusicBlocked()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public isPromotionalRestricted()Z
    .locals 1

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->isMeAdult()Z

    move-result v0

    if-nez v0, :cond_0

    iget-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->promotionalRestrictedRegions:Ljava/util/Set;

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getRegion()Ljava/lang/String;

    move-result-object p0

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result p0

    if-eqz p0, :cond_0

    const/4 p0, 0x1

    return p0

    :cond_0
    const/4 p0, 0x0

    return p0
.end method

.method public isPurchaseBlocked()Z
    .locals 1

    iget-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->purchaseBlocked:Ljava/util/Set;

    invoke-virtual {p0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->getRegion()Ljava/lang/String;

    move-result-object p0

    invoke-interface {v0, p0}, Ljava/util/Set;->contains(Ljava/lang/Object;)Z

    move-result p0

    return p0
.end method

.method public isVideoBlocked()Z
    .locals 0

    const/4 p0, 0x1

    return p0
.end method

.method public processContentBlockedList(Lcom/microsoft/xbox/xle/app/SmartglassSettings;)V
    .locals 2

    iget-object v0, p1, Lcom/microsoft/xbox/xle/app/SmartglassSettings;->VIDEO_BLOCKED:Ljava/lang/String;

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->videoBlocked:Ljava/util/Set;

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->addRegions(Ljava/lang/String;Ljava/util/Set;)V

    iget-object v0, p1, Lcom/microsoft/xbox/xle/app/SmartglassSettings;->MUSIC_BLOCKED:Ljava/lang/String;

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->musicBlocked:Ljava/util/Set;

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->addRegions(Ljava/lang/String;Ljava/util/Set;)V

    iget-object v0, p1, Lcom/microsoft/xbox/xle/app/SmartglassSettings;->PURCHASE_BLOCKED:Ljava/lang/String;

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->purchaseBlocked:Ljava/util/Set;

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->addRegions(Ljava/lang/String;Ljava/util/Set;)V

    iget-object v0, p1, Lcom/microsoft/xbox/xle/app/SmartglassSettings;->BLOCK_FEATURED_CHILD:Ljava/lang/String;

    iget-object v1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->blockFeaturedChild:Ljava/util/Set;

    invoke-direct {p0, v0, v1}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->addRegions(Ljava/lang/String;Ljava/util/Set;)V

    iget-object p1, p1, Lcom/microsoft/xbox/xle/app/SmartglassSettings;->PROMOTIONAL_CONTENT_RESTRICTED_REGIONS:Ljava/lang/String;

    iget-object v0, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->promotionalRestrictedRegions:Ljava/util/Set;

    invoke-direct {p0, p1, v0}, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->addRegions(Ljava/lang/String;Ljava/util/Set;)V

    const/4 p1, 0x1

    iput-boolean p1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->gotSettings:Z

    return-void
.end method

.method public resetModels(Z)V
    .locals 0

    invoke-static {}, Lcom/microsoft/xbox/service/model/ProfileModel;->reset()V

    return-void
.end method

.method public setIsMeAdult(Z)V
    .locals 0

    iput-boolean p1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->isMeAdult:Z

    return-void
.end method

.method public setPrivileges(Ljava/lang/String;)V
    .locals 0

    iput-object p1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->privileges:Ljava/lang/String;

    return-void
.end method

.method public setSCDRpsTicket(Ljava/lang/String;)V
    .locals 0

    iput-object p1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->scdRpsTicket:Ljava/lang/String;

    return-void
.end method

.method public setXuidString(Ljava/lang/String;)V
    .locals 0

    iput-object p1, p0, Lcom/microsoft/xbox/xle/app/XleProjectSpecificDataProvider;->meXuid:Ljava/lang/String;

    return-void
.end method
