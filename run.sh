#!/bin/sh
# Kompilasi dan jalankan aplikasi (Linux / macOS). Butuh JDK 17 atau lebih baru.
cd "$(dirname "$0")" || exit 1
mkdir -p out
javac -encoding UTF-8 -d out $(find src -name '*.java') || exit 1
java -cp out tubes.Main "$@"
