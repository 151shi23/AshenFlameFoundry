buildscript {
    repositories {
        google()
        mavenCentral()
        // Shiply（腾讯 RFix）热修复构建插件仓库
        maven { url = uri("https://maven.cnb.cool/tencent-tds/shiply-public/-/packages//") }
    }
    dependencies {
        classpath("com.tencent.rfix:RFix-gradle-plugin:2.1.0")
    }
}

plugins {
    // 8.5.2 → 8.7.3：Compose 1.10.x 要求 AGP ≥ 8.6（为了直接用 io.github.kyant0:backdrop 那个库）
    id("com.android.application") version "8.7.3" apply false
}