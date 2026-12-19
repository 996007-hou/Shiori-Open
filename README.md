# Shiori

Shiori 是基于 [Kototoro](https://github.com/Kototoro-app/Kototoro) 的独立开源阅读器，面向漫画、小说和视频的本地阅读及管理，重点优化 Android 平板的使用体验。

Shiori is an independently maintained fork of Kototoro, focusing on reading privacy, download reliability and tablet usability. We thank the Kototoro and Kotatsu contributors for the original work.

## 上游项目与致谢

- 原项目：[Kototoro-app/Kototoro](https://github.com/Kototoro-app/Kototoro)，Apache-2.0。
- 基于上游 devel 分支的 2026-12-08 快照，原开发仓库的基线提交为 `40754b5`。
- Kototoro 最初源于 Kotatsu。保留[上游 README](docs/UPSTREAM_README.md)及[版权和修改声明](NOTICE)。
- 感谢 [Cloudstream](https://github.com/recloudstream/cloudstream)、[Tsuki](https://github.com/UsagiApp/Tsuki) 和其他依赖项目的贡献者。

Shiori 由本仓库维护者独立维护，与 Kototoro 官方项目无隶属关系。

## Shiori 的功能

- 设置页适配平板和手机，用户安装的扩展源优先显示。
- 隐私保险库隐藏收藏及普通历史中的作品，保留其阅读进度。保险库是应用内隐私功能，备份仍可能包含这些作品。
- 同源下载按队列执行，支持冷却、失败重试及手动人机验证。
- 按源自动调整下载节奏，显示传输速度和错误位置。
- 图片传输期间申请 CPU 与 Wi-Fi 锁，减少息屏时的停滞。实际后台行为仍取决于系统电源管理。

## 源码快照与构建范围

这是 Shiori 2.6.9 的源码快照（versionCode 1291）。此包保留源码、版权及依赖说明，移除了预编译库、图像、第三方测试样本和自动发布工作流。此快照无法直接构建完整 APK。不包含安装包。详见 [公开源码范围](PUBLIC_SOURCE.md) 和 [CHANGELOG](CHANGELOG.md)。

## 许可证

- 上游 Apache-2.0 代码及其原有版权声明继续适用 [Apache-2.0](LICENSE)。
- Shiori 作为链接 GPL-3.0 库的整体组合程序，公开发行时采用 [GNU GPL v3](LICENSE-GPL-3.0)，并随发行提供完整对应源码及构建说明。
- 第三方组件保留各自许可证，来源和构建信息见 [NOTICE](NOTICE) 和 [发行准备清单](docs/OPEN_SOURCE_RELEASE.md)。

## 内容与反馈

Shiori 是软件工具，项目不托管、提供或分发漫画、小说、视频等第三方作品，也不运营或推荐第三方扩展仓库。初始设置不会自动导入图源，Android 默认隐藏被标为成人的来源及作品。第三方标签可能不完整。请仅访问、保存和分享你依法有权使用的内容。详细说明见 [内容与权利反馈](docs/CONTENT_POLICY.md)。反馈 Shiori 的功能或错误，请使用本仓库 Issues。

提交问题前，请移除截图和日志中的账号、令牌、Cookie、私人书架及网站登录信息。
