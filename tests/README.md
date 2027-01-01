# 安全与协议测试

需要 JDK 17、Android SDK 35 android.jar，以及 Gradle 解析出的 OkHttp 4.12、Okio 3.6、Kotlin stdlib 1.9.10 相关 JAR。测试不接触真实账号或数据。

在临时目录创建仅供测试的 HTTPS 证书和信任库：

```sh
keytool -genkeypair -alias fixture -keyalg RSA -keysize 2048 -validity 2 -dname "CN=localhost" -ext "SAN=IP:127.0.0.1" -storetype PKCS12 -keystore fake-https.p12 -storepass testonly123 -keypass testonly123
keytool -exportcert -alias fixture -keystore fake-https.p12 -storepass testonly123 -file fixture.cer
keytool -importcert -alias fixture -keystore fake-trust.p12 -storetype PKCS12 -storepass testonly123 -file fixture.cer -noprompt
```

以 Android 与依赖 JAR 组成 classpath 后，使用 javac --add-modules jdk.httpserver -encoding UTF-8 编译 FileCore.java、Saf.java、Dav.java、tests/FileSpaceTest.java（-d 指向临时 classes 目录）。运行 com.xz1.filespace.FileSpaceTest，参数为测试证书与信任库路径，JVM 启动参数包含 --add-modules jdk.httpserver、-Djavax.net.ssl.trustStore=测试信任库路径 和 -Djavax.net.ssl.trustStorePassword=testonly123，classpath 同时包含临时 classes 和 JAR。证书仅用于隔离的本地测试，不得在实际应用中关闭证书验证。

## Android 账号迁移测试

仅使用可重置的测试模拟器。tests/android 内的 Instrumentation 使用假账号，先安装正式签名的 1.0.0，再安装同签名的测试 APK，执行 `adb shell am instrument -w -e phase seed com.xz1.filespace.qa/com.xz1.filespace.qa.ProfileCheck` 写入旧版合成账号。覆盖安装 1.0.1 后再次运行（不带 phase），验证旧账号迁移、独立凭据、身份校验、切换、移除和真实 Keystore 持久化。测试 APK 用 Android SDK 的 aapt2、d8 和 javac 构建，仅在本地用与待测应用相同的签名，切勿在装有真实账户的数据设备上运行。它不是公开发布的应用组件或测试数据收集入口。

## 共享文件存储

用 JDK 17 编译 FileCore.java、SharedPaths.java、tests/SharedPathsTest.java 并运行 com.xz1.filespace.SharedPathsTest。它只创建自己的临时目录，不读取真实文件；若宿主不允许创建符号链接，会明确报告跳过该部分。

tests/android/direct 的独立 Android Instrumentation：在专用测试模拟器上安装正式签名 1.0.2，手动在系统开启所有文件访问后，使用同签名的本地 QA APK 执行 `adb shell am instrument -w com.xz1.filespace.qa/com.xz1.filespace.qa.DirectCheck`。测试只创建唯一命名的合成共享目录，直接使用生产 Saf/SharedDocuments 进行读写、复制移动和清除；用 app 缓存中的真实符号链接检验拒绝越界。禁止在装有个人文件的设备运行测试。QA APK 不随发行版分发。

## APK 回归测试（1.0.5）

FileSpaceTest 可追加第三个参数：本机已有的合成/测试 APK 文件路径；HTTPS fixture 将其置于 WebDAV 嵌套目录，验证文件名大小写、长度及 SHA-256、错误长度拒绝。没有第三个参数则使用自建占位字节。仅在专用 Android 模拟器安装旧版、开启所有文件访问、将测试 APK 放入 Download 下单独测试文件夹，覆盖安装 1.0.5 后从普通本地列表点击文件。首次授权后返回并确认系统安装器提示；取消时不安装。禁止对真实用户手机自动授权或安装。
