.class public interface abstract Lcom/magicloader/runtime/TextInputProxy$Listener;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/EnclosingClass;
    value = Lcom/magicloader/runtime/TextInputProxy;
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x609
    name = "Listener"
.end annotation


# virtual methods
.method public abstract onBack()V
.end method

.method public abstract onCaret(I)V
.end method

.method public abstract onDeleteWhenEmpty()V
.end method

.method public abstract onReturn()V
.end method

.method public abstract onText(Ljava/lang/String;)V
.end method
