# 公开源码范围

此快照供源码阅读、审查和后续开发使用。保留 Kototoro 的署名、原始许可和 Shiori 的修改说明。

- 保留源码、资源描述、Gradle 构建定义、依赖版本及许可证。省略预编译库、Gradle wrapper JAR、图片、第三方测试索引及其他非文本制品。有关省略的路径见 OMITTED_FILES.txt。归档没有原私有仓库的 Git 历史。
- 部分代码和文档引用省略的资产。需要运行下文准备脚本后再构建 Android ARM64 开发包；依赖被省略测试样本的测试仍可能失败。恢复可公开构建需要重新取得已核对的依赖、补齐可公开的替代素材，并处理发行依赖审查中的未确认条款。
- 此包没有漫画、小说或视频文件，也没有附加第三方依赖的源码压缩包。项目的内容政策和上游署名保留在原有文档中。
- 现有完整 Android APK 与本快照分开管理。它包含需要复核分发授权的组件，详见 docs/ANDROID_DEPENDENCY_AUDIT.md。

## 本地准备 Android C++ 运行库

从 [Android NDK](https://developer.android.com/ndk/downloads/revision_history) 解包官方 r28。在仓库根目录运行 `python scripts/prepare_ndk_libcxx.py --ndk <NDK目录> --output app/src/main/jniLibs --abi arm64-v8a`。脚本检查官方文件的 SHA-256 并避免覆盖不同的文件。这个步骤处理 C++ 运行库来源，完整 Android 构建仍需其他构建输入。

Android 图标和小组件预览在源码快照中复用已有矢量图，省略的上游图片不会作为构建输入恢复。

公开源码已改用项目内共享 EPUB 读取器。2.6.9 内部签名候选 APK 仍对应先前构建。

## Android ARM64 开发构建

需要 JDK 17、Python 3.11 或以上、Gradle 9.7.0、Android SDK 37.1、SDK 中的 CMake 3.22.1 与可用的 Android NDK。另准备 [官方 NDK r28](https://developer.android.com/ndk/downloads/revision_history) 解包目录，供固定版本 C++ 运行库校验。请设置 ANDROID_HOME 或在本地 local.properties 写入 sdk.dir。

在全新检出的公开仓库运行：

```sh
python scripts/prepare_android_arm64.py --ndk /path/to/android-ndk-r28
gradle :app:assembleDebug -PshioriArm64Only=true
```

该脚本从固定版本的上游下载或使用已校验的本地缓存，验证 Cloudstream、jlibtorrent、ncnn、官方 libc++ 和 DJL 的 SHA-256。Cloudstream 对应的上游源码提交及本地重建方法见 [依赖源码说明](docs/DEPENDENCY_SOURCE_ARCHIVES.md)。Gradle 另会解析公开 Maven 仓库的编译依赖。

输出在 app/build/outputs/apk/debug/。该命令生成开发包。Google OCR、Google 离线翻译、Google Drive 授权及未确认授权的预置超分模型已从公开构建输入中移除，详见 [依赖审查](docs/ANDROID_DEPENDENCY_AUDIT.md)。

### 构建验证

已从独立检出的公开源码副本补齐固定版本输入，使用官方 NDK r28 的 ARM64 libc++，执行 :app:assembleDebug 并成功生成 APK。该结果使用本地缓存的 Gradle 依赖，尚未在无缓存的其他计算机复现。发行授权审查仍适用于生成的 APK。

准备脚本支持 --cache 复用已下载输入，以及 --djl-native-dir 使用官方的四个 ABI 的 libdjl_tokenizer.so（目录结构见脚本）。所有对应文件均检查固定 SHA-256。


## Android ARM64 Release 构建

使用相同依赖准备步骤，执行：

```sh
gradle :app:assembleRelease -PshioriArm64Only=true
```

ARM64 安装包在 `app/build/outputs/apk/release/app-arm64-v8a-release-unsigned.apk`。发行者使用自己的 Android 签名配置签名，官方 Shiori 的私有发行密钥不随源码提供。候选发行包已完成 R8 构建、APK v2/v3 签名、16 KB ZIP 对齐、包名与 ABI 检查，并核对依赖报告和资源中不存在上述移除组件。已安装私人版本的设备未覆盖更新，真机运行仍需验证。
