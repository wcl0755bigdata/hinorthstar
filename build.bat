@echo off
REM 编译脚本
cd /d "%~dp0"
echo Attempting to build with Gradle wrapper...

REM 检查gradle-wrapper.jar是否存在
if not exist "gradle\wrapper\gradle-wrapper.jar" (
    echo gradle-wrapper.jar not found. Downloading...
    powershell -Command "(New-Object Net.WebClient).DownloadFile('https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar', 'gradle/wrapper/gradle-wrapper.jar')"
)

REM 执行gradle build
call gradlew.bat build -Dorg.gradle.jvmargs="-Xmx1024m"

if %ERRORLEVEL% equ 0 (
    echo Build successful!
    echo APK file should be at: app\build\outputs\apk\debug\app-debug.apk
) else (
    echo Build failed with error code %ERRORLEVEL%
)

pause
