param(
    [Parameter(Mandatory = $true)][string]$PackageZip,
    [Parameter(Mandatory = $true)][string]$InstallDir,
    [Parameter(Mandatory = $true)][string]$ExpectedSha256,
    [Parameter(Mandatory = $true)][int]$PosPid,
    [Parameter(Mandatory = $true)][string]$ExePath,
    [int]$WaitTimeoutSeconds = 60,
    [switch]$NoRestart
)

$ErrorActionPreference = 'Stop'

# Paths outside install directory
$localData = if ($env:LOCALAPPDATA) { $env:LOCALAPPDATA } else { $env:TEMP }
$logDir = Join-Path $localData 'GamageOilMart\logs'
$logFile = Join-Path $logDir 'updater.log'
$lockFile = Join-Path $localData 'GamageOilMart\updates\updater.lock'
$backupDir = Join-Path $localData ("GamageOilMart\backups\install_" + (Get-Date -Format 'yyyyMMdd_HHmmss'))
$stagingDir = Join-Path $localData ("GamageOilMart\updates\staging_" + (Get-Date -Format 'yyyyMMdd_HHmmss'))

New-Item -ItemType Directory -Path $logDir -Force | Out-Null
New-Item -ItemType Directory -Path (Split-Path $lockFile -Parent) -Force | Out-Null

function Write-Log {
    param([string]$Message, [string]$Level = 'INFO')
    $line = "[{0}] [{1}] {2}" -f (Get-Date -Format 'yyyy-MM-dd HH:mm:ss'), $Level, $Message
    Add-Content -Path $logFile -Value $line -Encoding UTF8
    Write-Host $line
}

# 1. Single-instance lock
$lockStream = $null
try {
    $lockStream = [System.IO.File]::Open($lockFile, [System.IO.FileMode]::OpenOrCreate, [System.IO.FileAccess]::ReadWrite, [System.IO.FileShare]::None)
} catch {
    Write-Log "Another updater instance is already running. Exiting." "WARN"
    exit 10
}

$backupCreated = $false
$installStarted = $false

try {
    Write-Log "=== Gamage Oil Mart POS Updater Started ==="
    Write-Log "InstallDir: $InstallDir"
    Write-Log "PackageZip: $PackageZip"

    # Resolve & validate paths
    $resolvedInstall = [System.IO.Path]::GetFullPath($InstallDir)
    if (-not (Test-Path $PackageZip -PathType Leaf)) {
        throw "Update package ZIP not found: $PackageZip"
    }

    # 2. Wait for POS process to exit completely
    Write-Log "Waiting for POS process (PID $PosPid) to close..."
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    while ($sw.Elapsed.TotalSeconds -lt $WaitTimeoutSeconds) {
        $proc = Get-Process -Id $PosPid -ErrorAction SilentlyContinue
        if (-not $proc) {
            break
        }
        Start-Sleep -Milliseconds 500
    }
    $stillRunning = Get-Process -Id $PosPid -ErrorAction SilentlyContinue
    if ($stillRunning) {
        throw "POS process (PID $PosPid) did not close within $WaitTimeoutSeconds seconds."
    }
    Write-Log "POS process closed cleanly."

    # 3. Verify SHA-256 checksum
    Write-Log "Verifying SHA-256 checksum..."
    $actualHash = (Get-FileHash -Path $PackageZip -Algorithm SHA256).Hash.ToLower()
    $expectedHash = $ExpectedSha256.Trim().ToLower()
    if ($actualHash -ne $expectedHash) {
        throw "SHA-256 mismatch! Expected: $expectedHash, Actual: $actualHash"
    }
    Write-Log "SHA-256 checksum verified."

    # 4. Validate ZIP entries against path traversal (Zip Slip)
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($PackageZip)
    try {
        if ($zip.Entries.Count -eq 0) {
            throw "Update ZIP archive is empty."
        }
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -match '(\.\.|^[/\\]|^[a-zA-Z]:)') {
                throw "Unsafe ZIP entry detected: $($entry.FullName)"
            }
        }
    } finally {
        $zip.Dispose()
    }
    Write-Log "ZIP contents validated."

    # 5. Extract to temporary staging directory
    Write-Log "Extracting update package to staging directory..."
    New-Item -ItemType Directory -Path $stagingDir -Force | Out-Null
    Expand-Archive -Path $PackageZip -DestinationPath $stagingDir -Force
    Write-Log "Extraction completed."

    # 6. Create backup of existing installation
    if (Test-Path $resolvedInstall) {
        Write-Log "Creating backup of existing installation at: $backupDir"
        New-Item -ItemType Directory -Path $backupDir -Force | Out-Null
        Copy-Item -Path (Join-Path $resolvedInstall '*') -Destination $backupDir -Recurse -Force
        $backupCreated = $true
        Write-Log "Backup completed."
    } else {
        New-Item -ItemType Directory -Path $resolvedInstall -Force | Out-Null
    }

    # 7. Install new version safely (preserve external config/backups/logs if any exist inside installDir)
    $installStarted = $true
    Write-Log "Installing new application version..."
    $preserveNames = @('config', 'backups', 'logs', 'application.properties')
    Get-ChildItem -Path $resolvedInstall -Force | ForEach-Object {
        if ($preserveNames -notcontains $_.Name) {
            Remove-Item -Path $_.FullName -Recurse -Force
        }
    }
    Copy-Item -Path (Join-Path $stagingDir '*') -Destination $resolvedInstall -Recurse -Force
    Write-Log "New version installed successfully."

    # 8. Cleanup temporary staging and downloaded package
    if (Test-Path $stagingDir) {
        Remove-Item -Path $stagingDir -Recurse -Force -ErrorAction SilentlyContinue
    }
    Remove-Item -Path $PackageZip -Force -ErrorAction SilentlyContinue
    Write-Log "Temporary files cleaned up."

    # 9. Restart updated POS application
    if (-not $NoRestart -and (Test-Path $ExePath)) {
        Write-Log "Restarting POS application: $ExePath"
        Start-Process -FilePath $ExePath -WorkingDirectory $resolvedInstall
    }

    Write-Log "=== Update Completed Successfully ==="
    exit 0
}
catch {
    Write-Log "UPDATE FAILED: $($_.Exception.Message)" "ERROR"

    # Rollback if installation started and backup exists
    if ($installStarted -and $backupCreated -and (Test-Path $backupDir)) {
        try {
            Write-Log "Rolling back to previous installation from backup..." "WARN"
            $preserveNames = @('config', 'backups', 'logs', 'application.properties')
            Get-ChildItem -Path $InstallDir -Force -ErrorAction SilentlyContinue | ForEach-Object {
                if ($preserveNames -notcontains $_.Name) {
                    Remove-Item -Path $_.FullName -Recurse -Force -ErrorAction SilentlyContinue
                }
            }
            Copy-Item -Path (Join-Path $backupDir '*') -Destination $InstallDir -Recurse -Force
            Write-Log "Rollback completed successfully." "WARN"
        } catch {
            Write-Log "CRITICAL: Rollback failed: $($_.Exception.Message)" "ERROR"
        }
    }

    if (Test-Path $stagingDir) {
        Remove-Item -Path $stagingDir -Recurse -Force -ErrorAction SilentlyContinue
    }

    exit 1
}
finally {
    if ($lockStream) {
        $lockStream.Dispose()
    }
}
