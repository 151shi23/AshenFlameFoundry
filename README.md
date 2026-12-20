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

[工具箱里有什么](#工具箱里有什么) · [它能做什么](#它能做什么) · [快速开始](#快速开始) · [相关仓库](#相关仓库) · [文档](#文档) · [参与贡献](#参与贡献) · [鸣谢](#鸣谢) · [开发者](#开发者) · [English](#english)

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
| [AshenFlameFoundry-Docs](https://github.com/151shi23/AshenFlameFoundry-Docs) | **官方文档站** —— 150 页：本地功能手册、在线工具、报错排查、插件开发；线上地址 [151shi23.github.io/AshenFlameFoundry-Docs](https://151shi23.github.io/AshenFlameFoundry-Docs/) |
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

> **唯一的完整文档在[官方文档站](https://151shi23.github.io/AshenFlameFoundry-Docs/)** —— 150 页，每个功能一页：入口、步骤、产物位置与报错处理；另有插件开发全量文档。本仓库不重复维护文档副本，只保留必要门牌。

| 你要做的事 | 从这几份开始 |
|---|---|
| **查** · 每个功能怎么用、报错怎么解 | [官方文档站](https://151shi23.github.io/AshenFlameFoundry-Docs/)（开始使用 / 本地功能手册 / 在线工具 / 报错排查 / 参与贡献） |
| **用** · 装好、导出、某个方块没出来 | [5 分钟上手](https://151shi23.github.io/AshenFlameFoundry-Docs/start/quickstart.html) · [常见问题](https://151shi23.github.io/AshenFlameFoundry-Docs/start/faq.html) · [存档转模型](https://151shi23.github.io/AshenFlameFoundry-Docs/local/world/save-to-model.html) |
| **选** · 它和 Mineways（PC）/ 其他手机工具比怎么样 | 官方文档站「对比」类目 |
| **建** · 编译、改代码、搞懂内部机制 | [构建环境](https://151shi23.github.io/AshenFlameFoundry-Docs/advanced/build-env.html) · [贡献指南](https://151shi23.github.io/AshenFlameFoundry-Docs/contribute/guide.html) · [版本发布流程](https://151shi23.github.io/AshenFlameFoundry-Docs/advanced/release.html) |
| **插件** · 做插件、扩展点、通用协议 | [插件开发](https://151shi23.github.io/AshenFlameFoundry-Docs/plugin/index.html) · [通用协议联动](https://151shi23.github.io/AshenFlameFoundry-Docs/plugin/links.html) |
| **参与** · Issue / PR / 漏洞 / 挂名 | [CONTRIBUTING](CONTRIBUTING.md) · [CONTRIBUTORS](CONTRIBUTORS.md) · [SECURITY](SECURITY.md) · [鸣谢](https://151shi23.github.io/AshenFlameFoundry-Docs/contribute/credits.html) · [Discussions](https://github.com/151shi23/AshenFlameFoundry/discussions) |

---

## 本仓库包含什么

- ✅ 全部应用源码（Java / Kotlin / C++）、资源、构建脚本
- ✅ 第三方组件清单、启动闸门策略与内容数据
- ❌ **不含** APK —— 安装包走 [Releases](https://github.com/151shi23/AshenFlameFoundry/releases)
- ❌ **不含** 重复文档副本 —— 文档统一在[官方文档站](https://151shi23.github.io/AshenFlameFoundry-Docs/)维护
- ❌ **不含** 大体积二进制资源（`assets/`、`jniLibs/`）—— 见[构建环境](https://151shi23.github.io/AshenFlameFoundry-Docs/advanced/build-env.html)，需自行放入
- ❌ **不含** 任何与第三方音乐平台解密、逆向相关的组件与数据

> 根目录的 `policy.json` / `ovo.txt` / `story.txt` 是**运行时远程读取**的文件，App 直接从本仓库 raw 地址拉取，**不要移动它们**。

---

## 参与贡献

见 [CONTRIBUTING.md](CONTRIBUTING.md)。贡献者名单见 [CONTRIBUTORS.md](CONTRIBUTORS.md)。

---

## 鸣谢

**代码之外的重要贡献**

| 名字 | 角色 | 具体做了什么 |
|---|---|---|
| **AshenFlame·赤犹** | 测试 | 测出并推动修复了多个重大缺陷：导出选项点了不生效、3D 预览打不开、导出 0 方块（`MW_NO_BLOCKS_FOUND`）、玻璃等方块漏导、维度不对导致"货不对版"、单选组选上取消不了、导出选项三态等。 |
| **[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** | 策划 + 新功能建议 | 主导功能取舍与优先级，持续提出新功能方向与改进建议 —— 很多入口和工具是从他的提案开始做的。 |
| **[WINDQI](https://github.com/WINDQI2380570091)** | 界面与主题 | 浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）。社区维护的衍生版 [AshenFlameFoundry-Remix](https://github.com/WINDQI2380570091/AshenFlameFoundry-Remix) 与主仓库不共享维护线。 |

上游与依赖：Mineways（Eric Haines）、Chunker（hivemc）、three.js、Blockbench、Snowstorm、lodepng、assimp、zstd、stb、cubiomes、OpenCut、backdrop / shapes（Kyant0）、PureLandscape 风景增强引擎。逐条许可见 [THIRD_PARTY.md](THIRD_PARTY.md)。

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

- **Official documentation site**: <https://151shi23.github.io/AshenFlameFoundry-Docs/> (Chinese; 150 pages, incl. plugin development)
- **Related repos**: assets, website, cloud gate, resource plaza — see [Related repositories](#相关仓库)
- **Build**: JDK 17 · NDK 26.3.11579264 — see [Build environment](https://151shi23.github.io/AshenFlameFoundry-Docs/advanced/build-env.html)
- **Not in repo**: APKs (use [Releases](https://github.com/151shi23/AshenFlameFoundry/releases)), `assets/`, `jniLibs/`, duplicate docs (use the docs site)
- **Never move** `policy.json` / `ovo.txt` / `story.txt` — the app fetches them from this repo's raw URLs at runtime

---

## 许可 / License

[GPL-3.0](LICENSE)。第三方组件与逐条许可见 [THIRD_PARTY.md](THIRD_PARTY.md)。

本项目与 Mojang、Microsoft、网易无关。请仅用于自己拥有或获授权的存档。
