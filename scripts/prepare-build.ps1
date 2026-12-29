# Used by build.bat. Finds a JDK 25+ (downloads Temurin into .jdk\ if there is none), fetches missing sounds the way
# scripts/fetch-sounds.sh does, and prints the JDK path as its only standard output. ASCII only (Windows PowerShell 5.1).
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$required = 25
$root = Split-Path -Parent $PSScriptRoot
$jdkDir = Join-Path $root '.jdk'

function Say($text) { [Console]::Error.WriteLine($text) }

function Test-Jdk($dir) {
    if (-not $dir) { return $false }
    # The release file avoids running javac, whose version goes to a different stream in old JDKs.
    $release = Join-Path $dir 'release'
    if (-not (Test-Path (Join-Path $dir 'bin/javac.exe')) -or -not (Test-Path $release)) { return $false }
    $match = Select-String -Path $release -Pattern '^JAVA_VERSION="(\d+)' | Select-Object -First 1
    return $match -and [int]$match.Matches[0].Groups[1].Value -ge $required
}

function Find-Jdk {
    $candidates = @($env:JAVA_HOME)
    $javac = Get-Command javac.exe -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($javac) { $candidates += Split-Path -Parent (Split-Path -Parent $javac.Source) }
    $parents = @($jdkDir)
    if ($env:ProgramFiles) {
        $parents += 'Java', 'Eclipse Adoptium', 'Microsoft', 'Zulu' | ForEach-Object { Join-Path $env:ProgramFiles $_ }
    }
    foreach ($parent in $parents) {
        if (Test-Path $parent) { $candidates += Get-ChildItem $parent -Directory | ForEach-Object { $_.FullName } }
    }
    foreach ($dir in $candidates) { if (Test-Jdk $dir) { return $dir } }
    return $null
}

Add-Type -AssemblyName System.IO.Compression.FileSystem

$jdk = Find-Jdk
if (-not $jdk) {
    $arch = if ($env:PROCESSOR_ARCHITECTURE -eq 'ARM64') { 'aarch64' } else { 'x64' }
    Say "JDK $required not found. Downloading Eclipse Temurin into .jdk ..."
    New-Item -ItemType Directory -Force $jdkDir | Out-Null
    $zip = Join-Path $jdkDir 'jdk.zip'
    Invoke-WebRequest -UseBasicParsing -OutFile $zip "https://api.adoptium.net/v3/binary/latest/$required/ga/windows/$arch/jdk/hotspot/normal/eclipse"
    [IO.Compression.ZipFile]::ExtractToDirectory($zip, $jdkDir)
    Remove-Item $zip
    $jdk = Find-Jdk
}

$sounds = Join-Path $root 'src/main/resources/assets/pomkotsmechs/sounds'
# The BGM audio is in the .dat files; the .ogg files next to them are placeholders.
if (-not (Test-Path (Join-Path $sounds 'se_gatling.ogg')) -or -not (Test-Path (Join-Path $sounds 'bgm/mass_theme.dat'))) {
    $jar = Join-Path ([IO.Path]::GetTempPath()) ([Guid]::NewGuid().ToString() + '.jar')
    try {
        # URL and checksum live in fetch-sounds.sh only.
        $script = Get-Content -Raw (Join-Path $PSScriptRoot 'fetch-sounds.sh')
        $url = [regex]::Match($script, '(?m)^URL="([^"]+)"').Groups[1].Value
        $sha = [regex]::Match($script, '(?m)^SHA512="([^"]+)"').Groups[1].Value
        Say 'Downloading the sound files ...'
        Invoke-WebRequest -UseBasicParsing -OutFile $jar $url
        if ((Get-FileHash -Algorithm SHA512 $jar).Hash -ne $sha) { throw 'checksum mismatch' }
        $archive = [IO.Compression.ZipFile]::OpenRead($jar)
        try {
            foreach ($entry in $archive.Entries) {
                if ($entry.FullName -notmatch '^assets/pomkotsmechs/sounds/((?:bgm/)?[A-Za-z0-9_\-]+\.(?:ogg|dat))$') { continue }
                $out = Join-Path $sounds $Matches[1]
                if (Test-Path $out) { continue }
                New-Item -ItemType Directory -Force (Split-Path -Parent $out) | Out-Null
                [IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $out)
            }
        } finally { $archive.Dispose() }
    } catch {
        Say "Warning: could not fetch the sounds ($_). The jar will miss some of them."
    } finally {
        if (Test-Path $jar) { Remove-Item $jar }
    }
}

if ($jdk) { Write-Output $jdk }
