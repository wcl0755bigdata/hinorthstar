@echo off
REM ====================================
REM 自动构建、安装和测试
REM ====================================

setlocal enabledelayedexpansion

chcp 65001 >nul
cls

echo.
echo ╔════════════════════════════════════════╗
echo ║     北极星指向仪 - 自动化测试        ║
echo ║  启动模拟器、构建、安装、测试应用    ║
echo ╚════════════════════════════════════════╝
echo.

set JAVA_HOME=C:\Program Files\Java\jdk-17
set ANDROID_SDK=C:\Users\god78\AppData\Local\Android\Sdk
set ADB=%ANDROID_SDK%\platform-tools\adb.exe
set EMULATOR=%ANDROID_SDK%\emulator\emulator.exe
set AVD_NAME=Pixel_4a
set PROJECT_DIR=c:\Users\god78\Documents\codearea\hiNorthstar
set APK_PATH=%PROJECT_DIR%\app\build\outputs\apk\debug\app-debug.apk
set PACKAGE_NAME=com.example.hinorthstar

echo [1/7] 验证环境...
if exist "%JAVA_HOME%\bin\java.exe" (
    echo   ✓ Java JDK 已安装
) else (
    echo   ✗ Java JDK 未找到，退出
    exit /b 1
)

if exist "%ADB%" (
    echo   ✓ ADB 已安装
) else (
    echo   ✗ ADB 未找到，退出
    exit /b 1
)

echo.
echo [2/7] 检查模拟器状态...
"%ADB%" kill-server >nul 2>&1
timeout /t 1 /nobreak >nul
"%ADB%" start-server >nul 2>&1
timeout /t 2 /nobreak >nul

"%ADB%" devices | findstr /i "emulator.*device" >nul
if errorlevel 1 (
    echo   未检测到运行中的模拟器
    echo   启动模拟器: %AVD_NAME%...
    echo   (这可能需要 30-60 秒)
    echo.
    
    start /B "" "%EMULATOR%" -avd %AVD_NAME% -wipe-data -no-snapshot
    
    REM 等待模拟器启动
    set WAITED=0
    :WAIT_LOOP
    timeout /t 6 /nobreak >nul
    "%ADB%" devices | findstr /i "emulator.*device" >nul
    if errorlevel 1 (
        set /A WAITED=!WAITED!+6
        if !WAITED! lss 120 (
            echo   等待中... (!WAITED!秒)
            goto WAIT_LOOP
        ) else (
            echo   ✗ 模拟器启动超时
            exit /b 1
        )
    )
    echo   ✓ 模拟器已启动
) else (
    echo   ✓ 模拟器已在运行
)

echo.
echo [3/7] 显示连接的设备...
"%ADB%" devices
echo.

echo [4/7] 构建 APK...
cd /d "%PROJECT_DIR%"
echo   运行: gradlew.bat assembleDebug
echo.

call gradlew.bat assembleDebug

if errorlevel 1 (
    echo   ✗ 构建失败
    exit /b 1
)

if not exist "%APK_PATH%" (
    echo   ✗ APK 文件不存在
    exit /b 1
)

echo   ✓ APK 构建成功
for %%A in ("%APK_PATH%") do set SIZE=%%~zA
set /A SIZE_MB=SIZE / 1048576
echo   文件大小: !SIZE_MB! MB
echo.

echo [5/7] 卸载旧版本...
"%ADB%" uninstall %PACKAGE_NAME% >nul 2>&1
echo   ✓ 完成
echo.

echo [6/7] 安装 APK...
"%ADB%" install -r "%APK_PATH%"
if errorlevel 1 (
    echo   ✗ 安装失败
    exit /b 1
)
echo   ✓ 安装成功
echo.

echo [7/7] 启动应用...
"%ADB%" logcat -c
timeout /t 2 /nobreak >nul

echo.
echo 选择要启动的 Activity:
echo   [1] MainActivity (主界面 - 默认)
echo   [2] PolarAxisActivity (对极轴 - 动画优化)
echo   [3] FlatPolarAxisActivity (平对极轴 - 补正移除)
echo.

set CHOICE=1
set /p CHOICE=请选择 (1-3, 默认1):

if "%CHOICE%"=="2" (
    set ACTIVITY=.PolarAxisActivity
    set DESC=对极轴 (动画优化版)
) else if "%CHOICE%"=="3" (
    set ACTIVITY=.FlatPolarAxisActivity
    set DESC=平对极轴 (补正移除版)
) else (
    set ACTIVITY=.MainActivity
    set DESC=主界面
)

echo.
echo 正在启动 %DESC%...
"%ADB%" shell am start -n %PACKAGE_NAME%/%ACTIVITY%

timeout /t 2 /nobreak >nul

echo.
echo ════════════════════════════════════════
echo ✓ 应用已启动！
echo ════════════════════════════════════════
echo.
echo 【关键测试点】
echo.
if "%CHOICE%"=="2" (
    echo 【对极轴 Activity (动画优化)】
    echo   1. 缓慢旋转设备，观察指针转动
    echo   2. 指针应该平滑转动，不应该跳跃
    echo   3. 变化设备俯仰角，观察十字准星
    echo   4. 十字准星应该平滑跟随，不应该闪烁
    echo   5. 与之前版本对比，应该明显更流畅
) else if "%CHOICE%"=="3" (
    echo 【平对极轴 Activity (补正移除)】
    echo   1. 与对极轴对比位置差异
    echo   2. 十字准星应该向上移动约47°
    echo   3. 对准北极星所需的Pitch值应该改变
    echo   4. 记录实际的Pitch值用于验证
) else (
    echo 【主界面】
    echo   1. 观察主界面显示是否正常
    echo   2. 检查指南针指针是否平滑转动
    echo   3. 按钮是否正常响应
)
echo.
echo ════════════════════════════════════════
echo.
echo 【实时日志】(按 Ctrl+C 停止)
echo.

"%ADB%" logcat | findstr "PolarAxisActivity\|FlatPolarAxisActivity\|CompassView\|MainActivity"

echo.
echo ════════════════════════════════════════
pause
