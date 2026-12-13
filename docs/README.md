# 文档索引

[![Android CI](https://github.com/151shi23/AshenFlameFoundry/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/151shi23/AshenFlameFoundry/actions/workflows/android.yml)

按你想做的事找入口，不用从头读。

## 我想用

| 文档 | 讲什么 |
|---|---|
| [功能总览](features.md) | 每个模块能干什么，界面在哪，输出什么 |
| [对比表](compare.md) | AFF vs Mineways（PC）vs 其他手机工具；工具真实数量 179 项 |
| [导出选项的三态](export-options.md) | 多选 / 单选 / 不选到底怎么算，"没生效"是怎么发生的 |
| [常见问题](faq.md) | 导出 0 方块、玻璃漏导、对等性自检、报告怎么读 |

## 我想改

| 文档 | 讲什么 |
|---|---|
| [构建](build.md) | JDK / NDK / CMake 版本，命令，Windows 一键脚本，签名，以及 **CI 会跑什么、为什么只编 arm64** |
| [目录结构](layout.md) | 每个目录放什么，为什么这么分 |
| [模组转换](mod-conversion.md) | 扫描器 / 解析器 / 追加器三段流程，坐标为什么是对的 |
| [云控与云端配置](cloud.md) | 远程配置能改什么、怎么校验、失败怎么兜底 |

## 我想参与

| 文档 | 讲什么 |
|---|---|
| [CONTRIBUTING.md](../CONTRIBUTING.md) | 环境、提交规范、仓库里为什么不入库某些资源 |
| [CONTRIBUTORS.md](../CONTRIBUTORS.md) | 贡献者名单，含不写代码的贡献 |
| [SECURITY.md](../SECURITY.md) | 漏洞怎么私密上报，威胁模型 |
| [鸣谢](credits.md) | 完整鸣谢与上游依赖 |

---

## 关于这些文档

- **写的是实际行为，不是设计意图。** 每条结论都能在代码里找到对应实现；对不上的地方以代码为准，欢迎提 Issue。
- **中文是主语言**，英文只在根 README 保留摘要 —— 详细内容只维护一份，避免两份文档各自漂移。
- 文档里的路径都相对仓库根目录。
- **构建状态看徽章**：`Android CI` 绿 = `chunker-core` 编译与 `app:assembleDebug` 在干净环境里都真的过了，不是本机缓存撑出来的。
