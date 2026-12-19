# 鸣谢

本项目能走到今天，靠的是下面三位的持续投入 —— **同等重要，只是分工不同**：

| 贡献者 | 角色 | 具体贡献 |
|---|---|---|
| **AshenFlame·赤犹** | 测试 | 测出并推动修复了**多个重大 bug**：导出选项点了不生效、3D 预览打不开、导出 0 方块（`MW_NO_BLOCKS_FOUND`）、玻璃等方块漏导、维度不对导致导出"货不对版"、单选组选上了取消不了、导出选项选择器三态等。每次都给出可复现的现象与**可靠日志/导出报告**，这是问题能被定位的关键。|
| **[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** | 策划 **+ 新功能建议** | 主导项目的功能取舍与优先级，**持续提出新功能方向与改进建议** —— 不少工具与入口最初来自他的提案。**移植与实现由开发者本人全权主导**，不计入此项。|
| **[WINDQI](https://github.com/WINDQI2380570091)** | 界面与主题 | 浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）。社区维护的衍生版 AshenFlameFoundry-Remix 与主仓库不共享维护线。|

**两人的贡献同等重要，只是分工不同**：一个把问题测出来并给出可复现的日志，一个决定做什么、优先做哪个 ——
这些 bug 大多只在手机上出现，没有可靠的日志与现象描述就定位不了；没有功能取舍，做出来的东西也对不上真实需求。
**移植（桌面版 → 安卓）与全部实现由开发者本人全权主导。**

同时感谢上游开源项目：**Mineways**（Eric Haines）、**Chunker**（hivemc）、**three.js**、**Blockbench**、**lodepng** 等（许可见 [`THIRD_PARTY.md`](THIRD_PARTY.md)）；以及每一位提交反馈、帮忙测试的朋友。

---

---

## 上游依赖

| 项目 | 用途 | 许可 |
|---|---|---|
| **Mineways**（Eric Haines） | 读档 / 网格生成 / OBJ 写出核心 | 见上游 |
| **Chunker**（hivemc） | 基岩版 → Java 版世界转换 | GPL-3.0 |
| **three.js** | 内置 3D 预览器 | MIT |
| **Blockbench** | 内置离线建模器 | GPL-3.0 |
| **Snowstorm**（JannisX11） | 粒子编辑器 | GPL-3.0-or-later |
| **assimp** | 格式转换导入/导出 | BSD-3-Clause |
| **zstd**（facebook） | 压缩解压 | BSD-3-Clause |
| **stb**（nothings） | 图片编解码 | Public Domain / MIT |
| **lodepng** | PNG 读写 | zlib |
| **cubiomes** | 种子地图 | MIT |
| **backdrop / shapes**（Kyant0） | 液态玻璃界面 | Apache-2.0 |
| **Google Sans** | 默认拉丁字体 | OFL-1.1 |

逐条许可与使用位置见 [THIRD_PARTY.md](../THIRD_PARTY.md)。


## 关于开发者

| | |
|---|---|
| 开发者 | **151shi123（123）** |
| 抖音 | **32811719925** |
| 性质 | **151shi123 个人移植开发工具，不属于任何团队与组织** |

这个项目不是团队作品：没有公司背书、没有组织归属、没有商业实体。
代码、文档、发版、问题响应都由维护者个人承担。

## 想把名字加进来

不需要先有代码提交 —— 反馈、测试、汉化、文档、素材都算。提 PR 改 [CONTRIBUTORS.md](../CONTRIBUTORS.md) 即可。
