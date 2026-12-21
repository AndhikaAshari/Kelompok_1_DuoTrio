@echo off
rem Build Arena 7 (Windows). Jalankan dari folder source/
if not exist lib\*.jar (
  echo [ERROR] Taruh mysql-connector-j-x.x.x.jar di folder source\lib terlebih dahulu.
  exit /b 1
)
if exist out rmdir /s /q out
mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -cp "lib\*" -d out @sources.txt
if errorlevel 1 ( echo [ERROR] Kompilasi gagal. & exit /b 1 )
del sources.txt
echo Build berhasil. Jalankan dengan run.bat
