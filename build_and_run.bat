@echo off
REM 设置Java环境
set JAVA_HOME=C:\Program Files\Java\jdk-17
set PATH=%JAVA_HOME%\bin;%PATH%

REM 切换到项目目录
cd /d c:\Users\god78\Documents\codearea\hiNorthstar

echo.
echo ========================================
echo 开始构建APK...
echo ========================================
echo.

REM 构建Debug APK
call gradlew.bat assembleDebug

REM 检查构建结果
if exist app\build\outputs\apk\debug\app-debug.apk (
    echo.
    echo ========================================
    echo APK构建成功！
    echo ========================================
    echo.
    
    REM 设置ADB路径
    set ADB=C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe
    
    REM 检查ADB
    if not exist %ADB% (
        echo ADB不存在: %ADB%
        pause
        exit /b 1
    )
    
    REM 检查连接的设备
    echo.
    echo 检查连接的设备或模拟器...
    %ADB% devices
    
    REM 等待用户确认是否继续
    echo.
    echo 即将安装APK到第一个检测到的设备...
    pause
    
    REM 安装APK
    echo.
    echo ========================================
    echo 安装APK...
    echo ========================================
    %ADB% install -r app\build\outputs\apk\debug\app-debug.apk
    
    echo.
    echo ========================================
    echo 启动应用...
    echo ========================================
    timeout /t 2 /nobreak
    %ADB% shell am start -n com.example.hinorthstar/.MainActivity
    
    echo.
    echo ========================================
    echo 应用已启动！
    echo ========================================
    echo.
    echo 监听日志...
    timeout /t 3 /nobreak
    %ADB% logcat | findstr "FlatPolarAxisActivity\|PolarAxisActivity\|MainActivity"
    
) else (
    echo.
    echo ❌ APK构建失败！
    echo 请检查上面的构建错误信息
    pause
    exit /b 1
)
