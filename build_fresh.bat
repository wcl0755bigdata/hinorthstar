@echo off
cd /d "%~dp0"
echo 开始清理...
call gradlew.bat clean
echo.
echo 开始编译...
call gradlew.bat assembleDebug
echo.
echo 编译完成，检查输出...
if exist app\build\outputs\apk\debug\app-debug.apk (
    echo APK生成成功！
    echo 位置: app\build\outputs\apk\debug\app-debug.apk
) else (
    echo 错误: APK生成失败
)
pause
