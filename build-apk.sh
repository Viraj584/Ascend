#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT_DIR"

VARIANT="debug"
SKIP_TESTS=0
INSTALL_APK=0

usage() {
    cat <<'EOF'
Usage: ./build-apk.sh [debug|release] [options]

Builds the Ascend Android APK using the Gradle wrapper and copies the output to ./dist/.

Options:
  debug          Build debug APK (default)
  release        Build minified release APK signed with this machine's debug key for local installation
  --skip-tests   Skip testDebugUnitTest before assembling the APK
  --install      Install the built APK on a connected device/emulator via adb
  -h, --help     Show this help message
EOF
}

for arg in "$@"; do
    case "$arg" in
        debug|release)
            VARIANT="$arg"
            ;;
        --skip-tests)
            SKIP_TESTS=1
            ;;
        --install)
            INSTALL_APK=1
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            echo "Unknown argument: $arg" >&2
            usage >&2
            exit 1
            ;;
    esac
done

java_major_version() {
    local java_bin="$1/bin/java"
    [[ -x "$java_bin" ]] || return 1
    local ver
    ver="$("$java_bin" -version 2>&1 | head -n1 | sed -E 's/.*version "([0-9]+).*/\1/')"
    [[ "$ver" =~ ^[0-9]+$ ]] && echo "$ver"
}

resolve_java_home() {
    # Prefer an explicit JAVA_HOME only if it is JDK 17..25 (avoiding JDK 27+ incompatibilities).
    if [[ -n "${JAVA_HOME:-}" ]]; then
        local ver
        if ver="$(java_major_version "$JAVA_HOME")" && (( ver >= 17 && ver <= 25 )); then
            echo "$JAVA_HOME"
            return 0
        fi
    fi

    # Check Android Studio's recorded project JDK first.
    if [[ -f "$ROOT_DIR/.gradle/config.properties" ]]; then
        local prop_java
        prop_java="$(grep -E '^java\.home=' "$ROOT_DIR/.gradle/config.properties" | head -n1 | cut -d'=' -f2- || true)"
        if [[ -n "$prop_java" ]] && ver="$(java_major_version "$prop_java")" && (( ver >= 17 && ver <= 25 )); then
            echo "$prop_java"
            return 0
        fi
    fi

    local candidates=(
        "$HOME"/.jdks/jbr-21*
        "$HOME"/.jdks/jbr-25*
        "$HOME"/.jdks/jbr-17*
        "$HOME"/.jdks/temurin-21*
        "$HOME"/.jdks/temurin-17*
        /opt/android-studio/jbr
        /usr/lib/jvm/java-21*
        /usr/lib/jvm/java-17*
    )
    for cand in "${candidates[@]}"; do
        if [[ -d "$cand" ]] && ver="$(java_major_version "$cand")" && (( ver >= 17 && ver <= 25 )); then
            echo "$cand"
            return 0
        fi
    done

    return 1
}

resolve_android_sdk() {
    if [[ -f "$ROOT_DIR/local.properties" ]]; then
        local sdk_line
        sdk_line="$(grep -E '^sdk\.dir=' "$ROOT_DIR/local.properties" | head -n1 | cut -d'=' -f2- || true)"
        if [[ -n "$sdk_line" && -d "$sdk_line" ]]; then
            echo "$sdk_line"
            return 0
        fi
    fi

    for cand in "${ANDROID_HOME:-}" "${ANDROID_SDK_ROOT:-}" "$HOME/Android/Sdk" "/opt/android-sdk" "/usr/lib/android-sdk"; do
        if [[ -n "$cand" && -d "$cand" ]]; then
            echo "$cand"
            return 0
        fi
    done

    return 1
}

if ! RESOLVED_JAVA="$(resolve_java_home)"; then
    echo "Error: Could not find a compatible JDK (17-24). Set JAVA_HOME or sync once in Android Studio." >&2
    exit 1
fi
export JAVA_HOME="$RESOLVED_JAVA"

if ! RESOLVED_SDK="$(resolve_android_sdk)"; then
    echo "Error: Could not find the Android SDK. Set ANDROID_HOME or sdk.dir in local.properties." >&2
    exit 1
fi
export ANDROID_HOME="$RESOLVED_SDK"
export ANDROID_SDK_ROOT="$RESOLVED_SDK"

if [[ ! -f "$ROOT_DIR/local.properties" ]]; then
    printf 'sdk.dir=%s\n' "$RESOLVED_SDK" > "$ROOT_DIR/local.properties"
    echo "Created local.properties pointing to $RESOLVED_SDK"
fi

if [[ ! -x "$ROOT_DIR/gradlew" ]]; then
    chmod +x "$ROOT_DIR/gradlew"
fi

GRADLE_CMD=("$ROOT_DIR/gradlew")
WRAPPER_URL="$(grep -E '^distributionUrl=' "$ROOT_DIR/gradle/wrapper/gradle-wrapper.properties" 2>/dev/null | cut -d'=' -f2- || true)"
if [[ "$WRAPPER_URL" == *gradle-9.9* ]] && ! compgen -G "$HOME/.gradle/wrapper/dists/gradle-9.9*/*/*.ok" >/dev/null 2>&1; then
    if command -v gradle >/dev/null 2>&1 && GRADLE_USER_HOME="${TMPDIR:-/tmp}" gradle --version 2>/dev/null | grep -q "Gradle 9.9"; then
        GRADLE_CMD=(gradle)
    fi
fi

echo "Using JAVA_HOME=$JAVA_HOME"
echo "Using ANDROID_HOME=$ANDROID_HOME"
echo "Using Gradle=${GRADLE_CMD[*]}"

TASKS=()
if [[ "$SKIP_TESTS" -eq 0 ]]; then
    TASKS+=(testDebugUnitTest)
fi

if [[ "$VARIANT" == "release" ]]; then
    TASKS+=(-PascendLocalRelease=true assembleRelease)
    GRADLE_APK="$ROOT_DIR/app/build/outputs/apk/release/app-release.apk"
    DIST_APK="$ROOT_DIR/dist/ascend-release.apk"
else
    TASKS+=(assembleDebug)
    GRADLE_APK="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
    DIST_APK="$ROOT_DIR/dist/ascend-debug.apk"
fi

"${GRADLE_CMD[@]}" "${TASKS[@]}" --console=plain

if [[ ! -f "$GRADLE_APK" ]]; then
    echo "Error: Expected APK not found at $GRADLE_APK" >&2
    exit 1
fi

mkdir -p "$ROOT_DIR/dist"
cp -f "$GRADLE_APK" "$DIST_APK"

APK_SIZE="$(du -h "$DIST_APK" | cut -f1)"
echo ""
echo "APK build complete:"
echo "  Gradle output : $GRADLE_APK"
echo "  Copied to     : $DIST_APK ($APK_SIZE)"

if [[ "$INSTALL_APK" -eq 1 ]]; then
    ADB_BIN="$(command -v adb || true)"
    if [[ -z "$ADB_BIN" && -x "$ANDROID_HOME/platform-tools/adb" ]]; then
        ADB_BIN="$ANDROID_HOME/platform-tools/adb"
    fi
    if [[ -z "$ADB_BIN" ]]; then
        echo "Warning: adb not found; skipping --install." >&2
    else
        echo "Installing $DIST_APK via $ADB_BIN..."
        "$ADB_BIN" install -r "$DIST_APK"
    fi
fi
