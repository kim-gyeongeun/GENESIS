#!/bin/sh
set -eu
cd "$(dirname "$0")"
JAR=gradle/wrapper/gradle-wrapper.jar
if [ ! -f "$JAR" ]; then
  curl -fL --retry 2 https://raw.githubusercontent.com/gradle/gradle/v8.2.1/gradle/wrapper/gradle-wrapper.jar -o "$JAR.tmp"
  mv "$JAR.tmp" "$JAR"
fi
JAVA=java
[ -z "${JAVA_HOME:-}" ] || JAVA="$JAVA_HOME/bin/java"
exec "$JAVA" -classpath "$JAR" org.gradle.wrapper.GradleWrapperMain "$@"
