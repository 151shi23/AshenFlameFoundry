.class public final Lcom/magicloader/app/renderer/RendererFeatures;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/SourceDebugExtension;
    value = "SMAP\nRendererFeatures.kt\nKotlin\n*S Kotlin\n*F\n+ 1 RendererFeatures.kt\ncom/magicloader/app/renderer/RendererFeatures\n+ 2 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,55:1\n1788#2,4:56\n*S KotlinDebug\n*F\n+ 1 RendererFeatures.kt\ncom/magicloader/app/renderer/RendererFeatures\n*L\n53#1:56,4\n*E\n"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\u0008\u0003\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0002\u0008\u0003\n\u0002\u0010\u0008\n\u0000\n\u0002\u0018\u0002\n\u0000\u0008\u00c6\u0002\u0018\u00002\u00020\u0001B\t\u0008\u0002\u00a2\u0006\u0004\u0008\u0002\u0010\u0003J\u000e\u0010\t\u001a\u00020\n2\u0006\u0010\u000b\u001a\u00020\u000cR\u0017\u0010\u0004\u001a\u0008\u0012\u0004\u0012\u00020\u00060\u0005\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u0007\u0010\u0008\u00a8\u0006\r"
    }
    d2 = {
        "Lcom/magicloader/app/renderer/RendererFeatures;",
        "",
        "<init>",
        "()V",
        "all",
        "",
        "Lcom/magicloader/app/renderer/RendererFeature;",
        "getAll",
        "()Ljava/util/List;",
        "count",
        "",
        "state",
        "Lcom/magicloader/app/renderer/FeatureState;",
        "app_release"
    }
    k = 0x1
    mv = {
        0x2,
        0x2,
        0x0
    }
    xi = 0x30
.end annotation


# static fields
.field public static final INSTANCE:Lcom/magicloader/app/renderer/RendererFeatures;

.field private static final all:Ljava/util/List;
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "Ljava/util/List<",
            "Lcom/magicloader/app/renderer/RendererFeature;",
            ">;"
        }
    .end annotation
.end field


# direct methods
.method static constructor <clinit>()V
    .locals 6

    new-instance v0, Lcom/magicloader/app/renderer/RendererFeatures;

    invoke-direct {v0}, Lcom/magicloader/app/renderer/RendererFeatures;-><init>()V

    sput-object v0, Lcom/magicloader/app/renderer/RendererFeatures;->INSTANCE:Lcom/magicloader/app/renderer/RendererFeatures;

    const/16 v0, 0xc

    new-array v0, v0, [Lcom/magicloader/app/renderer/RendererFeature;

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->InGame:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u901a\u8fc7 RELRO \u5b89\u5168\u7684 GOT \u8865\u4e01\u6302\u94a9 Minecraft \u7684 eglSwapBuffers\u3002"

    const-string v5, "\u5e27\u6355\u83b7"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x0

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->InGame:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "AgX\u3001ACES\u3001Reinhard \u4e0e PBR Neutral\u3002\u53ef\u901a\u8fc7\u6e38\u620f\u5185\u6309\u94ae\u5207\u6362\u3002"

    const-string v5, "\u8272\u8c03\u6620\u5c04"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x1

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->InGame:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u5bf9 8 \u4f4d\u753b\u9762\u8fdb\u884c\u53cd\u5411\u8272\u8c03\u6620\u5c04\u6269\u5c55\uff0c\u5e76\u914d\u5408\u76f4\u65b9\u56fe\u81ea\u52a8\u66dd\u5149\u3002"

    const-string v5, "\u81ea\u52a8 HDR + \u66dd\u5149"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x2

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->InGame:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u67d4\u548c\u6cdb\u5149\u3001\u9971\u548c\u5ea6\u3001\u5bf9\u6bd4\u5ea6\u4e0e\u6697\u89d2\u3002"

    const-string v5, "\u6cdb\u5149 + \u8272\u5f69\u5206\u7ea7"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x3

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Live:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->InGame:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u6765\u81ea\u6a21\u5757\u7684\u6700\u7ec8\u753b\u9762\u5305\uff1a\u7535\u5f71\u3001\u9ed1\u767d\u3001\u9c9c\u8273 ACES\u3002"

    const-string v5, "\u7740\u8272\u5668\u5305"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x4

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->MagicRt:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "MagicRT \u9700\u8981\u8bfb\u53d6\u53cd\u7167\u7387\u3001\u6cd5\u7ebf\u548c\u6df1\u5ea6\u3002\u6e38\u620f\u94a9\u5b50\u76ee\u524d\u5c1a\u65e0\u6cd5\u6355\u83b7\u8fd9\u4e9b\u3002"

    const-string v5, "\u6df1\u5ea6 + G \u7f13\u51b2"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x5

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->MagicRt:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "12 \u6b21\u91c7\u6837\u7684 PCF \u592a\u9633\u9634\u5f71\u4e0e\u87ba\u65cb SSAO\u3002\u9700\u8981\u592a\u9633\u9634\u5f71\u8d34\u56fe\u3002"

    const-string v5, "\u67d4\u548c\u9634\u5f71 + SSAO"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x6

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->MagicRt:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u5c4f\u5e55\u7a7a\u95f4\u53cd\u5c04\u3001\u6298\u5c04\u6df1\u5ea6\u3001\u7126\u6563\u4e0e\u6ce1\u6cab\u3002"

    const-string v5, "\u6c34\u9762 + SSR"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/4 v2, 0x7

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Lab:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->MagicRt:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u901a\u8fc7\u9634\u5f71\u8d34\u56fe\u6b65\u8fdb\u7684\u4e01\u8fbe\u5c14\u5149\uff0c\u914d\u5408\u9ad8\u5ea6\u96fe\u3002"

    const-string v5, "\u4f53\u79ef\u5149"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/16 v2, 0x8

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Blocked:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->Missing:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "Minecraft \u901a\u8fc7 eglGetProcAddress \u52a0\u8f7d GL\uff0c\u56e0\u6b64\u7ed8\u5236\u8c03\u7528\u4f1a\u7ed5\u8fc7\u94a9\u5b50\u3002"

    const-string v5, "\u76f8\u673a\u77e9\u9635"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/16 v2, 0x9

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Blocked:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->Missing:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "\u8def\u5f84\u8ffd\u8e2a\u6240\u9700\u3002\u4e0e\u6df1\u5ea6\u4e00\u6837\u9700\u8981\u91cd\u6784 GL \u6355\u83b7\u3002"

    const-string v5, "\u533a\u5757\u7f51\u683c"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/16 v2, 0xa

    aput-object v1, v0, v2

    new-instance v1, Lcom/magicloader/app/renderer/RendererFeature;

    sget-object v2, Lcom/magicloader/app/renderer/FeatureState;->Unsupported:Lcom/magicloader/app/renderer/FeatureState;

    sget-object v3, Lcom/magicloader/app/renderer/FeatureGroup;->Missing:Lcom/magicloader/app/renderer/FeatureGroup;

    const-string v4, "Adreno 640 \u4e0d\u652f\u6301 VK_KHR_ray_query\uff0c\u6b64\u8def\u5f84\u4f7f\u7528 GLES \u6e32\u67d3\u3002"

    const-string v5, "\u5149\u7ebf\u67e5\u8be2"

    invoke-direct {v1, v5, v2, v3, v4}, Lcom/magicloader/app/renderer/RendererFeature;-><init>(Ljava/lang/String;Lcom/magicloader/app/renderer/FeatureState;Lcom/magicloader/app/renderer/FeatureGroup;Ljava/lang/String;)V

    const/16 v2, 0xb

    aput-object v1, v0, v2

    invoke-static {v0}, Lkotlin/collections/CollectionsKt;->listOf([Ljava/lang/Object;)Ljava/util/List;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/renderer/RendererFeatures;->all:Ljava/util/List;

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final count(Lcom/magicloader/app/renderer/FeatureState;)I
    .locals 2

    const-string p0, "state"

    invoke-static {p1, p0}, Lkotlin/jvm/internal/Intrinsics;->checkNotNullParameter(Ljava/lang/Object;Ljava/lang/String;)V

    sget-object p0, Lcom/magicloader/app/renderer/RendererFeatures;->all:Ljava/util/List;

    check-cast p0, Ljava/lang/Iterable;

    instance-of v0, p0, Ljava/util/Collection;

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    move-object v0, p0

    check-cast v0, Ljava/util/Collection;

    invoke-interface {v0}, Ljava/util/Collection;->isEmpty()Z

    move-result v0

    if-eqz v0, :cond_0

    return v1

    :cond_0
    invoke-interface {p0}, Ljava/lang/Iterable;->iterator()Ljava/util/Iterator;

    move-result-object p0

    :cond_1
    :goto_0
    invoke-interface {p0}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    if-eqz v0, :cond_2

    invoke-interface {p0}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Lcom/magicloader/app/renderer/RendererFeature;

    invoke-virtual {v0}, Lcom/magicloader/app/renderer/RendererFeature;->getState()Lcom/magicloader/app/renderer/FeatureState;

    move-result-object v0

    if-ne v0, p1, :cond_1

    add-int/lit8 v1, v1, 0x1

    if-gez v1, :cond_1

    invoke-static {}, Lkotlin/collections/CollectionsKt;->throwCountOverflow()V

    goto :goto_0

    :cond_2
    return v1
.end method

.method public final getAll()Ljava/util/List;
    .locals 0
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()",
            "Ljava/util/List<",
            "Lcom/magicloader/app/renderer/RendererFeature;",
            ">;"
        }
    .end annotation

    sget-object p0, Lcom/magicloader/app/renderer/RendererFeatures;->all:Ljava/util/List;

    return-object p0
.end method
