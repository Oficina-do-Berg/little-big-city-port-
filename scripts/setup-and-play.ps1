# Little Big City — PC Port First-Time Setup & Launcher Wizard
# Automatically detects OS language (PT / ES / EN), checks Java 21, opens a native
# Windows File Picker if the user hasn't placed the APK in the folder yet, extracts,
# compiles, and launches the native PC build!

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8

$RootDir = Split-Path -Parent $PSScriptRoot
Set-Location $RootDir

Add-Type -AssemblyName System.Windows.Forms
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.Windows.Forms.Application]::EnableVisualStyles()

$uiLang = (Get-UICulture).TwoLetterISOLanguageName.ToLowerInvariant()
if ($uiLang -eq 'pt') {
    $msgNeedJavaTitle = "Little Big City PC — Java 21 Necessário"
    $msgNeedJavaBody  = "O Java (JDK 21+) não foi encontrado no seu Windows.`n`nDeseja instalar o Java 21 Oficial (Eclipse Temurin) automaticamente agora via Windows Winget?"
    $msgPickApkTitle  = "Little Big City PC — Selecione o APK do Jogo"
    $msgPickApkPrompt = "Bem-vindo ao Little Big City PC Port!`n`nPara preparar o jogo pela primeira vez, selecione o seu arquivo 'Little Big City.apk' (versão Android v4.0.8 - 800x480)."
    $dlgApkTitle      = "Selecione o arquivo Little Big City.apk (v4.0.8)"
    $msgBadApk        = "O arquivo selecionado não parece ser o 'Little Big City.apk' oficial (v4.0.8 S800x480)."
    $msgBuilding      = "Preparando o Little Big City PC Port pela primeira vez (extraindo APK e compilando motor nativo)... Isso leva cerca de 15 a 30 segundos."
    $msgBuildFail     = "Ocorreu um erro durante a compilação inicial. Verifique a janela do terminal para detalhes."
} elseif ($uiLang -eq 'es') {
    $msgNeedJavaTitle = "Little Big City PC — Se requiere Java 21"
    $msgNeedJavaBody  = "No se encontró Java (JDK 21+) en tu Windows.`n`n¿Deseas instalar Java 21 Oficial (Eclipse Temurin) automáticamente ahora mediante Windows Winget?"
    $msgPickApkTitle  = "Little Big City PC — Selecciona el APK del Juego"
    $msgPickApkPrompt = "¡Bienvenido a Little Big City PC Port!`n`nPara configurar el juego por primera vez, selecciona tu archivo 'Little Big City.apk' (versión Android v4.0.8 - 800x480)."
    $dlgApkTitle      = "Selecciona el archivo Little Big City.apk (v4.0.8)"
    $msgBadApk        = "El archivo seleccionado no parece ser el 'Little Big City.apk' oficial (v4.0.8 S800x480)."
    $msgBuilding      = "Preparando Little Big City PC Port por primera vez (extrayendo APK y compilando motor nativo)... Esto tarda entre 15 y 30 segundos."
    $msgBuildFail     = "Ocurrió un error durante la compilación inicial. Revisa la ventana de la consola para más detalles."
} else {
    $msgNeedJavaTitle = "Little Big City PC — Java 21 Required"
    $msgNeedJavaBody  = "Java (JDK 21+) was not found on your Windows PC.`n`nWould you like to automatically install Official Java 21 (Eclipse Temurin) right now via Windows Winget?"
    $msgPickApkTitle  = "Little Big City PC — Select Game APK"
    $msgPickApkPrompt = "Welcome to Little Big City PC Port!`n`nFor the one-time initial setup, please select your 'Little Big City.apk' file (Android v4.0.8 - 800x480)."
    $dlgApkTitle      = "Select Little Big City.apk (v4.0.8)"
    $msgBadApk        = "The selected file does not appear to be a valid 'Little Big City.apk' (v4.0.8 S800x480)."
    $msgBuilding      = "Setting up Little Big City PC Port for the first time (extracting APK & building native engine)... This takes ~15-30 seconds."
    $msgBuildFail     = "An error occurred during initial build. Please check the console output for details."
}

function Find-JavaHome21 {
    # Check JAVA_HOME & PATH first
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
        return $env:JAVA_HOME
    }
    $cmd = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($cmd) {
        return Split-Path -Parent (Split-Path -Parent $cmd.Source)
    }
    # Check common Windows JDK install locations (Adoptium, Oracle, Microsoft, Gradle toolchains)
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

# 1. Ensure Java is available
$javaHome = Find-JavaHome21
if (-not $javaHome) {
    $ans = [System.Windows.Forms.MessageBox]::Show(
        $msgNeedJavaBody,
        $msgNeedJavaTitle,
        [System.Windows.Forms.MessageBoxButtons]::YesNo,
        [System.Windows.Forms.MessageBoxIcon]::Question
    )
    if ($ans -eq [System.Windows.Forms.DialogResult]::Yes) {
        $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
        if ($winget) {
            Write-Host "Installing Eclipse Temurin JDK 21 via winget..." -ForegroundColor Cyan
            & winget install --id EclipseAdoptium.Temurin.21.JDK -e --accept-source-agreements --accept-package-agreements
            $javaHome = Find-JavaHome21
        }
    }
    if (-not $javaHome) {
        Start-Process "https://adoptium.net/temurin/releases/?version=21&os=windows&arch=x64&package=jdk"
        exit 1
    }
}

$env:JAVA_HOME = $javaHome
$env:PATH = "$javaHome\bin;$env:PATH"

function Test-ValidLbcApk([string]$apkPath) {
    if (-not (Test-Path $apkPath)) { return $false }
    try {
        $z = [System.IO.Compression.ZipFile]::OpenRead($apkPath)
        $ok = ($z.GetEntry('classes.dex') -ne $null) -and ($z.GetEntry('assets/800x480/0') -ne $null)
        $z.Dispose()
        return $ok
    } catch {
        return $false
    }
}

# 2. Ensure game resources are extracted OR a valid APK is present (otherwise open native File Picker!)
$resReady = (Test-Path "$RootDir\game-resources\assets\800x480\0") -and (Test-Path "$RootDir\tools\classes.dex")
if (-not $resReady) {
    $foundApk = $null
    $rootApks = Get-ChildItem -Path $RootDir -Filter "*.apk" -File -ErrorAction SilentlyContinue
    foreach ($cand in $rootApks) {
        if (Test-ValidLbcApk $cand.FullName) {
            $foundApk = $cand.FullName
            break
        }
    }

    while (-not $foundApk) {
        $res = [System.Windows.Forms.MessageBox]::Show(
            $msgPickApkPrompt,
            $msgPickApkTitle,
            [System.Windows.Forms.MessageBoxButtons]::OKCancel,
            [System.Windows.Forms.MessageBoxIcon]::Information
        )
        if ($res -ne [System.Windows.Forms.DialogResult]::OK) {
            exit 0
        }

        $ofd = New-Object System.Windows.Forms.OpenFileDialog
        $ofd.Title = $dlgApkTitle
        $ofd.Filter = "Android APK (*.apk)|*.apk|All Files (*.*)|*.*"
        $ofd.InitialDirectory = [Environment]::GetFolderPath('UserProfile') + "\Downloads"
        if ($ofd.ShowDialog() -eq [System.Windows.Forms.DialogResult]::OK) {
            if (Test-ValidLbcApk $ofd.FileName) {
                $destApk = Join-Path $RootDir "Little Big City.apk"
                if ($ofd.FileName -ne $destApk) {
                    Copy-Item -LiteralPath $ofd.FileName -Destination $destApk -Force
                }
                $foundApk = $destApk
            } else {
                [System.Windows.Forms.MessageBox]::Show(
                    $msgBadApk,
                    $msgPickApkTitle,
                    [System.Windows.Forms.MessageBoxButtons]::OK,
                    [System.Windows.Forms.MessageBoxIcon]::Warning
                ) | Out-Null
            }
        } else {
            exit 0
        }
    }
}

# 3. Build native distribution if needed
$distJar = Join-Path $RootDir "build\install\little-big-city-pc\lib\lbc-core.jar"
$winNatives = Get-ChildItem -Path (Join-Path $RootDir "build\install\little-big-city-pc\lib") -Filter "lwjgl-glfw-*-natives-windows*.jar" -ErrorAction SilentlyContinue
$resMarker = Join-Path $RootDir "game-resources\assets\800x480\0"
if ((-not (Test-Path $distJar)) -or (-not $winNatives) -or (-not (Test-Path $resMarker))) {
    Write-Host ""
    Write-Host "======================================================================" -ForegroundColor Cyan
    Write-Host " $msgBuilding" -ForegroundColor Yellow
    Write-Host "======================================================================" -ForegroundColor Cyan
    Write-Host ""
    & "$RootDir\gradlew.bat" --no-daemon installDist
    if ($LASTEXITCODE -ne 0) {
        [System.Windows.Forms.MessageBox]::Show(
            $msgBuildFail,
            "Little Big City PC",
            [System.Windows.Forms.MessageBoxButtons]::OK,
            [System.Windows.Forms.MessageBoxIcon]::Error
        ) | Out-Null
        exit 1
    }
}

# 4. Launch native PC port cleanly without keeping a console window open
$javaw = Join-Path $javaHome "bin\javaw.exe"
if (-not (Test-Path $javaw)) {
    $javaw = "javaw.exe"
}
$cp = Join-Path $RootDir "build\install\little-big-city-pc\lib\*"
Start-Process -FilePath $javaw -WorkingDirectory $RootDir -ArgumentList @(
    "-Dfile.encoding=UTF-8",
    "-Djava.awt.headless=true",
    "-Xmx512m",
    "-Xverify:none",
    "-cp",
    "`"$cp`"",
    "lbc.pc.Main"
)
