$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$csc = "$env:WINDIR\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
if (!(Test-Path $csc)) { $csc = "$env:WINDIR\Microsoft.NET\Framework\v4.0.30319\csc.exe" }
$dist=Join-Path $root 'dist'
New-Item -ItemType Directory -Force $dist | Out-Null
& $csc /nologo /target:winexe /optimize+ "/out:$dist\TransferSpace.exe" "/win32icon:$root\TransferSpace.ico" /r:System.Windows.Forms.dll /r:System.Drawing.dll /r:System.Web.Extensions.dll /r:System.Security.dll "/resource:$root\developer_avatar.jpg,developer_avatar.jpg" "$root\Main.cs" "$root\Protocol.cs" "$root\Storage.cs" "$root\Transport.cs" "$root\BatchTransfer.cs"
if ($LASTEXITCODE -ne 0) { throw 'Compile failed' }
Write-Output "Built $dist\TransferSpace.exe"
