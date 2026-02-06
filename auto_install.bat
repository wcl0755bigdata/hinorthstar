@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

set ADB=C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe
set APK=app\build\outputs\apk\debug\app-debug.apk

echo ================================
echo 自动安装到模拟器
echo ================================

echo.
echo [1/3] 等待模拟器启动...
set /a count=0
:wait_emulator
%ADB% devices | findstr "emulator" >nul
if %ERRORLEVEL% NEQ 0 (
    set /a count+=1
    if !count! GTR 60 (
        echo 超时：模拟器未在60秒内启动
        echo 请手动启动模拟器后重新运行此脚本
        pause
        exit /b 1
    )
    echo 等待中... !count!/60
    timeout /t 1 /nobreak >nul
    goto wait_emulator
)

echo 模拟器已就绪！
echo.

echo [2/3] 等待系统完全启动...
timeout /t 5 /nobreak >nul

echo [3/3] 安装 APK...
%ADB% install -r %APK%
if %ERRORLEVEL% NEQ 0 (
    echo 安装失败！
    pause
    exit /b 1
)

echo.
echo 启动应用...
%ADB% shell am start -n com.example.hinorthstar/.MainActivity

echo.
echo ================================
echo 安装完成！
echo ================================
echo.
echo 应用已启动，请在模拟器中测试
echo 点击"⚙️ 仰角补正校准"按钮进行校准测试
echo.
pause
