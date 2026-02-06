@echo off
echo [1/3] 清理Java进程...
taskkill /F /IM java.exe 2>nul
timeout /t 2 /nobreak >nul

echo [2/3] 删除build缓存...
cd /d c:\Users\god78\Documents\codearea\hiNorthstar
rmdir /s /q app\build 2>nul
rmdir /s /q build 2>nul

echo [3/3] 编译...
gradlew.bat assembleDebug --no-daemon

if %ERRORLEVEL% EQU 0 (
    echo 编译成功！
    dir app\build\outputs\apk\debug\app-debug.apk
) else (
    echo 编译失败！
)
pause
