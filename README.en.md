# java-ios

[中文](README.md) | **English**

A Java-based project for iOS device communication and management, offering embeddable Java APIs and `java-idb`, an adb-like command-line tool. It implements usbmuxd, Lockdown, and related device service protocols in Java, aiming to provide an alternative to traditional libimobiledevice tools with support for iOS 17+ RSD/XPC developer services.

## Features

- Device discovery, device information, reboot, and diagnostics.
- Application installation, removal, launch, termination, and process listing.
- Screenshots, system logs, crash reports, application file access, and provisioning profile management.
- Developer disk image mounting and XCTest / WebDriverAgent Runner launch.
- iOS 17+ userspace IPv6/TCP tunnels and RSD service access.
- WebKit page discovery, JavaScript execution, Safari automation, and a local HTTP/WebSocket debugging proxy.

Availability depends on the device OS, pairing state, and service authorization. An implementation does not imply real-device validation across all OS versions and platforms.

## Project structure

| Module | Responsibility |
| --- | --- |
| [`usbmuxd`](usbmuxd) | usbmuxd communication, device connections, and transport primitives |
| [`lockdown`](lockdown) | Lockdown, device services, RSD/XPC, and protocol encoding/decoding infrastructure |
| [`ios`](ios) | High-level device APIs, tools, tunnel management, and WebInspector |
| [`java-idb`](java-idb) | picocli-based command-line tools |
| [`vproxy-stack`](vproxy-stack) | Userspace IPv6/TCP stack built from pinned vproxy sources |
| [`ios17-server`](ios17-server) | Optional system TUN/utun service for kernel compatibility mode |
| [`jna-wintun`](jna-wintun) | JNA/Kotlin bindings for Windows Wintun |

## Prerequisites

- **JDK 25** for both building and running. Set `JAVA_HOME` and check that `java -version` and `mvn -version` report the same Java version.
- **Maven**. Run the commands below from the repository root.
- A working usbmuxd / Apple device communication service and a connected, paired, unlocked iOS device that trusts the computer. macOS normally uses its system device service; Windows requires the corresponding Apple device drivers/services, and Linux requires usbmuxd and device access permissions.
- Developer services may require Developer Mode and a matching developer disk image. Application installation and execution remain subject to Apple's signing and authorization requirements.
- The first build requires access to Maven repositories and upstream source download hosts. `vproxy-stack` downloads pinned source revisions and verifies their SHA-256 checksums automatically; no manual vproxy build is needed.

**Local dependency:** The current POM uses `com.psa-software:javastruct:SNAPSHOT-1.0`, which must be installed in your local Maven repository beforehand. This repository does not include that JAR. Obtain the matching artifact from a trusted source, then run:

```bash
mvn install:install-file \
  -Dfile=/absolute/path/to/javastruct.jar \
  -DgroupId=com.psa-software \
  -DartifactId=javastruct \
  -Dversion=SNAPSHOT-1.0 \
  -Dpackaging=jar
```

Do not substitute `1.0-SNAPSHOT`: it is a different coordinate from the one declared by this project.

## Build

```bash
# Build all modules; the root POM skips test execution by default
mvn clean package

# Build only the CLI and its reactor dependencies
mvn -pl java-idb -am package -DskipTests
```

Main outputs after packaging all modules:

| File | Purpose |
| --- | --- |
| `java-idb/target/java-idb-jar-with-dependencies.jar` | Executable CLI JAR including dependencies |
| `java-idb/target/java-idb.zip` | CLI distribution |
| `ios17-server/target/ios17-server-jar-with-dependencies.jar` | Optional kernel tunnel service |
| `ios17-server/target/ios17-server.zip` | Kernel tunnel service distribution |

Run `mvn install -DskipTests` to install the Java APIs into your local Maven repository for use in other projects. The high-level API coordinate is `com.xiao.ios:ios:1.0`; entry points include `com.xiao.ios.IosDeviceManager` and `com.xiao.ios.webinspector.WebInspector`.

## Quick start

These examples use Bash/Zsh and run from the repository root. JVM options must precede `-jar`.

```bash
alias idb='java --enable-native-access=ALL-UNNAMED --add-exports=java.base/jdk.internal.misc=ALL-UNNAMED -jar java-idb/target/java-idb-jar-with-dependencies.jar'

idb --help
idb devices

UDID='replace-with-your-device-UDID'
idb deviceinfo -u "$UDID" -s
idb app -u "$UDID" --list
idb app -u "$UDID" --install /absolute/path/to/app.ipa
idb app -u "$UDID" --launch com.example.app
idb ps -u "$UDID"
idb screenshot -u "$UDID" screenshot.png
```

`--enable-native-access` is for existing JNI/JNA dependencies; `--add-exports` enables optional vproxy JDK-internal optimizations. Neither grants system network administration privileges.

Always specifying a device with `-u` is recommended to avoid operating on the wrong device. Most ordinary commands try the first device when none is specified; `webinspector` requires an explicit UDID. Use `idb --help` for the command list and `idb webinspector --help` for WebInspector-specific help.

## iOS 17+ tunnels

**Userspace mode is the default:** the Java process establishes a userspace tunnel over USB without creating system TUN/TAP interfaces, changing system routes, requiring sudo, or starting `ios17-server` beforehand.

| JVM system property | Mode |
| --- | --- |
| `-Djava-ios.tunnel.mode=userspace` | Default userspace tunnel |
| `-Djava-ios.tunnel.mode=kernel` | Use an already running `ios17-server` with the required privileges |
| `-Djava-ios.tunnel.mode=external` | Use reachable addresses provided by an existing go-ios / pymobiledevice3 tunnel service |

Userspace failures do not automatically fall back to kernel mode or invoke sudo. If kernel mode is needed, start the service with the appropriate privileges in a separate terminal, for example on macOS/Linux:

```bash
sudo java --enable-native-access=ALL-UNNAMED \
  -jar ios17-server/target/ios17-server-jar-with-dependencies.jar
```

Then explicitly select the mode in the CLI process:

```bash
java --enable-native-access=ALL-UNNAMED \
  -Djava-ios.tunnel.mode=kernel \
  -jar java-idb/target/java-idb-jar-with-dependencies.jar \
  screenshot -u "$UDID" screenshot.png
```

The documented real-device validation scope for userspace tunnels is **macOS Apple Silicon, USB, and the iOS 17.4+ RSD and screenshot paths**. iOS 17.0–17.3, Wi-Fi, Windows/Linux, and services such as full XCTest still require separate validation; this is not a blanket compatibility guarantee. See the [userspace tunnel documentation](docs/vproxy-userspace-tunnel-adaptation.md) (Chinese).

## WebInspector

Enable Web Inspector in the device's advanced Safari settings, open a web page, and keep the device unlocked. Safari automation also requires Remote Automation; an app must explicitly enable inspectability for its WKWebView.

```bash
idb webinspector -u "$UDID" pages
# Replace TARGET with a complete targetId returned by pages, such as PID:123:1
TARGET='PID:123:1'
idb webinspector -u "$UDID" eval "$TARGET" 'document.title'
idb webinspector -u "$UDID" proxy --port 9222
```

The proxy runs in the foreground. Access `http://127.0.0.1:9222/json/list` from another terminal. The default connection uses usbmuxd and needs neither sudo nor an iOS 17+ tunnel. It exposes native WebKit protocol access and **partial CDP compatibility**, not a complete Chrome, Selenium, or Playwright implementation. Compatibility with real devices and actual browser tools has not yet been validated. The proxy binds to loopback only; do not expose it to the public internet through port forwarding.

See the [WebInspector documentation](docs/webinspector.md) (Chinese) for Java APIs, automation examples, and protocol limitations.

## Tests

The root POM sets `skipTests=true` by default, so successful packaging does not mean tests ran. The following command explicitly runs WebInspector-related tests that do not require a physical iPhone:

```bash
mvn -pl java-idb -am test -DskipTests=false \
  -Dtest=WebInspectorTransportTest,WebInspectorTest,AutomationSessionTest,CdpBridgeTest,WebInspectorProxyTest,WebInspectorCommandTest \
  -Dsurefire.failIfNoSpecifiedTests=false
```

The repository also contains tests that need devices or specific environments. Check their prerequisites before running other tests; do not treat the entire suite as hardware-free unit tests. Tunnel-specific regression commands are available in the userspace tunnel documentation.

Device pairing records and development provisioning profiles contain private keys or personal device information. They are excluded from publication and covered by `.gitignore`. Tests that depend on local pairing records require your own test data; never commit real device credentials.

## Further reading

The following detailed documents are currently in Chinese:

- [WebInspector APIs, CLI, and proxy](docs/webinspector.md)
- [vproxy userspace tunnels: usage, validation scope, and design](docs/vproxy-userspace-tunnel-adaptation.md)
- [Alternative native userspace tunnel design using lwIP](docs/lwip-native-userspace-tunnel.md)
- [Java 25 migration record](docs/java21-to-java25-upgrade.md)

Some module-level READMEs and design records retain historical instructions. For the current Java version, modules, and default tunnel behavior, refer to the root POM, current code, and the latest status notes in the documents above.
