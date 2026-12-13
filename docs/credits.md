# 鸣谢

本项目能走到今天，靠的是下面两位的持续投入 —— **同等重要，只是分工不同**：

| 贡献者 | 角色 | 具体贡献 |
|---|---|---|
| **AshenFlame·赤犹** | 测试 | 测出并推动修复了**多个重大 bug**：导出选项点了不生效、3D 预览打不开、导出 0 方块（`MW_NO_BLOCKS_FOUND`）、玻璃等方块漏导、维度不对导致导出"货不对版"、单选组选上了取消不了、导出选项选择器三态等。每次都给出可复现的现象与**可靠日志/导出报告**，这是问题能被定位的关键。|
| **[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** | 策划 / 移植 **+ 测试** | 主导项目的策划与移植：功能取舍与优先级、与桌面版 Mineways 行为对齐（选项语义、默认值、导出结果一致性）、安卓端交互与整体推进节奏；**同时参与测试，提供了同样可靠的日志**，与赤犹的反馈一起构成完整的复现链路。|

**两位的测试同等重要**：一人负责的问题面、另一人负责的复现细节，缺一不可 ——
这些 bug 大多在手机上才会出现，没有可靠的日志与现象描述，就无法定位，更无法验证修复。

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
| 性质 | 个人主导开发，**不属于任何团队、组织或公司** |

这个项目不是团队作品：没有公司背书、没有组织归属、没有商业实体。
代码、文档、发版、问题响应都由维护者个人承担。

## 想把名字加进来

不需要先有代码提交 —— 反馈、测试、汉化、文档、素材都算。提 PR 改 [CONTRIBUTORS.md](../CONTRIBUTORS.md) 即可。
