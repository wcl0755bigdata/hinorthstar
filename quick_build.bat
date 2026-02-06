@echo off
cd /d "%~dp0"

echo 正在停止 Gradle 守护进程...
call gradlew.bat --stop

echo 正在清理构建缓存...
rmdir /s /q .gradle 2>nul
rmdir /s /q app\build 2>nul
rmdir /s /q build 2>nul

echo 正在重新编译...
call gradlew.bat assembleDebug --no-daemon

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ===== 编译成功 =====
    echo APK: app\build\outputs\apk\debug\app-debug.apk
    
    echo.
    echo 正在检查模拟器...
    adb devices | findstr "emulator" >nul
    if %ERRORLEVEL% NEQ 0 (
        echo 未检测到模拟器，请先启动模拟器
    ) else (
        echo 正在安装...
        adb install -r app\build\outputs\apk\debug\app-debug.apk
        echo 正在启动应用...
        adb shell am start -n com.example.hinorthstar/.MainActivity
        echo.
        echo ===== 测试完成 =====
    )
) else (
    echo.
    echo ===== 编译失败 =====
)
pause
