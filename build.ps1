param(
    [string]$Sdk = $env:ANDROID_SDK_ROOT,
    [string]$Jdk = $env:JAVA_HOME,
    [string]$Output
)

$ErrorActionPreference = 'Stop'
if (!$Sdk) { $Sdk = $env:ANDROID_HOME }
if (!$Sdk) { $Sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
if (!$Jdk) { $Jdk = Join-Path $env:ProgramFiles 'Android/Android Studio/jbr' }

$project = $PSScriptRoot
$build = Join-Path $project 'build'
$tools = Join-Path $Sdk 'build-tools/36.0.0'
$platform = Join-Path $Sdk 'platforms/android-34/android.jar'
$bin = Join-Path $Jdk 'bin'
if (!$Output) { $Output = Join-Path $build 'CineMap.apk' }
if (![IO.Path]::IsPathRooted($Output)) { $Output = Join-Path (Get-Location).Path $Output }

function Invoke-Checked([string]$Program, [string[]]$Arguments) {
    & $Program @Arguments
    if ($LASTEXITCODE -ne 0) { throw "$Program exited with code $LASTEXITCODE" }
}

$classes = Join-Path $build ('classes-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $classes -Force | Out-Null
New-Item -ItemType Directory -Path (Split-Path -Parent $Output) -Force | Out-Null
$resources = Join-Path $build 'resources.zip'
$raw = Join-Path $classes 'resources.apk'
$withDex = Join-Path $classes 'unsigned.apk'
$aligned = Join-Path $classes 'aligned.apk'
$dex = Join-Path $classes 'classes.dex'
$keystore = Join-Path $build 'debug.p12'
$aapt = Join-Path $tools 'aapt2.exe'
$java = Join-Path $bin 'java.exe'

try {
    Invoke-Checked $aapt @('compile', '--dir', (Join-Path $project 'res'), '-o', $resources)
    Invoke-Checked $aapt @('link', '-I', $platform, '--manifest',
        (Join-Path $project 'AndroidManifest.xml'), '--version-code', '1', '--version-name', '1.0',
        '-o', $raw, $resources)
    $sources = @(Get-ChildItem -LiteralPath (Join-Path $project 'src') -Recurse -Filter '*.java' |
        ForEach-Object FullName)
    Invoke-Checked (Join-Path $bin 'javac.exe') (@('--release', '8', '-Xlint:-options', '-encoding', 'UTF-8',
        '-classpath', $platform, '-d', $classes) + $sources)
    $bytecode = @(Get-ChildItem -LiteralPath $classes -Recurse -Filter '*.class' |
        ForEach-Object FullName)
    Invoke-Checked $java (@('-cp', (Join-Path $tools 'lib/d8.jar'), 'com.android.tools.r8.D8',
        '--min-api', '23', '--lib', $platform, '--output', $classes) + $bytecode)
    Copy-Item -LiteralPath $raw -Destination $withDex
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::Open($withDex, 'Update')
    try {
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $dex, 'classes.dex') | Out-Null
    } finally {
        $zip.Dispose()
    }
    Invoke-Checked (Join-Path $tools 'zipalign.exe') @('-f', '4', $withDex, $aligned)
    if (!(Test-Path -LiteralPath $keystore)) {
        Invoke-Checked (Join-Path $bin 'keytool.exe') @('-genkeypair', '-storetype', 'PKCS12',
            '-keystore', $keystore, '-storepass', 'android', '-alias', 'androiddebugkey',
            '-dname', 'CN=CineMap Debug', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '3650')
    }
    $signer = Join-Path $tools 'lib/apksigner.jar'
    Invoke-Checked $java @('-jar', $signer, 'sign', '--ks', $keystore,
        '--ks-pass', 'pass:android', '--v4-signing-enabled', 'false', '--out', $Output, $aligned)
    Invoke-Checked $java @('-jar', $signer, 'verify', $Output)
    Write-Output $Output
} finally {
    $resolvedClasses = (Resolve-Path -LiteralPath $classes).Path
    $resolvedBuild = (Resolve-Path -LiteralPath $build).Path + [IO.Path]::DirectorySeparatorChar
    if ($resolvedClasses.StartsWith($resolvedBuild, [StringComparison]::OrdinalIgnoreCase)) {
        Remove-Item -LiteralPath $resolvedClasses -Recurse -Force
    }
}
