.class final Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/magicloader/app/host/runtime/ElfNeeded;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x1a
    name = "Segment"
.end annotation

.annotation runtime Lkotlin/Metadata;
    d1 = {
        "\u0000\u0018\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0000\n\u0002\u0010\u0008\n\u0000\n\u0002\u0010\t\n\u0002\u0008\u000b\u0008\u0002\u0018\u00002\u00020\u0001B\'\u0012\u0006\u0010\u0002\u001a\u00020\u0003\u0012\u0006\u0010\u0004\u001a\u00020\u0005\u0012\u0006\u0010\u0006\u001a\u00020\u0005\u0012\u0006\u0010\u0007\u001a\u00020\u0005\u00a2\u0006\u0004\u0008\u0008\u0010\tR\u0011\u0010\u0002\u001a\u00020\u0003\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\n\u0010\u000bR\u0011\u0010\u0004\u001a\u00020\u0005\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u000c\u0010\rR\u0011\u0010\u0006\u001a\u00020\u0005\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u000e\u0010\rR\u0011\u0010\u0007\u001a\u00020\u0005\u00a2\u0006\u0008\n\u0000\u001a\u0004\u0008\u000f\u0010\r\u00a8\u0006\u0010"
    }
    d2 = {
        "Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;",
        "",
        "type",
        "",
        "offset",
        "",
        "vaddr",
        "size",
        "<init>",
        "(IJJJ)V",
        "getType",
        "()I",
        "getOffset",
        "()J",
        "getVaddr",
        "getSize",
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


# instance fields
.field private final offset:J

.field private final size:J

.field private final type:I

.field private final vaddr:J


# direct methods
.method public constructor <init>(IJJJ)V
    .locals 0

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput p1, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->type:I

    iput-wide p2, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->offset:J

    iput-wide p4, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->vaddr:J

    iput-wide p6, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->size:J

    return-void
.end method


# virtual methods
.method public final getOffset()J
    .locals 2

    iget-wide v0, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->offset:J

    return-wide v0
.end method

.method public final getSize()J
    .locals 2

    iget-wide v0, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->size:J

    return-wide v0
.end method

.method public final getType()I
    .locals 0

    iget p0, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->type:I

    return p0
.end method

.method public final getVaddr()J
    .locals 2

    iget-wide v0, p0, Lcom/magicloader/app/host/runtime/ElfNeeded$Segment;->vaddr:J

    return-wide v0
.end method
