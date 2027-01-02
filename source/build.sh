#!/bin/sh
# Build Arena 7 (Linux/macOS). Jalankan dari folder source/
set -e
ls lib/*.jar >/dev/null 2>&1 || { echo "[ERROR] Taruh mysql-connector-j-x.x.x.jar di source/lib"; exit 1; }
rm -rf out && mkdir out
javac -encoding UTF-8 -cp "lib/*" -d out $(find src -name '*.java')
rm -rf ../dist && mkdir -p ../dist/lib ../dist/config
cp lib/*.jar ../dist/lib/
cp ../config/db.properties.example ../dist/config/
printf 'Main-Class: arena7.Main\nClass-Path: %s\n' "$(cd ../dist && ls lib/*.jar | tr '\n' ' ')" > manifest.txt
jar cfm ../dist/Arena7.jar manifest.txt -C out .
rm manifest.txt
echo "Build berhasil. Jalankan: java -cp 'out:lib/*' arena7.Main"
