#!/usr/bin/env sh
set -eu
GRADLE_VERSION=8.9
GRADLE_HOME_DIR="${GRADLE_USER_HOME:-$HOME/.gradle}/hesaby-gradle/gradle-$GRADLE_VERSION"
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
if [ ! -x "$GRADLE_HOME_DIR/bin/gradle" ]; then
  mkdir -p "$(dirname "$GRADLE_HOME_DIR")"
  ZIP_PATH="$(dirname "$GRADLE_HOME_DIR")/gradle-$GRADLE_VERSION-bin.zip"
  echo "Downloading Gradle $GRADLE_VERSION..."
  if command -v curl >/dev/null 2>&1; then curl -fL "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP_PATH"
  elif command -v wget >/dev/null 2>&1; then wget -O "$ZIP_PATH" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  else echo "Please install Gradle $GRADLE_VERSION or curl/wget." >&2; exit 1; fi
  command -v unzip >/dev/null 2>&1 || { echo "Please install unzip." >&2; exit 1; }
  unzip -q "$ZIP_PATH" -d "$(dirname "$GRADLE_HOME_DIR")"
  rm -f "$ZIP_PATH"
fi
exec "$GRADLE_HOME_DIR/bin/gradle" "$@"
