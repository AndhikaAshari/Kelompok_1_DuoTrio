#!/bin/sh
# Build Arena 7 (Linux/macOS). Jalankan dari folder source/
set -e
ls lib/*.jar >/dev/null 2>&1 || { echo "[ERROR] Taruh mysql-connector-j-x.x.x.jar di source/lib"; exit 1; }
rm -rf out && mkdir out
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name '*.java')
echo "Build berhasil. Jalankan: java -cp 'out:lib/*' arena7.Main"
