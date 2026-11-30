# Little Big City — RecompLauncher Windows Entrypoint (--prepare & synchronous Play)
# Runs strictly windowless during --prepare (printing `progress <0..1> <text>` lines)
# and synchronously during Play so RecompLauncher tracks playtime and backs up saves on exit.

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$RootDir = Split-Path -Parent $PSScriptRoot
Set-Location $RootDir

$isPrepare = $false
$gameApk = $null
$dataDir = $env:RECOMPLAUNCHER_DATA
$skipLauncher = ($env:RECOMPLAUNCHER -eq '1')
$extraArgs = @()

for ($i = 0; $i -lt $args.Length; $i++) {
    $a = [string]$args[$i]
    if ($a -eq '--prepare') {
        $isPrepare = $true
    } elseif ($a -eq '--skip-launcher') {
        $skipLauncher = $true
    } elseif ($a -eq '--game' -and ($i + 1) -lt $args.Length) {
        $gameApk = [string]$args[++$i]
    } elseif ($a.StartsWith('--game=')) {
        $gameApk = $a.Substring('--game='.Length)
    } elseif ($a -eq '--data' -and ($i + 1) -lt $args.Length) {
        $dataDir = [string]$args[++$i]
    } elseif ($a.StartsWith('--data=')) {
        $dataDir = $a.Substring('--data='.Length)
    } else {
        $extraArgs += $a
    }
}

if ([string]::IsNullOrWhiteSpace($dataDir)) {
    $dataDir = $RootDir
}

function Find-Java21Home {
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
        return $env:JAVA_HOME
    }
    $cmd = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($cmd) {
        return Split-Path -Parent (Split-Path -Parent $cmd.Source)
    }
    $searchRoots = @(
        "$env:ProgramFiles\Eclipse Adoptium",
        "$env:ProgramFiles\Java",
        "$env:ProgramFiles\Microsoft",
        "$env:USERPROFILE\.jdks",
        "$env:USERPROFILE\.gradle\jdks"
    )
    foreach ($root in $searchRoots) {
        if (Test-Path $root) {
            $dirs = Get-ChildItem -Path $root -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending
            foreach ($d in $dirs) {
                if (Test-Path (Join-Path $d.FullName "bin\java.exe")) {
                    return $d.FullName
                }
            }
        }
    }
    return $null
}

function Test-ValidLbcApk([string]$apkPath) {
    if ([string]::IsNullOrWhiteSpace($apkPath) -or -not (Test-Path -LiteralPath $apkPath)) {
        return $false
    }
    try {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $z = [System.IO.Compression.ZipFile]::OpenRead($apkPath)
        $ok = ($z.GetEntry('classes.dex') -ne $null) -and ($z.GetEntry('assets/800x480/0') -ne $null)
        $z.Dispose()
        return $ok
    } catch {
        return $false
    }
}

if ($isPrepare) {
    Write-Output "progress 0.05 Checking Java 21 runtime"
    $javaHome = Find-Java21Home
    if (-not $javaHome) {
        Write-Error "Java 21 (JDK 21) was not found. Install Eclipse Temurin JDK 21 and run setup again."
        exit 10
    }
    $env:JAVA_HOME = $javaHome
    $env:PATH = "$javaHome\bin;$env:PATH"

    Write-Output "progress 0.15 Validating Little Big City APK (v4.0.8 S800x480)"
    if (-not (Test-ValidLbcApk $gameApk)) {
        Write-Error "The selected file is not a valid Little Big City Android v4.0.8 (800x480) APK."
        exit 11
    }

    New-Item -ItemType Directory -Path $dataDir -Force | Out-Null
    Write-Output "progress 0.30 Extracting game assets and compiling native engine"

    & "$RootDir\gradlew.bat" --no-daemon installDist "-PlbcApk=$gameApk" "-PlbcData=$dataDir"
    if ($LASTEXITCODE -ne 0) {
        Write-Error "Gradle build failed during preparation."
        exit 12
    }

    Write-Output "progress 0.88 Installing native runtime into data folder"
    $srcLib = Join-Path $RootDir "build\install\little-big-city-pc\lib"
    $dstLib = Join-Path $dataDir "runtime\lib"
    if (-not (Test-Path (Join-Path $srcLib "lbc-core.jar"))) {
        Write-Error "Built runtime jars were not found in $srcLib."
        exit 12
    }
    if (Test-Path $dstLib) {
        Remove-Item -LiteralPath $dstLib -Recurse -Force
    }
    New-Item -ItemType Directory -Path $dstLib -Force | Out-Null
    Copy-Item -Path (Join-Path $srcLib "*") -Destination $dstLib -Force

    Write-Output "progress 1.00 Ready to play"
    exit 0
}

# Synchronous Play mode (RecompLauncher tracks process lifetime and exit code)
$javaHome = Find-Java21Home
if (-not $javaHome) {
    Write-Error "Java 21 (JDK 21) was not found."
    exit 10
}
$javaExe = Join-Path $javaHome "bin\java.exe"
if (-not (Test-Path $javaExe)) {
    $javaExe = "java.exe"
}

$dataRuntimeLib = Join-Path $dataDir "runtime\lib"
$buildRuntimeLib = Join-Path $RootDir "build\install\little-big-city-pc\lib"
if (Test-Path (Join-Path $dataRuntimeLib "lbc-core.jar")) {
    $cp = Join-Path $dataRuntimeLib "*"
} elseif (Test-Path (Join-Path $buildRuntimeLib "lbc-core.jar")) {
    $cp = Join-Path $buildRuntimeLib "*"
} else {
    Write-Error "Native runtime not found. Please run setup / prepare first."
    exit 12
}

$mainArgs = @("--data", $dataDir)
if ($skipLauncher) {
    $mainArgs += "--skip-launcher"
}
$mainArgs += $extraArgs

& $javaExe "-Dfile.encoding=UTF-8" "-Djava.awt.headless=true" "-Xmx512m" "-Xverify:none" "-cp" $cp "lbc.pc.Main" @mainArgs
exit $LASTEXITCODE
