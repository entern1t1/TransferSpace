# 更新记录

## 1.0.0

- 首次发布 Android 与 Windows 客户端，统一蓝白图标与应用界面。
- 局域网、热点：同房间设备发现、手动配对、发送文字和文件；支持 Android 选择已安装应用的 base APK。
- HTTPS WebDAV 自有云盘：加密包上传、按接收者获取、持久去重。
- Android 手机间已配对 Bluetooth RFCOMM 消息与文件；Windows 自带蓝牙文件传输入口。
- 分块 AES-GCM 加密、HKDF 密钥派生、确认收件箱、防篡改、拒绝路径穿越和重复接收、保存不覆盖；凭据用 Android Keystore / Windows DPAPI 加密。
- Android 模拟器与 Windows 双向文字/文件/应用 APK 互通，Windows 92 项检查；实际限制见 README 和发布说明。

补充验证：Android 系统分享授权 URI 的任意 262400 字节合成文件，发送至 Windows 可信对端并精确核对 SHA256；320dp / 115% 字体 / 深色模式界面通过检查。Android 内置系统文件选择器的选择动作及 Android HTTPS 尚未完成联机验证。此为同一安装包的追加测试，未替换发布二进制或源码归档。
