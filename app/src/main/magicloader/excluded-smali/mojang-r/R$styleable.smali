.class public final Lcom/mojang/minecraftpe/R$styleable;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/mojang/minecraftpe/R;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x19
    name = "styleable"
.end annotation


# static fields
.field public static SwitchButton:[I = null

.field public static SwitchButton_sb_background:I = 0x0

.field public static SwitchButton_sb_border_width:I = 0x1

.field public static SwitchButton_sb_button_color:I = 0x2

.field public static SwitchButton_sb_checked:I = 0x3

.field public static SwitchButton_sb_checked_color:I = 0x4

.field public static SwitchButton_sb_checkedbutton_color:I = 0x5

.field public static SwitchButton_sb_checkline_color:I = 0x6

.field public static SwitchButton_sb_checkline_width:I = 0x7

.field public static SwitchButton_sb_effect_duration:I = 0x8

.field public static SwitchButton_sb_enable_effect:I = 0x9

.field public static SwitchButton_sb_shadow_color:I = 0xa

.field public static SwitchButton_sb_shadow_effect:I = 0xb

.field public static SwitchButton_sb_shadow_offset:I = 0xc

.field public static SwitchButton_sb_shadow_radius:I = 0xd

.field public static SwitchButton_sb_show_indicator:I = 0xe

.field public static SwitchButton_sb_uncheck_color:I = 0xf

.field public static SwitchButton_sb_uncheckbutton_color:I = 0x10

.field public static SwitchButton_sb_uncheckcircle_color:I = 0x11

.field public static SwitchButton_sb_uncheckcircle_radius:I = 0x12

.field public static SwitchButton_sb_uncheckcircle_width:I = 0x13

.field public static SwitchIconView:[I = null

.field public static SwitchIconView_si_animation_duration:I = 0x0

.field public static SwitchIconView_si_disabled_alpha:I = 0x1

.field public static SwitchIconView_si_disabled_color:I = 0x2

.field public static SwitchIconView_si_enabled:I = 0x3

.field public static SwitchIconView_si_no_dash:I = 0x4

.field public static SwitchIconView_si_tint_color:I = 0x5


# direct methods
.method public static constructor <clinit>()V
    .locals 1

    const/16 v0, 0x14

    new-array v0, v0, [I

    fill-array-data v0, :array_0

    sput-object v0, Lcom/mojang/minecraftpe/R$styleable;->SwitchButton:[I

    const/4 v0, 0x6

    new-array v0, v0, [I

    fill-array-data v0, :array_1

    sput-object v0, Lcom/mojang/minecraftpe/R$styleable;->SwitchIconView:[I

    return-void

    :array_0
    .array-data 4
        0x7f0303d2
        0x7f0303d3
        0x7f0303d4
        0x7f0303d5
        0x7f0303d6
        0x7f0303d7
        0x7f0303d8
        0x7f0303d9
        0x7f0303da
        0x7f0303db
        0x7f0303dc
        0x7f0303dd
        0x7f0303de
        0x7f0303df
        0x7f0303e0
        0x7f0303e1
        0x7f0303e2
        0x7f0303e3
        0x7f0303e4
        0x7f0303e5
    .end array-data

    :array_1
    .array-data 4
        0x7f030415
        0x7f030416
        0x7f030417
        0x7f030418
        0x7f030419
        0x7f03041a
    .end array-data
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method
