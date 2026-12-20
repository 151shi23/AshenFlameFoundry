.class synthetic Lcom/magicloader/app/injected/OptionRows$2;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/magicloader/app/injected/OptionRows;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x1008
    name = null
.end annotation


# static fields
.field static final synthetic $SwitchMap$com$magicloader$app$injected$MenuOption$Kind:[I


# direct methods
.method static constructor <clinit>()V
    .locals 3

    invoke-static {}, Lcom/magicloader/app/injected/MenuOption$Kind;->values()[Lcom/magicloader/app/injected/MenuOption$Kind;

    move-result-object v0

    array-length v0, v0

    new-array v0, v0, [I

    sput-object v0, Lcom/magicloader/app/injected/OptionRows$2;->$SwitchMap$com$magicloader$app$injected$MenuOption$Kind:[I

    :try_start_0
    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->TOGGLE:Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-virtual {v1}, Lcom/magicloader/app/injected/MenuOption$Kind;->ordinal()I

    move-result v1

    const/4 v2, 0x1

    aput v2, v0, v1
    :try_end_0
    .catch Ljava/lang/NoSuchFieldError; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    :try_start_1
    sget-object v0, Lcom/magicloader/app/injected/OptionRows$2;->$SwitchMap$com$magicloader$app$injected$MenuOption$Kind:[I

    sget-object v1, Lcom/magicloader/app/injected/MenuOption$Kind;->CHOICE:Lcom/magicloader/app/injected/MenuOption$Kind;

    invoke-virtual {v1}, Lcom/magicloader/app/injected/MenuOption$Kind;->ordinal()I

    move-result v1

    const/4 v2, 0x2

    aput v2, v0, v1
    :try_end_1
    .catch Ljava/lang/NoSuchFieldError; {:try_start_1 .. :try_end_1} :catch_1

    :catch_1
    return-void
.end method
