@echo off
REM ============================================
REM Android 应用自动打包脚本
REM ============================================
cd /d "%~dp0"
echo.
echo ========================================
echo    hiNorthstar 自动打包工具
echo ========================================
echo.

REM 设置颜色
color 0A

:MENU
echo 请选择打包类型:
echo.
echo [1] Debug 版本 (调试版)
echo [2] Release 版本 (发布版)
echo [3] 同时打包 Debug 和 Release
echo [4] 清理并重新打包 Debug
echo [5] 清理并重新打包 Release
echo [0] 退出
echo.
set /p choice="请输入选项 (0-5): "

if "%choice%"=="0" goto END
if "%choice%"=="1" goto BUILD_DEBUG
if "%choice%"=="2" goto BUILD_RELEASE
if "%choice%"=="3" goto BUILD_ALL
if "%choice%"=="4" goto CLEAN_DEBUG
if "%choice%"=="5" goto CLEAN_RELEASE

echo 无效选项，请重新选择！
echo.
goto MENU

:BUILD_DEBUG
echo.
echo [开始] 编译 Debug 版本...
echo ========================================
call gradlew.bat assembleDebug
if %ERRORLEVEL% equ 0 (
    echo.
    echo [成功] Debug 版本编译完成！
    echo APK 位置: app\build\outputs\apk\debug\app-debug.apk
    call :SHOW_APK_INFO debug
) else (
    echo.
    echo [失败] Debug 版本编译失败！错误码: %ERRORLEVEL%
)
goto CONTINUE

:BUILD_RELEASE
echo.
echo [开始] 编译 Release 版本...
echo ========================================
call gradlew.bat assembleRelease
if %ERRORLEVEL% equ 0 (
    echo.
    echo [成功] Release 版本编译完成！
    echo APK 位置: app\build\outputs\apk\release\app-release-unsigned.apk
    call :SHOW_APK_INFO release
) else (
    echo.
    echo [失败] Release 版本编译失败！错误码: %ERRORLEVEL%
)
goto CONTINUE

:BUILD_ALL
echo.
echo [开始] 同时编译 Debug 和 Release 版本...
echo ========================================
call gradlew.bat assemble
if %ERRORLEVEL% equ 0 (
    echo.
    echo [成功] 所有版本编译完成！
    echo.
    echo Debug APK: app\build\outputs\apk\debug\app-debug.apk
    echo Release APK: app\build\outputs\apk\release\app-release-unsigned.apk
    call :SHOW_APK_INFO debug
    call :SHOW_APK_INFO release
) else (
    echo.
    echo [失败] 编译失败！错误码: %ERRORLEVEL%
)
goto CONTINUE

:CLEAN_DEBUG
echo.
echo [开始] 清理并重新编译 Debug 版本...
echo ========================================
call gradlew.bat clean assembleDebug
if %ERRORLEVEL% equ 0 (
    echo.
    echo [成功] Debug 版本编译完成！
    echo APK 位置: app\build\outputs\apk\debug\app-debug.apk
    call :SHOW_APK_INFO debug
) else (
    echo.
    echo [失败] Debug 版本编译失败！错误码: %ERRORLEVEL%
)
goto CONTINUE

:CLEAN_RELEASE
echo.
echo [开始] 清理并重新编译 Release 版本...
echo ========================================
call gradlew.bat clean assembleRelease
if %ERRORLEVEL% equ 0 (
    echo.
    echo [成功] Release 版本编译完成！
    echo APK 位置: app\build\outputs\apk\release\app-release-unsigned.apk
    call :SHOW_APK_INFO release
) else (
    echo.
    echo [失败] Release 版本编译失败！错误码: %ERRORLEVEL%
)
goto CONTINUE

:SHOW_APK_INFO
set BUILD_TYPE=%1
set APK_DIR=app\build\outputs\apk\%BUILD_TYPE%
if "%BUILD_TYPE%"=="debug" (
    set APK_FILE=%APK_DIR%\app-debug.apk
) else (
    set APK_FILE=%APK_DIR%\app-release-unsigned.apk
)

if exist "%APK_FILE%" (
    echo.
    echo ----------------------------------------
    echo %BUILD_TYPE% APK 信息:
    echo ----------------------------------------
    for %%A in ("%APK_FILE%") do (
        echo 文件大小: %%~zA 字节 ^(~%%~zA bytes^)
        echo 文件路径: %%~fA
    )
    echo ----------------------------------------
)
goto :EOF

:CONTINUE
echo.
echo ========================================
echo.
pause
cls
goto MENU

:END
echo.
echo 感谢使用！再见！
timeout /t 2 >nul
exit /b 0
