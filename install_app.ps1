$adb = "C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe"

Write-Host "等待模拟器启动中..."
for ($i=1; $i -le 30; $i++) {
    Start-Sleep 1
    $devices = & $adb devices | Select-String "emulator"
    if ($devices) {
        Write-Host "模拟器已就绪!"
        Start-Sleep 5
        break
    }
    Write-Host "等待... $i/30"
}

Write-Host "安装APK..."
& $adb install -r c:\Users\god78\Documents\codearea\hiNorthstar\app\build\outputs\apk\debug\app-debug.apk

Write-Host "启动应用..."
& $adb shell am start -n com.example.hinorthstar/.MainActivity

Write-Host "完成!"
