# Android 发行依赖审查

从 ARM64 Release 构建的 Android Gradle Plugin 依赖报告提取了 513 项 Maven 坐标。其中 508 项可从缓存 POM 或父 POM 取得许可证元数据，另有 3 项从固定版本的上游许可证文件补齐，nanojson 的 14 个实现文件也已核对 Apache-2.0 文件头。详见[清单](../licenses/android-release-maven-inventory.csv)。该清单不涵盖未通过 Maven 解析的本地二进制，许可证元数据也不能代替分发条款核对。

## 公开分发前需确认

- 16 项依赖标注 ML Kit 服务条款，8 项标注 Android SDK 许可条款，其中包括 Play Services 认证相关组件。当前 Android 候选同时链接 GPLv3 组件。需确认这些 SDK 的配套分发授权与 GPLv3 义务，或为公开版隔离或替换相关依赖，测试 OCR、翻译和同步的功能变化。参见 [Google ML Kit 条款](https://developers.google.com/ml-kit/terms) 和 [GNU 许可证兼容性说明](https://www.gnu.org/licenses/gpl-faq.html#AllCompatibility)。
- Google 说明 ML Kit 的输入和输出在设备上处理，但 SDK 可能联系 Google 获取更新并发送用量和性能指标。公开启用相关功能时，应按实际行为向用户披露。参见 [ML Kit 隐私说明](https://developers.google.com/ml-kit/terms#privacy)。
- EpubLib 的已解析版本缺少明确的 POM 许可证字段，固定 tag 未找到独立许可证文件。nanojson 对应源码归档已补齐。
- 本地原生二进制单独登记于[原生依赖来源](NATIVE_PROVENANCE.md)。继承的 libc++ 运行库与官方 r28 发行包不匹配，须继续确认精确来源或替换后验证兼容性。

这份资料用于审核候选版本。签名和编译成功属于技术验证，公开 APK 还需完成上述分发审查。
