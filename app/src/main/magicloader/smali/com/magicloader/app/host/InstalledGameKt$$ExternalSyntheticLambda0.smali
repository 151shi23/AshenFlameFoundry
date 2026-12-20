.class public final synthetic Lcom/magicloader/app/host/InstalledGameKt$$ExternalSyntheticLambda0;
.super Ljava/lang/Object;

# interfaces
.implements Lkotlin/jvm/functions/Function1;


# direct methods
.method public synthetic constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public final invoke(Ljava/lang/Object;)Ljava/lang/Object;
    .locals 0

    check-cast p1, Ljava/lang/Byte;

    invoke-virtual {p1}, Ljava/lang/Byte;->byteValue()B

    move-result p0

    invoke-static {p0}, Lcom/magicloader/app/host/InstalledGameKt;->$r8$lambda$usuqvYjS2h4IZNBHO64uIIo7P5g(B)Ljava/lang/CharSequence;

    move-result-object p0

    return-object p0
.end method
