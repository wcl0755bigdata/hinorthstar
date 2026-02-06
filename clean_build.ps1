# Clean and Build Script
$ErrorActionPreference = "Continue"
$workspaceDir = "c:\Users\god78\Documents\codearea\hiNorthstar"

Write-Host "========================================"
Write-Host "Step 1: Cleaning build directory..."
Write-Host "========================================"
Write-Host ""

Set-Location $workspaceDir

# Clean first
& "$workspaceDir\gradlew.bat" clean

Write-Host ""
Write-Host "========================================"
Write-Host "Step 2: Building Debug APK..."
Write-Host "========================================"
Write-Host ""

# Build
& "$workspaceDir\gradlew.bat" assembleDebug

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "========================================"
    Write-Host "[SUCCESS] Build Complete!"
    Write-Host "========================================"
    Write-Host ""
    
    $apkPath = "$workspaceDir\app\build\outputs\apk\debug\app-debug.apk"
    
    if (Test-Path $apkPath) {
        $fileInfo = Get-Item $apkPath
        Write-Host "APK File:"
        Write-Host "  $($fileInfo.FullName)"
        $sizeMB = [math]::Round($fileInfo.Length/1MB, 2)
        Write-Host "  Size: $sizeMB MB"
        Write-Host ""
        exit 0
    } else {
        Write-Host "APK file not found"
        exit 1
    }
} else {
    Write-Host ""
    Write-Host "[FAILED] Build failed"
    exit $LASTEXITCODE
}
