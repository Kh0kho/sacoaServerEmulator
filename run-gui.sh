#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"

JAR="build/libs/sacoa-server-emulator-gui-1.0.0.jar"

if [ ! -f "$JAR" ]; then
  echo "Building GUI fat JAR..."
  ./gradlew shadowJar --quiet
fi

exec java --enable-native-access=ALL-UNNAMED -jar "$JAR"
