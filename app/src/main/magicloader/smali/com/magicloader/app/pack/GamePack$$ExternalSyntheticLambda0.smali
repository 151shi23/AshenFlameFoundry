.class public final synthetic Lcom/magicloader/app/pack/GamePack$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Lkotlin/jvm/functions/Function1;


# instance fields
.field public final synthetic f$0:Lcom/magicloader/app/pack/GamePack;


# direct methods
.method public synthetic constructor <init>(Lcom/magicloader/app/pack/GamePack;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/pack/GamePack$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/app/pack/GamePack;

    return-void
.end method


# virtual methods
.method public final invoke(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/pack/GamePack$$ExternalSyntheticLambda0;->f$0:Lcom/magicloader/app/pack/GamePack;

    check-cast p1, Ljava/lang/Integer;

    invoke-virtual {p1}, Ljava/lang/Integer;->intValue()I

    move-result p1

    invoke-static {p0, p1}, Lcom/magicloader/app/pack/GamePack;->$r8$lambda$Hs-L3T8BtgUagMBQRkSfeEqZVnA(Lcom/magicloader/app/pack/GamePack;I)Ljava/lang/CharSequence;

    move-result-object p0

    return-object p0
.end method
