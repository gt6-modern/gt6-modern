# Windows 真实客户端截图方法（H06 实战经验）

> 来源：agents-steam 团队 H06 真实客户端视觉验收实战沉淀（2026-09-10）。

## 挑战

Minecraft 客户端使用 OpenGL 硬件加速渲染，GDI `CopyFromScreen`（BitBlt）在部分 GPU/DWM 组合下无法捕获 GL 渲染表面（截到纯黑）。此行为取决于 DWM 合成模式，同一台机器在不同时间可能表现不同——不能依赖 GDI 截屏作为可靠方案。

## 推荐方案：AttachThreadInput + keybd_event F2

Minecraft 自带 F2 截图功能，截图保存到客户端 `screenshots/` 目录。绕过 Windows 前台锁定发送 F2 按键的方法：

```powershell
# 1. 获取 MC 窗口句柄（按标题匹配）
$mcProcess = Get-Process | Where-Object { $_.MainWindowTitle -match 'Minecraft' }
$hwnd = $mcProcess.MainWindowHandle

# 2. P/Invoke 声明
Add-Type -MemberDefinition @"
[DllImport("user32.dll")] public static extern uint GetWindowThreadProcessId(IntPtr hWnd, IntPtr lpdwProcessId);
[DllImport("user32.dll")] public static extern bool AttachThreadInput(uint idAttach, uint idAttachTo, bool fAttach);
[DllImport("user32.dll")] public static extern IntPtr GetForegroundWindow();
[DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
[DllImport("user32.dll")] public static extern void keybd_event(byte bVk, byte bScan, uint dwFlags, UIntPtr dwExtraInfo);
"@ -Name 'Win32Screenshot' -Namespace 'Win32' -PassThru | Out-Null

$fgHwnd = [Win32Screenshot]::GetForegroundWindow()
$fgThread = [Win32Screenshot]::GetWindowThreadProcessId($fgHwnd, [IntPtr]::Zero)
$mcThread = [Win32Screenshot]::GetWindowThreadProcessId($hwnd, [IntPtr]::Zero)

# 3. 附加线程输入（绕过前台锁）
[Win32Screenshot]::AttachThreadInput($fgThread, $mcThread, $true)
[Win32Screenshot]::SetForegroundWindow($hwnd)

# 4. 发送 F2（VK_F2 = 0x71）
Start-Sleep -Milliseconds 200
[Win32Screenshot]::keybd_event(0x71, 0, 0, [UIntPtr]::Zero)
Start-Sleep -Milliseconds 50
[Win32Screenshot]::keybd_event(0x71, 0, 2, [UIntPtr]::Zero)
Start-Sleep -Milliseconds 500

# 5. 分离线程
[Win32Screenshot]::AttachThreadInput($fgThread, $mcThread, $false)

# 6. 从客户端 screenshots/ 目录取最新 PNG
```

## 音频静音（避免打扰）

在启动客户端前，向 gameDir 写入或修改 `options.txt`：

```
soundCategory_master:0.0
```

这会将 Minecraft 所有音频静音，不影响宿主机其他应用。

## 截图位置重定向（可选）

安装 [Screenshot Location](https://modrinth.com/mod/screenshot-location) mod（NeoForge 1.21.1 兼容），将截图保存位置重定向到指定目录，省去翻找客户端内部路径。

## 展示物品放置技巧

- 物品实体 `Age:-32768` 永不过期，但服务器重启后需重新 summon
- 也可用方块实体（如 item frame）展示，重启后持久
- RCON `tp` / `setblock` / `summon` 完全驱动定点定位，无需键鼠自动化

## RCON 定位工作流

```
runAcceptanceServer（--nogui，独立 gameDir）
  → RCON tp 玩家到目标位置
  → RCON setblock 摆放展示方块
  → AttachThreadInput + keybd_event F2
  → 从 screenshots/ 目录取 PNG
  → 复制到 docs/reports/screenshots/real-client/
```

## 已知限制

- GDI CopyFromScreen 不可靠（DWM/GPU 状态依赖）
- PostMessage WM_KEYDOWN 对 GL 窗口可能不响应
- PrintWindow 对 GL 表面返回白屏
- SetForegroundWindow 可能被前台锁定策略拦截（需 AttachThreadInput 配合）
