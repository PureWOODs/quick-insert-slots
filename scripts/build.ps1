<#
Builds the mod from `src\` into `build\` (helper.jar + manifest + descriptors + resources).

The source is written in **Bitwig 6.1.4** obfuscated names, so it needs a compile jar made from a
6.1.4 `bitwig.jar`. Building against another version (6.1.7 is installed on this machine) fails at
javac with "cannot find symbol" for the obfuscated classes. Pass -CompileJar to reuse an existing
6.1.4 compile jar, or pass -BitwigJar pointing at a 6.1.4 install and let this script build one.

Usage:
  pwsh -File scripts\build.ps1
  pwsh -File scripts\build.ps1 -CompileJar D:\path\compile-6.1.4.jar

Defaults are for the author's machine; override them everywhere else.
#>
param(
    [string]$RepoRoot = (Split-Path -Parent $PSScriptRoot),
    # BML install that has the frameworks and the modkit (Patchbay Launcher install folder).
    [string]$Bml = 'C:\Users\Pure\AppData\Local\PatchbayLauncher\installs\BML-0.36.0-dev.17-windows',
    # Bitwig install that provides bitwig.jar and libs.jar.
    [string]$BitwigBin = 'D:\Bitwig Studio\bin',
    [string]$Jdk = 'D:\Java\jdk-25.0.2\bin',
    # An existing compile jar; when empty the script makes one from -BitwigJar.
    [string]$CompileJar = '',
    [string]$BitwigJar = '',
    [string]$Work = ''
)

$ErrorActionPreference = 'Stop'

if (-not $Work) { $Work = Join-Path ([IO.Path]::GetTempPath()) 'quick-insert-slots-build' }
if (-not $BitwigJar) {
    # prefer a saved 6.1.4 jar: the source is written in 6.1.4 names and `modkit finish` validates
    # the hook targets against whatever jar it is given
    $saved614 = 'D:\dhs\new1\modbuild\bw614\bitwig.jar'
    if (Test-Path $saved614) { $BitwigJar = $saved614 } else { $BitwigJar = Join-Path $BitwigBin 'bitwig.jar' }
}

foreach ($p in @("$Jdk\javac.exe", $BitwigJar, "$BitwigBin\libs.jar", "$Bml\modkit\bml-api.jar", "$Bml\modkit\bml-modkit.jar")) {
    if (-not (Test-Path $p)) { throw "missing: $p" }
}

$frameworks = @('action-menu-composition-framework', 'preferences-composition-framework',
                'panel-management-framework', 'notifications-framework')
$deps = @()
foreach ($f in $frameworks) {
    $jar = Join-Path $Bml "mods\$f\helper.jar"
    if (-not (Test-Path $jar)) { throw "missing framework: $jar (install $f in Patchbay first)" }
    $deps += $jar
}

$classes = Join-Path $Work 'classes'
if (Test-Path $Work) { Remove-Item -Recurse -Force $Work }
New-Item -ItemType Directory -Force -Path $classes | Out-Null

if (-not $CompileJar) {
    $CompileJar = Join-Path $Work 'compile.jar'
    & "$Jdk\java.exe" -jar "$Bml\modkit\bml-modkit.jar" compile-jar $BitwigJar $CompileJar
    if ($LASTEXITCODE -ne 0) { throw "compile-jar failed ($LASTEXITCODE)" }
}

$sourceRoot = Join-Path $RepoRoot 'src'
$files = Get-ChildItem -Recurse -Filter *.java $sourceRoot | ForEach-Object FullName
if (-not $files) { throw "no .java under $sourceRoot" }

$cp = @($CompileJar, "$BitwigBin\libs.jar", "$Bml\modkit\bml-api.jar") + $deps
& "$Jdk\javac.exe" --release 21 -proc:none -encoding UTF-8 -implicit:none `
    -sourcepath $sourceRoot -cp ($cp -join ';') -d $classes $files
if ($LASTEXITCODE -ne 0) { throw "javac failed ($LASTEXITCODE)" }

# finish: strips the @Hook annotations, rewrites bitwig.obf.* back to the real names and writes hooks.json
& "$Jdk\java.exe" -jar "$Bml\modkit\bml-modkit.jar" finish $classes (Join-Path $Work 'hooks.json') `
    $BitwigJar "$BitwigBin\libs.jar" @deps
if ($LASTEXITCODE -ne 0) { throw "modkit finish failed ($LASTEXITCODE)" }

$out = Join-Path $RepoRoot 'build'
if (Test-Path $out) { Remove-Item -Recurse -Force $out }
New-Item -ItemType Directory -Force -Path $out | Out-Null

& "$Jdk\jar.exe" --create --file (Join-Path $out 'helper.jar') -C $classes .
if ($LASTEXITCODE -ne 0) { throw "jar failed ($LASTEXITCODE)" }

foreach ($name in @('mod.json', 'actions.properties', 'panels.properties', 'preferences.properties', 'README.md')) {
    if (Test-Path (Join-Path $RepoRoot $name)) { Copy-Item (Join-Path $RepoRoot $name) $out -Force }
}
foreach ($dir in @('resources', 'slots')) {
    $from = Join-Path $RepoRoot $dir
    if (Test-Path $from) {
        Copy-Item $from (Join-Path $out $dir) -Recurse -Force
    }
}

"BUILD_OK -> $out"
Get-ChildItem $out | Select-Object Name, Length | Format-Table -AutoSize
