# Windows 客户端

Windows 10/11，使用系统 .NET Framework 4.8、WinForms 和 Windows CNG AES-GCM。全程没有额外运行库和安装器。一般双击 EXE 即可运行；本版本不提供商业 Authenticode 代码签名，Windows 可能显示下载软件警告。只从可信发布页下载安装，并可核对 SHA256。无需管理员身份或修改系统防火墙规则。

- 批量发送：文件选择器按 Ctrl/Shift 多选，最多 32 个文件，每个不超过 512 MiB。通过 LAN 或 WebDAV 逐项认证、加密发送，停止剩余不打断正在发送的文件。失败或未确认时停止本批，不自动重发。旧版接收端可以正常接收每个文件。
- 局域网收发：打开双方应用，使用同一房间密钥，互相核对设备 ID。可以发现同房间设备，或手动填局域网 IPv4 和端口 39172。
- 云端收发：自行配置 HTTPS WebDAV 父目录和应用密码，客户端创建房间的子目录；需要两端同一密钥且相互配对。云端加密包保留以免误删，客户端重启后去重。
- Windows 蓝牙：打开系统自带蓝牙文件传输窗口。它要求系统已配对，能发送或接收文件，但不参与传间的加密聊天协议或统一收件箱。
- 收件箱：已验证文件在应用本地等待手动另存；不会自动运行、安装或覆盖已有文件。已保存的文件和消息历史保留在本地，用户可选择移除收件内容。
- 配对密钥与 WebDAV 登录信息使用 Windows DPAPI 当前用户加密保存在 LocalAppData；消息内容和临时接收文件在本地应用目录中，不是端侧加密保险箱。云端只存加密包。

## 构建

在本目录执行 `powershell -ExecutionPolicy Bypass -File build.ps1`（只针对本构建进程，不修改机器执行策略）或直接使用 Windows Framework 自带 csc 编译，见脚本。输出 dist/TransferSpace.exe。

## 测试

- BatchInteropTest.cs / BatchUiTest.cs：合成文件、隔离配置与实际 Windows GUI 发送流程，验证跨端、同名文件、零字节、完整性、缺失文件、停止剩余和已确认历史。BatchUiTest 编译时同时包含 Main.cs、BatchTransfer.cs、Protocol.cs、Storage.cs、Transport.cs 并指定入口 BatchUiTest。禁止用真实用户资料测试。

- ProtocolTest.cs：与生产 Protocol/Storage/Transport 一起编译为控制台程序。测试 CNG AES-GCM、长度与末帧、篡改、身份、路径安全、局域网地址校验。还提供 serve/send/sendfile/decode 的隔离互通测试命令，禁止用真实个人文件测试。
- UiTest.cs：在独立临时测试配置目录里实例化真实 WinForms 界面、点击发送按钮并经过回环 TCP 验证两端消息，验证已接收文件另存、无覆盖、重启保留。测试用 39175 端口；合成截图中的 IPv4 是示例。
- CloudTest.cs：使用自行创建的短期自签名测试证书和隔离本地 HTTPS 服务，不修改系统信任库。测试进程限定接受该证书的回调绝不进入正式客户端。模拟 PROPFIND、MKCOL、条件 PUT、GET，验证接收者过滤、去重、错误登录、坏包跳过。
