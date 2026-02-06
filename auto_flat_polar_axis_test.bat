@echo off
setlocal enabledelayedexpansion

set ROOT=%~dp0
cd /d "%ROOT%"

echo ========================================
echo 躺对了 - 自动编译打包与测试
echo ========================================

rem 1) 停止Gradle守护进程，减少文件锁定
call gradlew.bat --stop >nul 2>&1

rem 1.1) 强制结束可能占用文件的Java/Gradle进程
taskkill /F /IM java.exe >nul 2>&1
taskkill /F /IM javaw.exe >nul 2>&1

rem 1.2) 重启ADB，避免adb占用构建输出
adb kill-server >nul 2>&1
adb start-server >nul 2>&1

rem 2) 查找adb
set ADB=adb
for /f "delims=" %%A in ('where adb 2^>nul') do (
  set ADB=%%A
  goto :adb_found
)
:adb_found

rem 3) 尝试编译（失败则清理并重试一次）
call gradlew.bat assembleDebug --no-daemon --no-build-cache -Dorg.gradle.caching=false
if %ERRORLEVEL% NEQ 0 (
  echo 编译失败，尝试清理build目录后重试...
  rmdir /s /q app\build >nul 2>&1
  rmdir /s /q .gradle >nul 2>&1
  powershell -Command "Remove-Item -Path 'app\\build' -Recurse -Force -ErrorAction SilentlyContinue" >nul 2>&1
  powershell -Command "Remove-Item -Path '.gradle' -Recurse -Force -ErrorAction SilentlyContinue" >nul 2>&1
  call gradlew.bat assembleDebug --no-daemon --no-build-cache -Dorg.gradle.caching=false
  if %ERRORLEVEL% NEQ 0 (
    echo 编译仍失败，请确认是否有进程锁定文件。
    exit /b 1
  )
)

rem 4) 安装APK
"%ADB%" uninstall com.example.hinorthstar >nul 2>&1
"%ADB%" install -r app\build\outputs\apk\debug\app-debug.apk
if %ERRORLEVEL% NEQ 0 (
  echo APK安装失败。
  exit /b 1
)

rem 5) 设置GPS并启动Activity
"%ADB%" emu geo fix 113.0 22.7
"%ADB%" shell am start -n com.example.hinorthstar/.FlatPolarAxisActivity

rem 6) 打印日志（可观察关键字段）
timeout /t 3 /nobreak >nul
"%ADB%" logcat -d | findstr /i "FlatPolarAxisActivity hinorthstar polar"

echo.
echo 测试完成：请在模拟器中确认Pitch=当前纬度时十字准星是否与中心圆点重合。
endlocal
