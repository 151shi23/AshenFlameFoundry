.class public final synthetic Lcom/magicloader/app/host/GameSettings$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Lkotlin/jvm/functions/Function1;


# instance fields
.field public final synthetic f$0:Ljava/lang/String;

.field public final synthetic f$1:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Ljava/lang/String;Ljava/lang/String;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/host/GameSettings$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    iput-object p2, p0, Lcom/magicloader/app/host/GameSettings$$ExternalSyntheticLambda0;->f$1:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final invoke(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/host/GameSettings$$ExternalSyntheticLambda0;->f$0:Ljava/lang/String;

    iget-object p0, p0, Lcom/magicloader/app/host/GameSettings$$ExternalSyntheticLambda0;->f$1:Ljava/lang/String;

    check-cast p1, Lkotlin/text/MatchResult;

    invoke-static {v0, p0, p1}, Lcom/magicloader/app/host/GameSettings;->$r8$lambda$yL9jw5Rs9uCuXapqLBaG0U0G16E(Ljava/lang/String;Ljava/lang/String;Lkotlin/text/MatchResult;)Ljava/lang/CharSequence;

    move-result-object p0

    return-object p0
.end method
