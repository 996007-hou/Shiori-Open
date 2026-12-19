# Android 原生依赖来源核验

- **DJL tokenizer 0.38.0**：从 DJL 官方分发地址获取四个 Android ABI 的 libdjl_tokenizer.so，逐字节对比本地 tokenizer-native-0.38.0.aar 内对应动态库，全部相同。AAR 的 classes.jar 为空，重新封装脚本 scripts/rebuild_tokenizer_native_aar.py 固定四个 SHA-256 并验证后打包。对应上游源码与许可证位于发行准备附件。示例：python scripts/rebuild_tokenizer_native_aar.py --output build/tokenizer-native-0.38.0.aar。
- **ncnn 20240410 Android Vulkan**：下载官方 ncnn-20240410-android-vulkan.zip，与仓库内 416 个头文件及静态库逐字节比较，全部相同。配套版本的 ncnn 源码、固定 glslang 子模块源码、许可证均已归档。
- **jlibtorrent 2.0.12.9**：5 个本地 JAR 的 SHA-256 与继承的 jlibtorrent NOTICE 固定值一致，取得对应发布 tag 的源码和 MIT 许可证。依赖的 native 库细节仍需单独核对。
- **libc++_shared.so**：四个 ABI 的 ELF .note.android.ident 均标注 Android NDK r28 build 13004108，对应官方 SDK NDK 版本 28.0.13004108。已逐字节对照 Google 的 Windows NDK r28 官方 ZIP，四个 ABI 均不匹配。ARM64 与 Linux 发行包也不匹配；官方 Windows 与 Linux 样本互相一致。ARM64 本地和官方 ELF Build ID 不同，并且本地有 7 个官方样本没有的导出符号，因此未直接替换运行库。正式候选 APK 中的 ARM64 库 Build ID 与继承样本一致。精确二进制来源仍须确认。随源码附有 LLVM libc++ 许可证原文。
- **Real-CUGAN / Real-ESRGAN**：保留官方 MIT 原文、原作者 nihui 与 Xintao Wang 的署名，继承的 Android 适配代码在 app/src/main/cpp 中。原始提交版本尚需核实。

以上确认具体的二进制来源和已取得的源码版本。原生组件完整可重复构建和全部传递依赖许可证仍需继续校验。
