# AThumbNail 素材与软件许可说明

[MIT](LICENSE) 适用于项目贡献者编写的代码。第三方软件、建筑、图像、名称和商标仍按其各自的条款使用。AThumbNail 是独立的非官方创作工具，与 Mojang、Microsoft 或示例中提及的创作者没有隶属、赞助或背书关系。

## 中文点阵字体

编辑器离线使用 [GNU Unifont 16.0.04](https://unifoundry.com/pub/unifont/unifont-16.0.04/font-builds/unifont-16.0.04.hex.gz) 的原始压缩字形。字体依据 [SIL Open Font License 1.1](editor/vendor/unifont-LICENSE.txt) 分发，版权声明及许可全文随程序提供。英文字母与数字仍可使用已选资源包的字形。

## 平面参考与模板

50 个构图的名称、作者、视频地址与原图 SHA-256 见[选图表](docs/REFERENCES.md)。项目不附带这 50 张原封面。编辑器根据选图拆分人物、装备、场景、光照与前景。模板卡片和网页中的预览图由编辑器渲染。部分背景以公开缩略图为输入进行生成式去除和补画，记录见[背景说明](docs/BACKGROUNDS.md)。这些参考画面与预览图不提供单独的 CC0 或商业使用授权。请根据用途确认素材许可，或替换为自己的背景、人物和资源包。

封面参考库另含 2,814 条公开作品的索引、缩略图校验值和视频链接，发布包不附带原图。另两个可编辑构图参考 [DO005](https://www.youtube.com/watch?v=osUmHcBZMqQ) 与 [DO017](https://www.youtube.com/watch?v=aVerKM-ZFy4)。紫晶道具外观由编辑器自行绘制和建模。

其中新增 1,000 条作品的索引、作者、视频编号及来源图校验值见 [inspirations.js](editor/assets/inspirations.js)。原图及缩略图的版权归原作者，不在 MIT 许可范围内。可离线查阅作品信息和调色板。关联本机文件或主动选择联网预览后可以查看图片。构图、文字区域、颜色和推荐字效为近似分析。

## 建筑蓝图

以下来源在收录时标注 [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/)。打包的是结构蓝图，未包含原模组、数据包代码或执行指令。具体版本、文件名、输入及整理后的 SHA-256 见 [sources.json](editor/buildings/sources.json)。

- [Block Library](https://blocklibrary.net/guides/original-builds.html) · Block Library · 松木山舍、樱花庭院、苔石小桥
- [improved-pillager-outpost](https://modrinth.com/datapack/improved-pillager-outpost) · Sashiro · 前哨高塔、藤蔓遗塔
- [mysterious-structures](https://modrinth.com/datapack/mysterious-structures) · knutssongustafssonwilliam · 浮空实验室、村庄高屋
- [ethereal-structures](https://modrinth.com/datapack/ethereal-structures) · Starkye · 遗落神庙、残破瞭望台、荒原石拱门、云端石柱
- [captured-serenity](https://modrinth.com/datapack/captured-serenity) · Bro-Omg56977 · 秘境金字塔
- [cherry-blossom-grotto](https://modrinth.com/mod/cherry-blossom-grotto) · Dekunutter · 长城关楼、山中佛像、绯红鸟居
- [teleport-circles-henge-structure](https://modrinth.com/mod/teleport-circles-henge-structure) · stohun · 星环石阵

## 原版纹理与玩家皮肤

- 默认材质为 Java 版 Vanilla 26.2，可选 26.3、1.21.11。[索引](editor/vanilla-index.js)记录客户端对象 ID、纹理、方块模型和配方的文件区间及 SHA-256。首次使用时从 `piston-data.mojang.com` 请求所需区间，或从用户选择的对应版本客户端 JAR 读取。程序读取指定的 PNG 与 JSON 数据，不执行 JAR。配方书按需读取对应版本的合成配方和物品标签，并在本机缓存。仓库与 Windows 包不附带客户端、整套原版纹理或第三方材质包。
- 原版方块、装备、盔甲纹饰、生物、粒子、界面精灵和 9 个默认角色取自上述版本的游戏纹理。Minecraft 名称、标识及图像的使用请参考 [Minecraft 使用准则](https://www.minecraft.net/usage-guidelines) 与 [EULA](https://www.minecraft.net/eula)。
- [玩家皮肤记录](editor/profiles.js)保存 Java 玩家名、UUID、纹理哈希和手臂模型。启动时按哈希从 `textures.minecraft.net` 获取缺失的皮肤。它们是整理时的外观快照，可能与视频发布时和当前外观不同。相同游戏名也不能证明频道身份。
- AiroKun 的经典外观与当前外观共用同一个账号 UUID。历史造型参考 [AiroKun 的皮肤页](https://namemc.com/skin/4cf4ff239e28960f)。原版披风按需从游戏资源服务读取，自定义号码披风和导入的 PNG 仅用于出图。
- 用户自己的图片、皮肤、材质包、工程和存档保留各自的权利与使用条件。请勿将软件的 MIT 许可当作这些素材的授权。

## 本地 Java 模型包

Hoplite 是第三方服务器。T046 的[原视频简介](https://www.youtube.com/watch?v=jI2PXgY2c5I)和 [T085](https://www.youtube.com/watch?v=fN6Io4_XRVQ)、[T094](https://www.youtube.com/watch?v=TqB7WHtbNGA) 的视频标题中提到了 Hoplite。模型名称与相对角度由编辑器按画面选配，可能与作者实际所用资源不同。T046 右侧物品用 Ender Bow 近似。

软件保留模型标识和握持参数。仅当用户选择本机缓存或导入文件后，程序才会在本机解析资源包，并在当前编辑器资料中缓存该包。用户可在「本地模型」移除缓存。仓库、Windows 程序和分享的工程均不包含服务器包。使用和发布出图前，请自行核实素材的许可范围。项目与 Hoplite 无隶属关系。

光影 ZIP 和同名设置文件仅在本机读取。工程保存光影名称、支持的参数和画质档，不保存 ZIP 和着色器源码。导入三维 `.cube` 后，工程会包含调色表的数值数据。公开工程前请确认调色表的许可范围。程序与仓库不附带任何第三方光影包。

导入模组 JAR 时只在本机解析数据，支持部分 Java 和 GeckoLib 静态几何。选中的模型与所需材质会随本机工程保存。导入或另存功能不授予对外分发权。个人皮肤、模组资源和投稿作品的许可请逐项核对。

## 软件

- 本地拼音索引取自 [Unicode 17.0 Unihan](https://www.unicode.org/Public/17.0.0/ucd/Unihan.zip) 的 `kMandarin`。转换方式见 `tools/index-readings.py`，随包附上 [Unicode License v3](editor/vendor/Unicode-LICENSE.txt)。

- [fflate 0.8.2](https://github.com/101arrowz/fflate) 的浏览器组件随编辑器发布，采用 [MIT 许可](editor/vendor/fflate-LICENSE.txt)。
- Windows 版本使用 [Microsoft.Web.WebView2 1.0.4370.26](https://www.nuget.org/packages/Microsoft.Web.WebView2/1.0.4370.26) 的托管组件和 x64 加载器。SDK 的许可随可执行文件嵌入为 `WebView2-LICENSE.txt`。系统 WebView2 运行时由 Microsoft 单独提供。
- [Playwright Core](https://github.com/microsoft/playwright) 仅供开发与测试使用。发行包不包含 Node.js、Playwright 和 Chromium。

## 封面排版字体

内置字形来自 [Google Fonts](https://github.com/google/fonts/tree/main/ofl)，包括 Montserrat、Anton、Lilita One、Outfit、Russo One、Barlow Condensed Black 和 Bangers。字体文件未经改动，以 gzip 压缩后打包在 vendor/cover-fonts.js。各项目的版权声明和 SIL Open Font License 随包提供。参考编号对应原视频，仅用作字形、颜色和排版研究。

## 联网范围

首次加载、补齐缺失的玩家皮肤和切换未缓存的原版材质需要联网。通过校验的素材保存在本机缓存，之后可以离线编辑和导出。原图对照在本机没有对应文件时访问 YouTube 的缩略图服务器。按玩家名导入会将用户名或公开 UUID 发送给玩家资料及皮肤服务。检查更新由用户点击触发，并行查询 Amosgame 和 GitHub Releases。编辑不需要登录。打开创意工坊会从 GitHub Issues 读取公开作品。用户主动投稿、点赞和举报时会转到 GitHub，提交后内容公开可见。投稿不会自动附加本地工程、世界存档或模组 JAR。文件类投稿会公开选中的图像像素和相应模型参数，详见[工坊说明](docs/WORKSHOP.md)。
