# Stop Gradle Daemon and Build
$ErrorActionPreference = "Continue"
$workspaceDir = "c:\Users\god78\Documents\codearea\hiNorthstar"

Set-Location $workspaceDir

Write-Host "Step 1: Stopping Gradle daemon..."
& "$workspaceDir\gradlew.bat" --stop
Start-Sleep -Seconds 2

Write-Host ""
Write-Host "Step 2: Building APK..."
Write-Host ""

& "$workspaceDir\gradlew.bat" assembleDebug --no-daemon

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "[SUCCESS] Build Complete!"
    
    $apkPath = "$workspaceDir\app\build\outputs\apk\debug\app-debug.apk"
    if (Test-Path $apkPath) {
        $fileInfo = Get-Item $apkPath
        $sizeMB = [math]::Round($fileInfo.Length/1MB, 2)
        Write-Host "APK: $($fileInfo.FullName) ($sizeMB MB)"
        exit 0
    }
} else {
    Write-Host "[FAILED] Build failed"
    exit $LASTEXITCODE
}
