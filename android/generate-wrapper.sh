#!/usr/bin/env sh
set -eu
if ! command -v gradle >/dev/null 2>&1; then
  echo "Install Gradle 8.7 first or configure Gradle in Android Studio." >&2
  exit 1
fi
gradle wrapper --gradle-version 8.7 --distribution-type bin
