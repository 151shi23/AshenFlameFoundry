.class Lcom/magicloader/app/injected/MenuTabs$1;
.super Ljava/lang/Object;

# interfaces
.implements Lcom/google/android/material/tabs/TabLayout$OnTabSelectedListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lcom/magicloader/app/injected/MenuTabs;-><init>(Landroid/content/Context;Ljava/util/List;Lcom/magicloader/app/injected/MenuTabs$Listener;)V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lcom/magicloader/app/injected/MenuTabs;

.field final synthetic val$listener:Lcom/magicloader/app/injected/MenuTabs$Listener;


# direct methods
.method constructor <init>(Lcom/magicloader/app/injected/MenuTabs;Lcom/magicloader/app/injected/MenuTabs$Listener;)V
    .locals 0
    .annotation system Ldalvik/annotation/MethodParameters;
        accessFlags = {
            0x8010,
            0x1010
        }
        names = {
            null,
            null
        }
    .end annotation

    .annotation system Ldalvik/annotation/Signature;
        value = {
            "()V"
        }
    .end annotation

    iput-object p1, p0, Lcom/magicloader/app/injected/MenuTabs$1;->this$0:Lcom/magicloader/app/injected/MenuTabs;

    iput-object p2, p0, Lcom/magicloader/app/injected/MenuTabs$1;->val$listener:Lcom/magicloader/app/injected/MenuTabs$Listener;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onTabReselected(Lcom/google/android/material/tabs/TabLayout$Tab;)V
    .locals 0

    return-void
.end method

.method public onTabSelected(Lcom/google/android/material/tabs/TabLayout$Tab;)V
    .locals 1

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuTabs$1;->this$0:Lcom/magicloader/app/injected/MenuTabs;

    invoke-static {v0}, Lcom/magicloader/app/injected/MenuTabs;->-$$Nest$fgetsyncing(Lcom/magicloader/app/injected/MenuTabs;)Z

    move-result v0

    if-nez v0, :cond_0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuTabs$1;->val$listener:Lcom/magicloader/app/injected/MenuTabs$Listener;

    invoke-virtual {p1}, Lcom/google/android/material/tabs/TabLayout$Tab;->getTag()Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/String;

    invoke-interface {p0, p1}, Lcom/magicloader/app/injected/MenuTabs$Listener;->onSelected(Ljava/lang/String;)V

    :cond_0
    return-void
.end method

.method public onTabUnselected(Lcom/google/android/material/tabs/TabLayout$Tab;)V
    .locals 0

    return-void
.end method
