# Java 21 → Java 25 升级手册

> 适用仓库：`java-libimobiledevice/java-ios`（Maven 多模块）
> 文档编写日期：2026-11-22
> **状态：Java 25 升级已完成并验证通过**（见第 11 节执行记录）
> 基线演进：Java 17/21 混杂 → **Java 21**（提交 `bc92e28`）→ **Java 25**（当前）
> 本文档同时作为**下一次升级**（25 → 29 等）的方法论参考

> 后续变更：本仓库已移除内部 `dd-plist` 模块，统一使用 Maven Central 官方构件 `com.googlecode.plist:dd-plist:1.31`（截至 2026-12-03 的最新正式版），版本由根 POM 的 `dd-plist.version` 管理。下文涉及内部 fork、OSGi 构建和缺失测试固件的说明为升级时的历史记录，不再是当前构建步骤。
>
> 业务代码使用官方 `NSArray` 的 `count()`、`objectAtIndex()`、`setValue()` 和 `getArray()`；动态归档对象表使用 `List<NSObject>`，发布时转为 `NSArray`，不再假设它实现 `List`。`NSKeyedArchiver.archive(value, objects)` 等接收可变对象表的重载已相应改为 `List<NSObject>`。UID 使用公开的 `getBytes()` 解码；Foundation 的 `NSMutableSet`/`NSMutableData` 名称在本项目归档层映射到官方类型，不再往 `com.dd.plist` 添加类。TSS 显式调用 `toXMLPropertyList()` 发送 XML，CLI 通过 `PlistUtils.toDisplayString()` 显示复合值，不依赖 fork 的 `toString()` 覆写。NSKeyedArchiver/XCTest 等 Apple 协议逻辑仍由项目维护，官方 dd-plist 负责基础 plist 编解码。

---

## 0. 先读这一节：本次 Java 21 改造做了什么

升级到 Java 25 之所以能"改一处生效"，是因为在 Java 21 这一轮已经完成了**版本收口**。理解现状能避免你在新版本上重复踩坑。

### 0.1 版本单一来源（Single Source of Truth）

所有 Java 版本配置现在只由根 `pom.xml` 的一个属性驱动：

```xml
<!-- 根 pom.xml -->
<java.version>21</java.version>
<maven.compiler.source>${java.version}</maven.compiler.source>
<maven.compiler.target>${java.version}</maven.compiler.target>
<maven.compiler.release>${java.version}</maven.compiler.release>
```

派生引用点（升级时**不需要**改，会自动跟随）：

| 文件 | 引用方式 |
|---|---|
| 根 `pom.xml` | `pluginManagement` → compiler-plugin `<release>${java.version}</release>` |
| `dd-plist/pom.xml` | javadoc-plugin `<source>${java.version}</source>` |
| `jna-wintun/pom.xml` | kotlin-maven-plugin `<jvmTarget>${java.version}</jvmTarget>` |
| 其余 5 个模块 | 全部通过 `<parent>` 继承，自身不声明 |

### 0.2 模块继承关系（本轮修复的关键结构问题）

改造前 `ios/pom.xml` 和 `java-idb/pom.xml` **没有 `<parent>` 元素**，导致它们不继承根 pom 的任何配置，各自硬编码版本号 —— 这正是 `java-idb` 掉队停在 Java 17 的根本原因。

现状：

```
java-ios (pom, 根)
├── dd-plist        <parent> ✓
├── usbmuxd         <parent> ✓
├── lockdown        <parent> ✓
├── ios17-server    <parent> ✓
├── jna-wintun      <parent> ✓
├── ios             <parent> ✓ ← 本轮新增
└── java-idb        <parent> ✓ ← 本轮新增
```

> ⚠️ **升级 Java 25 时务必检查**：如果将来新增模块，**必须**声明 `<parent>`，否则该模块会静默地停在旧字节码级别，编译不报错、只有运行时才炸。

### 0.3 `pluginManagement` 统一插件版本

根 pom 已建立 `pluginManagement`，统一 9 个插件版本。子模块只声明 `groupId` + `artifactId` + 自己的 `configuration`，**不再写 `<version>`**。

改造前有 2 处 Maven 警告 `'build.plugins.plugin.version' ... is missing`（`maven-resources-plugin`），现已消除。

### 0.4 本轮清理掉的两个隐患

**（a）`ios-tools` 陈旧配置**
`.idea/compiler.xml` 里残留 `ios-tools` 模块条目（`target="17"`）。经核查：该模块**从未存在过目录，也从未提交进 git**，是 IDEA 历史遗留。已删除，同时清理了 IDEA 重复导入产生的幽灵模块 `java-ios (1)` / `java-ios (2)`。

**（b）`javolution` 幽灵依赖（重要）**
`ios` 模块原先依赖 `org.javolution:javolution-core-java:6.0.0`。全仓**没有任何一行 Java 代码 import 它**，但它以 compile scope 传递带入了 `org.osgi:org.osgi.core:4.3.1`，而 `ios` / `usbmuxd` / `lockdown` 共 10 个源文件在用 `org.osgi.framework.Version` 做 iOS 版本号比较。

直接删除 javolution 会导致 `ios` 编译失败：

```
package org.osgi.framework does not exist
cannot find symbol: class Version
```

已在 `ios/pom.xml` 补上显式声明（compile scope，确保被 `jar-with-dependencies` 打包）：

```xml
<dependency>
    <groupId>org.osgi</groupId>
    <artifactId>org.osgi.core</artifactId>
    <version>${osgi-core.version}</version>   <!-- 6.0.0 -->
</dependency>
```

> 这是升级过程中最容易复发的坑：**任何"看起来没用"的依赖，删除前必须先确认它没有在传递引入被实际使用的类。**

---

## 1. 前置条件：安装 JDK 25

### 1.1 检查现状

```bash
/usr/libexec/java_home -V          # 列出所有已安装 JDK
java -version                      # 当前默认
mvn -v                             # Maven 实际使用的 JDK（关键！）
```

> ⚠️ 注意 `mvn -v` 输出的 `Java version` 可能和 `java -version` **不一致**。
> 本机历史上 Maven 跑在 Homebrew 的 openjdk 24 上，而 `java` 命令指向 Zulu 24 —— Maven 用的是 `JAVA_HOME`，不是 `PATH` 里的 `java`。

### 1.2 安装

```bash
# 方案 A：与现有 zulu-17/21/24 系列保持一致（推荐）
brew install --cask zulu@25

# 方案 B：Microsoft Build of OpenJDK
brew install --cask microsoft-openjdk@25

# 方案 C：Homebrew formula（keg-only，需手动 symlink，不推荐）
brew install openjdk@25
sudo ln -sfn /opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk \
             /Library/Java/JavaVirtualMachines/openjdk-25.jdk
```

cask 方式会装进 `/Library/Java/JavaVirtualMachines/`，`java_home` 能自动识别。

> ⚠️ **务必确认下载完成**。本仓库曾出现过 `brew` 下载中断，只在
> `~/Library/Caches/Homebrew/downloads/` 留下 `.incomplete` 文件，
> 而 `java_home -V` 查不到，误以为已安装。

### 1.3 配置 JAVA_HOME

```bash
# ~/.zshrc
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
export PATH="$JAVA_HOME/bin:$PATH"
```

验证：

```bash
source ~/.zshrc
java -version    # 应显示 25.x
mvn -v           # Java version 也应是 25.x
```

### 1.4 Maven 版本要求

当前 Maven **3.9.11**，满足 Java 25 要求（Maven 3.9.x 全面支持）。无需升级。

---

## 2. 升级步骤

### 步骤 1：改根 pom（唯一必改点）

```diff
- <java.version>21</java.version>
+ <java.version>25</java.version>
```

这一处会同时驱动：
- `maven.compiler.source/target/release`
- compiler-plugin 的 `<release>`
- dd-plist 的 javadoc `<source>`
- jna-wintun 的 Kotlin `<jvmTarget>`

### 步骤 2：升级构建插件（**必须**，见第 3 节依据）

```diff
- <maven-compiler-plugin.version>3.14.0</maven-compiler-plugin.version>
+ <maven-compiler-plugin.version>3.16.0</maven-compiler-plugin.version>

- <maven-surefire-plugin.version>3.5.6</maven-surefire-plugin.version>
+ <maven-surefire-plugin.version>3.6.1</maven-surefire-plugin.version>

- <jacoco-maven-plugin.version>0.8.13</jacoco-maven-plugin.version>
+ <jacoco-maven-plugin.version>0.8.16</jacoco-maven-plugin.version>

- <maven-jar-plugin.version>3.4.2</maven-jar-plugin.version>
+ <maven-jar-plugin.version>3.5.1</maven-jar-plugin.version>

- <maven-resources-plugin.version>3.3.1</maven-resources-plugin.version>
+ <maven-resources-plugin.version>3.5.0</maven-resources-plugin.version>

- <build-helper-maven-plugin.version>3.6.0</build-helper-maven-plugin.version>
+ <build-helper-maven-plugin.version>3.8.0</build-helper-maven-plugin.version>
```

`maven-javadoc-plugin` 3.12.0、`maven-assembly-plugin` 3.7.1、`maven-antrun-plugin` 3.1.0 已是当前最新稳定版，无需改动。

### 步骤 3：升级依赖（**必须**，见第 3 节依据）

```diff
- <kotlin.version>1.9.25</kotlin.version>
+ <kotlin.version>2.3.21</kotlin.version>          <!-- ⚠️ 破坏性升级，见第 4 节 -->

- <mockito.version>5.18.0</mockito.version>
+ <mockito.version>5.24.0</mockito.version>
```

建议顺带升级（非阻塞，但 Java 25 时代更稳妥）：

```diff
- <bouncycastle.version>1.81</bouncycastle.version>
+ <bouncycastle.version>1.87</bouncycastle.version>  <!-- ⚠️ 加密库，需回归配对流程 -->

- <jna.version>5.17.0</jna.version>
+ <jna.version>5.19.1</jna.version>                  <!-- ⚠️ 原生绑定，需回归 TUN/USB -->

- <testng.version>7.11.0</testng.version>
+ <testng.version>7.12.0</testng.version>

- <gson.version>2.13.1</gson.version>
+ <gson.version>2.15.0</gson.version>

- <commons-io.version>2.18.0</commons-io.version>
+ <commons-io.version>2.22.0</commons-io.version>

- <commons-codec.version>1.18.0</commons-codec.version>
+ <commons-codec.version>1.23.0</commons-codec.version>

- <guava.version>33.5.0-jre</guava.version>
+ <guava.version>33.8.0-jre</guava.version>

- <slf4j.version>2.0.17</slf4j.version>
+ <slf4j.version>2.0.20</slf4j.version>

- <logback.version>1.5.18</logback.version>
+ <logback.version>1.6.8</logback.version>           <!-- ⚠️ 跨小版本，注意配置兼容性 -->
```

`ios/pom.xml` 内的模块级属性：

```diff
- <netty.version>4.1.141.Final</netty.version>
+ <netty.version>4.1.1xx.Final</netty.version>       <!-- 取当时最新 4.1.x，勿跳 4.2/5.0 -->
```

> ⚠️ **不要**升级到 `netty-all` 4.2.x 或 5.0.x —— 那是 major 版本，API 有破坏性变更。4.1.x 系列内部严格向后兼容，可放心取最新。

> 上述"建议顺带升级"的版本号请以升级当时的 Maven Central 最新版为准，用下面命令查：
> ```bash
> curl -s https://repo1.maven.org/maven2/<group路径>/<artifact>/maven-metadata.xml \
>   | grep -E "<release>|<latest>"
> ```

### 步骤 4：不要动的东西

| 依赖 | 当前版本 | 原因 |
|---|---|---|
| `com.psa-software:javastruct` | `SNAPSHOT-1.0` | 本地 `~/.m2` 手工安装的构件，版本号就是字面量 `SNAPSHOT-1.0`（不是 `1.0-SNAPSHOT`），**改成"规范"写法会导致找不到构件** |
| `com.googlecode.json-simple` | `1.1.1` | 2012 年后无新版本；被 `DTXMessage.java` 使用 |
| `org.javatuples` | `1.2` | 无新版本；被 `ios` 的 screencapture 使用 |
| `org.usb4java` | `1.3.0` | Maven Central 上最新即 1.3.0 |
| `org.pcap4j` | `1.8.2` | 无新版本 |
| `com.github.glusk:caesar` / `srp6-variables` | `0.8.0` / `1.2.0` | 小众库，无新版本 |
| `junit:junit` | `4.13.2` | JUnit 4 终版；`ios17-server` 在用 |

### 步骤 5：更新 IDEA 配置

`.idea/misc.xml`：

```diff
- <component name="ProjectRootManager" version="2" languageLevel="JDK_21" project-jdk-name="zulu-21 (2)" project-jdk-type="JavaSDK" />
+ <component name="ProjectRootManager" version="2" languageLevel="JDK_25" project-jdk-name="ms-25" project-jdk-type="JavaSDK" />
```

`.idea/compiler.xml`：

```diff
- <bytecodeTargetLevel target="21" />
+ <bytecodeTargetLevel target="25" />
```

> 实际上更省事的做法：在 IDEA 里 `File → Project Structure → SDKs` 添加 JDK 25，
> 设置 Project SDK，然后 **Maven 面板 → Reload All Maven Projects**。
> IDEA 会依据 pom 自动重写 `.idea/compiler.xml` 和 `.idea/misc.xml`。
>
> ⚠️ **两个坑**：
> 1. `project-jdk-name` 是**机器相关**的，必须与本地 `Project Structure → SDKs` 里的名称完全一致
>    （本机是 `ms-25`，别人可能是 `25` / `microsoft-25` / `corretto-25`）。
> 2. **IDEA 会自行重写 misc.xml，且不保证 languageLevel 跟得上 pom**。
>    本次升级实测就碰到：pom 已是 `release 25`，IDEA 却把 `languageLevel` 写回了 `JDK_24`。
>    改完必须回读确认，否则 IDE 会把 Java 25 语法标红。
>
> 这两个文件**已纳入版本控制**（见第 2.5 节），不再是纯本地配置。

### 步骤 5.1：`.gitignore` 已改为部分跟踪 `.idea/`

原本 `.gitignore` 末尾有一条裸 `.idea`，把整个目录排除。现改为：

```gitignore
### IntelliJ IDEA ###
.idea/*
!.idea/misc.xml
!.idea/compiler.xml
*.iws
*.iml
*.ipr
```

> 🔑 **关键细节**：必须写 `.idea/*` 而**不能**写 `.idea`。
> gitignore 明确规定：“若某文件的父目录已被排除，则无法重新包含该文件”。
> 写 `.idea`（排除目录本身）会使后面的 `!` 否定规则**完全失效**，
> `git check-ignore` 会显示文件仍被忽略。

验证方法（注意用**退出码**判断，`-v` 的输出对否定规则也会打印一行，容易看错）：

```bash
for f in .idea/misc.xml .idea/compiler.xml .idea/workspace.xml; do
  git check-ignore -q "$f" && echo "🚫 忽略 $f" || echo "✅ 跟踪 $f"
done
# 期望：前两个 ✅，workspace.xml 🚫
```

仍被忽略的（符合预期）：`workspace.xml`（窗口布局/运行配置等用户态）、
`jarRepositories.xml`、`encodings.xml`、`vcs.xml`、`uiDesigner.xml`、`sonarlint/`。

> IDEA 还会自己生成一个 `.idea/.gitignore`（内容 `/shelf/` + `/workspace.xml`），
> 它与我们的 `.idea/*` 重叠但无害，且其本身也被 `.idea/*` 忽略，不会进入仓库。

### 步骤 6：构建验证

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
mvn -v                                      # 确认 Java version: 25
mvn clean install -DskipTests               # 先过编译
```

---

## 3. 版本门槛的权威依据

这些是**硬性下限**，低于此版本会直接构建失败或产出错误报告。均已核对官方 changelog。

### 3.1 字节码版本对照

| Java | class file major version |
|---|---|
| 17 | 61 |
| 21 | 65 |
| **25** | **69** |

任何内置 ASM 的工具，若其 ASM 版本不认识 major 69，就会抛
`IllegalArgumentException: Unsupported class file major version 69`。

### 3.2 ASM 门槛

- **ASM 9.8** — 实验性支持 Java 25
- **ASM 9.9** — 正式支持 Java 25 ✅ **最低要求**
- ASM 9.11.1 — 当前最新（支持到 Java 27/28）

### 3.3 JaCoCo（依据 jacoco.org 官方 Change History）

| JaCoCo | 内置 ASM | Java 25 支持 |
|---|---|---|
| 0.8.11 | 9.6 | ❌ 官方支持 Java 21 |
| 0.8.13（当前） | 9.8 | ⚠️ 仅**实验性** |
| **0.8.14**（2025-10-11） | 9.9 | ✅ **官方支持 Java 25** ← 最低要求 |
| 0.8.15 | 9.10.1 | ✅ + Java 26 |
| 0.8.16（2026-10-24） | 9.11.1 | ✅ + Java 27，实验性 Java 28 |

> 本仓库 jacoco 挂在 `jacoco` profile 下（`mvn -Pjacoco`），默认构建不触发。
> 但 CI 若启用覆盖率，**必须** ≥ 0.8.14。

### 3.4 Kotlin（依据 kotlinlang.org 官方 release notes）

| Kotlin | 支持的最高 JVM 字节码 |
|---|---|
| 1.9.x（当前 1.9.25） | **21** ← 上限，无法编译到 25 |
| 2.2.0 | Java 24 |
| **2.3.0**（2025-12-16） | **Java 25** ✅ 最低要求 |

官方原文（Kotlin 2.3.0 release notes）：
> "Kotlin/JVM: Support for Java 25 — Starting with Kotlin 2.3.0, the compiler can generate classes containing Java 25 bytecode."

**这是整个升级中唯一的硬性阻塞项**，详见第 4 节。

### 3.5 Mockito / ByteBuddy

Mockito 通过 ByteBuddy 在运行时生成子类做 mock。ByteBuddy 需要认识目标 JDK 的 class file 版本，否则报：

```
Could not modify all classes ... Java 25 (69) is not supported by the current version of Byte Buddy which officially supports Java 24 (68)
```

- **实测修正**：Mockito **5.24.0** 携带的是 byte-buddy **1.17.7**，而该版本**已经包含** `ClassFileVersion.JAVA_V25`（常量池含 major 69）—— 原先推测的 "≥1.17.8" 门槛偏保守，实际无需额外覆盖 byte-buddy 版本。
- 已在 Java 25 上实跑 `java-idb` 的 `ScreenshotCommandTest`（含 `mockStatic` + `when()`，即 ByteBuddy **inline mock maker** 最重的路径）：`Tests run: 3, Failures: 0, Errors: 0` ✅
- 结论：**Mockito 5.24.0 在 Java 25 上验证可用**

临时兜底（不推荐长期使用）：

```bash
-Dnet.bytebuddy.experimental=true
```

> 本仓库 `skipTests=true` 是默认值，Mockito 平时不跑。但一旦有人
> `-DskipTests=false`，就会撞上。

### 3.6 maven-compiler-plugin / surefire

- `maven-compiler-plugin` **≥ 3.13.0**：3.8.x（2018 年）内置 ASM 过旧。当前 3.14.0 已满足，建议取最新稳定 3.16.0。
  > 注意：**不要**用 `4.0.0-beta-x`，那是 Maven 4 配套的预发布版。
- `maven-surefire-plugin` **≥ 3.5.x**：2.22.0（2018 年）无法加载 major 65+ 的测试类。当前 3.5.6 已满足，建议取 3.6.1。

### 3.7 maven-bundle-plugin（dd-plist 专用，需实测）

`dd-plist` 用 Felix `maven-bundle-plugin` 生成 OSGi manifest，再由 `maven-jar-plugin` 通过 `manifestFile` 引用。该插件内置 **bnd**，bnd 会解析项目 class 文件。

- 改造前是 **2.4.0**（2013 年，bnd 2.4 / ASM 4.x）—— **根本读不懂 Java 21 class 文件**，本轮已升到 **6.2.0**（bnd 7.4.0）
- 6.2.0 是 Maven Central 上的**最新版**（无 7.x）
- bnd 7.4.0（2026-08 构建）晚于 Java 25 发布（2025-09），**预期兼容**

> ⚠️ **升级 Java 25 后必须实测 dd-plist**：
> ```bash
> mvn -pl dd-plist clean package
> unzip -p dd-plist/target/dd-plist-1.29.jar META-INF/MANIFEST.MF
> ```
> 正确的 manifest 应包含（注意版本号跟随 JDK）：
> ```
> Build-Jdk-Spec: 25
> Require-Capability: osgi.ee;filter:="(&(osgi.ee=JavaSE)(version=25))"
> Tool: Bnd-7.4.0.xxx
> ```
>
> **若 bnd 报不支持的 class 版本**，兜底方案（按优先级）：
> 1. 在 bundle-plugin 配置里降 `<release>`：`<instructions><-release>21</-release></instructions>`
> 2. 放弃 OSGi manifest —— 删掉 `maven-jar-plugin` 里的 `<manifestFile>` 配置和整个 bundle-plugin。
>    dd-plist 是本仓库的内部 fork，作为普通 jar 被 `usbmuxd`/`lockdown`/`ios` 依赖，
>    **OSGi 元数据实际上无人消费**，删除风险很低。
> 3. 等 Felix 发新版

### 3.8 版本门槛速查表

| 组件 | Java 21 基线（当前） | Java 25 最低要求 | 建议目标 | 阻塞级别 |
|---|---|---|---|---|
| JDK | 21 | 25 | 25 | — |
| Maven | 3.9.11 | 3.9.x | 3.9.11+ | ✅ 已满足 |
| maven-compiler-plugin | 3.14.0 | 3.13.0 | 3.16.0 | ✅ 已满足 |
| maven-surefire-plugin | 3.5.6 | 3.5.x | 3.6.1 | ✅ 已满足 |
| **jacoco** | 0.8.13 | **0.8.14** | 0.8.16 | 🔴 必须升 |
| **Kotlin** | 1.9.25 | **2.3.0** | 2.3.21 | 🔴 必须升（破坏性） |
| **Mockito** | 5.18.0 | **5.20.0** | 5.24.0 | 🔴 必须升 |
| ASM（间接） | — | 9.9 | 9.11.1 | 随上述组件 |
| maven-bundle-plugin | 6.2.0 | 6.2.0 | 6.2.0 | 🟡 需实测 |
| maven-javadoc-plugin | 3.12.0 | 3.12.0 | 3.12.0 | ✅ 已满足 |

---

## 4. 最大的坑：Kotlin 1.9.25 → 2.3.x 迁移

`jna-wintun` 模块是 Kotlin + Java 混编，Kotlin **1.9 无法生成 Java 25 字节码**（上限 21），这是唯一的硬性阻塞。而 1.9 → 2.3 是跨大版本，涉及 **K2 编译器**切换。

### 4.1 涉及文件

```
jna-wintun/src/main/kotlin/info/skyblond/jna/wintun/Models.kt
jna-wintun/src/main/kotlin/info/skyblond/jna/wintun/WintunLib.kt
jna-wintun/src/main/kotlin/info/skyblond/jna/wintun/WintunSession.kt
jna-wintun/src/main/kotlin/info/skyblond/jna/wintun/WintunAdapter.kt
jna-wintun/src/main/kotlin/info/skyblond/jna/iphlp/ExtendedIPHlpAPI.kt
jna-wintun/src/test/kotlin/info/skyblond/jna/WintunPingDemo.kt
```

### 4.2 已知破坏性变更

**（a）接口默认方法生成方式变了（Kotlin 2.2.0+）**

> Kotlin 2.2.0 起，接口中声明的函数默认编译为 **JVM default method**，
> 由新的稳定选项 `-jvm-default` 控制（取代已废弃的 `-Xjvm-default`）：
> - `enable`（默认）：生成 default 实现 + 兼容桥接 + `DefaultImpls` 类 —— **保持与旧版本的二进制兼容**
> - `no-compatibility`：只生成 default 实现，不生成桥接
> - `disable`：等同 2.2.0 之前的行为

若 `Models.kt` 等文件里有带实现的 interface，需确认默认 `enable` 模式满足需求。本项目 Kotlin 代码量小，预期影响有限，但要检查是否有 Java 侧实现 Kotlin 接口的情况。

**（b）`-language-version 1.8` 支持被移除（Kotlin 2.3.0）**

> Kotlin 2.3.0 起编译器不再支持 `-language-version=1.8`；非 JVM 平台上连 `1.9` 也不支持。

本模块未显式设置 `languageVersion`，预期无影响。

**（c）K2 编译器的类型推断更严格**

1.9（K1）能过的代码，K2 可能报 smart-cast / 可空性 / 泛型推断错误。需逐个修。

**（d）Ant 构建支持被移除（Kotlin 2.3.0）** —— 本项目用 Maven，无影响。

### 4.3 迁移配置

```xml
<!-- 根 pom.xml -->
<kotlin.version>2.3.21</kotlin.version>

<!-- jna-wintun/pom.xml -->
<plugin>
    <groupId>org.jetbrains.kotlin</groupId>
    <artifactId>kotlin-maven-plugin</artifactId>
    <version>${kotlin.version}</version>
    <configuration>
        <jvmTarget>${java.version}</jvmTarget>
        <args>
            <!-- 如遇 K2 严格推断报错，可临时退回旧行为逐文件迁移 -->
            <!-- <arg>-language-version=2.0</arg> -->
        </args>
        <sourceDirs>
            <sourceDir>${project.basedir}/src/main/kotlin</sourceDir>
            <sourceDir>${project.basedir}/src/main/java</sourceDir>
        </sourceDirs>
    </configuration>
    ...
</plugin>
```

> ⚠️ `<jvmTarget>` **必须显式指定**。本轮改造前该配置缺失，Kotlin 默认编译到 JVM 1.8 字节码
> —— 与同模块 Java 代码的 21 字节码混在一个 jar 里，是隐蔽的不一致。现已改为 `${java.version}`。

### 4.4 降级备选方案

如果 Kotlin 2.3 迁移工作量过大，**可以让 `jna-wintun` 单独停在低版本**：

```xml
<!-- jna-wintun/pom.xml 覆盖父属性 -->
<properties>
    <java.version>21</java.version>   <!-- 仅本模块编译到 21 -->
</properties>
```

Java 25 的 JVM 完全能加载 major 65 的 class，其余模块照常升到 25。
代价是 jar 内字节码级别不统一（`jar-with-dependencies` 里会混有 65 和 69 的 class），功能上无问题。

> `jna-wintun` 是 Windows TUN 适配器封装，只在 Windows 上跑；
> 若该功能非核心路径，这是成本最低的过渡方案。

---

## 5. JDK 22 → 25 运行时行为变更（本项目实测影响面）

编译通过 ≠ 运行正常。以下按**对本项目的实际影响**排序。

### 5.1 🔴 JEP 472：准备限制 JNI 的使用（Java 24）

**这是本项目最大的运行时风险。**

从 JDK 24 起，若未显式声明允许原生访问，JVM 会打印警告；**未来版本会直接抛 `IllegalCallerException`**。

本项目**四处**依赖 JNI：

| 模块 | JNI 载体 | 具体位置 |
|---|---|---|
| `ios17-server` | JNA → libc / iphlpapi | `MacTunDevice.java:41` `Native.load(Platform.C_LIBRARY_NAME, DarwinNative.class)`；`WinTunDevice.java` |
| `jna-wintun` | JNA → wintun.dll / iphlpapi | `WintunLib.kt`、`ExtendedIPHlpAPI.kt`、`MibIPInterfaceRow.java` 等全模块 |
| `ios` | usb4java → libusb | `UsbAdapter.java`、`IosDevice.java`、`screencapture/usb/{USBUtil,LibUSBUtil,ListDevices}.java` |
| `usbmuxd` | junixsocket → 本地 socket | `MuxdClient.java`、`muxdMessage/Stream.java` |

**必须添加 JVM 启动参数：**

```bash
# 允许所有未命名模块的原生访问（最省事）
java --enable-native-access=ALL-UNNAMED -jar java-idb-jar-with-dependencies.jar

# 或逐个放行（更严格，Java 25 支持按模块列举）
java --enable-native-access=java.base,ALL-UNNAMED -jar ...
```

**需要落地到 3 个地方：**

1. **`java-idb` 的启动脚本 / 文档** —— 本仓库目前**没有任何启动脚本**，`Main-Class` 只写在 assembly-plugin 配置里。建议新建 `bin/idb` 包装脚本统一注入参数。

2. **`ios17-server` 同上**（`Main-Class: com.xiao.ios17.server.Main`）

3. **surefire 配置**（否则测试阶段就报警告）：

```xml
<!-- 根 pom.xml 的 pluginManagement -->
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>${maven-surefire-plugin.version}</version>
    <configuration>
        <skipTests>${skipTests}</skipTests>
        <argLine>--enable-native-access=ALL-UNNAMED</argLine>
        <excludes>
            <exclude>**/*ITCase.java</exclude>
        </excludes>
    </configuration>
</plugin>
```

> ⚠️ 若同时启用 jacoco profile，jacoco 也会设置 `argLine`。
> 需用 `@{argLine}` 占位符串联，避免相互覆盖：
> ```xml
> <argLine>@{argLine} --enable-native-access=ALL-UNNAMED</argLine>
> ```

> 📌 **注意**：`--enable-native-access` **只能**通过命令行传，无法写进 jar 的 MANIFEST。
> 所以 `jar-with-dependencies` 的产物必须由外部脚本或调用方负责加参数。

### 5.2 🟡 JEP 471 / 498：`sun.misc.Unsafe` 内存访问方法

- **JEP 471（Java 23）**：将 `sun.misc.Unsafe` 的内存访问方法标记为**待移除**的废弃 API
- **JEP 498（Java 24）**：调用这些方法时**打印警告**

```
WARNING: A terminally deprecated method in sun.misc.Unsafe has been called
WARNING: sun.misc.Unsafe::allocateMemory has been called by io.netty.util.internal.PlatformDependent0
WARNING: Please consider reporting this to the maintainers of io.netty.util.internal.PlatformDependent0
WARNING: sun.misc.Unsafe::allocateMemory will be removed in a future release
```

**本项目影响面**：

- ✅ 项目自身代码**零处**直接使用 `sun.misc.Unsafe`（已全仓扫描确认）
- ⚠️ **Netty 4.1.x 会触发** —— `ios` 模块有 5 个文件 `import io.netty.*`，Netty 的 `PlatformDependent0` 大量使用 Unsafe 做直接内存分配

**处置建议：**

1. **短期**：忽略警告，或用 `-XX:-ShowUnsafeDeprecatedWarnings`（Java 24+）抑制
2. **中期**：Netty 4.1.x 高版本已逐步迁移到 VarHandle / FFM。保持 netty 在 **4.1.x 最新补丁版**
3. **长期**：Netty 5.x 才彻底摆脱 Unsafe，但 API 破坏性大，**不建议**在本项目跟进

> 同类风险库：`javolution 6.0.0` 也重度使用 Unsafe —— 但**本轮已移除**，风险已消除。

### 5.3 🟢 JEP 486：永久禁用 Security Manager（Java 24）

`System.setSecurityManager()` 现在无条件抛 `UnsupportedOperationException`。

✅ **本项目零处使用**（已全仓扫描确认），无影响。

若将来引入的第三方库调用它，用 `-Djava.security.manager=allow` 也无法恢复（24 起该开关已失效），只能升级库。

### 5.4 🟢 JEP 519：紧凑对象头（Java 25，产品特性但默认关闭）

已核实官方 JEP 原文：

> **Non-Goals**: It is not a goal to make compact object headers be the default object-header layout.

即 Java 25 中它从实验特性转正，但**仍需手动开启**：

```bash
java -XX:+UseCompactObjectHeaders -jar ...
```

对本项目（长驻进程 + 大量 plist/协议对象）可带来 10~20% 堆占用下降，**建议实测**。

> ⚠️ 开启前需确认 JNA / usb4java / junixsocket 等原生库不依赖对象内存布局。
> JNA 的 `Structure` 类会按字段布局映射到 C struct —— 理论上 JNA 通过反射读字段而非硬编码 offset，
> 但**必须在真实设备上回归 TUN 与 USB 通路**后再上线。
>
> 相关后续：**JEP 534「Compact Object Headers by Default」** 已在规划中，未来某版本会默认开启。

### 5.5 🟢 JEP 496：量子抗性加密（ML-KEM，Java 24）

Java 24 起 `SunJCE` 默认启用 ML-KEM 后量子密钥封装。

本项目用 BouncyCastle 做 SRP / 配对加密，**不走 JDK 的 KEM 路径**，预期无影响。但若升级 BouncyCastle 后配对异常，此项是排查方向之一。

### 5.6 其他值得知道的 Java 25 特性（非阻塞）

| JEP | 内容 | 对本项目 |
|---|---|---|
| 511 | Module Import Declarations（正式） | 新语法，不用则无影响 |
| 512 | Compact Source Files & Instance Main Methods（正式） | 新语法，不用则无影响 |
| 513 | Flexible Constructor Bodies（正式） | `super()` 前可有语句，向后兼容 |
| 506 | Scoped Values（正式） | 可选替代 ThreadLocal |
| 510 | Key Derivation Function API（正式） | 可选 |
| 514 / 515 | AOT 命令行人体工学 / AOT 方法剖析（Project Leyden） | **启动提速**，对 CLI 工具（`java-idb`）有实际收益，建议试 `-XX:CacheDataStore` |
| 503 | 移除 32 位 x86 端口 | 本机 arm64，无影响 |
| 518 / 520 | JFR 协作采样 / 方法计时与追踪 | 排查设备连接问题时有用 |
| 521 | Generational Shenandoah（产品特性） | GC 可选项 |

> ⚠️ JEP 503 移除的是 **32 位** x86 端口（不是 64 位）。JEP 501（Java 24）已将 32 位 x86 标记为待移除。

---

## 6. 验证清单

### 6.1 编译与字节码

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
mvn -v                                        # Java version: 25.x
mvn clean install -DskipTests                 # BUILD SUCCESS，且无 WARNING
```

**字节码版本必须全部为 69：**

```bash
cd /path/to/java-ios
for m in dd-plist usbmuxd lockdown ios java-idb jna-wintun ios17-server; do
  find $m/target/classes -name "*.class" 2>/dev/null | while read f; do
    printf "%d\n" "0x$(xxd -p -l1 -s7 "$f")"
  done
done | sort | uniq -c
# 期望输出：只有一行 "NNN 69"
# 若同时出现 65，说明有模块没跟上（检查该模块是否漏了 <parent>，
# 或 jna-wintun 是否走了第 4.4 节的降级方案）
```

**产物清单核对：**

```bash
ls -la */target/*.jar
# 期望 11 个 jar：
#   dd-plist-1.29.jar / -sources.jar / -javadoc.jar
#   usbmuxd-1.0.0.jar   lockdown-1.0.jar   ios-1.0.jar
#   java-idb.jar / -jar-with-dependencies.jar
#   jna-wintun-1.0.jar
#   ios17-server.jar / -jar-with-dependencies.jar
```

**OSGi manifest（dd-plist 专项，见 3.7）：**

```bash
unzip -p dd-plist/target/dd-plist-1.29.jar META-INF/MANIFEST.MF | grep -E "Build-Jdk-Spec|Require-Capability|Tool"
# 期望 Build-Jdk-Spec: 25，version=25
```

**原生依赖打包完整性：**

```bash
unzip -l java-idb/target/java-idb-jar-with-dependencies.jar | grep -E "org/osgi/framework/Version.class"
# 期望命中 —— 验证第 0.4(b) 节的显式声明生效
```

### 6.2 警告扫描（关键）

```bash
mvn clean install -DskipTests 2>&1 | grep -E "^\[WARNING\]|^\[ERROR\]" | sort -u
```

**必须为空的三类警告**（本轮 Java 21 改造已消除，升级后若复现说明配置回退了）：

| 警告 | 含义 |
|---|---|
| `'build.plugins.plugin.version' ... is missing` | 有子模块自己写了插件却没版本号 |
| `system modules path not set in conjunction with -source NN` | 用了 `<source>` 而非 `<release>`，跨版本编译会误用当前 JDK 的 API |
| `Using platform encoding ... build is platform dependent` | 缺 `project.build.sourceEncoding` |

**允许存在的警告**（既有代码质量问题，与 JDK 无关）：
- `dd-plist` 的 javadoc `no comment` / `use of default constructor`
- `NSArray.java` 的 `unchecked conversion`
- `PropertyListParser.java` 的 `deprecated item is not annotated with @Deprecated`

### 6.3 测试

⚠️ **重要前提**：本仓库测试**默认全部跳过**（根 pom `<skipTests>true</skipTests>`），且实测存在两类历史问题：

1. **`dd-plist` 测试必然失败** —— 依赖 `test-files/*.plist` 测试固件目录，该目录**从未提交进本仓库**（vendored 时被剥离）。报错形如：
   ```
   java.nio.file.NoSuchFileException: test-files/test1.plist
   ```
   这与 JDK 版本**无关**，是既有状态。

2. **`usbmuxd` 的 `PairRecordTest` 必然失败** —— 依赖真实设备配对记录
   `usbmuxd/src/test/resources/record/d89902fc....plist`，同样未提交。

3. **`ios` 模块的多数测试是真机集成测试**（97 个测试源文件），需要连接 iOS 设备，
   在 CI / 无设备环境下会**长时间挂起**。实测 `-DskipTests=false` 全量跑会超时（>15 分钟）。

**因此推荐的验证策略：**

```bash
# 只验证测试基础设施（surefire + TestNG/JUnit + Mockito）能否正常装载，
# 不要全量跑
mvn -B test -DskipTests=false -pl usbmuxd -Dmaven.test.failure.ignore=true
# 期望：能看到 "Tests run: 5, Failures: 1" —— 那 1 个失败是缺 plist 文件，
# 只要 surefire 能正常发现并执行 TestNG 用例，就说明测试栈 OK

# Mockito 专项（验证 ByteBuddy 是否支持 Java 25）
mvn -B test -DskipTests=false -pl usbmuxd -Dtest='*Mock*' -Dmaven.test.failure.ignore=true
```

若 Mockito 报 ByteBuddy 不支持 Java 25，按第 3.5 节升级，或临时加
`-Dnet.bytebuddy.experimental=true`。

### 6.4 真机功能回归（**不可跳过**）

编译和单测都无法覆盖原生通路。以下必须在真实 iOS 设备上验证：

| 优先级 | 功能 | 涉及模块 | 关联风险 |
|---|---|---|---|
| 🔴 P0 | usbmuxd 连接 / 设备枚举 | `usbmuxd` | junixsocket JNI（JEP 472） |
| 🔴 P0 | 设备配对（pairing） | `lockdown`、`ios` | BouncyCastle 升级 + `org.osgi.framework.Version` 版本比较 |
| 🔴 P0 | 开发者镜像挂载（ImageMount） | `ios`、`java-idb` | `Version` 比较逻辑 |
| 🔴 P0 | XCUITest 运行 | `ios` | `XCTestRunner` / `XCTestRunner17` 的 `Version` 分支 |
| 🟡 P1 | 屏幕捕获 / USB 通路 | `ios` | usb4java JNI（JEP 472） |
| 🟡 P1 | TUN 设备（macOS / Windows） | `ios17-server`、`jna-wintun` | JNA JNI（JEP 472）+ **Kotlin 2.3 迁移** |
| 🟢 P2 | instruments / DTX 协议 | `ios` | Netty + json-simple（JEP 498 警告） |

**特别关注 `org.osgi.framework.Version` 的比较逻辑** —— 它决定了 iOS 17 前后走哪条代码路径（`XCTestRunner` vs `XCTestRunner17`）。本轮把 OSGi 从传递依赖的 4.3.1 换成了显式的 6.0.0，虽然 `Version` 类 API 稳定，但仍需用真实设备验证版本分支正确。

### 6.5 运行时参数验证

```bash
java --enable-native-access=ALL-UNNAMED -jar java-idb/target/java-idb-jar-with-dependencies.jar <子命令>
# 观察：不应出现 "restricted method" / "IllegalCallerException" 相关警告

# 确认 Unsafe 警告来源
java -jar ... 2>&1 | grep -i "sun.misc.Unsafe" | head
# 若出现，记录是哪个库触发的（预期是 io.netty）
```

---

## 7. 回滚方案

### 7.1 Git 层面

```bash
# 查看升级提交
git log --oneline -10

# 整体回滚到 Java 21 基线
git revert <java25-commit>
# 或
git reset --hard bc92e28      # "update to java 21" 基线提交
```

### 7.2 pom 层面（最小回滚）

只需改回一个属性：

```diff
- <java.version>25</java.version>
+ <java.version>21</java.version>
```

**但要注意**：如果同时升级了 Kotlin 到 2.3.x，**Kotlin 版本不能简单回滚到 1.9.25** —— 2.x 编译器可能已对源码做了适配修改（K2 严格推断的修复在 1.9 下未必能编译）。回滚 Kotlin 前需确认源码未被 2.x 专属语法污染。

保险做法：升级 Kotlin 与升级 Java **分两次提交**，便于独立回滚。

### 7.3 JDK 层面（不改代码，只切运行时）

Java 25 的 JVM 能加载 Java 21 字节码。若只想先用 JDK 25 **运行**而不重新编译：

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
java --enable-native-access=ALL-UNNAMED -jar java-idb-jar-with-dependencies.jar
```

产物仍是 major 65，但跑在 25 的 JVM 上。这是风险最低的灰度方式，建议**先做这一步**验证 JEP 472 / 498 的实际表现，再决定是否重新编译到 69。

---

## 8. 推荐执行顺序

```
┌─ 阶段 1：低风险灰度（不改任何代码）──────────────────────┐
│ 1. 安装 JDK 25                                          │
│ 2. 用 JDK 25 的 JVM 运行现有的 Java 21 产物             │
│    + --enable-native-access=ALL-UNNAMED                 │
│ 3. 记录所有 WARNING（JNI / Unsafe / 其他）              │
│ 4. 真机回归 P0 功能                                     │
└──────────────────────────────────────────────────────────┘
              ↓ 通过则继续
┌─ 阶段 2：Kotlin 单独升级（与 Java 版本解耦）────────────┐
│ 5. kotlin.version: 1.9.25 → 2.3.21                      │
│    jvmTarget 仍保持 21                                   │
│ 6. 修 K2 编译器报的错，单独提交                         │
│ 7. 验证 jna-wintun 产物                                  │
└──────────────────────────────────────────────────────────┘
              ↓ 通过则继续
┌─ 阶段 3：切 Java 25 ────────────────────────────────────┐
│ 8. java.version: 21 → 25（一处）                        │
│ 9. 升插件：jacoco 0.8.16、compiler 3.16.0、             │
│    surefire 3.6.1、jar 3.5.1 等                          │
│10. 升依赖：mockito 5.24.0、netty 最新 4.1.x             │
│11. surefire 加 argLine --enable-native-access           │
│12. mvn clean install -DskipTests → 校验 major=69        │
│13. 实测 dd-plist OSGi manifest（第 3.7 节）             │
│14. 更新 .idea（或 IDEA 里 Reload Maven）                │
│15. 单独提交                                             │
└──────────────────────────────────────────────────────────┘
              ↓ 通过则继续
┌─ 阶段 4：加固 ──────────────────────────────────────────┐
│16. 建 bin/ 启动脚本，固化 JVM 参数                      │
│17. 可选依赖升级：bouncycastle / jna / logback           │
│    —— 每升一个跑一轮真机回归，独立提交                  │
│18. 可选：试 -XX:+UseCompactObjectHeaders                │
│19. 可选：试 AOT（JEP 514/515）提升 CLI 启动速度         │
└──────────────────────────────────────────────────────────┘
```

**为什么 Kotlin 要单独一阶段**：它是唯一的硬性阻塞项，也是唯一有破坏性的升级。把它和 Java 版本切换绑在一起，一旦出问题无法定位是 K2 编译器还是 JDK 25 导致的。

---

## 9. 待确认事项（已更新为实测结论）

以下条目在初版文档编写时无法验证，**升级执行时已逐条实测**：

| # | 事项 | 结论 |
|---|---|---|
| 1 | `maven-bundle-plugin 6.2.0`（bnd 7.4.0）能否解析 major 69 | ✅ **可以**。manifest 正确输出 `Build-Jdk-Spec: 25`、`Require-Capability: osgi.ee ... version=25`，第 3.7 节的兜底方案**未使用** |
| 2 | Kotlin 2.3.x 的 `kotlin-maven-plugin` 在 JDK 25 上是否稳定 | ✅ **稳定**。`jna-wintun` 编译耗时 1.0s，无错误 |
| 3 | `jna-wintun` 的 Kotlin 源码能否通过 K2 编译器 | ✅ **通过**，但需修 1 处：`WintunAdapter.kt` 的 `when(InetAddress)` 缺兵底分支（KTLC-366，language version 2.4 会升级为错误）。已补 `else` 分支。另余 5 条 `Redundant call of conversion method` 纯 lint 警告，**有意不修**（Windows-only 原生互操作代码，无法在此环境测试，改动零收益有风险） |
| 4 | Netty 在 Java 25 上的 Unsafe 警告 | ⚠️ **未触发**。`java-idb devices` 路径不加载 netty，stderr 无 Unsafe 警告。需跑 instruments/DTX 通路才能观察 |
| 5 | `--enable-native-access` 在 Java 25 是警告还是报错 | ✅ **仍为警告**（非异常）。实测输出：`WARNING: A restricted method in java.lang.System has been called` / `System::loadLibrary has been called by org.newsclub.net.unix.NativeLibraryLoader` / `Restricted methods will be blocked in a future release`。加上参数后完全消失 |
| 6 | `javastruct`（本地 `SNAPSHOT-1.0`）在 Java 25 下的表现 | 🟡 **编译/打包通过**，但运行期结构体序列化需真机验证 usbmuxd 通路 |
| 7 | `json-simple 1.1.1`（2012 年） | 🟡 **编译通过**，运行期需覆盖 instruments/DTX 通路 |
| 8 | 第 3 节各版本号 | ✅ 19 个目标版本已逐个验证在 Maven Central 存在（HTTP 200） |
| 9 | `logback 1.5.x → 1.6.x` 兼容性 | ⏸️ **本轮未升**，logback 保持 1.5.18。日志输出实测正常（`java-idb devices` 有 DEBUG 日志输出） |

**图例**：✅ 已验证通过　⚠️ 部分验证　🟡 仅编译验证，运行期待真机回归　⏸️ 本轮未执行

---

## 10. 一页速查

> 本节是**通用模板**。Java 25 升级已按此流程执行完毕（实际数据见第 11 节）。
> 下一次升级（如 25 → 29）可直接复用，只需把版本号换成当时的目标值。

```bash
# ── 升级前 ─────────────────────────────────────────────
brew install --cask zulu@25
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
git checkout -b feat/java25
git tag pre-java25-backup            # 打回滚标签

# ── 改 pom（根 pom.xml，共 4 处）───────────────────────
#   <java.version>21</java.version>          → 25
#   <kotlin.version>1.9.25</kotlin.version>  → 2.3.21
#   <jacoco-maven-plugin.version>0.8.13</…>  → 0.8.16
#   <mockito.version>5.18.0</mockito.version>→ 5.24.0
#   （插件版本按第 2 节步骤 2 一并上调）

# ── surefire 加原生访问参数（根 pom pluginManagement）──
#   <argLine>--enable-native-access=ALL-UNNAMED</argLine>

# ── 构建 ───────────────────────────────────────────────
mvn clean install -DskipTests

# ── 校验：必须只输出 69 ────────────────────────────────
for m in dd-plist usbmuxd lockdown ios java-idb jna-wintun ios17-server; do
  find $m/target/classes -name '*.class' | while read f; do
    printf '%d\n' "0x$(xxd -p -l1 -s7 "$f")"; done
done | sort -u

# ── 校验：警告必须为空 ─────────────────────────────────
mvn clean install -DskipTests 2>&1 | grep -E '^\[WARNING\]' \
  | grep -E 'plugin.version|system modules path|platform encoding'

# ── 校验：dd-plist OSGi manifest ───────────────────────
unzip -p dd-plist/target/dd-plist-1.29.jar META-INF/MANIFEST.MF \
  | grep -E 'Build-Jdk-Spec|Require-Capability'

# ── 校验：运行时无 JNI 报错 ────────────────────────────
java --enable-native-access=ALL-UNNAMED \
     -jar java-idb/target/java-idb-jar-with-dependencies.jar --help

# ── 最后：真机回归 P0（usbmuxd / 配对 / ImageMount / XCUITest）
```

---

## 11. 执行记录（2026-11-22 实际完成）

本节记录 Java 25 升级的**真实执行过程与验证数据**，供回溯。

### 11.1 环境

```
JDK    : Microsoft OpenJDK 25.0.5.1 (arm64)
         /Library/Java/JavaVirtualMachines/microsoft-25.jdk/Contents/Home
Maven  : 3.9.11
分支   : feat/java25
回滚标签: pre-java25-backup
```

### 11.2 分阶段提交

按第 8 节的阶段划分执行，**Kotlin 与 Java 版本切换分开提交**：

| 提交 | 内容 |
|---|---|
| `bc92e28` | Java 21 基线（上一轮） |
| `aca61b4` | clean code（上一轮） |
| `eb2cd65` | **阶段 2**：Kotlin 1.9.25 → 2.3.21，`jvmTarget` 暂留 21 |
| （本轮） | **阶段 3**：`java.version` 21 → 25 + 插件/依赖上调 + surefire argLine |

> 阶段 1（用 JDK 25 跑 Java 21 产物）已先行执行，用于采集 JEP 472 真实警告，
> 确认 Java 25 下仍为 warning 而非 exception。

### 11.3 实际改动清单

**根 `pom.xml`（唯一需改 Java 版本的文件）**

```diff
- <java.version>21</java.version>
+ <java.version>25</java.version>

- <maven-compiler-plugin.version>3.14.0</maven-compiler-plugin.version>
+ <maven-compiler-plugin.version>3.16.0</maven-compiler-plugin.version>
- <maven-surefire-plugin.version>3.5.6</maven-surefire-plugin.version>
+ <maven-surefire-plugin.version>3.6.1</maven-surefire-plugin.version>
- <maven-jar-plugin.version>3.4.2</maven-jar-plugin.version>
+ <maven-jar-plugin.version>3.5.1</maven-jar-plugin.version>
- <maven-resources-plugin.version>3.3.1</maven-resources-plugin.version>
+ <maven-resources-plugin.version>3.5.0</maven-resources-plugin.version>
- <build-helper-maven-plugin.version>3.6.0</build-helper-maven-plugin.version>
+ <build-helper-maven-plugin.version>3.8.0</build-helper-maven-plugin.version>
- <jacoco-maven-plugin.version>0.8.13</jacoco-maven-plugin.version>
+ <jacoco-maven-plugin.version>0.8.16</jacoco-maven-plugin.version>

- <kotlin.version>1.9.25</kotlin.version>
+ <kotlin.version>2.3.21</kotlin.version>
- <mockito.version>5.18.0</mockito.version>
+ <mockito.version>5.24.0</mockito.version>
```

**surefire 原生访问参数（JEP 472）** —— 新增两个属性 + argLine：

```xml
<properties>
  <!-- 默认为空；启用 jacoco profile 时由 prepare-agent 覆写 -->
  <argLine></argLine>
  <nativeAccessArg>--enable-native-access=ALL-UNNAMED</nativeAccessArg>
</properties>

<!-- pluginManagement 里的 surefire -->
<configuration>
  <skipTests>${skipTests}</skipTests>
  <argLine>@{argLine} ${nativeAccessArg}</argLine>
  <excludes><exclude>**/*ITCase.java</exclude></excludes>
</configuration>
```

> **为何需要空的 `<argLine></argLine>` 默认值**：`@{argLine}` 是 surefire 的晚期属性替换。
> jacoco profile **未启用**时该属性不存在，晚期替换会解析失败；
> 定义一个空默认值后，两种路径都能正确工作：
> - 无 jacoco：`@{argLine}` → 空 → 只剩 `--enable-native-access=ALL-UNNAMED`
> - 有 jacoco：prepare-agent 覆写为 `-javaagent:...` → 两者串联
>
> 两条路径**均已实测通过**（见 11.4 的 E/F 项）。

**源码修改（1 处）**

`jna-wintun/src/main/kotlin/info/skyblond/jna/wintun/WintunAdapter.kt`：

```kotlin
when (address) {
    is Inet4Address -> { ... }
    is Inet6Address -> { ... }
    // InetAddress 是 sealed 但非 abstract，K2 要求穷尽分支；
    // 缺此分支在 language version 2.4 会由警告升级为错误（KTLC-366）。
    else -> throw IllegalArgumentException(
        "Unsupported InetAddress implementation: ${address.javaClass.name}"
    )
}
```

**IDEA 配置**（已纳入版本控制，`.gitignore` 同步修改，见步骤 5.1）

```diff
# .gitignore
- .idea/modules.xml
- .idea/jarRepositories.xml
- .idea/compiler.xml
- .idea/libraries/
+ .idea/*
+ !.idea/misc.xml
+ !.idea/compiler.xml
  *.iws
  *.iml
  *.ipr
...
  ### Mac OS ###
  .DS_Store
- .idea                      # 这条裸规则使 !否定完全失效，必须删

# .idea/misc.xml
- languageLevel="JDK_21" project-jdk-name="zulu-21 (2)"
+ languageLevel="JDK_25" project-jdk-name="ms-25"

# .idea/compiler.xml
- <bytecodeTargetLevel target="21" />
+ <bytecodeTargetLevel target="25" />
```

> ⚠️ **实测踩到的坑：IDEA 会把 `languageLevel` 写回旧值。**
> 升级过程中 IDEA 自行重写了 `misc.xml`，结果是 `languageLevel="JDK_24"` +
> `project-jdk-name="ms-25"` —— SDK 已是 25，语言级别却停在 24，
> 会导致 IDE 把 Java 25 语法标红。已手工改回 `JDK_25`。
>
> **每次 Maven Reload 后都应回读确认这两个值**：
> ```bash
> grep -E 'languageLevel|bytecodeTargetLevel' .idea/misc.xml .idea/compiler.xml
> # 期望：languageLevel="JDK_25" 与 target="25"
> ```
>
> 另：IDEA 重写 `misc.xml` 时会**删掉文件内的 XML 注释**（`compiler.xml` 里的注释则保留了），
> 所以不要把关键说明写在 `misc.xml` 里，写进本文档。
>
> `project-jdk-name` 是机器相关值（本机为 `ms-25`）。其他开发者克隆后若 IDEA 提示
> “SDK 未定义”，在 `Project Structure → SDKs` 添加
> `/Library/Java/JavaVirtualMachines/microsoft-25.jdk/Contents/Home` 并命名为 `ms-25` 即可。
> 这比静默用错 JDK 更好 —— 宁可显式报错。

### 11.4 验证结果（全部实跑）

| # | 验证项 | 命令 | 结果 |
|---|---|---|---|
| A | 全量构建 | `mvn clean install -DskipTests` | ✅ BUILD SUCCESS，8/8 模块 |
| B | 字节码版本 | 扫描 548 个 class 的 major | ✅ **全部 69**，无 65 残留 |
| C | 产物数量 | `ls */target/*.jar` | ✅ 11 个 |
| D | OSGi manifest | `unzip -p dd-plist-1.29.jar META-INF/MANIFEST.MF` | ✅ `Build-Jdk-Spec: 25`、`version=25`、`Bnd-7.4.0` |
| E | Kotlin 字节码 | `javap -verbose WintunAdapter.class` | ✅ major=69（`jvmTarget=25` 生效） |
| F | osgi 打包完整性 | `unzip -l java-idb-*-with-dependencies.jar` | ✅ 含 `org/osgi/framework/Version.class` |
| G | 三类配置警告 | grep `plugin.version`/`system modules path`/`platform encoding` | ✅ 无匹配 |
| H | **JEP 472 不加参数** | `java -jar java-idb...jar devices` | ⚠️ 出现 restricted method 警告（junixsocket `NativeLibraryLoader`） |
| I | **JEP 472 加参数** | `java --enable-native-access=ALL-UNNAMED -jar ...` | ✅ 警告完全消失 |
| J | JEP 498 Unsafe | 同上，grep `unsafe` | ✅ 无输出（该路径未加载 netty） |
| K | surefire 无 jacoco | `mvn test -pl usbmuxd` | ✅ `Tests run: 5`，`@{argLine}` 解析为空 |
| L | surefire + jacoco | `mvn test -Pjacoco -pl usbmuxd` | ✅ 生成 `jacoco.exec`（36KB） |
| M | **jacoco 读 major 69** | `mvn jacoco:report -Pjacoco` | ✅ `Analyzed bundle 'usbmuxd' with 58 classes`，jacoco.xml 124KB |
| N | **Mockito/ByteBuddy** | `mvn test -pl java-idb -Dtest=ScreenshotCommandTest` | ✅ `Tests run: 3, Failures: 0`（含 `mockStatic`） |
| O | **`release` 真强制** | 用 JDK 21 构建 | ✅ 报 `release version 25 not supported` —— 证明不是只改了 source/target |

### 11.5 尚未完成的事项

1. 🔴 **真机回归（P0，不可跳过）** —— 编译与单测无法覆盖原生通路：
   usbmuxd 连接 / 设备配对 / ImageMount / XCUITest（见第 6.4 节表格）
2. 🟡 **`bin/` 启动脚本尚未创建** —— `--enable-native-access=ALL-UNNAMED` 目前只能手工加。
   该参数**无法写进 jar MANIFEST**，必须由外部脚本或调用方注入。
   受影响产物：`java-idb-jar-with-dependencies.jar`、`ios17-server-jar-with-dependencies.jar`
3. 🟡 **Netty 的 Unsafe 警告未观察到** —— `devices` 路径不加载 netty。
   需跑 instruments / DTX / screencapture 通路才能触发，届时确认是否需 `-XX:-ShowUnsafeDeprecatedWarnings`
4. 🟢 **可选优化未做**：`-XX:+UseCompactObjectHeaders`（JEP 519）、AOT（JEP 514/515）
5. 🟢 **本轮有意未升的依赖**（降低变量，待真机回归通过后单独提交）：
   `bouncycastle 1.81`（最新 1.87，加密库需回归配对）、`jna 5.17.0`（最新 5.19.1，原生绑定）、
   `logback 1.5.18`（最新 1.6.8，跳小版本）、`netty 4.1.141.Final`

### 11.6 回滚

```bash
git checkout pre-java25-backup        # 回到 Java 21 基线
# 或只回滚 Java 版本（保留 Kotlin 2.3.21）：
#   根 pom <java.version>25</java.version> → 21，重新 mvn clean install
```

> 注意：回滚 `java.version` 到 21 后，**构建必须用 JDK 21**。
> 用 JDK 25 构建 `<release>21</release>` 是可行的（向下交叉编译），反之不行。

---

## 附录 A：本次 Java 21 基线的完整依赖变更

供追溯。左列为改造前，右列为改造后。

### 插件

| 插件 | 改造前 | 改造后 |
|---|---|---|
| maven-compiler-plugin | 3.8.0（根/ios）、3.8.1（dd-plist） | **3.14.0** |
| maven-surefire-plugin | 2.22.0 | **3.5.6** |
| maven-javadoc-plugin | 3.11.1 | **3.12.0** |
| maven-jar-plugin | 3.2.0 | **3.4.2** |
| maven-resources-plugin | *（未声明版本）* | **3.3.1** |
| build-helper-maven-plugin | *（未声明版本）* | **3.6.0** |
| **maven-bundle-plugin** | **2.4.0**（2013 年，读不懂 Java 21 class） | **6.2.0**（bnd 7.4.0） |
| jacoco-maven-plugin | 0.8.11 | **0.8.13** |
| maven-assembly-plugin | 3.7.1 | 3.7.1（不变） |
| maven-antrun-plugin | 3.1.0 | 3.1.0（不变） |

### 编译配置

| 项 | 改造前 | 改造后 |
|---|---|---|
| 根 pom | `<source>21.0</source><target>21.0</target>`（写法不规范） | `<release>${java.version}</release>` |
| `ios` | `<source>21.0</source><target>21.0</target>` | 继承父 `<release>` |
| **`java-idb`** | **`<source>17</source><target>17</target>`**（唯一掉队模块） | **继承父 `<release>` = 21** |
| `dd-plist` javadoc | `<source>17</source>` | `<source>${java.version}</source>` |
| `dd-plist`/`usbmuxd`/`ios17-server`/`jna-wintun` | 各自硬编码 `maven.compiler.*=21` | 全部继承根 pom |
| `ios`/`java-idb` | **无 `<parent>`** | **已补 `<parent>`** |
| **`jna-wintun` Kotlin** | **未设 `<jvmTarget>`**（默认编译到 JVM 1.8） | **`<jvmTarget>${java.version}</jvmTarget>`** |

### 依赖

| 依赖 | 改造前 | 改造后 |
|---|---|---|
| netty-all | 4.1.118.Final | **4.1.141.Final** |
| bouncycastle（4 个 artifact） | 1.79 | **1.81** |
| guava | 33.0.0-jre | **33.5.0-jre** |
| commons-io | 2.15.1 | **2.18.0** |
| commons-codec | 1.17.2 / 1.16.1（不一致） | **1.18.0**（统一） |
| gson | 2.11.0 / 2.10.1（不一致） | **2.13.1**（统一） |
| logback | 1.5.16 / 1.5.13（不一致） | **1.5.18**（统一） |
| slf4j-api | 2.0.16 / 2.0.13（不一致） | **2.0.17**（统一） |
| httpclient5 | 5.3.1 | **5.4.3** |
| jmdns | 3.5.8 | **3.6.1** |
| **jna / jna-platform** | **5.12.1** | **5.17.0** |
| **junixsocket-core** | **2.9.1** | **2.10.1** |
| kotlin（stdlib + plugin） | 1.9.23 | **1.9.25** |
| testng | 7.10.1 | **7.11.0** |
| mockito-core | 5.17.0 | **5.18.0** |
| jetbrains annotations | 24.1.0 | **26.0.2** |
| picocli | 4.7.6 | **4.7.7** |
| jansi | 2.4.0 | **2.4.1** |
| junit-jupiter | 5.9.2 | **5.12.2** |
| hamcrest | 2.2 | **3.0** |
| **javolution-core-java** | **6.0.0** | **已移除**（无代码引用；改显式声明 `org.osgi.core`） |
| **org.osgi.core** | *（仅经 javolution 传递 4.3.1）* | **6.0.0 显式声明于 `ios`** |

### IDEA 配置

| 文件 | 改动 |
|---|---|
| `.idea/compiler.xml` | 删除 `ios-tools`（`target=17`、`options=-parameters`）—— 该模块从未存在；删除幽灵模块 `java-ios (1)`/`(2)`；`bytecodeTargetLevel` 简化为单一 `target` 属性 |
| `.idea/misc.xml` | 无改动（原已是 `languageLevel="JDK_21"`） |
| `.gitignore` | 当时 `.idea/` 整体被忽略，上述两个文件仅影响本地；**后续已改为部分跟踪**，见第 2.5 节与第 11.3 节 |

### 构建结果

改造前后均为 `BUILD SUCCESS`，8 个 reactor 模块全通过，产出 11 个 jar。

- 全仓 548 个 class 文件，major version **全部为 65**（Java 21），无遗漏
- Maven 自身的 3 类配置警告全部消除
- `dd-plist` 构建耗时从 5:01 min 降至 2.3 s（前者是 maven-bundle-plugin 6.2.0 首次下载依赖的一次性开销）

---

## 附录 B：参考资料

**官方 JEP 索引**（本文档的 JEP 清单均逐条核对自这些页面）
- Java 25: https://openjdk.org/projects/jdk/25/
- Java 24: https://openjdk.org/projects/jdk/24/
- Java 23: https://openjdk.org/projects/jdk/23/
- Java 22: https://openjdk.org/projects/jdk/22/

**关键 JEP**
- JEP 472 Prepare to Restrict the Use of JNI — https://openjdk.org/jeps/472
- JEP 498 Warn upon Use of Memory-Access Methods in sun.misc.Unsafe — https://openjdk.org/jeps/498
- JEP 471 Deprecate the Memory-Access Methods in sun.misc.Unsafe for Removal — https://openjdk.org/jeps/471
- JEP 486 Permanently Disable the Security Manager — https://openjdk.org/jeps/486
- JEP 519 Compact Object Headers — https://openjdk.org/jeps/519

**工具链 changelog**
- JaCoCo Change History — https://www.jacoco.org/jacoco/trunk/doc/changes.html
- Kotlin 2.3.0 What's New（含 "Kotlin/JVM: Support for Java 25"）— https://kotlinlang.org/docs/whatsnew23.html
- Kotlin 2.2.0 What's New（接口默认方法生成变更）— https://kotlinlang.org/docs/whatsnew22.html
- Kotlin 兼容性指南 — https://kotlinlang.org/docs/compatibility-guide-23.html

**版本查询**
```bash
# 查某构件的全部版本
curl -s https://repo1.maven.org/maven2/<group以/分隔>/<artifact>/maven-metadata.xml \
  | grep -oE '<version>[^<]+</version>' | sed 's/<[^>]*>//g' | tail -10

# 查最新稳定版
curl -s https://repo1.maven.org/maven2/<group以/分隔>/<artifact>/maven-metadata.xml \
  | grep -E '<release>|<latest>'

# 验证某版本是否存在（200 = 存在）
curl -s -o /dev/null -w '%{http_code}\n' \
  https://repo1.maven.org/maven2/<group以/分隔>/<artifact>/<version>/<artifact>-<version>.pom
```
