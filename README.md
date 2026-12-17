<div align="center">

<img src="docs/images/banner.jpg" width="420" alt="AshenFlame Foundry · 烬火工具箱">

# AshenFlame Foundry · 烬火工具箱

**我的世界安卓工具箱：存档导出 OBJ、3D 预览、贴图/材质导出。支持网易版 / Java 版 / 基岩版，全程离线，不上传存档。**

[![Android CI](https://github.com/151shi23/AshenFlameFoundry/actions/workflows/android.yml/badge.svg?branch=main&style=for-the-badge)](https://github.com/151shi23/AshenFlameFoundry/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/License-GPL--3.0-3DA639?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Release](https://img.shields.io/github/v/release/151shi23/AshenFlameFoundry?style=for-the-badge&label=latest)](https://github.com/151shi23/AshenFlameFoundry/releases)
[![Stars](https://img.shields.io/github/stars/151shi23/AshenFlameFoundry?style=for-the-badge&logo=github)](https://github.com/151shi23/AshenFlameFoundry/stargazers)
[![PRs](https://img.shields.io/badge/PRs-welcome-FF6F61?style=for-the-badge)](CONTRIBUTING.md)
[![官方文档](https://img.shields.io/badge/%E5%AE%98%E6%96%B9%E6%96%87%E6%A1%A3-151shi23.github.io-1f6feb?style=for-the-badge&logo=readthedocs&logoColor=white)](https://151shi23.github.io/AshenFlameFoundry-Docs/)

</div>

> 一个 App，多个工具；按需使用，不捆绑群聊。
>
> 当前包含：Mineways Mobile（存档 → OBJ）、three.js 3D 预览、贴图/材质导出。

<br>

<div align="center">

[工具箱里有什么](#工具箱里有什么) · [它能做什么](#它能做什么) · [快速开始](#快速开始) · [相关仓库](#相关仓库) · [文档](#文档) · [参与贡献](#参与贡献) · [鸣谢](#鸣谢) · [开发者](#开发者) · [English](#english)

</div>

---

## 工具箱里有什么

**47 个本地工具 + 132 条网页入口，合计 179 项**（按代码登记表逐行统计，不是宣传页上的估数）。

| 类目 | 数量 | 代表工具 |
|---|---|---|
| 存档 · 导出 · 转换 | 6 | 存档导出、网易存档解密、基岩 → Java、真实世界生成、离线种子地图、像素地图存档 |
| 建模 · 预览 · 模型工具 | 11 | 3D 预览、AR 实景摆放、蓝图中心、图片转模型、皮肤工作室、Blockbench、Mine-imator、P3D 工具 |
| 材质 · 资源 | 4 | 基岩材质包转 Java、Java 材质包转基岩、资源广场、通用资源提取 |
| 玩机 · 系统 · 安全 | 9 | 基岩版启动器、搞机工具箱、棱镜玩机、文件保险箱、稀疏文件制作器、安全守护、日志诊断、文件修复、AstrBot |
| 音频 · 视频 · 图像 | 8 | 本地播放器、音乐播放器、视频剪辑、剪辑标识清除、GIF 工具、风景增强、PhotoCraft、颜色代码 |
| 创作 · AI · 其他 | 9 | AI 动画助手、动作捕捉、Blender 渲染、开源商店、串词工具箱、寂零快跑、云间列车、莱茵生命终端、YSM 解密 |
| 网页工具入口 | 132 | 素材 / 皮肤 / 材质 / 命令 / 服务器状态等，需网络 |

> 本地 47 项：免费 45 · 白名单 2。网页入口只是入口，离线不可用。
> **NBT 浏览**仍在规划中，未计入上表 —— 没做的功能不写「已上线」。
> 与 Mineways（PC）及其他手机工具的逐项对比、以及每项能力的边界，见 [docs/compare.md](docs/compare.md)。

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

## 相关仓库

项目不止一个仓库：主程序、资源包、官网、云控闸门、资源广场各有分工。

| 仓库 | 作用 |
|---|---|
| [AshenFlameFoundry](https://github.com/151shi23/AshenFlameFoundry) | **主仓库** —— 安卓端源码（你在这里） |
| [AshenFlameFoundry-Docs](https://github.com/151shi23/AshenFlameFoundry-Docs) | **官方文档站** —— 50 个本地功能 + 132 个在线工具的使用、产物与报错排查，按大 / 小 / 子分类组织；线上地址 [151shi23.github.io/AshenFlameFoundry-Docs](https://151shi23.github.io/AshenFlameFoundry-Docs/) |
| [AshenFlameAssets](https://github.com/151shi23/AshenFlameAssets) | 按需下载资源包，不随主 APK 分发 |
| [ACE-.github.io](https://github.com/151shi23/ACE-.github.io) | 官网 —— PC 一镜到底 3D 版 + 手机翻页版，线上地址 [151shi23.github.io/ACE-.github.io](https://151shi23.github.io/ACE-.github.io/) |
| [Mineways-Gate](https://github.com/151shi23/Mineways-Gate) | 云控标记仓库：根目录 1 个文件 = 放行，出现第 2 个 = 拦截停服 |
| [MinewaysMobile-Resources](https://github.com/151shi23/MinewaysMobile-Resources) | 资源广场目录 |
| [opencut-classic](https://github.com/151shi23/opencut-classic) | 剪辑器安卓移植（离线字幕识别、在线字体包、花字与关键帧动画） |

**社区衍生**

| 仓库 | 作用 |
|---|---|
| [AshenFlameFoundry-Remix](https://github.com/WINDQI2380570091/AshenFlameFoundry-Remix) | 浅色主题 / Google Sans 字体，改动已通过 PR #1 合入主仓库 |

**上游项目**

| 项目 | 作用 |
|---|---|
| [Mineways](https://github.com/erich666/Mineways) | 读档 / 网格 / OBJ 导出内核 |
| [OpenCut](https://github.com/OpenCut-app/OpenCut) | 剪辑器前端 |
| [Chunker](https://github.com/hivemc/chunker) | 基岩版 → Java 版世界转换 |

完整依赖与许可见 [THIRD_PARTY.md](THIRD_PARTY.md)。

---

## 文档

> **在线官方文档**：<https://151shi23.github.io/AshenFlameFoundry-Docs/> —— 每个功能一页：入口、步骤、产物位置与报错处理；五大分区分「开始使用 / 本地功能手册 / 在线工具 / 报错排查 / 参与贡献」。源码在 [AshenFlameFoundry-Docs](https://github.com/151shi23/AshenFlameFoundry-Docs)，欢迎直接提 PR 修改文档或界面。

**唯一的完整索引在 [docs/README.md](docs/README.md)** —— 明细只在那里维护（这里只放门牌，避免两边各写一份然后各自漂移）。

| 你要做的事 | 从这几份开始 |
|---|---|
| **查** · 每个功能怎么用、报错怎么解 | [官方文档站](https://151shi23.github.io/AshenFlameFoundry-Docs/)（大分类 / 小分类 / 子分类，含统一层：任务中心 / 消息中心 / 存储中心） |
| **用** · 装好、导出、某个方块没出来 | [功能总览](docs/features.md) · [常见问题](docs/faq.md) · [导出选项的三态](docs/export-options.md) · [模组转换](docs/mod-conversion.md) |
| **选** · 它和 Mineways（PC）/ 其他手机工具比怎么样 | [对比表](docs/compare.md) |
| **建** · 编译、改代码、搞懂内部机制 | [构建](docs/build.md) · [目录结构](docs/layout.md) · [云控与云端配置](docs/cloud.md) · [微软账号登录](docs/magicloader-ms-login.md) |
| **参与** · Issue / PR / 漏洞 / 挂名 | [CONTRIBUTING](CONTRIBUTING.md) · [CONTRIBUTORS](CONTRIBUTORS.md) · [SECURITY](SECURITY.md) · [鸣谢](docs/credits.md) · [Discussions](https://github.com/151shi23/AshenFlameFoundry/discussions) |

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

**[AshenFlame·赤犹](docs/credits.md)** —— 测试：找出多个重大 bug（导出选项失效、3D 预览、0 方块、玻璃漏导、维度错误、选择器三态…），每次都给出可复现的现象与可靠日志

**[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** —— 策划与新功能建议（功能取舍与优先级、方向提案）

**[WINDQI](https://github.com/WINDQI2380570091)** —— 界面与主题：浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）

完整名单与上游依赖见 [docs/credits.md](docs/credits.md)。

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

---

## English

AshenFlame Foundry is a **Minecraft Android toolbox**. The flagship module, Mineways Mobile, converts **Java / Bedrock / NetEase** saves into **OBJ** (with textures and materials) entirely on-device — no upload, no telemetry. A three.js 3D preview and texture/material export ship with it.

Pick a region, export, preview in 3D, get a ZIP in your Downloads folder.

- **Official documentation site**: <https://151shi23.github.io/AshenFlameFoundry-Docs/> (Chinese; contributing/editing guide included)
- **Docs are maintained in Chinese** (single source, no drift): start at [docs/README.md](docs/README.md)
- **Related repos**: assets, website, cloud gate, resource plaza — see [Related repositories](#相关仓库)
- **Build**: JDK 17 · NDK 26.3.11579264 — see [docs/build.md](docs/build.md)
- **Not in repo**: APKs (use [Releases](https://github.com/151shi23/AshenFlameFoundry/releases)), `assets/`, `jniLibs/`
- **Never move** `policy.json` / `ovo.txt` / `story.txt` — the app fetches them from this repo's raw URLs at runtime

---

## 许可 / License

[GPL-3.0](LICENSE)。第三方组件与逐条许可见 [THIRD_PARTY.md](THIRD_PARTY.md)。

本项目与 Mojang、Microsoft、网易无关。请仅用于自己拥有或获授权的存档。
