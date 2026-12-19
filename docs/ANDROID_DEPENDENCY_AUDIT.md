# Android 发行依赖审查

从 ARM64 Release 构建的 Android Gradle Plugin 依赖报告提取了 513 项 Maven 坐标。其中 508 项可从缓存 POM 或父 POM 取得许可证元数据，另有 3 项从固定版本的上游许可证文件补齐，nanojson 的 14 个实现文件也已核对 Apache-2.0 文件头。详见[清单](../licenses/android-release-maven-inventory.csv)。该清单不涵盖未通过 Maven 解析的本地二进制，许可证元数据也不能代替分发条款核对。

## 公开分发前需确认

- 16 项依赖标注 ML Kit 服务条款，8 项标注 Android SDK 许可条款，其中包括 Play Services 认证相关组件。当前 Android 候选同时链接 GPLv3 组件。需确认这些 SDK 的配套分发授权与 GPLv3 义务，或为公开版隔离或替换相关依赖，测试 OCR、翻译和同步的功能变化。参见 [Google ML Kit 条款](https://developers.google.com/ml-kit/terms) 和 [GNU 许可证兼容性说明](https://www.gnu.org/licenses/gpl-faq.html#AllCompatibility)。
- Google 说明 ML Kit 的输入和输出在设备上处理，但 SDK 可能联系 Google 获取更新并发送用量和性能指标。公开启用相关功能时，应按实际行为向用户披露。参见 [ML Kit 隐私说明](https://developers.google.com/ml-kit/terms#privacy)。
- EpubLib 的已解析版本缺少明确的 POM 许可证字段，固定 tag 未找到独立许可证文件。nanojson 对应源码归档已补齐。
- 本地原生二进制单独登记于[原生依赖来源](NATIVE_PROVENANCE.md)。继承的 libc++ 运行库与官方 r28 发行包不匹配，须继续确认精确来源或替换后验证兼容性。

这份资料用于审核候选版本。签名和编译成功属于技术验证，公开 APK 还需完成上述分发审查。


## 公开 Android 发行候选的变更

- 移除了 Google ML Kit 与 Play Services Auth 直接依赖，Google OCR、离线翻译及 Google Drive 授权调用显式停止使用。
- 移除了没有代码调用的 RealCUGAN-ncnn-Android 1.1 依赖，随该 AAR 打包的预置模型不再作为构建输入。
- 此候选沿用已验证的共享 EPUB 实现及官方 NDK r28 ARM64 运行库。
- 已取得 NiceHttp、OAuth2-RPC、NewPipeExtractor、Nextlib 的固定版本源代码及 Nextlib 构建脚本指定的 FFmpeg、libvpx 和 Mbed TLS 源码。见 [对应源码归档](DEPENDENCY_SOURCE_ARCHIVES.md)。

以上是发行候选的输入变更；需检查最终 APK 的实际内容、签名、运行状态及对应源码交付。


### 候选 APK 技术验证

ARM64 Release 构建成功，签名方案 v2/v3 均验证通过，证书与之前签发的 Shiori 2.6.9 一致。APK ZIP 完整性及 16 KB 对齐通过。最终依赖报告未发现 Google ML Kit、Play Services、EpubLib 或 RealCUGAN-ncnn-Android；APK 未发现这些库的原生实现或预置模型文件。按常见媒体扩展名检查也未发现漫画、电子书或视频归档。真机启动和实际使用尚未验证。
