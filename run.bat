@echo off
rem Kompilasi dan jalankan aplikasi (Windows). Butuh JDK 17 atau lebih baru.
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 exit /b 1
del sources.txt
java -cp out tubes.Main %*
