#!/usr/bin/env sh
# Minimal wrapper launcher. On first run this downloads the Gradle version
# declared in gradle/wrapper/gradle-wrapper.properties (requires internet).
DIR="$(cd "$(dirname "$0")" && pwd)"
exec gradle "$@" --project-dir "$DIR"
