# 目录结构

```
app/
  src/main/java/com/mineways/     # 界面与安卓侧逻辑
      mod/                        # 模组转换（扫描 / 解析 / 追加）
      cloud/                      # 云控：拉取、校验、解析、门面查询
      open/                       # 外部文件打开路由（分享进来时走哪条）
      plaza/                      # 资源广场
      ui/                         # Compose 界面层与设计令牌
  src/main/cpp/                   # JNI 入口 + 导出诊断
      core/                       # Mineways 核心（读档、网格生成、OBJ/MTL 写出）
      fmtconv/                    # 格式转换（Assimp + zstd + stb）
      cubiomes/                   # 种子地图
  src/main/assets/                # 离线网页资源与内置工具
  src/main/res/                   # 安卓资源
chunker-core/                     # 基岩版 → Java 版世界转换（Chunker）
tools/                            # 构建 / 审计 / 离线化脚本
docs/                             # 你正在看的这些文档
```

## 关键目录说明

| 路径 | 放什么 | 为什么不放别处 |
|---|---|---|
| `app/src/main/cpp/core/` | Mineways 上游核心，**基本不改** | 保持与桌面版行为一致，改动只在外围 |
| `app/src/main/java/com/mineways/mod/` | 模组转换三段：`ModBlockScanner` / `ModModelResolver` / `ModOutput` | 追加器独立成层，核心一行不动 |
| `app/src/main/assets/` | objviewer、blockbench、bbengine、minigame、convert | 全部离线，不走 CDN |
| `chunker-core/` | 上游 Chunker 库 | 单独模块，便于对上游同步 |
| `tools/` | 构建、校验、离线化、素材处理 | 只在开发机跑，不进 APK |

## 不入库的东西

以下目录被 `.gitignore` 排除，克隆后需要自行准备：

```
app/src/main/assets/     # 体积大 + 部分素材有再分发限制
app/src/main/jniLibs/    # 预编译 .so
app/src/main/magicloader/# smali 与桩类
config/                  # 云控快照
.cmake-cache/            # FetchContent 离线源（assimp / zstd）
```

**缺这些不影响编译**，只影响打出来的 APK 是否完整。

## 根目录那几个文件为什么在根目录

| 文件 | 原因 |
|---|---|
| `policy.json` | 启动闸门兜底策略，App 运行时从 `raw.githubusercontent.com/.../main/policy.json` 直接拉 |
| `ovo.txt` | 公告内容，同上，路径写死在 `AnnouncementCenter` |
| `story.txt` | 故事墙内容，同上，路径写死在 `StoryStore` |

**这三个不能移进 `docs/`** —— 移动会让老版本 App 的请求 404。
