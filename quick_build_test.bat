@echo off
REM ====================================
REM 北极星指向仪 - 快速构建测试脚本
REM ====================================

setlocal enabledelayedexpansion

echo.
echo ========================================
echo 北极星指向仪 - 快速构建和测试
echo ========================================
echo.

REM 设置Java路径
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%

REM 项目路径
set PROJECT_DIR=c:\Users\god78\Documents\codearea\hiNorthstar
set APK_PATH=%PROJECT_DIR%\app\build\outputs\apk\debug\app-debug.apk
set ADB=C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe

cd /d %PROJECT_DIR%

echo [1/5] 验证环境...
if exist "%JAVA_HOME%\bin\java.exe" (
    echo     ✓ Java已安装
) else (
    echo     ✗ Java未找到: %JAVA_HOME%
    pause
    exit /b 1
)

if exist "%ADB%" (
    echo     ✓ ADB已安装
) else (
    echo     ✗ ADB未找到: %ADB%
    pause
    exit /b 1
)

echo.
echo [2/5] 构建APK...
echo     运行: gradlew.bat assembleDebug
call gradlew.bat assembleDebug
if errorlevel 1 (
    echo     ✗ 构建失败！
    pause
    exit /b 1
)

if exist "%APK_PATH%" (
    echo     ✓ APK构建成功
    for %%A in ("%APK_PATH%") do set SIZE=%%~zA
    set /A SIZE_MB=SIZE / 1048576
    echo     文件: %APK_PATH%
    echo     大小: !SIZE_MB! MB
) else (
    echo     ✗ APK文件未找到: %APK_PATH%
    pause
    exit /b 1
)

echo.
echo [3/5] 检查设备连接...
echo.
"%ADB%" devices
echo.

REM 检查是否有设备
for /f "skip=1" %%A in ('"%ADB%" devices ^| findstr /r "device emulator"') do (
    set DEVICE_FOUND=1
)

if not defined DEVICE_FOUND (
    echo     ✗ 未检测到连接的设备或模拟器！
    echo     请启动Android模拟器或连接设备，然后重新运行此脚本。
    pause
    exit /b 1
)

echo     ✓ 检测到设备

echo.
echo [4/5] 安装APK...
"%ADB%" install -r "%APK_PATH%"
if errorlevel 1 (
    echo     ✗ 安装失败！
    pause
    exit /b 1
)
echo     ✓ APK安装成功

echo.
echo [5/5] 启动应用...
echo.
echo 选择要运行的Activity：
echo   1. MainActivity (主界面)
echo   2. PolarAxisActivity (对极轴 - 有动画优化)
echo   3. FlatPolarAxisActivity (平对极轴 - 移除-47补正)
echo.
set /p CHOICE=请输入选择 (1/2/3): 

if "%CHOICE%"=="1" (
    set ACTIVITY=.MainActivity
    set DESC=主界面
) else if "%CHOICE%"=="2" (
    set ACTIVITY=.PolarAxisActivity
    set DESC=对极轴模式
) else if "%CHOICE%"=="3" (
    set ACTIVITY=.FlatPolarAxisActivity
    set DESC=平对极轴模式
) else (
    echo 无效选择
    pause
    exit /b 1
)

echo.
echo 启动应用: %DESC%
"%ADB%" shell am start -n com.example.hinorthstar/%ACTIVITY%

if errorlevel 1 (
    echo ✗ 启动失败！
    pause
    exit /b 1
)

echo ✓ 应用已启动

echo.
echo ========================================
echo 即将显示应用日志（按 Ctrl+C 停止）
echo ========================================
echo.

timeout /t 3 /nobreak

echo 过滤相关日志...
"%ADB%" logcat -s "PolarAxisActivity" -s "FlatPolarAxisActivity" -s "CompassView" -s "MainActivity"

echo.
echo ========================================
echo 测试完成
echo ========================================
echo.
pause
