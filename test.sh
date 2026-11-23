#!/bin/bash
set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "Memastikan seluruh kode terkompilasi..."
javac --release 21 -d bin \
    $(find src -name "*.java") \
    $(find test -name "*.java")

echo "Menjalankan Test Runner..."
java -cp bin com.sinarmart.pos.test.TestRunner
