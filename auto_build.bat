@echo off
REM 自动打包脚本 - 无需人工干预
cd /d "%~dp0"

echo ========================================
echo 开始自动打包 Debug APK...
echo ========================================
echo.

REM 执行构建
call gradlew.bat assembleDebug

REM 检查构建结果
if %ERRORLEVEL% equ 0 (
    echo.
    echo ========================================
    echo [成功] APK 构建完成！
    echo ========================================
    echo.
    
    REM 检查APK文件是否存在
    if exist "app\build\outputs\apk\debug\app-debug.apk" (
        echo APK 文件位置:
        echo %~dp0app\build\outputs\apk\debug\app-debug.apk
        echo.
        
        REM 显示文件信息
        for %%A in ("app\build\outputs\apk\debug\app-debug.apk") do (
            set size=%%~zA
            echo 文件大小: %%~zA 字节
        )
        echo.
        echo 打包完成！
    ) else (
        echo 警告: APK 文件未找到
    )
) else (
    echo.
    echo ========================================
    echo [失败] 构建失败，错误码: %ERRORLEVEL%
    echo ========================================
    echo.
    echo 请检查上方的错误信息
)

echo.
echo 按任意键退出...
pause >nul
exit /b %ERRORLEVEL%
