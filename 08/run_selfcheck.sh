#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build
if [ -n "${JAVA_HOME:-}" ]; then
    javac="$JAVA_HOME/bin/javac"
    java="$JAVA_HOME/bin/java"
else
    javac=javac
    java=java
fi
"$javac" -encoding UTF-8 -d build src/ru/edu/pr05/*.java
"$java" -Dfile.encoding=UTF-8 -cp build ru.edu.pr05.SelfCheck "$@"
