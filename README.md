# 传间 TransferSpace

轻量的跨设备消息与文件互传工具。手机和电脑、手机和手机之间可发送消息、照片、文档、软件 APK 或其他本地文件。配对校验、AES-256-GCM 加密传输，接收内容不会自动打开或安装。没有默认公共中转服务器，也不要求注册账户。界面兼顾小屏设备。

[Android 最新版](https://github.com/entern1t1/TransferSpace/releases/latest) · [Windows 1.0.0 下载](https://github.com/entern1t1/TransferSpace/releases/download/v1.0.0/TransferSpace-Windows-1.0.0.exe) · [问题反馈](https://github.com/entern1t1/TransferSpace/issues) · [协议说明](PROTOCOL.md)

## 更新

Android 1.0.1 起在应用前台异步检查 GitHub 稳定发布，有新版本时显示版本和发布说明，可选择下载、稍后提醒或忽略此版。设置页顶部的「检查更新」也可手动触发（1.0.2 起无需下滑查找）。不会在后台自动下载或安装；断网不影响使用。首次需要手动安装 1.0.1；Windows 当前仍为 1.0.0。

## 三种连接方式

| 模式 | Android ↔ Android | Windows ↔ Android | 条件 |
| --- | --- | --- | --- |
| 局域网 | 消息和文件 | 消息和文件 | 同一 Wi-Fi 或手机热点，即使没有互联网 |
| 云端 | 消息和文件 | 消息和文件 | 双方可访问自行配置的 HTTPS WebDAV |
| 蓝牙 | 传间内消息和文件 | 系统蓝牙文件传输 | 系统蓝牙配对；Windows 蓝牙入口不支持传间聊天 |

同版本 Windows ↔ Windows 也可使用局域网或 WebDAV（需要不同电脑；单台电脑仅进行隔离 TCP 测试）。无需在路由器做端口转发。局域网隔离、热点权限、防火墙可能影响设备发现和收发；仅允许可信的私人网络。蓝牙兼容性取决于设备和系统。

## 界面

实际运行截图（全部为合成文件与测试数据）：

| Android 设备连接 | Android 发送 | Android 收件 |
| --- | --- | --- |
| ![Android 设备](docs/android-paired.png) | ![Android 发送](docs/android-send.png) | ![Android 接收](docs/android-received.png) |

Windows：

![Windows 聊天和互传](docs/windows-home.png)

![Windows 云端](docs/windows-cloud.png)

## 第一次使用

1. 在每台设备安装对应客户端。Android 8.0+；Windows 10/11 与 .NET Framework 4.8，无额外运行时依赖。
2. 一端生成或复制随机房间密钥，另一端在「加入房间」输入相同密钥。不要把密钥发给不信任的人。
3. 互相核对双方显示的设备 ID（32 位十六进制），将对方的 ID 填入配对设置。发现列表只是未认证的提示；核对后再使用。
4. 局域网模式：手机与电脑加入同一 Wi-Fi 或热点，接收方在传间中开启局域网接收。发现不到时手动填写对方显示的 IPv4 地址；默认 TCP 39172，发现 UDP 39171。不开启互联网也能互传。墙外/不同网络请使用云端模式，不要将端口暴露给互联网。
5. 云端模式：两端填写同一个 HTTPS WebDAV 父目录、账号和应用密码。Windows 在验证时创建房间目录；Android 保存设置后会询问是否创建房间目录，请选择创建（父目录须已存在，且使用独立目录）。发送后对方在应用中接收/刷新；Windows 支持应用打开时的持续接收。由用户自行管理云端容量、清理已不需要的加密包。
6. Android 蓝牙：先在 Android 系统中配对两部手机，再在传间开启接收并选择已配对设备。Windows 的「系统蓝牙互传」使用系统文件发送与接收窗口，不是传间协议，不会同步到传间收件箱。
7. 点击发送消息或选择本地文件。收到文件会先通过完整性校验进入收件箱，随后由你选择保存。Android 还可以选择已安装应用的 base APK 发送；拆分 APK 应用不能仅靠 base APK 完整安装。APK 不会自动安装或执行；Windows 不会自动打开文件。

## 设计、隐私与限制

- 文件上限 512 MiB，单条文本上限 64 KiB。每条加密消息使用随机 ID、HKDF-SHA256 和分块 AES-256-GCM，验证内容和终止帧，再接收，持久记录消息 ID 防止重复。两端核对设备 ID，并使用同一私有房间密钥。
- 同房间秘密是共享信任：知道密钥且知道设备 ID 的人有能力冒充该房间的设备。不要公开密钥；有疑虑就新建房间并重新配对。设备发现并不证明身份。
- WebDAV 仅允许 HTTPS，不自动跳转或关闭 TLS 校验；服务商看得到加密包体积、时间和目标标识，不能直接读出内容。云端包不会自动删除；收件内容保留在本地，用户明确选择另存或移除。
- 连接设置的秘密使用 Android Keystore 或 Windows DPAPI 加密保存。应用内收到的明文消息、待另存文件和本地历史并非端侧加密保险箱。配对密钥在剪贴板/界面中按用户操作显示和复制。
- 接收按需启动，前台应用关闭后不保证后台监听；没有公共中继、自动端口转发、自动执行、广告或强制账号登录。用户可在操作系统管理网络和蓝牙权限。
- 分块校验、固定上限、安全文件名、拒绝同名覆盖，避免在确认前把不完整文件写到用户选定位置。Windows 本地待处理收件箱有数量和容量限制；Android 的系统文件选择器授权和具体蓝牙权限随系统版本变化。

## 1.0.2 验证

手动检查更新移到设置首屏顶部，避免在小屏幕上需要滚动到关于面板。原签名从 1.0.1 覆盖安装后保留可信设备，320dp / 115% 字号首屏按钮可见并实际点击，设置保持响应。原更新逻辑和传输功能不变。

![检查更新首屏](docs/android-settings-1.0.2-320dp.png)

## 1.0.1 验证

Android 模拟器以相同签名覆盖安装，保留已有可信设备；320dp、115% 字号实际设置页面显示新版说明及检查更新入口。16 项真实 Android 合成发布 JSON 检查通过，包括语义版本、新/旧/相同版本、草稿/预发布、错误 URL、发布页回退、无效 JSON。更新检查未更改传输协议。实际上线后的下一次新版弹窗仍需真实设备验证。

![Android 1.0.1 关于](docs/android-about-1.0.1-320dp.png)

## 首次发布的实际验证

- Windows：60 项加密和边界检查，19 项实际 WinForms / TCP 检查，13 项隔离真实 HTTPS WebDAV 检查。测试服务器验证了条件上传、不串接收者、去重、坏包拒绝与错误登录。
- Android 11 模拟器：实际安装、配对、覆盖安装保留设置、接收与收件箱；Windows→Android 文本与 262400 字节多块文件实际接收，系统文件选择器另存后 SHA256 一致；Android→Windows 文本和自建应用 APK 实际发送成功。补充验证系统 ACTION_SEND 已授权 content:// URI 的 262400 字节任意文件，通过真实发送界面和隔离 LAN 到 Windows 可信对端，接收 SHA256 一致。双向使用本机 ADB 转发进行隔离联调，不代表已实测物理 Wi-Fi 或热点。320dp、115% 字体、深色模式的设备与设置页面通过实际屏幕检查。
- Android WebDAV 已实现，但首次发布未做 Android 端的真实 HTTPS 模拟联机或真实云盘测试；Windows 已完成隔离云端测试。Android 任意文件发送的系统选择器在模拟器中打开成功，但该选择器行操作未完成；系统分享 ACTION_SEND 的任意文件、应用 APK 发送、接收后的系统选择器另存均已实测。Android 安装 APK、实体 XZ1、真实 Wi-Fi/热点、真实蓝牙设备与真实 Koofr 尚未验证。

## 编译与源码

- [Android](android/README.md)：JDK 17、Gradle 8.9、Android SDK 35。
- [Windows](windows/README.md)：系统 .NET Framework C# 编译器，参考 build.ps1 和对应测试说明。
- [TS01 协议规格](PROTOCOL.md)：记录分块、认证、临时接收、LAN/云端/Bluetooth 互通。

两端均使用同一项目的公开源码，只包含合成测试和实际界面截图，不含个人账号、密钥或聊天/文件历史。自产代码按 [PolyForm Noncommercial 1.0.0](LICENSE) 授权，非商业使用、修改及分享须遵守条款；Android 第三方依赖沿用各自许可证。

开发者：[entern1t1](https://github.com/entern1t1)
