# 使用 vproxy 的用户态 iOS 隧道适配方案

## 1. 目标与适用范围

本文列出将本项目的内核 TUN 隧道替换为 vproxy 用户态 IPv6/TCP 栈时，需要修改的模块、类和连接调用点。

目标是在普通用户权限下完成设备隧道建立、RSD 服务发现以及截图等开发者服务访问，不再要求启动具有 sudo 权限的 `ios17-server`。

另一条可选路线是通过 JNI/JNA 接入 C 实现的 lwIP，基础说明见 [lwIP 原生用户态隧道方案](lwip-native-userspace-tunnel.md)。该路线可以直接接入 IPv6 裸包，不必采用本文的 Ethernet shim，但需要维护 native bridge 和平台移植。

**状态：已实现方案 B，并完成 macOS Apple Silicon 上的 USB 实机 RSD/截图验证。** 当前分支默认使用 vproxy 用户态 IPv6/TCP 栈，不需要 sudo 或 `ios17-server`。下面的“当前实现”是实际使用说明；后续章节保留最初的设计、改造清单及未完成的服务覆盖要求，不表示所有备选抽象或业务服务均已实现、验证。

本轮实现与实机验收范围：

- macOS Apple Silicon。
- 已配对、已开启开发者模式且已准备开发镜像的 USB 设备。
- iOS 17.4+ 的 `DeviceLockdownTunnel` / CoreDeviceProxy 路径。
- RSD 服务发现及 `idb screenshot`。

iOS 17.0-17.3 的 RemotePairing 路径、Wi-Fi 隧道、其他平台以及完整 XCTest 支持，作为后续阶段单独验证。用户态栈不能取消设备配对、开发者模式或服务授权要求，也不能使系统网络接口的创建变成免权限操作。

### 1.1 当前实现与使用方式

使用 Java 25 构建；首先确认 `mvn -version` 中的 Java 版本也是 25，而不只是终端的 `java -version`：

```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/microsoft-25.jdk/Contents/Home
mvn -pl java-idb -am package -DskipTests

"$JAVA_HOME/bin/java" --enable-native-access=ALL-UNNAMED \
  --add-exports=java.base/jdk.internal.misc=ALL-UNNAMED \
  -jar java-idb/target/java-idb-jar-with-dependencies.jar \
  screenshot -u <设备UDID> /tmp/screenshot.png
```

`JAVA_HOME` 路径按实际安装调整。上述运行命令没有 sudo，不需要提前启动隧道服务器，也不会修改系统代理、系统路由或创建 TUN/TAP。原来的 `idb` alias 指向同一 fat JAR 时，重新打包后也会使用新实现。

| JVM 参数（放在 `-jar` 前） | 行为 |
| --- | --- |
| 不设置，或 `-Djava-ios.tunnel.mode=userspace` | 默认：在当前 Java 进程内通过 USB 建立 vproxy 用户态网络 |
| `-Djava-ios.tunnel.mode=kernel` | 显式兼容模式：要求已启动有权限的 `ios17-server`，继续使用原有 TUN/utun 路径 |
| `-Djava-ios.tunnel.mode=external` | 仅消费已有 go-ios / pymobiledevice3 隧道服务器提供的地址；不会启动 Java 管理的内核隧道 |

模式值非法时明确报错。用户态失败不会自动退回 kernel，不会自行运行 sudo。`external` 仍要求外部提供的设备地址可由本项目连接；它不是对外部用户态协议栈的通用适配。

`--enable-native-access` 用于项目已有的 USB/Unix socket/JNA 依赖；不是创建系统网卡的授权。`--add-exports` 用于 vproxy 的可选 JDK 内部优化，省略时上游会记录告警并走兼容实现；它也不授予网络管理权限。Netty 在 Java 25 上仍可能输出 `sun.misc.Unsafe` 弃用告警。

### 1.2 实际数据路径与修改位置

```text
RSD / HTTP/2 / DTX / 其他经过统一入口的设备服务
  <-> Stream 或 Netty NioSocketChannel
  <-> DeviceEndpoints：逻辑设备 IPv6 -> 认证的 loopback relay
  <-> UserspaceTunnel：每设备独立、双向字节流转发
  <-> TcpStream：vproxy 主动 TCP 连接
  <-> Ipv6Stack：VirtualNetwork + ProgramIface + Ethernet shim
  <-> Ipv6Packets：连续流中的完整裸 IPv6 包
  <-> DeviceLockdownTunnel / USB CoreDeviceProxy
  <-> iPhone
```

| 新增或修改位置 | 已实现的职责 |
| --- | --- |
| `vproxy-stack` 模块 | 固定上游源码构建、`Ipv6Stack`、`TcpStream`、`Ipv6Packets`，不使用系统 TUN |
| `UserspaceTunnel` | IPv6 包泵、每设备 relay、活动连接管理、传输 EOF/失败与关闭传播 |
| `usbmuxd/DeviceEndpoints`、`Stream` | 注册逻辑 IPv6、本地认证连接、关闭地址拒绝重连；保持 usbmuxd 不依赖 ios/vproxy |
| `RemoteXPCConnection`、`Http2ConnectionFrameHandler` | 先完成 relay 认证与虚拟 TCP 建连，再注册已连接的 NIO Channel；通过实际 `channelActive` 的 Channel 启动 HTTP/2，避免初始化竞态 |
| `RemoteServiceDiscoveryService` | 保留逻辑设备地址；连接失败保留实际原因，不再吞掉异常后误报 peerInfo 超时 |
| `CoreDeviceTunnelService`、`DeviceLockdownTunnel`、`RemoteTCPConnection` | 将协商出的客户端/服务端 IPv6 和 MTU 交给用户态栈；USB/TLS 控制响应按完整 CDTunnel frame 读取 |
| `RsdDevice`、`RemoteTunnel`、`Entrance`、`XPCHelper` | 等待真实隧道就绪、初始化失败清理、关闭时注销和清理；用户态不探测 privileged server、不发送 STOP/CONT |
| `DeviceDebug`、`Openstdiosocket`、`LockdownServiceConnection` | 原先直接连接设备 IPv6 的入口改用 `DeviceEndpoints` |

RSDClient 的两个工厂及其下游 Instruments/TestManager 等服务通过 `Stream` 自动使用上述入口，不需要重写 plist 或 DTX。**入口适配不等于每项业务已经通过实机验收。** 外部 LLDB、完整 XCTest、长时间日志等仍需分别验证。

服务实现已迁入 `lockdown` 模块，包名为 `com.xiao.ios.lockdown.lockdownService`；必要的 RSD/XPC、归档及工具基础设施也随之下沉。`ios` 依赖 `lockdown`，保留设备发现、隧道管理及 vproxy 接入。下层通过 `DeviceTunnel` 生命周期接口、`RsdDeviceRegistry` 和 `ConnectorHttpClients` 共享设备清理及 HTTP 配置，不反向依赖 `ios`。外部使用者需要更新原 `com.xiao.ios.lockdownservice` 的 import 并重新编译。

没有全局替换 Socket、ProxySelector 或 FDProvider。每设备有独立网络、event loop 和临时 loopback relay。relay 使用 32 字节随机会话令牌和目标服务端口认证；完成虚拟 TCP 建连后才返回确认，最多允许 256 条活动连接。包发送队列限制为 256 包；溢出明确使隧道失败，不静默丢包。正常服务空闲超时不受 5 秒建连期限影响；截图仍保留原来的 30 秒业务读取超时。

内部 Ethernet shim 只处理本实现构造的无 VLAN、无 FCS 帧，校验 EtherType 后移除 14 字节头；MTU 仍按 IP 层计算。使用静态虚拟 MAC/邻居映射，不向系统创建 TAP，不添加 utun 的 4 字节地址族头，也不把 ARP 帧发送给 iPhone。一般 Ethernet/VLAN 格式的差异仍见第 7 节。

目前连接入口以规范化后的设备 IPv6 为键。不同地址的多设备独立运行；**两台活动设备若协商出相同 IPv6，明确拒绝第二个注册，而不是猜测或串线**。关闭的地址在当前进程内保留拒绝访问标记，避免误用旧系统路由；同地址新会话可以重新注册。任意第三方程序的 `new Socket(fdxx, port)` 不会自动进入这个协议栈。

### 1.3 固定源码依赖与必要补丁

上游稳定标签 `1.0.0-BETA-12` 的虚拟 Socket 主动连接尚未实现，因此采用已核对的 dev 提交，而不是只添加一条已发布的 Netty adaptor 依赖：

| 源码 | 固定提交 |
| --- | --- |
| vproxy | `8da98817d8e4f0ca5be08a4193e35abb8cfabe7c` |
| msquic-java API | `863726b10a1d016e9a484cab47c51958f31cdae9` |
| vpxdp Java API | `1cac450e624ac2e1776bfcfb4e8eb61c62ce9d4f` |

`vproxy-stack/pom.xml` 自动下载源码、校验 SHA-256、生成 Java/Kotlin 编译输入并打包 MIT 许可。没有新增需要手工安装到 `.m2` 的 vproxy core JAR，也没有提交二进制依赖。首次构建需要访问源码下载站与 Maven 依赖仓库；项目原有依赖的准备要求保持不变。

msquic/XDP/PNI 的 Java API 是上游编译依赖；本实现使用 JDK ChannelFDs，不构建或加载 `libvfd`、msquic、XDP 原生网络库，不使用 lwIP。也没有引入上游 Netty adaptor，继续使用项目自己的 Netty 版本。

固定版本的 TCP 栈存在端到端测试发现的边界问题。本模块在生成源码时应用以下补丁，不修改缓存的上游源码：

- 空闲 timeout 为 0 时保持无限等待，同时保留主动连接期限。
- FIN_WAIT_1/2 接收并确认对端响应数据；EOF 在缓冲区读完后仍可见。
- 修正 CLOSE_WAIT 后本地半关闭的 LAST_ACK 状态，以及 FIN 收尾/重传，避免提前 RST。
- 双向关闭时保留未消费的虚拟 TCP 输入缓冲，避免最终响应被清理。
- 正常销毁 Switch 先停止协议栈，再关闭 UDP socket；仅意外 selector 移除记录错误，不将正常退出误报为故障。

源码复制显式覆盖生成文件，防止增量构建重复叠加补丁；替换未命中时构建失败。升级上游提交时必须重新校验这些补丁和对应测试，不能仅修改版本号。

### 1.4 验证结果与边界

已在普通 macOS 用户（非 root）下，指定已配对解锁的 iPhone，通过上述默认用户态路径完成 RSD 服务发现、Instruments/DTX 握手及截图，得到 **1320 × 2868 的有效 PNG**。诊断日志确认 `Userspace IPv6 tunnel ready ... no TUN or system route`，设备服务连接经过认证 relay/vproxy，而非直接连接系统 IPv6 地址。共享机器上的其他网络接口和已有服务器没有被停止或修改。

选定的 **31 项自动化测试**覆盖真实双 vproxy 栈之间的 IPv6/TCP 包交换、300,000 字节双向数据与背压、半关闭和最终 EOF、重复连接、SocketChannel/Netty HTTP/2 初始化、超过建连期限的空闲连接、外层 EOF 传播、关闭拒绝访问和重启、多设备隔离，以及控制响应的短读/无符号长度/连续数据边界。另运行原有代理、DTX EOF、截图超时和 kernel 包处理回归。

复现选定测试并打包所有模块：

```bash
mvn clean package -DskipTests=false \
  -Dtest=Ipv6PacketsTest,UserspaceTunnelTest,CDTunnelPacketTest,StreamProxyTest,DTXMessageStreamEOFTest,IdevicescreenshotXPCTimeoutTest,ScreenshotCommandTest,MacTunDeviceTest,TunDeviceServerSocketTest \
  -Dsurefire.failIfNoSpecifiedTests=false -Dvproxy.Debug=off
```

这里不是整个仓库的硬件测试全通过声明，也不是 iOS 17.0-17.3、Wi-Fi、Windows/Linux 或所有开发者服务已经支持的声明。外层 TLS-PSK 路径已接入同一个 backend，但尚未完成对应实机验收。需要系统可路由的设备 IPv6 或未适配的外部工具时，继续显式使用 kernel 模式。

## 2. 原内核架构与替换边界

### 2.1 原 USB 内核隧道（kernel 兼容模式）

控制与初始化流程：

```text
ScreenshotCommand
  -> XPCHelper.prepareXPC()
  -> Entrance.addLockdownDevice()
  -> RemoteTunnel.runLockdownTunnel()
  -> CoreDeviceTunnelService.startLockdownTunnel()
  -> DeviceLockdownTunnel
  -> 读取设备分配的客户端 IPv6、服务端 IPv6、RSD 端口、MTU
  -> TunTapManager
  -> 127.0.0.1:58784
  -> ios17-server 创建并配置 utun
```

建立后的数据路径：

```text
RSD / DTX 等应用协议
  <-> Java Socket / Netty NioSocketChannel
  <-> 系统 IPv6/TCP 栈
  <-> utun
  <-> ios17-server
  <-> TunTapManager 的本地转发连接
  <-> DeviceLockdownTunnel / usbmuxd
  <-> iPhone
```

`DeviceLockdownTunnel` 已提供隧道流的 `InputStream` / `OutputStream`。因此可以保留设备连接和参数协商，替换其后面的 `TunTapManager + ios17-server + utun`，不需要重新实现 usbmuxd、lockdown 或 DTX。

### 2.2 用户态数据路径

```text
RSD / DTX 等应用协议
  <-> 按设备选择的连接适配器
  <-> vproxy 用户态 IPv6/TCP 栈
  <-> IPv6 裸包与 Ethernet 帧适配器
  <-> DeviceLockdownTunnel / usbmuxd
  <-> iPhone
```

设备分配的 `fdxx::1` 地址只存在于该用户态网络中，不会出现在系统路由表里。

因此，**仅替换 TUN 的创建代码不够**。继续执行 `new Socket(deviceIpv6, port)` 或 `NioSocketChannel.connect(deviceIpv6, port)`，仍会请求系统协议栈建立连接，而不会自动进入 vproxy。

## 3. vproxy 已确认的能力与限制

本次源码核对基于上游提交：

`8da98817d8e4f0ca5be08a4193e35abb8cfabe7c`

| 上游组件 | 已确认的能力 | 对本项目的意义 |
| --- | --- | --- |
| `VirtualNetwork` | 配置 IPv4/IPv6 虚拟网络，按远端地址类型选择本地 TCP 地址 | 设置设备分配的客户端 IPv6，而不是在 macOS 上执行 ifconfig |
| `VSwitchFDs` / `VSwitchSocketFD` | 提供用户态 SocketFD，支持主动连接、读写及 TCP 状态处理 | 由它向设备服务发起 TCP 连接，不使用系统的设备 IPv6 Socket |
| `ProgramIface` | `injectPacket(EthernetPacket)` 注入帧，`poll()` 取出发送帧 | 可通过程序内存接入隧道，无需打开系统 TUN/TAP |
| `ConnectableConnection` | 通过 `ConnectionOpts` 的 FDs 创建连接，也提供包装 SocketFD 的入口 | 可以显式指定某个设备的用户态连接提供者 |
| `VProxyConnectionChannel` | 接收 `ConnectableConnection` 并暴露 Netty Channel | 后续可让现有 HTTP/2/XPC pipeline 直接运行在用户态连接上 |
| `VProxyEventLoopGroup` | 可包装 vproxy 的 EventLoopGroup | 直接 Netty 集成需要适配 event loop，而不只是替换 Channel 类名 |

需要提前处理的限制：

- **L2/L3 不一致：** `ProgramIface` 使用 Ethernet 帧，设备隧道使用 IPv6 裸包，不能直接把隧道字节传给 `injectPacket()`。
- **依赖发布：** 协议栈位于 `core`。该提交的默认对外发布列表不包含 `core`；设置 `MavenLocalInstall` 时才将它加入发布列表。不能认为 README 中的 `vproxy-adaptor-netty` 依赖已经包含完整协议栈。
- **Java 基线：** 该提交的 Java 源码目标是 Java 22；当前项目已统一升级至 Java 25，本实现按 Java 25 构建和运行，不承诺旧 JDK 兼容。
- **依赖版本：** 本项目通过根 POM 统一使用 Netty `4.1.141.Final`；该提交的 Netty adaptor 声明 `4.1.89.Final`。必须锁定依赖树并验证兼容性，不能将两个版本混入 fat JAR。
- **事件模型：** `VSwitchFDs.openSelector()` 明确不支持调用，不能将它当作系统 FDProvider 的全局替代品。要按设备把虚拟连接接入正确的 selector/event loop。
- **发布许可：** 上游使用 MIT License；源码集成或重新打包时保留相应版权与许可声明。

## 4. 两种应用连接适配方式

### 4.1 方案 A：直接使用用户态连接

```text
DTX -> Stream 的通用传输适配器 -> vproxy 虚拟 TCP 连接
RSD -> Netty vproxy adaptor -> vproxy 虚拟 TCP 连接
```

优点是没有本地中转 TCP 连接，可以在同一 Java 进程内完成全部数据路径。

需要改造 `Stream` 对 `java.net.Socket` 的硬依赖，并为 RSD 的 Netty Channel、EventLoop 和连接状态处理提供适配。上游存在相关入口，但与本项目的 HTTP/2 pipeline、超时、半关闭及指定设备网络的组合仍需要 PoC，不能假设替换一个类名即可工作。

### 4.2 方案 B：进程内用户态栈 + 本地 TCP relay

```text
现有 Java Socket / Netty
  <-> 127.0.0.1 的临时非特权端口
  <-> 同一 Java 进程内的 relay
  <-> vproxy 虚拟 TCP 连接
  <-> 设备隧道
```

这里的 relay 不是 Go helper，也不是具有 sudo 权限的 `ios17-server`。它在本项目 Java 进程中运行，只把应用字节流转交给 vproxy。

由连接适配器为指定设备和服务分配本地端点。RSD/DTX 的底层连接使用本地端点，但设备元数据仍保存真实设备 IPv6 和服务端口。

优点是可以保留大部分现有 `Socket`、`Stream` 和 Netty pipeline；代价是额外复制、转发资源和本地访问控制。

**当前已选择并实现方案 B。** 方案 A 保留为后续优化方向，不是当前实现的运行前提。

relay 必须只绑定 loopback，使用非特权端口，并限制连接的设备及目标服务。loopback 本身不是身份认证；需要一次性令牌、已认证控制通道或其他明确的接入限制，避免把设备服务无条件暴露给其他本地进程。

## 5. 原设计建议的抽象（与当前具体类名区分）

以下保留原设计中的候选抽象，不是当前可直接调用的 API；实际类和实现边界以第 1 节为准。

| 拟新增组件 | 职责 |
| --- | --- |
| `TunnelBackend` | 定义内核模式与用户态模式共有的启动、连接及关闭能力 |
| `KernelTunnelBackend` | 包装当前 `TunTapManager` 与 ios17-server 路径，保留兼容模式 |
| `VproxyTunnelBackend` | 为设备建立独立的虚拟网络、连接入口和数据包泵 |
| `TunnelSession` | 持有设备 ID、模式、客户端/服务端 IPv6、RSD 端口、MTU、backend 和活动连接 |
| `TunnelDialer` | 在指定 session 中连接一个逻辑设备地址与服务端口，不靠全局 IPv6 地址猜测设备 |
| `Ipv6TunnelPacketReader` | 从隧道字节流中恢复完整 IPv6 数据包，处理短读、包边界和 EOF |
| `VproxyPacketBridge` | 在 IPv6 裸包与虚拟 Ethernet 帧之间转换，管理虚拟 MAC/邻居映射 |
| `LocalServiceRelay` | 仅方案 B：将本地应用连接转发到用户态 TCP 连接 |
| `DeviceConnection` | 仅方案 A 的通用传输接口：输入/输出、读超时、关闭及必要的半关闭能力 |

抽象应放在 `ios` 的隧道层；只有通用流接口确实需要被 `Stream` 使用时，才下沉到 `usbmuxd`。

**不要让 `usbmuxd` 反向依赖 `ios` 或直接依赖 vproxy 的设备网络实现。**

每个 session 应显式管理自己的网络上下文。不要全局替换 Socket 工厂、ProxySelector 或 FDProvider，否则可能连宿主机 HTTP 请求和 usbmuxd 连接都被错误送进设备网络。

## 6. 必须修改的隧道与生命周期部分

下列源码链接相对于本文所在的 `docs` 目录。

| 文件 | 原内核行为 | 设计要求（实际进度见第 1 节） |
| --- | --- | --- |
| [CoreDeviceTunnelService.java](../ios/src/main/java/com/xiao/ios/services/CoreDeviceTunnelService.java) | 协商出地址、端口、MTU 后，调用 `startLockdownTunDeviceTunnel()` / `startTCPTunDeviceTunnel()` | 将协商结果交给选定 backend；用户态模式不得进入创建系统网卡的代码 |
| [DeviceLockdownTunnel.java](../ios/src/main/java/com/xiao/ios/tools/DeviceLockdownTunnel.java) | `startTunnel()` 创建 `TunTapManager`，`stopTunnel()` 关闭它 | 保留设备服务连接和参数交换，将数据流连接到 backend；建立 session 对传输的明确所有权 |
| [RemoteTCPConnection.java](../ios/src/main/java/com/xiao/ios/remote/RemoteTCPConnection.java) | TLS-PSK 外层隧道完成后也创建 `TunTapManager` | 后续支持该路径时复用同一 backend；外层 TLS 连接与内层设备 TCP 连接必须区分 |
| [TunTapInterface.java](../ios/src/main/java/com/xiao/ios/remote/TunTapInterface.java) | 暴露隧道输入/输出流 | 可以复用或重新命名，但需说明它是字节流，不保证一次 read 对应一个 IP 包 |
| [TunTapManager.java](../ios/src/main/java/com/xiao/ios/remote/TunTapManager.java) | 连接 58784，发送 Create/Destroy，双向 transferTo | 仅保留在 kernel backend；用户态 backend 不发送这些本地控制消息、不连接该端口 |
| [RemoteTunnel.java](../ios/src/main/java/com/xiao/ios/remote/RemoteTunnel.java) | 后台建立隧道，写入地址、端口和整数 status | 发布完整 session 和就绪/失败结果；只有数据平面准备完成后才标记可用 |
| [RsdDevice.java](../lockdown/src/main/java/com/xiao/ios/remote/RsdDevice.java) | 保存隧道地址，`connectTrustedRsd()` 按地址创建 RSD 服务 | 增加 mode/session/dialer；地址不再隐含“系统可路由”；关闭设备时关闭其整个 session |
| [Entrance.java](../ios/src/main/java/com/xiao/ios/remote/Entrance.java) | 静态设备 map，后台启动隧道，某些路径向 58784 发送 STOP/CONT | 管理 session 的并发与失败清理；USB 用户态路径不得触发 privileged server 或暂停 remoted |

生命周期需要保证：

1. 先建立外层设备传输并完成参数协商，再配置 vproxy 网络和 packet bridge。
2. 数据包泵可用后才执行 RSD 服务发现；RSD 成功后再向业务层发布可用设备。
3. 新连接必须携带设备/session 上下文；同时存在多个设备时不能路由到别的设备网络。
4. 外层 USB/隧道 EOF 或 packet pump 失败时，立即使全部相关服务连接失败或 EOF，解除阻塞读取。
5. 关闭顺序应停止接收新连接，结束活动 relay/虚拟 TCP 连接，再停止 packet pump、外层传输和自有 event loop；重复关闭应安全。
6. 不在 vproxy event loop 内阻塞等待连接、读流或调用阻塞式 `ProgramIface.poll()`；也不关闭其他 session 仍在使用的共享 event loop。

本次此前遇到的“隧道转发停止，但截图仍阻塞”的问题，在用户态模式下同样需要主动传播。仅对 localhost Socket 开启 keepalive，并不能检测 iPhone 是否已经断开。

## 7. IPv6 数据包适配要求

这是 vproxy 接入本项目最关键的新代码。

### 7.1 从隧道恢复包边界

现有设备隧道传输的是连续字节流。TCP/USB 分段与 IP 包边界没有一一对应关系，不能直接把 `transferTo()` 的每个缓冲区当作一个 IP 包。

对于普通 IPv6 包：

- 完整读取 40 字节固定头；处理干净 EOF 与截断头的区别。
- 将 IPv6 payload length 按无符号 16 位解析。
- 完整读取该长度的 payload，保留同一流中的下一个包。
- 支持头/体拆分到多次读取、多个 IP 包合并在一次读取中。
- 对非法版本、截断、异常长度和不支持的格式报告明确异常。
- IPv6 扩展头属于 payload，不能假设 TCP 头总是位于固定偏移。
- 若不支持 IPv6 jumbogram，必须明确识别并拒绝，不能静默截断或导致流错位。

目前 [TunDeviceServerSocket.java](../ios17-server/src/main/java/com/xiao/ios17/server/TunDeviceServerSocket.java) 的 `readIPv6Packet()` 已修复普通 IPv6 短读和无符号长度问题，可作为实现参考。

但该 helper 位于 server 模块，不能为了复用它让 `ios` 依赖 `ios17-server`。应在隧道公共层提取 codec，或在适配层实现等价行为并迁移对应测试；这不代表现有 helper 已支持所有 IPv6 格式。

### 7.2 IPv6 与 Ethernet 之间转换

#### 7.2.1 IPv6 裸包与 Ethernet 帧的区别

**IPv6 裸包是网络层数据包；Ethernet 帧是链路层封装，可以在其 payload 中承载这个 IPv6 包。** 两者不是互斥的协议，也不是将 IPv6 改写成另一种网络协议。

本文的 Ethernet 指 Ethernet II 封装；“裸包”指已经去除外层传输及链路封装的 IPv6 包，不代表没有 IPv6 头。

| 对比项 | IPv6 裸包 | 承载 IPv6 的 Ethernet 帧 |
| --- | --- | --- |
| 所在层级 | L3，网络层 | L2，链路层；其 payload 中包含 L3 包 |
| 起始内容 | IPv6 头，首字节的高 4 位是版本号 6 | 目的 MAC、源 MAC、EtherType；不能从帧首字节判断 IPv6 版本 |
| 地址 | IPv6 头中的源/目的地址，各 16 字节 | 外层源/目的 MAC，各 6 字节；内部 IPv6 地址仍然保留 |
| 基本头长度 | 固定头 40 字节；扩展头在其后 | 未打 VLAN 标签时为 14 字节：目的 MAC 6 + 源 MAC 6 + EtherType 2 |
| 上层协议标识 | Next Header 标识后续扩展头或 TCP、UDP、ICMPv6 等协议 | EtherType 标识 payload 类型；IPv6 为 `0x86DD`，IPv4 为 `0x0800`，ARP 为 `0x0806` |
| TCP 端口与应用数据 | 位于 IPv6 后续的 TCP 头及 payload 中，不在 IPv6 固定头内 | 仍在内部 IPv6/TCP 包中，Ethernet 头不保存 TCP 端口 |
| 长度字段 | 普通 IPv6 的 Payload Length 不包含 40 字节固定头，但包含扩展头和传输层数据 | Ethernet II 的该字段是 EtherType，不是 payload 长度；IPv6 长度仍由内部头确定 |
| 校验 | IPv6 固定头没有头部校验和；TCP/UDP 等有自己的校验规则 | 真实 Ethernet 链路还使用 4 字节 FCS；程序接口中的帧通常不包含它，应以接口契约为准 |
| 邻居与链路控制 | 没有 Ethernet 头，但可以承载 ICMPv6/NDP 消息 | 可以承载 IPv6/NDP，也可承载 ARP 等非 IPv6 流量；不能将所有 Ethernet 帧都当作 IPv6 |
| 典型接口语义 | TUN、IP 层隧道 | TAP、Ethernet 虚拟接口；vproxy 的 `ProgramIface` 使用这一层的包对象 |
| 本项目中的位置 | `DeviceLockdownTunnel` 参数协商之后的 IP 数据流 | 用户态适配器构造给 vproxy 的虚拟 Ethernet 帧，不是在 USB 上新增真实 Ethernet 网卡 |

未打 VLAN 标签时，封装关系为：

```text
IPv6 裸包：
+------------------+---------------------------+
| IPv6 固定头 40 B | 扩展头 / TCP、UDP / 数据   |
+------------------+---------------------------+

程序内 Ethernet II 帧（此处不含 FCS）：
+------------+------------+------------------+----------------------+
| 目的 MAC 6 | 源 MAC 6   | EtherType 2      | 完整 IPv6 裸包       |
|            |            | 0x86DD           | 40 B 固定头 + payload|
+------------+------------+------------------+----------------------+
```

因此，在未打标签且无其他链路封装时，IPv6 起始偏移为 14；有一个 VLAN 标签时通常为 18，多个标签还会继续增加。适配器应解析封装，而不是假定任何输入都可以直接去掉前 14 字节。

还需区分真实线上帧与程序内包对象：

- 真实 Ethernet 有最小帧长度和 padding，可能在 IPv6 包之后补齐字节；padding 不属于 IPv6 payload，输出到设备隧道时不能保留为 IP 数据。
- FCS 用于链路校验，不属于 IPv6 包。本方案通过 `EthernetPacket` 传递虚拟帧，不应自行附加前导码、SFD 或 FCS，除非目标接口明确要求。
- 常见 Ethernet MTU 1500 指可承载的 L3 数据大小，不包含 Ethernet 头或 FCS。本项目应使用设备协商的 IP MTU，而不是机械地改成 1500，或从协商 MTU 中再减去 14。

#### 7.2.2 转换示例与对本项目的影响

假设没有 IPv6 扩展头和 TCP options，一个应用消息有 100 字节：

| 部分 | 长度 |
| --- | --- |
| IPv6 固定头 | 40 字节 |
| TCP 头 | 20 字节 |
| 应用数据 | 100 字节 |
| 完整 IPv6 裸包 | 160 字节 |
| 未打标签、无 FCS 的 Ethernet 封装 | 14 + 160 = 174 字节 |

内部 IPv6 的 Payload Length 应为 **120**，不是 160 或 174。加入外层 Ethernet 头不改变 IPv6/TCP 内容；在不改动内部包的前提下，也不需要重新计算 TCP 校验和。

可以为点到点隧道设置两个人工 MAC，例如本地 `02:00:00:00:00:02`、设备 `02:00:00:00:00:01`。它们只服务于 vproxy 的虚拟链路，不是从 iPhone 或 Mac 物理网卡读取的真实地址：

- 设备入站包：源 MAC 为设备虚拟 MAC，目的 MAC 为本地虚拟 MAC；内部 IPv6 源/目的地址保持原样。
- 发往设备的包：源 MAC 为本地虚拟 MAC，目的 MAC 为设备虚拟 MAC；剥离虚拟 Ethernet 封装后，将完整 IPv6 包写入隧道。

所以本项目的适配职责是**增加或移除虚拟链路封装，并配置相应的路由和邻居映射**，而不是重写 TCP/IP 协议或更改设备分配的 IPv6 地址。

这里也不需要创建真实 TAP 接口。需要 sudo 的是配置系统网络资源，不是“字节中存在 Ethernet 头”；在进程内构造、解析和转发这些包本身不要求网络管理权限。

#### 7.2.3 转换流程与实现约束

输入方向：

```text
设备 IPv6 裸包
  -> 构造虚拟 Ethernet 帧，EtherType 为 IPv6
  -> 目的 MAC 为本地虚拟节点、源 MAC 为设备虚拟节点
  -> ProgramIface.injectPacket()
```

输出方向：

```text
ProgramIface.poll() 取得发送帧
  -> 解析 Ethernet 封装并提取 IPv6 包
  -> 写入 DeviceLockdownTunnel 的输出流
```

需要设置设备分配的客户端 IPv6、本地虚拟 MAC、设备虚拟 MAC、虚拟路由及邻居映射。设备隧道不是 Ethernet 网络，不能假设 iPhone 会提供真实 MAC 或响应这个虚拟 LAN 的邻居发现。

优先验证点到点地址的静态映射；未经验证，不应将所有 ARP/NDP 帧原样送入 USB 隧道。首阶段明确不使用 VLAN，转换仍应通过包类型解析，不靠无条件丢弃前 14 字节。

不要加 macOS utun 的 4 字节地址族头，也不要把本地 Create/Destroy JSON 混入该数据流。MTU 是设备协商出的 IP 层 MTU，虚拟 Ethernet 封装不能错误地占用这部分预算。

`ProgramIface` 当前使用内部队列，适配器还需验证并限制队列增长、正确调度取包和处理背压。不能把 `poll()` 返回空值当作隧道已经 EOF。

## 8. 必须适配的 RSD、流和连接入口

| 文件 | 方案 B：本地 relay PoC | 方案 A：直接用户态连接 |
| --- | --- | --- |
| [RemoteServiceDiscoveryService.java](../lockdown/src/main/java/com/xiao/ios/services/RemoteServiceDiscoveryService.java) | 构造和 `startRemoteService()` 传递 dialer；逻辑地址不改成 localhost | 同样传递 session/dialer，创建用户态 Netty 连接 |
| [RemoteXPCConnection.java](../lockdown/src/main/java/com/xiao/ios/remote/RemoteXPCConnection.java) | 在 `connect()` 前将逻辑目标解析为该 session 的本地 relay 端点；可保留 NIO Channel 和 HTTP/2 handlers | 使用指定虚拟连接对应的 vproxy Netty Channel、EventLoop；不能继续内核 connect |
| [RSDClient.java](../lockdown/src/main/java/com/xiao/ios/rsd/RSDClient.java) | 两个 `createRSDLockdownStream()` 重载都经 dialer 获取本地连接 | 两个重载都由通用传输创建 `LockdownStream` |
| [Stream.java](../usbmuxd/src/main/java/com/xiao/ios/usbmuxd/muxdMessage/Stream.java) | 通常可保持 Socket 实现；连接 relay 时仍明确 `Proxy.NO_PROXY` | 支持非 Socket 的传输，保留 TLS、读写、flush、异常和资源追踪语义 |
| [ServiceStream.java](../lockdown/src/main/java/com/xiao/ios/lockdown/ServiceStream.java) / [LockdownStream.java](../lockdown/src/main/java/com/xiao/ios/lockdown/LockdownStream.java) | 在底层仍为 Stream 时，plist framing 通常不改 | 评估与通用传输的兼容性，不重写 plist 编码 |
| [IdevicescreenshotXPC.java](../ios/src/main/java/com/xiao/ios/tools/IdevicescreenshotXPC.java) | 传递 session；保留当前 30 秒读取超时，失败传播和清理 | 将 `getSocket().setSoTimeout()` 替换为通用传输的读超时接口 |
| [BaseDeviceTool.java](../ios/src/main/java/com/xiao/ios/tools/BaseDeviceTool.java) | 从 `RsdDevice` 获取连接上下文，不仅保存 host/port | 同样按 session 创建连接，明确工具与共享隧道的关闭边界 |

不应把 `RemoteServiceDiscoveryService.address` 简单改成 `127.0.0.1`。RSD 可能继续返回真实设备地址，后续服务也使用各自的端口；需要在实际连接时映射目标，而不是修改设备协议数据。

方案 A 的通用传输必须区分“暂时不可读”与 EOF，支持部分写入、连接完成事件、超时和关闭唤醒。`java.net.Socket` 与 vproxy `SocketFD` 不是可以直接强制转换的同一种对象。

## 9. 业务服务与遗漏连接清单

以下调用点必须随连接入口改造检查。标记“上下文传递”的类通常不需要重写业务协议，但需要从现有 host/port 工厂迁移到带 session 的工厂。

| 类或文件 | 适配内容 |
| --- | --- |
| [InstrumentsClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/instrument/InstrumentsClient.java) | 统一所有 RSD create 入口，保留 capabilities handshake 与 DTX 编码 |
| [InstrumentsServer.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/instrument/InstrumentsServer.java) | 当前只传 RSD host/port 的服务连接也要携带 session |
| [TestManagerClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/instrument/TestManagerClient.java)、[TestManagerClient17.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/instrument/TestManagerClient17.java) | 普通与 keepAlive 的 RSD 创建分支都要适配；同一设备的多个 testmanager 连接共享其 session |
| [DebugLockdownClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/debug/DebugLockdownClient.java) | RSD 连接传递 session |
| [OSTraceLockdownClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/ostrace/OSTraceLockdownClient.java)、[SyslogLockdownClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/syslog/SyslogLockdownClient.java) | 长时间读取也经过 dialer；不能套用截图的 30 秒空闲超时 |
| [LocationClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/location/LocationClient.java) | 不再直接凭 tunnelAddress 选择系统连接 |
| [HouseArrestLockdownClient.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/houseArrest/HouseArrestLockdownClient.java) | host/port 的 RSD 分支适配；USB legacy 分支保留 |
| [AppLauncher.java](../ios/src/main/java/com/xiao/ios/tools/AppLauncher.java)、[IdeviceLocationXPC.java](../ios/src/main/java/com/xiao/ios/tools/IdeviceLocationXPC.java)、[IdeviceAddDocument.java](../ios/src/main/java/com/xiao/ios/tools/IdeviceAddDocument.java) | 把逻辑地址工厂调用改为 session 工厂；复用原业务流程 |
| [InstrumentsContainer.java](../ios/src/main/java/com/xiao/ios/tools/InstrumentsContainer.java)、[AUTMetrics.java](../ios/src/main/java/com/xiao/ios/tools/AUTMetrics.java) | 检查 RSD 选择及相关 Instruments/TestManager 连接是否保留了设备上下文 |
| [DeviceDebug.java](../ios/src/main/java/com/xiao/ios/tools/DeviceDebug.java) | `startDebugServerDebug()`、`run17()` 绕过 RSDClient 创建 Socket，必须改用 dialer；用户态模式打印可供 LLDB 连接的本地转发地址，而不是 fdxx 地址 |
| [Openstdiosocket.java](../lockdown/src/main/java/com/xiao/ios/remote/services/Openstdiosocket.java) | 构造、读、写和关闭都依赖直接设备 Socket，需要整体改用适配后的连接 |
| [XCTestRunner17.java](../lockdown/src/main/java/com/xiao/ios/lockdown/lockdownService/instrument/xcuitest/XCTestRunner17.java) | 验证 TestManager、stdio 和其他并发服务使用同一 session；不能只验证截图就声称 XCTest 可用 |
| [LockdownServiceConnection.java](../lockdown/src/main/java/com/xiao/ios/common/LockdownServiceConnection.java) | `createConnectionUsingTcp()` 与公开 Socket 字段是潜在绕过入口；用于用户态设备服务时必须携带 dialer，方案 A 还要改造 Socket 依赖 |

可继续复用、原则上不重写：

- `DTXMessageStream`、`ScreenshotChannel` 等 DTX 编码、解码和业务选择器。
- `LockdownStream` / dd-plist 的 plist 序列化与消息 framing。
- usbmuxd 的设备发现、配对记录及 USB 服务连接。
- 开发镜像、开发者模式以及安装服务等原有业务流程。
- legacy iOS 服务通过 usbmuxd 的连接路径。

**并非所有 Socket 都要替换。** `MuxdClient` 对宿主机 usbmuxd 的 TCP/Unix 连接、宿主机 HTTP 请求、relay 的本地监听以及外层隧道传输，与用户态网络中的设备服务连接不同。需要按连接用途判断，不能全局搜索后机械替换。

## 10. CLI、兼容模式与构建发布

### 10.1 CLI 与设备准备

| 文件或模块 | 所需变化 |
| --- | --- |
| [XPCHelper.java](../java-idb/src/main/java/com/xiao/idb/utils/XPCHelper.java) | 用户态模式直接准备 Java session，不再要求 58784/60105/49151 上有服务器；将固定 sleep 3 秒替换为带期限的就绪/失败等待，并返回真正已注册的设备 |
| [BaseCommand.java](../java-idb/src/main/java/com/xiao/idb/BaseCommand.java) / [Main.java](../java-idb/src/main/java/com/xiao/idb/Main.java) | 在合适位置增加模式选择，例如拟议的 `--tunnel-mode=kernel|userspace`；输出所用模式，提供可见的隧道错误日志 |
| [ScreenshotCommand.java](../java-idb/src/main/java/com/xiao/idb/ScreenshotCommand.java) | 使用已准备的 session；保留真实写文件后才报成功、失败非零退出的行为 |
| [RSDDeviceStartHelper.java](../java-idb/src/main/java/com/xiao/idb/utils/goUtils/RSDDeviceStartHelper.java) | 保留外部 go/pmd3 内核隧道支持；当前 address/rsdPort 模型不能自动表示外部用户态 dialer，不得将两者混为一谈 |
| `ios17-server` / `jna-wintun` | 保留为 kernel 模式和需要系统可路由地址的兼容实现；不再是 userspace 模式启动前提 |

当前默认选择 userspace 模式，通过 JVM 属性显式选择 kernel/external；没有新增 `--tunnel-mode` CLI 选项。用户态建立失败后不启动 sudo、创建 utun 或改变系统代理，也不静默退回不适用的 legacy 开发服务。

用户态地址不能直接供外部 LLDB 或其他程序使用。需要这些工具时，使用有访问控制的本地服务转发，或继续选择 kernel 模式。

### 10.2 Maven 与分发

- [根 pom.xml](../pom.xml)：若独立封装为新模块，需要加入 aggregator；Java 基线变化应覆盖受影响模块，而不是盲目修改所有模块。
- [ios/pom.xml](../ios/pom.xml)：加入固定版本的协议栈适配模块，并显式管理 Netty 等依赖冲突。
- [usbmuxd/pom.xml](../usbmuxd/pom.xml)：仅方案 A 的通用传输下沉时评估变更，不应直接加入设备网络层依赖。
- [java-idb/pom.xml](../java-idb/pom.xml)：检查编译/运行基线、fat JAR 及 zip 分发，保证终端 alias 实际运行的产物包含新模块。
- [ios17-server/pom.xml](../ios17-server/pom.xml)：保留兼容产物；除非共享 IPv6 codec 的提取需要，不应为 userspace PoC 扩大改动。
- vproxy：固定上述已核对提交或经验证的 release，自行构建并发布所需模块到团队 Maven 仓库；不要把仅在开发机 `.m2` 中存在的 core 当作可复现依赖。
- 检查 vproxy 的 PNI/FFM 依赖、启动参数、普通 JDK I/O 路径和目标平台支持。免 TUN 权限不等于可以忽略运行时依赖，也不能仅根据协议栈是 Java 实现就保证所有运行路径均无 native 组件。
- 若分发 vproxy 组件或源码，加入相应第三方许可材料。

当前根 POM 同时作为 aggregator 和模块 parent，统一管理 Java 25 及插件版本；`vproxy-stack` 针对内部 JDK export 单独配置编译参数。历史构建建议需要结合当前 POM，而不是沿用改造前的继承关系。

## 11. 推荐实施顺序与验收条件

| 阶段 | 范围 | 通过条件 |
| --- | --- | --- |
| 依赖与独立栈 PoC | 固定 vproxy 版本，普通用户启动虚拟网络、ProgramIface 与主动 IPv6 TCP 连接 | 不创建 TUN、不启用 privileged 网络驱动；确认 IPv6 TCP 数据确实由用户态栈生成与消费 |
| 数据平面 PoC | Java DeviceLockdownTunnel 接入 packet reader / bridge | 正确处理拆包、合包、虚拟 MAC/邻居映射、MTU 和关闭；无异常丢包或无界队列 |
| 最小业务链路 | 按 session 的 dialer、本地 relay、RSDClient、RemoteXPCConnection、截图入口 | 不启动 ios17-server、不使用 sudo，也不复用预先存在的设备 utun 路由，完成 RSD 和有效 PNG 截图 |
| 可靠性 | 超时、断线、启动失败、重复开关、多设备 | USB 断开唤醒全部读取；失败非零退出；无遗留线程/监听端口；设备连接不串线 |
| 服务覆盖 | 调试、stdio、日志、Location、HouseArrest、XCTest 等 | 按第 9 节逐项验证，保留原来的超时和长连接语义 |
| 发布与直接连接评估 | CI、许可、Java 基线、fat JAR；评估方案 A | 干净环境可复现构建；普通用户可运行；只有确认收益和兼容性后才移除 relay |

建议的测试范围：

- packet reader：短头、短体、连续包、无符号长度、截断与非法数据。
- packet bridge：IPv6 入/出帧转换、静态邻居映射、MTU、队列/背压及关闭。
- dialer：多个设备/多个服务、目标限制、连接失败、读超时、部分写入与 EOF。
- RSD：HTTP/2 握手、服务枚举及后续服务连接确实走同一 session。
- DTX/截图：握手、PNG 实际解码、空数据失败、30 秒读超时和失败时不等待失效连接上的取消回复。
- 故障注入：外层 EOF、packet pump 异常、vproxy 连接失败及关闭/重开竞态。
- 环境：保持宿主机 SOCKS 代理开启；不更改全局代理；确认所有 loopback 连接明确直连。
- 兼容性：原 kernel 模式、legacy USB 服务、持续日志读取和外部调试工具的本地 relay。

用户态截图成功的判定必须同时覆盖“没有依赖 kernel 路由”和“确实拿到有效图片”。看到服务启动日志、端口可以连接或已有旧截图文件，都不能替代端到端验收。

## 12. 上游源码依据

下面的链接均固定在本次核对的提交，避免 dev 分支更新导致文档与实现错位。

- [项目说明](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/README.md)
- [build.gradle：Java 基线、模块发布与依赖](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/build.gradle)
- [VirtualNetwork：IPv6 网络与连接地址选择](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/core/src/main/java/io/vproxy/vswitch/VirtualNetwork.java)
- [ProgramIface：程序内数据包注入与取出](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/core/src/main/java/io/vproxy/vswitch/iface/ProgramIface.java)
- [VSwitchFDs：虚拟连接提供者](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/core/src/main/java/io/vproxy/vswitch/stack/fd/VSwitchFDs.java)
- [VSwitchSocketFD：主动 TCP 连接与读写](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/core/src/main/java/io/vproxy/vswitch/stack/fd/VSwitchSocketFD.java)
- [ConnectableConnection：连接创建与 SocketFD 包装](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/base/src/main/java/io/vproxy/base/connection/ConnectableConnection.java)
- [VProxyConnectionChannel：Netty 连接适配](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/adaptor-netty/src/main/java/io/vproxy/adaptor/netty/channel/VProxyConnectionChannel.java)
- [VProxyEventLoopGroup：event loop 适配](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/adaptor-netty/src/main/java/io/vproxy/adaptor/netty/channel/VProxyEventLoopGroup.java)
- [MIT License](https://github.com/wkgcass/vproxy/blob/8da98817d8e4f0ca5be08a4193e35abb8cfabe7c/LICENSE)
