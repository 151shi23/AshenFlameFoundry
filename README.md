<div align="center">

<img src="docs/images/banner.jpg" width="420" alt="Mineways Mobile">

# Mineways Mobile

**在手机上把 Minecraft 存档变成可用的 3D 模型**

[![License](https://img.shields.io/badge/License-GPLv3-3DA639?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Release](https://img.shields.io/github/v/release/151shi23/AshenFlameFoundry?style=flat-square&label=release)](https://github.com/151shi23/AshenFlameFoundry/releases)
[![PRs](https://img.shields.io/badge/PRs-welcome-FF6F61?style=flat-square)](CONTRIBUTING.md)

Java / 基岩 / 网易存档 → **OBJ**（含贴图与材质），全程离线，不联网、不上传。

</div>

---

## 它能做什么

| | |
|---|---|
| **框选即导出** | 在存档里拉一个长方体，只导这块；坐标、维度、缩放都可调 |
| **带贴图** | 输出 OBJ + MTL + PNG，直接拖进 Blender / Prisma3D / C4D |
| **三种存档** | Java 版、基岩版、网易版，自动识别格式并解密 |
| **模组地图** | 装了模组的存档也能转，认不出的方块按占位处理，不中断导出 |
| **内置预览** | 导出前先在手机上转一圈，确认没问题再打包 |
| **全程离线** | 转换在设备本地完成，存档不出手机 |

> 转换只读存档，不改原文件。导出结果落在「下载」目录，是一个可直接解压的 ZIP。

<p align="center">
  <img src="docs/images/p3d-before.jpg" width="49%" alt="转换前：Minecraft 存档中的建筑">
  <img src="docs/images/p3d-after.jpg" width="49%" alt="转换后：在 Prisma3D 中打开导出的 OBJ">
</p>

<p align="center"><sub>左：存档里的建筑原样　→　右：导出的 OBJ 直接在 Prisma3D 里打开</sub></p>

---

## 快速开始

1. 从 [Releases](https://github.com/151shi23/AshenFlameFoundry/releases) 装最新版
2. 选存档文件夹（支持 Shizuku 直读 `Android/data`）
3. 填 `X Y Z` 框选，选对**维度**
4. 点「开始导出」→ 出 OBJ + MTL + 贴图，可打包 ZIP 到「下载」

---

## 文档

| 我想用 | 我想改 | 我想参与 |
|---|---|---|
| [功能总览](docs/features.md) | [构建](docs/build.md) | [CONTRIBUTING.md](CONTRIBUTING.md) |
| [导出选项的三态](docs/export-options.md) | [目录结构](docs/layout.md) | [CONTRIBUTORS.md](CONTRIBUTORS.md) |
| [常见问题](docs/faq.md) | [模组转换](docs/mod-conversion.md) | [SECURITY.md](SECURITY.md) |
| [鸣谢](docs/credits.md) | [云控与云端配置](docs/cloud.md) | [Discussions](https://github.com/151shi23/AshenFlameFoundry/discussions) |

完整索引见 [docs/README.md](docs/README.md)。

---

## 本仓库包含什么

- ✅ 全部应用源码（Java / Kotlin / C++）、资源、构建脚本
- ✅ 文档、云控协议说明、第三方组件清单
- ❌ **不含** APK —— 安装包走 [Releases](https://github.com/151shi23/AshenFlameFoundry/releases)
- ❌ **不含** 大体积二进制资源（`assets/`、`jniLibs/`）—— 见 [构建](docs/build.md)，需自行放入
- ❌ **不含** 任何与第三方音乐平台解密、逆向相关的组件与数据

> 根目录的 `policy.json` / `ovo.txt` / `story.txt` 是**运行时远程读取**的文件，App 直接从本仓库 raw 地址拉取，**不要移动它们**。

---

## 参与贡献

| 你想做什么 | 去哪儿 |
|---|---|
| 报 bug（**请带截图与复现步骤**） | [New Issue → 缺陷反馈](https://github.com/151shi23/AshenFlameFoundry/issues/new?labels=bug&template=bug_report.yml) |
| 提功能建议 | [New Issue → 功能建议](https://github.com/151shi23/AshenFlameFoundry/issues/new?labels=enhancement&template=feature_request.yml) |
| 提 PR / 想知道怎么编译 | [CONTRIBUTING.md](CONTRIBUTING.md) |
| 加进贡献者名单（**不需要先有代码提交**） | [CONTRIBUTORS.md](CONTRIBUTORS.md) |
| 问用法、晒作品、聊点子 | [Discussions](https://github.com/151shi23/AshenFlameFoundry/discussions) |
| 安全问题（**别开公开 Issue**） | [SECURITY.md](SECURITY.md) |

讨论只针对代码与现象 —— 见 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。

---

## 鸣谢

**[AshenFlame·赤犹](docs/credits.md)** —— 测试：找出多个重大 bug（导出选项失效、3D 预览、导出 0 方块、玻璃等方块漏导、维度错误、选择器三态…），每次都给出可复现的现象与可靠日志
**[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** —— 策划与新功能建议（功能取舍与优先级、方向提案）
**[WINDQI](https://github.com/WINDQI2380570091)** —— 界面与主题：浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）

完整名单与上游依赖见 [docs/credits.md](docs/credits.md)。

---

---

## English

Mineways Mobile converts Minecraft **Java / Bedrock / NetEase** saves into **OBJ** (with textures and materials) entirely on-device — no upload, no telemetry.

Pick a region, export, preview in 3D, get a ZIP in your Downloads folder.

- **Docs are maintained in Chinese** (single source, no drift): start at [docs/README.md](docs/README.md)
- **Build**: JDK 17 · NDK 26.3.11579264 · compileSdk 34 — see [docs/build.md](docs/build.md)
- **Not in repo**: APKs (use [Releases](https://github.com/151shi23/AshenFlameFoundry/releases)), `assets/`, `jniLibs/`
- **Never move** `policy.json` / `ovo.txt` / `story.txt` — the app fetches them from this repo's raw URLs at runtime

License: GPL-3.0. Third-party notices in [THIRD_PARTY.md](THIRD_PARTY.md).

---

## 开发者

| | |
|---|---|
| **开发者** | 151shi123（123） |
| **抖音** | 32811719925 |
| **性质** | **个人主导开发，不属于任何团队、组织或公司** |

本项目由个人业余时间开发与维护。文中出现的"本项目""我们"均指维护者个人，不代表任何机构。
功能取舍、发版节奏、问题处理都由一个人决定 —— 所以请把响应时间预期放平，也请不要把项目当成有 SLA 的产品。

**移植（桌面版 Mineways → 安卓）与全部实现由开发者本人全权主导**，不委托他人。

## 许可 / License

[GPL-3.0](LICENSE)。第三方组件与逐条许可见 [THIRD_PARTY.md](THIRD_PARTY.md)。

## 免责声明

本项目与 Mojang、Microsoft、网易无关。请仅用于自己拥有或获授权的存档。
