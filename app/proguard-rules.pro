# ============================================================================
# AFF 工具箱 R8 keep 规则（保守版）
#
# 为什么保守：这个工程里有大量「按名字找类/方法」的路径 —— Shizuku 反射、
# RFix/Tinker 热修、JNI native 方法、WebView 的 @JavascriptInterface、
# 云端配置按 id/类名引用 Activity、资源按 `ic_*` 名字查找。没有真机回归的前提下
# 全量混淆等于赌运行时不会 NoSuchMethodError。
#
# 所以这里只做「保留 + 允许删死代码」：
#   -com.mineways.** 全部保留（不混淆、不裁剪成员）
#   -第三方运行时按包保留
# 体积收益主要来自 R8 删掉未被引用的类与 shrinkResources 删掉的资源。
#
# 正式开启方式：./gradlew :app:assembleRelease -Pminify=true
# 关闭（默认）：./gradlew :app:assembleRelease
# ============================================================================

-dontwarn **
# 不混淆：保留所有类/成员名字，只让 R8 删死代码与无用资源。
# 云控按类名引用 Activity、Shizuku/RFix 反射、JNI 符号都依赖原始名字。
-dontobfuscate
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# ---- JNI：native 方法名与 .so 里的 Java_<包>_<类>_<方法> 必须一一对应 ----
-keepclasseswithmembernames class * {
    native <methods>;
}

# ---- WebView JS Bridge ----
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ---- 本工程全部业务代码：按名反射 / 云端按类名引用 / 资源按名查找 ----
-keep class com.mineways.** { *; }
-keep interface com.mineways.** { *; }
-keep enum com.mineways.** { *; }

# ---- 热修（RFix / Tinker）：注解、代理 Application、补丁加载全部按名 ----
-keep class com.tencent.rfix.** { *; }
-keep class com.tencent.tinker.** { *; }
-keep class com.tencent.tinker.loader.** { *; }
-keep @com.tencent.rfix.anno.ApplicationProxy class * { *; }

# ---- Shizuku：反射调用被标记 private 的 newProcess ----
-keep class dev.rikka.shizuku.** { *; }
-keep class rikka.shizuku.** { *; }

# ---- org.json：原生解析服务端 JSON（nullableText 依赖字段名） ----
-keep class org.json.** { *; }

# ---- xz：Blender 解包用反射调用，离线构建拿不到时还要回退设备命令 ----
-keep class org.tukaani.xz.** { *; }

# ---- MediaPipe / CameraX：任务模型与 native 回调 ----
-keep class com.google.mediapipe.** { *; }

# ---- Compose / backdrop：库自身的反射入口 ----
-keep class androidx.compose.runtime.** { *; }
-dontwarn androidx.compose.**

# ---- YSM 解析：官方预编译 JNI ----
-keep class com.mineways.ysm.** { *; }
-keep class com.ysm.parser.** { *; }

# ---- 资源按名查找：见 res/raw/keep.xml ----

# 原生页插件 SPI：插件 dex 编译时按这些接口与方法签名链接，宿主侧不得混淆改名
-keep class aff.api.** { *; }
-keepnames class aff.api.** { *; }
