@echo off
REM ====================================
REM 北极星指向仪 - 完全自动化测试脚本
REM ====================================

setlocal enabledelayedexpansion

chcp 65001 >nul
cls

echo.
echo ╔════════════════════════════════════════╗
echo ║   北极星指向仪 - 完全自动化测试      ║
echo ║    自动启动模拟器、构建、安装、测试   ║
echo ╚════════════════════════════════════════╝
echo.

REM 设置环境变量
set JAVA_HOME=C:\Program Files\Java\jdk-17
set ANDROID_SDK=C:\Users\god78\AppData\Local\Android\Sdk
set ADB=%ANDROID_SDK%\platform-tools\adb.exe
set EMULATOR=%ANDROID_SDK%\emulator\emulator.exe
set PROJECT_DIR=c:\Users\god78\Documents\codearea\hiNorthstar
set APK_PATH=%PROJECT_DIR%\app\build\outputs\apk\debug\app-debug.apk
set PACKAGE_NAME=com.example.hinorthstar

echo [检查环境] 验证工具链...
echo.

REM 验证Java
if exist "%JAVA_HOME%\bin\java.exe" (
    echo ✓ Java JDK: %JAVA_HOME%
) else (
    echo ✗ Java JDK 未找到
    goto ERROR
)

REM 验证Android SDK
if exist "%ANDROID_SDK%" (
    echo ✓ Android SDK: %ANDROID_SDK%
) else (
    echo ✗ Android SDK 未找到
    goto ERROR
)

REM 验证ADB
if exist "%ADB%" (
    echo ✓ ADB: %ADB%
) else (
    echo ✗ ADB 未找到
    goto ERROR
)

REM 验证Emulator
if exist "%EMULATOR%" (
    echo ✓ 模拟器: %EMULATOR%
) else (
    echo ⚠ 模拟器未找到，将继续尝试
)

echo.
echo [列表模拟器] 检查可用的Android Virtual Devices...
echo.

REM 列出可用的AVD
"%ADB%" kill-server >nul 2>&1
"%ADB%" start-server >nul 2>&1
timeout /t 2 /nobreak >nul

REM 获取AVD列表
"%EMULATOR%" -list-avds >avd_list.txt 2>&1

REM 检查是否有AVD
for /f %%A in ('type avd_list.txt ^| find /c /v ""') do set AVD_COUNT=%%A

if %AVD_COUNT% gtr 0 (
    echo 找到 %AVD_COUNT% 个模拟器配置：
    echo.
    type avd_list.txt
    echo.
    
    REM 取第一个AVD
    for /f "delims=" %%A in ('type avd_list.txt ^| findstr /r "^[a-zA-Z0-9_-]"') do (
        set AVD_NAME=%%A
        goto FOUND_AVD
    )
) else (
    echo ⚠ 未找到已配置的Android Virtual Device
    echo   请创建一个模拟器配置或连接真机
    goto CHECK_DEVICES
)

:FOUND_AVD
echo 将使用模拟器: %AVD_NAME%
echo.

echo [启动模拟器] 正在启动 %AVD_NAME%...
echo 这可能需要30-60秒...
echo.

REM 检查模拟器是否已运行
"%ADB%" devices | findstr /i "emulator" >nul
if errorlevel 1 (
    echo 启动新的模拟器实例...
    start "" "%EMULATOR%" -avd %AVD_NAME% -wipe-data -no-snapshot
    
    REM 等待模拟器启动
    echo 等待模拟器完全启动（最多120秒）...
    set WAIT=0
    :WAIT_EMULATOR
    timeout /t 5 /nobreak >nul
    "%ADB%" devices | findstr /i "emulator.*device" >nul
    if errorlevel 1 (
        set /A WAIT=!WAIT!+5
        if !WAIT! lss 120 (
            echo   还在启动... (!WAIT!秒)
            goto WAIT_EMULATOR
        )
    )
) else (
    echo ✓ 模拟器已在运行
)

echo.

:CHECK_DEVICES
echo [检查设备] 查询连接的设备或模拟器...
echo.
"%ADB%" devices
echo.

"%ADB%" devices | findstr /i "device emulator" >nul
if errorlevel 1 (
    echo ✗ 未检测到任何设备或模拟器！
    echo 请确保：
    echo   1. Android模拟器已启动，或
    echo   2. Android设备已连接并启用USB调试
    pause
    goto ERROR
)

echo ✓ 检测到设备/模拟器
echo.

echo [构建APK] 编译Debug版本...
echo.

cd /d "%PROJECT_DIR%"

REM 检查Gradle
if not exist "gradlew.bat" (
    echo ✗ gradlew.bat 不存在
    goto ERROR
)

REM 构建
call gradlew.bat assembleDebug
if errorlevel 1 (
    echo ✗ Gradle构建失败
    goto ERROR
)

REM 验证APK
if not exist "%APK_PATH%" (
    echo ✗ APK 生成失败: %APK_PATH%
    goto ERROR
)

echo ✓ APK构建成功
echo   路径: %APK_PATH%
for %%A in ("%APK_PATH%") do set SIZE=%%~zA
set /A SIZE_MB=SIZE / 1048576
echo   大小: !SIZE_MB! MB
echo.

echo [安装应用] 将APK安装到设备...
echo.

REM 卸载旧版本
"%ADB%" uninstall %PACKAGE_NAME% >nul 2>&1

REM 安装新版本
"%ADB%" install -r "%APK_PATH%"
if errorlevel 1 (
    echo ✗ 应用安装失败
    pause
    goto ERROR
)

echo ✓ 应用安装成功
echo.

echo [等待设备] 等待3秒后启动应用...
timeout /t 3 /nobreak

echo.
echo [启动应用] 选择测试Activity...
echo.
echo   1. 主界面 (MainActivity) - 快速总览
echo   2. 对极轴 (PolarAxisActivity) - 动画优化测试
echo   3. 平对极轴 (FlatPolarAxisActivity) - 补正系数测试
echo.

set /p ACTIVITY_CHOICE=请选择 (默认为1): 
if "%ACTIVITY_CHOICE%"=="" set ACTIVITY_CHOICE=1

if "%ACTIVITY_CHOICE%"=="1" (
    set ACTIVITY=.MainActivity
    set DESC=主界面
) else if "%ACTIVITY_CHOICE%"=="2" (
    set ACTIVITY=.PolarAxisActivity
    set DESC=对极轴 (动画优化版)
) else if "%ACTIVITY_CHOICE%"=="3" (
    set ACTIVITY=.FlatPolarAxisActivity
    set DESC=平对极轴 (补正移除版)
) else (
    set ACTIVITY=.MainActivity
    set DESC=主界面
)

echo.
echo [启动] %DESC%...
echo.

REM 清空日志
"%ADB%" logcat -c

REM 启动Activity
"%ADB%" shell am start -n %PACKAGE_NAME%/%ACTIVITY%

if errorlevel 1 (
    echo ✗ 启动失败
    pause
    goto ERROR
)

echo ✓ 应用已启动
echo.
echo ════════════════════════════════════════
echo 【测试说明】
echo ════════════════════════════════════════
echo.
echo 【主界面测试】
echo   ✓ 观察主界面显示是否正常
echo   ✓ 检查指南针是否平滑转动
echo.
echo 【对极轴Activity (动画优化)】
echo   ✓ 缓慢旋转设备，观察指针转动
echo   ✓ 观察指针是否平滑（不应该跳跃）
echo   ✓ 变化设备俯仰角，观察十字准星
echo   ✓ 十字准星应该平滑跟随（不应该闪烁）
echo.
echo 【平对极轴Activity (补正移除)】
echo   ✓ 与对极轴对比，观察十字准星位置差异
echo   ✓ 预期十字准星向上移动约47°
echo   ✓ 注意所需Pitch值是否改变
echo.
echo ════════════════════════════════════════
echo.
echo 【实时日志监控】下面显示应用日志...
echo 按 Ctrl+C 停止日志监控
echo.
echo ════════════════════════════════════════
echo.

REM 显示日志（带过滤）
"%ADB%" logcat PolarAxisActivity:V FlatPolarAxisActivity:V CompassView:V MainActivity:V *:S

echo.
echo.
echo ════════════════════════════════════════
echo 【测试完成】
echo ════════════════════════════════════════
echo.
echo 如需进行更多测试：
echo   - 再次运行此脚本选择不同Activity
echo   - 或手动使用: adb shell am start -n %PACKAGE_NAME%/.ActivityName
echo.

pause
exit /b 0

:ERROR
echo.
echo ════════════════════════════════════════
echo ✗ 执行出错
echo ════════════════════════════════════════
echo.
pause
exit /b 1
