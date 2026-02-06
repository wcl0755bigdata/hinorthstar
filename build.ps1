# PowerShell构建脚本
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

Write-Host "开始构建APK..." -ForegroundColor Green

# 执行Gradle构建
& .\gradlew.bat assembleDebug

if ($LASTEXITCODE -eq 0) {
    Write-Host "`n构建成功！" -ForegroundColor Green
    Write-Host "APK文件位置: app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor Cyan
    
    # 检查文件是否存在
    if (Test-Path "app\build\outputs\apk\debug\app-debug.apk") {
        $fileSize = (Get-Item "app\build\outputs\apk\debug\app-debug.apk").Length / 1MB
        Write-Host ("APK大小: {0:N2} MB" -f $fileSize) -ForegroundColor Cyan
    }
} else {
    Write-Host "`n构建失败！错误代码: $LASTEXITCODE" -ForegroundColor Red
    exit $LASTEXITCODE
}
