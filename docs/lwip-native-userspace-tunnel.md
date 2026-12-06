# JNI/JNA 接入 lwIP：用户态 iOS 隧道基础方案

## 1. 先理解这是什么方案

**Java 负责设备连接和业务协议；lwIP 负责用户态 IPv6/TCP；中间增加一层我们自己编写的 C bridge，通过 JNI 或 JNA 调用。**

lwIP 是 C 实现的开源 TCP/IP 协议栈，支持 IPv6、TCP、UDP、ICMPv6 等协议。它不是 Java 库，也不是给 Java Socket 增加一种免 sudo 模式。

需要做的主要工作不是重新实现 TCP，而是：

1. 将 lwIP 移植、编译成桌面平台可加载的动态库。
2. 在 C 层提供自定义的 IP 层网络接口，将 IP 包接到已有设备隧道。
3. 封装连接、读写、超时和关闭接口，让 Java 调用。
4. 让本项目的 RSD/DTX 连接经过这套接口，而不是直接连接系统不可路由的设备 IPv6 地址。

**本文是基础设计说明，不是已实现或已实测的功能。** 下文中的 bridge 类名、函数和配置是建议草案，不是 lwIP 已发布的 Java API；不能只添加一个 Maven 依赖就直接运行。

与 [vproxy 方案](vproxy-userspace-tunnel-adaptation.md) 相比，这条路线增加了 C 编译、线程移植和 native 内存管理，但可以直接对接 IPv6 裸包，不一定需要虚拟 Ethernet 封装。

## 2. 为什么可以不需要 sudo

当前方案把设备 IPv6 地址配置到系统 utun，使用系统 TCP/IP 栈，所以需要系统网络管理权限。

lwIP 方案只在进程内保存一个 `struct netif` 网络接口对象。它不是 macOS `utunN`，不会出现在 `ifconfig` 或系统路由表里：

```text
Java RSD / DTX
  <-> Java 连接适配器
  <-> JNI / JNA
  <-> 自有 C bridge
  <-> lwIP 的用户态 TCP / IPv6
  <-> 自定义 IP 层 netif
  <-> C bridge 的 IP 数据包队列
  <-> Java DeviceLockdownTunnel / usbmuxd
  <-> iPhone
```

只要不创建系统 TUN/TAP、不修改系统路由，也不使用需要权限的网络驱动或系统控制操作，这条数据路径就没有创建网络接口所带来的 sudo 要求。

加载动态库、使用普通线程或在内存中处理 IP 包，本身不等于申请网络管理权限。设备配对、开发者模式和开发镜像等要求仍然存在。

**用户态设备地址也不会自动变成所有程序可访问的系统地址。** 外部 LLDB 等程序仍需要本地端口转发，或继续使用 kernel 模式。

## 3. Java、C bridge 与 lwIP 的职责

| 层 | 负责什么 | 不负责什么 |
| --- | --- | --- |
| Java 设备层 | usbmuxd、lockdown、外层隧道、参数协商、设备/session 生命周期 | 不自行实现 TCP 重传和拥塞控制 |
| Java 业务层 | RSD/HTTP2/XPC、DTX、截图和其他设备服务 | 不再直接要求系统连接设备的用户态 IPv6 地址 |
| JNI/JNA | Java 与 C 函数之间的数据传递 | 不提供协议栈，不自动保证线程安全或正确释放 native 内存 |
| 自有 C bridge | 稳定 API、句柄、队列、连接操作、错误转换、线程同步、资源关闭 | 不把 lwIP 内部结构体直接交给业务代码 |
| lwIP | TCP/IP 状态机、ACK、重传、窗口、分片相关处理、ICMPv6 等 | 不负责本项目的 USB 设备协议和 Java CLI |
| 平台移植层 | 线程、锁、信号量、消息队列、时间与必要的平台定义 | 不应通过打开真实 TUN/TAP 来代替自定义 IP 接口 |

建议 Java 保留当前的设备传输实现，C bridge 只管理用户态网络栈，避免把 usbmuxd、TLS 和所有设备业务一起迁移到 C。

## 4. JNI 与 JNA 如何选择

| 对比项 | JNA | JNI |
| --- | --- | --- |
| Java 侧写法 | 声明接口映射导出的 C 函数 | 声明 `native` 方法，并实现对应 JNI 入口 |
| native 层 | 仍然需要自己编写和编译 lwIP bridge | 同样需要 bridge，另外实现 JNI 封装 |
| 参数转换 | JNA 负责常见函数调用与参数封送 | 手工使用 JNI API，或显式管理 DirectByteBuffer |
| 数据复制 | 初期容易用 byte[] 和复制实现 | 可以更细致地控制复制，但零拷贝仍需设计 |
| 性能 | 需要按包大小、调用频率和复制情况测量 | 可能降低边界调用成本，但不保证整体方案更快 |
| 复杂度 | 更适合先验证 C bridge 的可行性 | 适合已经稳定的 bridge 和有明确性能需求的场景 |

**本项目已经使用 JNA，建议先以 JNA + 固定签名 C API 做 PoC。** 以后如果测量确认边界调用是瓶颈，再增加 JNI 入口复用同一 bridge，通常不需要重写 lwIP 集成。

不要误以为“JNA 能调用 C，所以可以直接映射所有 lwIP 结构体”。`netif`、`pbuf`、TCP 控制块的布局会受版本和编译配置影响，生命周期也复杂，应封装在 C 内部。

## 5. lwIP 的 API 与运行模式

lwIP 有三种主要应用 API：

| API | 特点 | 适合本项目的方式 |
| --- | --- | --- |
| Raw/callback API | 事件驱动，核心回调不能阻塞，需要严格的执行上下文 | 用 C 内部事件逻辑封装高效连接；不要直接让 Java 在回调里阻塞读写 |
| Netconn API | 顺序式连接 API，可阻塞，使用线程与消息队列 | 可以在 C 层包装成连接、读写和关闭操作 |
| Socket API | 构建在 Netconn 之上的 BSD 风格兼容接口，如 `lwip_socket()`、`lwip_connect()` | 适合先实现容易理解的 C bridge |

这里的 **Raw API 不是系统 raw socket**。使用 lwIP 的 Raw API 不意味着要调用需要权限的系统原始套接字。

运行模式同样需要选择：

- `NO_SYS=1`：只使用 Raw API，需要自己的单执行上下文主循环并持续处理定时器；不能直接使用 Netconn/Socket API。
- `NO_SYS=0`：使用 lwIP 的 TCPIP 工作线程，可使用 Netconn/Socket API；必须提供 `sys_arch` 平台移植。

桌面 PoC 建议从 **`NO_SYS=0` + Socket 或 Netconn API** 开始。这里并不是要求安装 RTOS，在 macOS/Linux 上可以用 pthread 等机制实现移植层。

移植层需要覆盖线程、互斥锁、信号量、mailbox、时间和相关平台定义。可参考上游平台移植，但不要直接运行那些通过真实 TAP/TUN 驱动收发包的桌面示例，否则又会回到权限问题。

### 5.1 建议检查的配置

以下是方向性配置清单，不是可以直接复制使用的完整 `lwipopts.h`：

| 配置 | 目的 |
| --- | --- |
| `NO_SYS=0` | 使用线程模式 |
| `LWIP_IPV6=1`、`LWIP_TCP=1` | 支持设备 IPv6/TCP 服务 |
| `LWIP_ICMP6=1` | 保留 IPv6 所需的 ICMPv6 能力，不能只实现 TCP 就忽略它 |
| `LWIP_NETCONN=1` | 启用 Netconn；Socket API 也依赖它 |
| `LWIP_SOCKET=1` | 如果 bridge 使用 Socket API，则启用 |
| `LWIP_SO_RCVTIMEO`、`LWIP_SO_SNDTIMEO` | 按所选 API 和版本实现读取/发送超时 |
| 定时器、内存池、TCP 窗口、接收/发送缓冲 | 按截图、大数据传输及并发需求配置，不沿用过小的嵌入式默认值 |
| socket 名称兼容选项 | 保留明确的 `lwip_*` 调用，避免与宿主机 libc 的 socket/read/close 混淆 |

连接超时不是简单启用读超时就完成。bridge 需要用所选版本支持的非阻塞连接、等待或其他机制实现期限，并在超时后终止对应连接。

同一连接上的并发 recv/send/close 也必须按版本、API 和全双工配置约束设计，不能仅凭“支持多线程”就认为任意并发操作均安全。

## 6. 如何直接接入 IPv6 裸包

与 vproxy 的 `ProgramIface` 不同，lwIP 可以提供非 Ethernet 的 IP 层 `netif`。

核心思路：

- 不给这个接口设置 `NETIF_FLAG_ETHERNET` / `NETIF_FLAG_ETHARP`。
- 设置 `output_ip6` 为我们的输出函数，接收 lwIP 生成的 IPv6 包。
- 输入使用 IP 层路径；线程模式下可通过配置好的 `netif->input` / `tcpip_input` 把包交给核心线程。
- 配置设备协商出的客户端 IPv6、地址状态、MTU 和路由，而不是调用系统 ifconfig。

上游 `tcpip_input()` 明确区分 Ethernet 接口与 IP 接口：未设置上述 Ethernet flags 时，会选择 `ip_input()`。`output_ip6` 的输入也明确是以 IP 头开始的 pbuf。

因此可以采用：

```text
入站：
Java 读出一个完整 IPv6 包
  -> bridge 复制为 pbuf
  -> netif 输入 / TCPIP 线程
  -> lwIP TCP
  -> 应用连接读取到 RSD / DTX 字节

出站：
应用写入 RSD / DTX 字节
  -> lwIP TCP 生成 IPv6 包
  -> 自定义 output_ip6
  -> 复制到 native 出站队列
  -> Java 取出完整包
  -> 写入现有设备隧道
```

**不需要人为加 Ethernet 头、MAC 或 utun 的地址族头。** 也不需要 PPP 封装；这里是自定义 IP 层接口，不是要求设备实现 PPP。

但是，以下问题仍要处理：

- 隧道是字节流，Java 必须先恢复完整 IPv6 包边界，不能将每次 read 的缓冲区当作一个包。
- 包长度、MTU、扩展头、分片和异常 EOF 必须正确处理。
- 设备分配的源地址需要处于可用状态，不能因为初始化或 DAD 状态错误而无法选作 TCP 源地址。
- 自定义输出绕过 Ethernet 邻居解析，不代表可以全局关闭 ICMPv6 或忽略 IPv6 路由、地址 scope 和错误报文。

### 6.1 线程与内存约束

`output_ip6` 可能运行在 lwIP 核心执行上下文中，不应直接回调 Java 再同步写 USB。USB 阻塞会拖住整个协议栈，也可能产生锁等待或死锁。

建议输出回调只复制完整 pbuf 链到有界队列，尽快返回，由专门的 Java packet pump 取包发送。队列满时返回明确错误或执行经过设计的背压策略，不得无限增长或悄悄当作发送成功。

输入应复制 JNA/JNI 传入的数据。不要在 Java 方法返回后继续使用临时 byte[] 对应的 native 地址。

`pbuf` 可能是一条链，不保证一个连续指针覆盖整个包。必须按总长度完整复制，并根据 API 返回值正确转移或释放所有权；否则会出现截断、泄漏或 use-after-free。

初始化、修改 netif 和使用 Raw API 要进入正确的核心上下文或按配置获取 core lock。Socket/Netconn 的阻塞调用不能放在 TCPIP 工作线程中。

## 7. C bridge 与 JNA 接口可以长什么样

建议导出少量固定签名函数，隐藏所有 lwIP 内部结构体。

**下面是自有 API 草案，不是现成函数，也不是完整实现：**

```c
#include <stdint.h>

int32_t ios_lwip_init(void);

int32_t ios_lwip_tunnel_create(
    const uint8_t local_ipv6[16], const uint8_t peer_ipv6[16],
    uint32_t mtu, void **out_tunnel);

int32_t ios_lwip_packet_input(
    void *tunnel, const uint8_t *packet, uint32_t length);

int32_t ios_lwip_packet_output(
    void *tunnel, uint8_t *packet, uint32_t capacity, uint32_t wait_ms);

int32_t ios_lwip_tcp_connect(
    void *tunnel, const uint8_t remote_ipv6[16],
    uint32_t port, uint32_t timeout_ms, void **out_connection);

int32_t ios_lwip_tcp_read(
    void *connection, uint8_t *buffer, uint32_t capacity, uint32_t timeout_ms);

int32_t ios_lwip_tcp_write(
    void *connection, const uint8_t *buffer, uint32_t length, uint32_t timeout_ms);

int32_t ios_lwip_tcp_close(void *connection);
int32_t ios_lwip_tunnel_destroy(void *tunnel);
```

对应 JNA 映射可以采用：

```java
import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.PointerByReference;

interface LwipNative extends Library {
    int ios_lwip_init();
    int ios_lwip_tunnel_create(byte[] localIpv6, byte[] peerIpv6,
                              int mtu, PointerByReference outTunnel);
    int ios_lwip_packet_input(Pointer tunnel, byte[] packet, int length);
    int ios_lwip_packet_output(Pointer tunnel, byte[] packet, int capacity, int waitMs);
    int ios_lwip_tcp_connect(Pointer tunnel, byte[] remoteIpv6,
                            int port, int timeoutMs, PointerByReference outConnection);
    int ios_lwip_tcp_read(Pointer connection, byte[] buffer, int capacity, int timeoutMs);
    int ios_lwip_tcp_write(Pointer connection, byte[] buffer, int length, int timeoutMs);
    int ios_lwip_tcp_close(Pointer connection);
    int ios_lwip_tunnel_destroy(Pointer tunnel);
}
```

接口设计需要明确的契约：

- IPv6 参数为网络字节序的 16 字节；端口、长度和 timeout 作为普通数值传递。
- 本草案的 Java 数值参数限制在非负 int 范围，端口限制在 1-65535；使用固定宽度 C 整数避免 `long` / `size_t` 在平台间宽度不同。
- 创建、输入和关闭操作返回 0 表示成功，负值表示已定义错误；仅成功时设置输出句柄。
- TCP read 返回正值为实际读取字节数，0 为连接 EOF，负值为超时或其他错误；不能将暂时无数据伪装成 EOF。
- packet output 正值为一个完整包长度，无包等待超时用明确错误码表示，不以 0 假装设备断开。
- TCP write 允许部分写入，调用方根据返回长度继续发送。
- 缓冲区容量不足时明确报错，不截断 IP 包；关闭必须能唤醒等待中的读取/取包。
- 句柄只能经对应 close/destroy 释放；需要协调在途操作，不能在另一线程还使用指针时释放内存。
- bridge 错误码在 Java 层转换为带上下文的 IOException/超时异常，不直接依赖宿主机 errno 猜测 lwIP 失败原因。

`lwip_socket()` 返回的整数是 lwIP 的内部 socket 标识，**不是 macOS/Linux 的文件描述符**。不能用 libc `read()` / `close()` 操作它，也不能直接包装成 Java `Socket`、`FileDescriptor` 或 Netty `NioSocketChannel`。

如果选择 JNI，Java 使用 `native` 方法，C 侧实现 JNI 入口，再调用同一套 bridge。需要正确处理数组/DirectByteBuffer 的生命周期和 JNI 异常；不能跨线程复用 JNIEnv。

## 8. 编译和加载需要什么

macOS Apple Silicon 的初期构建需要 JDK、C 编译器/SDK，以及选定的 C 构建工具，例如 CMake。

一个拟议的原生模块可包含：

```text
native/lwip-bridge/
  lwip/              固定版本的上游源码或构建时取得的依赖
  port/              sys_arch、平台定义、时间等实现
  lwipopts.h         项目配置
  tunnel_netif.c     自定义 IP 层接口
  bridge.c / .h      导出的连接和包收发 API
  CMakeLists.txt     动态库构建规则
```

这只是建议布局，本次没有创建该原生模块。

最终产物按平台分别构建：

| 平台 | 示例产物 |
| --- | --- |
| macOS ARM64 | `libios_lwip.dylib`，arm64 |
| macOS Intel | `libios_lwip.dylib`，x86_64；或经过验证的 universal 构建 |
| Linux | `libios_lwip.so`，按 CPU/运行环境构建 |
| Windows | `ios_lwip.dll`，另行验证线程移植、导出及依赖 |

有了已编译库之后，JNA 才能通过 `Native.load(...)` 加载，JNI 才能通过 `System.loadLibrary(...)` 加载。加入 JNA Maven 依赖不会替你编译 lwIP 或 bridge。

发布需要把匹配平台的 native 库纳入安装包或可验证的资源加载流程，检查架构、依赖库、ABI 版本、可信路径和 macOS 签名要求。较新 JDK 的 native-access 提示或参数要求也需验证，但它们不是 sudo 权限。

用户安装和运行时不应临时下载或编译任意 native 代码，也不应依赖开发机上碰巧存在的动态库搜索路径。

## 9. 本项目的改动入口

| 部分 | 所需变化 |
| --- | --- |
| [DeviceLockdownTunnel](../ios/src/main/java/com/xiao/ios/tools/DeviceLockdownTunnel.java) / [CoreDeviceTunnelService](../ios/src/main/java/com/xiao/ios/services/CoreDeviceTunnelService.java) | 保留 USB 服务与参数协商，之后接入 lwIP backend，不再创建 TunTapManager |
| [TunTapManager](../ios/src/main/java/com/xiao/ios/remote/TunTapManager.java) | 只保留 kernel 模式；lwIP 模式不连接 58784、不发送 Create/Destroy |
| [RsdDevice](../lockdown/src/main/java/com/xiao/ios/remote/RsdDevice.java) / [RemoteTunnel](../ios/src/main/java/com/xiao/ios/remote/RemoteTunnel.java) / [Entrance](../ios/src/main/java/com/xiao/ios/remote/Entrance.java) | 持有 session、native 隧道句柄、dialer 和 packet pump；明确就绪、失败与关闭 |
| 新增 `LwipTunnelBackend`、`NativeLwipBridge`、IPv6 packet reader | 管理 native 接口、完整 IP 包收发与故障传播 |
| [RSDClient](../lockdown/src/main/java/com/xiao/ios/rsd/RSDClient.java) / [RemoteXPCConnection](../lockdown/src/main/java/com/xiao/ios/remote/RemoteXPCConnection.java) | 应用连接经 session 的 dialer，不再直接内核 connect 设备 IPv6 |
| [Stream](../usbmuxd/src/main/java/com/xiao/ios/usbmuxd/muxdMessage/Stream.java) | 直接连接模式需要支持非 Socket 传输；local relay 模式可以保留现有 Socket 实现 |
| [IdevicescreenshotXPC](../ios/src/main/java/com/xiao/ios/tools/IdevicescreenshotXPC.java) | 保留截图读取超时与错误清理；直接模式不能继续使用 `getSocket().setSoTimeout()` |
| [XPCHelper](../java-idb/src/main/java/com/xiao/idb/utils/XPCHelper.java) / CLI | 准备进程内 session，不再以 privileged server 是否存在作为启动前提；使用有期限的就绪等待 |
| 构建与分发 | 增加 native 构建/打包和平台选择，固定 lwIP 版本与 lwipopts 配置，保留许可材料 |

业务服务的完整连接清单可以复用 [vproxy 文档第 9 节](vproxy-userspace-tunnel-adaptation.md#9-业务服务与遗漏连接清单)。尤其不能遗漏直接创建设备 Socket 的 `DeviceDebug` 和 `Openstdiosocket`。

DTX、plist 编码和大部分业务命令不需要重写；外层 USB/宿主机连接也不应被机械替换成 lwIP 连接。

### 9.1 RSD 的 Netty 如何接入

有两条路线：

- **先做 local relay：** Java Socket/Netty 连接本进程的 loopback relay，relay 经 JNA/JNI 调用 lwIP TCP 接口。可保留现有 NIO Channel 和 HTTP/2 pipeline，但有额外转发与访问控制成本。
- **直接适配：** DTX 使用通用 InputStream/OutputStream 包装 native 连接；RSD 需要把 native 可读/可写/连接完成事件适配到 Netty Channel 和 EventLoop，或改造底层传输入口。不能把 lwIP socket ID 塞给 NioSocketChannel。

建议第一阶段选择 local relay。它仍然没有系统 TUN，也没有 sudo server。relay 应只绑定 loopback、限制目标设备/服务并提供接入控制；连接应保持 `Proxy.NO_PROXY`。

## 10. 生命周期、多设备与主要风险

需要特别明确：常规 lwIP 构建包含进程级全局状态和 TCPIP 线程。创建多个 Java backend 对象，**不等于创建多个互相隔离的 lwIP 协议栈实例**。

首阶段建议仅支持一个设备。后续多设备可以使用多个 netif，但必须验证源地址绑定、接口/路由选择和地址重叠情况；仅绑定源 IPv6 并不保证所有情况都正确隔离。必要时采用分进程隔离或专门的栈隔离设计。

`ios_lwip_init()` 应在进程级受控初始化，并等待初始化完成。关闭一个 tunnel 应清理其连接、队列和 netif，不应随意再次初始化全局栈或关闭其他设备的资源。也不能假设 lwIP 有可以直接调用的通用“卸载并重启协议栈”接口。

| 风险 | 必须处理 |
| --- | --- |
| 核心线程被阻塞 | 回调不做 Java/USB 阻塞 I/O；正确安排 netconn/socket 调用线程 |
| native 内存损坏 | pbuf 链、指针、在途调用与释放有明确所有权；native 崩溃可能终止整个 JVM |
| 隧道断开仍无限等待 | 外层 EOF/错误要关闭相关 native 连接和 relay，唤醒所有等待者 |
| 时间控制无效 | 真正实现连接、读和必要的写超时；Java Thread.interrupt 不会自动取消 C 层阻塞调用 |
| 默认配置吞吐不足 | 调整窗口、MSS、缓冲、pbuf/mailbox 资源并测量；不能照搬小内存 MCU 配置 |
| 多设备串线 | 使用明确 session/接口绑定，测试地址重叠与并发 |
| 资源残留 | 重复开关后无多余 Java worker、netif、连接、队列或监听端口 |
| 不可复现分发 | 固定依赖、配置、架构和导出 ABI；在干净环境加载产物 |

对持续日志等长连接不要套用截图的 30 秒空闲读取策略。对断开的设备，应靠 session 故障传播结束连接，而不是仅探测 localhost relay 是否活着。

## 11. 推荐的最小验证顺序

1. **独立 native PoC：** 普通用户启动 lwIP + 自定义 IP netif，验证 C bridge 能生成、接收 IPv6/TCP 包，暂不接 Java 业务。
2. **Java packet pump：** JNA 接入 bridge，连接已有 USB 隧道，验证 packet framing、地址/MTU、pbuf 所有权和关闭唤醒。
3. **RSD：** 通过 lwIP 的用户态 TCP 连接 RSD，保留正确 HTTP/2 握手与服务枚举。
4. **截图：** 使用 local relay 打通当前 DTX 逻辑，验证实际 PNG 解码与失败退出；不能使用已有 utun 路由或旧图片冒充成功。
5. **可靠性与发布：** USB 拔出、超时、启动失败、重复开关、代理开启及 native 加载异常；之后再扩展多设备和其他业务服务。

第一阶段不必同时实现 JNI、JNA 和全新 Netty Channel。先固定一种调用方式和一种应用连接适配方式，减少故障来源。

**结论：这条方案能复用成熟的 C 协议栈，并避免 vproxy 所需的 Ethernet shim；代价是需要维护 native bridge、平台移植、线程和内存安全。JNI/JNA 只是调用机制，真正的工程工作在 bridge 与项目连接适配层。**

## 12. 上游依据

本次核对日期为 2026-11-22。以下链接为上游源码与文档；实际 PoC 应另行固定 release/commit，并将其与 bridge 和编译配置一起版本化。

- [lwIP README：功能与项目说明](https://github.com/lwip-tcpip/lwip/blob/master/README)
- [API、运行模式和线程约束](https://github.com/lwip-tcpip/lwip/blob/master/doc/doxygen/main_page.h)
- [netif.h：接口标志、input 与 output_ip6](https://github.com/lwip-tcpip/lwip/blob/master/src/include/lwip/netif.h)
- [tcpip.c：核心线程与 Ethernet/IP 输入分派](https://github.com/lwip-tcpip/lwip/blob/master/src/api/tcpip.c)
- [opt.h：功能、socket、IPv6 与资源配置](https://github.com/lwip-tcpip/lwip/blob/master/src/include/lwip/opt.h)
- [COPYING：BSD 风格许可与再分发要求](https://github.com/lwip-tcpip/lwip/blob/master/COPYING)
