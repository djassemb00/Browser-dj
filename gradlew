#!/bin/sh
# Gradle wrapper script — Browser DJ
# If gradle-wrapper.jar is missing, Android Studio will generate it on first sync.
APP_BASE_NAME=`basename "$0"`
APP_HOME=`cd "${0%/*}" >/dev/null 2>&1 && pwd -P || pwd`
WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
if [ ! -f "$WRAPPER_JAR" ]; then
  echo "gradle-wrapper.jar not found. Open this project in Android Studio once (it will generate the wrapper),"
  echo "or install Gradle 8.7 and run: gradle wrapper --gradle-version 8.7"
  exit 1
fi
exec java -jar "$WRAPPER_JAR" "$@"
