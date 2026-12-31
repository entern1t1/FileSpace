# 安全与协议测试

需要 JDK 17、Android SDK 35 android.jar，以及 Gradle 解析出的 OkHttp 4.12、Okio 3.6、Kotlin stdlib 1.9.10 相关 JAR。测试不接触真实账号或数据。

在临时目录创建仅供测试的 HTTPS 证书和信任库：

```sh
keytool -genkeypair -alias fixture -keyalg RSA -keysize 2048 -validity 2 -dname "CN=localhost" -ext "SAN=IP:127.0.0.1" -storetype PKCS12 -keystore fake-https.p12 -storepass testonly123 -keypass testonly123
keytool -exportcert -alias fixture -keystore fake-https.p12 -storepass testonly123 -file fixture.cer
keytool -importcert -alias fixture -keystore fake-trust.p12 -storetype PKCS12 -storepass testonly123 -file fixture.cer -noprompt
```

以 Android 与依赖 JAR 组成 classpath 后，使用 javac --add-modules jdk.httpserver -encoding UTF-8 编译 FileCore.java、Saf.java、Dav.java、tests/FileSpaceTest.java（-d 指向临时 classes 目录）。运行 com.xz1.filespace.FileSpaceTest，参数为测试证书与信任库路径，JVM 启动参数包含 --add-modules jdk.httpserver、-Djavax.net.ssl.trustStore=测试信任库路径 和 -Djavax.net.ssl.trustStorePassword=testonly123，classpath 同时包含临时 classes 和 JAR。证书仅用于隔离的本地测试，不得在实际应用中关闭证书验证。
