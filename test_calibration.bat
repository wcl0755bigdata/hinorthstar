@echo off
echo ================================
echo 编译并测试校准功能
echo ================================

cd /d "%~dp0"

echo.
echo [1/5] 清理旧编译...
call gradlew.bat clean >nul 2>&1

echo [2/5] 编译 APK...
call gradlew.bat assembleDebug
if %ERRORLEVEL% NEQ 0 (
    echo 编译失败！
    pause
    exit /b 1
)

echo.
echo [3/5] 检查模拟器状态...
adb devices | findstr "emulator" >nul
if %ERRORLEVEL% NEQ 0 (
    echo 未检测到运行中的模拟器，正在启动...
    start "" "C:\Users\god78\AppData\Local\Android\Sdk\emulator\emulator.exe" -avd Pixel_4a_API_33
    echo 等待模拟器启动（60秒）...
    timeout /t 60 /nobreak >nul
)

echo.
echo [4/5] 安装 APK...
adb install -r app\build\outputs\apk\debug\app-debug.apk
if %ERRORLEVEL% NEQ 0 (
    echo 安装失败！
    pause
    exit /b 1
)

echo.
echo [5/5] 启动应用...
adb shell am start -n com.example.hinorthstar/.MainActivity
if %ERRORLEVEL% NEQ 0 (
    echo 启动失败！
    pause
    exit /b 1
)

echo.
echo ================================
echo 测试完成！
echo ================================
echo.
echo 应用已在模拟器中启动
echo 请点击"⚙️ 仰角补正校准"按钮进行测试
echo.
pause
