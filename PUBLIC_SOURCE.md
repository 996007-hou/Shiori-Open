# 公开源码范围

此快照供源码阅读、审查和后续开发使用。保留 Kototoro 的署名、原始许可和 Shiori 的修改说明。

- 保留源码、资源描述、Gradle 构建定义、依赖版本及许可证。省略预编译库、Gradle wrapper JAR、图片、第三方测试索引及其他非文本制品。有关省略的路径见 OMITTED_FILES.txt。归档没有原私有仓库的 Git 历史。
- 部分代码和文档引用省略的资产。直接构建完整应用及运行依赖相应样本的测试会失败。恢复可公开构建需要重新取得已核对的依赖、补齐可公开的替代素材，并处理发行依赖审查中的未确认条款。
- 此包没有漫画、小说或视频文件，也没有附加第三方依赖的源码压缩包。项目的内容政策和上游署名保留在原有文档中。
- 现有完整 Android APK 与本快照分开管理。它包含需要复核分发授权的组件，详见 docs/ANDROID_DEPENDENCY_AUDIT.md。

## 本地准备 Android C++ 运行库

从 [Android NDK](https://developer.android.com/ndk/downloads/revision_history) 解包官方 r28。在仓库根目录运行 `python scripts/prepare_ndk_libcxx.py --ndk <NDK目录> --output app/src/main/jniLibs --abi arm64-v8a`。脚本检查官方文件的 SHA-256 并避免覆盖不同的文件。这个步骤处理 C++ 运行库来源，完整 Android 构建仍需其他构建输入。

Android 图标和小组件预览在源码快照中复用已有矢量图，省略的上游图片不会作为构建输入恢复。

公开源码已改用项目内共享 EPUB 读取器。2.6.9 内部签名候选 APK 仍对应先前构建。
