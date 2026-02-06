# Android模拟器设置指南

## 问题诊断

当前系统状态：
- ✅ Android SDK 已安装（位置：`C:/Users/god78/AppData/Local/Android/Sdk`）
- ✅ adb.exe 工具可用
- ❌ Android模拟器核心文件不完整
- ❌ 未创建虚拟设备 (AVD)

## 解决方案

### 方案 1：使用Android Studio创建模拟器（推荐）

这是最简单和最可靠的方法：

1. **打开Android Studio**
   ```
   C:\Users\god78\AppData\Local\JetBrains\ToolBox\apps\AndroidStudio\...
   ```
   或在开始菜单搜索 "Android Studio"

2. **导航到设备管理器**
   - 点击菜单：Tools → Device Manager
   - 或点击右上角的设备图标

3. **创建新虚拟设备**
   - 点击 "Create Virtual Device" 按钮
   - 选择设备类型（推荐：Pixel 4a）
   - 选择系统镜像（推荐：API 30或以上）
   - 点击 "Finish" 完成创建

4. **启动模拟器**
   - 在Device Manager中，找到创建的设备
   - 点击启动按钮（三角形图标）
   - 等待模拟器启动（首次启动需要1-2分钟）

5. **运行应用**
   - 返回项目窗口
   - 点击 "Run" 按钮（绿色三角形）
   - 或按快捷键 `Shift + F10`
   - 选择启动的模拟器
   - 应用会自动安装并运行

### 方案 2：使用PowerShell命令行创建和启动模拟器

如果你更喜欢命令行，按以下步骤操作：

#### 第1步：设置环境变量
```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
$env:Path += ";$env:ANDROID_SDK_ROOT\platform-tools;$env:ANDROID_SDK_ROOT\tools"
```

#### 第2步：获取可用的系统镜像
```powershell
cd c:\Users\god78\Documents\codearea\hiNorthstar
powershell -Command {
    $env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
    & "$env:ANDROID_SDK_ROOT\cmdline-tools\latest\bin\sdkmanager.bat" --list | grep "system-images"
}
```

#### 第3步：安装系统镜像（如果需要）
```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
& "$env:ANDROID_SDK_ROOT\cmdline-tools\latest\bin\sdkmanager.bat" `
    "system-images;android-30;google_apis;x86_64" `
    "emulator" `
    "platform-tools"
```

#### 第4步：创建虚拟设备
```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
& "$env:ANDROID_SDK_ROOT\cmdline-tools\latest\bin\avdmanager.bat" `
    create avd `
    -n "Pixel4a_API30" `
    -k "system-images;android-30;google_apis;x86_64" `
    -d "Pixel 4a"
```

#### 第5步：启动模拟器
```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
& "$env:ANDROID_SDK_ROOT\emulator\emulator.exe" -avd "Pixel4a_API30"
```

#### 第6步：在新的PowerShell窗口中编译和部署
```powershell
cd c:\Users\god78\Documents\codearea\hiNorthstar
.\gradlew.bat installDebug
```

### 方案 3：检查现有模拟器

如果你已经在Android Studio中创建过模拟器，可以列出它们：

```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
Get-ChildItem "C:\Users\god78\.android\avd\" -Force
```

## 模拟器配置要求

为了在模拟器中正确运行此应用，需要以下配置：

| 功能 | 要求 | 说明 |
|------|------|------|
| **GPS定位** | 需要启用 | 必须，应用核心功能 |
| **传感器** | 需要加速度计和磁力计 | 必须，获取设备姿态 |
| **Android版本** | API 24+ | 推荐 API 30+ |
| **CPU架构** | x86_64 或 ARM64 | 推荐 x86_64（速度快） |
| **RAM** | 2GB+ | 推荐 4GB |

## 模拟器中测试应用

### 设置GPS坐标

模拟器启动后，在扩展控制中设置GPS坐标：

1. 点击模拟器窗口右边的 **三个点（菜单）**
2. 选择 **Extended controls** 或按 `Ctrl+Shift+E`
3. 在左侧菜单中选择 **Location**
4. 在 **Map search** 中搜索地点（例如：Beijing、New York）
5. 或手动输入坐标：
   - 纬度（Latitude）：39.904211（北京）
   - 经度（Longitude）：116.407396（北京）
6. 点击 **SET LOCATION** 按钮

### 旋转设备以测试传感器

模拟器中旋转设备查看传感器数据：

1. 使用键盘快捷键：
   - `NumPad 8/2` - 上下倾斜
   - `NumPad 4/6` - 左右滚转
   - `NumPad 7/9` - 旋转（方位角）

2. 或使用Extended Controls中的Sensor选项手动设置

### 查看应用输出

应用运行后，在Logcat中查看调试输出：

1. 在Android Studio中打开 Logcat（View → Tool Windows → Logcat）
2. 过滤应用日志：
   ```
   package:com.example.hinorthstar
   ```
3. 观察：
   - GPS数据更新
   - 北极星位置计算
   - 设备姿态变化
   - 差异值计算

## 常见问题排查

### Q1: 模拟器启动很慢？
**A:** 首次启动会下载和初始化虚拟设备，需要2-5分钟。建议：
- 关闭其他应用节省内存
- 使用x86_64架构（比ARM更快）
- 在模拟器设置中增加RAM（如果可能）

### Q2: "emulator: WARNING: Could not connect to qemud service"？
**A:** 这是常见警告，通常可以忽略。如果模拟器仍能启动，不影响测试。

### Q3: 应用安装失败？
**A:** 尝试：
```powershell
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"
& "$env:ANDROID_SDK_ROOT\platform-tools\adb.exe" -e install -r app\build\outputs\apk\debug\app-debug.apk
```

### Q4: GPS定位不工作？
**A:** 检查：
1. 模拟器中GPS是否已启用（Extended Controls → Location）
2. 应用权限是否已授予（运行时会提示）
3. 确认已在模拟器中设置坐标

### Q5: 传感器数据为0？
**A:** 在模拟器的Extended Controls中：
1. 打开 **Sensors** 标签
2. 确保 **Accelerometer** 和 **Magnetometer** 已启用
3. 使用界面调整值或键盘快捷键旋转设备

## 快速启动脚本

创建 `start_emulator.ps1` 文件（自动启动模拟器和应用）：

```powershell
# 设置SDK路径
$env:ANDROID_SDK_ROOT = "C:\Users\god78\AppData\Local\Android\Sdk"

# 启动模拟器
Write-Host "启动模拟器..." -ForegroundColor Green
& "$env:ANDROID_SDK_ROOT\emulator\emulator.exe" -avd "Pixel4a_API30" &

# 等待模拟器启动
Write-Host "等待模拟器启动..." -ForegroundColor Yellow
Start-Sleep -Seconds 30

# 检查设备是否连接
Write-Host "检查设备连接..." -ForegroundColor Yellow
& "$env:ANDROID_SDK_ROOT\platform-tools\adb.exe" wait-for-device

# 编译并安装应用
Write-Host "编译和安装应用..." -ForegroundColor Green
cd c:\Users\god78\Documents\codearea\hiNorthstar
.\gradlew.bat installDebug

# 启动应用
Write-Host "启动应用..." -ForegroundColor Green
& "$env:ANDROID_SDK_ROOT\platform-tools\adb.exe" shell am start -n com.example.hinorthstar/.MainActivity

Write-Host "完成！应用正在运行。" -ForegroundColor Cyan
```

使用方式：
```powershell
cd c:\Users\god78\Documents\codearea\hiNorthstar
powershell -ExecutionPolicy Bypass -File start_emulator.ps1
```

## 总结

| 步骤 | 操作 | 估计时间 |
|------|------|---------|
| 1 | 打开Android Studio | 30秒 |
| 2 | 创建虚拟设备 | 5分钟 |
| 3 | 启动模拟器 | 2分钟 |
| 4 | 运行应用 | 1分钟 |
| **总计** | | **8-10分钟** |

最后，在模拟器中运行应用后：
- ✅ 观察GPS数据是否正确显示
- ✅ 转动模拟器检查传感器响应
- ✅ 验证北极星位置计算
- ✅ 查看设备指向与北极星的差异

祝测试顺利！🚀
