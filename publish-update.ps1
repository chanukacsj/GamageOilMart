param(
    [Parameter(Mandatory = $true)][string]$Version,
    [string]$RepoOwner = 'chanukacsj',
    [string]$RepoName = 'GamageOilMart',
    [string]$TargetBranch = '',
    [string]$ReleaseNotes = "Bug fixes and improvements.",
    [string]$ReleaseNotesFile = ""
)

$ErrorActionPreference = 'Stop'

# Validate semantic version
if ($Version -notmatch '^\d+\.\d+\.\d+$') {
    throw "Invalid version '$Version'. Expected semantic version format: major.minor.patch (e.g. 1.0.1)."
}

# Require GitHub token from environment variable (never hardcoded)
$token = $env:GITHUB_TOKEN
if (-not $token) {
    throw "GITHUB_TOKEN environment variable is not set. Set it in your PowerShell session before running this script."
}

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
if ($ReleaseNotesFile -and (Test-Path $ReleaseNotesFile)) {
    $ReleaseNotes = Get-Content -Path $ReleaseNotesFile -Raw -Encoding UTF8
}

Push-Location $projectRoot
try {
    # 1. Update version.properties
    $versionFile = Join-Path $projectRoot 'src\main\resources\version.properties'
    @(
        "# Gamage Oil Mart POS Application Version",
        "# Updated automatically by publish-update.ps1",
        "app.version=$Version",
        "app.name=Gamage Oil Mart POS"
    ) | Set-Content -Path $versionFile -Encoding UTF8
    Write-Host "Updated version.properties to $Version"

    # 2. Run mvn clean test (stop if tests fail)
    Write-Host "Running mvn clean test..."
    & mvn clean test
    if ($LASTEXITCODE -ne 0) {
        throw "Tests failed (exit code $LASTEXITCODE). Aborting release publish."
    }

    # 3. Build Windows x64 app-image using existing package-windows.ps1
    Write-Host "Building Windows x64 package..."
    & (Join-Path $projectRoot 'package-windows.ps1')
    if ($LASTEXITCODE -ne 0) {
        throw "Windows packaging failed."
    }

    $distDir = Join-Path $projectRoot 'dist'
    $appImageDir = Join-Path $distDir 'GamageOilMart'
    $zipName = "GamageOilMart-Windows-x64-v$Version.zip"
    $zipPath = Join-Path $distDir $zipName
    if (Test-Path $zipPath) {
        Remove-Item $zipPath -Force
    }
    Compress-Archive -Path (Join-Path $appImageDir '*') -DestinationPath $zipPath -CompressionLevel Optimal

    # 4. Calculate SHA-256 checksum
    $sha256 = (Get-FileHash -Path $zipPath -Algorithm SHA256).Hash.ToLower()
    Write-Host "Package ZIP: $zipPath"
    Write-Host "SHA-256: $sha256"

    # 5. Generate update-manifest.json
    $tag = "v$Version"
    $downloadUrl = "https://github.com/$RepoOwner/$RepoName/releases/download/$tag/$zipName"
    $releaseDate = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
    $manifestObj = [ordered]@{
        version      = $Version
        releaseNotes = $ReleaseNotes
        downloadUrl  = $downloadUrl
        sha256       = $sha256
        releaseDate  = $releaseDate
    }
    $manifestPath = Join-Path $distDir 'update-manifest.json'
    $manifestObj | ConvertTo-Json -Depth 4 | Set-Content -Path $manifestPath -Encoding UTF8
    Write-Host "Generated manifest: $manifestPath"

    # 6. Create GitHub Release from the current working branch (never switch/merge branches)
    if (-not $TargetBranch) {
        $TargetBranch = (git branch --show-current).Trim()
    }
    if (-not $TargetBranch) {
        throw "Could not determine current Git branch. Specify -TargetBranch explicitly."
    }

    $headers = @{
        Authorization = "Bearer $token"
        Accept        = "application/vnd.github+json"
        "User-Agent"  = "GamageOilMart-Release-Publisher"
    }
    $releaseBody = @{
        tag_name         = $tag
        target_commitish = $TargetBranch
        name             = "Gamage Oil Mart POS $tag"
        body             = $ReleaseNotes
        draft            = $false
        prerelease       = $false
    } | ConvertTo-Json

    Write-Host "Creating GitHub Release $tag on $RepoOwner/$RepoName (target branch: $TargetBranch)..."
    $release = Invoke-RestMethod -Method Post `
        -Uri "https://api.github.com/repos/$RepoOwner/$RepoName/releases" `
        -Headers $headers `
        -ContentType "application/json" `
        -Body $releaseBody

    $uploadBase = $release.upload_url -replace '\{\?name,label\}$', ''

    # 7. Upload ZIP and manifest
    Write-Host "Uploading $zipName..."
    Invoke-RestMethod -Method Post `
        -Uri "$uploadBase?name=$zipName" `
        -Headers $headers `
        -ContentType "application/zip" `
        -InFile $zipPath | Out-Null

    Write-Host "Uploading update-manifest.json..."
    Invoke-RestMethod -Method Post `
        -Uri "$uploadBase?name=update-manifest.json" `
        -Headers $headers `
        -ContentType "application/json" `
        -InFile $manifestPath | Out-Null

    Write-Host "Release $tag published successfully: $($release.html_url)"
}
finally {
    Pop-Location
}
