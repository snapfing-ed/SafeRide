$ErrorActionPreference = "Stop"
$apiKey = (Get-Content "C:\FOR EDWARD\SNAPFING\keys\saferide-api-key.txt" -Raw).Trim()
Set-Location "C:\FOR EDWARD\SNAPFING\saferide\mobile"
flutter build apk --release `
    --dart-define=SAFERIDE_BASE_URL="https://saferide-zm.duckdns.org/api/v1" `
    --dart-define=SAFERIDE_MOBILE_API_KEY="$apiKey"
Get-Item "build\app\outputs\flutter-apk\app-release.apk" | Select-Object FullName, Length
