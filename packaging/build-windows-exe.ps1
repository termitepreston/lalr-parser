#Requires -Version 7.0
<#
.SYNOPSIS
Builds the Windows x64 portable executable with a bundled Java runtime.

.DESCRIPTION
Uses the JDK's jlink and jpackage to build a self-contained app-image, then packs
that directory into one self-extracting executable with Warp. The resulting .exe
needs no installed Java and is not an installer.

.PARAMETER Version
The application version, matching the Maven project version (for example 1.0.0).
#>
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [string]$Version
)

$ErrorActionPreference = 'Stop'

$Root = Split-Path -Parent $PSScriptRoot
Set-Location $Root

$AppName = 'LALR-Parser'
$Jar = "target/lalr-parser-$Version.jar"
if (-not (Test-Path -LiteralPath $Jar)) {
    throw "Missing $Jar; run: mvn -B -ntp package"
}

$Work = 'target/portable'
$Tools = Join-Path $Work 'tools'
$InputDir = Join-Path $Work 'input'
$RuntimeDir = Join-Path $Work 'runtime'
$AppImageDest = Join-Path $Work 'app-image'
$TempDir = Join-Path $Work 'tmp'
$DistDir = 'dist'
$Output = Join-Path $DistDir "$AppName-$Version-windows-x64.exe"

function Invoke-Checked {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [Parameter(Mandatory = $false)][string[]]$ArgumentList = @()
    )
    & $FilePath @ArgumentList
    if ($LASTEXITCODE -ne 0) {
        throw "$FilePath exited with code $LASTEXITCODE"
    }
}

# Warp-packer is pinned by version and digest. Update both when upgrading.
$WarpVersion = '1.3.0'
$WarpUrl = "https://github.com/kirbylink/warp/releases/download/v$WarpVersion/windows-x64.warp-packer.exe"
$WarpSha256 = '483726e0eb10a43167c03c8e4f27a2901741affd245e5ec8ed45509f9dcd7a8a'
$WarpPacker = Join-Path $Tools 'warp-packer.exe'

foreach ($Path in @($InputDir, $RuntimeDir, $AppImageDest, $TempDir)) {
    if (Test-Path -LiteralPath $Path) {
        Remove-Item -LiteralPath $Path -Recurse -Force
    }
}
New-Item -ItemType Directory -Force -Path $InputDir, $AppImageDest, $TempDir, $DistDir, $Tools | Out-Null

Copy-Item -LiteralPath $Jar -Destination $InputDir
Copy-Item -LiteralPath 'LICENSE' -Destination (Join-Path $InputDir 'LICENSE')
Copy-Item -LiteralPath 'packaging/THIRD-PARTY-NOTICES.md' -Destination (Join-Path $InputDir 'THIRD-PARTY-NOTICES.md')

Write-Host 'Building the Java runtime ...'
Invoke-Checked -FilePath 'jlink' -ArgumentList @(
    '--add-modules', 'java.base,java.desktop,java.logging,java.prefs',
    '--strip-debug', '--no-header-files', '--no-man-pages',
    '--output', $RuntimeDir
)

Write-Host 'Building the jpackage app-image ...'
Invoke-Checked -FilePath 'jpackage' -ArgumentList @(
    '--type', 'app-image',
    '--name', $AppName,
    '--app-version', $Version,
    '--vendor', 'Group 9',
    '--description', 'LALR(1) grammar analysis and LR parser workbench',
    '--copyright', 'Copyright (c) 2026 Alazar Gebremedhin',
    '--input', $InputDir,
    '--main-jar', "lalr-parser-$Version.jar",
    '--main-class', 'lalr.ui.Main',
    '--runtime-image', $RuntimeDir,
    '--icon', 'src/main/resources/branding/lalr-parser-icon.ico',
    '--dest', $AppImageDest,
    '--temp', $TempDir
)

if (-not (Test-Path -LiteralPath (Join-Path $Tools 'warp-packer.exe'))) {
    Write-Host 'Downloading warp-packer ...'
    Invoke-WebRequest -Uri $WarpUrl -OutFile $WarpPacker
}
$WarpHash = (Get-FileHash -Algorithm SHA256 -LiteralPath $WarpPacker).Hash.ToLowerInvariant()
if ($WarpHash -ne $WarpSha256) {
    throw "warp-packer digest mismatch; remove $WarpPacker and retry"
}

Write-Host 'Packing the single-file portable executable ...'
$AppImageDir = Join-Path $AppImageDest $AppName
if (-not (Test-Path -LiteralPath (Join-Path $AppImageDir "$AppName.exe"))) {
    throw "jpackage did not produce $AppName.exe in $AppImageDir"
}
if (Test-Path -LiteralPath $Output) {
    Remove-Item -LiteralPath $Output -Force
}
Invoke-Checked -FilePath $WarpPacker -ArgumentList @(
    'pack',
    '--arch', 'windows-x64',
    '--input-dir', $AppImageDir,
    '--exec', "$AppName.exe",
    '--hidden',
    '--prefix', $AppName,
    '--output', $Output
)

Write-Output $Output
