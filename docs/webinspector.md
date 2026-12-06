# WebInspector

新 API 位于 `ios` 模块的 `com.xiao.ios.webinspector`，支持设备上的 WebKit 页面发现、
JavaScript 执行、原生 WebKit 命令和事件、Safari 自动化，以及本地 HTTP/WebSocket 代理。
这是 WebKit 客户端，**不是完整的 Chrome、Selenium 或 Playwright 实现**。

## 准备

- 使用 Java 25，设备已配对、信任当前电脑并解锁。
- 在设备的「设置 → App → Safari → 高级」中启用「Web 检查器」。
  较早系统的 Safari 设置入口可能直接位于「设置 → Safari」。
- 自动化另外需要启用「远程自动化」。若应用或系统不允许，会收到错误或有界超时，
  不会无限等待。关闭占用相同页面的 Safari 开发菜单、其他调试器或 WebDriver 会话。
- App 内的 WKWebView 必须由 App 开启可检查性；此功能不能绕过 App 的限制。
- 所有 CLI 命令都要求明确指定 `-u UDID`，不会自动选择第一台设备。

默认走 usbmuxd 的 `com.apple.webinspector` 服务，不创建 TUN/TAP，不要求 sudo，
也不会自动启动 ios17-server。另提供已建立 RSD 隧道上的入口，
使用 `com.apple.webinspector.shim.remote`；隧道仍由调用方管理。

```shell
mvn -pl java-idb -am package -DskipTests
alias idb='java -jar java-idb/target/java-idb-jar-with-dependencies.jar'
UDID='你的设备UDID'
idb webinspector -u "$UDID" pages
```

没有页面时，先在 Safari 打开页面并保持设备解锁。`apps` 只包含 webinspectord 报告的应用，
并非设备上的全部安装应用。`pages` 的 `targetId` 是 **应用 ID + 页面 ID**，
例如 `PID:123:1`；不同应用都可能有页面 `1`，不可只传页码。

## CLI

```shell
idb webinspector -u "$UDID" apps
idb webinspector -u "$UDID" pages
idb webinspector -u "$UDID" --timeout 20 eval 'PID:123:1' 'document.title'
idb webinspector -u "$UDID" protocol 'PID:123:1' Runtime.evaluate \
  '{"expression":"document.location.href","returnByValue":true}'
idb webinspector -u "$UDID" events 'PID:123:1' --seconds 30 --enable Runtime,Console,Page
idb webinspector -u "$UDID" automation 'https://example.com' --script 'return document.title;'
idb webinspector -u "$UDID" automation 'https://example.com/form' \
  --type '#name' --text 'hello' --script 'return document.querySelector("#name").value;'
idb webinspector -u "$UDID" proxy --port 9222
```

`--timeout` 是每次协议操作/等待阶段的超时，范围 0.001～300 秒，默认 15 秒，
不是整个 CLI 调用的总时长。服务启动期间的 lockdown、TLS 和 RSD check-in 读取也设置读超时；
发现服务后由独立接收线程持续读取，不因页面暂时没有事件而断开。

`eval` 返回 WebKit 的 RemoteObject 结果；JavaScript 抛异常、连接断开或超时都会使命令非零退出。
`protocol` 和 `events` 使用**原生 WebKit 协议**，不是 CDP。
`automation` 会创建临时浏览上下文，在结束时关闭该上下文并释放会话；不要用它保留新开的标签页。
`proxy` 前台运行，Ctrl-C 关闭本进程的代理和设备连接，不会停止其他 ios17-server 进程。

## Java API

调用方使用 try-with-resources 管理连接和会话；API 不会改动全局代理、路由或启动后台守护进程。

```java
import com.google.gson.JsonObject;
import com.xiao.ios.webinspector.*;
import java.time.Duration;

try (WebInspector inspector = WebInspector.open(udid, Duration.ofSeconds(15))) {
    for (Target target : inspector.targets()) {
        System.out.println(target.id() + " " + target.page().title());
    }

    try (InspectorSession session = inspector.inspect(targetId)) {
        System.out.println(session.evaluate("document.title", true));
        session.command("Runtime.enable");
        session.command("Console.enable");
        JsonObject event = session.pollEvent(Duration.ofSeconds(1)); // 超时返回 null
    }
}
```

`applications()` / `targets()` 返回最近设备通知的快照，页面 listing 按完整列表替换，
关闭的页面不会一直残留。`launch(bundleId)` 可请求启动应用；失败会超时并报错。
`command(method, params)` 返回协议的 `result` 对象，协议 `error` 作为
`WebInspectorException` 抛出。`commandAsync()` 提供异步响应 Future，同一页面的并发命令和不同
页面的响应相互隔离；事件通过 `pollEvent()` 独立消费，单个会话应只有一个事件消费者。

普通页面自动处理 `Target.sendMessageToTarget` / `Target.dispatchMessageFromTarget`，
JSContext 使用不封装的消息。跨进程导航会切换 Target 并重新启用该会话已开启的 domain；
被销毁 Target 上尚未完成的请求会失败。更复杂的断点、对象引用、CSS 状态等仍需调用方在导航后重建。

### Safari 自动化

```java
try (WebInspector inspector = WebInspector.open(udid);
     AutomationSession safari = inspector.automation("com.apple.mobilesafari")) {
    safari.navigate("https://example.com/form");
    WebElement input = safari.findElement(AutomationSession.By.CSS, "#name");
    input.clear();
    input.sendKeys("hello");
    safari.findElement(AutomationSession.By.XPATH, "//button[@type='submit']").click();
    System.out.println(safari.executeScript("return document.title;"));
    byte[] screenshot = safari.screenshot();
}
```

支持 CSS、XPath、ID、NAME 和 TAG_NAME 定位，以及窗口/帧切换、前进/后退/刷新、
原生鼠标点击与键盘输入、属性/文本读取、截图、对话框确认/取消。
`evaluateFunction(function, args...)` 将参数逐个 JSON 编码，不把选择器或输入文本拼进 JavaScript。
`executeScript(body, args...)` 是同步脚本 API，不等同于 Selenium 的完整异步脚本接口。
其他 Automation 方法可通过 `command()` 调用，会自动补上 `Automation.` 前缀。

自动化会话具有当前窗口和帧状态，应在一个调用线程使用。元素绑定创建时的上下文，
切换上下文后使用旧元素会明确报错；导航后旧元素也可能被 WebKit 判定为失效。
找不到元素、被遮挡、无法聚焦或协议返回错误都不会假装点击/输入成功。
关闭会话时只显式关闭本会话通过 `newWindow()` 创建的窗口，并发送 socket detach。

### RSD

```java
// rsdDevice 的 trustedRsd、tunnelAddress 和用户态/系统隧道必须由调用方提前建立。
try (WebInspector inspector = WebInspector.open(rsdDevice)) {
    System.out.println(inspector.targets());
}
```

底层 `lockdown...webinspector.WebInspectorTransport` 只负责设备服务接入、RSD check-in 和有界
plist framing，可注入脚本传输供测试使用。`lockdown` 不反向依赖 `ios`。
旧的 `WebinspectorService` / `webprotocol` 半成品保留源码兼容，旧服务入口已标记弃用；
新功能不调用其中的占位方法，应迁移到上述新包。

## HTTP / WebSocket 代理

```shell
idb webinspector -u "$UDID" proxy --port 9222
curl http://127.0.0.1:9222/json/list
curl http://127.0.0.1:9222/json/version
```

也可在 Java 中使用 `new WebInspectorProxy(inspector, 9222)`；代理关闭时不会关闭调用方的
`WebInspector`。传入 `0` 使用动态端口，从 `proxy.uri()` 获取实际地址。

| 入口 | 用途 |
| --- | --- |
| `/json`、`/json/list`、`/` | 当前页面列表，包含应用限定的 ID 和两个 WebSocket 地址 |
| `/json/version` | 代理身份及部分 CDP 兼容声明 |
| `/devtools/page/<targetId>` | CDP 兼容 WebSocket |
| `/webkit/page/<targetId>` | 原生 WebKit WebSocket |

优先直接使用 discovery 返回的 URL；其中 targetId 已 URL 编码。
每条客户端请求格式为 `{"id":1,"method":"Runtime.evaluate","params":{"expression":"1+1"}}`。
响应保留客户端 ID，协议事件不带 ID。同一页面一次只能由一个本地会话占用。

**CDP 是实用子集，不是透明转发或完整浏览器模拟：**

| 能力 | 当前处理 |
| --- | --- |
| Runtime | enable/disable、evaluate、callFunctionOn、Promise 等待、getProperties、对象释放；转换属性列表、抛异常结果和 Console 事件 |
| Page | enable/disable、navigate、reload、getFrameTree、资源内容；转换 frame tree/navigate 返回值 |
| DOM | 文档/子节点、选择器、属性、outerHTML、resolve/request node、focus 和节点删除等基础命令 |
| Debugger | 开关、暂停/恢复/步进、源码、基础断点、调用帧求值；部分事件字段适配 |
| Network | 基础事件、开关、响应体、请求头、缓存开关；不实现 CDP buffer 配置 |
| CSS | 开关和计算样式；不冒充兼容 WebKit 与 Chrome 不同的完整 CSS 数据模型 |
| 其他 | 未实现的方法返回 `-32601`，不使用假成功/no-op 兜底；设备不支持的命令透传其协议错误 |

不提供 `/devtools/browser`、完整 Target/session 多路复用、Playwright/Puppeteer browser attach、
CDP Input、Tracing、Fetch、Emulation、完整 CSS、screencast 或 CDP screenshot 的兼容实现。
自动化输入、截图可以使用 Java Automation API；原生 WebKit 命令可以走 `/webkit/page/`。
Chrome DevTools discovery 链接可用于尝试连接，但不同版本前端会请求更多 CDP 方法，
**不保证整个 Chrome DevTools UI 完整工作**。后续可在 `CdpBridge` 扩展并测试具体映射。

代理只绑定 `127.0.0.1`，校验 Host 和 Origin，不开放任意跨域访问。允许无 Origin 的本地工具、
本代理同源 HTTP 页面及内置 DevTools 来源。它不是有认证的远程调试网关；
不要用端口转发把它暴露到公网，也不要给不受信任的本地进程访问设备的权限。

资源限制：单个设备 plist 最大 16 MiB，WebSocket 聚合消息最大 1 MiB，
代理最多 32 个页面连接、每连接最多 128 个处理中命令，
每个会话最多 256 个在途 wire 请求和 1024 个排队事件。
慢消费者、队列溢出、断连、超时均显式失败；不会无界积压或悄悄丢弃事件。

## 验证与参考

测试使用脚本化的 plist/JSON 设备及真实 loopback HTTP/WebSocket，不会连接真实 iPhone。
覆盖 framing/短读/EOF、TLS 空帧、listing 替换、跨应用相同页码、乱序/跨会话响应、
Target 包装与导航、超时/关闭、自动化参数/元素/原生输入、CDP 转换和 CLI 失败退出。
**尚未完成真实设备和真实 Chrome DevTools/浏览器自动化工具的兼容验证。**

协议参考 pymobiledevice3，固定提交
[`a49b9e77707b5f47083b14c5f50c2b55b16b8240`](https://github.com/doronz88/pymobiledevice3/tree/a49b9e77707b5f47083b14c5f50c2b55b16b8240/pymobiledevice3/services)：
`webinspector.py`、`web_protocol/session_protocol.py`、`inspector_session.py`、
`automation_session.py`、`element.py` 和 `cdp_target.py`。
本项目新增 Java 实现不引入 Python 运行时，不捆绑上游 Python 实现或 Chrome 前端资源。
