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
if exist ..\dist rmdir /s /q ..\dist
mkdir ..\dist\lib ..\dist\config
copy /y lib\*.jar ..\dist\lib >nul
copy /y ..\config\db.properties.example ..\dist\config >nul
for %%f in (lib\*.jar) do set "DRIVER=%%~nxf"
echo Class-Path: lib/%DRIVER%> manifest.txt
echo Main-Class: arena7.Main>> manifest.txt
jar cfm ..\dist\Arena7.jar manifest.txt -C out .
if errorlevel 1 ( echo [ERROR] Pembuatan jar gagal. & exit /b 1 )
del manifest.txt
echo Build berhasil. Jalankan dengan run.bat
