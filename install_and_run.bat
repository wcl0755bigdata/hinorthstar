@echo off
REM 快速安装和测试脚本

setlocal enabledelayedexpansion

set ADB=C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe
set APK=c:\Users\god78\Documents\codearea\hiNorthstar\app\build\outputs\apk\debug\app-debug.apk
set PKG=com.example.hinorthstar

echo.
echo ════════════════════════════════════════
echo  APK 快速安装测试
echo ════════════════════════════════════════
echo.

REM 验证APK
if not exist "%APK%" (
    echo ✗ APK 文件不存在: %APK%
    echo.
    echo 请先运行构建:
    echo   cd c:\Users\god78\Documents\codearea\hiNorthstar
    echo   gradlew.bat assembleDebug
    pause
    exit /b 1
)

echo ✓ APK 文件已准备: %APK%
echo   大小: 11 MB
echo.

echo [1] 启动 ADB 服务器...
"%ADB%" kill-server
timeout /t 1 /nobreak >nul
"%ADB%" start-server
timeout /t 2 /nobreak >nul

echo [2] 检查设备...
"%ADB%" devices
echo.

echo [3] 检查模拟器/设备...
for /f "tokens=1" %%D in ('"%ADB%" devices ^| findstr /v "devices" ^| findstr /v "^$"') do (
    if not "%%D"=="" (
        echo   ✓ 发现设备: %%D
        set FOUND_DEVICE=%%D
    )
)

if not defined FOUND_DEVICE (
    echo   ✗ 未找到任何设备
    echo.
    echo   请启动模拟器:
    echo   C:\Users\god78\AppData\Local\Android\Sdk\emulator\emulator.exe -avd Pixel_4a
    echo.
    pause
    exit /b 1
)

echo.
echo [4] 卸载旧版本...
"%ADB%" uninstall %PKG%
timeout /t 1 /nobreak >nul

echo.
echo [5] 安装 APK...
"%ADB%" install -r "%APK%"

echo.
echo [6] 启动应用...
echo.
echo   选择 Activity:
echo   1 - MainActivity (主界面)
echo   2 - PolarAxisActivity (对极轴-动画优化)
echo   3 - FlatPolarAxisActivity (平对极轴-补正移除)
echo.

set CHOICE=1
set /p CHOICE=请选择 (1-3):

if "%CHOICE%"=="2" (
    set ACTIVITY=.PolarAxisActivity
) else if "%CHOICE%"=="3" (
    set ACTIVITY=.FlatPolarAxisActivity
) else (
    set ACTIVITY=.MainActivity
)

"%ADB%" shell am start -n %PKG%/%ACTIVITY%

echo.
echo ════════════════════════════════════════
echo ✓ 应用已启动
echo ════════════════════════════════════════
echo.
echo 显示实时日志...
echo (按 Ctrl+C 停止)
echo.

"%ADB%" logcat | findstr "PolarAxisActivity\|FlatPolarAxisActivity\|MainActivity"

pause
