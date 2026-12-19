# Shiori 公开发行准备

本项目以 Kototoro devel 的 2026-12-08 快照（本仓库 40754b5）为基线。保留 Apache-2.0 原文、上游 README 和版权声明，并以 GPL-3.0 分发包含 GPL 依赖的组合应用。

## 已确认的来源

| 组件 | 版本或标识 | 许可证及来源 |
| --- | --- | --- |
| Kototoro | 2026-12-08 上游快照 | [Apache-2.0](https://github.com/Kototoro-app/Kototoro/blob/devel/LICENSE) |
| Cloudstream JVM runtime | caf0db3dc13bd75a496d4a94152bb8f22f8fdb1e | [GPL-3.0](https://github.com/recloudstream/cloudstream/tree/caf0db3dc13bd75a496d4a94152bb8f22f8fdb1e)，重建脚本 `scripts/build_cloudstream_runtime.sh` |
| Tsuki | 1.0.5 | [对应源码与 GPL 声明](https://github.com/UsagiApp/Tsuki/tree/1.0.5)，Gradle 任务 `prepareTsukiRuntimeJar` |
| jlibtorrent | 2.0.12.9 | 见 `app/libs/jlibtorrent-2.0.12.9.NOTICE.md` |
| FuzzyWuzzy Java | 1.4.0 | 已移除：POM 标注 GPL 2，未确认兼容性。 |
| DJL | 0.38.0 | [Apache-2.0](https://github.com/deepjavalibrary/djl)，本地 AAR 为重打包制品 |
| Anime4K | 仓库内版本 | 见 `app/src/main/assets/shaders/LICENSE` |

Cloudstream 原始 JVM JAR 的本地 SHA-256 与重建脚本固定值一致：`0a281a34bc4335f024b9bf0ac55ba341d7ae99f5b8918c692c669d7d0bed600e`。尚未独立重建并比较所有二进制依赖；Tsuki 的 1.0.5 tag 已找到，其精确许可证原文与缓存制品还需归档核对。

## 依赖兼容性处理

FuzzyWuzzy 1.4.0 的 GPL 2 授权范围未能确认；1.1.10 虽有 GPL-3.0 原文，但与 1.4.0 的公共 Java ABI 不一致。Shiori 本体及当前 Cloudstream 固定 JAR 未发现直接引用，2.6.9 移除了该可选库的 Android 和 Desktop 依赖及 ProGuard 保留配置，也移除了未使用的旧 Cloudstream 预发行 JAR。依赖 FuzzyWuzzy 的个别第三方扩展需更新或提供自己的兼容库。旧二进制保存在私有归档，并存在原 Git 历史中。因此公开源码应使用无旧历史的审核后完整快照，不能直接将旧私人仓库的所有历史公开。

已经取得 Tsuki 1.0.5 与 Cloudstream 固定提交的 GPL-3.0 原文，归档了二者的对应版本源码及 ncnn、glslang、DJL 和 jlibtorrent 上游源码。见 [源码归档清单](DEPENDENCY_SOURCE_ARCHIVES.md)。

## 内容和隐私检查

已核对上游首次使用说明和不自动配置内容仓库的机制，默认过滤项目可识别的成人内容。公开 README、文档和软件提示均清楚说明第三方内容由独立提供者运营。已检查当前 89 张版本控制中的图片，撤下 27 张旧商店截图、替换两张真实封面小组件预览，保留 8 张虚构演示截图；旧 Git 历史仍含旧资产。

使用 Gitleaks 8.30.1 对所有可达历史（28 个提交）及工作树执行脱敏扫描，5 个候选为四处测试密钥/签名指纹及一处依赖 SHA-256 固定值，未发现确认属于真实账号的凭据。独立无历史源码快照再次开启两层压缩包扫描并提高单文件体积至 40 MB，仍仅报告相同五项候选。二进制来源与完整原生依赖构建过程仍需检查。

已经在仓库外生成长期正式发行 PKCS#12 签名身份，密码由当前 Windows 用户的 DPAPI 保护保存；公钥证书 SHA-256 为 45:8F:AA:3B:19:B0:E8:02:60:F3:04:D7:CD:88:03:24:C4:56:AB:DE:7D:F7:23:DD:7E:0A:2D:BE:FC:50:EC:B3。正式包 dev.shiori.app 与旧测试包 dev.shiori.app.debug 不同，需通过备份迁移。CI 正式签名需要配置 Secrets，默认创建发布草稿。

已生成 [Android 发行依赖审查](ANDROID_DEPENDENCY_AUDIT.md)。正式公开 APK 之前，须复核 ML Kit 与 Play Services 分发条款、EpubLib 固定版本许可证与继承的 C++ 运行库来源。

## 发布前检查

- [x] README 公开项目定位、上游署名、版本和功能说明。
- [x] Apache 原文与 GPL-3.0 原文保存在仓库中。
- [x] 核对 Cloudstream 固定提交、Tsuki 实际依赖坐标及源码 tag。
- [x] 上游网页部署、Nightly 发布和站点通知工作流仅允许在原仓库运行。
- [x] 本地 2.6.8 优化包已构建，17 项指定单元测试通过。
- [x] 使用 Gitleaks 检查可达 Git 历史和当前文本工作树，复核候选项；单独检查二进制资产来源。
- [ ] 为所有实际链接、随仓库或 APK 分发的依赖保存完整许可证、确切源码版本、版权和构建说明。DJL 四个 native 库、ncnn 416 个文件及 jlibtorrent 五个固定哈希已核验，见 [原生依赖来源](NATIVE_PROVENANCE.md)。继续补充其他 native 库及完整重建材料。旧预发行 JAR 与 FuzzyWuzzy 已移除，不随新版本分发。
- [x] 核对公开演示图、清理旧商店截图及小组件真实封面，改善首次使用与扩展说明。
- [x] 从独立源码快照副本构建并核验 ARM64 正式签名候选。使用本机缓存 Gradle 9.7.0 和核验后的 Maven 依赖。
- [ ] 验证真机启动和旧版备份恢复。
- [x] 生成本地正式签名并记录包名与迁移方法；正式发布前仍需安全备份签名及密码、配置 CI Secrets。
- [ ] 完成上述检查后，将确定版本的源码提交并打 tag，在 Releases 附上 APK、SHA-256、对应源码和依赖源码获取方式。

本地已检查 Git 文件名历史和常见 GitHub token、AWS key、Google API key、PEM 私钥匹配模式，未发现匹配。包含 URL 用户信息格式的上游历史文件均位于测试代码或 CI 配置中，仍需复核真实值。

本地准备阶段尚未更改远程仓库可见性，也未发布 APK。公开源码和公开二进制属于实际发布动作，应在核对完成后执行。
