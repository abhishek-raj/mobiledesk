#!/usr/bin/env bash
# Sets up Termux on an arm64 phone to build MobileDesk:
#   bash scripts/setup-termux.sh
# Installs missing Termux packages, the Android SDK command-line tools and the SDK packages the
# build needs, and points Gradle at Termux's native aapt2 (Google ships the SDK tools for x86_64
# only). Downloads are checked against pinned checksums. Safe to re-run: finished steps are
# skipped. Uses $ANDROID_HOME if set, otherwise ~/android-sdk.
set -euo pipefail

PLATFORM="platforms;android-37.2"
BUILD_TOOLS_VERSION="36.0.0" # the Android Gradle plugin's default

# Command-line tools 22.0, the last pure-Java release: from 24.0, sdkmanager runs a native
# x86_64 binary. SHA-1 as published in Google's repository2-3.xml.
CMDLINE_TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-15859902_latest.zip"
CMDLINE_TOOLS_SHA1="040d3996a65543d22ec4bf73e4c37aa37a8d4af4"

PACKAGES=(openjdk-21 aapt2 curl unzip git)

info() { printf '\033[1;34m==>\033[0m %s\n' "$*"; }
fail() { printf '\033[1;31mError:\033[0m %s\n' "$*" >&2; exit 1; }

for arg in "$@"; do
    case "$arg" in
        -h | --help) sed -n '2,7p' "$0"; exit 0 ;;
        *) fail "Unknown argument: $arg" ;;
    esac
done

[[ "${PREFIX:-}" == */com.termux/files/usr && -d "$PREFIX" ]] \
    || fail "Run this inside Termux. On a computer, any normal Android SDK setup works."
[[ "$(uname -m)" == aarch64 ]] || fail "Needs an arm64 (aarch64) phone; found $(uname -m)."

root="$(cd "$(dirname "$0")/.." && pwd)"
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/android-sdk}}"
work="$(mktemp -d "${TMPDIR:-$PREFIX/tmp}/mobiledesk-setup.XXXXXX")"
trap 'rm -rf "$work"' EXIT

fetch() {
    local url="$1" algorithm="$2" sum="$3" target="$4"
    info "Downloading $(basename "$url")"
    curl -fL --retry 3 --progress-bar -o "$target" "$url"
    echo "$sum  $target" | "${algorithm}sum" -c --quiet - || fail "Checksum mismatch for $url"
}

missing=()
for package in "${PACKAGES[@]}"; do
    dpkg -s "$package" >/dev/null 2>&1 || missing+=("$package")
done
if ((${#missing[@]})); then
    info "Installing Termux packages: ${missing[*]}"
    apt-get update
    DEBIAN_FRONTEND=noninteractive apt-get install -y -o Dpkg::Options::=--force-confnew "${missing[@]}"
fi

sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"
if [[ ! -f "$sdkmanager" ]]; then
    fetch "$CMDLINE_TOOLS_URL" sha1 "$CMDLINE_TOOLS_SHA1" "$work/cmdline-tools.zip"
    unzip -q "$work/cmdline-tools.zip" -d "$work"
    mkdir -p "$sdk/cmdline-tools"
    rm -rf "$sdk/cmdline-tools/latest"
    mv "$work/cmdline-tools" "$sdk/cmdline-tools/latest"
fi
# Termux has no /usr/bin/env outside termux-exec, which the SDK scripts' shebangs use.
sed -i "1s|^#!/usr/bin/env sh|#!$PREFIX/bin/sh|" "$sdk"/cmdline-tools/latest/bin/*

if [[ ! -f "$sdk/licenses/android-sdk-license" ]]; then
    info "Accept the Android SDK licenses to continue"
    "$sdkmanager" --sdk_root="$sdk" --licenses
fi

info "Installing SDK packages: $PLATFORM, build-tools $BUILD_TOOLS_VERSION"
"$sdkmanager" --sdk_root="$sdk" "$PLATFORM" "build-tools;$BUILD_TOOLS_VERSION" | grep -v '^\[' || true
[[ -d "$sdk/${PLATFORM/;//}" && -d "$sdk/build-tools/$BUILD_TOOLS_VERSION" ]] \
    || fail "sdkmanager did not install the SDK packages."

# Google's aapt2 is an x86_64 binary; use Termux's native build instead.
ln -sf "$PREFIX/bin/aapt2" "$sdk/build-tools/$BUILD_TOOLS_VERSION/aapt2"

info "Pointing Gradle at Termux's aapt2 (~/.gradle/gradle.properties)"
gradle_props="$HOME/.gradle/gradle.properties"
mkdir -p "$(dirname "$gradle_props")"
touch "$gradle_props"
sed -i '/^android.aapt2FromMavenOverride=/d' "$gradle_props"
echo "android.aapt2FromMavenOverride=$PREFIX/bin/aapt2" >>"$gradle_props"

local_props="$root/local.properties"
touch "$local_props"
sed -i '/^sdk.dir=/d' "$local_props"
echo "sdk.dir=$sdk" >>"$local_props"

info "Done. Build with:"
cat <<EOF
  cd $root
  ./gradlew --no-daemon assembleDebug
  termux-open app/build/outputs/apk/debug/app-debug.apk   # opens the package installer
EOF
