$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$javaRoot = Join-Path $env:ProgramFiles 'Java'

$jdk = @('jdk-21*', 'jdk-17*') |
    ForEach-Object {
        Get-ChildItem $javaRoot -Directory -Filter $_ -ErrorAction SilentlyContinue |
            Where-Object { Test-Path (Join-Path $_.FullName 'bin\jpackage.exe') } |
            Select-Object -First 1
    } |
    Select-Object -First 1

if (-not $jdk) {
    throw "A full JDK with jpackage was not found under $javaRoot. Install JDK 17 or newer."
}

$env:JAVA_HOME = $jdk.FullName
$env:Path = (Join-Path $jdk.FullName 'bin') + ';' + $env:Path

Push-Location $projectRoot
try {
    & mvn clean package
    if ($LASTEXITCODE -ne 0) {
        throw "Maven build failed with exit code $LASTEXITCODE."
    }

    $jarName = 'AutoCareCenter-1.0-SNAPSHOT.jar'
    $jarPath = Join-Path $projectRoot "target\$jarName"
    if (-not (Test-Path $jarPath)) {
        throw "Expected packaged application JAR was not created: $jarPath"
    }

    $distDir = Join-Path $projectRoot 'dist'
    $appImageDir = Join-Path $distDir 'GamageOilMart'
    $stagingDir = Join-Path $distDir 'staging'
    $stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
    $zipPath = Join-Path $distDir "GamageOilMart-Windows-x64-$stamp.zip"
    New-Item -ItemType Directory -Path $distDir -Force | Out-Null
    if (Test-Path $appImageDir) {
        Remove-Item $appImageDir -Recurse -Force
    }
    if (Test-Path $stagingDir) {
        Remove-Item $stagingDir -Recurse -Force
    }
    New-Item -ItemType Directory -Path $stagingDir -Force | Out-Null
    Copy-Item $jarPath $stagingDir

    & (Join-Path $jdk.FullName 'bin\jpackage.exe') `
        --type app-image `
        --name GamageOilMart `
        --input $stagingDir `
        --main-jar $jarName `
        --main-class lk.ijse.AutoCareCenter.LauncherWrapper `
        --icon (Join-Path $projectRoot 'app_icon.ico') `
        --dest $distDir `
        --java-options '--add-opens=java.base/java.lang.reflect=ALL-UNNAMED'

    if ($LASTEXITCODE -ne 0) {
        throw "jpackage failed with exit code $LASTEXITCODE."
    }

    # Bundle the separate Windows updater script into the app image
    $updaterSrc = Join-Path $projectRoot 'updater.ps1'
    if (Test-Path $updaterSrc) {
        Copy-Item -Path $updaterSrc -Destination (Join-Path $appImageDir 'updater.ps1') -Force
    }

    Remove-Item $stagingDir -Recurse -Force
    Compress-Archive -Path (Join-Path $appImageDir '*') -DestinationPath $zipPath -CompressionLevel Optimal
    Write-Host "Portable app created: $appImageDir\GamageOilMart.exe"
    Write-Host "Copy this complete ZIP to the other PC and extract it before launching the EXE: $zipPath"
    Write-Host 'The target PC must also have MySQL Server running with the configured database credentials.'
}
finally {
    Pop-Location
}
