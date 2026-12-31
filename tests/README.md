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
