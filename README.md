# java-ios

**中文** | [English](README.en.md)

基于 Java 的 iOS 设备通信与管理项目，提供可嵌入的 Java API，以及类似 adb 的 `java-idb` 命令行工具。项目以 Java 实现 usbmuxd、Lockdown 和相关设备服务协议，目标是提供传统 libimobiledevice 工具的 Java 替代方案，并支持 iOS 17+ 的 RSD/XPC 开发者服务。

## 主要功能

- 设备发现、设备信息查询、重启及诊断。
- 应用安装、卸载、启动、终止及进程查询。
- 截图、系统日志、崩溃报告、应用文件访问和描述文件管理。
- 开发镜像挂载、XCTest / WebDriverAgent Runner 启动。
- iOS 17+ 用户态 IPv6/TCP 隧道及 RSD 服务访问。
- WebKit 页面发现、JavaScript 执行、Safari 自动化和本地 HTTP/WebSocket 调试代理。

功能可用性取决于设备系统、配对状态和服务授权；包含实现不代表所有系统版本及平台均已实机验证。

## 项目结构

| 模块 | 职责 |
| --- | --- |
| [`usbmuxd`](usbmuxd) | usbmuxd 通信、设备连接与基础传输 |
| [`lockdown`](lockdown) | Lockdown、设备服务、RSD/XPC 及协议编解码基础设施 |
| [`ios`](ios) | 高层设备管理 API、工具封装、隧道管理及 WebInspector |
| [`java-idb`](java-idb) | 基于 picocli 的命令行工具 |
| [`vproxy-stack`](vproxy-stack) | 基于固定版本 vproxy 源码构建的用户态 IPv6/TCP 栈 |
| [`ios17-server`](ios17-server) | 可选的系统 TUN/utun 隧道服务，用于 kernel 兼容模式 |
| [`jna-wintun`](jna-wintun) | Windows Wintun 的 JNA/Kotlin 封装 |

## 环境准备

- **JDK 25**，构建与运行均使用该版本；设置 `JAVA_HOME`，并确认 `java -version` 与 `mvn -version` 使用的 Java 版本一致。
- **Maven**，从项目根目录执行下文命令。
- 可用的 usbmuxd / Apple 设备通信服务，以及已连接、配对、信任当前电脑并解锁的 iOS 设备。macOS 通常使用系统设备服务；Windows 需要相应的 Apple 设备驱动/服务，Linux 需要准备 usbmuxd 及设备访问权限。
- 开发者服务按需要求开启开发者模式、准备匹配的开发镜像；安装或运行应用还需满足 Apple 签名和授权要求。
- 首次构建需要访问 Maven 依赖仓库和上游源码下载站。`vproxy-stack` 会自动下载固定提交的源码并校验 SHA-256，无需手工构建 vproxy。

**本地依赖注意事项：** 当前 POM 使用 `com.psa-software:javastruct:SNAPSHOT-1.0`，这是需要预先安装到本地 Maven 仓库的构件。仓库未附带该 JAR；请先准备可信来源的对应构件，再执行：

```bash
mvn install:install-file \
  -Dfile=/absolute/path/to/javastruct.jar \
  -DgroupId=com.psa-software \
  -DartifactId=javastruct \
  -Dversion=SNAPSHOT-1.0 \
  -Dpackaging=jar
```

不要把版本写成 `1.0-SNAPSHOT`，它与项目声明的坐标不同。

## 构建

```bash
# 构建全部模块；根 POM 默认跳过测试执行
mvn clean package

# 仅构建命令行工具及其依赖模块
mvn -pl java-idb -am package -DskipTests
```

全部模块打包后的主要产物：

| 文件 | 用途 |
| --- | --- |
| `java-idb/target/java-idb-jar-with-dependencies.jar` | 包含依赖的 CLI 可执行 JAR |
| `java-idb/target/java-idb.zip` | CLI 分发包 |
| `ios17-server/target/ios17-server-jar-with-dependencies.jar` | 可选的内核隧道服务 |
| `ios17-server/target/ios17-server.zip` | 内核隧道服务分发包 |

需要将 Java API 安装到本地 Maven 仓库供其他项目使用时，执行 `mvn install -DskipTests`。高层 API 的 Maven 坐标为 `com.xiao.ios:ios:1.0`，入口包括 `com.xiao.ios.IosDeviceManager` 和 `com.xiao.ios.webinspector.WebInspector`。

## 快速开始

以下示例使用 Bash/Zsh，并在项目根目录运行。JVM 参数应放在 `-jar` 之前。

```bash
alias idb='java --enable-native-access=ALL-UNNAMED --add-exports=java.base/jdk.internal.misc=ALL-UNNAMED -jar java-idb/target/java-idb-jar-with-dependencies.jar'

idb --help
idb devices

UDID='替换为实际设备UDID'
idb deviceinfo -u "$UDID" -s
idb app -u "$UDID" --list
idb app -u "$UDID" --install /absolute/path/to/app.ipa
idb app -u "$UDID" --launch com.example.app
idb ps -u "$UDID"
idb screenshot -u "$UDID" screenshot.png
```

`--enable-native-access` 用于现有 JNI/JNA 依赖；`--add-exports` 用于 vproxy 的可选 JDK 内部优化。它们不授予系统网络管理权限。

建议始终用 `-u` 指定设备，避免多个设备连接时误操作。多数普通命令未指定设备时会尝试使用第一台设备；`webinspector` 强制要求显式指定 UDID。通过 `idb --help` 查看命令列表，WebInspector 的详细帮助可用 `idb webinspector --help` 查看。

## iOS 17+ 隧道

**默认使用 userspace 模式**：在当前 Java 进程中通过 USB 建立用户态隧道，不创建系统 TUN/TAP，不修改系统路由，不需要 sudo，也不需要预先启动 `ios17-server`。

| JVM 系统属性 | 模式 |
| --- | --- |
| `-Djava-ios.tunnel.mode=userspace` | 默认用户态隧道 |
| `-Djava-ios.tunnel.mode=kernel` | 使用已启动且具有相应权限的 `ios17-server` |
| `-Djava-ios.tunnel.mode=external` | 使用已有 go-ios / pymobiledevice3 隧道服务提供的可连接地址 |

用户态模式失败不会自动回退到内核模式，也不会自行执行 sudo。确需 kernel 模式时，在独立终端以相应权限启动服务，例如 macOS/Linux：

```bash
sudo java --enable-native-access=ALL-UNNAMED \
  -jar ios17-server/target/ios17-server-jar-with-dependencies.jar
```

然后在 CLI 进程显式选择模式：

```bash
java --enable-native-access=ALL-UNNAMED \
  -Djava-ios.tunnel.mode=kernel \
  -jar java-idb/target/java-idb-jar-with-dependencies.jar \
  screenshot -u "$UDID" screenshot.png
```

当前用户态隧道的已记录实机验证范围为 **macOS Apple Silicon、USB、iOS 17.4+ 的 RSD 与截图路径**。iOS 17.0–17.3、Wi-Fi、Windows/Linux 以及完整 XCTest 等服务仍需分别验证，不能视为完整兼容承诺。详见[用户态隧道说明](docs/vproxy-userspace-tunnel-adaptation.md)。

## WebInspector

在设备的 Safari 高级设置中开启「Web 检查器」，打开网页并保持设备解锁。Safari 自动化还需要启用「远程自动化」；App 内 WKWebView 必须由 App 开启可检查性。

```bash
idb webinspector -u "$UDID" pages
# 将 TARGET 替换为 pages 返回的完整 targetId，例如 PID:123:1
TARGET='PID:123:1'
idb webinspector -u "$UDID" eval "$TARGET" 'document.title'
idb webinspector -u "$UDID" proxy --port 9222
```

代理在前台运行，可从另一终端访问 `http://127.0.0.1:9222/json/list`。默认通过 usbmuxd 连接，无需 sudo 或 iOS 17+ 隧道。它提供原生 WebKit 协议和**部分 CDP 兼容**，不是完整的 Chrome、Selenium 或 Playwright 实现；尚未完成真实设备与真实浏览器工具的兼容验证。代理只绑定本机，不应通过端口转发暴露到公网。

Java API、自动化示例及协议边界见 [WebInspector 文档](docs/webinspector.md)。

## 测试

根 POM 默认设置 `skipTests=true`，单纯打包成功不表示测试已经执行。以下命令显式运行无需真实 iPhone 的 WebInspector 相关测试：

```bash
mvn -pl java-idb -am test -DskipTests=false \
  -Dtest=WebInspectorTransportTest,WebInspectorTest,AutomationSessionTest,CdpBridgeTest,WebInspectorProxyTest,WebInspectorCommandTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

仓库也包含需要设备或特定环境的测试；运行其他测试前请检查其前置条件，不要将全部测试视为无设备单元测试。隧道专项回归命令见用户态隧道文档。

设备配对记录和开发描述文件包含私钥或个人设备信息，不随仓库发布，已加入 `.gitignore`。依赖本地配对记录的测试需要自行准备测试数据；不要提交真实设备凭据。

## 更多文档

- [WebInspector API、CLI 与代理](docs/webinspector.md)
- [vproxy 用户态隧道：使用方式、验证范围与设计](docs/vproxy-userspace-tunnel-adaptation.md)
- [lwIP 原生用户态隧道备选方案](docs/lwip-native-userspace-tunnel.md)
- [Java 25 升级记录](docs/java21-to-java25-upgrade.md)

部分模块内的旧 README 和设计记录保留了历史说明；当前 Java 版本、模块及默认隧道行为请以根 POM、当前代码和上述文档的最新状态说明为准。
