@echo off
echo 编译并安装APK...
call gradlew.bat assembleDebug
if %errorlevel% neq 0 (
    echo 编译失败！
    exit /b 1
)

echo.
echo 安装APK到模拟器...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk

echo.
echo 设置GPS位置 (纬度22.7)...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe emu geo fix 113.0 22.7

echo.
echo 启动平对极轴界面...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity

timeout /t 3

echo.
echo 模拟姿态1: Pitch=0 (水平)...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe shell "content insert --uri content://settings/system --bind name:s:accelerometer_rotation --bind value:i:0"
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe emu sensor set rotation 0:0:0

timeout /t 2
echo 查看日志...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe logcat -d | findstr "平对极轴调试信息" -A 10

echo.
echo 模拟姿态2: Pitch=22.7 (等于纬度，应该重合)...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe emu sensor set rotation 0:22.7:0

timeout /t 2
echo 查看日志...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe logcat -d | findstr "平对极轴调试信息" -A 10

echo.
echo 测试完成！
echo 请在模拟器中观察：
echo - 当Pitch=22.7时，十字准星应该与中心圆点重合
echo - ΔAlt差异应该接近0度
pause
