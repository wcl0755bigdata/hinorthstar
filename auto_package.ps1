# ============================================
# Android 应用自动打包脚本 (PowerShell)
# ============================================

$host.UI.RawUI.WindowTitle = "hiNorthstar 自动打包工具"

function Show-Menu {
    Clear-Host
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host "   hiNorthstar 自动打包工具" -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host ""
    Write-Host "请选择打包类型:" -ForegroundColor Yellow
    Write-Host ""
    Write-Host "[1] Debug 版本 (调试版)" -ForegroundColor White
    Write-Host "[2] Release 版本 (发布版)" -ForegroundColor White
    Write-Host "[3] 同时打包 Debug 和 Release" -ForegroundColor White
    Write-Host "[4] 清理并重新打包 Debug" -ForegroundColor White
    Write-Host "[5] 清理并重新打包 Release" -ForegroundColor White
    Write-Host "[0] 退出" -ForegroundColor Red
    Write-Host ""
}

function Build-Debug {
    Write-Host ""
    Write-Host "[开始] 编译 Debug 版本..." -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    & .\gradlew.bat assembleDebug
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] Debug 版本编译完成！" -ForegroundColor Green
        Write-Host "APK 位置: app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor White
        Show-ApkInfo "debug"
    } else {
        Write-Host ""
        Write-Host "[失败] Debug 版本编译失败！错误码: $LASTEXITCODE" -ForegroundColor Red
    }
}

function Build-Release {
    Write-Host ""
    Write-Host "[开始] 编译 Release 版本..." -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    & .\gradlew.bat assembleRelease
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] Release 版本编译完成！" -ForegroundColor Green
        Write-Host "APK 位置: app\build\outputs\apk\release\app-release-unsigned.apk" -ForegroundColor White
        Show-ApkInfo "release"
    } else {
        Write-Host ""
        Write-Host "[失败] Release 版本编译失败！错误码: $LASTEXITCODE" -ForegroundColor Red
    }
}

function Build-All {
    Write-Host ""
    Write-Host "[开始] 同时编译 Debug 和 Release 版本..." -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    & .\gradlew.bat assemble
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] 所有版本编译完成！" -ForegroundColor Green
        Write-Host ""
        Write-Host "Debug APK: app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor White
        Write-Host "Release APK: app\build\outputs\apk\release\app-release-unsigned.apk" -ForegroundColor White
        Show-ApkInfo "debug"
        Show-ApkInfo "release"
    } else {
        Write-Host ""
        Write-Host "[失败] 编译失败！错误码: $LASTEXITCODE" -ForegroundColor Red
    }
}

function Clean-BuildDebug {
    Write-Host ""
    Write-Host "[开始] 清理并重新编译 Debug 版本..." -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    & .\gradlew.bat clean assembleDebug
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] Debug 版本编译完成！" -ForegroundColor Green
        Write-Host "APK 位置: app\build\outputs\apk\debug\app-debug.apk" -ForegroundColor White
        Show-ApkInfo "debug"
    } else {
        Write-Host ""
        Write-Host "[失败] Debug 版本编译失败！错误码: $LASTEXITCODE" -ForegroundColor Red
    }
}

function Clean-BuildRelease {
    Write-Host ""
    Write-Host "[开始] 清理并重新编译 Release 版本..." -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    & .\gradlew.bat clean assembleRelease
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host ""
        Write-Host "[成功] Release 版本编译完成！" -ForegroundColor Green
        Write-Host "APK 位置: app\build\outputs\apk\release\app-release-unsigned.apk" -ForegroundColor White
        Show-ApkInfo "release"
    } else {
        Write-Host ""
        Write-Host "[失败] Release 版本编译失败！错误码: $LASTEXITCODE" -ForegroundColor Red
    }
}

function Show-ApkInfo {
    param (
        [string]$buildType
    )
    
    $apkDir = "app\build\outputs\apk\$buildType"
    
    if ($buildType -eq "debug") {
        $apkFile = "$apkDir\app-debug.apk"
    } else {
        $apkFile = "$apkDir\app-release-unsigned.apk"
    }
    
    if (Test-Path $apkFile) {
        $fileInfo = Get-Item $apkFile
        Write-Host ""
        Write-Host "----------------------------------------" -ForegroundColor Cyan
        Write-Host "$buildType APK 信息:" -ForegroundColor Yellow
        Write-Host "----------------------------------------" -ForegroundColor Cyan
        Write-Host "文件大小: $($fileInfo.Length) 字节 (~$([math]::Round($fileInfo.Length/1MB, 2)) MB)" -ForegroundColor White
        Write-Host "文件路径: $($fileInfo.FullName)" -ForegroundColor White
        Write-Host "修改时间: $($fileInfo.LastWriteTime)" -ForegroundColor White
        Write-Host "----------------------------------------" -ForegroundColor Cyan
    }
}

# 主循环
do {
    Show-Menu
    $choice = Read-Host "请输入选项 (0-5)"
    
    switch ($choice) {
        "1" { Build-Debug }
        "2" { Build-Release }
        "3" { Build-All }
        "4" { Clean-BuildDebug }
        "5" { Clean-BuildRelease }
        "0" {
            Write-Host ""
            Write-Host "感谢使用！再见！" -ForegroundColor Green
            Start-Sleep -Seconds 2
            exit
        }
        default {
            Write-Host ""
            Write-Host "无效选项，请重新选择！" -ForegroundColor Red
            Start-Sleep -Seconds 2
        }
    }
    
    if ($choice -ne "0") {
        Write-Host ""
        Write-Host "========================================" -ForegroundColor Cyan
        Write-Host ""
        Read-Host "按 Enter 继续..."
    }
} while ($choice -ne "0")
