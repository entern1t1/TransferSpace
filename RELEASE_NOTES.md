传间 TransferSpace 的第一个公开版本。

### 能做什么

- Windows、Android 之间可发送消息、文件、软件 APK；Android 手机间可使用相同协议传输。
- 同一 Wi-Fi 或热点可在无互联网时互传，支持局域网发现或手动 IP / 设备 ID 配对。跨网络可配置自己的 HTTPS WebDAV 作为加密中转，不需默认公共服务器。
- Android 之间支持已配对蓝牙设备的 RFCOMM 传输。Windows 提供系统蓝牙文件传输入口，不参与传间聊天/统一收件箱。
- 使用随机房间密钥、HKDF-SHA256 与分块 AES-256-GCM。校验成功才进入收件箱；文件手动另存、同名不覆盖，不自动执行或安装。64 KiB 单条文字、512 MiB 单个文件上限。
- Android 8.0+（签名 APK 约 206 KiB），Windows 10/11（.NET Framework 4.8，独立 EXE 约 85 KiB，无商业 Authenticode 签名）。

### 验证情况

Windows 60 项加密与协议检查、19 项实际 GUI/TCP 检查、13 项隔离 HTTPS WebDAV 检查通过。Android 11 模拟器实测配对、同签名升级保留、收件箱、Windows→Android 文本与 262400 字节多块文件（系统选择器另存后哈希一致）、Android→Windows 文本及已安装的自建清间 APK。双向通过隔离 ADB 转发测试。补充验证：同一已发布 APK 处理系统 ACTION_SEND 授权的 content:// URI，任意 262400 字节文件经真实 UI 和 LAN 发送到 Windows 可信对端，接收 SHA256 一致。320dp、115% 字体、深色界面实测通过。

实体 XZ1、真实 Wi-Fi/热点和蓝牙、真实云盘、Android WebDAV 联机和 APK 安装尚未验证；Android 任意文件发送的系统选择器打开成功，但模拟器未完成选择；系统分享任意文件与接收后 SAF 另存已实测。Android HTTPS 未单独联机验证，未关闭证书校验或修改信任库。拆分 APK 应用仅可发送 base APK，不能保证安装完整。

### 下载

- TransferSpace-Android-1.0.0.apk：安卓手机。
- TransferSpace-Windows-1.0.0.exe：Windows 电脑，双击运行。
- TransferSpace-1.0.0-source.zip：两端完整公开源码。
- SHA256SUMS.txt：下载校验值。

第一次使用请阅读 README，交换随机配对密钥、核对两边设备 ID，再选择局域网或 WebDAV。请不要把密钥分享给不信任的人。
