# 贡献者名单 / Contributors

> GitHub 侧栏的 **Contributors** 只统计「有提交记录的人」。这个项目里还有大量**不写代码但决定项目走向**的贡献 ——
> 测试、策划、移植对表、翻译、素材 —— 它们不会出现在那张图里，所以单独列在这里。
> 名单与提交记录**同等有效**，排序不分先后。

## 代码之外的重要贡献

| 名字 | 角色 | 具体做了什么 |
|---|---|---|
| **AshenFlame·赤犹** | 测试 | 测出并推动修复了多个重大缺陷：导出选项点了不生效、3D 预览打不开、导出 0 方块（`MW_NO_BLOCKS_FOUND`）、玻璃等方块漏导、维度不对导致"货不对版"、单选组选上取消不了、导出选项三态等。每次都给出可复现现象与可靠日志/导出报告 —— 这是问题能被定位的前提。 |
| **[AshenFlame·ZERO寂零](https://github.com/ZEROJILING)** | 策划 + 新功能建议 | 主导功能取舍与优先级，持续提出新功能方向与改进建议 —— 很多入口和工具是从他的提案开始做的。移植与实现由开发者本人全权主导，不在此列。 |
| **[WINDQI](https://github.com/WINDQI2380570091)** | 界面与主题 | 浅色主题、Google Sans 字体、设计令牌与连续曲率圆角（PR #1）。社区维护的衍生版 [AshenFlameFoundry-Remix](https://github.com/WINDQI2380570091/AshenFlameFoundry-Remix) 与主仓库不共享维护线。 |

两人的贡献**同等重要，只是分工不同**：一个负责把问题测出来并给出可复现的日志，一个负责决定做什么、和桌面版怎么对齐 —— 缺任何一半，这些缺陷都既定位不了也验证不了修复。

## 参与过的人（按贡献类型）

想把自己加进来，直接提 PR 改这个文件 —— 见 [CONTRIBUTING.md](CONTRIBUTING.md#把自己加进名单)。

| 名字 | 贡献 | 加入方式 |
|---|---|---|
| _(待补充：反馈 / 测试 / 汉化 / 文档 / 素材)_ | | 提 PR 在此表加一行 |

## 上游与依赖

本项目的成立依赖这些开源项目（许可与逐条说明见 [THIRD_PARTY.md](THIRD_PARTY.md)）：
**Mineways**（Eric Haines）、**Chunker**（hivemc）、**three.js**、**Blockbench**、**Snowstorm**、**lodepng**、
**assimp**、**zstd**、**stb**、**cubiomes**、**OpenCut**（OpenCut-app/OpenCut）、**backdrop / shapes**（Kyant0）、
**PureLandscape** 风景增强引擎。

## 关于 GitHub 那张图

提交作者身份已经用 [`.mailmap`](.mailmap) 归并，避免同一个人被拆成两格。
如果你的提交没算进 Contributors，通常是**提交邮箱没有在 GitHub 账号里验证** ——
在 `Settings → Emails` 添加并验证即可，历史提交会自动重算。
