#!/usr/bin/env bash
# ==============================================================================
# Little Big City — Native PC Port (Linux & macOS 1-Click Setup & Launcher)
# Supports:
#   - Linux (x86_64 & arm64 — Ubuntu, Mint, Fedora, Debian, Arch, SteamOS/Deck)
#   - macOS (Apple Silicon M1–M4 arm64 & Intel x86_64)
# ==============================================================================

set -u

SCRIPT_SOURCE="${BASH_SOURCE[0]}"
while [ -h "$SCRIPT_SOURCE" ]; do
    SCRIPT_DIR="$(cd -P "$(dirname "$SCRIPT_SOURCE")" && pwd)"
    SCRIPT_SOURCE="$(readlink "$SCRIPT_SOURCE")"
    [[ "$SCRIPT_SOURCE" != /* ]] && SCRIPT_SOURCE="$SCRIPT_DIR/$SCRIPT_SOURCE"
done
ROOT_DIR="$(cd -P "$(dirname "$SCRIPT_SOURCE")" && pwd)"
cd "$ROOT_DIR" || exit 1

OS_NAME="$(uname -s)"
ARCH_NAME="$(uname -m)"

case "$ARCH_NAME" in
    aarch64|arm64)
        IS_ARM64=1
        ADOPTIUM_ARCH="aarch64"
        ;;
    *)
        IS_ARM64=0
        ADOPTIUM_ARCH="x64"
        ;;
esac

JVM_ARGS=("-Dfile.encoding=UTF-8" "-Djava.awt.headless=true" "-Xmx512m" "-Xverify:none")

if [ "$OS_NAME" = "Darwin" ]; then
    IS_MAC=1
    ADOPTIUM_OS="mac"
    JVM_ARGS=("-XstartOnFirstThread" "${JVM_ARGS[@]}")
    if [ "$IS_ARM64" -eq 1 ]; then
        EXPECTED_NATIVES="natives-macos-arm64"
    else
        EXPECTED_NATIVES="natives-macos"
    fi
    # Clear quarantine bit on gradlew if downloaded as a ZIP via Safari/Chrome
    command -v xattr >/dev/null 2>&1 && xattr -dr com.apple.quarantine "$ROOT_DIR/gradlew" 2>/dev/null || true
else
    IS_MAC=0
    ADOPTIUM_OS="linux"
    if [ "$IS_ARM64" -eq 1 ]; then
        EXPECTED_NATIVES="natives-linux-arm64"
    else
        EXPECTED_NATIVES="natives-linux"
    fi
fi

# Parse optional RecompLauncher / CLI flags (--prepare, --game <apk>, --data <dir>, --skip-launcher)
IS_PREPARE=0
CLI_GAME_APK=""
CLI_DATA_DIR="${RECOMPLAUNCHER_DATA:-}"
CLI_SKIP_LAUNCHER=0
EXTRA_MAIN_ARGS=()
if [ "${RECOMPLAUNCHER:-0}" = "1" ]; then
    CLI_SKIP_LAUNCHER=1
fi

while [ "$#" -gt 0 ]; do
    case "$1" in
        --prepare)
            IS_PREPARE=1
            shift
            ;;
        --skip-launcher)
            CLI_SKIP_LAUNCHER=1
            shift
            ;;
        --game)
            CLI_GAME_APK="${2:-}"
            shift 2
            ;;
        --game=*)
            CLI_GAME_APK="${1#--game=}"
            shift
            ;;
        --data)
            CLI_DATA_DIR="${2:-}"
            shift 2
            ;;
        --data=*)
            CLI_DATA_DIR="${1#--data=}"
            shift
            ;;
        *)
            EXTRA_MAIN_ARGS+=("$1")
            shift
            ;;
    esac
done

# Detect system language (PT / ES / EN)
RAW_LANG="${LC_ALL:-${LC_MESSAGES:-${LANG:-en}}}"
RAW_LANG_LOWER="$(printf '%s' "$RAW_LANG" | tr '[:upper:]' '[:lower:]')"
case "$RAW_LANG_LOWER" in
    pt*)
        MSG_NEED_JAVA_TITLE="Little Big City PC — Java 21 Necessário"
        MSG_NEED_JAVA_BODY="O Java 21 (JDK 21+) não foi encontrado no seu sistema. Deseja baixar o Java 21 Oficial (Eclipse Temurin portátil, sem precisar de sudo/root) automaticamente agora?"
        MSG_DL_JAVA="Baixando Eclipse Temurin JDK 21 Oficial (portátil em ~/.jdks)..."
        MSG_PICK_APK_TITLE="Selecione o arquivo Little Big City.apk (v4.0.8 - 800x480)"
        MSG_PICK_APK_CLI="Arraste e solte o arquivo 'Little Big City.apk' (v4.0.8 - 800x480) aqui no terminal e aperte ENTER:"
        MSG_BAD_APK="O arquivo selecionado não parece ser o 'Little Big City.apk' válido (v4.0.8 S800x480)."
        MSG_BUILDING="Preparando o Little Big City PC Port pela primeira vez (extraindo APK e compilando motor nativo)... (~15-30s)"
        MSG_BUILD_FAIL="Ocorreu um erro durante a compilação inicial. Verifique as mensagens acima."
        ;;
    es*)
        MSG_NEED_JAVA_TITLE="Little Big City PC — Se requiere Java 21"
        MSG_NEED_JAVA_BODY="No se encontró Java 21 (JDK 21+) en tu sistema. ¿Deseas descargar Java 21 Oficial (Eclipse Temurin portátil, sin requerir sudo/root) automáticamente ahora?"
        MSG_DL_JAVA="Descargando Eclipse Temurin JDK 21 Oficial (portátil en ~/.jdks)..."
        MSG_PICK_APK_TITLE="Selecciona tu archivo Little Big City.apk (v4.0.8 - 800x480)"
        MSG_PICK_APK_CLI="Arrastra y suelta tu archivo 'Little Big City.apk' (v4.0.8 - 800x480) aquí en la terminal y pulsa ENTER:"
        MSG_BAD_APK="El archivo seleccionado no parece ser un 'Little Big City.apk' válido (v4.0.8 S800x480)."
        MSG_BUILDING="Preparando Little Big City PC Port por primera vez (extrayendo APK y compilando motor nativo)... (~15-30s)"
        MSG_BUILD_FAIL="Ocurrió un error durante la compilación inicial. Revisa los detalles arriba."
        ;;
    *)
        MSG_NEED_JAVA_TITLE="Little Big City PC — Java 21 Required"
        MSG_NEED_JAVA_BODY="Java 21 (JDK 21+) was not found on your system. Would you like to automatically download Official Eclipse Temurin JDK 21 (portable in ~/.jdks, no sudo/root needed) right now?"
        MSG_DL_JAVA="Downloading Official Eclipse Temurin JDK 21 (portable into ~/.jdks)..."
        MSG_PICK_APK_TITLE="Select your Little Big City.apk (v4.0.8 - 800x480)"
        MSG_PICK_APK_CLI="Drag & drop (or paste the path to) your 'Little Big City.apk' (v4.0.8 - 800x480) here and press ENTER:"
        MSG_BAD_APK="The selected file does not appear to be a valid 'Little Big City.apk' (v4.0.8 S800x480)."
        MSG_BUILDING="Setting up Little Big City PC Port for the first time (extracting APK & building native engine)... (~15-30s)"
        MSG_BUILD_FAIL="An error occurred during initial build. Please check the terminal output above."
        ;;
esac

# Returns 0 if given java executable is version >= 21
is_java_21_plus() {
    local jbin="$1"
    [ -x "$jbin" ] || return 1
    local ver_out major
    ver_out="$("$jbin" -version 2>&1 | head -n 1)" || return 1
    major="$(printf '%s' "$ver_out" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
    [ -n "$major" ] && [ "$major" -ge 21 ] 2>/dev/null
}

find_java21_home() {
    # 1. Explicit JAVA_HOME
    if [ -n "${JAVA_HOME:-}" ] && is_java_21_plus "$JAVA_HOME/bin/java"; then
        printf '%s' "$JAVA_HOME"
        return 0
    fi

    # 2. macOS /usr/libexec/java_home -v 21+
    if [ "$IS_MAC" -eq 1 ] && [ -x "/usr/libexec/java_home" ]; then
        local mac_jh
        mac_jh="$(/usr/libexec/java_home -v 21+ 2>/dev/null || true)"
        if [ -n "$mac_jh" ] && is_java_21_plus "$mac_jh/bin/java"; then
            printf '%s' "$mac_jh"
            return 0
        fi
    fi

    # 3. Current PATH (avoid macOS stub popup when no Java is installed)
    if command -v java >/dev/null 2>&1; then
        local path_java
        path_java="$(command -v java)"
        if [ "$IS_MAC" -eq 0 ] || [ "$path_java" != "/usr/bin/java" ]; then
            if is_java_21_plus "$path_java"; then
                local resolved_bin
                resolved_bin="$(python3 -c 'import os,sys; print(os.path.realpath(sys.argv[1]))' "$path_java" 2>/dev/null || readlink -f "$path_java" 2>/dev/null || printf '%s' "$path_java")"
                printf '%s' "$(cd "$(dirname "$resolved_bin")/.." && pwd)"
                return 0
            fi
        fi
    fi

    # 4. Common Linux, macOS Homebrew, SDKMAN, IntelliJ/Portable ~/.jdks & Gradle toolchains
    local cand
    for cand in \
        "$HOME/.jdks"/temurin-21* \
        "$HOME/.jdks"/*21* \
        "$HOME/.jdks"/*/Contents/Home \
        "$HOME/.gradle/jdks"/*21* \
        "$HOME/.gradle/jdks"/*/Contents/Home \
        "$HOME/.sdkman/candidates/java/current" \
        "$HOME/.sdkman/candidates/java"/21* \
        /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
        /opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
        /usr/local/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home \
        /usr/local/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
        /Library/Java/JavaVirtualMachines/*21*/Contents/Home \
        /usr/lib/jvm/*21* \
        /usr/lib/jvm/*22* \
        /usr/lib/jvm/*25* \
        /usr/lib/jvm/default* \
        /usr/lib64/jvm/*21*; do
        if [ -d "$cand" ] && is_java_21_plus "$cand/bin/java"; then
            printf '%s' "$cand"
            return 0
        fi
    done

    return 1
}

has_expected_natives() {
    local lib_dir="${1:-$ROOT_DIR/build/install/little-big-city-pc/lib}"
    compgen -G "$lib_dir/*${EXPECTED_NATIVES}.jar" >/dev/null 2>&1
}

# ==============================================================================
# RECOMPLAUNCHER WINDOWLESS PREPARE MODE (--prepare --game <apk> --data <dir>)
# ==============================================================================
if [ "$IS_PREPARE" -eq 1 ]; then
    TARGET_DATA="${CLI_DATA_DIR:-$ROOT_DIR}"
    printf 'progress 0.05 Checking Java 21 runtime\n'
    FOUND_JH="$(find_java21_home || true)"
    if [ -z "$FOUND_JH" ]; then
        printf '[ERROR] Java 21 (JDK 21) was not found. Install Eclipse Temurin JDK 21 and run setup again.\n' >&2
        exit 10
    fi
    export JAVA_HOME="$FOUND_JH"
    export PATH="$JAVA_HOME/bin:$PATH"

    printf 'progress 0.15 Validating Little Big City APK (v4.0.8 S800x480)\n'
    if [ -z "$CLI_GAME_APK" ] || [ ! -f "$CLI_GAME_APK" ]; then
        printf '[ERROR] Missing APK path.\n' >&2
        exit 11
    fi
    LISTING=""
    if command -v unzip >/dev/null 2>&1; then
        LISTING="$(unzip -Z1 "$CLI_GAME_APK" 2>/dev/null || true)"
    elif command -v python3 >/dev/null 2>&1; then
        LISTING="$(python3 -c 'import sys,zipfile; z=zipfile.ZipFile(sys.argv[1]); print("\n".join(z.namelist()))' "$CLI_GAME_APK" 2>/dev/null || true)"
    elif [ -x "$JAVA_HOME/bin/jar" ]; then
        LISTING="$("$JAVA_HOME/bin/jar" tf "$CLI_GAME_APK" 2>/dev/null || true)"
    fi
    if ! (printf '%s\n' "$LISTING" | grep -qx "classes.dex" && printf '%s\n' "$LISTING" | grep -qx "assets/800x480/0"); then
        printf '[ERROR] The selected file is not a valid Little Big City Android v4.0.8 (800x480) APK.\n' >&2
        exit 11
    fi

    mkdir -p "$TARGET_DATA"
    printf 'progress 0.30 Extracting game assets and compiling native engine\n'
    chmod +x "$ROOT_DIR/gradlew" 2>/dev/null || true
    if ! "$ROOT_DIR/gradlew" --no-daemon installDist "-PlbcApk=$CLI_GAME_APK" "-PlbcData=$TARGET_DATA"; then
        printf '[ERROR] Gradle build failed during preparation.\n' >&2
        exit 12
    fi

    printf 'progress 0.88 Installing native runtime into data folder\n'
    SRC_LIB="$ROOT_DIR/build/install/little-big-city-pc/lib"
    DST_LIB="$TARGET_DATA/runtime/lib"
    if [ ! -f "$SRC_LIB/lbc-core.jar" ]; then
        printf '[ERROR] Built runtime jars were not found in %s.\n' "$SRC_LIB" >&2
        exit 12
    fi
    rm -rf "$DST_LIB"
    mkdir -p "$DST_LIB"
    cp -f "$SRC_LIB"/* "$DST_LIB"/

    printf 'progress 1.00 Ready to play\n'
    exit 0
fi

# ==============================================================================
# FAST PATH: Instant Launch (< 0.1s) when already extracted & built for this OS!
# ==============================================================================
if [ -n "$CLI_DATA_DIR" ] \
   && [ -f "$CLI_DATA_DIR/runtime/lib/lbc-core.jar" ] \
   && [ -f "$CLI_DATA_DIR/game-resources/assets/800x480/0" ] \
   && has_expected_natives "$CLI_DATA_DIR/runtime/lib"; then
    FOUND_JH="$(find_java21_home || true)"
    if [ -n "$FOUND_JH" ]; then
        MAIN_ARGS=("--data" "$CLI_DATA_DIR")
        [ "$CLI_SKIP_LAUNCHER" -eq 1 ] && MAIN_ARGS+=("--skip-launcher")
        if [ "${#EXTRA_MAIN_ARGS[@]}" -gt 0 ]; then
            MAIN_ARGS+=("${EXTRA_MAIN_ARGS[@]}")
        fi
        exec "$FOUND_JH/bin/java" "${JVM_ARGS[@]}" -cp "$CLI_DATA_DIR/runtime/lib/*" lbc.pc.Main "${MAIN_ARGS[@]}"
    elif [ "${RECOMPLAUNCHER:-0}" = "1" ]; then
        printf '[ERROR] Java 21 (JDK 21) was not found.\n' >&2
        exit 10
    fi
fi

if [ -f "$ROOT_DIR/build/install/little-big-city-pc/lib/lbc-core.jar" ] \
   && [ -f "$ROOT_DIR/game-resources/assets/800x480/0" ] \
   && has_expected_natives; then
    FOUND_JH="$(find_java21_home || true)"
    if [ -n "$FOUND_JH" ]; then
        MAIN_ARGS=()
        [ -n "$CLI_DATA_DIR" ] && MAIN_ARGS+=("--data" "$CLI_DATA_DIR")
        [ "$CLI_SKIP_LAUNCHER" -eq 1 ] && MAIN_ARGS+=("--skip-launcher")
        if [ "${#EXTRA_MAIN_ARGS[@]}" -gt 0 ]; then
            MAIN_ARGS+=("${EXTRA_MAIN_ARGS[@]}")
        fi
        exec "$FOUND_JH/bin/java" "${JVM_ARGS[@]}" -cp "$ROOT_DIR/build/install/little-big-city-pc/lib/*" lbc.pc.Main "${MAIN_ARGS[@]}"
    fi
fi

# ==============================================================================
# FIRST-TIME SETUP WIZARD
# ==============================================================================

ask_yes_no() {
    local title="$1"
    local body="$2"
    if [ "$IS_MAC" -eq 1 ] && command -v osascript >/dev/null 2>&1; then
        osascript -e "display dialog \"$body\" with title \"$title\" buttons {\"Cancel\", \"OK\"} default button \"OK\"" >/dev/null 2>&1
        return $?
    elif command -v zenity >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        zenity --question --title="$title" --text="$body" --width=440 >/dev/null 2>&1
        return $?
    elif command -v kdialog >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        kdialog --title "$title" --yesno "$body" >/dev/null 2>&1
        return $?
    fi
    printf '\n=== %s ===\n%s [Y/n]: ' "$title" "$body"
    local ans
    read -r ans || return 1
    case "$ans" in
        [Nn]*) return 1 ;;
        *) return 0 ;;
    esac
}

show_error() {
    local msg="$1"
    printf '\n[ERROR] %s\n' "$msg" >&2
    if [ "$IS_MAC" -eq 1 ] && command -v osascript >/dev/null 2>&1; then
        osascript -e "display alert \"Little Big City PC\" message \"$msg\" as warning" >/dev/null 2>&1 || true
    elif command -v zenity >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        zenity --warning --title="Little Big City PC" --text="$msg" --width=420 >/dev/null 2>&1 || true
    elif command -v kdialog >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        kdialog --title "Little Big City PC" --sorry "$msg" >/dev/null 2>&1 || true
    fi
}

install_portable_jdk21() {
    local target_base="$HOME/.jdks/temurin-21"
    local tmp_tgz="$HOME/.jdks/temurin21-download.tar.gz"
    local api_url="https://api.adoptium.net/v3/binary/latest/21/ga/${ADOPTIUM_OS}/${ADOPTIUM_ARCH}/jdk/hotspot/normal/eclipse"

    mkdir -p "$HOME/.jdks" || return 1
    printf '\n%s\nURL: %s\n' "$MSG_DL_JAVA" "$api_url"

    if command -v curl >/dev/null 2>&1; then
        curl -fL --progress-bar "$api_url" -o "$tmp_tgz" || return 1
    elif command -v wget >/dev/null 2>&1; then
        wget -O "$tmp_tgz" "$api_url" || return 1
    else
        return 1
    fi

    rm -rf "$target_base"
    mkdir -p "$target_base"
    tar -xzf "$tmp_tgz" -C "$target_base" --strip-components=1 || { rm -f "$tmp_tgz"; return 1; }
    rm -f "$tmp_tgz"

    if [ "$IS_MAC" -eq 1 ]; then
        command -v xattr >/dev/null 2>&1 && xattr -dr com.apple.quarantine "$target_base" 2>/dev/null || true
        if [ -d "$target_base/Contents/Home" ] && is_java_21_plus "$target_base/Contents/Home/bin/java"; then
            printf '%s' "$target_base/Contents/Home"
            return 0
        fi
    fi

    if is_java_21_plus "$target_base/bin/java"; then
        printf '%s' "$target_base"
        return 0
    fi
    return 1
}

# 1. Locate or download Java 21
FOUND_JH="$(find_java21_home || true)"
if [ -z "$FOUND_JH" ]; then
    if ask_yes_no "$MSG_NEED_JAVA_TITLE" "$MSG_NEED_JAVA_BODY"; then
        FOUND_JH="$(install_portable_jdk21 || true)"
    fi
    if [ -z "$FOUND_JH" ]; then
        ADOPTIUM_PAGE="https://adoptium.net/temurin/releases/?version=21&os=${ADOPTIUM_OS}&arch=${ADOPTIUM_ARCH}&package=jdk"
        printf '\nDownload Java 21: %s\n' "$ADOPTIUM_PAGE"
        if [ "$IS_MAC" -eq 1 ]; then
            open "$ADOPTIUM_PAGE" 2>/dev/null || true
        else
            xdg-open "$ADOPTIUM_PAGE" 2>/dev/null || true
        fi
        exit 1
    fi
fi

export JAVA_HOME="$FOUND_JH"
export PATH="$JAVA_HOME/bin:$PATH"

# Validates that an APK contains classes.dex + assets/800x480/0
is_valid_lbc_apk() {
    local apk="$1"
    [ -f "$apk" ] || return 1
    local listing=""
    if command -v unzip >/dev/null 2>&1; then
        listing="$(unzip -Z1 "$apk" 2>/dev/null || true)"
    elif command -v python3 >/dev/null 2>&1; then
        listing="$(python3 -c 'import sys,zipfile; z=zipfile.ZipFile(sys.argv[1]); print("\n".join(z.namelist()))' "$apk" 2>/dev/null || true)"
    elif [ -x "$JAVA_HOME/bin/jar" ]; then
        listing="$("$JAVA_HOME/bin/jar" tf "$apk" 2>/dev/null || true)"
    fi
    printf '%s\n' "$listing" | grep -qx "classes.dex" && printf '%s\n' "$listing" | grep -qx "assets/800x480/0"
}

pick_apk_file() {
    local dl_dir="$HOME/Downloads"
    [ -d "$dl_dir" ] || dl_dir="$HOME"

    if [ "$IS_MAC" -eq 1 ] && command -v osascript >/dev/null 2>&1; then
        osascript -e "POSIX path of (choose file with prompt \"$MSG_PICK_APK_TITLE\" default location (POSIX file \"$dl_dir\"))" 2>/dev/null
        return $?
    elif command -v zenity >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        zenity --file-selection --title="$MSG_PICK_APK_TITLE" --filename="$dl_dir/" \
            --file-filter="Android APK (*.apk) | *.apk *.APK" \
            --file-filter="All files | *" 2>/dev/null
        return $?
    elif command -v kdialog >/dev/null 2>&1 && [ -n "${DISPLAY:-}${WAYLAND_DISPLAY:-}" ]; then
        kdialog --title "$MSG_PICK_APK_TITLE" --getopenfilename "$dl_dir" "*.apk *.APK|Android APK (*.apk)" 2>/dev/null
        return $?
    fi

    # Terminal drag & drop fallback
    printf '\n%s\n> ' "$MSG_PICK_APK_CLI" >&2
    local raw_path
    read -r raw_path || return 1
    # Strip surrounding quotes and unescape backslash-escaped spaces from terminal drag-and-drop
    raw_path="${raw_path#\'}"
    raw_path="${raw_path%\'}"
    raw_path="${raw_path#\"}"
    raw_path="${raw_path%\"}"
    raw_path="$(printf '%s' "$raw_path" | sed 's/\\ / /g')"
    [ -n "$raw_path" ] || return 1
    printf '%s' "$raw_path"
    return 0
}

# 2. Ensure game resources are extracted OR locate a valid APK
if [ ! -f "$ROOT_DIR/game-resources/assets/800x480/0" ] || [ ! -f "$ROOT_DIR/tools/classes.dex" ]; then
    FOUND_APK=""
    for cand in "$ROOT_DIR"/*.apk "$ROOT_DIR"/*.APK; do
        [ -f "$cand" ] || continue
        if is_valid_lbc_apk "$cand"; then
            FOUND_APK="$cand"
            break
        fi
    done

    while [ -z "$FOUND_APK" ]; do
        PICKED="$(pick_apk_file || true)"
        if [ -z "$PICKED" ]; then
            exit 0
        fi
        if is_valid_lbc_apk "$PICKED"; then
            DEST_APK="$ROOT_DIR/Little Big City.apk"
            if [ "$PICKED" != "$DEST_APK" ]; then
                cp -f "$PICKED" "$DEST_APK"
            fi
            FOUND_APK="$DEST_APK"
        else
            show_error "$MSG_BAD_APK"
        fi
    done
fi

# 3. Build native distribution for current OS + CPU architecture
if [ ! -f "$ROOT_DIR/build/install/little-big-city-pc/lib/lbc-core.jar" ] \
   || [ ! -f "$ROOT_DIR/game-resources/assets/800x480/0" ] \
   || ! has_expected_natives; then
    printf '\n======================================================================\n'
    printf ' %s\n' "$MSG_BUILDING"
    printf '======================================================================\n\n'
    chmod +x "$ROOT_DIR/gradlew" 2>/dev/null || true
    if ! "$ROOT_DIR/gradlew" --no-daemon installDist; then
        show_error "$MSG_BUILD_FAIL"
        exit 1
    fi
fi

# 4. Launch native PC build!
exec "$JAVA_HOME/bin/java" "${JVM_ARGS[@]}" -cp "$ROOT_DIR/build/install/little-big-city-pc/lib/*" lbc.pc.Main
