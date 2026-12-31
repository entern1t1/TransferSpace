# 更新记录

## 1.0.0

- 首次发布 Android 与 Windows 客户端，统一蓝白图标与应用界面。
- 局域网、热点：同房间设备发现、手动配对、发送文字和文件；支持 Android 选择已安装应用的 base APK。
- HTTPS WebDAV 自有云盘：加密包上传、按接收者获取、持久去重。
- Android 手机间已配对 Bluetooth RFCOMM 消息与文件；Windows 自带蓝牙文件传输入口。
- 分块 AES-GCM 加密、HKDF 密钥派生、确认收件箱、防篡改、拒绝路径穿越和重复接收、保存不覆盖；凭据用 Android Keystore / Windows DPAPI 加密。
- Android 模拟器与 Windows 双向文字/文件/应用 APK 互通，Windows 92 项检查；实际限制见 README 和发布说明。
