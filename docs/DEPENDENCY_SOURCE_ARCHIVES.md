# 第三方源码归档

以下为发行准备时获取并校验可解包的上游源码归档。实际发行时需向接收者提供相应归档及构建说明。

| 归档文件 | 上游版本或快照 | SHA-256 |
| --- | --- | --- |
| cloudstream-caf0db3.tar.gz | recloudstream-cloudstream-caf0db3 | 95b45238bcab5b68171b72a724340f95a986767f5839c882991d5e426cb7d4e9 |
| djl-0.38.0.tar.gz | deepjavalibrary-djl-47bcaef | 6a0472033c43d8fbb88767394cdc8d8a48b9933d76d2e65db794aa0110436e0a |
| glslang-4420f9b3.tar.gz | KhronosGroup-glslang-4420f9b | 6aab1b2e79ac27f75eed18a6a2113dba81443a6b4171f341f674e61f9d41f6a6 |
| jlibtorrent-2.0.12.9.tar.gz | frostwire-frostwire-jlibtorrent-e71a7ee | ba7c42e904eb3d7b9c6a3349a8fb887f71004c9a3f67274f3f713c2cdff71949 |
| ncnn-20240410.tar.gz | Tencent-ncnn-56775de | ddde62cd86e1c3ac22c76f28a40037d8a74539abeadc2c62cae1263505b6c800 |
| tsuki-1.0.5.tar.gz | UsagiApp-Tsuki-6baf1c0 | 16128080120090e112d13ef827393ed3d0ee9bda92ffcd303a48604ad3bee850 |

Cloudstream 重建见 scripts/build_cloudstream_runtime.sh；Tsuki 由 app/build.gradle 的 prepareTsukiRuntimeJar 处理。 ncnn 的 glslang 子模块源码另行归档。
归档与实际预编译制品之间的完整可重复构建仍需核验，尤其是 DJL 重打包、ncnn 及 jlibtorrent 的 native 依赖。

## Kermit Android release 依赖

正式构建使用 Maven Central 的 co.touchlab:kermit-android:2.0.8 与 co.touchlab:kermit-core-android:2.0.8（Apache-2.0）。两个 AAR 及 sources JAR 均已比对官方 Gradle 模块元数据中的 SHA-256，源码 JAR 保存在发行准备附件。


## 公开 Android 发行候选新增归档

以下源码归档对应候选使用的 GPL 组件及 Nextlib 官方 FFmpeg 构建脚本中的版本。实际二进制复现仍需进一步验证。

| 归档文件 | 上游 | SHA-256 |
| --- | --- | --- |
| NiceHttp-0.4.18.tar.gz | Blatzar/NiceHttp 0.4.18 | ee6eef081959e87be3141fd01a2023db4bc142de64a78405b41ef1f5f1fa0e33 |
| OAuth2-RPC-1.0.2.tar.gz | UsagiApp/OAuth2-RPC 1.0.2 | ca8c3e8ba526e3de56354a267aa6513dc34855212c6ff0f356dd4114915ef765 |
| NewPipeExtractor-v0.26.3.tar.gz | TeamNewPipe/NewPipeExtractor v0.26.3 | 4b8dfaf7073248eab1fd137b5f2469688984ef0c10d675e8a551b104b1ec34b3 |
| nextlib-v1.9.3-0.12.0.tar.gz | anilbeesetti/nextlib v1.9.3-0.12.0 | 0a817b794be2c706847e2f160bf6749139e053dc5b30f52fdaffdaa7348b32f1 |
| ffmpeg-6.0.tar.gz | FFmpeg 6.0 | f4ccf961403752c93961927715f524576d1f4dd02cd76d8c76aed3bbe6686656 |
| libvpx-1.13.0.tar.gz | WebM libvpx v1.13.0 | cb2a393c9c1fae7aba76b950bb0ad393ba105409fe1a147ccd61b0aaa1501066 |
| mbedtls-3.4.1.tar.gz | Mbed TLS v3.4.1 | a420fcf7103e54e775c383e3751729b8fb2dcd087f6165befd13f28315f754f5 |

- kermit-android-2.0.8-sources.jar SHA-256 `041b02483609bf23645d10c6c3de99af50f77a23e6541dcfefe0ff7d38e7c1e2`

- kermit-core-android-2.0.8-sources.jar SHA-256 `c831832fd6ffd20a5e80d97d8f7404a82efd6290c437b80ceab52e1de0bed51a`

- nanojson-e9d656d.tar.gz SHA-256 `0ed7f9f056aadf48a4615d0b5e05d6bdb4d4e1c01892965a43441dc351bc2d65`
