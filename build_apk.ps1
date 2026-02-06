# PowerShell Auto Build Script
$ErrorActionPreference = "Continue"
$workspaceDir = "c:\Users\god78\Documents\codearea\hiNorthstar"

Write-Host "========================================"
Write-Host "Starting Auto Build Debug APK..."
Write-Host "========================================"
Write-Host ""

# Change to workspace directory
Set-Location $workspaceDir

# Execute build
Write-Host "Running: gradlew.bat assembleDebug"
Write-Host ""

# Run Gradle build
& "$workspaceDir\gradlew.bat" assembleDebug

if ($LASTEXITCODE -eq 0) {
    Write-Host ""
    Write-Host "========================================"
    Write-Host "[SUCCESS] APK Build Complete!"
    Write-Host "========================================"
    Write-Host ""
    
    $apkPath = "$workspaceDir\app\build\outputs\apk\debug\app-debug.apk"
    
    if (Test-Path $apkPath) {
        $fileInfo = Get-Item $apkPath
        Write-Host "APK File Info:"
        Write-Host "  Path: $($fileInfo.FullName)"
        $sizeMB = [math]::Round($fileInfo.Length/1MB, 2)
        Write-Host "  Size: $($fileInfo.Length) bytes (~$sizeMB MB)"
        Write-Host "  Time: $($fileInfo.LastWriteTime)"
        Write-Host ""
        Write-Host "Build Complete!"
        exit 0
    } else {
        Write-Host "Warning: APK file not found"
        exit 1
    }
} else {
    Write-Host ""
    Write-Host "========================================"
    Write-Host "[FAILED] Build failed with code: $LASTEXITCODE"
    Write-Host "========================================"
    exit $LASTEXITCODE
}
