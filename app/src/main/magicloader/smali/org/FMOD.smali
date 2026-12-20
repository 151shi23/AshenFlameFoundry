.class public final Lorg/fmod/FMOD;
.super Ljava/lang/Object;


# static fields
.field private static final FRAMES_PER_BUFFER:Ljava/lang/String; = "android.media.property.OUTPUT_FRAMES_PER_BUFFER"

.field private static final LOW_LATENCY:Ljava/lang/String; = "android.hardware.audio.low_latency"

.field private static final MAX_LOW_LATENCY_BLOCK:I = 0x400

.field private static final NO_FD:I = -0x1

.field private static final PRO_AUDIO:Ljava/lang/String; = "android.hardware.audio.pro"

.field private static final SAMPLE_RATE:Ljava/lang/String; = "android.media.property.OUTPUT_SAMPLE_RATE"

.field private static context:Landroid/content/Context;

.field private static deviceCallback:Landroid/media/AudioDeviceCallback;


# direct methods
.method static bridge synthetic -$$Nest$smnotifyChanged()V
    .locals 0

    invoke-static {}, Lorg/fmod/FMOD;->notifyChanged()V

    return-void
.end method

.method private constructor <init>()V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method

.method public static native OutputAAudioHeadphonesChanged()V
.end method

.method public static native SetInputEnumerationChanged()V
.end method

.method public static native SetOutputEnumerationChanged()V
.end method

.method private static audio()Landroid/media/AudioManager;
    .locals 2

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    if-nez v0, :cond_0

    const/4 v0, 0x0

    return-object v0

    :cond_0
    const-class v1, Landroid/media/AudioManager;

    invoke-virtual {v0, v1}, Landroid/content/Context;->getSystemService(Ljava/lang/Class;)Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Landroid/media/AudioManager;

    return-object v0
.end method

.method public static checkInit()Z
    .locals 1

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    return v0

    :cond_0
    const/4 v0, 0x0

    return v0
.end method

.method public static close()V
    .locals 2

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    if-eqz v0, :cond_0

    sget-object v1, Lorg/fmod/FMOD;->deviceCallback:Landroid/media/AudioDeviceCallback;

    if-eqz v1, :cond_0

    invoke-virtual {v0, v1}, Landroid/media/AudioManager;->unregisterAudioDeviceCallback(Landroid/media/AudioDeviceCallback;)V

    :cond_0
    const/4 v0, 0x0

    sput-object v0, Lorg/fmod/FMOD;->deviceCallback:Landroid/media/AudioDeviceCallback;

    sput-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    return-void
.end method

.method public static fileDescriptorFromUri(Ljava/lang/String;)I
    .locals 3

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    const/4 v1, -0x1

    if-eqz v0, :cond_4

    if-nez p0, :cond_0

    goto :goto_2

    :cond_0
    :try_start_0
    invoke-virtual {v0}, Landroid/content/Context;->getContentResolver()Landroid/content/ContentResolver;

    move-result-object v0

    invoke-static {p0}, Landroid/net/Uri;->parse(Ljava/lang/String;)Landroid/net/Uri;

    move-result-object p0

    const-string v2, "r"

    invoke-virtual {v0, p0, v2}, Landroid/content/ContentResolver;->openFileDescriptor(Landroid/net/Uri;Ljava/lang/String;)Landroid/os/ParcelFileDescriptor;

    move-result-object p0
    :try_end_0
    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0

    if-nez p0, :cond_1

    move v0, v1

    goto :goto_0

    :cond_1
    :try_start_1
    invoke-virtual {p0}, Landroid/os/ParcelFileDescriptor;->detachFd()I

    move-result v0
    :try_end_1
    .catchall {:try_start_1 .. :try_end_1} :catchall_0

    :goto_0
    if-eqz p0, :cond_2

    :try_start_2
    invoke-virtual {p0}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_2
    .catch Ljava/lang/Exception; {:try_start_2 .. :try_end_2} :catch_0

    :cond_2
    return v0

    :catchall_0
    move-exception v0

    if-eqz p0, :cond_3

    :try_start_3
    invoke-virtual {p0}, Landroid/os/ParcelFileDescriptor;->close()V
    :try_end_3
    .catchall {:try_start_3 .. :try_end_3} :catchall_1

    goto :goto_1

    :catchall_1
    move-exception p0

    :try_start_4
    invoke-virtual {v0, p0}, Ljava/lang/Throwable;->addSuppressed(Ljava/lang/Throwable;)V

    :cond_3
    :goto_1
    throw v0
    :try_end_4
    .catch Ljava/lang/Exception; {:try_start_4 .. :try_end_4} :catch_0

    :catch_0
    :cond_4
    :goto_2
    return v1
.end method

.method public static getAssetManager()Landroid/content/res/AssetManager;
    .locals 1

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    if-nez v0, :cond_0

    const/4 v0, 0x0

    return-object v0

    :cond_0
    invoke-virtual {v0}, Landroid/content/Context;->getAssets()Landroid/content/res/AssetManager;

    move-result-object v0

    return-object v0
.end method

.method public static getAudioDevices(I)[Landroid/media/AudioDeviceInfo;
    .locals 1

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    if-nez v0, :cond_0

    const/4 p0, 0x0

    new-array p0, p0, [Landroid/media/AudioDeviceInfo;

    return-object p0

    :cond_0
    invoke-virtual {v0, p0}, Landroid/media/AudioManager;->getDevices(I)[Landroid/media/AudioDeviceInfo;

    move-result-object p0

    return-object p0
.end method

.method public static getDeviceName(I)Ljava/lang/String;
    .locals 0

    invoke-static {p0}, Lorg/fmod/FMOD;->inputDevice(I)Landroid/media/AudioDeviceInfo;

    move-result-object p0

    if-nez p0, :cond_0

    const-string p0, ""

    return-object p0

    :cond_0
    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getProductName()Ljava/lang/CharSequence;

    move-result-object p0

    invoke-static {p0}, Ljava/lang/String;->valueOf(Ljava/lang/Object;)Ljava/lang/String;

    move-result-object p0

    return-object p0
.end method

.method public static getDeviceType(I)I
    .locals 0

    invoke-static {p0}, Lorg/fmod/FMOD;->inputDevice(I)Landroid/media/AudioDeviceInfo;

    move-result-object p0

    if-nez p0, :cond_0

    const/4 p0, 0x0

    return p0

    :cond_0
    invoke-virtual {p0}, Landroid/media/AudioDeviceInfo;->getType()I

    move-result p0

    return p0
.end method

.method public static getDevices(I)[I
    .locals 3

    invoke-static {p0}, Lorg/fmod/FMOD;->getAudioDevices(I)[Landroid/media/AudioDeviceInfo;

    move-result-object p0

    array-length v0, p0

    new-array v0, v0, [I

    const/4 v1, 0x0

    :goto_0
    array-length v2, p0

    if-ge v1, v2, :cond_0

    aget-object v2, p0, v1

    invoke-virtual {v2}, Landroid/media/AudioDeviceInfo;->getId()I

    move-result v2

    aput v2, v0, v1

    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_0
    return-object v0
.end method

.method public static getOutputBlockSize()I
    .locals 1

    const-string v0, "android.media.property.OUTPUT_FRAMES_PER_BUFFER"

    invoke-static {v0}, Lorg/fmod/FMOD;->intProperty(Ljava/lang/String;)I

    move-result v0

    return v0
.end method

.method public static getOutputSampleRate()I
    .locals 1

    const-string v0, "android.media.property.OUTPUT_SAMPLE_RATE"

    invoke-static {v0}, Lorg/fmod/FMOD;->intProperty(Ljava/lang/String;)I

    move-result v0

    return v0
.end method

.method public static init(Landroid/content/Context;)V
    .locals 0

    sput-object p0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    invoke-static {}, Lorg/fmod/FMOD;->watchDevices()V

    return-void
.end method

.method private static inputDevice(I)Landroid/media/AudioDeviceInfo;
    .locals 5

    const/4 v0, 0x1

    invoke-static {v0}, Lorg/fmod/FMOD;->getAudioDevices(I)[Landroid/media/AudioDeviceInfo;

    move-result-object v0

    array-length v1, v0

    const/4 v2, 0x0

    :goto_0
    if-ge v2, v1, :cond_1

    aget-object v3, v0, v2

    invoke-virtual {v3}, Landroid/media/AudioDeviceInfo;->getId()I

    move-result v4

    if-ne v4, p0, :cond_0

    return-object v3

    :cond_0
    add-int/lit8 v2, v2, 0x1

    goto :goto_0

    :cond_1
    const/4 p0, 0x0

    return-object p0
.end method

.method private static intProperty(Ljava/lang/String;)I
    .locals 1

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    if-nez v0, :cond_0

    const/4 p0, 0x0

    goto :goto_0

    :cond_0
    invoke-virtual {v0, p0}, Landroid/media/AudioManager;->getProperty(Ljava/lang/String;)Ljava/lang/String;

    move-result-object p0

    :goto_0
    const/4 v0, 0x0

    if-nez p0, :cond_1

    return v0

    :cond_1
    :try_start_0
    invoke-static {p0}, Ljava/lang/Integer;->parseInt(Ljava/lang/String;)I

    move-result p0
    :try_end_0
    .catch Ljava/lang/NumberFormatException; {:try_start_0 .. :try_end_0} :catch_0

    return p0

    :catch_0
    return v0
.end method

.method public static isBluetoothOn()Z
    .locals 2

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    if-eqz v0, :cond_1

    invoke-virtual {v0}, Landroid/media/AudioManager;->isBluetoothA2dpOn()Z

    move-result v1

    if-nez v1, :cond_0

    invoke-virtual {v0}, Landroid/media/AudioManager;->isBluetoothScoOn()Z

    move-result v0

    if-eqz v0, :cond_1

    :cond_0
    const/4 v0, 0x1

    return v0

    :cond_1
    const/4 v0, 0x0

    return v0
.end method

.method public static lowLatencyFlag()Z
    .locals 2

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    if-eqz v0, :cond_0

    invoke-virtual {v0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v0

    const-string v1, "android.hardware.audio.low_latency"

    invoke-virtual {v0, v1}, Landroid/content/pm/PackageManager;->hasSystemFeature(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    return v0

    :cond_0
    const/4 v0, 0x0

    return v0
.end method

.method private static notifyChanged()V
    .locals 0

    :try_start_0
    invoke-static {}, Lorg/fmod/FMOD;->SetOutputEnumerationChanged()V

    invoke-static {}, Lorg/fmod/FMOD;->SetInputEnumerationChanged()V

    invoke-static {}, Lorg/fmod/FMOD;->OutputAAudioHeadphonesChanged()V
    :try_end_0
    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_0 .. :try_end_0} :catch_0

    :catch_0
    return-void
.end method

.method public static proAudioFlag()Z
    .locals 2

    sget-object v0, Lorg/fmod/FMOD;->context:Landroid/content/Context;

    if-eqz v0, :cond_0

    invoke-virtual {v0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;

    move-result-object v0

    const-string v1, "android.hardware.audio.pro"

    invoke-virtual {v0, v1}, Landroid/content/pm/PackageManager;->hasSystemFeature(Ljava/lang/String;)Z

    move-result v0

    if-eqz v0, :cond_0

    const/4 v0, 0x1

    return v0

    :cond_0
    const/4 v0, 0x0

    return v0
.end method

.method public static supportsAAudio()Z
    .locals 1

    const/4 v0, 0x1

    return v0
.end method

.method public static supportsLowLatency()Z
    .locals 2

    invoke-static {}, Lorg/fmod/FMOD;->getOutputBlockSize()I

    move-result v0

    invoke-static {}, Lorg/fmod/FMOD;->lowLatencyFlag()Z

    move-result v1

    if-eqz v1, :cond_0

    if-lez v0, :cond_0

    const/16 v1, 0x400

    if-gt v0, v1, :cond_0

    invoke-static {}, Lorg/fmod/FMOD;->isBluetoothOn()Z

    move-result v0

    if-nez v0, :cond_0

    const/4 v0, 0x1

    return v0

    :cond_0
    const/4 v0, 0x0

    return v0
.end method

.method public static supportsSpatial()Z
    .locals 4

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    const/4 v1, 0x0

    if-eqz v0, :cond_1

    sget v2, Landroid/os/Build$VERSION;->SDK_INT:I

    const/16 v3, 0x20

    if-ge v2, v3, :cond_0

    goto :goto_0

    :cond_0
    invoke-virtual {v0}, Landroid/media/AudioManager;->getSpatializer()Landroid/media/Spatializer;

    move-result-object v0

    invoke-virtual {v0}, Landroid/media/Spatializer;->getImmersiveAudioLevel()I

    move-result v2

    if-eqz v2, :cond_1

    invoke-virtual {v0}, Landroid/media/Spatializer;->isAvailable()Z

    move-result v2

    if-eqz v2, :cond_1

    invoke-virtual {v0}, Landroid/media/Spatializer;->isEnabled()Z

    move-result v0

    if-eqz v0, :cond_1

    const/4 v0, 0x1

    return v0

    :cond_1
    :goto_0
    return v1
.end method

.method private static watchDevices()V
    .locals 4

    invoke-static {}, Lorg/fmod/FMOD;->audio()Landroid/media/AudioManager;

    move-result-object v0

    if-eqz v0, :cond_1

    sget-object v1, Lorg/fmod/FMOD;->deviceCallback:Landroid/media/AudioDeviceCallback;

    if-eqz v1, :cond_0

    goto :goto_0

    :cond_0
    new-instance v1, Lorg/fmod/FMOD$1;

    invoke-direct {v1}, Lorg/fmod/FMOD$1;-><init>()V

    sput-object v1, Lorg/fmod/FMOD;->deviceCallback:Landroid/media/AudioDeviceCallback;

    new-instance v2, Landroid/os/Handler;

    invoke-static {}, Landroid/os/Looper;->getMainLooper()Landroid/os/Looper;

    move-result-object v3

    invoke-direct {v2, v3}, Landroid/os/Handler;-><init>(Landroid/os/Looper;)V

    invoke-virtual {v0, v1, v2}, Landroid/media/AudioManager;->registerAudioDeviceCallback(Landroid/media/AudioDeviceCallback;Landroid/os/Handler;)V

    :cond_1
    :goto_0
    return-void
.end method
