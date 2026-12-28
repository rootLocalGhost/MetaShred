# Updates all Android libraries, plugins, and Gradle wrapper dependencies.
# Run from the repository root: .\scripts\update-deps.ps1

$ErrorActionPreference = "Stop"

Write-Host "Updating Gradle version catalog dependencies..." -ForegroundColor Green
.\gradlew.bat versionCatalogUpdate --interactive

Write-Host "Checking Gradle wrapper version..." -ForegroundColor Green
.\gradlew.bat wrapper --gradle-version=latest

Write-Host "Done. Review gradle\libs.versions.toml and run .\gradlew.bat testDebugUnitTest lintDebug assembleDebug" -ForegroundColor Cyan
