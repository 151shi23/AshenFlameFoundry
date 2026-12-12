# 基岩版启动器：微软账号登录链路接入说明

> 适用工程：`MinewaysMobile`（`com.mineways`）
> 相关包：`app/src/main/java/com/mineways/magicloader`、`app/src/main/magicloader/smali`
> 日期：2026-11-29

---

## 1. 为什么之前登录走不通

MagicLoader 的宿主代理方案把「游戏 Java 层」整层复制进了自己的 DEX（`com.mojang.minecraftpe.*`），
但**微软认证栈是游戏的独立依赖，不在那层里**。移植时只带了 `com/mojang`、`com/magicloader`、`me/nnfyls`，
于是：

| 闸门 | 原状态 | 后果 |
|---|---|---|
| 认证类缺失 | DEX 里没有 `com.microsoft.xal.*` / `com.microsoft.xbox.idp.*` | `nativeInitializeXboxLive` 回调到 Java 时 `NoClassDefFoundError` |
| 登录页未声明 | Manifest 里没有 XAL 的两个 Activity | `startActivity` → `ActivityNotFoundException`，表现为「点登录没反应」 |
| 签名伪装 | 已有（`me/nnfyls` + `SIGNATURE_HASH_KEY`） | 正常 |
| 许可校验 | 已有（`checkLicense` 返回 0） | 正常 |
| 完整性令牌 | 已有（UUID 顶替） | 正常 |

也就是说：**后三道已经就位，缺的是前两道。**

---

## 2. 本次改动

### 2.1 补入微软认证栈（700 个 smali）

从样本 APK 的 `classes.dex` / `classes2.dex` 中提取，合并进 `app/src/main/magicloader/smali/`：

```
com/microsoft/xal/                 25 类   XAL：登录 WebView、浏览器选择、设备信息、加密
com/microsoft/xbox/               560 类   Xbox IDP：Interop、配置、UI、网络层
com/microsoft/xboxlive/             1 类   本地存储路径
com/microsoft/xboxtcui/             8 类   Xbox Title-Callable UI
com/microsoft/applications/        91 类   MAESDK / 1DS 遥测 Java 桥
com/microsoft/playfab/              5 类   PlayFab Java 桥
com/xbox/httpclient/               10 类   libHttpClient 的 Java 侧
```

合计 700 个文件、约 4,100 个方法。加上原有 288 个 smali，dex 总量约 6,000 方法，
远低于单 dex 65,536 上限，**不需要拆 multidex**。

> 校验：`build/tmp/magicloader-test.dex` 由 `tools/MagicLoaderSmaliBuild.java` 直接汇编，
> 产出 943 KB，`WebKitWebViewController` / `BrowserLaunchActivity` / `Interop` /
> `Constants` / `MainActivity` / `nnfyls` 全部在位。

### 2.2 Manifest 补声明（`app/src/main/AndroidManifest.xml`）

```xml
<activity
    android:name="com.microsoft.xal.browser.BrowserLaunchActivity"
    android:process=":game"
    android:taskAffinity="com.mineways.game"
    android:exported="false"
    android:enabled="@bool/magicloader_supported"
    android:theme="@android:style/Theme.Material.NoActionBar" ... />

<activity
    android:name="com.microsoft.xal.browser.WebKitWebViewController"
    android:label="Sign in"
    android:process=":game"
    android:taskAffinity="com.mineways.game"
    android:exported="false"
    android:enabled="@bool/magicloader_supported"
    android:theme="@style/Theme.AppCompat.Light.DarkActionBar"
    android:windowSoftInputMode="adjustResize" ... />
```

三条约束不能改：

1. **`:game` 进程** —— XAL 的 native 句柄（`XboxLiveAppConfig` 里的 `long id`）是进程内的，跨进程即失效；
2. **`taskAffinity` 与游戏 Activity 一致** —— 否则登录页落到独立任务栈，返回时游戏 Activity 被回收；
3. **`exported=false`** —— 只在应用内拉起，避免被外部应用调起登录页。

另外补了一条共享库声明：

```xml
<uses-library android:name="org.apache.http.legacy" android:required="false" />
```

原因：Xbox IDP 的旧网络层（`com.microsoft.xbox.toolkit.network.*`）走 `org.apache.http.*`，
API 28 起这些类已从 boot classpath 移除，不挂 legacy 库的话一旦走到 `XLEHttpClient`
就是 `NoClassDefFoundError`。`required=false` 保证个别没提供该库的 ROM 也能装。

### 2.3 诊断面板加自检（`MagicLoaderActivity`）

设置页「诊断」里新增三行，直接对应登录失败时最常见的三种原因：

```
登录组件：4/4
登录页进程：com.mineways:game
游戏签名：已伪装为 Mojang 官方
```

- **登录组件**：反射 `Class.forName` 四个关键类，缺哪个就点名；
- **登录页进程**：`getActivityInfo` 查 `WebKitWebViewController`，验证 Manifest 是否生效；
- **游戏签名**：读 `getPackageInfo("com.mojang.minecraftpe").signatures`，算 SHA-256
  与 Mojang 官方证书比对（`31be4009…f9c`）。显示「已伪装」说明 Parcel 层劫持已生效。

---

### 2.4 移走会遮蔽 smali 的桩类（关键）

工程里原本有两个「占位桩」放在**会被打包**的源集里：

```
app/src/main/java/com/microsoft/xbox/idp/interop/Interop.java      → RegisterWithGNS() 空实现
app/src/main/java/com/microsoft/applications/events/HttpClient.java → 构造函数空实现
```

它们会被编译进应用主 dex（实测落在 `classes6.dex`），而 smali 汇编出的 dex 是构建后
追加的 `classes12.dex`。**类加载器按 dex 顺序解析，先命中的赢**——于是空桩会顶掉真实现：

- `Interop.RegisterWithGNS()` 变成空调用，Xbox 网络栈永远不会注册；
- 真 `Interop` 的 native 方法在桩里不存在，native 侧 JNI 查找必然失败。

处理：把这两个文件移到 `app/src/compileOnly/java/`（该目录不是编译源集，只是桩源码暂存区，
与既有的 `com/microsoft/applications/events/Constants.java` 一致）。

> 校验方式：`tools/verify_ms_login.py` 会打印每个关键类落在哪个 dex；
> 若 `Interop` 落在 `classes6.dex` 而不是合并 dex，说明还有桩在遮蔽。



## 3. 构建与验证

### 3.1 构建

```bash
./gradlew :app:assembleRelease
```

`assembleRelease` 之后会自动跑 `mergeMagicLoaderDex`，把 smali 汇编出的
`classes.dex` 作为独立 dex 塞进 APK（`META-INF/magicloader-dex.txt` 记录文件名，便于增量覆盖）。

### 3.2 装机验证顺序

```bash
# ① 组件是否真的进了 DEX
adb shell "unzip -l /data/app/*/com.mineways*/base.apk | grep classes"   # 有多份 dex 即正常

# ② 登录页能否被拉起（不开游戏，直接试）
adb shell am start -n com.mineways/com.microsoft.xal.browser.WebKitWebViewController

# ③ 游戏内登录过程
adb logcat -s XalLogger:* MinecraftPE:* MagicHost:*
```

期望日志：

```
XalLogger  Important     onCreate()
XalLogger  Information   Deleted cookies for login.live.com
（不应出现）MinecraftPE  XboxLive initialization failed
```

### 3.3 故障对照

| 现象 | 定位 | 处理 |
|---|---|---|
| 点登录无反应 | `ActivityNotFoundException` | Manifest 两个 XAL Activity 是否被 `magicloader_supported` 关掉 |
| 启动即崩 `NoClassDefFoundError: com.microsoft.xal…` | 2.1 未生效 | 确认 smali 目录在 `src/main/magicloader/smali/com/microsoft`，且 dex 已重新汇编 |
| 登录页白屏 | TLS / WebView | 确认 `GameBoot.prepare()` 里 `installSecurityProvider()` 已执行（Conscrypt 插到 Provider 第一位） |
| 登录页能开，账号校验不过 | 签名伪装未生效 | 看诊断面板「游戏签名」；若不是「已伪装」，检查 `MinewaysApp.attachBaseContext` 里的 `Class.forName("me.nnfyls")` |
| `NoClassDefFoundError: org.apache.http…` | uses-library | 确认 2.2 的 `org.apache.http.legacy` 已加 |

---

## 4. 原理要点（简述）

完整的机制分析见 `MagicLoader_微软登录限制绕过分析.md`。这里只留三条与本次改动直接相关的：

1. **XBL 服务端不校验 APK 签名**。OAuth 走 WebView 授权码模式（`START_URL`/`END_URL` + JS 桥），
   不使用绑定包名与签名指纹的 `msauth://` 重定向。签名校验只发生在客户端本地，
   所以本地代码被改写后即可通过。

2. **签名伪装必须两层同时做**：Java 侧 Parcel 劫持（`PackageInfo.CREATOR`）负责
   `getPackageInfo` 路径，`HardwareInformation.SIGNATURE_HASH_KEY` 常量负责 native 回调路径。
   只做前者，native 拿到的哈希与伪造证书对不上。

3. **常量不是随便填的**：`-916593546` == `Arrays.hashCode(Mojang 证书 DER)`。
   换证书就要重算，且注意 Java `byte` 有符号（`b > 0x7F` 时按 `b - 256` 参与 `31*h+b`）。

---

## 5. 改动清单

| 文件 | 改动 |
|---|---|
| `app/src/main/magicloader/smali/com/microsoft/**` | 新增 690 个 smali |
| `app/src/main/magicloader/smali/com/xbox/**` | 新增 10 个 smali |
| `app/src/main/AndroidManifest.xml` | 新增 2 个 Activity + 1 个 `uses-library` |
| `app/src/main/java/com/mineways/magicloader/MagicLoaderActivity.java` | 诊断面板新增登录链路自检 |
