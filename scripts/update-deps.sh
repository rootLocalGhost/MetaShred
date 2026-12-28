#!/usr/bin/env bash
# Updates all Android libraries, plugins, and Gradle wrapper dependencies.
# Run from the repository root: ./scripts/update-deps.sh

set -euo pipefail

echo "Updating Gradle version catalog dependencies..."
./gradlew versionCatalogUpdate --interactive

echo "Checking Gradle wrapper version..."
./gradlew wrapper --gradle-version=latest

echo "Done. Review gradle/libs.versions.toml and run ./gradlew testDebugUnitTest lintDebug assembleDebug"
