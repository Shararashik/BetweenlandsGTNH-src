#!/bin/sh
# WoD: builds the jar into build/libs. The GTNH buildscript takes the version from a git tag or from $VERSION.
# Versions are <N>-wod (1.23-wod = the former 1.0.6-alpha-wod.23); the jar is build/libs/thebetweenlands-<version>.jar.
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/c/Program Files/Java/jdk-21}"
export VERSION="${VERSION:-1.23-wod}"
./gradlew build --no-daemon "$@" && echo "built build/libs/thebetweenlands-$VERSION.jar"
