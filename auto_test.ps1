Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "自动编译、打包并测试" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan

$adb = "C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe"

Set-Location "c:\Users\god78\Documents\codearea\hiNorthstar"

Write-Host "[1/5] 清理Java进程..." -ForegroundColor Yellow
taskkill /F /IM java.exe /T 2>&1 | Out-Null
Start-Sleep -Seconds 2

Write-Host "[2/5] 编译APK..." -ForegroundColor Yellow
Write-Host "这需要1-2分钟，请等待..." -ForegroundColor Gray
.\gradlew.bat assembleDebug --no-daemon

if ($LASTEXITCODE -ne 0) {
    Write-Host "编译失败！" -ForegroundColor Red
    exit 1
}

$apkPath = "app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apkPath) {
    $size = (Get-Item $apkPath).Length / 1MB
    Write-Host "APK已生成: $([math]::Round($size, 2)) MB" -ForegroundColor Green
}

Write-Host "[3/5] 检查模拟器..." -ForegroundColor Yellow
$emulatorRunning = & $adb devices | Select-String "emulator"
if (-not $emulatorRunning) {
    Write-Host "启动模拟器..." -ForegroundColor Yellow
    Start-Process "C:\Users\god78\AppData\Local\Android\Sdk\emulator\emulator.exe" -ArgumentList "-avd","Pixel_4a_API_33"
    Write-Host "等待30秒..." -ForegroundColor Gray
    Start-Sleep -Seconds 30
}

Write-Host "[4/5] 安装APK..." -ForegroundColor Yellow
& $adb install -r $apkPath

Write-Host "[5/5] 启动应用..." -ForegroundColor Yellow
& $adb shell am start -n com.example.hinorthstar/.MainActivity

Write-Host ""
Write-Host "完成！请在模拟器中查看" -ForegroundColor Green
Read-Host "按回车退出"
