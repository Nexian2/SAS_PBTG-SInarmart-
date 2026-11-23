#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ ! -f "bin/KasirSinarMart.jar" ]; then
    echo "Berkas JAR belum dibuat. Menjalankan build terlebih dahulu..."
    ./build.sh
fi

echo "Menjalankan Aplikasi Kasir Toko Sinar Mart..."
java -jar bin/KasirSinarMart.jar
