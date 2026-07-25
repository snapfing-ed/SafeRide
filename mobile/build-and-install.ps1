$apiKey = "ULOEIhgjonp4Gx4wOogxSwsfPoVvKhMf"

$ipObj = Get-NetIPAddress -AddressFamily IPv4 -InterfaceAlias "Wi-Fi" |
         Where-Object { $_.IPAddress -notlike "169.254.*" } |
         Select-Object -First 1

if (-not $ipObj -or -not $ipObj.IPAddress) {
    Write-Host "Could not find a Wi-Fi IPv4 address. Is the adapter connected?" -ForegroundColor Red
    exit 1
}

$ip = $ipObj.IPAddress.Trim()
$baseUrl = "http://${ip}:8080/api/v1"

Write-Host "Detected IP: [$ip]" -ForegroundColor Yellow
Write-Host "Full backend URL: $baseUrl" -ForegroundColor Cyan
Write-Host "Deleting old APK to guarantee a fresh build..." -ForegroundColor Yellow

Remove-Item -Path "build\app\outputs\flutter-apk\app-debug.apk" -ErrorAction SilentlyContinue

flutter build apk --debug `
    --dart-define=SAFERIDE_BASE_URL="$baseUrl" `
    --dart-define=SAFERIDE_MOBILE_API_KEY="$apiKey"

if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed - not installing." -ForegroundColor Red
    exit 1
}

if (-not (Test-Path "build\app\outputs\flutter-apk\app-debug.apk")) {
    Write-Host "Build reported success but APK not found - aborting install." -ForegroundColor Red
    exit 1
}

Write-Host "APK built successfully. Installing..." -ForegroundColor Green
flutter install --use-application-binary=build\app\outputs\flutter-apk\app-debug.apk