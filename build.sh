#!/usr/bin/env bash
# Builds Stormforged. Needs JDK 17. If there is no Gradle wrapper yet, it creates one (needs Gradle installed once),
# or you can copy gradlew, gradlew.bat and gradle/wrapper/gradle-wrapper.jar from any Forge 1.20.1 MDK.
set -e
cd "$(dirname "$0")"
if [ ! -f gradlew ] || [ ! -f gradle/wrapper/gradle-wrapper.jar ]; then
  if command -v gradle >/dev/null 2>&1; then
    gradle wrapper --gradle-version 8.1.1
  else
    echo "No Gradle wrapper found. Copy gradlew, gradlew.bat and gradle/wrapper/gradle-wrapper.jar from a Forge 1.20.1 MDK"
    echo "(https://files.minecraftforge.net) into this folder, or install Gradle and run this again."
    exit 1
  fi
fi
chmod +x gradlew
./gradlew build
echo
echo "Done. Your mod is in build/libs/stormforged-1.0.0.jar"
