#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== [1/3] Membersihkan direktori build ==="
rm -rf bin/*
mkdir -p bin

echo "=== [2/3] Mengompilasi kode program Java (Source & Tests) ==="
javac --release 21 -d bin \
    $(find src -name "*.java") \
    $(find test -name "*.java")

echo "=== [3/3] Membuat berkas eksekusi JAR (KasirSinarMart.jar) ==="
echo "Main-Class: com.sinarmart.pos.Main" > bin/manifest.txt
jar cfm bin/KasirSinarMart.jar bin/manifest.txt -C bin com

echo "=========================================================="
echo " BUILD BERHASIL!"
echo " Berkas JAR: bin/KasirSinarMart.jar"
echo "=========================================================="
