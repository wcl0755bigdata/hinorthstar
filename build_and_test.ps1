#!/usr/bin/env powershell

# 设置Java环境
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"

# 切换到项目目录
cd c:\Users\god78\Documents\codearea\hiNorthstar

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "开始构建APK..." -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan

# 直接构建Debug APK（跳过clean）
Write-Host "执行: gradlew.bat assembleDebug" -ForegroundColor Yellow
.\gradlew.bat assembleDebug

# 检查构建结果
$apkPath = "app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apkPath) {
    Write-Host "`n========================================" -ForegroundColor Cyan
    Write-Host "✅ APK构建成功！" -ForegroundColor Green
    Write-Host "APK路径: $apkPath" -ForegroundColor Yellow
    $size = [math]::Round((Get-Item $apkPath).Length / 1MB, 2)
    Write-Host "文件大小: ${size}MB" -ForegroundColor Yellow
    Write-Host "========================================" -ForegroundColor Cyan
    
    # 检查ADB
    Write-Host "`n========================================" -ForegroundColor Cyan
    Write-Host "检查ADB连接状态..." -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Cyan
    
    $adbPath = "C:\Users\god78\AppData\Local\Android\Sdk\platform-tools\adb.exe"
    
    if (-Not (Test-Path $adbPath)) {
        Write-Host "❌ ADB未找到: $adbPath" -ForegroundColor Red
        Write-Host "请确保Android SDK已正确安装" -ForegroundColor Yellow
        exit 1
    }
    
    # 检查连接的设备
    Write-Host "`n检查连接的设备或模拟器..." -ForegroundColor Yellow
    $devices = & $adbPath devices | Select-Object -Skip 1 | Where-Object {$_ -match "device|emulator"} | Measure-Object
    
    if ($devices.Count -eq 0) {
        Write-Host "❌ 未检测到任何模拟器或设备！" -ForegroundColor Red
        Write-Host "`n请启动Android模拟器或连接Android设备" -ForegroundColor Yellow
        Write-Host "`nADB设备列表：" -ForegroundColor Cyan
        & $adbPath devices
        exit 1
    }
    
    Write-Host "`n✅ 检测到 $($devices.Count) 个设备/模拟器" -ForegroundColor Green
    & $adbPath devices
    
    # 安装APK
    Write-Host "`n========================================" -ForegroundColor Cyan
    Write-Host "安装APK到设备..." -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Cyan
    
    & $adbPath install -r $apkPath
    
    if ($LASTEXITCODE -eq 0) {
        Write-Host "`n✅ APK安装成功！" -ForegroundColor Green
        
        # 启动应用
        Write-Host "`n========================================" -ForegroundColor Cyan
        Write-Host "启动应用..." -ForegroundColor Green
        Write-Host "========================================" -ForegroundColor Cyan
        
        Start-Sleep -Seconds 2
        & $adbPath shell am start -n com.example.hinorthstar/.MainActivity
        
        if ($LASTEXITCODE -eq 0) {
            Write-Host "`n✅ 应用已启动！" -ForegroundColor Green
            Write-Host "应用包名: com.example.hinorthstar" -ForegroundColor Yellow
            Write-Host "主Activity: MainActivity" -ForegroundColor Yellow
            
            # 显示日志
            Write-Host "`n========================================" -ForegroundColor Cyan
            Write-Host "开始监听应用日志（按Ctrl+C停止）..." -ForegroundColor Green
            Write-Host "========================================" -ForegroundColor Cyan
            Write-Host "过滤日志中..." -ForegroundColor Yellow
            
            Start-Sleep -Seconds 2
            & $adbPath logcat -s "FlatPolarAxisActivity" -s "PolarAxisActivity" -s "MainActivity"
            
        } else {
            Write-Host "`n❌ 应用启动失败！" -ForegroundColor Red
            Write-Host "请检查应用是否正确安装和配置" -ForegroundColor Yellow
        }
    } else {
        Write-Host "`n❌ APK安装失败！" -ForegroundColor Red
        Write-Host "请检查设备连接和权限" -ForegroundColor Yellow
    }
    
} else {
    Write-Host "`n❌ APK构建失败！" -ForegroundColor Red
    Write-Host "预期路径: $apkPath" -ForegroundColor Yellow
    Write-Host "请检查上面的构建错误信息" -ForegroundColor Yellow
    exit 1
}
