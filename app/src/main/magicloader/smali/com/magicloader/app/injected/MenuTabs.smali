.class final Lcom/magicloader/app/injected/MenuTabs;
.super Ljava/lang/Object;


# annotations
.annotation system Ldalvik/annotation/MemberClasses;
    value = {
        Lcom/magicloader/app/injected/MenuTabs$Listener;
    }
.end annotation


# instance fields
.field private syncing:Z

.field private final tabs:Lcom/google/android/material/tabs/TabLayout;


# direct methods
.method static bridge synthetic -$$Nest$fgetsyncing(Lcom/magicloader/app/injected/MenuTabs;)Z
    .locals 0

    iget-boolean p0, p0, Lcom/magicloader/app/injected/MenuTabs;->syncing:Z

    return p0
.end method

.method constructor <init>(Landroid/content/Context;Ljava/util/List;Lcom/magicloader/app/injected/MenuTabs$Listener;)V
    .locals 1
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Landroid/content/Context;",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;",
            "Lcom/magicloader/app/injected/MenuTabs$Listener;",
            ")V"
        }
    .end annotation

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    new-instance v0, Lcom/google/android/material/tabs/TabLayout;

    invoke-direct {v0, p1}, Lcom/google/android/material/tabs/TabLayout;-><init>(Landroid/content/Context;)V

    iput-object v0, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    const/4 p1, 0x0

    invoke-virtual {v0, p1}, Lcom/google/android/material/tabs/TabLayout;->setTabMode(I)V

    const/4 p1, 0x2

    invoke-virtual {v0, p1}, Lcom/google/android/material/tabs/TabLayout;->setTabGravity(I)V

    new-instance p1, Lcom/magicloader/app/injected/MenuTabs$1;

    invoke-direct {p1, p0, p3}, Lcom/magicloader/app/injected/MenuTabs$1;-><init>(Lcom/magicloader/app/injected/MenuTabs;Lcom/magicloader/app/injected/MenuTabs$Listener;)V

    invoke-virtual {v0, p1}, Lcom/google/android/material/tabs/TabLayout;->addOnTabSelectedListener(Lcom/google/android/material/tabs/TabLayout$OnTabSelectedListener;)V

    invoke-virtual {p0, p2}, Lcom/magicloader/app/injected/MenuTabs;->setGroups(Ljava/util/List;)V

    return-void
.end method


# virtual methods
.method select(Ljava/lang/String;)V
    .locals 4

    const/4 v0, 0x1

    iput-boolean v0, p0, Lcom/magicloader/app/injected/MenuTabs;->syncing:Z

    const/4 v0, 0x0

    move v1, v0

    :goto_0
    iget-object v2, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    invoke-virtual {v2}, Lcom/google/android/material/tabs/TabLayout;->getTabCount()I

    move-result v2

    if-ge v1, v2, :cond_1

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    invoke-virtual {v2, v1}, Lcom/google/android/material/tabs/TabLayout;->getTabAt(I)Lcom/google/android/material/tabs/TabLayout$Tab;

    move-result-object v2

    if-eqz v2, :cond_0

    invoke-virtual {v2}, Lcom/google/android/material/tabs/TabLayout$Tab;->getTag()Ljava/lang/Object;

    move-result-object v3

    invoke-virtual {p1, v3}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z

    move-result v3

    if-eqz v3, :cond_0

    invoke-virtual {v2}, Lcom/google/android/material/tabs/TabLayout$Tab;->isSelected()Z

    move-result p1

    if-nez p1, :cond_1

    invoke-virtual {v2}, Lcom/google/android/material/tabs/TabLayout$Tab;->select()V

    goto :goto_1

    :cond_0
    add-int/lit8 v1, v1, 0x1

    goto :goto_0

    :cond_1
    :goto_1
    iput-boolean v0, p0, Lcom/magicloader/app/injected/MenuTabs;->syncing:Z

    return-void
.end method

.method setGroups(Ljava/util/List;)V
    .locals 4
    .annotation system Ldalvik/annotation/Signature;
        value = {
            "(",
            "Ljava/util/List<",
            "Ljava/lang/String;",
            ">;)V"
        }
    .end annotation

    const/4 v0, 0x1

    iput-boolean v0, p0, Lcom/magicloader/app/injected/MenuTabs;->syncing:Z

    iget-object v0, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    invoke-virtual {v0}, Lcom/google/android/material/tabs/TabLayout;->removeAllTabs()V

    invoke-interface {p1}, Ljava/util/List;->iterator()Ljava/util/Iterator;

    move-result-object p1

    :goto_0
    invoke-interface {p1}, Ljava/util/Iterator;->hasNext()Z

    move-result v0

    const/4 v1, 0x0

    if-eqz v0, :cond_0

    invoke-interface {p1}, Ljava/util/Iterator;->next()Ljava/lang/Object;

    move-result-object v0

    check-cast v0, Ljava/lang/String;

    iget-object v2, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    invoke-virtual {v2}, Lcom/google/android/material/tabs/TabLayout;->newTab()Lcom/google/android/material/tabs/TabLayout$Tab;

    move-result-object v3

    invoke-virtual {v3, v0}, Lcom/google/android/material/tabs/TabLayout$Tab;->setText(Ljava/lang/CharSequence;)Lcom/google/android/material/tabs/TabLayout$Tab;

    move-result-object v3

    invoke-virtual {v3, v0}, Lcom/google/android/material/tabs/TabLayout$Tab;->setTag(Ljava/lang/Object;)Lcom/google/android/material/tabs/TabLayout$Tab;

    move-result-object v0

    invoke-virtual {v2, v0, v1}, Lcom/google/android/material/tabs/TabLayout;->addTab(Lcom/google/android/material/tabs/TabLayout$Tab;Z)V

    goto :goto_0

    :cond_0
    iput-boolean v1, p0, Lcom/magicloader/app/injected/MenuTabs;->syncing:Z

    return-void
.end method

.method view()Landroid/view/View;
    .locals 0

    iget-object p0, p0, Lcom/magicloader/app/injected/MenuTabs;->tabs:Lcom/google/android/material/tabs/TabLayout;

    return-object p0
.end method
