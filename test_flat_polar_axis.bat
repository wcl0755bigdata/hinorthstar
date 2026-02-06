@echo off
echo ========================================
echo 平对极轴功能测试脚本
echo ========================================

echo [1/7] 停止Gradle daemon...
call gradlew.bat --stop

echo [2/7] 清理构建缓存...
call gradlew.bat clean

echo [3/7] 编译APK...
call gradlew.bat assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo 编译失败！
    pause
    exit /b 1
)

echo [4/7] 安装APK到模拟器...
adb install -r app\build\outputs\apk\debug\app-debug.apk
if %ERRORLEVEL% NEQ 0 (
    echo 安装失败！
    exit /b 1
)

echo [5/7] 设置模拟器GPS位置（纬度22.7°）...
adb emu geo fix 113.0 22.7

echo [6/7] 启动平对极轴界面...
adb shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity

echo [7/7] 等待3秒后查看日志...
timeout /t 3 /nobreak

echo.
echo ========================================
echo 实时日志输出（平对极轴调试信息）：
echo ========================================
adb logcat -d | findstr "平对极轴"

echo.
echo ========================================
echo 测试说明：
echo ========================================
echo 目标仰角 = -纬度 - 47 = -22.7 - 47 = -69.7°
echo 重合条件：当Pitch = 22.7°（纬度）时，两点应该重合
echo.
echo 在模拟器中测试：
echo 1. 打开Extended Controls（Ctrl+Shift+P）
echo 2. 选择Virtual sensors - Additional sensors
echo 3. 设置：Yaw=179.5, Pitch=22.7, Roll=0
echo 4. 观察十字准星与中心圆点是否重合
echo ========================================
