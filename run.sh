#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
mkdir -p build
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -sourcepath src -d build src/SortLab.java
exec java -Xss32m -cp build SortLab "${1:-8080}"
