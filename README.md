# Shiori

Shiori 是基于 [Kototoro](https://github.com/Kototoro-app/Kototoro) 独立维护的 Android 阅读器，支持漫画、小说、视频和本地文件管理，重点改善平板长条阅读、离线下载和收藏隐私。

**当前源码 2.7.1 · Android 8.0 及以上 · ARM64 开发构建**

2.7.1 尚未发布正式 APK。开发者可按[构建说明](PUBLIC_SOURCE.md#android-arm64-开发构建)自行编译。正式安装包发布后可在 [Releases](https://github.com/996007-hou/Shiori-Open/releases) 查看。

[使用指南](docs/USER_GUIDE.md) · [更新日志](CHANGELOG.md) · [问题反馈](https://github.com/996007-hou/Shiori-Open/issues/new/choose) · [内容与权利说明](docs/CONTENT_POLICY.md)

## 应用更新

在 **设置 → 关于 → 应用版本** 手动检查。默认每天首次进入主页时检查一次。可忽略某个版本或稍后再看。自动下载默认关闭，开启后默认仅使用 Wi-Fi。安装需要本人在 Android 系统界面确认。

更新来自本仓库的 [Releases](https://github.com/996007-hou/Shiori-Open/releases)。只会提示与当前构建渠道和设备架构匹配的新版本。尚未发布兼容安装包时，可继续使用现有版本。请勿卸载原应用来解决签名不一致的问题，以免丢失本地数据。

## 常用功能

| 想做什么 | 在哪里操作 |
| --- | --- |
| 离线阅读 | 已下载章节优先查找本地文件。普通长条模式可提前解码同一章的预览图，往回滑时也会调整方向。 |
| 调整流畅度 | 在设置搜索「帧率」。可选跟随系统、设备支持的刷新率或屏幕最高刷新率，也可打开实时 FPS 显示。 |
| 自定义预加载 | 在设置搜索「预加载」，选择 0～10 页。快滑时减少解码，停下后逐步补齐。 |
| 整理收藏 | 长按漫画，点「选择收藏分类」或「多选」。分类里的子文件夹可以进一步整理作品。 |
| 使用保险库 | 在主界面连续点三次「收藏」进入，在详情页连续点三次爱心存入。普通历史隐藏相关记录并保留阅读进度。 |
| 批量下载 | 同源任务排队，遇到限流时等待。下载页可看速度、失败页和验证提示。 |
| 续传与缺页检查 | 重试时复用通过检查的暂存页。普通漫画写入页数不足时会提示，不会把残缺章节标为完成。 |
| 排查图源 | 图源测试按列表、封面、章节、正文和搜索等步骤展示结果，区分正文可读与部分功能异常。 |
| 备份与恢复 | 支持本地备份。换机前请保留原数据，恢复后核对收藏、进度和保险库归属。 |

> **隐私提醒**　保险库提供应用内隐藏。当前版本解锁后部分普通页面可能显示私密作品，下载通知也可能显示书名或封面。备份可能含私人信息。请先阅读[保险库与备份注意事项](docs/USER_GUIDE.md#保险库与备份)。

## 首次使用

可以从本地文件开始阅读。项目不附带作品或自动导入第三方图源。使用已授权的扩展时，可在「设置 → 扩展管理」查看来源和安装状态。

## 公开 Android 版本的功能范围

公开构建保留阅读、下载、保险库及本地备份。Google OCR、Google 离线翻译、Google Drive 授权在此版本中暂不可用，相关入口可能仍显示。预置 Real-CUGAN 模型已移除，其他模型仍需用户自行选择并取得有权使用的文件。

## 上游项目与致谢

- 原项目：[Kototoro-app/Kototoro](https://github.com/Kototoro-app/Kototoro)，Apache-2.0。
- 基于上游 devel 分支的 2026-12-08 快照，原开发仓库的基线提交为 `40754b5`。
- Kototoro 最初源于 Kotatsu。保留[上游 README](docs/UPSTREAM_README.md)及[版权和修改声明](NOTICE)。
- 感谢 [Cloudstream](https://github.com/recloudstream/cloudstream)、[Tsuki](https://github.com/UsagiApp/Tsuki) 和其他依赖项目的贡献者。

Shiori 由本仓库维护者独立维护，与 Kototoro 官方项目无隶属关系。

Shiori is an independently maintained Android fork of Kototoro. We thank the Kototoro and Kotatsu contributors for their work.

## 许可证

- 上游 Apache-2.0 代码及其原有版权声明继续适用 [Apache-2.0](LICENSE)。
- Shiori 作为链接 GPL-3.0 库的整体组合程序，公开发行时采用 [GNU GPL v3](LICENSE-GPL-3.0)，并随发行提供完整对应源码及构建说明。
- 第三方组件保留各自许可证，来源和构建信息见 [NOTICE](NOTICE) 和 [发行准备清单](docs/OPEN_SOURCE_RELEASE.md)。

## 内容与反馈

Shiori 是软件工具，项目不托管、提供或分发漫画、小说、视频等第三方作品，也不运营或推荐第三方扩展仓库。初始设置不会自动导入图源，Android 默认隐藏被标为成人的来源及作品。第三方标签可能不完整。请仅访问、保存和分享你依法有权使用的内容。详细说明见 [内容与权利反馈](docs/CONTENT_POLICY.md)。反馈 Shiori 的功能或错误，请使用[本仓库 Issues](https://github.com/996007-hou/Shiori-Open/issues)。

提交问题前，请移除截图和日志中的账号、令牌、Cookie、私人书架及网站登录信息。
