# Shiori 构建与安装

## 本地构建

需要 JDK 17 或更高版本、Android SDK 37.1、相应 NDK、CMake 3.22.1，以及 Gradle wrapper 能访问项目配置的依赖仓库。无需提交本地 SDK 路径，Android Studio 可以生成被 Git 忽略的 local.properties。

| 用途 | 命令 | 安装包位置 |
| --- | --- | --- |
| 调试 | ./gradlew :app:assembleDebug | app/build/outputs/apk/debug/ |
| 优化测试包 | ./gradlew :app:assemblePerf | app/build/outputs/apk/perf/ |
| JVM 测试 | ./gradlew :app:testDebugUnitTest | app/build/test-results/testDebugUnitTest/ |
| 真机测试 | ./gradlew :app:connectedDebugAndroidTest | app/build/reports/androidTests/ |

Windows 上将 ./gradlew 换为 gradlew.bat。首次构建可能需要下载依赖和 SDK。

## GitHub Actions

Debug Build (arm64-v8a) 可在 Actions 中手动触发，生成名为 Shiori-debug-arm64-v8a 的构建产物。公开发布前先完成 [发行准备检查](OPEN_SOURCE_RELEASE.md)。上游 Nightly、网页部署和站点通知已限制为上游仓库运行。

## 发布签名和升级

正式发行应用包名为 dev.shiori.app，测试应用包名为 dev.shiori.app.debug。
为正式发布生成并安全保存自己的发行签名密钥。CI 签名配置使用仓库 Secrets 中的 KEYSTORE_BASE64、KEYSTORE_PASSWORD、KEY_ALIAS、KEY_PASSWORD。不要把密钥、密码或配置文件上传到 Git。

首次 Android 正式包可使用 :app:assembleRelease -PshioriArm64Only=true 生成 ARM64 安装包。正式发布使用固定发行签名，发布工作流要求完整签名 Secrets 并创建草稿。临时或调试签名的 APK 仅用于开发验证。
对于此前已经安装的测试版，先备份数据，再安装正式包并验证恢复流程。
同一应用需要相同包名和签名才能覆盖安装。

## 对应源码

公开发行需要提供准确的源码版本和相应依赖源码。见 [发行准备清单](OPEN_SOURCE_RELEASE.md) 中的固定版本和构建脚本。发布 APK 时同时记录 SHA-256。
