# 构建

## 环境要求

| 项 | 值 |
|---|---|
| JDK | **17**（`sourceCompatibility = 17`）|
| Android SDK | 平台 **34**、Build-Tools **34.x** |
| NDK | **26.3.11579264**（`ndkVersion`）|
| CMake | 随 SDK 安装即可（`app/src/main/cpp/CMakeLists.txt`）|
| Gradle | 使用仓库自带 wrapper（8.14.5）|
| 设备 | Android **8.0+（API 26）**；ABI：`arm64-v8a`、`armeabi-v7a`、`x86_64` |

> **Windows 提示**：Android Gradle Plugin 拒绝**含非 ASCII 字符的工程路径**（中文目录会直接构建失败）。
> 克隆到纯英文路径（如 `C:\dev\MinewaysMobile`）再构建；仓库自带 `tools/build_release.ps1` 也会先把源码复制到 `C:\mmbuild` 这类纯 ASCII 目录再编译。

> 原生库已按 **16 KB 页**对齐（`arm64-v8a` / `x86_64`），可在 Android 15+ 的 16 KB 页设备上正常加载。

## 命令

```bash
# 1) 环境变量（换成你自己的路径）
export ANDROID_HOME=$HOME/Android/Sdk
export JAVA_HOME=/path/to/jdk-17
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$JAVA_HOME/bin:$PATH"

# 2) 写本机 SDK 路径（该文件已被 .gitignore 忽略）
echo "sdk.dir=$ANDROID_HOME" > local.properties

# 3) 调试包
./gradlew :app:assembleDebug
#    产物：app/build/outputs/apk/debug/app-debug.apk

# 4) 正式包（未签名，自行用 apksigner 签名）
./gradlew :app:assembleRelease
#    产物：app/build/outputs/apk/release/app-release-unsigned.apk

# 5) 只编译原生核心（可选，排查 C++ 问题）
./gradlew :app:externalNativeBuildRelease

# 6) 单元测试（验证「导出选项」选择器的多选 / 单选 / 不选三态）
./gradlew :app:testDebugUnitTest
#    报告：app/build/reports/tests/testDebugUnitTest/index.html
```

签名示例（**不要把 keystore 提交进仓库**）：

```bash
zipalign -f -P 16 4 app-release-unsigned.apk app-aligned.apk
apksigner sign --ks my-release.jks --ks-key-alias myalias \
  --out MinewaysMobile-release.apk app-aligned.apk
```

#### Windows 一键脚本

```powershell
powershell -ExecutionPolicy Bypass -File neteasemc\tools\build_release.ps1
```

参数：

| 参数 | 默认值 | 说明 |
|---|---|---|
| `-StorePass` | `Mineways2026` | 密钥库口令（store 与 key 同一口令）；留空时先读环境变量 `MINEWAYS_STOREPASS`，再交互输入 |
| `-Alias` | `mineways` | **必须与 keystore 里实际存在的 PrivateKeyEntry 别名一致**，否则报 `entry ... does not contain a key` |
| `-Sandbox` | `C:\mmbuild` | 纯 ASCII 构建沙箱 |
| `-SkipSign` | — | 只构建不签名 |
| `-Offline` | — | 强制 Gradle 离线（依赖已全部缓存时更快）|

脚本会依次做六件事：清空并重建沙箱 → `gradle :app:assembleDebug :app:assembleRelease` → `zipalign -P 16` + `apksigner` 签名 → 核验（证书指纹、`aapt2` 校验 Activity 注册与小游戏/Blockbench 资产是否在包内）→ **Java 9+ 类型自检**（扫 dex 里是否引用了旧 Android 上不存在的 `System$Logger` / `Module` / `HexFormat` / `StackWalker` 等）→ 把成品复制到工作区根目录与 `产物\`。

> **脚本文件必须保存为 UTF-8 with BOM。** Windows PowerShell 5.1 会按 ANSI 解析无 BOM 的文件，中文路径与提示会全部乱码，甚至报 `Error formatting a string`。编辑保存时请保留 BOM。
>
> 沙箱复制阶段可能出现 `robocopy ... being used by another process`：那是 IDE 或 Gradle 守护进程占用了 `C:\mmbuild\app\build` 下的 dex 文件，**不影响构建结果**；想消除告警就先关掉打开该目录的 IDE 或执行 `gradle --stop`。

## 构建产物去哪了

| 命令 | 产物 |
|---|---|
| `assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` |
| `assembleRelease` | `app/build/outputs/apk/release/app-release-unsigned.apk`（未签名） |
| `externalNativeBuildRelease` | `.cxx/` 下的 `.so`，只编原生、不打 APK |

## 常见构建失败

| 现象 | 原因 | 处理 |
|---|---|---|
| `Android Gradle Plugin` 报路径含非法字符 | 工程路径里有中文/非 ASCII | 换到 `C://dev//MinewaysMobile` 这类纯英文路径 |
| `Unexpected native build target xxx` | `build.gradle.kts` 的 `targets` 列了 CMakeLists 里不存在的目标 | 两边对齐；本仓库历史上出过 `mdsp_selftest` 悬空引用 |
| 资源/字体缺失但能编过 | `assets/`、`jniLibs/` 不入库（体积与再分发许可） | 见 [CONTRIBUTING.md](../CONTRIBUTING.md)，自行放入 |
| 同一目录并行跑两个 Gradle | 锁冲突、dex 被占用 | 一个编完再编下一个；必要时 `gradle --stop` |
| `robocopy ... being used by another process` | IDE 或 Gradle 守护进程占着沙箱里的 dex | 不影响结果；关掉 IDE 或 `gradle --stop` 后重跑 |

## 原生库

- ABI：`arm64-v8a`、`armeabi-v7a`、`x86_64`
- 已按 **16 KB 页**对齐（`arm64-v8a` / `x86_64`），可在 Android 15+ 的 16 KB 页设备上正常加载
- 主要目标：`mineways_core`（读档/网格/OBJ 写出）、`seedmap`、`fmtconv`（格式转换）、`packcore`（材质包转换）

## 测试

```bash
./gradlew :app:testDebugUnitTest
# 报告：app/build/reports/tests/testDebugUnitTest/index.html
```

单元测试覆盖「导出选项」选择器的多选 / 单选 / 不选三态 —— 这是历史 bug 高发区，改动选择器逻辑后必须跑。
