@echo off
echo ========================================
echo 重新打包并测试平对极轴功能
echo ========================================

cd /d "%~dp0"

echo [1/6] 停止Gradle后台进程...
call gradlew.bat --stop 2>nul

echo [2/6] 开始编译（这可能需要几分钟）...
call gradlew.bat assembleDebug --stacktrace --info

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ======================================== 
    echo 编译失败！错误代码: %ERRORLEVEL%
    echo ========================================
    pause
    exit /b 1
)

echo.
echo ========================================
echo 编译成功！
echo ========================================

if not exist "app\build\outputs\apk\debug\app-debug.apk" (
    echo APK文件未找到！
    pause
    exit /b 1
)

echo [3/6] 检查模拟器状态...
adb devices

echo [4/6] 安装APK到模拟器...
adb install -r app\build\outputs\apk\debug\app-debug.apk

if %ERRORLEVEL% NEQ 0 (
    echo 安装失败！请确保模拟器正在运行。
    pause
    exit /b 1
)

echo [5/6] 设置GPS位置（纬度22.7°）并启动应用...
adb emu geo fix 113.0 22.7
adb shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity

echo [6/6] 等待5秒后查看日志...
timeout /t 5 /nobreak

echo.
echo ========================================
echo 应用日志：
echo ========================================
adb logcat -d | findstr "平对极轴"

echo.
echo ========================================
echo 测试完成！
echo ========================================
echo 现在请在模拟器中：
echo 1. 按Ctrl+Shift+P打开Extended Controls
echo 2. 选择Virtual sensors - Additional sensors
echo 3. 设置Pitch=22.7 (等于纬度)
echo 4. 观察ΔAlt是否接近0°，十字准星是否与中心圆点重合
echo ========================================
pause
