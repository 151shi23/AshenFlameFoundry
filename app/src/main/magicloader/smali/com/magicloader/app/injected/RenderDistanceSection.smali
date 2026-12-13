.class final Lcom/magicloader/app/injected/RenderDistanceSection;
.super Ljava/lang/Object;


# static fields
.field static final FILE:Ljava/lang/String; = "magic/render_distance.txt"

.field private static final GAME_DEFAULT:I = 0x16

.field private static final MAX:I = 0x20

.field private static final MIN:I = 0x4

.field private static final SLIDER_TUCK_DP:I = 0x4

.field private static final STEP:I = 0x2

.field private static final TAG:Ljava/lang/String; = "MagicHost"

.field private static final VIEW_DISTANCE:Ljava/util/regex/Pattern;


# instance fields
.field private final activity:Landroid/app/Activity;

.field private chosen:I

.field private final context:Landroid/content/Context;

.field private final root:Landroid/widget/LinearLayout;

.field private final started:I


# direct methods
.method public static synthetic $r8$lambda$4SFGqYMeO-FAxfVUBpws9F0tM3g(Lcom/magicloader/app/injected/RenderDistanceSection;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->lambda$show$1()V

    return-void
.end method

.method public static synthetic $r8$lambda$7ragMQTXoxmgzv4JUi0SJPeTZyA(Lcom/magicloader/app/injected/RenderDistanceSection;Landroid/widget/TextView;Lcom/google/android/material/slider/Slider;FZ)V
    .locals 0

    invoke-direct {p0, p1, p2, p3, p4}, Lcom/magicloader/app/injected/RenderDistanceSection;->lambda$show$0(Landroid/widget/TextView;Lcom/google/android/material/slider/Slider;FZ)V

    return-void
.end method

.method static bridge synthetic -$$Nest$fgetchosen(Lcom/magicloader/app/injected/RenderDistanceSection;)I
    .locals 0

    iget p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    return p0
.end method

.method static bridge synthetic -$$Nest$msave(Lcom/magicloader/app/injected/RenderDistanceSection;I)V
    .locals 0

    invoke-direct {p0, p1}, Lcom/magicloader/app/injected/RenderDistanceSection;->save(I)V

    return-void
.end method

.method static bridge synthetic -$$Nest$mshow(Lcom/magicloader/app/injected/RenderDistanceSection;)V
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->show()V

    return-void
.end method

.method static constructor <clinit>()V
    .locals 1

    const-string v0, "(?m)^gfx_viewdistance:(\\d+)"

    invoke-static {v0}, Ljava/util/regex/Pattern;->compile(Ljava/lang/String;)Ljava/util/regex/Pattern;

    move-result-object v0

    sput-object v0, Lcom/magicloader/app/injected/RenderDistanceSection;->VIEW_DISTANCE:Ljava/util/regex/Pattern;

    return-void
.end method

.method constructor <init>(Landroid/app/Activity;Landroid/content/Context;)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->activity:Landroid/app/Activity;

    iput-object p2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    new-instance p1, Landroid/widget/LinearLayout;

    invoke-direct {p1, p2}, Landroid/widget/LinearLayout;-><init>(Landroid/content/Context;)V

    iput-object p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    const/4 p2, 0x1

    invoke-virtual {p1, p2}, Landroid/widget/LinearLayout;->setOrientation(I)V

    invoke-direct {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->gameDistance()I

    move-result p1

    iput p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->started:I

    invoke-direct {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->savedDistance()Ljava/lang/Integer;

    move-result-object p2

    if-eqz p2, :cond_0

    invoke-virtual {p2}, Ljava/lang/Integer;->intValue()I

    move-result p1

    :cond_0
    invoke-static {p1}, Lcom/magicloader/app/injected/RenderDistanceSection;->snap(I)I

    move-result p1

    iput p1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    return-void
.end method

.method private gameDistance()I
    .locals 3

    :try_start_0
    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->activity:Landroid/app/Activity;

    const/4 v0, 0x0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->getExternalFilesDir(Ljava/lang/String;)Ljava/io/File;

    move-result-object p0

    new-instance v0, Ljava/io/File;

    const-string v1, "games/com.mojang/minecraftpe/options.txt"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    sget-object p0, Lcom/magicloader/app/injected/RenderDistanceSection;->VIEW_DISTANCE:Ljava/util/regex/Pattern;

    new-instance v1, Ljava/lang/String;

    invoke-virtual {v0}, Ljava/io/File;->toPath()Ljava/nio/file/Path;

    move-result-object v0

    invoke-static {v0}, Ljava/nio/file/Files;->readAllBytes(Ljava/nio/file/Path;)[B

    move-result-object v0

    sget-object v2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {v1, v0, v2}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    invoke-virtual {p0, v1}, Ljava/util/regex/Pattern;->matcher(Ljava/lang/CharSequence;)Ljava/util/regex/Matcher;

    move-result-object p0

    invoke-virtual {p0}, Ljava/util/regex/Matcher;->find()Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    invoke-virtual {p0, v0}, Ljava/util/regex/Matcher;->group(I)Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    int-to-float p0, p0

    const/high16 v0, 0x41800000    # 16.0f

    div-float/2addr p0, v0

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/NullPointerException; {:try_start_0 .. :try_end_0} :catch_0

    return p0

    :catch_0
    :cond_0
    const/16 p0, 0x16

    return p0
.end method

.method private static label(I)Ljava/lang/String;
    .locals 2

    sget-object v0, Ljava/util/Locale;->US:Ljava/util/Locale;

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0

    filled-new-array {p0}, [Ljava/lang/Object;

    move-result-object p0

    const-string v1, "%d \u533a\u5757"

    invoke-static {v0, v1, p0}, Ljava/lang/String;->format(Ljava/util/Locale;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method private synthetic lambda$show$0(Landroid/widget/TextView;Lcom/google/android/material/slider/Slider;FZ)V
    .locals 0

    if-nez p4, :cond_0

    return-void

    :cond_0
    invoke-static {p3}, Ljava/lang/Math;->round(F)I

    move-result p2

    iput p2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    invoke-static {p2}, Lcom/magicloader/app/injected/RenderDistanceSection;->label(I)Ljava/lang/String;

    move-result-object p0

    invoke-virtual {p1, p0}, Landroid/widget/TextView;->setText(Ljava/lang/CharSequence;)V

    return-void
.end method

.method private synthetic lambda$show$1()V
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {p0}, Lcom/magicloader/app/injected/GameRestart;->restart(Landroid/content/Context;)V

    return-void
.end method

.method private save(I)V
    .locals 2

    new-instance v0, Ljava/io/File;

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->activity:Landroid/app/Activity;

    invoke-virtual {p0}, Landroid/app/Activity;->getFilesDir()Ljava/io/File;

    move-result-object p0

    const-string v1, "magic/render_distance.txt"

    invoke-direct {v0, p0, v1}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v0}, Ljava/io/File;->getParentFile()Ljava/io/File;

    move-result-object p0

    if-eqz p0, :cond_0

    invoke-virtual {p0}, Ljava/io/File;->isDirectory()Z

    move-result v1

    if-nez v1, :cond_0

    invoke-virtual {p0}, Ljava/io/File;->mkdirs()Z

    move-result p0

    if-nez p0, :cond_0

    return-void

    :cond_0
    :try_start_0
    new-instance p0, Ljava/io/FileOutputStream;

    invoke-direct {p0, v0}, Ljava/io/FileOutputStream;-><init>(Ljava/io/File;)V
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0

    :try_start_1
    invoke-static {p1}, Ljava/lang/String;->valueOf(I)Ljava/lang/String;

    move-result-object p1

    sget-object v0, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-virtual {p1, v0}, Ljava/lang/String;->getBytes(Ljava/nio/charset/Charset;)[B

    move-result-object p1

    invoke-virtual {p0, p1}, Ljava/io/FileOutputStream;->write([B)V
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :try_start_2
    invoke-virtual {p0}, Ljava/io/FileOutputStream;->close()V
    :try_end_2
    .catch Ljava/io/IOException; {:try_start_2 .. :try_end_2} :catch_0

    return-void

    :catchall_0
    move-exception p1

    :try_start_3
    invoke-virtual {p0}, Ljava/io/FileOutputStream;->close()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    goto :goto_0

    :catchall_1
    move-exception p0

    :try_start_4
    invoke-virtual {p1, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :goto_0
    throw p1
    :try_end_4
    .catch Ljava/io/IOException; {:try_start_4 .. :try_end_4} :catch_0

    :catch_0
    move-exception p0

    const-string p1, "MagicHost"

    const-string v0, "\u65e0\u6cd5\u4fdd\u5b58\u89c6\u8ddd\u8bbe\u7f6e"

    invoke-static {p1, v0, p0}, Landroid/util/Log;->e(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I

    return-void
.end method

.method private savedDistance()Ljava/lang/Integer;
    .locals 3

    const/4 v0, 0x0

    :try_start_0
    new-instance v1, Ljava/io/File;

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->activity:Landroid/app/Activity;

    invoke-virtual {p0}, Landroid/app/Activity;->getFilesDir()Ljava/io/File;

    move-result-object p0

    const-string v2, "magic/render_distance.txt"

    invoke-direct {v1, p0, v2}, Ljava/io/File;-><init>(Ljava/io/File;Ljava/lang/String;)V

    invoke-virtual {v1}, Ljava/io/File;->isFile()Z

    move-result p0

    if-nez p0, :cond_0

    return-object v0

    :cond_0
    new-instance p0, Ljava/lang/String;

    invoke-virtual {v1}, Ljava/io/File;->toPath()Ljava/nio/file/Path;

    move-result-object v1

    invoke-static {v1}, Ljava/nio/file/Files;->readAllBytes(Ljava/nio/file/Path;)[B

    move-result-object v1

    sget-object v2, Ljava/nio/charset/StandardCharsets;->UTF_8:Ljava/nio/charset/Charset;

    invoke-direct {p0, v1, v2}, Ljava/lang/String;-><init>([BLjava/nio/charset/Charset;)V

    invoke-virtual {p0}, Ljava/lang/String;->trim()Ljava/lang/String;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0

    invoke-static {p0}, Ljava/lang/Integer;->valueOf(I)Ljava/lang/Integer;

    move-result-object p0
    :try_end_0
    .catch Ljava/io/IOException; {:try_start_0 .. :try_end_0} :catch_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0

    return-object p0

    :catch_0
    return-object v0
.end method

.method private show()V
    .locals 8

    iget-object v0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v0}, Landroid/widget/LinearLayout;->removeAllViews()V

    iget-object v0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    const/high16 v1, 0x41800000    # 16.0f

    invoke-static {v0, v1}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v0

    iget-object v1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {v1}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v1

    iget-object v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    const/high16 v3, 0x41400000    # 12.0f

    invoke-static {v2, v3}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    const/4 v3, 0x0

    invoke-virtual {v1, v0, v2, v0, v3}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    iget-object v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    const-string v4, "\u89c6\u8ddd"

    sget v5, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {v2, v4, v5}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v2

    new-instance v4, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v5, -0x2

    const/high16 v6, 0x3f800000    # 1.0f

    invoke-direct {v4, v3, v5, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v1, v2, v4}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget-object v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    iget v4, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    invoke-static {v4}, Lcom/magicloader/app/injected/RenderDistanceSection;->label(I)Ljava/lang/String;

    move-result-object v4

    sget v7, Lcom/magicloader/app/injected/Theme;->LABEL_LARGE:I

    invoke-static {v2, v4, v7}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v2

    iget-object v4, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    sget v7, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    invoke-static {v4, v7}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v4

    invoke-virtual {v2, v4}, Landroid/widget/TextView;->setTextColor(I)V

    const-string v4, "tnum"

    invoke-virtual {v2, v4}, Landroid/widget/TextView;->setFontFeatureSettings(Ljava/lang/String;)V

    invoke-virtual {v1, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object v4, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v4, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    new-instance v1, Lcom/google/android/material/slider/Slider;

    iget-object v4, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-direct {v1, v4}, Lcom/google/android/material/slider/Slider;-><init>(Landroid/content/Context;)V

    const/high16 v4, 0x40800000    # 4.0f

    invoke-virtual {v1, v4}, Lcom/google/android/material/slider/Slider;->setValueFrom(F)V

    const/high16 v7, 0x42000000    # 32.0f

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->setValueTo(F)V

    const/high16 v7, 0x40000000    # 2.0f

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->setStepSize(F)V

    iget v7, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    int-to-float v7, v7

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->setValue(F)V

    invoke-virtual {v1, v3}, Lcom/google/android/material/slider/Slider;->setTickVisible(Z)V

    const/4 v7, 0x2

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->setLabelBehavior(I)V

    const-string v7, "\u89c6\u8ddd\uff08\u533a\u5757\uff09"

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->setContentDescription(Ljava/lang/CharSequence;)V

    new-instance v7, Lcom/magicloader/app/injected/RenderDistanceSection$$ExternalSyntheticLambda0;

    invoke-direct {v7, p0, v2}, Lcom/magicloader/app/injected/RenderDistanceSection$$ExternalSyntheticLambda0;-><init>(Lcom/magicloader/app/injected/RenderDistanceSection;Landroid/widget/TextView;)V

    invoke-virtual {v1, v7}, Lcom/google/android/material/slider/Slider;->addOnChangeListener(Lcom/google/android/material/slider/BaseOnChangeListener;)V

    new-instance v2, Lcom/magicloader/app/injected/RenderDistanceSection$1;

    invoke-direct {v2, p0}, Lcom/magicloader/app/injected/RenderDistanceSection$1;-><init>(Lcom/magicloader/app/injected/RenderDistanceSection;)V

    invoke-virtual {v1, v2}, Lcom/google/android/material/slider/Slider;->addOnSliderTouchListener(Lcom/google/android/material/slider/BaseOnSliderTouchListener;)V

    new-instance v2, Landroid/widget/LinearLayout$LayoutParams;

    const/4 v7, -0x1

    invoke-direct {v2, v7, v5}, Landroid/widget/LinearLayout$LayoutParams;-><init>(II)V

    iget-object v7, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {v7, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v7

    neg-int v7, v7

    iput v7, v2, Landroid/widget/LinearLayout$LayoutParams;->topMargin:I

    iget-object v7, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {v7, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v4

    neg-int v4, v4

    iput v4, v2, Landroid/widget/LinearLayout$LayoutParams;->bottomMargin:I

    iget-object v4, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    invoke-virtual {v4, v1, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget v1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->chosen:I

    iget v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->started:I

    if-eq v1, v2, :cond_0

    iget-object v1, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {v1}, Lcom/magicloader/app/injected/Theme;->row(Landroid/content/Context;)Landroid/widget/LinearLayout;

    move-result-object v1

    iget-object v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    const/high16 v4, 0x41000000    # 8.0f

    invoke-static {v2, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v2

    iget-object v7, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    invoke-static {v7, v4}, Lcom/magicloader/app/injected/Theme;->dp(Landroid/content/Context;F)I

    move-result v4

    invoke-virtual {v1, v0, v3, v2, v4}, Landroid/widget/LinearLayout;->setPadding(IIII)V

    iget-object v0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    const-string v2, "\u91cd\u542f\u540e\u751f\u6548"

    sget v4, Lcom/magicloader/app/injected/Theme;->BODY_MEDIUM:I

    invoke-static {v0, v2, v4}, Lcom/magicloader/app/injected/Theme;->text(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/TextView;

    move-result-object v0

    iget-object v2, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    sget v4, Lcom/magicloader/app/injected/Theme;->PRIMARY:I

    invoke-static {v2, v4}, Lcom/magicloader/app/injected/Theme;->color(Landroid/content/Context;I)I

    move-result v2

    invoke-virtual {v0, v2}, Landroid/widget/TextView;->setTextColor(I)V

    new-instance v2, Landroid/widget/LinearLayout$LayoutParams;

    invoke-direct {v2, v3, v5, v6}, Landroid/widget/LinearLayout$LayoutParams;-><init>(IIF)V

    invoke-virtual {v1, v0, v2}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;Landroid/view/ViewGroup$LayoutParams;)V

    iget-object v0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->context:Landroid/content/Context;

    new-instance v2, Lcom/magicloader/app/injected/RenderDistanceSection$$ExternalSyntheticLambda1;

    invoke-direct {v2, p0}, Lcom/magicloader/app/injected/RenderDistanceSection$$ExternalSyntheticLambda1;-><init>(Lcom/magicloader/app/injected/RenderDistanceSection;)V

    const-string v3, "\u7acb\u5373\u91cd\u542f"

    invoke-static {v0, v3, v2}, Lcom/magicloader/app/injected/Theme;->textButton(Landroid/content/Context;Ljava/lang/String;Ljava/lang/Runnable;)Lcom/google/android/material/button/MaterialButton;

    move-result-object v0

    invoke-virtual {v1, v0}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    invoke-virtual {p0, v1}, Landroid/widget/LinearLayout;->addView(Landroid/view/View;)V

    :cond_0
    return-void
.end method

.method private static snap(I)I
    .locals 2

    const/16 v0, 0x20

    invoke-static {v0, p0}, Ljava/lang/Math;->min(II)I

    move-result p0

    const/4 v0, 0x4

    invoke-static {v0, p0}, Ljava/lang/Math;->max(II)I

    move-result p0

    sub-int/2addr p0, v0

    int-to-float p0, p0

    const/high16 v1, 0x40000000    # 2.0f

    div-float/2addr p0, v1

    invoke-static {p0}, Ljava/lang/Math;->round(F)I

    move-result p0

    mul-int/lit8 p0, p0, 0x2

    add-int/2addr p0, v0

    return p0
.end method


# virtual methods
.method view()Landroid/view/View;
    .locals 0

    invoke-direct {p0}, Lcom/magicloader/app/injected/RenderDistanceSection;->show()V

    iget-object p0, p0, Lcom/magicloader/app/injected/RenderDistanceSection;->root:Landroid/widget/LinearLayout;

    return-object p0
.end method
