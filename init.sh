#!/bin/bash
set -euo pipefail

cd "$(dirname "$0")"

echo "=== RhythHaus harness verification ==="
echo "Project: $(basename "$(pwd)")"
echo ""

echo "=== Shared JVM tests + desktop compile + Android debug build ==="
./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug \
    --configuration-cache --configuration-cache-problems=fail

echo ""
echo "=== Xcode toolchain ==="
if ! command -v xcrun >/dev/null 2>&1; then
    echo "xcrun is unavailable; the iOS stages require a macOS host with Xcode command line tools." >&2
    exit 1
fi
xcrun xcodebuild -version

echo ""
echo "=== iOS simulator shared tests ==="
./gradlew :shared:iosSimulatorArm64Test --configuration-cache --configuration-cache-problems=fail

echo ""
echo "=== Harness verification complete ==="
