#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"
if [[ "$#" != 1 || ( "${1:-}" != --unsigned && "${1:-}" != --unsigned-test ) ]]; then
    echo "Usage: $0 --unsigned|--unsigned-test" >&2
    exit 2
fi
output=build/polar-bank-handoff-unsigned.apk
if [[ "$1" == --unsigned-test ]]; then
    output=build/polar-bank-handoff-accessibilitytest-unsigned.apk
fi

tools="${POLAR_ANDROID_BUILD:-$HOME/.polar-android-build}"
if [[ -z "${JAVA_HOME:-}" ]]; then
    polar_jdks=("$tools"/jdk/*/Contents/Home)
    if [[ -x "${polar_jdks[0]}/bin/javac" ]]; then
        export JAVA_HOME="${polar_jdks[0]}"
    fi
fi
javac=javac
if [[ -n "${JAVA_HOME:-}" ]]; then
    javac="$JAVA_HOME/bin/javac"
    export PATH="$JAVA_HOME/bin:$PATH"
fi

sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -n "$sdk" ]]; then
    platform="$sdk/platforms/android-34/android.jar"
    build_tools="${ANDROID_BUILD_TOOLS:-$sdk/build-tools/34.0.0}"
else
    platform="$tools/platform/android-34/android.jar"
    build_tools="${ANDROID_BUILD_TOOLS:-$tools/build-tools/android-14}"
fi
if [[ ! -r "$platform" || ! -x "$build_tools/aapt2" || ! -x "$build_tools/d8" || ! -x "$build_tools/zipalign" ]]; then
    echo "Android SDK 34 and Build-Tools 34 are required. See README.md." >&2
    exit 1
fi

mkdir -p build
staging=$(mktemp -d "$PWD/build/staging.XXXXXXXX")
trap 'rm -rf "$staging"' EXIT
mkdir "$staging/generated" "$staging/classes" "$staging/dex"

export LC_ALL=C TZ=UTC
"$build_tools/aapt2" compile --dir res -o "$staging/resources.zip"
link_args=(-I "$platform" --manifest AndroidManifest.xml --java "$staging/generated")
if [[ "$1" == --unsigned-test ]]; then
    link_args+=(--rename-manifest-package ru.polar.bankhandoff.accessibilitytest
        --custom-package ru.polar.bankhandoff)
fi
link_args+=(--min-sdk-version 31 --target-sdk-version 34 --version-code 19
    --version-name 1.0.0-rc14 -o "$staging/package.apk" "$staging/resources.zip")
"$build_tools/aapt2" link "${link_args[@]}"

"$javac" -encoding UTF-8 --release 8 -classpath "$platform" -d "$staging/classes" \
    src/ru/polar/bankhandoff/*.java "$staging/generated"/ru/polar/bankhandoff/R.java
(
    cd "$staging/classes"
    zip -q -X -r "$staging/classes.jar" ru
)
"$build_tools/d8" --min-api 26 --lib "$platform" --output "$staging/dex" "$staging/classes.jar"
(
    cd "$staging/dex"
    touch -t 200001010000 classes.dex
    zip -q -X "$staging/package.apk" classes.dex
)

"$build_tools/zipalign" -f 4 "$staging/package.apk" "$staging/aligned.apk"
"$build_tools/zipalign" -c 4 "$staging/aligned.apk"
mv "$staging/aligned.apk" "$output"
printf '%s\n' "$PWD/$output"
