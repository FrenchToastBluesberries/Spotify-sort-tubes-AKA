@echo off
cd /d "%~dp0"
where java >nul 2>&1
if errorlevel 1 (
  echo Java tidak ditemukan. Instal JDK 21 dan tambahkan java ke PATH.
  pause
  exit /b 1
)
if not exist build mkdir build
echo Mengompilasi source code Java...
java -m jdk.compiler/com.sun.tools.javac.Main -encoding UTF-8 -sourcepath src -d build src/SortLab.java
if errorlevel 1 (
  echo Kompilasi gagal. Pastikan JDK 21 terinstal.
  pause
  exit /b 1
)
set "ARG=%~1"
if not defined ARG set "ARG=8080"
if not "%ARG%"=="--test" echo Buka http://localhost:%ARG% setelah server siap.
java -Xss32m -cp build SortLab "%ARG%"
pause
