@echo off
echo ========================================
echo 快速测试脚本（跳过clean）
echo ========================================

echo [1/5] 编译APK...
call gradlew.bat assembleDebug --no-daemon
if %ERRORLEVEL% NEQ 0 (
    echo 编译失败！详细错误请查看上方输出
    pause
    exit /b 1
)

echo [2/5] 安装APK到模拟器...
adb install -r app\build\outputs\apk\debug\app-debug.apk
if %ERRORLEVEL% NEQ 0 (
    echo 安装失败！
    pause
    exit /b 1
)

echo [3/5] 设置GPS位置（纬度22.7°）...
adb emu geo fix 113.0 22.7

echo [4/5] 启动平对极轴界面...
adb shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity

echo [5/5] 等待3秒后查看日志...
timeout /t 3 /nobreak

echo.
echo ========================================
echo 日志输出：
echo ========================================
adb logcat -d | findstr "平对极轴"

echo.
echo ========================================
echo 测试完成！
echo 预期：当Pitch=22.7°时，ΔAlt应该≈0°
echo ========================================
pause
