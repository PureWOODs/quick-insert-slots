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
    [string]$Work = '',
    [string]$OutputDirectory = ''
)

$ErrorActionPreference = 'Stop'

if (-not $Work) { $Work = [IO.Path]::GetTempPath() }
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

$workParent = [IO.Path]::GetFullPath($Work)
New-Item -ItemType Directory -Force -Path $workParent | Out-Null
$scratch = Join-Path $workParent ("quick-insert-slots-build-" + [guid]::NewGuid())
New-Item -ItemType Directory -Path $scratch | Out-Null
try {
    $classes = Join-Path $scratch 'classes'
    New-Item -ItemType Directory -Force -Path $classes | Out-Null

    if (-not $CompileJar) {
        $CompileJar = Join-Path $scratch 'compile.jar'
        & "$Jdk\java.exe" -jar "$Bml\modkit\bml-modkit.jar" compile-jar $BitwigJar $CompileJar
        if ($LASTEXITCODE -ne 0) { throw "compile-jar failed ($LASTEXITCODE)" }
    }

    $sourceRoot = Join-Path $RepoRoot 'src'
    $files = Get-ChildItem -LiteralPath $sourceRoot -Recurse -Filter *.java | ForEach-Object FullName
    if (-not $files) { throw "no .java under $sourceRoot" }

    # The annotations are required by modkit only. Derive them from the runtime manifest.
    $manifest = Get-Content -LiteralPath (Join-Path $RepoRoot 'mod.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    $helperName = $manifest.helper.class.Split('.')[-1]
    $originalHelper = @($files | Where-Object { [IO.Path]::GetFileNameWithoutExtension($_) -ceq $helperName })
    if ($originalHelper.Count -ne 1) { throw "Expected one helper source for $helperName" }
    $helperSource = [IO.File]::ReadAllText($originalHelper[0])
    foreach ($hook in $manifest.hooks) {
        $target = $manifest.targets.PSObject.Properties[$hook.target].Value
        if ($target.kind -ne 'method') { throw "Invalid hook target $($hook.target)" }
        $owner = $target.owner
        if (!$owner.Contains('.')) { $owner = "bitwig.obf.$owner" }
        $at = switch ($hook.transform) {
            'INSERT_AT_ENTRY' { 'ENTRY' }
            'WRAP_OBJECT_RETURN' { 'WRAP_RETURN' }
            default { throw "Unsupported hook transform $($hook.transform)" }
        }
        $method = [regex]::Escape($hook.bridge.method)
        $pattern = "(?m)^    public static [^\r\n]+ $method\("
        $declaration = [regex]::Match($helperSource, $pattern)
        if (!$declaration.Success) { throw "Missing bridge method $($hook.bridge.method)" }
        $annotation = "    @Hook(target = $owner.class, method = `"$($target.name)$($target.descriptor)`", at = At.$at, id = `"$($hook.id)`")"
        $helperSource = $helperSource.Insert($declaration.Index, "$annotation`n")
    }
    $generatedHelper = Join-Path $scratch "$helperName.java"
    [IO.File]::WriteAllText($generatedHelper, $helperSource, [Text.UTF8Encoding]::new($false))
    $files = @($files | Where-Object { $_ -cne $originalHelper[0] }) + @($generatedHelper)

    $cp = @($CompileJar, "$BitwigBin\libs.jar", "$Bml\modkit\bml-api.jar") + $deps
    & "$Jdk\javac.exe" --release 21 -proc:none -encoding UTF-8 -implicit:none `
        -sourcepath $sourceRoot -cp ($cp -join ';') -d $classes $files
    if ($LASTEXITCODE -ne 0) { throw "javac failed ($LASTEXITCODE)" }

    # finish: strips the @Hook annotations, rewrites bitwig.obf.* back to the real names and writes hooks.json
    & "$Jdk\java.exe" -jar "$Bml\modkit\bml-modkit.jar" finish $classes (Join-Path $scratch 'hooks.json') `
        $BitwigJar "$BitwigBin\libs.jar" @deps
    if ($LASTEXITCODE -ne 0) { throw "modkit finish failed ($LASTEXITCODE)" }

    $out = if ($OutputDirectory) { [IO.Path]::GetFullPath($OutputDirectory) } else { Join-Path $RepoRoot 'build' }
    if (Test-Path -LiteralPath $out) {
        if ($OutputDirectory) { throw "Build output already exists: $out" }
        if ((Get-Item -LiteralPath $out -Force).Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw "Build output is a link: $out"
        }
    }
    New-Item -ItemType Directory -Force -Path $out | Out-Null

    $jar = Join-Path $scratch 'helper.jar'
    & "$Jdk\jar.exe" --create --file $jar -C $classes .
    if ($LASTEXITCODE -ne 0) { throw "jar failed ($LASTEXITCODE)" }
    Copy-Item -LiteralPath $jar -Destination (Join-Path $out 'helper.jar') -Force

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
} finally {
    Remove-Item -LiteralPath $scratch -Recurse -Force
}
