@echo off
echo ==========================================
echo 强制清理并编译
echo ==========================================

cd /d "%~dp0"

echo.
echo [1/4] 终止Java进程...
taskkill /F /IM java.exe /T 2>nul
taskkill /F /IM javaw.exe /T 2>nul
timeout /t 2 /nobreak >nul

echo [2/4] 删除构建缓存...
if exist "app\build" (
    rmdir /s /q "app\build" 2>nul
    timeout /t 1 /nobreak >nul
    if exist "app\build" (
        echo 警告: 部分文件无法删除，继续...
    ) else (
        echo 缓存已清除
    )
)

echo.
echo [3/4] 开始编译（无守护进程模式）...
echo 这可能需要1-2分钟...
call gradlew.bat assembleDebug --no-daemon --info > build_log.txt 2>&1

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========== 编译成功 ==========
    dir app\build\outputs\apk\debug\app-debug.apk | findstr "app-debug.apk"
    echo ==============================
) else (
    echo.
    echo ========== 编译失败 ==========
    type build_log.txt | findstr /C:"FAILURE" /C:"error" /C:"Error"
    echo 完整日志: build_log.txt
    echo ==============================
    pause
    exit /b 1
)

echo.
echo [4/4] 检查模拟器并安装...
C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe devices | findstr "emulator"
if %ERRORLEVEL% EQU 0 (
    echo 正在安装到模拟器...
    C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
    echo 正在启动应用...
    C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe shell am start -n com.example.hinorthstar/.MainActivity
    echo.
    echo ========== 完成 ==========
) else (
    echo 模拟器未运行，跳过安装
)

echo.
pause
