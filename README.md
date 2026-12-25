<p align="center">
  <img src="docs/images/app-logo.webp" alt="Alogin Logo" width="160">
</p>

<h1 align="center">Alogin</h1>

一款支持 Android 和 Windows 的校园网认证助手，用于完成认证，并查看网络与账号状态。

Android 客户端及其 Gradle 工程、发布脚本和版本说明位于 `android/`，使用 Android Studio 时打开该目录。

Windows 原生客户端采用 Rust + Slint，支持 Windows 10/11 x64，提供托盘、多账号加密保存、校园网认证与登录维持。下载、构建与功能范围见 [Windows 客户端说明](windows/README.md)。

官网：[https://steins.top/alogin/](https://steins.top/alogin/)

## 功能

- 一键认证：保存账号和密码后，可在目标 Wi-Fi 上发起认证。
- 多账号管理：支持保存多个账号、切换登录账号、修改密码和删除已保存账号。
- 启动时自动登录：可在软件设置中开启，启动应用后在满足登录条件时尝试认证，默认关闭。
- 认证门户适配：保留 Eportal、WLGN 的探测顺序。跳转到 LGN 登录页或两个旧入口均不可用时，探测 LGN，并按目标 Wi-Fi 缓存已核验的接口。Eportal 登录 IP 从门户状态接口获取，接口不可用时读取门户首页；没有有效 IP 时停止登录，不使用本机网卡地址替代。LGN 登录需要门户返回有效的 IPv4 和 IPv6，提交后再次确认在线状态。
- 目标 Wi-Fi 管理：支持手动添加、删除或扫描附近 Wi-Fi 后加入目标列表。
- 网络状态：显示当前连接的 Wi-Fi、设备 IP 地址和认证状态；网络切换后会自动刷新。
- 账号概览：认证成功后可查看账号、流量、余额及关联设备信息。
- 设备管理：可在服务端支持时使关联设备下线。
- 无感知登录：查看和切换校园网无感知状态，查询、添加及解除设备绑定；最多保留 3 台，满额添加前会提示由校园网替换最早记录的设备。
- 外观设置：支持跟随系统、浅色和深色主题。
- 调试与更新：提供默认关闭的可选 HTTP 请求日志，可在“关于应用”页检查更新并查看更新说明。

## 下载与安装

前往 [GitHub Releases](https://github.com/LeiSteins/alogin/releases) 下载最新版本的 `alogin-v<版本号>.apk`，然后在 Android 设备上打开 APK 并按提示完成安装。若系统阻止安装，请根据提示允许当前下载来源安装未知应用。

Windows 请下载标题为 **Alogin Windows** 的 Release 中的 `alogin-windows-v<版本号>-x64.zip`，
或使用[服务器下载 v0.0.3](https://aloginupdate.steins.top/windows/alogin-windows-v0.0.3-x64.zip)。
解压到固定目录后运行 `alogin-windows.exe`；更新前从托盘“退出”，再覆盖程序文件。
账号和设置保存在 `%LOCALAPPDATA%\Alogin\`。Windows 与 Android 独立版本，下载时请核对平台。

## 使用方法

1. 打开主页面右上角的“账号管理”，点击“添加账号”，填写认证账号和密码后选择“保存并使用”。
2. 在“设置 → 目标网络”中添加可使用校园网登录的 Wi-Fi；也可以扫描附近网络后选择加入。
3. 连接已配置的目标 Wi-Fi，并在主页点击“登录”。
4. 认证完成后，主页会显示网络状态和可获取的账号信息。

账号管理页支持保存多个账号。点击账号行可切换下次登录使用的账号，当前网络连接不会因此改变；点击账号右侧的编辑图标可修改密码，或在编辑面板中删除账号。保存新账号或更新密码后，该账号会被设为当前登录账号。

如需启动时自动登录，在“设置 → 软件设置”中开启“启动软件后尝试自动登录”。该功能默认关闭；启用后，启动应用并连接目标 Wi-Fi、已保存账号密码且尚未认证时，会尝试登录。

检查更新的入口为“设置 → 关于应用 → 检查更新”，发现新版本后可查看更新说明并下载 APK。

认证后，主页账号卡片底部显示无感知登录状态，点击状态文字可管理当前校园网认证账号的绑定设备。
绑定数量包含离线设备，列表从上到下按记录由新到旧展示；达到 3 台后仍可添加，确认后由校园网替换最早记录的设备，应用不会预先删除已有设备。
关闭无感知可能导致设备下线。操作结果暂时无法确认时，请先刷新核实，避免重复提交。
此功能与“启动软件后尝试自动登录”分别控制校园网服务端设置和应用启动行为。

### Wi-Fi 权限

本应用读取 Wi-Fi 名称和扫描附近网络时需要精确位置权限，Android 13 及以上版本也使用该权限。若系统提供“大致位置”和“精确位置”选项，请选择精确位置。扫描附近网络还需要开启系统定位服务和 Wi-Fi；未开启时应用会提示。

## 构建与测试

环境准备：

- 安装 JDK 17，并确认 `java -version` 使用该版本。
- 安装 Android SDK。当前编译平台为 API 37，请通过 Android Studio 的 SDK Manager 安装对应 SDK Platform 和构建所需的 Build-Tools；设备测试和安装还需要 Platform-Tools。编译平台版本以 [`android/app/build.gradle.kts`](android/app/build.gradle.kts) 中的 `compileSdk` 为准。
- 使用 Android Studio 配置本地 SDK 路径，或在命令行环境设置 `ANDROID_HOME`，并接受所需 SDK 的许可。本地 `android/local.properties` 不应提交。
- 运行发布脚本测试需要 Python 3，仅使用标准库。
- 首次构建需要网络，以下载 Gradle Wrapper 分发包和项目依赖。

在仓库根目录先进入 Android 工程，再执行构建命令：

```bash
cd android

# 构建 Debug APK 并运行 Android Lint
./gradlew assembleDebug lintDebug

# 运行本地单元测试
./gradlew test

# 运行发布脚本测试
python3 -m unittest discover -s scripts -p "test_*.py"

# 在已连接的设备或模拟器上运行测试
./gradlew connectedAndroidTest

# 安装 Debug APK
./gradlew installDebug
```

Windows PowerShell 请将 `./gradlew` 替换为 `.\gradlew.bat`，将 `python3` 替换为本机 Python 3 的启动命令，例如 `python` 或 `py -3`。

Debug APK 相对仓库根目录的默认输出位置为 `android/app/build/outputs/apk/debug/app-debug.apk`。设备测试和安装命令需连接设备或启动模拟器。

## 发布

发布前在 `android/app/build.gradle.kts` 中同时递增 `versionName` 和 `versionCode`，新增 `android/release-notes/<versionName>.md` 中文版本说明，再推送与 `versionName` 一致的 `v<版本号>` 标签；不要复用已发布的版本。[Release 工作流](.github/workflows/release.yml)会运行测试、构建签名 APK、创建 GitHub Release，并部署更新服务器。

版本说明格式见 [android/release-notes/README.md](android/release-notes/README.md)。

Windows 使用 `windows-v<版本号>` 标签和独立的 [Windows Release 工作流](.github/workflows/windows-release.yml)，
版本以 `windows/Cargo.toml` 为准，说明位于 `windows/release-notes/`。工作流校验、测试并构建 x64 便携包，
附带许可证、第三方声明和 SHA-256，先创建 GitHub 草稿、上传完整附件后发布。
Windows Release 不设为仓库 Latest；服务器复用现有部署配置，下载包与清单位于 `/windows/`，
先验证包的 SHA-256 再原子更新 Windows 清单，保持 Android 根目录清单独立。Windows 客户端自动更新暂未实现。

## 技术栈

- Kotlin + Jetpack Compose + Material 3
- 单 Activity 与 Compose Navigation
- ViewModel、StateFlow 与 Kotlin Coroutines
- OkHttp 网络请求
- 最低支持 Android 8.0（API 26）

## 项目结构

```text
android/       # Android 客户端、Gradle 工程、scripts 与 release-notes
windows/       # Rust + Slint Windows 客户端
.github/       # 构建和发布工作流
docs/          # 项目文档资源
```

Android 源码结构：

```text
android/app/src/main/java/top/steins/autologin/
├── data/       # 凭据加密、多账号持久化、本地设置与目标 Wi-Fi 配置
├── domain/     # 不依赖 Android 的业务模型（model）、能力契约（port）与规则（rule）
├── network/    # 认证、账号服务、网络信息与更新逻辑
├── navigation/ # Compose 导航定义
├── platform/   # Android 权限适配
├── state/      # 功能状态、会话协调、数据加载、操作执行与状态转换
└── ui/         # Compose 页面、组件、主题与展示格式化
```

JVM 测试位于 `android/app/src/test`，设备测试位于 `android/app/src/androidTest`，发布脚本及其测试位于 `android/scripts`。

功能层按用途接收网络观察、校园网认证、账号会话与无感知服务接口，底层共享连接和自助服务会话；
`AppViewModel` 负责组装功能并统一释放网络资源。HTTP 日志由工厂创建同一个存储实例，
分别注入网络请求写入接口与日志管理接口，会话协调器通过回调记录刷新事件。
日志模型与契约放在领域层，MAC 校验和版本比较为纯 Kotlin 规则，展示格式化归 UI 层。
会话协调器统一持有任务、会话锁和主页状态写入权；刷新加载器返回进度与结果，状态转换函数只计算新状态，
设备下线执行器负责准入和提交前校验。无感知页面通过独立功能入口读取状态、当前 IP 并提交操作。

门户确认的认证身份独立于主页账号概览，概览加载失败不会阻断无感知信息读取。
`SelfServiceSession` 统一管理自助服务身份、Cookie 生命周期与请求串行化，
账号或网络变化后拒绝旧会话操作；写操作不会自动重建会话后重发。
主页状态仍由 `CampusSessionCoordinator` 统一写入，登录执行、启动登录机会和刷新调度分别由独立组件负责。

## 隐私与安全

- 账号和密码仅保存在设备本地，优先使用 Android Keystore 托管密钥并通过 Tink
  AES-256-GCM 加密；Keystore 不可用时改用应用私有目录中的本地 Tink 密钥集，
  且凭据及密钥集不会参与系统云备份或设备迁移；若两种加密路径均不可用，应用会拒绝保存并提示，
  不会降级为明文存储。请妥善保管设备。
- HTTP 日志默认关闭且不会采集请求；如需排查认证问题，可在“关于应用”页连续点击版本五次开启。
  开启后可点击日志页右上角的关闭图标停止并清空日志。登录密码等敏感查询参数会自动脱敏，响应体过大时会截断；
  排查完成后仍请避免向他人分享日志内容。
- 本项目仅适用于其内置认证流程所兼容的网络环境。使用前请确认你有权使用对应的网络和账号服务。

## 许可证

除另有注明的第三方组件外，本项目采用 GNU General Public License v3.0
（SPDX 标识：`GPL-3.0`）发布，完整条款请见 [LICENSE](LICENSE)。
