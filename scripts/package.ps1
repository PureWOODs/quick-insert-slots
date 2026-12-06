<#
Builds, then packs `build\` into a Patchbay-installable zip at `dist\`.

The zip rules come from Patchbay's own installer (dev.bitwigre.bml.ModInstaller):
  * one top-level folder whose name equals mod.json's mod.id
  * mod.json inside that folder
  * no files outside the folder, no duplicate entries
  * no unsafe paths: no "..", no absolute paths, **no backslashes**
PowerShell's Compress-Archive writes backslashes on Windows and is therefore rejected, which is
why the zip is written by the small ZipDir.java in this folder.

Usage:
  pwsh -File scripts\package.ps1
  pwsh -File scripts\package.ps1 -CompileJar D:\path\compile-6.1.4.jar
#>
param(
    [string]$RepoRoot = (Split-Path -Parent $PSScriptRoot),
    [string]$Bml = 'C:\Users\Pure\AppData\Local\PatchbayLauncher\installs\BML-0.36.0-dev.17-windows',
    [string]$BitwigBin = 'D:\Bitwig Studio\bin',
    [string]$Jdk = 'D:\Java\jdk-25.0.2\bin',
    [string]$CompileJar = '',
    [string]$BitwigJar = '',
    [string]$Work = '',
    [string]$OutputZip = '',
    [switch]$SkipCheck
)

$ErrorActionPreference = 'Stop'
if (-not $Work) { $Work = [IO.Path]::GetTempPath() }
$workParent = [IO.Path]::GetFullPath($Work)
New-Item -ItemType Directory -Force -Path $workParent | Out-Null
$scratch = Join-Path $workParent ("quick-insert-slots-pack-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $scratch | Out-Null

try {
    $manifest = Get-Content -LiteralPath (Join-Path $RepoRoot 'mod.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    $id = $manifest.mod.id
    $version = $manifest.mod.version
    $stage = Join-Path $scratch 'stage'
    $buildArgs = @{
        RepoRoot = $RepoRoot
        Bml = $Bml
        BitwigBin = $BitwigBin
        Jdk = $Jdk
        Work = $scratch
        OutputDirectory = (Join-Path $stage $id)
    }
    if ($CompileJar) { $buildArgs.CompileJar = $CompileJar }
    if ($BitwigJar)  { $buildArgs.BitwigJar = $BitwigJar }
    & (Join-Path $PSScriptRoot 'build.ps1') @buildArgs
    if ($LASTEXITCODE -ne 0) { throw "build.ps1 failed ($LASTEXITCODE)" }

    # the docs travel inside the package (the ones a user sees after importing)
    foreach ($doc in @('README.md', 'README.zh-CN.md')) {
        $from = Join-Path $RepoRoot $doc
        if (Test-Path $from) { Copy-Item $from (Join-Path $stage "$id\$doc") -Force }
    }

    # ZipDir: java scripts\ZipDir.java <stageFolder> <outZip>
    $tools = Join-Path $scratch 'tools'
    New-Item -ItemType Directory -Force -Path $tools | Out-Null
    & "$Jdk\javac.exe" --release 21 -d $tools (Join-Path $PSScriptRoot 'ZipDir.java')
    if ($LASTEXITCODE -ne 0) { throw "ZipDir compile failed ($LASTEXITCODE)" }

    $zip = if ($OutputZip) { [IO.Path]::GetFullPath($OutputZip) } else { Join-Path $RepoRoot "dist\$id-$version.zip" }
    $zipDirectory = Split-Path -Parent $zip
    New-Item -ItemType Directory -Force -Path $zipDirectory | Out-Null
    $candidate = Join-Path $zipDirectory ("." + [guid]::NewGuid() + "-$id-$version.zip")
    & "$Jdk\java.exe" -cp $tools ZipDir $stage $candidate
    if ($LASTEXITCODE -ne 0) { throw "ZipDir failed ($LASTEXITCODE)" }

    $control = Join-Path $Bml 'loader\app\bml-control.jar'
    $checkResult = 'CHECK_SKIPPED (requested)'
    if (!$SkipCheck) {
        if (!(Test-Path -LiteralPath $control -PathType Leaf)) { throw "Missing package checker: $control" }
        $checkSrc = Join-Path (Join-Path $scratch 'checksrc') 'dev\bitwigre\bml'
        New-Item -ItemType Directory -Force -Path $checkSrc | Out-Null
        # ModInstaller is package-private, so the probe lives in its package.
        # Write without a BOM: PowerShell 5.1's Set-Content -Encoding UTF8 emits one and javac rejects it
        $checkCode = @'
package dev.bitwigre.bml;

import java.nio.file.Path;

public final class CheckMod {
    public static void main(String[] a) throws Exception {
        var checked = ModInstaller.check(Path.of(a[0]), Path.of(a[1]));
        System.out.println("CHECK_OK " + checked.id() + " " + checked.version());
    }
}
'@
        [IO.File]::WriteAllText((Join-Path $checkSrc 'CheckMod.java'), $checkCode, (New-Object System.Text.UTF8Encoding($false)))
        & "$Jdk\javac.exe" --release 21 -cp $control -d $tools (Join-Path $checkSrc 'CheckMod.java')
        if ($LASTEXITCODE -ne 0) { throw "CheckMod compile failed ($LASTEXITCODE)" }
        $modsDir = Join-Path $scratch 'mods'
        New-Item -ItemType Directory -Path $modsDir | Out-Null
        $checkResult = & "$Jdk\java.exe" -cp "$tools;$control" dev.bitwigre.bml.CheckMod $candidate $modsDir
        if ($LASTEXITCODE -ne 0 -or $checkResult -cne "CHECK_OK $id $version") {
            throw "Patchbay package validation failed ($LASTEXITCODE): $checkResult"
        }
    }

    $hash = (Get-FileHash -LiteralPath $candidate -Algorithm SHA256).Hash.ToLowerInvariant()
    $size = (Get-Item -LiteralPath $candidate).Length
    if (Test-Path -LiteralPath $zip) {
        [IO.File]::Replace($candidate, $zip, [NullString]::Value)
    } else {
        [IO.File]::Move($candidate, $zip)
    }
    "PACKAGE_OK $zip"
    "  size   $size"
    "  sha256 $hash"
    $checkResult
} finally {
    if ($candidate -and (Test-Path -LiteralPath $candidate)) {
        Remove-Item -LiteralPath $candidate -Force
    }
    Remove-Item -LiteralPath $scratch -Recurse -Force
}
