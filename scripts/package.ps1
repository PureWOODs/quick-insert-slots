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
    [string]$Work = ''
)

$ErrorActionPreference = 'Stop'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
if (-not $Work) { $Work = Join-Path ([IO.Path]::GetTempPath()) "quick-insert-slots-pack-$stamp" }

$buildArgs = @{ RepoRoot = $RepoRoot; Bml = $Bml; BitwigBin = $BitwigBin; Jdk = $Jdk; Work = (Join-Path $Work 'build') }
if ($CompileJar) { $buildArgs.CompileJar = $CompileJar }
if ($BitwigJar)  { $buildArgs.BitwigJar = $BitwigJar }
& (Join-Path $PSScriptRoot 'build.ps1') @buildArgs
if ($LASTEXITCODE -ne 0) { throw "build.ps1 failed ($LASTEXITCODE)" }

$manifest = Get-Content (Join-Path $RepoRoot 'mod.json') -Raw | ConvertFrom-Json
$id = $manifest.mod.id
$version = $manifest.mod.version

$stage = Join-Path $Work 'stage'
New-Item -ItemType Directory -Force -Path $stage | Out-Null
Copy-Item (Join-Path $RepoRoot 'build') (Join-Path $stage $id) -Recurse -Force
# the docs travel inside the package (the ones a user sees after importing)
foreach ($doc in @('README.md', 'README.zh-CN.md')) {
    $from = Join-Path $RepoRoot $doc
    if (Test-Path $from) { Copy-Item $from (Join-Path $stage "$id\$doc") -Force }
}

# ZipDir: java scripts\ZipDir.java <stageFolder> <outZip>
$tools = Join-Path $Work 'tools'
New-Item -ItemType Directory -Force -Path $tools | Out-Null
& "$Jdk\javac.exe" --release 21 -d $tools (Join-Path $PSScriptRoot 'ZipDir.java')
if ($LASTEXITCODE -ne 0) { throw "ZipDir compile failed ($LASTEXITCODE)" }

$distDir = Join-Path $RepoRoot 'dist'
New-Item -ItemType Directory -Force -Path $distDir | Out-Null
$zip = Join-Path $distDir "$id-$version.zip"
if (Test-Path $zip) { Remove-Item -Force $zip }
& "$Jdk\java.exe" -cp $tools ZipDir $stage $zip
if ($LASTEXITCODE -ne 0) { throw "ZipDir failed ($LASTEXITCODE)" }

$hash = (Get-FileHash $zip -Algorithm SHA256).Hash.ToLowerInvariant()
$size = (Get-Item $zip).Length
"PACKAGE_OK $zip"
"  size   $size"
"  sha256 $hash"

# optional: validate with Patchbay's own checker when the control jar is available
$control = Join-Path $Bml 'loader\app\bml-control.jar'
if (Test-Path $control) {
    $checkSrc = Join-Path (Join-Path $Work 'checksrc') 'dev\bitwigre\bml'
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
    if ($LASTEXITCODE -eq 0) {
        $modsDir = Join-Path $Work 'mods'
        New-Item -ItemType Directory -Force -Path $modsDir | Out-Null
        & "$Jdk\java.exe" -cp "$tools;$control" dev.bitwigre.bml.CheckMod $zip $modsDir
    }
}
