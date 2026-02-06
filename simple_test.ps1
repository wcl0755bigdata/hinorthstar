Write-Host "=========================================="
Write-Host "编译打包测试"
Write-Host "=========================================="

cd c:\Users\god78\Documents\codearea\hiNorthstar

Write-Host "[1/5] 清理..."
taskkill /F /IM java.exe 2>$null
Start-Sleep 2

Write-Host "[2/5] 编译... (需要1-2分钟)"
.\gradlew.bat assembleDebug --no-daemon

Write-Host "[3/5] 检查模拟器..."
$adb = "C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe"
& $adb devices

Write-Host "[4/5] 安装..."
& $adb install -r app\build\outputs\apk\debug\app-debug.apk

Write-Host "[5/5] 启动..."
& $adb shell am start -n com.example.hinorthstar/.MainActivity

Write-Host "完成!"
