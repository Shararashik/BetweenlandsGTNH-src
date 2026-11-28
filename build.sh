#!/bin/sh
# WoD: builds the jar into build/libs. The GTNH buildscript takes the version from a git tag or from $VERSION.
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/c/Program Files/Java/jdk-21}"
export VERSION="${VERSION:-1.0.6-alpha-wod.16}"
./gradlew build --no-daemon "$@"
# WoD: the jar is also published under a fixed name
cp -f "build/libs/thebetweenlands-$VERSION.jar" build/libs/thebetweenlands-1.7-wod.jar && echo "built build/libs/thebetweenlands-1.7-wod.jar"
